package io.github.io95.automationcentre.ui

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController

private object Route {
    const val LANDING = "landing"
    const val DETAIL = "detail"
    const val CREATE = "create"
    const val SETTINGS = "settings"
}

@Composable
fun AppNavigation() {
    val navController = rememberNavController()

    // singleTop and navigateUp keep a double tap from opening a screen twice or leaving the landing screen
    fun open(route: String) = navController.navigate(route) { launchSingleTop = true }
    val back: () -> Unit = { navController.navigateUp() }

    NavHost(
        navController,
        startDestination = Route.LANDING,
        // By default the screen shrinks while the back gesture is held and lingers after it
        predictivePopEnterTransition = { EnterTransition.None },
        predictivePopExitTransition = { ExitTransition.None },
    ) {
        composable(Route.LANDING) {
            LandingScreen(
                onOpenSettings = { open(Route.SETTINGS) },
                onOpenDetail = { open(Route.DETAIL) },
                onCreatePair = { open(Route.CREATE) },
            )
        }
        composable(Route.DETAIL) { DetailScreen(onBack = back) }
        composable(Route.CREATE) { CreatePairScreen(onCancel = back) }
        composable(Route.SETTINGS) { SettingsScreen(onBack = back) }
    }
}
