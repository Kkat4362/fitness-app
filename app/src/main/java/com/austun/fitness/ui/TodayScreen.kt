package com.austun.fitness.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.austun.fitness.data.Calc
import com.austun.fitness.data.Dates
import com.austun.fitness.data.FoodEntry
import com.austun.fitness.data.Library
import com.austun.fitness.data.MEALS
import com.austun.fitness.data.Store
import com.austun.fitness.data.Units
import com.austun.fitness.data.fmt1
import java.time.LocalTime

@Composable
fun TodayScreen(nav: NavHostController) {
    val d by Store.state.collectAsState()
    val p = d.profile
    val today = Dates.today()
    val targets = Calc.targets(p)
    val eaten = Calc.totals(d.foods.filter { it.date == today })
    val hour = LocalTime.now().hour
    val greeting = when { hour < 12 -> "Good morning"; hour < 17 -> "Good afternoon"; else -> "Good evening" }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 16.dp)) {
        ScreenTitle(
            if (p.name.isBlank()) greeting else "$greeting, ${p.name}",
            Dates.long(today),
        ) {
            IconButton(onClick = { nav.navigate(Routes.SETTINGS) }) { Icon(Icons.Filled.Settings, "Settings") }
        }

        if (!p.setupDone) {
            SectionCard("Set up your profile") {
                Text("Add your height, weight, age and goal so the app can work out your calorie and protein targets.",
                    style = MaterialTheme.typography.bodyMedium)
                VSpace()
                Button(onClick = { nav.navigate(Routes.SETTINGS) }) { Text("Set up") }
            }
        }

        // ---- calories & macros ----
        SectionCard("Nutrition") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CalorieRing(eaten.kcal, targets.kcal)
                HSpace(16)
                Column(Modifier.weight(1f)) {
                    MacroBar("Protein", eaten.protein, targets.protein, ProteinColor)
                    MacroBar("Carbs", eaten.carbs, targets.carbs, CarbColor)
                    MacroBar("Fat", eaten.fat, targets.fat, FatColor)
                }
            }
            VSpace()
            Text("${eaten.kcal.toInt()} of ${targets.kcal} kcal eaten", style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            VSpace()
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val nextMeal = when { hour < 10 -> "Breakfast"; hour < 15 -> "Lunch"; hour < 21 -> "Dinner"; else -> "Snack" }
                Button(onClick = { nav.navigate(Routes.addFood(today, nextMeal)) }) {
                    Icon(Icons.Filled.Add, null); HSpace(4); Text("Log food")
                }
                OutlinedButton(onClick = { nav.goTab("food") }) { Text("Food diary") }
            }
        }

        // ---- planned meals ----
        val planned = d.plan.filter { it.date == today }.sortedBy { MEALS.indexOf(it.meal) }
        SectionCard("Today's meal plan", action = {
            TextButton(onClick = { nav.goTab("meals") }) { Text(if (planned.isEmpty()) "Plan meals" else "Edit") }
        }) {
            if (planned.isEmpty()) EmptyHint("Nothing planned. Use the Meals tab to plan your week from the recipes.")
            planned.forEach { slot ->
                val r = Store.recipe(slot.recipeId, d) ?: return@forEach
                val logged = d.foods.any { it.date == today && it.meal == slot.meal && it.name == r.name }
                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(slot.meal, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        TextButton(onClick = { nav.navigate(Routes.recipe(r.id)) }, contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)) {
                            Text(r.name, style = MaterialTheme.typography.bodyLarge)
                        }
                        MacroLine(r.perServing)
                    }
                    if (logged) Text("Logged ✓", color = GoodColor, style = MaterialTheme.typography.labelLarge)
                    else OutlinedButton(onClick = {
                        Store.addFood(FoodEntry(date = today, meal = slot.meal, name = r.name, amount = "1 serving",
                            macros = r.perServing, source = "recipe"))
                    }) { Text("Log") }
                }
            }
        }

        // ---- workout ----
        val plan = Library.plan(d.activePlanId)
        SectionCard("Workout") {
            when {
                d.activeSession != null -> {
                    Text("${d.activeSession!!.dayName} in progress", style = MaterialTheme.typography.bodyLarge)
                    VSpace()
                    Button(onClick = { nav.navigate(Routes.WORKOUT) }) { Icon(Icons.Filled.PlayArrow, null); HSpace(4); Text("Resume") }
                }
                plan == null -> {
                    EmptyHint("Pick a workout plan — there are Planet Fitness plans for every level.")
                    Button(onClick = { nav.navigate(Routes.PLANS) }) { Text("Choose a plan") }
                }
                else -> {
                    val day = plan.days[d.nextDayIndex % plan.days.size]
                    val doneToday = d.sessions.any { it.date == today }
                    Text(plan.name, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    Text("Next up: ${day.name}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text("${day.exercises.size} exercises • ${day.focus}", style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (doneToday) Text("You already trained today 💪", color = GoodColor, style = MaterialTheme.typography.bodySmall)
                    VSpace()
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { startWorkout(); nav.navigate(Routes.WORKOUT) }) {
                            Icon(Icons.Filled.PlayArrow, null); HSpace(4); Text("Start workout")
                        }
                        OutlinedButton(onClick = { nav.goTab("train") }) { Text("Details") }
                    }
                }
            }
        }

        // ---- body ----
        val lastBody = d.body.lastOrNull()
        val lastBf = d.body.lastOrNull { it.bodyFat != null }
        SectionCard("Body", action = { TextButton(onClick = { nav.goTab("body") }) { Text("Update") } }) {
            Row(Modifier.fillMaxWidth()) {
                StatBlock(Units.weight(lastBody?.weightKg ?: p.weightKg, p.imperial), "Weight", Modifier.weight(1f))
                StatBlock(lastBf?.bodyFat?.let { "${fmt1(it)}%" } ?: "—", "Body fat", Modifier.weight(1f), Teal)
                StatBlock("${d.sessions.count { Dates.parse(it.date) >= Dates.parse(today).minusDays(6) }}", "Workouts (7d)", Modifier.weight(1f))
            }
        }
    }
}

/** Creates the active session for the next day of the active plan, prefilled from history. */
fun startWorkout() {
    val d = Store.data
    if (d.activeSession != null) return
    val plan = Library.plan(d.activePlanId) ?: return
    val day = plan.days[d.nextDayIndex % plan.days.size]
    val unit = Units.weightUnit(d.profile.imperial)
    val session = com.austun.fitness.data.WorkoutSession(
        date = Dates.today(),
        planId = plan.id,
        planName = plan.name,
        dayName = day.name,
        weightUnit = unit,
        exercises = day.exercises.map { ex ->
            val last = lastSetsFor(ex.name)
            com.austun.fitness.data.ExerciseLog(
                name = ex.name,
                target = "${ex.sets} × ${ex.reps}",
                restSec = ex.restSec,
                alt = ex.alt,
                tip = ex.tip,
                sets = List(ex.sets) { i ->
                    com.austun.fitness.data.SetLog(weight = last?.getOrNull(i)?.weight ?: last?.lastOrNull()?.weight ?: "")
                },
            )
        },
    )
    Store.update { it.copy(activeSession = session) }
}

fun lastSetsFor(exercise: String): List<com.austun.fitness.data.SetLog>? =
    Store.data.sessions.asReversed().firstNotNullOfOrNull { s ->
        s.exercises.firstOrNull { it.name == exercise }?.sets?.filter { it.done }?.takeIf { it.isNotEmpty() }
    }
