package com.austun.fitness.data

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json
import java.io.File

/** Single-user, on-device storage: the whole app state lives in one JSON file. */
object Store {
    val json = Json { ignoreUnknownKeys = true; encodeDefaults = true; prettyPrint = false }

    private lateinit var file: File
    lateinit var photoDir: File
        private set
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val writeLock = Mutex()
    private val _state = MutableStateFlow(AppData())
    val state: StateFlow<AppData> = _state.asStateFlow()
    val data: AppData get() = _state.value

    private var initialized = false

    fun init(context: Context) {
        if (initialized) return
        initialized = true
        file = File(context.filesDir, "fitness_data.json")
        photoDir = File(context.filesDir, "photos").apply { mkdirs() }
        if (file.exists()) {
            runCatching { _state.value = json.decodeFromString(AppData.serializer(), file.readText()) }
                .onFailure {
                    // Keep the unreadable file instead of silently overwriting it.
                    file.copyTo(File(context.filesDir, "fitness_data.corrupt.${System.currentTimeMillis()}.json"), true)
                }
        }
    }

    fun update(block: (AppData) -> AppData) {
        val next = block(_state.value)
        _state.value = next
        persist(next)
    }

    private fun persist(snapshot: AppData) {
        scope.launch {
            writeLock.withLock {
                val tmp = File(file.parentFile, file.name + ".tmp")
                tmp.writeText(json.encodeToString(AppData.serializer(), snapshot))
                if (!tmp.renameTo(file)) {
                    file.writeText(tmp.readText()); tmp.delete()
                }
            }
        }
    }

    fun exportJson(): String = json.encodeToString(AppData.serializer(), data)

    fun importJson(text: String) {
        val parsed = json.decodeFromString(AppData.serializer(), text)
        update { parsed }
    }

    // ---- convenience mutations ----

    fun addFood(entry: FoodEntry, save: SavedFood? = null) = update { d ->
        val saved = if (save == null) d.savedFoods else
            (listOf(save) + d.savedFoods.filterNot { it.name.equals(save.name, true) }).take(60)
        d.copy(foods = d.foods + entry, savedFoods = saved)
    }

    fun removeFood(id: String) = update { d -> d.copy(foods = d.foods.filterNot { it.id == id }) }

    fun allRecipes(d: AppData = data): List<Recipe> = Library.recipes + d.customRecipes

    fun recipe(id: String, d: AppData = data): Recipe? = allRecipes(d).firstOrNull { it.id == id }

    fun setPlanSlot(date: String, meal: String, recipeId: String?) = update { d ->
        val rest = d.plan.filterNot { it.date == date && it.meal == meal }
        d.copy(plan = if (recipeId == null) rest else rest + PlanSlot(date, meal, recipeId))
    }

    fun addBody(entry: BodyEntry) = update { d -> d.copy(body = (d.body + entry).sortedBy { it.date }) }

    fun removeBody(id: String) = update { d -> d.copy(body = d.body.filterNot { it.id == id }) }

    fun removePhoto(p: ProgressPhoto) {
        File(photoDir, p.file).delete()
        update { d -> d.copy(photos = d.photos.filterNot { it.id == p.id }) }
    }
}
