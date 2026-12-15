package es.enylrad.azucarillo.feature.home

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import kotlinx.serialization.Serializable

@Serializable
data object HomeRoute

/** The start destination: where the next injection goes. */
fun NavGraphBuilder.homeScreen(
    onOpenSettings: () -> Unit,
    onOpenControl: () -> Unit,
    onOpenSites: () -> Unit,
    onOpenFingers: () -> Unit,
) {
    composable<HomeRoute> {
        HomeScreen(
            onOpenSettings = onOpenSettings,
            onOpenControl = onOpenControl,
            onOpenSites = onOpenSites,
            onOpenFingers = onOpenFingers,
        )
    }
}
