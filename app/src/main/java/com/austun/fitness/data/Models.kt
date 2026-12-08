package com.austun.fitness.data

import kotlinx.serialization.Serializable
import java.util.UUID

fun newId(): String = UUID.randomUUID().toString()

/** All body values are stored metric (kg / cm) and converted for display. */
@Serializable
data class Profile(
    val name: String = "",
    val sex: String = "male",          // "male" | "female"
    val age: Int = 25,
    val heightCm: Double = 178.0,
    val weightKg: Double = 80.0,
    val activity: Double = 1.55,        // TDEE multiplier
    val goal: String = "maintain",      // "cut" | "maintain" | "bulk"
    val customKcal: Int? = null,        // overrides the computed calorie target
    val imperial: Boolean = true,
    val claudeKey: String = "",
    val claudeModel: String = "claude-sonnet-5-5",
    val usdaKey: String = "",
    val setupDone: Boolean = false,
)

@Serializable
data class Macros(
    val kcal: Double = 0.0,
    val protein: Double = 0.0,
    val carbs: Double = 0.0,
    val fat: Double = 0.0,
) {
    operator fun plus(o: Macros) = Macros(kcal + o.kcal, protein + o.protein, carbs + o.carbs, fat + o.fat)
    operator fun times(f: Double) = Macros(kcal * f, protein * f, carbs * f, fat * f)
}

@Serializable
data class FoodEntry(
    val id: String = newId(),
    val date: String,                   // yyyy-MM-dd
    val meal: String,                   // Breakfast | Lunch | Dinner | Snack
    val name: String,
    val amount: String = "",            // human readable, e.g. "150 g" or "1 serving"
    val macros: Macros,
    val source: String = "manual",      // manual | usda | off | barcode | ai | recipe
)

/** A food the user has logged before, kept so it can be re-added in one tap. */
@Serializable
data class SavedFood(
    val name: String,
    val per100g: Macros? = null,
    val perServing: Macros? = null,
    val servingGrams: Double? = null,
    val source: String = "manual",
)

@Serializable
data class Recipe(
    val id: String,
    val name: String,
    val category: String,               // Breakfast | Lunch | Dinner | Snack
    val servings: Int,
    val minutes: Int,
    val ingredients: List<String>,
    val steps: List<String>,
    val perServing: Macros,
    val tags: List<String> = emptyList(),
    val custom: Boolean = false,
)

@Serializable
data class PlanSlot(
    val date: String,
    val meal: String,
    val recipeId: String,
)

@Serializable
data class PlannedExercise(
    val name: String,
    val sets: Int,
    val reps: String,                   // "8-12", "30 sec", "10 min"
    val restSec: Int = 90,
    val alt: String = "",               // swap if the machine is taken
    val tip: String = "",
)

@Serializable
data class WorkoutDay(
    val name: String,
    val focus: String,
    val exercises: List<PlannedExercise>,
)

@Serializable
data class WorkoutPlan(
    val id: String,
    val name: String,
    val gym: String,                    // "Planet Fitness" | "Home"
    val level: String,
    val daysPerWeek: Int,
    val description: String,
    val days: List<WorkoutDay>,
)

@Serializable
data class SetLog(
    val reps: String = "",
    val weight: String = "",            // as typed, in the user's display unit
    val done: Boolean = false,
)

@Serializable
data class ExerciseLog(
    val name: String,
    val target: String,
    val restSec: Int,
    val alt: String = "",
    val tip: String = "",
    val sets: List<SetLog>,
)

@Serializable
data class WorkoutSession(
    val id: String = newId(),
    val date: String,
    val startedAt: Long = System.currentTimeMillis(),
    val finishedAt: Long? = null,
    val planId: String,
    val planName: String,
    val dayName: String,
    val exercises: List<ExerciseLog>,
    val notes: String = "",
    val weightUnit: String = "lb",
    val advancesPlan: Boolean = true,
)

@Serializable
data class BodyEntry(
    val id: String = newId(),
    val date: String,
    val weightKg: Double? = null,
    val neckCm: Double? = null,
    val waistCm: Double? = null,
    val hipCm: Double? = null,
    val bodyFat: Double? = null,
)

@Serializable
data class ProgressPhoto(
    val id: String = newId(),
    val date: String,
    val pose: String,                   // Front | Side | Back
    val file: String,                   // file name inside filesDir/photos
)

@Serializable
data class AppData(
    val profile: Profile = Profile(),
    val foods: List<FoodEntry> = emptyList(),
    val savedFoods: List<SavedFood> = emptyList(),
    val customRecipes: List<Recipe> = emptyList(),
    val plan: List<PlanSlot> = emptyList(),
    val activePlanId: String? = null,
    val nextDayIndex: Int = 0,
    val activeSession: WorkoutSession? = null,
    val sessions: List<WorkoutSession> = emptyList(),
    val body: List<BodyEntry> = emptyList(),
    val photos: List<ProgressPhoto> = emptyList(),
    val soreUntil: Map<String, Long> = emptyMap(),   // muscle -> manually marked sore until
    val freshSince: Map<String, Long> = emptyMap(),  // muscle -> marked "feels fine" at
)

val MEALS = listOf("Breakfast", "Lunch", "Dinner", "Snack")
