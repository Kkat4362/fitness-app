@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.austun.fitness.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.austun.fitness.data.Dates
import com.austun.fitness.data.Muscles
import com.austun.fitness.data.NextWorkout
import com.austun.fitness.data.Recovery
import com.austun.fitness.data.Store
import com.austun.fitness.data.WorkoutPlan

private val SoreColor = Color(0xFFE57373)
private val RecoveringColor = Color(0xFFFFB74D)

/** Next workout from the plan, with a soreness warning and a swap button when it hits sore muscles. */
@Composable
fun NextWorkoutBlock(nav: NavHostController, plan: WorkoutPlan, next: NextWorkout) {
    val day = next.scheduled
    Text("Next up: ${day.name}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
    Text("${day.exercises.size} exercises • ${day.focus}", style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant)
    if (Store.data.sessions.any { it.date == Dates.today() }) {
        Text("You already trained today 💪", color = GoodColor, style = MaterialTheme.typography.bodySmall)
    }
    next.message?.let { msg ->
        Text(
            msg,
            style = MaterialTheme.typography.bodyMedium,
            color = if (next.blocked) Color(0xFF2A1A0A) else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                .background(if (next.blocked) RecoveringColor else MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(10.dp))
                .padding(10.dp),
        )
    }
    VSpace()
    val swap = next.swapIndex
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (swap != null) {
            Button(onClick = { startWorkout(swap); nav.navigate(Routes.WORKOUT) }) {
                Icon(Icons.Filled.PlayArrow, null); HSpace(4); Text("Do ${plan.days[swap].name}")
            }
            OutlinedButton(onClick = { startWorkout(next.scheduledIndex); nav.navigate(Routes.WORKOUT) }) {
                Text("${day.name} anyway")
            }
        } else {
            Button(onClick = { startWorkout(next.scheduledIndex); nav.navigate(Routes.WORKOUT) }) {
                Icon(Icons.Filled.PlayArrow, null); HSpace(4); Text("Start ${day.name}")
            }
        }
    }
}

/** Every muscle group's recovery status. Tap one to say it's still sore or feels fine. */
@Composable
fun RecoveryCard() {
    val d by Store.state.collectAsState()
    val now = System.currentTimeMillis()
    val states = Recovery.states(d, now)
    var editing by remember { mutableStateOf<String?>(null) }

    SectionCard("Muscle recovery") {
        Text("Worked muscles are marked recovering for 24–72 h depending on how many sets they got. Tap a muscle if it's still sore (or feels fine).",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        VSpace()
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Muscles.ALL.forEach { m ->
                val s = states.getValue(m)
                val (label, color) = when {
                    s.manual == "sore" -> "$m · sore" to SoreColor
                    !s.isReady(now) -> "$m · ${s.hoursLeft(now)}h" to RecoveringColor
                    else -> "$m · ready" to GoodColor
                }
                AssistChip(
                    onClick = { editing = m },
                    label = { Text(label) },
                    colors = AssistChipDefaults.assistChipColors(containerColor = color.copy(alpha = 0.18f), labelColor = color),
                    border = AssistChipDefaults.assistChipBorder(enabled = true, borderColor = color.copy(alpha = 0.5f)),
                )
            }
        }
    }

    editing?.let { m ->
        val s = states.getValue(m)
        AlertDialog(
            onDismissRequest = { editing = null },
            title = { Text(m) },
            text = {
                Column {
                    Text(when {
                        s.manual == "sore" -> "Marked sore. It'll be treated as recovering for ${s.hoursLeft(now)} more hours."
                        !s.isReady(now) -> "Recovering from your last workout, about ${s.hoursLeft(now)} h left."
                        s.manual == "fine" -> "Marked as feeling fine."
                        else -> "Recovered and ready to train."
                    })
                    VSpace(12)
                    TextButton(onClick = {
                        Store.update { it.copy(soreUntil = it.soreUntil + (m to System.currentTimeMillis() + 24 * 3_600_000L),
                            freshSince = it.freshSince - m) }
                        editing = null
                    }) { Text("Still sore (rest it another day)") }
                    TextButton(onClick = {
                        Store.update { it.copy(freshSince = it.freshSince + (m to System.currentTimeMillis()), soreUntil = it.soreUntil - m) }
                        editing = null
                    }) { Text("Feels fine (ready to train)") }
                    if (s.manual != null) TextButton(onClick = {
                        Store.update { it.copy(freshSince = it.freshSince - m, soreUntil = it.soreUntil - m) }
                        editing = null
                    }) { Text("Back to automatic") }
                }
            },
            confirmButton = { TextButton(onClick = { editing = null }) { Text("Close") } },
        )
    }
}
