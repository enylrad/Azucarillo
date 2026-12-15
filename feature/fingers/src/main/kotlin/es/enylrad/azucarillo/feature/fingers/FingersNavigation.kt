package es.enylrad.azucarillo.feature.fingers

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import kotlinx.serialization.Serializable

@Serializable
data object FingersRoute

fun NavController.navigateToFingers() = navigate(FingersRoute) { launchSingleTop = true }

/** Which finger to prick for the next blood sugar check, and marking it as done. */
fun NavGraphBuilder.fingersScreen(onBack: () -> Unit) {
    composable<FingersRoute> { FingersScreen(onBack = onBack) }
}
