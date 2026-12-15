package es.enylrad.azucarillo.feature.history

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import kotlinx.serialization.Serializable

@Serializable
data object ControlRoute

@Serializable
data object MeasurementHistoryRoute

fun NavController.navigateToControl() = navigate(ControlRoute) { launchSingleTop = true }

fun NavController.navigateToMeasurementHistory() = navigate(MeasurementHistoryRoute) { launchSingleTop = true }

/** The control map: where on the body each injection went, and the history by day. */
fun NavGraphBuilder.controlScreen(onBack: () -> Unit) {
    composable<ControlRoute> { ControlScreen(onBack = onBack) }
}

/** The blood sugar checks: which finger each one pricked, on the hands and by day. */
fun NavGraphBuilder.measurementHistoryScreen(onBack: () -> Unit) {
    composable<MeasurementHistoryRoute> { MeasurementHistoryScreen(onBack = onBack) }
}
