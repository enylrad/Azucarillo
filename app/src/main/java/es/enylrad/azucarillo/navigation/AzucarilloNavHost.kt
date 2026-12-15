package es.enylrad.azucarillo.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedContentTransitionScope.SlideDirection
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavBackStackEntry
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.rememberNavController
import es.enylrad.azucarillo.core.designsystem.motion.AzMotion
import es.enylrad.azucarillo.feature.fingers.fingerSetupScreen
import es.enylrad.azucarillo.feature.fingers.fingersScreen
import es.enylrad.azucarillo.feature.fingers.navigateToFingerSetup
import es.enylrad.azucarillo.feature.fingers.navigateToFingers
import es.enylrad.azucarillo.feature.history.controlScreen
import es.enylrad.azucarillo.feature.history.measurementHistoryScreen
import es.enylrad.azucarillo.feature.history.navigateToControl
import es.enylrad.azucarillo.feature.history.navigateToMeasurementHistory
import es.enylrad.azucarillo.feature.home.HomeRoute
import es.enylrad.azucarillo.feature.home.homeScreen
import es.enylrad.azucarillo.feature.settings.navigateToSettings
import es.enylrad.azucarillo.feature.settings.settingsScreen
import es.enylrad.azucarillo.feature.sites.navigateToSites
import es.enylrad.azucarillo.feature.sites.sitesScreen

/**
 * The app's navigation graph. Each feature contributes its destinations through a
 * `NavGraphBuilder` extension, so features never reference each other's screens directly.
 * Screens slide in from the end and fade, and slide back on return.
 */
@Composable
fun AzucarilloNavHost(modifier: Modifier = Modifier) {
    val navController = rememberNavController()
    NavHost(
        navController = navController,
        startDestination = HomeRoute,
        modifier = modifier,
        enterTransition = { azSlideIn(SlideDirection.Start) },
        exitTransition = { azSlideOut(SlideDirection.Start) },
        popEnterTransition = { azSlideIn(SlideDirection.End) },
        popExitTransition = { azSlideOut(SlideDirection.End) },
    ) {
        homeScreen(
            onOpenSettings = navController::navigateToSettings,
            onOpenControl = navController::navigateToControl,
            onOpenSites = navController::navigateToSites,
            onOpenFingers = navController::navigateToFingers,
        )
        controlScreen(onBack = { navController.popBackStack() })
        fingersScreen(
            onBack = { navController.popBackStack() },
            onOpenSetup = navController::navigateToFingerSetup,
            onOpenHistory = navController::navigateToMeasurementHistory,
        )
        measurementHistoryScreen(onBack = { navController.popBackStack() })
        fingerSetupScreen(onBack = { navController.popBackStack() })
        sitesScreen(onBack = { navController.popBackStack() })
        settingsScreen(
            onBack = { navController.popBackStack() },
            onOpenSites = navController::navigateToSites,
            onOpenFingerSetup = navController::navigateToFingerSetup,
        )
    }
}

private fun slideOffset(fullWidth: Int) = (fullWidth * SLIDE_SHARE).toInt()

private fun AnimatedContentTransitionScope<NavBackStackEntry>.azSlideIn(
    direction: SlideDirection,
): EnterTransition = slideIntoContainer(direction, tween(AzMotion.SLOW), ::slideOffset) +
    fadeIn(tween(AzMotion.MEDIUM))

private fun AnimatedContentTransitionScope<NavBackStackEntry>.azSlideOut(
    direction: SlideDirection,
): ExitTransition = slideOutOfContainer(direction, tween(AzMotion.SLOW), ::slideOffset) +
    fadeOut(tween(AzMotion.MEDIUM))

/** Screens travel only a quarter of the width, so the slide hints at direction without dragging. */
private const val SLIDE_SHARE = 0.25f
