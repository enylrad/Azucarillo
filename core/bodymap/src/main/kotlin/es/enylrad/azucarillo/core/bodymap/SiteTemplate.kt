package es.enylrad.azucarillo.core.bodymap

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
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
import kotlin.math.min

/**
 * One paper template drawn big, with its numbered points: the abdomen template (both lobes) or the
 * thigh template for one [side] of an arm or a leg. [mark] decides how each point looks; with
 * [onSiteClick], tapping a point reports it. The drawing fits and centers itself in whatever size
 * [modifier] gives it; [templateAspectRatio] gives a size with no empty margins.
 */
@Composable
fun SiteTemplate(
    zone: Zone,
    side: Side,
    mark: (Site) -> SiteMark,
    modifier: Modifier = Modifier,
    onSiteClick: ((Site) -> Unit)? = null,
    contentDescription: String? = null,
) {
    val template = zone.template
    val bounds = TemplateGeometry.bounds(template)
    val sites = TemplateGeometry.sitesOf(zone, side)
    val colors = AzucarilloTheme.colors
    val accent = accentColors(zone.accent, colors.isDark)
    val measurer = rememberTextMeasurer()
    val pulse by rememberInfiniteTransition(label = "sitePulse").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(PULSE_MILLIS, easing = LinearEasing), RepeatMode.Restart),
        label = "pulse",
    )
    val tapModifier = if (onSiteClick == null) {
        Modifier
    } else {
        Modifier.pointerInput(zone, side) {
            detectTapGestures { tap ->
                val mapper = Mapper(bounds, Size(size.width.toFloat(), size.height.toFloat()))
                val reach = mapper.scale * TemplateGeometry.SITE_RADIUS * 1.5f
                fun distanceTo(site: Site) = (mapper.toPx(TemplateGeometry.position(site)) - tap).getDistance()
                sites.minByOrNull(::distanceTo)
                    ?.takeIf { distanceTo(it) < reach }
                    ?.let(onSiteClick)
            }
        }
    }
    Canvas(
        modifier = modifier
            .semantics { if (contentDescription != null) this.contentDescription = contentDescription }
            .then(tapModifier),
    ) {
        val mapper = Mapper(bounds, size)
        drawTemplateBody(template, sites, mapper, accent.main.copy(alpha = if (colors.isDark) 0.22f else 0.18f))
        if (template == Template.ABDOMEN) {
            drawCircle(colors.bodyOutline, radius = mapper.scale * 0.22f, center = mapper.toPx(TemplateGeometry.navel))
        }
        sites.forEach { site ->
            drawSite(site, mark(site), mapper, measurer, pulse, accent.glow)
        }
    }
}

/** Width over height of the template [this] zone uses, to size a [SiteTemplate] snugly. */
val Zone.templateAspectRatio: Float
    get() = TemplateGeometry.bounds(template).let { it.width / it.height }

/** Maps template units to pixels, keeping the aspect ratio and centering the drawing. */
internal class Mapper(private val bounds: Rect, size: Size) {
    val scale: Float = min(size.width / bounds.width, size.height / bounds.height)
    private val offsetX = (size.width - bounds.width * scale) / 2
    private val offsetY = (size.height - bounds.height * scale) / 2

    fun toPx(point: Offset) = Offset(
        x = (point.x - bounds.left) * scale + offsetX,
        y = (point.y - bounds.top) * scale + offsetY,
    )
}

/**
 * The template's own shape, like the cut-out paper: two lobes joined by a bridge for the abdomen, a
 * rounded strip for a limb. Drawn opaque inside a translucent layer, so overlapping strokes don't
 * add up into darker patches.
 */
private fun DrawScope.drawTemplateBody(template: Template, sites: List<Site>, mapper: Mapper, color: Color) {
    val opaque = color.copy(alpha = 1f)
    drawIntoCanvas { canvas ->
        canvas.saveLayer(Rect(Offset.Zero, size), Paint().apply { alpha = color.alpha })
        when (template) {
            Template.ABDOMEN -> {
                sites.groupBy { it.side }.values.forEach { lobe ->
                    val points = lobe.sortedBy { it.number }.map { mapper.toPx(TemplateGeometry.position(it)) }
                    val path = Path().apply {
                        moveTo(points.first().x, points.first().y)
                        points.drop(1).forEach { lineTo(it.x, it.y) }
                        close()
                    }
                    val rounded = Stroke(width = mapper.scale * 1.9f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    drawPath(path, opaque, style = rounded)
                    drawPath(path, opaque)
                }
                // The bridge over the navel that joins both lobes.
                drawLine(
                    color = opaque,
                    start = mapper.toPx(Offset(-1.8f, 3.0f)),
                    end = mapper.toPx(Offset(1.8f, 3.0f)),
                    strokeWidth = mapper.scale * 1.2f,
                    cap = StrokeCap.Round,
                )
            }

            Template.LIMB -> {
                val topLeft = mapper.toPx(Offset(-2.3f, -0.9f))
                val bottomRight = mapper.toPx(Offset(2.3f, 7.7f))
                val stripSize = Size(bottomRight.x - topLeft.x, bottomRight.y - topLeft.y)
                drawRoundRect(opaque, topLeft, stripSize, CornerRadius(mapper.scale * 1.1f))
            }
        }
        canvas.restore()
    }
}

private fun DrawScope.drawSite(
    site: Site,
    mark: SiteMark,
    mapper: Mapper,
    measurer: TextMeasurer,
    pulse: Float,
    glow: Color,
) {
    val center = mapper.toPx(TemplateGeometry.position(site))
    val radius = mapper.scale * TemplateGeometry.SITE_RADIUS * if (mark.pulse) 1.12f else 1f
    if (mark.pulse) {
        // Two rings spreading out, so the next point is impossible to miss.
        listOf(pulse, (pulse + 0.5f) % 1f).forEach { spread ->
            drawCircle(
                color = glow.copy(alpha = (1f - spread) * 0.6f),
                radius = radius * (1f + spread * 0.9f),
                center = center,
                style = Stroke(width = radius * 0.18f),
            )
        }
        drawCircle(glow.copy(alpha = 0.45f), radius = radius * 1.18f, center = center)
    }
    drawCircle(mark.fill, radius = radius, center = center)
    val rim = Stroke(width = radius * 0.08f)
    drawCircle(Color.White.copy(alpha = 0.35f), radius = radius, center = center, style = rim)
    if (mark.check) {
        val path = Path().apply {
            moveTo(center.x - radius * 0.42f, center.y + radius * 0.02f)
            lineTo(center.x - radius * 0.1f, center.y + radius * 0.34f)
            lineTo(center.x + radius * 0.45f, center.y - radius * 0.32f)
        }
        drawPath(path, mark.content, style = Stroke(width = radius * 0.2f, cap = StrokeCap.Round))
    } else {
        val numberStyle = TextStyle(
            color = mark.content,
            fontSize = (radius * 1.05f).toSp(),
            fontWeight = FontWeight.Black,
        )
        val layout = measurer.measure(site.number.toString(), numberStyle)
        drawText(layout, topLeft = Offset(center.x - layout.size.width / 2f, center.y - layout.size.height / 2f))
    }
    if (mark.crossed) {
        val arm = radius * 0.62f
        drawLine(
            color = mark.content,
            start = Offset(center.x - arm, center.y - arm),
            end = Offset(center.x + arm, center.y + arm),
            strokeWidth = radius * 0.14f,
            cap = StrokeCap.Round,
        )
    }
}

private const val PULSE_MILLIS = 1600
