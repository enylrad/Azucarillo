package es.enylrad.azucarillo.navigation

import androidx.compose.animation.AnimatedContentTransitionScope.SlideDirection
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.IntOffset
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.rememberNavController
import es.enylrad.azucarillo.core.designsystem.motion.AzMotion
import es.enylrad.azucarillo.feature.history.controlScreen
import es.enylrad.azucarillo.feature.history.navigateToControl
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
    val spec = tween<IntOffset>(AzMotion.SLOW)
    NavHost(
        navController = navController,
        startDestination = HomeRoute,
        modifier = modifier,
        enterTransition = { slideIntoContainer(SlideDirection.Start, spec) { it / 4 } + fadeIn(tween(AzMotion.MEDIUM)) },
        exitTransition = { slideOutOfContainer(SlideDirection.Start, spec) { it / 4 } + fadeOut(tween(AzMotion.MEDIUM)) },
        popEnterTransition = { slideIntoContainer(SlideDirection.End, spec) { it / 4 } + fadeIn(tween(AzMotion.MEDIUM)) },
        popExitTransition = { slideOutOfContainer(SlideDirection.End, spec) { it / 4 } + fadeOut(tween(AzMotion.MEDIUM)) },
    ) {
        homeScreen(
            onOpenSettings = navController::navigateToSettings,
            onOpenControl = navController::navigateToControl,
            onOpenSites = navController::navigateToSites,
        )
        controlScreen(onBack = { navController.popBackStack() })
        sitesScreen(onBack = { navController.popBackStack() })
        settingsScreen(
            onBack = { navController.popBackStack() },
            onOpenSites = navController::navigateToSites,
        )
    }
}
