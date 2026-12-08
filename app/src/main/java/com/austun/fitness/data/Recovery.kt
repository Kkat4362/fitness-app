package com.austun.fitness.data

/** Maps exercise names to the muscle groups they train. The first muscle listed is the primary one. */
object Muscles {
    val ALL = listOf("Chest", "Shoulders", "Triceps", "Back", "Biceps", "Quads", "Hamstrings", "Glutes", "Calves", "Core")

    private val cardioWords = arrayOf("treadmill", "elliptical", "stair", "bike", "interval", "stretch", "foam", "walk")

    fun of(exercise: String): List<String> {
        val n = exercise.lowercase()
        fun has(vararg k: String) = k.any { n.contains(it) }
        return when {
            has(*cardioWords) && !has("lunge") -> emptyList()
            has("calf") -> listOf("Calves")
            has("leg curl") -> listOf("Hamstrings")
            has("leg extension") -> listOf("Quads")
            has("curl") -> listOf("Biceps")
            has("reverse pec deck", "rear delt") -> listOf("Shoulders", "Back")
            has("pec deck", "fly", "crossover") -> listOf("Chest", "Shoulders")
            has("shoulder press", "pike push", "overhead press") -> listOf("Shoulders", "Triceps")
            has("triceps", "pushdown", "dip") -> listOf("Triceps")
            has("bench", "chest press", "push-up", "incline") -> listOf("Chest", "Triceps", "Shoulders")
            has("lateral raise") -> listOf("Shoulders")
            has("pulldown", "pull-up", "row") -> listOf("Back", "Biceps")
            has("shrug") -> listOf("Back")
            has("romanian", "rdl", "deadlift", "back extension") -> listOf("Hamstrings", "Glutes", "Back")
            has("hip thrust", "glute bridge") -> listOf("Glutes", "Hamstrings")
            has("squat", "leg press", "lunge") -> listOf("Quads", "Glutes")
            has("crunch", "plank", "knee raise") -> listOf("Core")
            has("superman") -> listOf("Back", "Core")
            else -> emptyList()
        }
    }
}

data class MuscleState(
    val muscle: String,
    val lastTrained: Long?,
    val readyAt: Long,
    val manual: String?,            // "sore" | "fine" | null
) {
    fun isReady(now: Long) = readyAt <= now
    fun hoursLeft(now: Long): Int = if (readyAt <= now) 0 else (((readyAt - now) + 3_599_999) / 3_600_000).toInt()
}

/** What the plan says is next, and whether sore muscles get in the way. */
data class NextWorkout(
    val scheduledIndex: Int,
    val scheduled: WorkoutDay,
    val soreMuscles: List<String>,  // sore muscles the scheduled day would train
    val blocked: Boolean,           // too much of the day hits sore muscles
    val swapIndex: Int?,            // a plan day that hits recovered muscles instead
    val message: String?,
)

object Recovery {
    private const val HOUR = 3_600_000L
    private const val OK_FRACTION = 0.34

    /** Recovery time grows with how many sets a muscle took in one session. */
    private fun windowHours(sets: Double): Long = when {
        sets >= 10 -> 72
        sets >= 4 -> 48
        sets > 0 -> 24
        else -> 0
    }

    /** Sets credited to [muscle] in a session: full for the primary muscle, half for secondary. */
    private fun setsFor(s: WorkoutSession, muscle: String): Double = s.exercises.sumOf { e ->
        val idx = Muscles.of(e.name).indexOf(muscle)
        val done = e.sets.count { it.done }
        when { idx < 0 -> 0.0; idx == 0 -> done.toDouble(); else -> done * 0.5 }
    }

    fun states(d: AppData, now: Long = System.currentTimeMillis()): Map<String, MuscleState> =
        Muscles.ALL.associateWith { m ->
            val freshSince = d.freshSince[m] ?: 0L
            var last: Long? = null
            var ready = 0L
            for (s in d.sessions) {
                val end = s.finishedAt ?: continue
                if (end < freshSince || end < now - 7 * 24 * HOUR) continue
                val sets = setsFor(s, m)
                if (sets <= 0) continue
                last = maxOf(last ?: 0L, end)
                ready = maxOf(ready, end + windowHours(sets) * HOUR)
            }
            val soreUntil = d.soreUntil[m] ?: 0L
            val manual = when {
                soreUntil > now -> "sore"
                freshSince > now - 72 * HOUR -> "fine"
                else -> null
            }
            MuscleState(m, last, maxOf(ready, soreUntil), manual)
        }

    /** Fraction of the day's working sets whose primary muscle is still recovering, and which muscles. */
    fun conflict(day: WorkoutDay, st: Map<String, MuscleState>, now: Long): Pair<Double, List<String>> {
        var total = 0.0
        var sore = 0.0
        val muscles = linkedSetOf<String>()
        day.exercises.forEach { ex ->
            val primary = Muscles.of(ex.name).firstOrNull() ?: return@forEach
            total += ex.sets
            if (st[primary]?.isReady(now) == false) { sore += ex.sets; muscles += primary }
        }
        return (if (total == 0.0) 0.0 else sore / total) to muscles.toList()
    }

    fun list(muscles: List<String>): String = when (muscles.size) {
        0 -> ""
        1 -> muscles[0].lowercase()
        else -> muscles.dropLast(1).joinToString(", ") { it.lowercase() } + " and " + muscles.last().lowercase()
    }

    fun next(d: AppData, plan: WorkoutPlan, now: Long = System.currentTimeMillis()): NextWorkout {
        val st = states(d, now)
        val idx = d.nextDayIndex % plan.days.size
        val day = plan.days[idx]
        val (frac, sore) = conflict(day, st, now)
        val blocked = frac > OK_FRACTION
        val swap = if (!blocked) null else plan.days.indices
            .filter { it != idx }
            .map { it to conflict(plan.days[it], st, now).first }
            .filter { it.second <= OK_FRACTION }
            .minByOrNull { it.second }?.first
        val isAre = if (sore.size == 1) "is" else "are"
        val hours = sore.maxOfOrNull { st.getValue(it).hoursLeft(now) } ?: 0
        val message = when {
            sore.isEmpty() -> null
            !blocked -> "Your ${list(sore)} $isAre still a little tired. Go lighter on ${if (sore.size == 1) "it" else "those"} today."
            swap != null -> "Your ${list(sore)} $isAre still recovering (about $hours h left). " +
                "${plan.days[swap].name} trains muscles that are ready, and ${day.name} stays next in line."
            else -> "Your ${list(sore)} $isAre still recovering (about $hours h left), and every day in your plan trains them. " +
                "Consider a rest day, or go light."
        }
        return NextWorkout(idx, day, sore, blocked, swap, message)
    }
}
