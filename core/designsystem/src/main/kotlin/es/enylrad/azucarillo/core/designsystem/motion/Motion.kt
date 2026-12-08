package es.enylrad.azucarillo.core.designsystem.motion

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.times

/** Shared motion timings, so the whole app moves with one rhythm. */
object AzMotion {
    const val MEDIUM = 300
    const val SLOW = 450

    /** Delay between items of a staggered entrance. */
    val STAGGER: Duration = 60.milliseconds

    /**
     * How far a pressed element shrinks: large surfaces barely, small targets more, so every press
     * is felt without a big card jumping around.
     */
    const val PRESS_SURFACE = 0.98f
    const val PRESS_CONTROL = 0.95f
    const val PRESS_TILE = 0.92f
    const val PRESS_CHIP = 0.9f
    const val PRESS_ICON = 0.88f

    /** Content swapped in (a spinner, a label) grows from this scale as it fades in. */
    const val POP_IN_SCALE = 0.8f

    /** The playful overshoot of thumbs and dialogs settling into place. */
    fun <T> bouncy(): SpringSpec<T> =
        spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow)
}

/** Shrinks slightly with a springy release while pressed: the app's replacement for ripples. */
fun Modifier.pressScale(
    interactionSource: InteractionSource,
    pressedScale: Float = AzMotion.PRESS_CONTROL,
): Modifier = composed {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "pressScale",
    )
    graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * Fades and slides content up the first time it is shown. [index] staggers sibling items so a
 * screen builds up top to bottom instead of popping in at once.
 */
fun Modifier.azEntrance(index: Int = 0): Modifier = composed {
    // A preview draws one still frame: the item in place, not the invisible start of its entrance.
    if (LocalInspectionMode.current) return@composed Modifier
    val alpha = remember { Animatable(0f) }
    val offset = remember { Animatable(1f) }
    val distance = with(LocalDensity.current) { EntranceDistance.toPx() }
    LaunchedEffect(Unit) {
        delay(index * AzMotion.STAGGER)
        launch { alpha.animateTo(1f, tween(AzMotion.SLOW)) }
        offset.animateTo(0f, spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessLow))
    }
    graphicsLayer {
        this.alpha = alpha.value
        translationY = offset.value * distance
    }
}

/**
 * [value] while [showing], and the last value shown once it stops: content animating out keeps its
 * text instead of going blank half-way through the exit.
 */
@Composable
internal fun <T> rememberWhileShowing(value: T, showing: Boolean): T {
    val last = remember { ShownValue(value) }
    if (showing) last.value = value
    return last.value
}

/** Plain holder for [rememberWhileShowing]: only read while composing, so it needn't be state. */
private class ShownValue<T>(var value: T)

/** How far below its place an item starts its entrance. */
private val EntranceDistance = 24.dp
