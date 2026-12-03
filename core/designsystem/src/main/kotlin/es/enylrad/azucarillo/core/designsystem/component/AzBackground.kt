package es.enylrad.azucarillo.core.designsystem.component

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import es.enylrad.azucarillo.core.designsystem.theme.AzucarilloTheme
import es.enylrad.azucarillo.core.designsystem.theme.LocalContentColor
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * The app's backdrop: a vertical gradient with three soft light blobs drifting slowly. Two take the
 * current accent, so the whole screen tints with the chosen body zone. Drawn once, behind the
 * app's navigation.
 */
@Composable
fun AzBackground(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val colors = AzucarilloTheme.colors
    val accent = AzucarilloTheme.accent
    val transition = rememberInfiniteTransition(label = "background")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(DRIFT_MILLIS, easing = LinearEasing), RepeatMode.Restart),
        label = "drift",
    )
    val glowAlpha = if (colors.isDark) DARK_GLOW_ALPHA else LIGHT_GLOW_ALPHA
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(colors.backgroundTop, colors.backgroundBottom))),
    ) {
        Canvas(Modifier.fillMaxSize()) {
            blob(
                color = accent.glow.copy(alpha = glowAlpha),
                phase = phase,
                centerX = 0.15f,
                centerY = 0.12f,
                radius = 0.75f,
            )
            blob(
                color = colors.backgroundGlow.copy(alpha = glowAlpha * 0.8f),
                phase = phase + 0.33f,
                centerX = 0.95f,
                centerY = 0.45f,
                radius = 0.65f,
            )
            blob(
                color = accent.main.copy(alpha = glowAlpha * 0.55f),
                phase = phase + 0.66f,
                centerX = 0.3f,
                centerY = 0.95f,
                radius = 0.7f,
            )
        }
        CompositionLocalProvider(LocalContentColor provides colors.textPrimary) {
            content()
        }
    }
}

/** A radial glow whose center circles slowly around (centerX, centerY), in fractions of the canvas. */
private fun DrawScope.blob(color: Color, phase: Float, centerX: Float, centerY: Float, radius: Float) {
    val angle = phase * 2 * PI
    val wobble = size.minDimension * WOBBLE_SHARE
    val center = Offset(
        x = size.width * centerX + cos(angle).toFloat() * wobble,
        y = size.height * centerY + sin(angle).toFloat() * wobble,
    )
    val radiusPx = size.minDimension * radius
    drawCircle(
        brush = Brush.radialGradient(listOf(color, Color.Transparent), center = center, radius = radiusPx),
        radius = radiusPx,
        center = center,
    )
}

private const val DRIFT_MILLIS = 24_000

/** The glows are brighter on the light theme, where they would otherwise wash out. */
private const val DARK_GLOW_ALPHA = 0.32f
private const val LIGHT_GLOW_ALPHA = 0.45f

/** How far a glow's center wanders, as a share of the screen's shorter side. */
private const val WOBBLE_SHARE = 0.08f
