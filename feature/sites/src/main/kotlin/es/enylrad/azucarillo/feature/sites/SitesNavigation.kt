package es.enylrad.azucarillo.feature.sites

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import kotlinx.serialization.Serializable

@Serializable
data object SitesRoute

fun NavController.navigateToSites() = navigate(SitesRoute) { launchSingleTop = true }

/** Turning injection points on and off, choosing the next one and restarting a zone. */
fun NavGraphBuilder.sitesScreen(onBack: () -> Unit) {
    composable<SitesRoute> { SitesScreen(onBack = onBack) }
}
