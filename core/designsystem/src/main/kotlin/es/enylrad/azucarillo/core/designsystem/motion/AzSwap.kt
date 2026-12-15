package es.enylrad.azucarillo.core.designsystem.motion

import androidx.compose.animation.AnimatedContent
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment

/** Cross-fades [content] in its place when [value] changes, as a name or a number that moves on. */
@Composable
fun <T> AzSwap(value: T, content: @Composable (T) -> Unit) {
    AnimatedContent(
        targetState = value,
        transitionSpec = { azCrossfade() },
        contentAlignment = Alignment.Center,
        label = "swap",
    ) { shown -> content(shown) }
}
