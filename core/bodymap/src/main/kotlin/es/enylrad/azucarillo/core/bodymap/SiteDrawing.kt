package es.enylrad.azucarillo.core.bodymap

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import es.enylrad.azucarillo.core.rotation.model.Site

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

/** A ring that leaves a circle of [radius] and fades out as it grows; [spread] runs from 0 to 1. */
internal fun DrawScope.drawPulseRing(ring: PulseRing, color: Color, radius: Float, center: Offset, spread: Float) {
    drawCircle(
        color = color.copy(alpha = (1f - spread) * ring.startAlpha),
        radius = radius * (1f + spread * ring.growth),
        center = center,
        style = Stroke(width = radius * ring.width),
    )
}

/**
 * Reports the site closest to a tap, if it is within [reach] (in drawing units) of it. Without
 * [onSiteClick] the drawing doesn't take taps at all.
 */
internal fun Modifier.siteTaps(
    sites: List<Site>,
    bounds: Rect,
    reach: Float,
    position: (Site) -> Offset,
    onSiteClick: ((Site) -> Unit)?,
): Modifier {
    if (onSiteClick == null) return this
    return pointerInput(sites, bounds, reach) {
        detectTapGestures { tap ->
            val mapper = Mapper(bounds, Size(size.width.toFloat(), size.height.toFloat()))
            fun distanceTo(site: Site) = (mapper.toPx(position(site)) - tap).getDistance()
            sites.minByOrNull(::distanceTo)
                ?.takeIf { distanceTo(it) < mapper.scale * reach }
                ?.let(onSiteClick)
        }
    }
}

private const val PULSE_MILLIS = 1600
