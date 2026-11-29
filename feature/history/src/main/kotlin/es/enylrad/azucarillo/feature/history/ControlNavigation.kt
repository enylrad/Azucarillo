package es.enylrad.azucarillo.feature.history

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import kotlinx.serialization.Serializable

@Serializable
data object ControlRoute

fun NavController.navigateToControl() = navigate(ControlRoute) { launchSingleTop = true }

/** The control map: where on the body each injection went, and the history by day. */
fun NavGraphBuilder.controlScreen(onBack: () -> Unit) {
    composable<ControlRoute> { ControlScreen(onBack = onBack) }
}
