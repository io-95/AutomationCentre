package io.github.io95.automationcentre.ui

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import io.github.io95.automationcentre.SettingsRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

private object Route {
    const val ONBOARDING = "onboarding"
    const val LANDING = "landing"
    const val DETAIL = "detail"
    const val CREATE = "create"
    const val EDIT = "edit"
    const val SETTINGS = "settings"
    const val ABOUT = "about"
}

private val pairId = navArgument(PAIR_ID) { type = NavType.LongType }

@Composable
fun AppNavigation(settings: SettingsRepository) {
    // Only the first value, the start destination must not change while the app is open
    val onboardingDone by produceState<Boolean?>(null) { value = settings.onboardingDone.first() }
    val skipOnboarding = onboardingDone ?: return
    val navController = rememberNavController()
    val scope = rememberCoroutineScope()

    // singleTop and navigateUp keep a double tap from opening a screen twice or leaving the landing screen
    fun open(route: String) = navController.navigate(route) { launchSingleTop = true }
    val back: () -> Unit = { navController.navigateUp() }

    fun finishOnboarding() {
        scope.launch { settings.setOnboardingDone() }
        navController.navigate(Route.LANDING) { popUpTo(Route.ONBOARDING) { inclusive = true } }
    }

    NavHost(
        navController,
        startDestination = if (skipOnboarding) Route.LANDING else Route.ONBOARDING,
        // By default the screen shrinks while the back gesture is held and lingers after it
        predictivePopEnterTransition = { EnterTransition.None },
        predictivePopExitTransition = { ExitTransition.None },
    ) {
        composable(Route.ONBOARDING) {
            OnboardingScreen(
                onCreatePair = {
                    finishOnboarding()
                    open(Route.CREATE)
                },
                onLater = ::finishOnboarding,
            )
        }
        composable(Route.LANDING) {
            LandingScreen(
                onOpenSettings = { open(Route.SETTINGS) },
                onOpenDetail = { id -> open("${Route.DETAIL}/$id") },
                onCreatePair = { open(Route.CREATE) },
            )
        }
        composable("${Route.DETAIL}/{$PAIR_ID}", listOf(pairId)) {
            DetailScreen(onBack = back, onEdit = { id -> open("${Route.EDIT}/$id") })
        }
        composable("${Route.EDIT}/{$PAIR_ID}", listOf(pairId)) { CreatePairScreen(onClose = back) }
        composable(Route.CREATE) { CreatePairScreen(onClose = back) }
        composable(Route.SETTINGS) { SettingsScreen(onBack = back, onOpenAbout = { open(Route.ABOUT) }) }
        composable(Route.ABOUT) { AboutScreen(onBack = back) }
    }
    ZoneChangeQuestion(settings)
}
