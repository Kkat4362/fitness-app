@file:OptIn(ExperimentalMaterial3Api::class)

package com.austun.fitness.ui

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.navigation.NavHostController
import coil.compose.AsyncImage
import com.austun.fitness.data.Calc
import com.austun.fitness.data.Dates
import com.austun.fitness.data.FoodEntry
import com.austun.fitness.data.MEALS
import com.austun.fitness.data.Macros
import com.austun.fitness.data.SavedFood
import com.austun.fitness.data.Store
import com.austun.fitness.data.fmt0
import com.austun.fitness.data.fmt1
import com.austun.fitness.data.toDoubleLoose
import com.austun.fitness.net.ClaudeApi
import com.austun.fitness.net.FoodApi
import com.austun.fitness.net.FoodItem
import com.austun.fitness.net.MealAnalysis
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.io.File

// ======================= Food diary =======================

@Composable
fun FoodScreen(nav: NavHostController) {
    val d by Store.state.collectAsState()
    var date by rememberSaveable { mutableStateOf(Dates.today()) }
    val targets = Calc.targets(d.profile)
    val dayFoods = d.foods.filter { it.date == date }
    val totals = Calc.totals(dayFoods)

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
        item { ScreenTitle("Food diary") }
        item { DateStepper(date, { date = it }) }
        item {
            SectionCard {
                Row(Modifier.fillMaxWidth()) {
                    StatBlock(fmt0(totals.kcal), "Eaten", Modifier.weight(1f))
                    StatBlock("${targets.kcal}", "Target", Modifier.weight(1f))
                    val left = targets.kcal - totals.kcal
                    StatBlock(fmt0(left), if (left >= 0) "Left" else "Over", Modifier.weight(1f),
                        if (left >= 0) Teal else MaterialTheme.colorScheme.error)
                }
                VSpace()
                MacroBar("Protein", totals.protein, targets.protein, ProteinColor)
                MacroBar("Carbs", totals.carbs, targets.carbs, CarbColor)
                MacroBar("Fat", totals.fat, targets.fat, FatColor)
            }
        }
        MEALS.forEach { meal ->
            val entries = dayFoods.filter { it.meal == meal }
            item(key = meal) {
                SectionCard(meal, action = {
                    Text("${fmt0(Calc.totals(entries).kcal)} kcal", style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    IconButton(onClick = { nav.navigate(Routes.addFood(date, meal)) }) { Icon(Icons.Filled.Add, "Add to $meal") }
                }) {
                    if (entries.isEmpty()) EmptyHint("Nothing logged")
                    entries.forEach { e ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(e.name, style = MaterialTheme.typography.bodyLarge, maxLines = 2)
                                if (e.amount.isNotBlank()) Text(e.amount, style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                                MacroLine(e.macros)
                            }
                            IconButton(onClick = { Store.removeFood(e.id) }) { Icon(Icons.Filled.Close, "Remove") }
                        }
                    }
                }
            }
        }
    }
}

// ======================= Portion picker =======================

/** Anything that can be logged with an amount. */
data class Portionable(
    val name: String,
    val per100g: Macros?,
    val perServing: Macros?,
    val servingGrams: Double?,
    val servingLabel: String?,
    val source: String,
)

fun FoodItem.toPortionable() = Portionable(
    name = if (brand.isBlank()) name else "$name ($brand)",
    per100g = per100g,
    perServing = servingGrams?.let { per100g * (it / 100.0) },
    servingGrams = servingGrams,
    servingLabel = servingLabel,
    source = source,
)

fun SavedFood.toPortionable() = Portionable(name, per100g, perServing, servingGrams, null, source)

@Composable
fun PortionDialog(
    item: Portionable,
    initialMeal: String,
    date: String,
    onDismiss: () -> Unit,
    onLogged: () -> Unit,
) {
    val canGrams = item.per100g != null
    val canServ = item.perServing != null
    var useGrams by remember { mutableStateOf(!canServ) }
    var amount by remember { mutableStateOf(if (!canServ) "100" else "1") }
    var meal by remember { mutableStateOf(initialMeal) }
    val a = amount.toDoubleLoose() ?: 0.0
    val macros = when {
        useGrams && item.per100g != null -> item.per100g * (a / 100.0)
        item.perServing != null -> item.perServing * a
        else -> Macros()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(item.name, maxLines = 3) },
        text = {
            Column {
                if (canGrams && canServ) {
                    ChipRow(listOf("Servings", "Grams"), if (useGrams) "Grams" else "Servings", {
                        useGrams = it == "Grams"; amount = if (useGrams) fmt0(item.servingGrams ?: 100.0) else "1"
                    })
                    VSpace()
                }
                NumberField(
                    if (useGrams) "Amount" else "Servings", amount, { amount = it },
                    Modifier.fillMaxWidth(), suffix = if (useGrams) "g" else "×",
                )
                if (!useGrams && item.servingLabel != null) Text("1 serving = ${item.servingLabel}",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                VSpace(12)
                MacroLine(macros)
                VSpace(12)
                MealChips(meal) { meal = it }
            }
        },
        confirmButton = {
            Button(enabled = a > 0, onClick = {
                val amtLabel = if (useGrams) "${fmt0(a)} g" else "${fmt1(a)} serving" + if (a == 1.0) "" else "s"
                Store.addFood(
                    FoodEntry(date = date, meal = meal, name = item.name, amount = amtLabel, macros = macros, source = item.source),
                    SavedFood(item.name, item.per100g, item.perServing, item.servingGrams, item.source),
                )
                onLogged()
            }) { Text("Add") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

// ======================= Add food =======================

@Composable
fun AddFoodScreen(nav: NavHostController, date: String, initialMeal: String) {
    val tabs = listOf("Search", "Recent", "Scan", "AI photo", "Manual")
    var tab by rememberSaveable { mutableStateOf(0) }
    var meal by rememberSaveable { mutableStateOf(initialMeal) }
    var portion by remember { mutableStateOf<Portionable?>(null) }
    val context = LocalContext.current
    val done: () -> Unit = {
        portion = null
        Toast.makeText(context, "Added to $meal", Toast.LENGTH_SHORT).show()
    }

    Column(Modifier.fillMaxSize()) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp)) {
            IconButton(onClick = { nav.popBackStack() }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
            Column(Modifier.weight(1f)) {
                Text("Add food", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(Dates.pretty(date), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Column(Modifier.padding(horizontal = 16.dp)) { MealChips(meal) { meal = it } }
        PrimaryScrollableTabRow(selectedTabIndex = tab, edgePadding = 8.dp) {
            tabs.forEachIndexed { i, t -> Tab(selected = tab == i, onClick = { tab = i }, text = { Text(t) }) }
        }
        when (tab) {
            0 -> SearchTab { portion = it }
            1 -> RecentTab { portion = it }
            2 -> ScanTab { portion = it }
            3 -> AiPhotoTab(date, meal)
            4 -> ManualTab(date, meal)
        }
    }

    portion?.let { p -> PortionDialog(p, meal, date, onDismiss = { portion = null }, onLogged = done) }
}

@Composable
private fun SearchTab(onPick: (Portionable) -> Unit) {
    val d by Store.state.collectAsState()
    var query by rememberSaveable { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val results = remember { mutableStateListOf<FoodItem>() }
    val scope = rememberCoroutineScope()

    fun run() {
        if (query.isBlank()) return
        loading = true; error = null
        scope.launch {
            val (items, err) = FoodApi.search(query.trim(), d.profile.usdaKey)
            results.clear(); results.addAll(items); error = err; loading = false
        }
    }

    Column(Modifier.fillMaxSize()) {
        OutlinedTextField(
            value = query, onValueChange = { query = it },
            placeholder = { Text("e.g. chicken breast, Chobani") },
            leadingIcon = { Icon(Icons.Filled.Search, null) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { run() }),
            modifier = Modifier.fillMaxWidth().padding(16.dp),
        )
        if (loading) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) { CircularProgressIndicator() }
        error?.let { Text(it, Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.onSurfaceVariant) }
        LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
            items(results) { f ->
                Column(Modifier.fillMaxWidth().clickable { onPick(f.toPortionable()) }.padding(horizontal = 16.dp, vertical = 10.dp)) {
                    Text(f.name, style = MaterialTheme.typography.bodyLarge, maxLines = 2)
                    val sub = listOfNotNull(f.brand.ifBlank { null }, if (f.source == "usda") "USDA" else "Open Food Facts").joinToString(" • ")
                    Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row { Text("per 100 g: ", style = MaterialTheme.typography.bodySmall); MacroLine(f.per100g) }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
        }
    }
}

@Composable
private fun RecentTab(onPick: (Portionable) -> Unit) {
    val d by Store.state.collectAsState()
    if (d.savedFoods.isEmpty()) {
        Column(Modifier.padding(16.dp)) { EmptyHint("Foods you log will show up here for quick re-adding.") }
        return
    }
    LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
        items(d.savedFoods) { f ->
            Row(Modifier.fillMaxWidth().clickable { onPick(f.toPortionable()) }.padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(f.name, style = MaterialTheme.typography.bodyLarge, maxLines = 2)
                    if (f.perServing != null) Row { Text("per serving: ", style = MaterialTheme.typography.bodySmall); MacroLine(f.perServing) }
                    else if (f.per100g != null) Row { Text("per 100 g: ", style = MaterialTheme.typography.bodySmall); MacroLine(f.per100g) }
                }
                IconButton(onClick = { Store.update { s -> s.copy(savedFoods = s.savedFoods - f) } }) { Icon(Icons.Filled.Close, "Forget") }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
    }
}

@Composable
private fun ScanTab(onPick: (Portionable) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var status by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }

    fun scan() {
        val options = GmsBarcodeScannerOptions.Builder()
            .setBarcodeFormats(Barcode.FORMAT_EAN_13, Barcode.FORMAT_EAN_8, Barcode.FORMAT_UPC_A, Barcode.FORMAT_UPC_E)
            .enableAutoZoom()
            .build()
        scope.launch {
            busy = true; status = null
            try {
                val code = GmsBarcodeScanning.getClient(context, options).startScan().await().rawValue
                if (code.isNullOrBlank()) { status = "Couldn't read that barcode."; return@launch }
                status = "Looking up $code…"
                val item = FoodApi.barcode(code)
                if (item == null) status = "Barcode $code isn't in Open Food Facts yet. Try Search or Manual."
                else { status = null; onPick(item.toPortionable()) }
            } catch (e: Exception) {
                status = if (e.message?.contains("cancel", true) == true) null else "Scanner error: ${e.message}"
            } finally { busy = false }
        }
    }

    Column(Modifier.fillMaxSize().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(Icons.Filled.QrCodeScanner, null, Modifier.size(72.dp), tint = Teal)
        VSpace(12)
        Text("Scan the barcode on a package to pull its nutrition facts from Open Food Facts.",
            style = MaterialTheme.typography.bodyMedium)
        VSpace(16)
        Button(onClick = { scan() }, enabled = !busy) { Text("Scan barcode") }
        if (busy) { VSpace(); CircularProgressIndicator() }
        status?.let { VSpace(); Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant) }
    }
}

@Composable
private fun AiPhotoTab(date: String, meal: String) {
    val context = LocalContext.current
    val d by Store.state.collectAsState()
    val scope = rememberCoroutineScope()
    var photo by remember { mutableStateOf<Uri?>(null) }
    var pending by remember { mutableStateOf<Uri?>(null) }
    var hint by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var result by remember { mutableStateOf<MealAnalysis?>(null) }
    val selected = remember { mutableStateListOf<Int>() }
    var portion by remember { mutableStateOf("1") }

    val takePicture = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        if (ok) { photo = pending; result = null; error = null }
    }
    val pickImage = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) { photo = uri; result = null; error = null }
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        if (d.profile.claudeKey.isBlank()) {
            SectionCard("Needs a Claude API key", modifier = Modifier.padding(0.dp)) {
                Text("AI meal photos use the Claude API. Add your key in Settings (from console.anthropic.com). Each photo costs about a cent or two.",
                    style = MaterialTheme.typography.bodyMedium)
            }
            return@Column
        }
        Text("Snap your plate and Claude will estimate each item. Estimates can be off by 20% or more, so adjust anything that looks wrong.",
            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        VSpace(12)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = {
                val f = File(context.cacheDir, "meal_${System.currentTimeMillis()}.jpg")
                val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", f)
                pending = uri
                takePicture.launch(uri)
            }) { Icon(Icons.Filled.CameraAlt, null); HSpace(4); Text("Take photo") }
            OutlinedButton(onClick = {
                pickImage.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            }) { Icon(Icons.Filled.Image, null); HSpace(4); Text("Gallery") }
        }
        photo?.let { uri ->
            VSpace(12)
            AsyncImage(model = uri, contentDescription = "Meal photo", modifier = Modifier.fillMaxWidth().height(220.dp))
            VSpace(8)
            OutlinedTextField(hint, { hint = it }, label = { Text("Optional details (e.g. \"cooked in butter\", \"large plate\")") },
                modifier = Modifier.fillMaxWidth())
            VSpace(8)
            Button(enabled = !busy, onClick = {
                busy = true; error = null
                scope.launch {
                    try {
                        val r = ClaudeApi.analyzeMeal(context, uri, d.profile.claudeKey, d.profile.claudeModel, hint)
                        result = r; selected.clear(); selected.addAll(r.items.indices); portion = "1"
                        if (r.items.isEmpty()) error = r.notes.ifBlank { "No food found in the photo." }
                    } catch (e: Exception) {
                        error = e.message ?: "Something went wrong."
                    } finally { busy = false }
                }
            }) { Text(if (busy) "Analyzing…" else "Estimate nutrition") }
            if (busy) { VSpace(); CircularProgressIndicator() }
        }
        error?.let { VSpace(); Text(it, color = MaterialTheme.colorScheme.error) }

        val r = result
        if (r != null && r.items.isNotEmpty()) {
            VSpace(12)
            Text("Estimate", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            r.items.forEachIndexed { i, item ->
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Checkbox(checked = i in selected, onCheckedChange = { if (it) selected.add(i) else selected.remove(i) })
                    Column(Modifier.weight(1f)) {
                        Text(item.name + (item.grams?.let { " • ~${fmt0(it)} g" } ?: ""), style = MaterialTheme.typography.bodyLarge)
                        MacroLine(item.macros)
                    }
                }
            }
            if (r.notes.isNotBlank()) Text(r.notes, style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
            VSpace()
            NumberField("Portion multiplier (ate half = 0.5)", portion, { portion = it }, Modifier.fillMaxWidth(), suffix = "×")
            val mult = portion.toDoubleLoose() ?: 1.0
            val total = selected.map { r.items[it].macros }.fold(Macros()) { a, b -> a + b } * mult
            VSpace()
            Row(verticalAlignment = Alignment.CenterVertically) { Text("Total: "); MacroLine(total) }
            VSpace()
            Button(enabled = selected.isNotEmpty() && mult > 0, onClick = {
                selected.sorted().forEach { i ->
                    val it = r.items[i]
                    Store.addFood(FoodEntry(date = date, meal = meal, name = it.name,
                        amount = (it.grams?.let { g -> "~${fmt0(g * mult)} g" } ?: "${fmt1(mult)}×") + " (AI estimate)",
                        macros = it.macros * mult, source = "ai"))
                }
                Toast.makeText(context, "Added ${selected.size} item(s) to $meal", Toast.LENGTH_SHORT).show()
                result = null; photo = null; hint = ""
            }) { Text("Add ${selected.size} item(s) to $meal") }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun ManualTab(date: String, meal: String) {
    val context = LocalContext.current
    var name by remember { mutableStateOf("") }
    var kcal by remember { mutableStateOf("") }
    var p by remember { mutableStateOf("") }
    var c by remember { mutableStateOf("") }
    var f by remember { mutableStateOf("") }
    var save by remember { mutableStateOf(true) }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        OutlinedTextField(name, { name = it }, label = { Text("Food name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        VSpace()
        NumberField("Calories", kcal, { kcal = it }, Modifier.fillMaxWidth(), "kcal")
        VSpace()
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NumberField("Protein", p, { p = it }, Modifier.weight(1f), "g")
            NumberField("Carbs", c, { c = it }, Modifier.weight(1f), "g")
            NumberField("Fat", f, { f = it }, Modifier.weight(1f), "g")
        }
        VSpace()
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(save, { save = it }); Text("Save to Recent for next time")
        }
        val pv = p.toDoubleLoose() ?: 0.0; val cv = c.toDoubleLoose() ?: 0.0; val fv = f.toDoubleLoose() ?: 0.0
        val kv = kcal.toDoubleLoose() ?: (pv * 4 + cv * 4 + fv * 9)
        if (kcal.isBlank() && (pv + cv + fv) > 0) Text("Calories will be calculated from macros: ${fmt0(kv)} kcal",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        VSpace(12)
        Button(enabled = name.isNotBlank() && kv > 0, onClick = {
            val m = Macros(kv, pv, cv, fv)
            Store.addFood(
                FoodEntry(date = date, meal = meal, name = name.trim(), amount = "1 serving", macros = m),
                if (save) SavedFood(name.trim(), perServing = m) else null,
            )
            Toast.makeText(context, "Added to $meal", Toast.LENGTH_SHORT).show()
            name = ""; kcal = ""; p = ""; c = ""; f = ""
        }) { Text("Add to $meal") }
    }
}
