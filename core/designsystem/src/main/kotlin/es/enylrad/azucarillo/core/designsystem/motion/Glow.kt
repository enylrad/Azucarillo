package es.enylrad.azucarillo.core.designsystem.motion

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp

/**
 * Soft blurred halo behind [shape]. Used instead of `Modifier.shadow` because elevation shadows
 * assume an opaque surface: under translucent glass they leave a lighter rectangle in the middle.
 * A zero [radius] draws nothing, so callers can animate it away.
 */
fun Modifier.glow(shape: Shape, color: Color, radius: Dp, offsetY: Dp = 4.dp): Modifier =
    if (radius <= 0.dp || color.alpha == 0f) {
        this
    } else {
        dropShadow(shape, Shadow(radius = radius, color = color, offset = DpOffset(0.dp, offsetY)))
    }
