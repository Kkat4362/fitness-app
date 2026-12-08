@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.austun.fitness.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.austun.fitness.data.Calc
import com.austun.fitness.data.Dates
import com.austun.fitness.data.ExerciseLog
import com.austun.fitness.data.Library
import com.austun.fitness.data.SetLog
import com.austun.fitness.data.Store
import com.austun.fitness.data.WorkoutPlan
import com.austun.fitness.data.WorkoutSession
import com.austun.fitness.data.fmt0
import kotlinx.coroutines.delay

// ======================= Train tab =======================

@Composable
fun TrainScreen(nav: NavHostController) {
    val d by Store.state.collectAsState()
    val plan = Library.plan(d.activePlanId)
    var viewing by remember { mutableStateOf<WorkoutSession?>(null) }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
        item { ScreenTitle("Train") }
        item {
            if (plan == null) {
                SectionCard("No plan yet") {
                    Text("Pick a plan built for Planet Fitness equipment — machines, Smith machine and dumbbells.",
                        style = MaterialTheme.typography.bodyMedium)
                    VSpace()
                    Button(onClick = { nav.navigate(Routes.PLANS) }) { Text("Choose a plan") }
                }
            } else {
                val idx = d.nextDayIndex % plan.days.size
                val day = plan.days[idx]
                SectionCard(plan.name, action = { TextButton(onClick = { nav.navigate(Routes.PLANS) }) { Text("Change") } }) {
                    Text("${plan.gym} • ${plan.level} • ${plan.daysPerWeek}×/week", style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    VSpace()
                    Text(if (d.activeSession != null) "In progress: ${d.activeSession!!.dayName}" else "Next up: ${day.name}",
                        style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(day.focus, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                    VSpace()
                    day.exercises.forEach { ex ->
                        Row(Modifier.padding(vertical = 2.dp)) {
                            Text(ex.name, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                            Text("${ex.sets} × ${ex.reps}", style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    VSpace(12)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { startWorkout(); nav.navigate(Routes.WORKOUT) }) {
                            Icon(Icons.Filled.PlayArrow, null); HSpace(4)
                            Text(if (d.activeSession != null) "Resume" else "Start workout")
                        }
                        if (d.activeSession == null) OutlinedButton(onClick = {
                            Store.update { it.copy(nextDayIndex = it.nextDayIndex + 1) }
                        }) { Text("Skip day") }
                    }
                }
            }
        }
        item {
            val week = d.sessions.filter { Dates.parse(it.date) >= Dates.parse(Dates.today()).minusDays(6) }
            SectionCard("This week") {
                Row(Modifier.fillMaxWidth()) {
                    StatBlock("${week.size}", "Workouts", Modifier.weight(1f))
                    StatBlock("${week.sumOf { s -> s.exercises.sumOf { e -> e.sets.count { it.done } } }}", "Sets", Modifier.weight(1f))
                    StatBlock("${week.sumOf { s -> s.finishedAt?.let { ((it - s.startedAt) / 60000).toInt() } ?: 0 }}", "Minutes", Modifier.weight(1f))
                }
            }
        }
        item {
            Text("History", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
        }
        if (d.sessions.isEmpty()) item { Column(Modifier.padding(horizontal = 16.dp)) { EmptyHint("Finished workouts show up here.") } }
        items(d.sessions.asReversed(), key = { it.id }) { s ->
            SectionCard(modifier = Modifier.clickable { viewing = s }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(s.dayName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text("${Dates.pretty(s.date)} • ${s.planName}", style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    val mins = s.finishedAt?.let { ((it - s.startedAt) / 60000).toInt() } ?: 0
                    Column(horizontalAlignment = Alignment.End) {
                        Text("$mins min", style = MaterialTheme.typography.bodySmall)
                        Text("${fmt0(Calc.volume(s))} ${s.weightUnit} volume", style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }

    viewing?.let { s ->
        AlertDialog(
            onDismissRequest = { viewing = null },
            title = { Text("${s.dayName} — ${Dates.pretty(s.date)}") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    s.exercises.forEach { e ->
                        val done = e.sets.filter { it.done }
                        if (done.isEmpty()) return@forEach
                        Text(e.name, fontWeight = FontWeight.SemiBold)
                        Text(done.joinToString("   ") { "${it.reps}×${it.weight.ifBlank { "BW" }}" },
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        VSpace(6)
                    }
                    if (s.notes.isNotBlank()) { VSpace(); Text("Notes: ${s.notes}", style = MaterialTheme.typography.bodySmall) }
                }
            },
            confirmButton = { TextButton(onClick = { viewing = null }) { Text("Close") } },
            dismissButton = {
                TextButton(onClick = {
                    Store.update { it.copy(sessions = it.sessions.filterNot { x -> x.id == s.id }) }
                    viewing = null
                }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
        )
    }
}

// ======================= Plan picker =======================

@Composable
fun PlansScreen(nav: NavHostController) {
    val d by Store.state.collectAsState()
    var expanded by remember { mutableStateOf<String?>(d.activePlanId) }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp)) {
                IconButton(onClick = { nav.popBackStack() }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
                Text("Workout plans", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }
            Text("Planet Fitness plans only use what PF clubs have: selectorized machines, Smith machines, cables and dumbbells (usually up to 60–75 lb). If a machine is taken, each exercise lists a swap.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp))
        }
        items(Library.plans, key = { it.id }) { p ->
            PlanCard(p, active = p.id == d.activePlanId, expanded = expanded == p.id,
                onToggle = { expanded = if (expanded == p.id) null else p.id },
                onUse = {
                    Store.update { it.copy(activePlanId = p.id, nextDayIndex = 0) }
                    nav.popBackStack()
                })
        }
    }
}

@Composable
private fun PlanCard(p: WorkoutPlan, active: Boolean, expanded: Boolean, onToggle: () -> Unit, onUse: () -> Unit) {
    SectionCard(modifier = Modifier.clickable { onToggle() }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(p.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            if (active) Text("Active", color = GoodColor, style = MaterialTheme.typography.labelLarge)
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            SuggestionChip(onClick = onToggle, label = { Text(p.gym) })
            SuggestionChip(onClick = onToggle, label = { Text(p.level) })
            SuggestionChip(onClick = onToggle, label = { Text("${p.daysPerWeek}×/week") })
        }
        Text(p.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (expanded) {
            p.days.forEach { day ->
                VSpace(12)
                Text("${day.name} — ${day.focus}", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                day.exercises.forEach { ex ->
                    Row(Modifier.padding(vertical = 2.dp)) {
                        Column(Modifier.weight(1f)) {
                            Text(ex.name, style = MaterialTheme.typography.bodyMedium)
                            if (ex.alt.isNotBlank()) Text("Swap: ${ex.alt}", style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text("${ex.sets} × ${ex.reps}", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            VSpace(12)
            Button(onClick = onUse, enabled = !active) { Text(if (active) "Current plan" else "Use this plan") }
        } else {
            Text("Tap to see exercises", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(top = 4.dp))
        }
    }
}

// ======================= Active workout =======================

private fun updateSession(block: (WorkoutSession) -> WorkoutSession) =
    Store.update { d -> d.activeSession?.let { d.copy(activeSession = block(it)) } ?: d }

private fun updateExercise(i: Int, block: (ExerciseLog) -> ExerciseLog) =
    updateSession { s -> s.copy(exercises = s.exercises.mapIndexed { j, e -> if (j == i) block(e) else e }) }

private fun updateSet(ei: Int, si: Int, block: (SetLog) -> SetLog) =
    updateExercise(ei) { e -> e.copy(sets = e.sets.mapIndexed { j, s -> if (j == si) block(s) else s }) }

private fun clock(sec: Long): String = "%d:%02d".format(sec / 60, sec % 60)

@Composable
fun WorkoutScreen(nav: NavHostController) {
    val d by Store.state.collectAsState()
    val session = d.activeSession
    val haptics = LocalHapticFeedback.current
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var restEnd by remember { mutableLongStateOf(0L) }
    var confirmFinish by remember { mutableStateOf(false) }
    var confirmDiscard by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(500)
            val t = System.currentTimeMillis()
            if (restEnd in (now + 1)..t) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            now = t
        }
    }

    if (session == null) {
        Column(Modifier.fillMaxSize().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            EmptyHint("No workout in progress.")
            Button(onClick = { nav.popBackStack() }) { Text("Back") }
        }
        return
    }

    val restLeft = ((restEnd - now) / 1000).coerceAtLeast(0)

    Column(Modifier.fillMaxSize()) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp, end = 8.dp)) {
            IconButton(onClick = { nav.popBackStack() }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
            Column(Modifier.weight(1f)) {
                Text(session.dayName, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text("${session.planName} • ${clock((now - session.startedAt) / 1000)}", style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Button(onClick = { confirmFinish = true }) { Text("Finish") }
        }

        if (restLeft > 0) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)
                    .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(12.dp))
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Rest  ${clock(restLeft)}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.weight(1f))
                TextButton(onClick = { restEnd += 15_000 }) { Text("+15s") }
                TextButton(onClick = { restEnd = 0 }) { Text("Skip") }
            }
        }

        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(bottom = 24.dp)) {
            itemsIndexed(session.exercises) { ei, ex ->
                ExerciseCard(ei, ex, session.weightUnit, onSetDone = { rest ->
                    if (rest > 0) restEnd = System.currentTimeMillis() + rest * 1000L
                })
            }
            item {
                Column(Modifier.padding(16.dp)) {
                    OutlinedTextField(session.notes, { v -> updateSession { it.copy(notes = v) } },
                        label = { Text("Notes (how it felt, machine settings…)") }, modifier = Modifier.fillMaxWidth(), minLines = 2)
                    VSpace(12)
                    TextButton(onClick = { confirmDiscard = true }) { Text("Discard workout", color = MaterialTheme.colorScheme.error) }
                }
            }
        }
    }

    if (confirmFinish) {
        val doneSets = session.exercises.sumOf { e -> e.sets.count { it.done } }
        AlertDialog(
            onDismissRequest = { confirmFinish = false },
            title = { Text("Finish workout?") },
            text = { Text("$doneSets sets completed in ${clock((now - session.startedAt) / 1000)}.") },
            confirmButton = {
                Button(onClick = {
                    Store.update { s ->
                        val done = s.activeSession!!.copy(finishedAt = System.currentTimeMillis())
                        s.copy(sessions = s.sessions + done, activeSession = null, nextDayIndex = s.nextDayIndex + 1)
                    }
                    confirmFinish = false
                    nav.popBackStack()
                }) { Text("Finish") }
            },
            dismissButton = { TextButton(onClick = { confirmFinish = false }) { Text("Keep going") } },
        )
    }
    if (confirmDiscard) {
        AlertDialog(
            onDismissRequest = { confirmDiscard = false },
            title = { Text("Discard this workout?") },
            text = { Text("Nothing from this session will be saved.") },
            confirmButton = {
                TextButton(onClick = {
                    Store.update { it.copy(activeSession = null) }
                    confirmDiscard = false
                    nav.popBackStack()
                }) { Text("Discard", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { confirmDiscard = false }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun ExerciseCard(ei: Int, ex: ExerciseLog, unit: String, onSetDone: (Int) -> Unit) {
    val last = remember(ex.name) { lastSetsFor(ex.name) }
    val isTimed = ex.target.contains("min") || ex.target.contains("sec")
    SectionCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(ex.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text("Target ${ex.target}" + if (ex.restSec > 0) " • rest ${ex.restSec}s" else "",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
            }
            if (ex.alt.isNotBlank()) IconButton(onClick = {
                updateExercise(ei) { it.copy(name = it.alt, alt = it.name) }
            }) { Icon(Icons.Filled.SwapHoriz, "Swap to ${ex.alt}") }
        }
        if (ex.alt.isNotBlank()) Text("Machine taken? Tap ⇄ for ${ex.alt}", style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (ex.tip.isNotBlank()) Text("💡 ${ex.tip}", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 4.dp))
        if (last != null) Text("Last time: " + last.joinToString("  ") { "${it.reps}×${it.weight.ifBlank { "BW" }}" },
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
        VSpace()
        Row(Modifier.fillMaxWidth()) {
            Text("Set", Modifier.width(36.dp), style = MaterialTheme.typography.labelMedium)
            Text(if (isTimed) "Level / speed" else unit, Modifier.weight(1f), style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center)
            Text(if (isTimed) "Time" else "Reps", Modifier.weight(1f), style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center)
            Text("Done", Modifier.width(48.dp), style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center)
        }
        ex.sets.forEachIndexed { si, set ->
            Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("${si + 1}", Modifier.width(36.dp), fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    set.weight, { v -> updateSet(ei, si) { it.copy(weight = v) } },
                    singleLine = true, modifier = Modifier.weight(1f).padding(end = 6.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = if (isTimed) KeyboardType.Text else KeyboardType.Decimal),
                    placeholder = { Text(if (isTimed) "—" else "0") },
                )
                OutlinedTextField(
                    set.reps, { v -> updateSet(ei, si) { it.copy(reps = v) } },
                    singleLine = true, modifier = Modifier.weight(1f),
                    keyboardOptions = KeyboardOptions(keyboardType = if (isTimed) KeyboardType.Text else KeyboardType.Number),
                    placeholder = { Text(ex.target.substringAfter("× ")) },
                )
                IconButton(onClick = {
                    val nowDone = !set.done
                    updateSet(ei, si) {
                        // Ticking a blank set accepts the target reps so logging is one tap.
                        val reps = if (nowDone && it.reps.isBlank()) ex.target.substringAfter("× ").substringBefore("-").trim() else it.reps
                        it.copy(done = nowDone, reps = reps)
                    }
                    if (nowDone) onSetDone(ex.restSec)
                }, modifier = Modifier.width(48.dp)) {
                    Icon(if (set.done) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                        if (set.done) "Done" else "Mark done", tint = if (set.done) GoodColor else MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        Row {
            TextButton(onClick = {
                updateExercise(ei) { e -> e.copy(sets = e.sets + SetLog(weight = e.sets.lastOrNull()?.weight ?: "")) }
            }) { Icon(Icons.Filled.Add, null); Text("Add set") }
            if (ex.sets.size > 1) TextButton(onClick = { updateExercise(ei) { e -> e.copy(sets = e.sets.dropLast(1)) } }) {
                Text("Remove set")
            }
        }
    }
}
