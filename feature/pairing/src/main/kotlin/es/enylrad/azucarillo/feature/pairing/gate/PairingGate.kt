package es.enylrad.azucarillo.feature.pairing.gate

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import es.enylrad.azucarillo.core.designsystem.motion.AzMotion
import es.enylrad.azucarillo.feature.pairing.join.JoinScreen
import es.enylrad.azucarillo.feature.pairing.welcome.WelcomeScreen

/**
 * Decides what the app opens on: the welcome screen until someone says whose phone this is, the
 * pairing screen on a parent's phone that doesn't follow a child yet, and otherwise [content]
 * (the app itself). [content] gets whether this is a parent's phone.
 */
@Composable
fun PairingGate(content: @Composable (parent: Boolean) -> Unit) {
    val viewModel: GateViewModel = hiltViewModel()
    val gate by viewModel.gate.collectAsStateWithLifecycle()
    AnimatedContent(
        targetState = gate,
        contentKey = { it::class },
        transitionSpec = { fadeIn(tween(AzMotion.MEDIUM)) togetherWith fadeOut(tween(AzMotion.FAST)) },
        label = "pairingGate",
    ) { current ->
        when (current) {
            // A few milliseconds while the stored choice is read: the window background shows.
            Gate.Loading -> Unit

            Gate.Welcome -> WelcomeScreen(onChild = viewModel::onChild, onParent = viewModel::onParent)

            Gate.Join -> JoinScreen(onBack = viewModel::onBackToWelcome)

            is Gate.App -> content(current.parent)
        }
    }
}
