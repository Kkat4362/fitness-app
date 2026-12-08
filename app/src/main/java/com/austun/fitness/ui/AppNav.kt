package com.austun.fitness.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument

private data class Tab(val route: String, val label: String, val icon: ImageVector)

private val tabs = listOf(
    Tab("today", "Today", Icons.Filled.Home),
    Tab("food", "Food", Icons.Filled.Restaurant),
    Tab("meals", "Meals", Icons.Filled.MenuBook),
    Tab("train", "Train", Icons.Filled.FitnessCenter),
    Tab("body", "Body", Icons.Filled.Straighten),
)

object Routes {
    fun addFood(date: String, meal: String) = "addFood/$date/$meal"
    fun recipe(id: String) = "recipe/$id"
    fun shopping(weekStart: String) = "shopping/$weekStart"
    const val WORKOUT = "workout"
    const val PLANS = "plans"
    const val SETTINGS = "settings"
}

fun NavHostController.goTab(route: String) = navigate(route) {
    popUpTo(graph.findStartDestination().id) { saveState = true }
    launchSingleTop = true
    restoreState = true
}

@Composable
fun AppNav() {
    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val current = entry?.destination?.route
    val showBar = tabs.any { it.route == current }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (showBar) NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                tabs.forEach { t ->
                    NavigationBarItem(
                        selected = current == t.route,
                        onClick = { nav.goTab(t.route) },
                        icon = { Icon(t.icon, t.label) },
                        label = { Text(t.label) },
                    )
                }
            }
        },
    ) { pad ->
        Box(Modifier.fillMaxSize().padding(pad)) {
            NavHost(nav, startDestination = "today") {
                composable("today") { TodayScreen(nav) }
                composable("food") { FoodScreen(nav) }
                composable("meals") { MealsScreen(nav) }
                composable("train") { TrainScreen(nav) }
                composable("body") { BodyScreen() }
                composable(Routes.SETTINGS) { SettingsScreen(nav) }
                composable(Routes.PLANS) { PlansScreen(nav) }
                composable(Routes.WORKOUT) { WorkoutScreen(nav) }
                composable(
                    "addFood/{date}/{meal}",
                    arguments = listOf(navArgument("date") { type = NavType.StringType },
                        navArgument("meal") { type = NavType.StringType }),
                ) { e ->
                    AddFoodScreen(nav, e.arguments?.getString("date")!!, e.arguments?.getString("meal")!!)
                }
                composable("recipe/{id}") { e -> RecipeScreen(nav, e.arguments?.getString("id")!!) }
                composable("shopping/{week}") { e -> ShoppingScreen(nav, e.arguments?.getString("week")!!) }
            }
        }
    }
}
