package es.enylrad.azucarillo.feature.settings

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import kotlinx.serialization.Serializable

@Serializable
data object SettingsRoute

fun NavController.navigateToSettings() = navigate(SettingsRoute) { launchSingleTop = true }

/** [onOpenSites] opens the injection points screen and [onOpenFingerSetup], the fingers one. */
fun NavGraphBuilder.settingsScreen(onBack: () -> Unit, onOpenSites: () -> Unit, onOpenFingerSetup: () -> Unit) {
    composable<SettingsRoute> {
        SettingsScreen(onBack = onBack, onOpenSites = onOpenSites, onOpenFingerSetup = onOpenFingerSetup)
    }
}
