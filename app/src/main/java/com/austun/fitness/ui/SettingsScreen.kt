@file:OptIn(ExperimentalMaterial3Api::class)

package com.austun.fitness.ui

import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.navigation.NavHostController
import com.austun.fitness.data.Calc
import com.austun.fitness.data.Dates
import com.austun.fitness.data.Store
import com.austun.fitness.data.Units
import com.austun.fitness.data.fmt0
import com.austun.fitness.data.fmt1
import com.austun.fitness.data.toDoubleLoose
import java.io.File
import kotlin.math.roundToInt

private val ACTIVITY = listOf(
    1.2 to "Sedentary (desk job, little exercise)",
    1.375 to "Light (1–3 workouts/week)",
    1.55 to "Moderate (3–5 workouts/week)",
    1.725 to "Very active (6–7 workouts/week)",
    1.9 to "Athlete / physical job + training",
)

@Composable
fun SettingsScreen(nav: NavHostController) {
    val context = LocalContext.current
    val start = Store.data.profile
    var imperial by remember { mutableStateOf(start.imperial) }
    var name by remember { mutableStateOf(start.name) }
    var sex by remember { mutableStateOf(start.sex) }
    var age by remember { mutableStateOf(start.age.toString()) }
    val totalIn = (start.heightCm / Units.CM_PER_IN).roundToInt()
    var feet by remember { mutableStateOf((totalIn / 12).toString()) }
    var inches by remember { mutableStateOf((totalIn % 12).toString()) }
    var cm by remember { mutableStateOf(fmt0(start.heightCm)) }
    var weight by remember { mutableStateOf(fmt1(Units.fromKg(start.weightKg, start.imperial))) }
    var activity by remember { mutableStateOf(start.activity) }
    var goal by remember { mutableStateOf(start.goal) }
    var customKcal by remember { mutableStateOf(start.customKcal?.toString() ?: "") }
    var claudeKey by remember { mutableStateOf(start.claudeKey) }
    var claudeModel by remember { mutableStateOf(start.claudeModel) }
    var usdaKey by remember { mutableStateOf(start.usdaKey) }
    var showKeys by remember { mutableStateOf(false) }
    var confirmImport by remember { mutableStateOf<String?>(null) }

    fun heightCm(): Double? = if (imperial) {
        val f = feet.toDoubleLoose() ?: 0.0; val i = inches.toDoubleLoose() ?: 0.0
        ((f * 12 + i) * Units.CM_PER_IN).takeIf { it > 100 }
    } else cm.toDoubleLoose()?.takeIf { it > 100 }

    fun draft() = start.copy(
        name = name.trim(), sex = sex, age = age.toIntOrNull()?.coerceIn(13, 100) ?: start.age,
        heightCm = heightCm() ?: start.heightCm,
        weightKg = weight.toDoubleLoose()?.let { Units.toKg(it, imperial) }?.takeIf { it > 25 } ?: start.weightKg,
        activity = activity, goal = goal,
        customKcal = customKcal.toIntOrNull()?.takeIf { it >= 1000 },
        imperial = imperial, claudeKey = claudeKey.trim(), claudeModel = claudeModel.trim().ifBlank { "claude-sonnet-5-5" },
        usdaKey = usdaKey.trim(), setupDone = true,
    )

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) confirmImport = runCatching {
            context.contentResolver.openInputStream(uri)!!.bufferedReader().use { it.readText() }
        }.getOrNull()
    }

    val t = Calc.targets(draft())

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 32.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp, end = 16.dp)) {
            IconButton(onClick = { nav.popBackStack() }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
            Text("Settings", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            Button(onClick = {
                val p = draft()
                Store.update { it.copy(profile = p) }
                Toast.makeText(context, "Saved", Toast.LENGTH_SHORT).show()
                nav.popBackStack()
            }) { Text("Save") }
        }

        SectionCard("Profile") {
            OutlinedTextField(name, { name = it }, label = { Text("Name (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            VSpace()
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Imperial units (lb, in)", Modifier.weight(1f))
                Switch(imperial, { newImp ->
                    // Convert what's typed so switching units doesn't change the actual values.
                    val hc = heightCm(); val w = weight.toDoubleLoose()?.let { Units.toKg(it, imperial) }
                    imperial = newImp
                    if (hc != null) {
                        val ti = (hc / Units.CM_PER_IN).roundToInt()
                        feet = (ti / 12).toString(); inches = (ti % 12).toString(); cm = fmt0(hc)
                    }
                    if (w != null) weight = fmt1(Units.fromKg(w, newImp))
                })
            }
            VSpace()
            Text("Sex (used for calorie and body fat formulas)", style = MaterialTheme.typography.labelLarge)
            ChipRow(listOf("male", "female"), sex, { sex = it }, labels = { it.replaceFirstChar { c -> c.uppercase() } })
            VSpace()
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumberField("Age", age, { age = it }, Modifier.weight(1f), decimal = false)
                NumberField("Weight", weight, { weight = it }, Modifier.weight(1f), Units.weightUnit(imperial))
            }
            VSpace()
            if (imperial) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumberField("Height", feet, { feet = it }, Modifier.weight(1f), "ft", decimal = false)
                NumberField("", inches, { inches = it }, Modifier.weight(1f), "in", decimal = false)
            } else NumberField("Height", cm, { cm = it }, Modifier.fillMaxWidth(), "cm")
        }

        SectionCard("Activity level") {
            ACTIVITY.forEach { (v, label) ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    androidx.compose.material3.RadioButton(activity == v, { activity = v })
                    Text(label, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }

        SectionCard("Goal") {
            ChipRow(listOf("cut", "maintain", "bulk"), goal, { goal = it }, labels = {
                when (it) { "cut" -> "Lose fat"; "bulk" -> "Build muscle"; else -> "Maintain" }
            })
            VSpace()
            Text(when (goal) {
                "cut" -> "About 500 kcal below maintenance (roughly 1 lb/week) with higher protein to hold onto muscle."
                "bulk" -> "About 300 kcal above maintenance for a lean bulk."
                else -> "Eat at maintenance."
            }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            VSpace(12)
            Row(Modifier.fillMaxWidth()) {
                StatBlock("${t.kcal}", "kcal/day", Modifier.weight(1f), Teal)
                StatBlock("${t.protein}g", "Protein", Modifier.weight(1f), ProteinColor)
                StatBlock("${t.carbs}g", "Carbs", Modifier.weight(1f), CarbColor)
                StatBlock("${t.fat}g", "Fat", Modifier.weight(1f), FatColor)
            }
            VSpace()
            Text("BMR ${t.bmr} • maintenance ≈ ${t.tdee} kcal", style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            VSpace()
            NumberField("Custom calorie target (optional)", customKcal, { customKcal = it }, Modifier.fillMaxWidth(), "kcal", decimal = false)
            Text("These are estimates. Adjust after 2–3 weeks based on how your weight actually trends.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        SectionCard("API keys", action = {
            IconButton(onClick = { showKeys = !showKeys }) {
                Icon(if (showKeys) Icons.Filled.VisibilityOff else Icons.Filled.Visibility, "Show keys")
            }
        }) {
            val vt = if (showKeys) VisualTransformation.None else PasswordVisualTransformation()
            OutlinedTextField(claudeKey, { claudeKey = it }, label = { Text("Claude API key (AI meal photos)") },
                singleLine = true, visualTransformation = vt, modifier = Modifier.fillMaxWidth())
            Text("Get one at console.anthropic.com. It's stored only on this phone.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            VSpace()
            OutlinedTextField(claudeModel, { claudeModel = it }, label = { Text("Claude model") }, singleLine = true,
                modifier = Modifier.fillMaxWidth())
            VSpace()
            OutlinedTextField(usdaKey, { usdaKey = it }, label = { Text("USDA FoodData Central key (optional)") },
                singleLine = true, visualTransformation = vt, modifier = Modifier.fillMaxWidth())
            Text("Food search works without it but is rate-limited. A free key from api.data.gov removes the limit.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        SectionCard("Backup") {
            Text("Export saves all your logs, plans and measurements as a JSON file (photos aren't included).",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            VSpace()
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = {
                    val f = File(context.cacheDir, "fitness-backup-${Dates.today()}.json")
                    f.writeText(Store.exportJson())
                    val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", f)
                    val send = Intent(Intent.ACTION_SEND).apply {
                        type = "application/json"
                        putExtra(Intent.EXTRA_STREAM, uri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    context.startActivity(Intent.createChooser(send, "Save backup"))
                }) { Text("Export") }
                OutlinedButton(onClick = { importLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) }) { Text("Import") }
            }
        }
    }

    confirmImport?.let { text ->
        AlertDialog(
            onDismissRequest = { confirmImport = null },
            title = { Text("Replace all data?") },
            text = { Text("Importing replaces everything currently in the app with the backup.") },
            confirmButton = {
                TextButton(onClick = {
                    val ok = runCatching { Store.importJson(text) }.isSuccess
                    Toast.makeText(context, if (ok) "Backup restored" else "That file isn't a valid backup", Toast.LENGTH_LONG).show()
                    confirmImport = null
                    if (ok) nav.popBackStack()
                }) { Text("Replace", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { confirmImport = null }) { Text("Cancel") } },
        )
    }
}
