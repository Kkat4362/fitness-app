package com.austun.fitness.data

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.log10
import kotlin.math.roundToInt

object Units {
    const val KG_PER_LB = 0.45359237
    const val CM_PER_IN = 2.54

    fun weight(kg: Double?, imperial: Boolean): String =
        if (kg == null) "—" else if (imperial) "${fmt1(kg / KG_PER_LB)} lb" else "${fmt1(kg)} kg"

    fun length(cm: Double?, imperial: Boolean): String =
        if (cm == null) "—" else if (imperial) "${fmt1(cm / CM_PER_IN)} in" else "${fmt1(cm)} cm"

    fun weightUnit(imperial: Boolean) = if (imperial) "lb" else "kg"
    fun lengthUnit(imperial: Boolean) = if (imperial) "in" else "cm"

    fun toKg(v: Double, imperial: Boolean) = if (imperial) v * KG_PER_LB else v
    fun toCm(v: Double, imperial: Boolean) = if (imperial) v * CM_PER_IN else v
    fun fromKg(kg: Double, imperial: Boolean) = if (imperial) kg / KG_PER_LB else kg
    fun fromCm(cm: Double, imperial: Boolean) = if (imperial) cm / CM_PER_IN else cm

    fun height(cm: Double, imperial: Boolean): String {
        if (!imperial) return "${cm.roundToInt()} cm"
        val totalIn = (cm / CM_PER_IN).roundToInt()
        return "${totalIn / 12}′ ${totalIn % 12}″"
    }
}

fun fmt1(v: Double): String = String.format(Locale.US, "%.1f", v).removeSuffix(".0")
fun fmt0(v: Double): String = v.roundToInt().toString()

fun String.toDoubleLoose(): Double? = trim().replace(',', '.').toDoubleOrNull()

object Dates {
    private val iso = DateTimeFormatter.ISO_LOCAL_DATE
    private val pretty = DateTimeFormatter.ofPattern("EEE, MMM d", Locale.US)
    private val short = DateTimeFormatter.ofPattern("MMM d", Locale.US)

    fun today(): String = LocalDate.now().format(iso)
    fun parse(s: String): LocalDate = LocalDate.parse(s, iso)
    fun of(d: LocalDate): String = d.format(iso)
    fun shift(s: String, days: Long): String = of(parse(s).plusDays(days))
    fun pretty(s: String): String = when (s) {
        today() -> "Today"
        shift(today(), -1) -> "Yesterday"
        shift(today(), 1) -> "Tomorrow"
        else -> parse(s).format(pretty)
    }
    fun short(s: String): String = parse(s).format(short)
    fun long(s: String): String = parse(s).format(DateTimeFormatter.ofPattern("EEEE, MMMM d", Locale.US))
    fun dayName(s: String): String = parse(s).format(DateTimeFormatter.ofPattern("EEE d", Locale.US))
    fun weekStart(s: String): String {
        val d = parse(s)
        return of(d.minusDays((d.dayOfWeek.value - 1).toLong()))
    }
}

data class Targets(val bmr: Int, val tdee: Int, val kcal: Int, val protein: Int, val carbs: Int, val fat: Int)

object Calc {
    /** Mifflin–St Jeor BMR. */
    fun bmr(p: Profile): Double {
        val base = 10 * p.weightKg + 6.25 * p.heightCm - 5 * p.age
        return if (p.sex == "female") base - 161 else base + 5
    }

    fun targets(p: Profile): Targets {
        val bmr = bmr(p)
        val tdee = bmr * p.activity
        val adjusted = when (p.goal) {
            "cut" -> tdee - 500
            "bulk" -> tdee + 300
            else -> tdee
        }
        // Keep the auto target out of crash-diet territory.
        val floor = if (p.sex == "female") 1200.0 else 1500.0
        val kcal = (p.customKcal?.toDouble() ?: maxOf(adjusted, floor)).roundToInt()
        val proteinPerKg = if (p.goal == "cut") 2.0 else 1.8
        val protein = (p.weightKg * proteinPerKg).roundToInt()
        val fat = (kcal * 0.27 / 9).roundToInt()
        val carbs = maxOf(0, ((kcal - protein * 4 - fat * 9) / 4.0).roundToInt())
        return Targets(bmr.roundToInt(), tdee.roundToInt(), kcal, protein, carbs, fat)
    }

    /**
     * U.S. Navy circumference method (Hodgdon & Beckett), metric form.
     * Men: waist & neck. Women: waist, hip & neck. Returns null if inputs are invalid.
     */
    fun navyBodyFat(sex: String, heightCm: Double, neckCm: Double?, waistCm: Double?, hipCm: Double?): Double? {
        if (neckCm == null || waistCm == null || heightCm <= 0) return null
        val bf = if (sex == "female") {
            if (hipCm == null) return null
            val x = waistCm + hipCm - neckCm
            if (x <= 0) return null
            495 / (1.29579 - 0.35004 * log10(x) + 0.22100 * log10(heightCm)) - 450
        } else {
            val x = waistCm - neckCm
            if (x <= 0) return null
            495 / (1.0324 - 0.19077 * log10(x) + 0.15456 * log10(heightCm)) - 450
        }
        return if (bf.isFinite() && bf in 2.0..70.0) bf else null
    }

    /** ACE body-fat categories. */
    fun bodyFatCategory(sex: String, bf: Double): String {
        val cuts = if (sex == "female") listOf(14.0, 21.0, 25.0, 32.0) else listOf(6.0, 14.0, 18.0, 25.0)
        return when {
            bf < cuts[0] -> "Essential fat"
            bf < cuts[1] -> "Athletic"
            bf < cuts[2] -> "Fit"
            bf < cuts[3] -> "Average"
            else -> "Above average"
        }
    }

    fun totals(foods: List<FoodEntry>): Macros = foods.fold(Macros()) { acc, f -> acc + f.macros }

    /** Rough volume in the session's unit: sum(reps × weight) of completed sets. */
    fun volume(s: WorkoutSession): Double = s.exercises.sumOf { e ->
        e.sets.filter { it.done }.sumOf { (it.reps.toDoubleLoose() ?: 0.0) * (it.weight.toDoubleLoose() ?: 0.0) }
    }
}
