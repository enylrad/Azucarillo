package es.enylrad.azucarillo.core.bodymap

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import es.enylrad.azucarillo.core.designsystem.theme.AzucarilloTheme
import es.enylrad.azucarillo.core.designsystem.theme.accentColors
import es.enylrad.azucarillo.core.rotation.model.Side
import es.enylrad.azucarillo.core.rotation.model.Site
import es.enylrad.azucarillo.core.rotation.model.Template
import es.enylrad.azucarillo.core.rotation.model.Zone
import es.enylrad.azucarillo.core.rotation.model.template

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
    val pulse by rememberInfiniteTransition(label = "bodyPulse").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1600, easing = LinearEasing), RepeatMode.Restart),
        label = "pulse",
    )
    val tapModifier = if (onSiteClick == null) {
        Modifier
    } else {
        Modifier.pointerInput(Unit) {
            detectTapGestures { tap ->
                val mapper = Mapper(BODY_BOUNDS, Size(size.width.toFloat(), size.height.toFloat()))
                Site.ALL.minByOrNull { (mapper.toPx(bodyPosition(it)) - tap).getDistance() }
                    ?.takeIf { (mapper.toPx(bodyPosition(it)) - tap).getDistance() < mapper.scale * 0.5f }
                    ?.let(onSiteClick)
            }
        }
    }
    Canvas(
        modifier = modifier
            .aspectRatio(BODY_BOUNDS.width / BODY_BOUNDS.height)
            .semantics { if (contentDescription != null) this.contentDescription = contentDescription }
            .then(tapModifier),
    ) {
        val mapper = Mapper(BODY_BOUNDS, size)
        drawSilhouette(mapper, colors.body, colors.bodyOutline)
        // Every zone shows faintly where its template goes; the highlighted side glows.
        Zone.entries.forEach { zone ->
            val accent = accentColors(zone.accent, dark)
            Side.entries.forEach { side ->
                val active = highlight != null && highlight.zone == zone && highlight.side == side
                val area = regionOf(zone, side, lobeOnly = zone.template == Template.ABDOMEN)
                val rect = Rect(mapper.toPx(area.topLeft), mapper.toPx(area.bottomRight))
                drawRoundRect(
                    color = accent.main.copy(alpha = if (active) 0.55f + 0.2f * (1f - pulse) else 0.18f),
                    topLeft = rect.topLeft,
                    size = rect.size,
                    cornerRadius = CornerRadius(mapper.scale * 0.6f),
                )
                if (active) {
                    drawRoundRect(
                        color = accent.main,
                        topLeft = rect.topLeft,
                        size = rect.size,
                        cornerRadius = CornerRadius(mapper.scale * 0.6f),
                        style = Stroke(width = mapper.scale * 0.12f),
                    )
                }
            }
        }
        val dotPx = mapper.scale * dotRadius
        val dotOutline = Stroke(width = mapper.scale * 0.04f)
        dots.forEach { (site, color) ->
            val center = mapper.toPx(bodyPosition(site))
            drawCircle(color, radius = dotPx, center = center)
            drawCircle(colors.bodyOutline, radius = dotPx, center = center, style = dotOutline)
        }
        if (highlight != null) {
            val center = mapper.toPx(bodyPosition(highlight))
            val accent = accentColors(highlight.zone.accent, dark)
            val radius = mapper.scale * 0.32f
            drawCircle(
                color = accent.glow.copy(alpha = (1f - pulse) * 0.7f),
                radius = radius * (1f + pulse * 1.6f),
                center = center,
                style = Stroke(width = radius * 0.35f),
            )
            drawCircle(Color.White, radius = radius * 1.15f, center = center)
            drawCircle(accent.main, radius = radius, center = center)
        }
        // Too small to read when the body is tiny; the screen then names the side itself.
        if (!showLabels) return@Canvas
        val labelStyle = TextStyle(
            color = labelColor,
            fontSize = (mapper.scale * 0.75f).toSp(),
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

/** Mirrors an x coordinate from the left half of the body to the right one. */
private fun mirror(x: Float) = BODY_BOUNDS.width - x

/**
 * Where a template sits on the body. The abdomen template spans both sides around the navel
 * ([lobeOnly] narrows it to one lobe, for highlighting); a limb template sits on one thigh or one
 * upper arm.
 */
private fun regionOf(zone: Zone, side: Side, lobeOnly: Boolean = false): Rect {
    val left = when (zone) {
        Zone.ABDOMEN -> if (lobeOnly) Rect(3.05f, 6.7f, 5f, 9.5f) else Rect(3.05f, 6.7f, 6.95f, 9.5f)
        Zone.ARMS -> Rect(0.95f, 4.1f, 2.85f, 7.6f)
        Zone.LEGS -> Rect(2.85f, 12.1f, 4.95f, 15.9f)
    }
    if (side == Side.LEFT || (zone == Zone.ABDOMEN && !lobeOnly)) return left
    return Rect(mirror(left.right), left.top, mirror(left.left), left.bottom)
}

/** Where [site] falls on the body: its template position mapped onto that template's region. */
internal fun bodyPosition(site: Site): Offset {
    val region = regionOf(site.zone, site.side)
    val fraction = TemplateGeometry.fraction(site)
    return Offset(region.left + fraction.x * region.width, region.top + fraction.y * region.height)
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
    val limbs = buildList {
        for (side in bothSides) {
            add(Triple(Offset(side(2.6f), 3.9f), Offset(side(1.6f), 7.7f), 1.5f)) // upper arm
            add(Triple(Offset(side(1.6f), 7.7f), Offset(side(1.2f), 11.2f), 1.2f)) // forearm
            add(Triple(Offset(side(3.95f), 11.6f), Offset(side(3.85f), 16.6f), 2.1f)) // thigh
            add(Triple(Offset(side(3.85f), 16.6f), Offset(side(3.8f), 20.6f), 1.6f)) // shin
        }
    }
    limbs.forEach { (from, to, width) -> limbOutline(from, to, width) }
    val torso = Rect(mapper.toPx(Offset(2.75f, 3.2f)), mapper.toPx(Offset(7.25f, 12.4f)))
    drawRoundRect(
        color = outline,
        topLeft = torso.topLeft - Offset(unit * 0.12f, unit * 0.12f),
        size = Size(torso.width + unit * 0.24f, torso.height + unit * 0.24f),
        cornerRadius = CornerRadius(unit * 1.4f),
    )
    limbs.forEach { (from, to, width) -> limbFill(from, to, width) }
    drawRoundRect(fill, torso.topLeft, torso.size, CornerRadius(unit * 1.3f))
    // Hands and feet.
    for (side in bothSides) {
        val hand = mapper.toPx(Offset(side(1.15f), 11.6f))
        drawCircle(fill, radius = unit * 0.75f, center = hand)
        drawCircle(outline, radius = unit * 0.75f, center = hand, style = stroke)
        val foot = mapper.toPx(Offset(side(3.8f) - 0.9f, 20.4f))
        val footSize = Size(unit * 1.8f, unit * 0.9f)
        drawOval(fill, topLeft = foot, size = footSize)
        drawOval(outline, topLeft = foot, size = footSize, style = stroke)
    }
    // Neck and head.
    drawRoundRect(fill, mapper.toPx(Offset(4.4f, 2.4f)), Size(unit * 1.2f, unit * 1.2f), CornerRadius(unit * 0.3f))
    val head = mapper.toPx(Offset(5f, 1.65f))
    drawCircle(fill, radius = unit * 1.45f, center = head)
    drawCircle(outline, radius = unit * 1.45f, center = head, style = stroke)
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
