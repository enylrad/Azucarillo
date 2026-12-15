package es.enylrad.azucarillo.core.designsystem.component

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import es.enylrad.azucarillo.core.designsystem.motion.AzMotion
import es.enylrad.azucarillo.core.designsystem.preview.AzPreviewColumn
import es.enylrad.azucarillo.core.designsystem.theme.AzucarilloTheme

/** Thin glowing progress track. A null [progress] is indeterminate: a highlight sweeps along it. */
@Composable
fun AzProgressBar(progress: Float?, modifier: Modifier = Modifier) {
    val colors = AzucarilloTheme.colors
    val accent = AzucarilloTheme.accent
    val animated by animateFloatAsState((progress ?: 0f).coerceIn(0f, 1f), tween(AzMotion.MEDIUM), label = "progress")
    val sweep by rememberInfiniteTransition(label = "progressSweep").animateFloat(
        -SWEEP_SHARE,
        1f,
        infiniteRepeatable(tween(SWEEP_MILLIS, easing = LinearEasing)),
        label = "progressSweepX",
    )
    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .height(Height)
            .clip(AzucarilloTheme.shapes.pill)
            .background(colors.glassStrong),
    ) {
        val fill = Brush.horizontalGradient(listOf(accent.glow, accent.main))
        val bar = if (progress == null) {
            Modifier.offset { IntOffset((maxWidth * sweep).roundToPx(), 0) }.width(maxWidth * SWEEP_SHARE)
        } else {
            Modifier.fillMaxWidth(animated)
        }
        Box(
            bar
                .fillMaxHeight()
                .clip(AzucarilloTheme.shapes.pill)
                .background(fill),
        )
    }
}

@PreviewLightDark
@Composable
private fun AzProgressBarPreview() {
    AzPreviewColumn {
        AzProgressBar(progress = 0.6f)
        AzProgressBar(progress = null)
    }
}

private val Height = 6.dp

/** The indeterminate highlight's width as a share of the track; it starts fully off the left edge. */
private const val SWEEP_SHARE = 0.4f
private const val SWEEP_MILLIS = 1200
