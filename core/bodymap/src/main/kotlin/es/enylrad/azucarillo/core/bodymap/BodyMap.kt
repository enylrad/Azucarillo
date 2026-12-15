package es.enylrad.azucarillo.core.bodymap

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.center
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.DrawStyle
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.util.lerp
import es.enylrad.azucarillo.core.designsystem.preview.AzPreviewColumn
import es.enylrad.azucarillo.core.designsystem.semantics.contentDescription
import es.enylrad.azucarillo.core.designsystem.theme.AzucarilloTheme
import es.enylrad.azucarillo.core.designsystem.theme.accentColors
import es.enylrad.azucarillo.core.rotation.model.Side
import es.enylrad.azucarillo.core.rotation.model.Site
import es.enylrad.azucarillo.core.rotation.model.Template
import es.enylrad.azucarillo.core.rotation.model.Zone
import es.enylrad.azucarillo.core.rotation.model.template
import es.enylrad.azucarillo.core.rotation.model.usageBySite
import es.enylrad.azucarillo.core.rotation.preview.PreviewRotation
import kotlin.math.atan2

/**
 * A whole body, drawn as the child sees themselves: their left on the screen's left. Each zone
 * shows where its template goes (abdomen around the navel, thigh template on each thigh and on the
 * outside of each upper arm).
 *
 * - [highlight]: the zone side of that site glows and the site itself beats, as on the home screen.
 * - [dots]: small colored points on sites, as on the control map.
 * - [onSiteClick]: tapping near a site reports it.
 */
@Composable
fun BodyMap(
    modifier: Modifier = Modifier,
    highlight: Site? = null,
    dots: Map<Site, Color> = emptyMap(),
    dotRadius: Float = 0.2f,
    onSiteClick: ((Site) -> Unit)? = null,
    contentDescription: String? = null,
    showLabels: Boolean = true,
) {
    val colors = AzucarilloTheme.colors
    val dark = colors.isDark
    val measurer = rememberTextMeasurer()
    val leftLabel = stringResource(R.string.bodymap_left_short)
    val rightLabel = stringResource(R.string.bodymap_right_short)
    val labelColor = colors.textSecondary
    val pulse by rememberSitePulse()
    val lights = rememberLights(highlight)
    Canvas(
        modifier = modifier
            .aspectRatio(BODY_BOUNDS.width / BODY_BOUNDS.height)
            .contentDescription(contentDescription)
            .pointTaps(Site.ALL, BODY_BOUNDS, TAP_REACH, ::bodyPosition, onSiteClick),
    ) {
        val mapper = Mapper(BODY_BOUNDS, size)
        drawSilhouette(mapper, colors.body, colors.bodyOutline)
        // Every zone shows faintly where its template goes; the highlighted side glows.
        Zone.entries.forEach { zone ->
            val accent = accentColors(zone.accent, dark)
            Side.entries.forEach { side ->
                // Added up, so the side stays lit when the light moves between two of its points.
                val light = lights.filterKeys { it.zone == zone && it.side == side }.values
                    .fold(0f) { sum, state -> sum + state.value }.coerceAtMost(1f)
                val area = regionOf(zone, side, lobeOnly = zone.template == Template.ABDOMEN)
                val activeAlpha = AREA_ACTIVE_ALPHA + AREA_PULSE_ALPHA * (1f - pulse)
                drawArea(area, mapper, accent.fill.copy(alpha = lerp(AREA_ALPHA, activeAlpha, light)))
                if (light > 0f) {
                    drawArea(area, mapper, accent.main.fade(light), Stroke(width = mapper.scale * AREA_OUTLINE))
                }
            }
        }
        val dotPx = mapper.scale * dotRadius
        val dotOutline = Stroke(width = mapper.scale * DOT_OUTLINE)
        dots.forEach { (site, color) ->
            drawOutlinedCircle(color, colors.bodyOutline, dotPx, mapper.toPx(bodyPosition(site)), dotOutline)
        }
        lights.forEach { (site, state) ->
            val light = state.value
            val center = mapper.toPx(bodyPosition(site))
            val accent = accentColors(site.zone.accent, dark)
            val radius = mapper.scale * HIGHLIGHT_RADIUS
            drawPulseRing(HighlightRing, accent.glow, radius, center, spread = pulse, light = light)
            drawCircle(colors.siteHalo.fade(light), radius = radius * HIGHLIGHT_HALO, center = center)
            drawCircle(accent.main.fade(light), radius = radius, center = center)
        }
        // Too small to read when the body is tiny; the screen then names the side itself.
        if (!showLabels) return@Canvas
        val labelStyle = TextStyle(
            color = labelColor,
            fontSize = (mapper.scale * LABEL_SIZE).toSp(),
            fontWeight = FontWeight.Black,
        )
        val left = measurer.measure(leftLabel, labelStyle)
        val right = measurer.measure(rightLabel, labelStyle)
        drawText(left, topLeft = mapper.toPx(Offset(0.2f, 0.3f)))
        drawText(right, topLeft = mapper.toPx(Offset(9.8f, 0.3f)) - Offset(right.size.width.toFloat(), 0f))
    }
}

/** The body drawing's own units: 10 wide, 22 tall. */
private val BODY_BOUNDS = Rect(0f, 0f, 10f, 22f)

/**
 * Where each zone's template goes: faint on every zone; the highlighted side brighter, and
 * brighter still at the start of each beat.
 */
private const val AREA_ALPHA = 0.18f
private const val AREA_ACTIVE_ALPHA = 0.55f
private const val AREA_PULSE_ALPHA = 0.2f

/**
 * A limb template's area along its arm or thigh: from and to these fractions of the limb's length,
 * and this much narrower on each edge, so it stays inside the outline.
 */
private const val LIMB_AREA_START = 0.08f
private const val LIMB_AREA_END = 0.92f
private const val LIMB_AREA_INSET = 0.15f

/** A fraction's middle, where a strip's axis runs. */
private const val MIDDLE = 0.5f

/** The template areas' corners and the highlighted one's outline, in body units. */
private const val AREA_CORNER = 0.6f
private const val AREA_OUTLINE = 0.12f

/** The LEFT/RIGHT labels' size, in body units. */
private const val LABEL_SIZE = 0.75f

/** How far from a site, in body units, a tap still counts as touching it. */
private const val TAP_REACH = 0.5f

/** Outline of the control map's dots, in body units. */
private const val DOT_OUTLINE = 0.04f

/** The highlighted site, in body units, and the halo around it, as a multiple of its radius. */
private const val HIGHLIGHT_RADIUS = 0.32f
private const val HIGHLIGHT_HALO = 1.15f

/** One wide ring that spreads far, readable even when the whole body is small. */
private val HighlightRing = PulseRing(startAlpha = 0.7f, growth = 1.6f, width = 0.35f)

/** Mirrors an x coordinate from the left half of the body to the right one. */
private fun mirror(x: Float) = BODY_BOUNDS.width - x

/**
 * A straight band of the body, in body units: a limb of the silhouette, or the area a template
 * covers. It runs from [start] to [end] and is [width] across.
 */
private class Strip(val start: Offset, val end: Offset, val width: Float) {
    private val length = (end - start).getDistance()

    /** Unit vector from [start] to [end]. */
    private val axis = (end - start) / length

    /** Unit vector across the strip, towards the screen's right when the strip points down. */
    private val across = Offset(axis.y, -axis.x)

    val center: Offset get() = (start + end) / 2f

    val size: Size get() = Size(width, length)

    /** Clockwise turn, in degrees, from a strip pointing straight down to this one. */
    val degrees: Float get() = Math.toDegrees(atan2(-axis.x, axis.y).toDouble()).toFloat()

    /** The same strip on the child's other side. */
    fun mirrored() = Strip(start.copy(x = mirror(start.x)), end.copy(x = mirror(end.x)), width)

    /** The part between [from] and [to] (fractions of its length), [inset] narrower on each edge. */
    fun part(from: Float, to: Float, inset: Float) = Strip(pointAlong(from), pointAlong(to), width - 2 * inset)

    /**
     * The point at [fraction] of the strip: x across it (0 at the left edge when pointing down), y
     * along it from [start].
     */
    fun pointAt(fraction: Offset): Offset = pointAlong(fraction.y) + across * ((fraction.x - MIDDLE) * width)

    private fun pointAlong(fraction: Float) = start + axis * (fraction * length)
}

/** The silhouette's limbs on the child's left; the right ones are their mirror. */
private val UpperArm = Strip(Offset(2.6f, 3.9f), Offset(1.6f, 7.7f), width = 1.5f)
private val Forearm = Strip(Offset(1.6f, 7.7f), Offset(1.2f, 11.2f), width = 1.2f)
private val Thigh = Strip(Offset(3.95f, 11.6f), Offset(3.85f, 16.6f), width = 2.1f)
private val Shin = Strip(Offset(3.85f, 16.6f), Offset(3.8f, 20.6f), width = 1.6f)

/** The abdomen template around the navel, and one of its lobes, on the child's left. */
private val Abdomen = Strip(Offset(5f, 6.7f), Offset(5f, 9.5f), width = 3.9f)
private val AbdomenLobe = Strip(Offset(4.025f, 6.7f), Offset(4.025f, 9.5f), width = 1.95f)

/**
 * Where a template sits on the body. The abdomen template spans both sides around the navel
 * ([lobeOnly] narrows it to one lobe, for highlighting); a limb template lies along one thigh or
 * one upper arm, inside its outline.
 */
private fun regionOf(zone: Zone, side: Side, lobeOnly: Boolean = false): Strip {
    val left = when (zone) {
        Zone.ABDOMEN -> if (lobeOnly) AbdomenLobe else Abdomen
        Zone.ARMS -> UpperArm.part(LIMB_AREA_START, LIMB_AREA_END, LIMB_AREA_INSET)
        Zone.LEGS -> Thigh.part(LIMB_AREA_START, LIMB_AREA_END, LIMB_AREA_INSET)
    }
    return if (side == Side.LEFT || (zone == Zone.ABDOMEN && !lobeOnly)) left else left.mirrored()
}

/** Where [site] falls on the body: its template position mapped onto that template's region. */
internal fun bodyPosition(site: Site): Offset = regionOf(site.zone, site.side).pointAt(TemplateGeometry.fraction(site))

/** A template's area as a rounded band turned along its strip, filled or with [style]. */
private fun DrawScope.drawArea(area: Strip, mapper: Mapper, color: Color, style: DrawStyle = Fill) {
    val center = mapper.toPx(area.center)
    val size = area.size * mapper.scale
    rotate(area.degrees, pivot = center) {
        drawRoundRect(color, center - size.center, size, CornerRadius(mapper.scale * AREA_CORNER), style = style)
    }
}

/** A friendly, faceless figure (a face would suggest a mirror view, which flips the sides). */
private fun DrawScope.drawSilhouette(mapper: Mapper, fill: Color, outline: Color) {
    val unit = mapper.scale
    val stroke = Stroke(width = unit * 0.12f, cap = StrokeCap.Round)
    fun limbOutline(from: Offset, to: Offset, width: Float) {
        val outlineWidth = (width + 0.24f) * unit
        drawLine(outline, mapper.toPx(from), mapper.toPx(to), strokeWidth = outlineWidth, cap = StrokeCap.Round)
    }
    fun limbFill(from: Offset, to: Offset, width: Float) {
        drawLine(fill, mapper.toPx(from), mapper.toPx(to), strokeWidth = width * unit, cap = StrokeCap.Round)
    }
    val bothSides = listOf<(Float) -> Float>({ it }, ::mirror)
    val limbs = listOf(UpperArm, Forearm, Thigh, Shin).flatMap { listOf(it, it.mirrored()) }
    limbs.forEach { limbOutline(it.start, it.end, it.width) }
    val torso = Rect(mapper.toPx(Offset(2.75f, 3.2f)), mapper.toPx(Offset(7.25f, 12.4f)))
    drawRoundRect(
        color = outline,
        topLeft = torso.topLeft - Offset(unit * 0.12f, unit * 0.12f),
        size = Size(torso.width + unit * 0.24f, torso.height + unit * 0.24f),
        cornerRadius = CornerRadius(unit * 1.4f),
    )
    limbs.forEach { limbFill(it.start, it.end, it.width) }
    drawRoundRect(fill, torso.topLeft, torso.size, CornerRadius(unit * 1.3f))
    // Hands and feet.
    for (side in bothSides) {
        val hand = mapper.toPx(Offset(side(1.15f), 11.6f))
        drawOutlinedCircle(fill, outline, radius = unit * 0.75f, center = hand, stroke)
        val foot = mapper.toPx(Offset(side(3.8f) - 0.9f, 20.4f))
        val footSize = Size(unit * 1.8f, unit * 0.9f)
        drawOval(fill, topLeft = foot, size = footSize)
        drawOval(outline, topLeft = foot, size = footSize, style = stroke)
    }
    // Neck and head.
    drawRoundRect(fill, mapper.toPx(Offset(4.4f, 2.4f)), Size(unit * 1.2f, unit * 1.2f), CornerRadius(unit * 0.3f))
    val head = mapper.toPx(Offset(5f, 1.65f))
    drawOutlinedCircle(fill, outline, radius = unit * 1.45f, center = head, stroke)
    // Navel and the line between the legs.
    drawCircle(outline, radius = unit * 0.16f, center = mapper.toPx(Offset(5f, 8.1f)))
    val crotch = Path().apply {
        val top = mapper.toPx(Offset(5f, 11.4f))
        val bottom = mapper.toPx(Offset(5f, 12.4f))
        moveTo(top.x, top.y)
        lineTo(bottom.x, bottom.y)
    }
    drawPath(crotch, outline, style = stroke)
}

@PreviewLightDark
@Composable
private fun BodyMapPreview() {
    AzPreviewColumn {
        BodyMap(highlight = PreviewRotation.state.nextSite(Zone.ABDOMEN))
    }
}

@PreviewLightDark
@Composable
private fun BodyMapRecencyPreview() {
    val today = PreviewRotation.today
    val dots = usageBySite(PreviewRotation.injections).mapValues { (_, usage) -> recencyColor(usage.recency(today)) }
    AzPreviewColumn {
        BodyMap(dots = dots, showLabels = false)
    }
}
