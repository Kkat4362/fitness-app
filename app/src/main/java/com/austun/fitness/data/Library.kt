package com.austun.fitness.data

/** Built-in recipes and workout plans. Macros are per serving and are estimates. */
object Library {

    private fun r(
        id: String, name: String, cat: String, servings: Int, minutes: Int,
        kcal: Int, p: Int, c: Int, f: Int, tags: List<String>,
        ingredients: List<String>, steps: List<String>,
    ) = Recipe(id, name, cat, servings, minutes, ingredients, steps,
        Macros(kcal.toDouble(), p.toDouble(), c.toDouble(), f.toDouble()), tags)

    val recipes: List<Recipe> = listOf(
        // ---------- Breakfast ----------
        r("parfait", "Greek Yogurt Protein Parfait", "Breakfast", 1, 5, 320, 26, 42, 5,
            listOf("High protein", "No cook"),
            listOf("1 cup nonfat plain Greek yogurt", "½ cup mixed berries", "30 g granola", "1 tsp honey"),
            listOf("Spoon half the yogurt into a bowl or jar.", "Layer half the berries and granola.", "Repeat the layers and drizzle with honey.")),
        r("scramble", "Egg & Veggie Scramble with Toast", "Breakfast", 1, 10, 330, 25, 18, 16,
            listOf("High protein", "Quick"),
            listOf("3 large eggs", "1 handful spinach", "¼ bell pepper, diced", "1 slice whole-wheat toast", "Cooking spray, salt, pepper"),
            listOf("Spray a nonstick pan and sauté the pepper 2 minutes over medium heat.", "Add spinach until wilted.", "Whisk the eggs, pour in, and stir gently until just set.", "Season and serve with toast.")),
        r("oats", "Overnight Protein Oats", "Breakfast", 1, 5, 410, 32, 49, 11,
            listOf("Meal prep", "No cook"),
            listOf("½ cup rolled oats", "1 scoop vanilla whey protein", "¾ cup unsweetened almond milk", "1 tbsp chia seeds", "½ banana, sliced"),
            listOf("Stir oats, protein, chia and milk together in a jar.", "Refrigerate overnight (at least 4 hours).", "Top with banana before eating.")),
        r("burritos", "Meal-Prep Breakfast Burritos", "Breakfast", 4, 25, 400, 23, 36, 18,
            listOf("Meal prep", "Freezer friendly"),
            listOf("8 large eggs", "4 large (8-inch) flour tortillas", "1 cup black beans, rinsed", "½ cup shredded cheddar", "½ cup salsa"),
            listOf("Scramble the eggs in a nonstick pan.", "Warm the beans.", "Divide eggs, beans, cheese and salsa among the tortillas and roll tightly.", "Wrap in foil. Keeps 4 days in the fridge or 2 months frozen — microwave 1–2 minutes.")),
        r("cc-pancakes", "Cottage Cheese Pancakes", "Breakfast", 2, 15, 330, 25, 30, 11,
            listOf("High protein"),
            listOf("1 cup low-fat cottage cheese", "2 large eggs", "⅔ cup rolled oats", "½ tsp baking powder", "½ tsp cinnamon"),
            listOf("Blend everything until smooth.", "Cook ¼-cup scoops in a sprayed nonstick pan over medium heat, about 2 minutes per side.", "Top with berries or a little syrup.")),

        // ---------- Lunch ----------
        r("burrito-bowl", "Chicken Burrito Bowls", "Lunch", 4, 30, 450, 46, 45, 10,
            listOf("Meal prep", "High protein"),
            listOf("1½ lb chicken breast", "2 cups cooked rice", "1 cup black beans, rinsed", "1 cup corn", "1 cup salsa", "1 avocado", "Romaine, taco seasoning, lime"),
            listOf("Season chicken with taco seasoning and cook in a skillet or air fryer to 165 °F.", "Slice the chicken.", "Divide rice, beans, corn and chicken into 4 containers.", "Top with salsa, lettuce, avocado and lime when serving.")),
        r("turkey-wrap", "Turkey & Hummus Wrap", "Lunch", 1, 5, 375, 30, 38, 11,
            listOf("Quick", "No cook"),
            listOf("1 large whole-wheat wrap", "4 oz deli turkey", "2 tbsp hummus", "Spinach, cucumber, tomato"),
            listOf("Spread hummus over the wrap.", "Layer turkey and veggies.", "Roll tightly and cut in half.")),
        r("tuna-salad", "Greek Yogurt Tuna Salad & Crackers", "Lunch", 1, 10, 420, 34, 28, 20,
            listOf("Quick", "High protein"),
            listOf("1 can (5 oz) tuna in water, drained", "2 tbsp plain Greek yogurt", "1 tbsp light mayo", "1 celery stalk, diced", "½ avocado", "1 serving whole-grain crackers"),
            listOf("Mix tuna, yogurt, mayo and celery. Season with salt, pepper and lemon.", "Serve with sliced avocado and crackers.")),
        r("greek-salad", "Greek Chicken Salad", "Lunch", 2, 20, 425, 37, 10, 26,
            listOf("Low carb"),
            listOf("10 oz cooked chicken breast", "4 cups chopped romaine", "1 cucumber, 1 cup cherry tomatoes", "2 oz feta", "10 kalamata olives", "2 tbsp olive oil, 1 lemon, oregano"),
            listOf("Whisk olive oil, lemon juice, oregano, salt and pepper.", "Toss greens, cucumber, tomatoes and olives with the dressing.", "Top with sliced chicken and feta.")),
        r("lentil-soup", "Lentil & Veggie Soup", "Lunch", 6, 45, 280, 16, 44, 5,
            listOf("Meal prep", "Vegetarian", "High fiber"),
            listOf("1½ cups dry lentils, rinsed", "1 onion, 2 carrots, 2 celery stalks, diced", "3 garlic cloves", "1 can (14 oz) diced tomatoes", "6 cups low-sodium vegetable broth", "1 tbsp olive oil, cumin, paprika", "2 cups spinach"),
            listOf("Sauté onion, carrot and celery in oil for 5 minutes. Add garlic and spices.", "Add lentils, tomatoes and broth. Simmer 25–30 minutes until lentils are tender.", "Stir in spinach and season to taste.")),

        // ---------- Dinner ----------
        r("salmon-sheet", "Sheet-Pan Salmon, Potatoes & Broccoli", "Dinner", 2, 35, 495, 37, 36, 22,
            listOf("Omega-3"),
            listOf("2 salmon fillets (5 oz each)", "300 g baby potatoes, halved", "3 cups broccoli florets", "2 tsp olive oil", "Garlic powder, lemon, salt, pepper"),
            listOf("Heat oven to 425 °F. Toss potatoes with 1 tsp oil and roast 15 minutes.", "Add broccoli (tossed with remaining oil) and salmon to the pan. Season everything.", "Roast 12–15 more minutes until salmon flakes. Finish with lemon.")),
        r("taco-bowls", "Ground Turkey Taco Bowls", "Dinner", 4, 25, 360, 30, 28, 13,
            listOf("Meal prep", "Kid friendly"),
            listOf("1 lb 93% lean ground turkey", "2 cups cooked rice", "2 bell peppers + 1 onion, sliced", "½ cup shredded cheese", "½ cup salsa", "½ cup plain Greek yogurt (sour cream swap)", "Taco seasoning"),
            listOf("Brown the turkey, then add taco seasoning and a splash of water.", "Sauté peppers and onion separately until soft.", "Build bowls: rice, turkey, veggies, cheese, salsa and a spoon of Greek yogurt.")),
        r("stir-fry", "Chicken Stir-Fry", "Dinner", 4, 25, 410, 45, 42, 9,
            listOf("High protein", "Meal prep"),
            listOf("1½ lb chicken breast, cubed", "4 cups mixed stir-fry vegetables", "¼ cup low-sodium soy sauce", "1 tbsp honey, 1 tbsp cornstarch", "1 tbsp sesame oil", "2 garlic cloves, 1 tsp ginger", "2 cups cooked rice"),
            listOf("Whisk soy sauce, honey, cornstarch, garlic and ginger with ¼ cup water.", "Cook chicken in sesame oil in a hot pan until browned; remove.", "Stir-fry the veggies 4–5 minutes, return chicken, add sauce and toss until glossy.", "Serve over rice.")),
        r("turkey-pasta", "Spaghetti with Turkey Meat Sauce", "Dinner", 4, 30, 452, 32, 54, 12,
            listOf("Comfort food"),
            listOf("8 oz dry spaghetti (whole-wheat or protein pasta works)", "1 lb 93% lean ground turkey", "2 cups marinara", "1 onion, 2 garlic cloves", "¼ cup grated parmesan"),
            listOf("Boil pasta according to the package.", "Brown turkey with onion and garlic, then stir in marinara and simmer 10 minutes.", "Toss with pasta and top with parmesan.")),
        r("shrimp-fajitas", "Shrimp & Veggie Fajitas", "Dinner", 3, 20, 360, 35, 36, 8,
            listOf("Quick", "Lean"),
            listOf("1 lb shrimp, peeled", "3 bell peppers + 1 onion, sliced", "1 tbsp olive oil, fajita seasoning", "6 corn tortillas", "6 tbsp plain Greek yogurt, lime, cilantro"),
            listOf("Toss shrimp and veggies with oil and seasoning.", "Cook veggies in a hot skillet 5 minutes, add shrimp and cook 2–3 minutes until pink.", "Serve in warm tortillas with Greek yogurt, lime and cilantro.")),
        r("chicken-chili", "Slow-Cooker Chicken Chili", "Dinner", 6, 15, 380, 38, 38, 8,
            listOf("Meal prep", "Slow cooker"),
            listOf("2 lb chicken breast", "2 cans beans (black + kidney), rinsed", "1 can (28 oz) crushed tomatoes", "1 cup corn", "1 onion, 1 bell pepper, diced", "Chili powder, cumin, garlic"),
            listOf("Add everything to the slow cooker.", "Cook on low 6–8 hours or high 3–4 hours.", "Shred chicken with two forks and stir back in.")),

        // ---------- Snacks ----------
        r("shake", "Protein Shake with Banana & PB", "Snack", 1, 3, 320, 29, 33, 10,
            listOf("Post-workout", "Quick"),
            listOf("1 scoop whey protein", "1 banana", "1 tbsp peanut butter", "1 cup water or ice"),
            listOf("Blend everything until smooth.")),
        r("apple-pb", "Apple & Peanut Butter", "Snack", 1, 2, 285, 8, 32, 16,
            listOf("Quick"),
            listOf("1 medium apple", "2 tbsp peanut butter"),
            listOf("Slice the apple and dip.")),
        r("cc-pineapple", "Cottage Cheese & Pineapple", "Snack", 1, 2, 220, 24, 19, 5,
            listOf("High protein", "Quick"),
            listOf("1 cup 2% cottage cheese", "½ cup pineapple chunks"),
            listOf("Top cottage cheese with pineapple.")),
        r("eggs-cheese", "Hard-Boiled Eggs & String Cheese", "Snack", 1, 12, 225, 20, 2, 15,
            listOf("Low carb", "Meal prep"),
            listOf("2 large eggs", "1 string cheese"),
            listOf("Boil eggs 10–11 minutes, then chill in ice water. Batch-cook a dozen for the week.")),
        r("energy-bites", "Protein Energy Bites", "Snack", 6, 15, 200, 10, 22, 9,
            listOf("Meal prep", "No bake"),
            listOf("1 cup rolled oats", "½ cup peanut butter", "1 scoop vanilla whey protein", "3 tbsp honey", "2 tbsp mini chocolate chips"),
            listOf("Stir everything together (add a splash of milk if dry).", "Roll into 12 balls and chill 30 minutes. A serving is 2 bites.")),
    )

    // ---------------- Workouts ----------------

    private fun ex(name: String, sets: Int, reps: String, rest: Int = 90, alt: String = "", tip: String = "") =
        PlannedExercise(name, sets, reps, rest, alt, tip)

    private const val PF = "Planet Fitness"

    val plans: List<WorkoutPlan> = listOf(
        WorkoutPlan(
            "pf-beginner", "PF Beginner Full Body", PF, "Beginner", 3,
            "Machine-based full-body workouts that alternate A and B, 3 days a week (e.g. Mon/Wed/Fri). Great for learning the PF floor and building a base.",
            listOf(
                WorkoutDay("Full Body A", "Machines", listOf(
                    ex("Leg Press", 3, "10-12", 90, "Smith Machine Squat", "Feet shoulder-width; don't let your lower back round off the pad."),
                    ex("Chest Press Machine", 3, "10-12", 90, "Dumbbell Bench Press"),
                    ex("Lat Pulldown", 3, "10-12", 90, "Assisted Pull-up Machine", "Pull to upper chest, elbows down and back."),
                    ex("Seated Leg Curl", 3, "12", 75, "Dumbbell Romanian Deadlift"),
                    ex("Shoulder Press Machine", 2, "10-12", 75, "Seated Dumbbell Shoulder Press"),
                    ex("Abdominal Crunch Machine", 2, "15", 60, "Plank 30–45 sec"),
                    ex("Treadmill Incline Walk", 1, "10 min", 0, "Elliptical", "Incline 8–12, 3.0 mph — finish strong."),
                )),
                WorkoutDay("Full Body B", "Smith + Dumbbells", listOf(
                    ex("Smith Machine Squat", 3, "8-10", 120, "Dumbbell Goblet Squat", "Feet slightly in front of the bar; sit back and down."),
                    ex("Seated Row Machine", 3, "10-12", 90, "One-Arm Dumbbell Row"),
                    ex("Incline Dumbbell Press", 3, "10", 90, "Smith Incline Press"),
                    ex("Leg Extension", 3, "12-15", 60),
                    ex("Dumbbell Romanian Deadlift", 3, "10", 90, "Back Extension", "Hinge at the hips, soft knees, flat back."),
                    ex("Cable Triceps Pushdown", 2, "12", 60, "Dumbbell Overhead Triceps Extension"),
                    ex("Dumbbell Biceps Curl", 2, "12", 60),
                    ex("Elliptical", 1, "10 min", 0, "Stationary Bike"),
                )),
            ),
        ),
        WorkoutPlan(
            "pf-upper-lower", "PF Upper / Lower", PF, "Intermediate", 4,
            "4 days a week (e.g. Mon Upper, Tue Lower, Thu Upper, Fri Lower). Smith machine for the heavy compound lifts, machines and dumbbells for volume.",
            listOf(
                WorkoutDay("Upper A", "Strength", listOf(
                    ex("Smith Machine Bench Press", 4, "6-8", 150, "Dumbbell Bench Press", "Lower to mid-chest; set the safeties just below chest height."),
                    ex("Seated Row Machine", 4, "8-10", 120, "One-Arm Dumbbell Row"),
                    ex("Shoulder Press Machine", 3, "8-10", 90, "Seated Dumbbell Shoulder Press"),
                    ex("Lat Pulldown", 3, "10-12", 90, "Assisted Pull-up Machine"),
                    ex("Dumbbell Lateral Raise", 3, "12-15", 60, "Cable Lateral Raise"),
                    ex("Cable Triceps Pushdown", 3, "12", 60),
                    ex("Dumbbell Hammer Curl", 3, "12", 60),
                )),
                WorkoutDay("Lower A", "Strength", listOf(
                    ex("Smith Machine Squat", 4, "6-8", 150, "Leg Press"),
                    ex("Dumbbell Romanian Deadlift", 3, "8-10", 120, "Smith Machine RDL"),
                    ex("Leg Press", 3, "10-12", 90, "Dumbbell Walking Lunge"),
                    ex("Seated Leg Curl", 3, "10-12", 75),
                    ex("Smith Machine Calf Raise", 4, "12-15", 60, "Calf raise on the Leg Press"),
                    ex("Abdominal Crunch Machine", 3, "15", 60, "Captain's Chair Knee Raise"),
                )),
                WorkoutDay("Upper B", "Hypertrophy", listOf(
                    ex("Incline Dumbbell Press", 4, "8-10", 120, "Smith Incline Press"),
                    ex("Close-Grip Lat Pulldown", 4, "8-10", 90, "Assisted Pull-up Machine"),
                    ex("Chest Fly Machine (Pec Deck)", 3, "12-15", 60, "Cable Crossover"),
                    ex("One-Arm Dumbbell Row", 3, "10 each", 75),
                    ex("Reverse Pec Deck (Rear Delt)", 3, "15", 60, "Dumbbell Rear Delt Fly"),
                    ex("Cable Curl", 3, "12", 60, "Dumbbell Biceps Curl"),
                    ex("Cable Overhead Triceps Extension", 3, "12", 60, "Dumbbell Overhead Triceps Extension"),
                )),
                WorkoutDay("Lower B", "Hypertrophy", listOf(
                    ex("Leg Press", 4, "8-10", 120, "Smith Machine Squat"),
                    ex("Dumbbell Bulgarian Split Squat", 3, "10 each", 90, "Smith Machine Reverse Lunge", "Back foot on a flat bench."),
                    ex("Smith Machine Hip Thrust", 3, "10", 90, "Dumbbell Hip Thrust", "Pad the bar; drive through your heels."),
                    ex("Leg Extension", 3, "12-15", 60),
                    ex("Seated Leg Curl", 3, "12", 60),
                    ex("Leg Press Calf Raise", 3, "15", 60, "Smith Machine Calf Raise"),
                    ex("Captain's Chair Knee Raise", 3, "12", 60, "Abdominal Crunch Machine"),
                )),
            ),
        ),
        WorkoutPlan(
            "pf-ppl", "PF Push / Pull / Legs", PF, "Intermediate", 6,
            "Run it 3 days a week (once through) or 6 days (twice through). Everything uses PF equipment — no barbells or racks needed.",
            listOf(
                WorkoutDay("Push", "Chest • Shoulders • Triceps", listOf(
                    ex("Smith Machine Bench Press", 4, "6-10", 150, "Chest Press Machine"),
                    ex("Shoulder Press Machine", 3, "8-10", 120, "Seated Dumbbell Shoulder Press"),
                    ex("Incline Dumbbell Press", 3, "10", 90),
                    ex("Chest Fly Machine (Pec Deck)", 3, "12-15", 60, "Cable Crossover"),
                    ex("Dumbbell Lateral Raise", 4, "12-15", 60),
                    ex("Cable Triceps Pushdown", 3, "12", 60),
                    ex("Dumbbell Overhead Triceps Extension", 3, "12", 60),
                )),
                WorkoutDay("Pull", "Back • Biceps • Rear delts", listOf(
                    ex("Lat Pulldown", 4, "8-10", 120, "Assisted Pull-up Machine"),
                    ex("Seated Row Machine", 4, "8-10", 120, "One-Arm Dumbbell Row"),
                    ex("One-Arm Dumbbell Row", 3, "10 each", 90),
                    ex("Reverse Pec Deck (Rear Delt)", 3, "15", 60, "Dumbbell Rear Delt Fly"),
                    ex("Dumbbell Shrug", 3, "12", 60),
                    ex("Incline Dumbbell Curl", 3, "10-12", 60),
                    ex("Cable Rope Hammer Curl", 3, "12", 60, "Dumbbell Hammer Curl"),
                )),
                WorkoutDay("Legs", "Quads • Hamstrings • Glutes • Calves", listOf(
                    ex("Smith Machine Squat", 4, "6-10", 150, "Leg Press"),
                    ex("Dumbbell Romanian Deadlift", 3, "8-10", 120),
                    ex("Leg Press", 3, "12", 90),
                    ex("Seated Leg Curl", 3, "12", 60),
                    ex("Leg Extension", 3, "15", 60),
                    ex("Smith Machine Calf Raise", 4, "15", 60),
                    ex("Abdominal Crunch Machine", 3, "15", 60),
                )),
            ),
        ),
        WorkoutPlan(
            "pf-fatloss", "PF Strength + Cardio (Fat Loss)", PF, "All levels", 3,
            "Circuit-style lifting with short rest, then a cardio finisher. Do each circuit 3 rounds: go through every lift once, rest 90 sec, repeat. Alternate A and B 3–4 days a week.",
            listOf(
                WorkoutDay("Circuit A + Stairs", "Machine circuit", listOf(
                    ex("Leg Press", 3, "12", 20),
                    ex("Chest Press Machine", 3, "12", 20),
                    ex("Lat Pulldown", 3, "12", 20),
                    ex("Shoulder Press Machine", 3, "12", 20),
                    ex("Seated Leg Curl", 3, "12", 20),
                    ex("Seated Row Machine", 3, "12", 90, tip = "End of round — rest 90 sec, then start the next round."),
                    ex("StairMaster", 1, "15 min", 0, "Treadmill Incline Walk", "Steady pace you could hold a short conversation at."),
                )),
                WorkoutDay("Circuit B + Intervals", "Dumbbell circuit", listOf(
                    ex("Dumbbell Goblet Squat", 3, "12", 20),
                    ex("Dumbbell Bench Press", 3, "12", 20),
                    ex("One-Arm Dumbbell Row", 3, "10 each", 20),
                    ex("Dumbbell Walking Lunge", 3, "10 each", 20),
                    ex("Seated Dumbbell Shoulder Press", 3, "12", 20),
                    ex("Plank", 3, "30-45 sec", 90, tip = "End of round — rest 90 sec."),
                    ex("Treadmill Intervals", 1, "20 min", 0, "Bike Intervals", "1 min fast / 1 min easy walk × 10."),
                )),
            ),
        ),
        WorkoutPlan(
            "pf-express", "PF 30-Minute Express", PF, "All levels", 3,
            "Short on time? Paired exercises (supersets): do the two back-to-back, then rest. In and out in about 30 minutes.",
            listOf(
                WorkoutDay("Express 1", "Full body", listOf(
                    ex("Leg Press", 3, "10-12", 0, tip = "Superset with the next exercise."),
                    ex("Lat Pulldown", 3, "10-12", 60),
                    ex("Chest Press Machine", 3, "10-12", 0, tip = "Superset with the next exercise."),
                    ex("Seated Leg Curl", 3, "12", 60),
                    ex("Shoulder Press Machine", 2, "12", 0, tip = "Superset with the next exercise."),
                    ex("Abdominal Crunch Machine", 2, "15", 45),
                )),
                WorkoutDay("Express 2", "Full body", listOf(
                    ex("Smith Machine Squat", 3, "10", 0, tip = "Superset with the next exercise."),
                    ex("Seated Row Machine", 3, "10-12", 60),
                    ex("Incline Dumbbell Press", 3, "10", 0, tip = "Superset with the next exercise."),
                    ex("Dumbbell Romanian Deadlift", 3, "10", 60),
                    ex("Dumbbell Lateral Raise", 2, "15", 0, tip = "Superset with the next exercise."),
                    ex("Cable Triceps Pushdown", 2, "12", 45),
                )),
            ),
        ),
        WorkoutPlan(
            "home-bw", "Home Bodyweight", "Home", "Beginner", 3,
            "No equipment — for days you can't make it to the gym.",
            listOf(
                WorkoutDay("Home Full Body", "Bodyweight", listOf(
                    ex("Push-ups", 3, "8-15", 60, "Incline Push-ups (hands on a counter)"),
                    ex("Bodyweight Squat", 3, "15-20", 60),
                    ex("Reverse Lunge", 3, "10 each", 60),
                    ex("Glute Bridge", 3, "15", 45),
                    ex("Pike Push-ups", 3, "6-10", 60),
                    ex("Superman", 3, "12", 45),
                    ex("Plank", 3, "30-45 sec", 45),
                )),
            ),
        ),
    )

    fun plan(id: String?): WorkoutPlan? = plans.firstOrNull { it.id == id }
}
