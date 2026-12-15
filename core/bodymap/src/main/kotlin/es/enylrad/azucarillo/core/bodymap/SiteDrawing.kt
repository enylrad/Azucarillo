package es.enylrad.azucarillo.core.bodymap

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.util.lerp
import es.enylrad.azucarillo.core.designsystem.motion.AzMotion

/**
 * The beat shared by the body and the templates, from 0 to 1 and over again, so a highlighted
 * point pulses at the same pace wherever it is drawn.
 */
@Composable
internal fun rememberSitePulse(): State<Float> = rememberInfiniteTransition(label = "sitePulse").animateFloat(
    initialValue = 0f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(tween(PULSE_MILLIS, easing = LinearEasing), RepeatMode.Restart),
    label = "pulse",
)

/**
 * How lit each item is, from 0 to 1, while the light goes to [lit]: the one it leaves fades out as the
 * new one fades in, each in its place. Anything missing from the map is dark.
 */
@Composable
internal fun <T : Any> rememberLights(lit: T?): Map<T, State<Float>> {
    val transition = updateTransition(lit, label = "lights")
    return listOfNotNull(transition.currentState, transition.targetState).distinct().associateWith { item ->
        key(item) {
            transition.animateFloat({ tween(AzMotion.SLOW) }, label = "light") { if (it == item) 1f else 0f }
        }
    }
}

/** A [SiteMark] on its way from one look to another, so a point changes in place instead of jumping. */
internal class AnimatedMark(
    fill: State<Color>,
    content: State<Color>,
    next: State<Float>,
    check: State<Float>,
    crossed: State<Float>,
) {
    val fill by fill
    val content by content

    /** How much the point is the next one, already used or turned off, from 0 to 1. */
    val next by next
    val check by check
    val crossed by crossed
}

@Composable
internal fun rememberAnimatedMark(mark: SiteMark): AnimatedMark {
    val fill = animateColorAsState(mark.fill, tween(AzMotion.SLOW), label = "markFill")
    val content = animateColorAsState(mark.content, tween(AzMotion.SLOW), label = "markContent")
    val next = animateFlag(mark.pulse, label = "markNext")
    val check = animateFlag(mark.check, label = "markCheck")
    val crossed = animateFlag(mark.crossed, label = "markCrossed")
    return remember { AnimatedMark(fill, content, next, check, crossed) }
}

@Composable
private fun animateFlag(on: Boolean, label: String): State<Float> =
    animateFloatAsState(if (on) 1f else 0f, tween(AzMotion.SLOW), label = label)

/** A filled circle with an outline of the same size on top. */
internal fun DrawScope.drawOutlinedCircle(fill: Color, outline: Color, radius: Float, center: Offset, stroke: Stroke) {
    drawCircle(fill, radius = radius, center = center)
    drawCircle(outline, radius = radius, center = center, style = stroke)
}

/** How a [drawPulseRing] looks, relative to the circle it spreads from. */
internal class PulseRing(
    /** Opacity of the ring as it leaves the circle; it fades to nothing as it spreads. */
    val startAlpha: Float,
    /** How much bigger than the circle the ring ends up, as a fraction of its radius. */
    val growth: Float,
    /** Line width, as a fraction of the circle's radius. */
    val width: Float,
)

/**
 * A ring that leaves a circle of [radius] and fades out as it grows; [spread] runs from 0 to 1. With less
 * [light], from 1 to 0, the whole ring is fainter.
 */
internal fun DrawScope.drawPulseRing(
    ring: PulseRing,
    color: Color,
    radius: Float,
    center: Offset,
    spread: Float,
    light: Float,
) {
    drawCircle(
        color = color.copy(alpha = (1f - spread) * ring.startAlpha * light),
        radius = radius * (1f + spread * ring.growth),
        center = center,
        style = Stroke(width = radius * ring.width),
    )
}

/** The text inside a point, such as its number. */
internal class MarkLabel(val text: String, val measurer: TextMeasurer)

/**
 * One point drawn as its [mark] says: a circle with its [label], a tick or a line across it. The one
 * that goes next is a bit bigger and beats in [glow], following [pulse].
 */
internal fun DrawScope.drawMark(
    mark: AnimatedMark,
    center: Offset,
    radius: Float,
    pulse: Float,
    glow: Color,
    rimColor: Color,
    label: MarkLabel?,
) {
    val markRadius = radius * lerp(1f, NEXT_SCALE, mark.next)
    if (mark.next > 0f) {
        // Two rings spreading out, so the next point is impossible to miss.
        listOf(pulse, (pulse + SECOND_RING_LAG) % 1f).forEach { spread ->
            drawPulseRing(NextRing, glow, markRadius, center, spread, light = mark.next)
        }
        drawCircle(glow.copy(alpha = NEXT_HALO_ALPHA * mark.next), radius = markRadius * NEXT_HALO, center = center)
    }
    drawOutlinedCircle(mark.fill, rimColor, markRadius, center, Stroke(width = markRadius * RIM_WIDTH))
    // The tick takes the label's place: one fades out as the other fades in.
    if (mark.check > 0f) drawTick(mark.content.fade(mark.check), markRadius, center)
    if (label != null && mark.check < 1f) drawLabel(label, mark.content.fade(1f - mark.check), markRadius, center)
    if (mark.crossed > 0f) {
        val arm = Offset(markRadius * 0.62f, markRadius * 0.62f)
        drawLine(
            mark.content.fade(mark.crossed),
            center - arm,
            center + arm,
            strokeWidth = markRadius * 0.14f,
            cap = StrokeCap.Round,
        )
    }
}

/** This color at [light] of its own opacity, from 0 to 1. */
internal fun Color.fade(light: Float): Color = copy(alpha = alpha * light)

private fun DrawScope.drawTick(color: Color, radius: Float, center: Offset) {
    val path = Path().apply {
        moveTo(center.x - radius * 0.42f, center.y + radius * 0.02f)
        lineTo(center.x - radius * 0.1f, center.y + radius * 0.34f)
        lineTo(center.x + radius * 0.45f, center.y - radius * 0.32f)
    }
    drawPath(path, color, style = Stroke(width = radius * 0.2f, cap = StrokeCap.Round))
}

private fun DrawScope.drawLabel(label: MarkLabel, color: Color, radius: Float, center: Offset) {
    val style = TextStyle(color = color, fontSize = (radius * 1.05f).toSp(), fontWeight = FontWeight.Black)
    val layout = label.measurer.measure(label.text, style)
    drawText(layout, topLeft = Offset(center.x - layout.size.width / 2f, center.y - layout.size.height / 2f))
}

/**
 * Reports the point closest to a tap, if it is within [reach] (in drawing units) of it. Without
 * [onClick] the drawing doesn't take taps at all.
 */
internal fun <P> Modifier.pointTaps(
    points: List<P>,
    bounds: Rect,
    reach: Float,
    position: (P) -> Offset,
    onClick: ((P) -> Unit)?,
): Modifier {
    if (onClick == null) return this
    return pointerInput(points, bounds, reach) {
        detectTapGestures { tap ->
            val mapper = Mapper(bounds, Size(size.width.toFloat(), size.height.toFloat()))
            fun distanceTo(point: P) = (mapper.toPx(position(point)) - tap).getDistance()
            points.minByOrNull(::distanceTo)
                ?.takeIf { distanceTo(it) < mapper.scale * reach }
                ?.let(onClick)
        }
    }
}

private const val PULSE_MILLIS = 1600

/** The next point is drawn a bit bigger, inside a soft glow of this size and opacity. */
private const val NEXT_SCALE = 1.12f
private const val NEXT_HALO = 1.18f
private const val NEXT_HALO_ALPHA = 0.45f

/** Two rings half a beat apart, so one is always on its way out. */
private val NextRing = PulseRing(startAlpha = 0.6f, growth = 0.9f, width = 0.18f)
private const val SECOND_RING_LAG = 0.5f

/** The faint light rim around every point, as a fraction of its radius. */
private const val RIM_WIDTH = 0.08f
