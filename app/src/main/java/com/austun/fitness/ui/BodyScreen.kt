@file:OptIn(ExperimentalMaterial3Api::class)

package com.austun.fitness.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Compare
import androidx.compose.material.icons.filled.Image
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import com.austun.fitness.data.BodyEntry
import com.austun.fitness.data.Calc
import com.austun.fitness.data.Dates
import com.austun.fitness.data.ProgressPhoto
import com.austun.fitness.data.Store
import com.austun.fitness.data.Units
import com.austun.fitness.data.fmt1
import com.austun.fitness.data.newId
import com.austun.fitness.data.toDoubleLoose
import java.io.File

@Composable
fun BodyScreen() {
    val d by Store.state.collectAsState()
    val p = d.profile
    val context = LocalContext.current
    var adding by remember { mutableStateOf(false) }
    var showHowTo by remember { mutableStateOf(false) }
    var pose by remember { mutableStateOf("Front") }
    var pendingFile by remember { mutableStateOf<File?>(null) }
    var viewing by remember { mutableStateOf<ProgressPhoto?>(null) }
    var compareMode by remember { mutableStateOf(false) }
    val compareSel = remember { mutableStateListOf<ProgressPhoto>() }
    var comparing by remember { mutableStateOf(false) }

    val takePhoto = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val f = pendingFile
        if (f != null) {
            if (ok && f.exists() && f.length() > 0) {
                Store.update { s -> s.copy(photos = s.photos + ProgressPhoto(date = Dates.today(), pose = pose, file = f.name)) }
            } else f.delete()
        }
        pendingFile = null
    }
    val importPhoto = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri != null) {
            val f = File(Store.photoDir, "${newId()}.jpg")
            runCatching {
                context.contentResolver.openInputStream(uri)!!.use { input -> f.outputStream().use { input.copyTo(it) } }
                Store.update { s -> s.copy(photos = s.photos + ProgressPhoto(date = Dates.today(), pose = pose, file = f.name)) }
            }
        }
    }

    val latestBf = d.body.lastOrNull { it.bodyFat != null }
    val latestWeight = d.body.lastOrNull { it.weightKg != null }?.weightKg ?: p.weightKg

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 24.dp)) {
        ScreenTitle("Body", "Body fat via the U.S. Navy tape-measure method")

        SectionCard {
            val latestBfValue = latestBf?.bodyFat
            if (latestBf == null || latestBfValue == null) {
                Text("No body fat reading yet", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text("Grab a soft tape measure. You'll need your neck and waist" + if (p.sex == "female") " and hips." else ".",
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                val bf: Double = latestBfValue
                val w = latestBf.weightKg ?: latestWeight
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("${fmt1(bf)}%", style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold, color = Teal)
                        Text(Calc.bodyFatCategory(p.sex, bf), style = MaterialTheme.typography.titleSmall)
                        Text("Measured ${Dates.pretty(latestBf.date)}", style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("Lean ${Units.weight(w * (1 - bf / 100), p.imperial)}", style = MaterialTheme.typography.bodyMedium)
                        Text("Fat ${Units.weight(w * bf / 100, p.imperial)}", style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            VSpace(12)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { adding = true }) { Text("Add measurement") }
                TextButton(onClick = { showHowTo = !showHowTo }) { Text(if (showHowTo) "Hide tips" else "How to measure") }
            }
            if (showHowTo) {
                VSpace()
                listOf(
                    "Measure in the morning before eating, standing relaxed. Same time each week gives the cleanest trend.",
                    "Neck: just below the Adam's apple, tape sloping slightly down toward the front.",
                    if (p.sex == "female") "Waist: at the narrowest point, usually just above the belly button." else "Waist: horizontally at the belly button. Don't suck in.",
                    if (p.sex == "female") "Hips: at the widest point of the buttocks." else null,
                    "Tape snug but not pressing into skin. Take each one twice and use the average.",
                    "Expect roughly ±3–4% accuracy vs a DEXA scan. It's best for tracking your trend over time.",
                ).filterNotNull().forEach { Text("•  $it", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(vertical = 2.dp)) }
            }
        }

        val bfPoints = d.body.filter { it.bodyFat != null }.map { it.date to it.bodyFat!! }
        val wPoints = d.body.filter { it.weightKg != null }.map { it.date to Units.fromKg(it.weightKg!!, p.imperial) }
        SectionCard("Body fat trend") { TrendChart(bfPoints, Teal, "%") }
        SectionCard("Weight trend") { TrendChart(wPoints, GoodColor, Units.weightUnit(p.imperial)) }

        // ---- progress photos ----
        SectionCard("Progress photos", action = {
            if (d.photos.size >= 2) TextButton(onClick = { compareMode = !compareMode; compareSel.clear() }) {
                Icon(Icons.Filled.Compare, null); HSpace(4); Text(if (compareMode) "Cancel" else "Compare")
            }
        }) {
            Text("Use the same spot, lighting and pose each time so photos line up.", style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            VSpace()
            ChipRow(listOf("Front", "Side", "Back"), pose, { pose = it })
            VSpace()
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = {
                    val f = File(Store.photoDir, "${newId()}.jpg")
                    pendingFile = f
                    takePhoto.launch(FileProvider.getUriForFile(context, "${context.packageName}.files", f))
                }) { Icon(Icons.Filled.CameraAlt, null); HSpace(4); Text("Take $pose") }
                OutlinedButton(onClick = {
                    importPhoto.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }) { Icon(Icons.Filled.Image, null); HSpace(4); Text("Import") }
            }
            if (compareMode) {
                VSpace()
                Text("Pick 2 photos to compare (${compareSel.size}/2)", color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.labelLarge)
            }
            d.photos.groupBy { it.date }.toSortedMap(compareByDescending { it }).forEach { (date, photos) ->
                VSpace(12)
                Text(Dates.pretty(date), style = MaterialTheme.typography.labelLarge)
                VSpace(4)
                photos.chunked(3).forEach { row ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        row.forEach { ph ->
                            val sel = ph in compareSel
                            Box(Modifier.weight(1f).aspectRatio(0.75f).clip(RoundedCornerShape(8.dp))
                                .then(if (sel) Modifier.border(BorderStroke(3.dp, Teal), RoundedCornerShape(8.dp)) else Modifier)
                                .clickable {
                                    if (compareMode) {
                                        if (sel) compareSel.remove(ph) else if (compareSel.size < 2) compareSel.add(ph)
                                        if (compareSel.size == 2) comparing = true
                                    } else viewing = ph
                                }) {
                                AsyncImage(File(Store.photoDir, ph.file), ph.pose, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                                Text(ph.pose, style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.align(Alignment.BottomStart).padding(4.dp))
                            }
                        }
                        repeat(3 - row.size) { Box(Modifier.weight(1f)) }
                    }
                }
            }
            if (d.photos.isEmpty()) EmptyHint("No photos yet. Photos stay private on this phone.")
        }

        // ---- history ----
        SectionCard("Measurement history") {
            if (d.body.isEmpty()) EmptyHint("No measurements yet.")
            d.body.asReversed().forEach { e ->
                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(Dates.pretty(e.date), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        val parts = listOfNotNull(
                            e.weightKg?.let { Units.weight(it, p.imperial) },
                            e.bodyFat?.let { "${fmt1(it)}% BF" },
                            e.waistCm?.let { "waist ${Units.length(it, p.imperial)}" },
                            e.neckCm?.let { "neck ${Units.length(it, p.imperial)}" },
                            e.hipCm?.let { "hips ${Units.length(it, p.imperial)}" },
                        )
                        Text(parts.joinToString(" • "), style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = { Store.removeBody(e.id) }) { Icon(Icons.Filled.Close, "Delete") }
                }
            }
        }
    }

    if (adding) MeasurementDialog(onDismiss = { adding = false })

    viewing?.let { ph ->
        Dialog(onDismissRequest = { viewing = null }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            Column(Modifier.fillMaxSize().padding(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("${ph.pose} • ${Dates.pretty(ph.date)}", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                    TextButton(onClick = { Store.removePhoto(ph); viewing = null }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
                    IconButton(onClick = { viewing = null }) { Icon(Icons.Filled.Close, "Close") }
                }
                AsyncImage(File(Store.photoDir, ph.file), ph.pose, Modifier.fillMaxWidth().weight(1f), contentScale = ContentScale.Fit)
            }
        }
    }

    if (comparing && compareSel.size == 2) {
        val (a, b) = compareSel.sortedBy { it.date }
        Dialog(onDismissRequest = { comparing = false; compareMode = false; compareSel.clear() },
            properties = DialogProperties(usePlatformDefaultWidth = false)) {
            Column(Modifier.fillMaxSize().padding(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Compare", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                    IconButton(onClick = { comparing = false; compareMode = false; compareSel.clear() }) { Icon(Icons.Filled.Close, "Close") }
                }
                Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf(a, b).forEach { ph ->
                        Column(Modifier.weight(1f).fillMaxSize()) {
                            AsyncImage(File(Store.photoDir, ph.file), ph.pose, Modifier.fillMaxWidth().weight(1f), contentScale = ContentScale.Fit)
                            Text("${Dates.pretty(ph.date)} • ${ph.pose}", style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.align(Alignment.CenterHorizontally).padding(4.dp))
                            val bf = Store.data.body.lastOrNull { it.date <= ph.date && it.bodyFat != null }?.bodyFat
                            if (bf != null) Text("${fmt1(bf)}% body fat", style = MaterialTheme.typography.labelSmall, color = Teal,
                                modifier = Modifier.align(Alignment.CenterHorizontally))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MeasurementDialog(onDismiss: () -> Unit) {
    val p = Store.data.profile
    val imp = p.imperial
    val lu = Units.lengthUnit(imp)
    val last = Store.data.body.lastOrNull()
    fun pre(cm: Double?) = cm?.let { fmt1(Units.fromCm(it, imp)) } ?: ""
    var weight by remember { mutableStateOf(fmt1(Units.fromKg(last?.weightKg ?: p.weightKg, imp))) }
    var neck by remember { mutableStateOf(pre(last?.neckCm)) }
    var waist by remember { mutableStateOf(pre(last?.waistCm)) }
    var hip by remember { mutableStateOf(pre(last?.hipCm)) }

    val neckCm = neck.toDoubleLoose()?.let { Units.toCm(it, imp) }
    val waistCm = waist.toDoubleLoose()?.let { Units.toCm(it, imp) }
    val hipCm = hip.toDoubleLoose()?.let { Units.toCm(it, imp) }
    val bf = Calc.navyBodyFat(p.sex, p.heightCm, neckCm, waistCm, hipCm)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New measurement") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                NumberField("Weight", weight, { weight = it }, Modifier.fillMaxWidth(), Units.weightUnit(imp))
                VSpace()
                NumberField("Neck", neck, { neck = it }, Modifier.fillMaxWidth(), lu)
                VSpace()
                NumberField(if (p.sex == "female") "Waist (narrowest)" else "Waist (at navel)", waist, { waist = it }, Modifier.fillMaxWidth(), lu)
                if (p.sex == "female") { VSpace(); NumberField("Hips (widest)", hip, { hip = it }, Modifier.fillMaxWidth(), lu) }
                VSpace(12)
                Text("Using height ${Units.height(p.heightCm, imp)} and sex from Settings.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                VSpace()
                if (bf != null) Text("Body fat: ${fmt1(bf)}% (${Calc.bodyFatCategory(p.sex, bf)})",
                    style = MaterialTheme.typography.titleMedium, color = Teal, fontWeight = FontWeight.Bold)
                else if (neck.isNotBlank() && waist.isNotBlank())
                    Text("Those measurements don't add up. Waist should be bigger than neck.", color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall)
                else Text("Enter tape measurements for a body fat estimate (weight alone is fine too).",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        confirmButton = {
            val wKg = weight.toDoubleLoose()?.let { Units.toKg(it, imp) }
            Button(enabled = wKg != null || bf != null, onClick = {
                Store.addBody(BodyEntry(date = Dates.today(), weightKg = wKg, neckCm = neckCm, waistCm = waistCm,
                    hipCm = if (p.sex == "female") hipCm else null, bodyFat = bf))
                if (wKg != null) Store.update { it.copy(profile = it.profile.copy(weightKg = wKg)) }
                onDismiss()
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
