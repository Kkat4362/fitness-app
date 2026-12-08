@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.austun.fitness.ui

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.austun.fitness.data.AppData
import com.austun.fitness.data.Calc
import com.austun.fitness.data.Dates
import com.austun.fitness.data.FoodEntry
import com.austun.fitness.data.MEALS
import com.austun.fitness.data.Macros
import com.austun.fitness.data.PlanSlot
import com.austun.fitness.data.Recipe
import com.austun.fitness.data.Store
import com.austun.fitness.data.fmt0
import com.austun.fitness.data.newId
import com.austun.fitness.data.toDoubleLoose
import kotlin.math.abs
import kotlin.math.ceil

@Composable
fun MealsScreen(nav: NavHostController) {
    var tab by rememberSaveable { mutableStateOf(0) }
    Column(Modifier.fillMaxSize()) {
        ScreenTitle("Meals")
        PrimaryTabRow(selectedTabIndex = tab) {
            Tab(tab == 0, { tab = 0 }, text = { Text("Week plan") })
            Tab(tab == 1, { tab = 1 }, text = { Text("Recipes") })
        }
        if (tab == 0) WeekPlan(nav) else RecipeList(nav)
    }
}

// ---------------- Week plan ----------------

@Composable
private fun WeekPlan(nav: NavHostController) {
    val d by Store.state.collectAsState()
    var weekStart by rememberSaveable { mutableStateOf(Dates.weekStart(Dates.today())) }
    var picking by remember { mutableStateOf<Pair<String, String>?>(null) }
    val target = Calc.targets(d.profile).kcal
    val context = LocalContext.current
    val days = (0L..6L).map { Dates.shift(weekStart, it) }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            DateStepper(weekStart, { weekStart = Dates.weekStart(Dates.shift(it, if (it > weekStart) 6 else -6)) },
                label = "Week of ${Dates.short(weekStart)}")
        }
        item {
            FlowRow(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = {
                    val filled = autoFillWeek(d, days, target)
                    Toast.makeText(context, if (filled == 0) "Week is already full" else "Planned $filled meals", Toast.LENGTH_SHORT).show()
                }) { Icon(Icons.Filled.AutoAwesome, null); HSpace(4); Text("Auto-fill week") }
                OutlinedButton(onClick = { nav.navigate(Routes.shopping(weekStart)) }) {
                    Icon(Icons.Filled.ShoppingCart, null); HSpace(4); Text("Shopping list")
                }
                TextButton(onClick = { Store.update { s -> s.copy(plan = s.plan.filterNot { it.date in days }) } }) { Text("Clear week") }
            }
            Text("Auto-fill only fills empty slots and aims for your ${target} kcal target.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp))
        }
        items(days) { day ->
            val slots = d.plan.filter { it.date == day }
            val total = slots.mapNotNull { Store.recipe(it.recipeId, d)?.perServing }.fold(Macros()) { a, b -> a + b }
            SectionCard(Dates.dayName(day) + if (day == Dates.today()) "  • Today" else "", action = {
                Text("${fmt0(total.kcal)} / $target", style = MaterialTheme.typography.labelLarge,
                    color = if (total.kcal > 0 && abs(total.kcal - target) <= target * 0.1) GoodColor else MaterialTheme.colorScheme.onSurfaceVariant)
            }) {
                MEALS.forEach { meal ->
                    val slot = slots.firstOrNull { it.meal == meal }
                    val r = slot?.let { Store.recipe(it.recipeId, d) }
                    Row(Modifier.fillMaxWidth().clickable { picking = day to meal }.padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        Text(meal, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(0.3f))
                        Column(Modifier.weight(0.7f)) {
                            if (r == null) Text("+ Add", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            else {
                                Text(r.name, style = MaterialTheme.typography.bodyMedium)
                                Text("${fmt0(r.perServing.kcal)} kcal • P ${fmt0(r.perServing.protein)}",
                                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        if (r != null) IconButton(onClick = { Store.setPlanSlot(day, meal, null) }) { Icon(Icons.Filled.Close, "Remove") }
                    }
                }
            }
        }
    }

    picking?.let { (day, meal) ->
        RecipePickerDialog(meal, d, onDismiss = { picking = null }) { r ->
            Store.setPlanSlot(day, meal, r.id); picking = null
        }
    }
}

/** Fills empty slots of each day with the recipe combo that lands closest to the calorie target. */
private fun autoFillWeek(d: AppData, days: List<String>, target: Int): Int {
    val all = Store.allRecipes(d)
    val byCat = MEALS.associateWith { m -> all.filter { it.category == m } }
    val newSlots = mutableListOf<PlanSlot>()
    var prevDinner: String? = null
    for (day in days) {
        val existing = d.plan.filter { it.date == day }
        val empty = MEALS.filter { m -> existing.none { it.meal == m } && byCat[m].orEmpty().isNotEmpty() }
        if (empty.isEmpty()) continue
        val fixedKcal = existing.sumOf { Store.recipe(it.recipeId, d)?.perServing?.kcal ?: 0.0 }
        var best: List<Recipe>? = null
        var bestScore = Double.MAX_VALUE
        repeat(300) {
            val combo = empty.map { m -> byCat.getValue(m).random() }
            val kcal = fixedKcal + combo.sumOf { it.perServing.kcal }
            var score = abs(kcal - target)
            if (combo.any { it.category == "Dinner" && it.id == prevDinner }) score += 150 // avoid same dinner twice in a row
            if (score < bestScore) { bestScore = score; best = combo }
        }
        best?.forEachIndexed { i, r -> newSlots += PlanSlot(day, empty[i], r.id) }
        prevDinner = (existing.firstOrNull { it.meal == "Dinner" }?.recipeId) ?: best?.firstOrNull { it.category == "Dinner" }?.id
    }
    if (newSlots.isNotEmpty()) Store.update { it.copy(plan = it.plan + newSlots) }
    return newSlots.size
}

@Composable
private fun RecipePickerDialog(meal: String, d: AppData, onDismiss: () -> Unit, onPick: (Recipe) -> Unit) {
    var showAll by remember { mutableStateOf(false) }
    val list = Store.allRecipes(d).filter { showAll || it.category == meal }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Choose $meal") },
        text = {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(showAll, { showAll = it }); Text("Show all categories")
                }
                LazyColumn(Modifier.heightIn(max = 400.dp)) {
                    items(list) { r ->
                        Column(Modifier.fillMaxWidth().clickable { onPick(r) }.padding(vertical = 8.dp)) {
                            Text(r.name, style = MaterialTheme.typography.bodyLarge)
                            MacroLine(r.perServing)
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

// ---------------- Recipe list ----------------

@Composable
private fun RecipeList(nav: NavHostController) {
    val d by Store.state.collectAsState()
    var cat by rememberSaveable { mutableStateOf("All") }
    var query by rememberSaveable { mutableStateOf("") }
    var creating by remember { mutableStateOf(false) }
    val list = Store.allRecipes(d).filter {
        (cat == "All" || it.category == cat || (cat == "Mine" && it.custom)) &&
            (query.isBlank() || it.name.contains(query, true) || it.tags.any { t -> t.contains(query, true) })
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            ExtendedFloatingActionButton(onClick = { creating = true }, icon = { Icon(Icons.Filled.Add, null) },
                text = { Text("New recipe") })
        },
    ) { pad ->
        LazyColumn(Modifier.fillMaxSize().padding(pad), contentPadding = PaddingValues(bottom = 88.dp)) {
            item {
                Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                    OutlinedTextField(query, { query = it }, placeholder = { Text("Search recipes or tags") },
                        singleLine = true, modifier = Modifier.fillMaxWidth())
                    VSpace()
                    ChipRow(listOf("All") + MEALS + "Mine", cat, { cat = it })
                }
            }
            items(list, key = { it.id }) { r ->
                SectionCard(modifier = Modifier.clickable { nav.navigate(Routes.recipe(r.id)) }) {
                    Text(r.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(r.category, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        HSpace(); Icon(Icons.Filled.Timer, null, Modifier.padding(end = 2.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${r.minutes} min • serves ${r.servings}", style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    VSpace(4)
                    MacroLine(r.perServing)
                }
            }
            if (list.isEmpty()) item { Column(Modifier.padding(16.dp)) { EmptyHint("No recipes match.") } }
        }
    }

    if (creating) RecipeEditorDialog(onDismiss = { creating = false })
}

@Composable
private fun RecipeEditorDialog(onDismiss: () -> Unit) {
    var name by remember { mutableStateOf("") }
    var cat by remember { mutableStateOf("Dinner") }
    var servings by remember { mutableStateOf("1") }
    var minutes by remember { mutableStateOf("20") }
    var ingredients by remember { mutableStateOf("") }
    var steps by remember { mutableStateOf("") }
    var kcal by remember { mutableStateOf("") }
    var p by remember { mutableStateOf("") }
    var c by remember { mutableStateOf("") }
    var f by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New recipe") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(name, { name = it }, label = { Text("Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                VSpace(); MealChips(cat) { cat = it }; VSpace()
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NumberField("Servings", servings, { servings = it }, Modifier.weight(1f), decimal = false)
                    NumberField("Minutes", minutes, { minutes = it }, Modifier.weight(1f), decimal = false)
                }
                VSpace()
                Text("Per serving", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    NumberField("kcal", kcal, { kcal = it }, Modifier.weight(1f))
                    NumberField("P", p, { p = it }, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    NumberField("C", c, { c = it }, Modifier.weight(1f))
                    NumberField("F", f, { f = it }, Modifier.weight(1f))
                }
                VSpace()
                OutlinedTextField(ingredients, { ingredients = it }, label = { Text("Ingredients (one per line)") },
                    minLines = 3, modifier = Modifier.fillMaxWidth())
                VSpace()
                OutlinedTextField(steps, { steps = it }, label = { Text("Steps (one per line)") },
                    minLines = 3, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(enabled = name.isNotBlank() && (kcal.toDoubleLoose() ?: 0.0) > 0, onClick = {
                val r = Recipe(
                    id = "custom-" + newId(), name = name.trim(), category = cat,
                    servings = servings.toIntOrNull()?.coerceAtLeast(1) ?: 1,
                    minutes = minutes.toIntOrNull() ?: 0,
                    ingredients = ingredients.lines().map { it.trim() }.filter { it.isNotEmpty() },
                    steps = steps.lines().map { it.trim() }.filter { it.isNotEmpty() },
                    perServing = Macros(kcal.toDoubleLoose() ?: 0.0, p.toDoubleLoose() ?: 0.0, c.toDoubleLoose() ?: 0.0, f.toDoubleLoose() ?: 0.0),
                    tags = listOf("My recipe"), custom = true,
                )
                Store.update { it.copy(customRecipes = it.customRecipes + r) }
                onDismiss()
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

// ---------------- Recipe detail ----------------

@Composable
fun RecipeScreen(nav: NavHostController, id: String) {
    val d by Store.state.collectAsState()
    val r = Store.recipe(id, d)
    val context = LocalContext.current
    var logMeal by remember { mutableStateOf<String?>(null) }
    var planning by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 24.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp)) {
            IconButton(onClick = { nav.popBackStack() }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
            Text(r?.name ?: "Recipe", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f))
            if (r?.custom == true) IconButton(onClick = {
                Store.update { s -> s.copy(customRecipes = s.customRecipes.filterNot { it.id == id }, plan = s.plan.filterNot { it.recipeId == id }) }
                nav.popBackStack()
            }) { Icon(Icons.Filled.Delete, "Delete recipe") }
        }
        if (r == null) { Column(Modifier.padding(16.dp)) { EmptyHint("Recipe not found.") }; return@Column }

        FlowRow(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            SuggestionChip(onClick = {}, label = { Text(r.category) })
            SuggestionChip(onClick = {}, label = { Text("${r.minutes} min") })
            SuggestionChip(onClick = {}, label = { Text("Serves ${r.servings}") })
            r.tags.forEach { SuggestionChip(onClick = {}, label = { Text(it) }) }
        }
        SectionCard("Per serving") {
            Row(Modifier.fillMaxWidth()) {
                StatBlock(fmt0(r.perServing.kcal), "kcal", Modifier.weight(1f))
                StatBlock("${fmt0(r.perServing.protein)}g", "Protein", Modifier.weight(1f), ProteinColor)
                StatBlock("${fmt0(r.perServing.carbs)}g", "Carbs", Modifier.weight(1f), CarbColor)
                StatBlock("${fmt0(r.perServing.fat)}g", "Fat", Modifier.weight(1f), FatColor)
            }
            VSpace(12)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { logMeal = r.category }) { Text("Log 1 serving") }
                OutlinedButton(onClick = { planning = true }) { Text("Add to plan") }
            }
        }
        SectionCard("Ingredients") {
            if (r.servings > 1) Text("Makes ${r.servings} servings", style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            r.ingredients.forEach { Text("•  $it", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(vertical = 2.dp)) }
        }
        SectionCard("Steps") {
            r.steps.forEachIndexed { i, s ->
                Row(Modifier.padding(vertical = 4.dp)) {
                    Text("${i + 1}.", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(end = 8.dp))
                    Text(s, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }

    if (r != null && logMeal != null) {
        AlertDialog(
            onDismissRequest = { logMeal = null },
            title = { Text("Log ${r.name}") },
            text = { Column { Text("Today, 1 serving"); VSpace(); MealChips(logMeal!!) { logMeal = it } } },
            confirmButton = {
                Button(onClick = {
                    Store.addFood(FoodEntry(date = Dates.today(), meal = logMeal!!, name = r.name, amount = "1 serving",
                        macros = r.perServing, source = "recipe"))
                    Toast.makeText(context, "Logged to ${logMeal}", Toast.LENGTH_SHORT).show()
                    logMeal = null
                }) { Text("Log") }
            },
            dismissButton = { TextButton(onClick = { logMeal = null }) { Text("Cancel") } },
        )
    }

    if (r != null && planning) {
        var day by remember { mutableStateOf(Dates.today()) }
        var meal by remember { mutableStateOf(r.category) }
        val next7 = (0L..6L).map { Dates.shift(Dates.today(), it) }
        AlertDialog(
            onDismissRequest = { planning = false },
            title = { Text("Add to meal plan") },
            text = {
                Column {
                    ChipRow(next7, day, { day = it }, labels = { Dates.dayName(it) })
                    VSpace(12)
                    MealChips(meal) { meal = it }
                }
            },
            confirmButton = {
                Button(onClick = {
                    Store.setPlanSlot(day, meal, r.id)
                    Toast.makeText(context, "Planned for ${Dates.pretty(day)}", Toast.LENGTH_SHORT).show()
                    planning = false
                }) { Text("Add") }
            },
            dismissButton = { TextButton(onClick = { planning = false }) { Text("Cancel") } },
        )
    }
}

// ---------------- Shopping list ----------------

@Composable
fun ShoppingScreen(nav: NavHostController, weekStart: String) {
    val d by Store.state.collectAsState()
    val days = (0L..6L).map { Dates.shift(weekStart, it) }
    val counts = d.plan.filter { it.date in days }.groupingBy { it.recipeId }.eachCount()
    val recipes = counts.keys.mapNotNull { Store.recipe(it, d) }.sortedBy { MEALS.indexOf(it.category) }
    var checked by remember { mutableStateOf(setOf<String>()) }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp)) {
                IconButton(onClick = { nav.popBackStack() }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
                Column {
                    Text("Shopping list", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text("Week of ${Dates.short(weekStart)}", style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        if (recipes.isEmpty()) item { Column(Modifier.padding(16.dp)) { EmptyHint("No meals planned this week yet.") } }
        items(recipes, key = { it.id }) { r ->
            val needed = counts[r.id] ?: 0
            val batches = ceil(needed / r.servings.toDouble()).toInt().coerceAtLeast(1)
            SectionCard(r.name) {
                Text(
                    "$needed serving${if (needed == 1) "" else "s"} planned • " +
                        if (r.servings == 1) "buy for $needed" else "make $batches batch${if (batches == 1) "" else "es"} (serves ${r.servings} each)",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                r.ingredients.forEach { ing ->
                    val key = r.id + "|" + ing
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()
                        .clickable { checked = if (key in checked) checked - key else checked + key }) {
                        Checkbox(key in checked, { checked = if (it) checked + key else checked - key })
                        Text(ing, style = MaterialTheme.typography.bodyMedium,
                            color = if (key in checked) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
        }
    }
}
