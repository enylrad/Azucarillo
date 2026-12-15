package es.enylrad.azucarillo.feature.fingers

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import es.enylrad.azucarillo.feature.fingers.setup.FingerSetupScreen
import kotlinx.serialization.Serializable

@Serializable
data object FingersRoute

@Serializable
data object FingerSetupRoute

fun NavController.navigateToFingers() = navigate(FingersRoute) { launchSingleTop = true }

fun NavController.navigateToFingerSetup() = navigate(FingerSetupRoute) { launchSingleTop = true }

/** Which finger to prick for the next blood sugar check, and marking it as done. */
fun NavGraphBuilder.fingersScreen(onBack: () -> Unit, onOpenSetup: () -> Unit, onOpenHistory: () -> Unit) {
    composable<FingersRoute> {
        FingersScreen(onBack = onBack, onOpenSetup = onOpenSetup, onOpenHistory = onOpenHistory)
    }
}

/** Turning fingers on and off, choosing the next one and starting over. */
fun NavGraphBuilder.fingerSetupScreen(onBack: () -> Unit) {
    composable<FingerSetupRoute> { FingerSetupScreen(onBack = onBack) }
}
