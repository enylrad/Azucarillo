package es.enylrad.azucarillo.core.designsystem.component

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import es.enylrad.azucarillo.core.designsystem.preview.AzPreviewColumn
import es.enylrad.azucarillo.core.designsystem.theme.AzucarilloTheme

private const val FULL_TURN_DEGREES = 360f

/** One turn of the arc, and one stretch or shrink of its length. */
private const val SPIN_MILLIS = 900

/** The arc breathes between these lengths, so it never vanishes or closes into a ring. */
private const val SHORTEST_ARC_DEGREES = 40f
private const val LONGEST_ARC_DEGREES = 260f

/** Stroke width as a share of the spinner's size, so it scales with it. */
private const val STROKE_FRACTION = 0.12f

/** Indeterminate progress: an arc that spins while its length breathes. */
@Composable
fun AzSpinner(modifier: Modifier = Modifier, size: Dp = 28.dp, color: Color = AzucarilloTheme.accent.main) {
    val transition = rememberInfiniteTransition(label = "spinner")
    val rotation by transition.animateFloat(
        initialValue = 0f,
        targetValue = FULL_TURN_DEGREES,
        animationSpec = infiniteRepeatable(tween(SPIN_MILLIS, easing = LinearEasing)),
        label = "spinnerRotation",
    )
    val sweep by transition.animateFloat(
        initialValue = SHORTEST_ARC_DEGREES,
        targetValue = LONGEST_ARC_DEGREES,
        animationSpec = infiniteRepeatable(tween(SPIN_MILLIS, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "spinnerSweep",
    )
    Canvas(modifier.size(size)) {
        val stroke = this.size.minDimension * STROKE_FRACTION
        drawArc(
            color = color,
            startAngle = rotation,
            sweepAngle = sweep,
            useCenter = false,
            style = Stroke(width = stroke, cap = StrokeCap.Round),
        )
    }
}

@PreviewLightDark
@Composable
private fun AzSpinnerPreview() {
    AzPreviewColumn {
        AzSpinner()
    }
}
