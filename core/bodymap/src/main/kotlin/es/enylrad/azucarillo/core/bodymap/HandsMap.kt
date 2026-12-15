package es.enylrad.azucarillo.core.bodymap

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import es.enylrad.azucarillo.core.designsystem.component.AzText
import es.enylrad.azucarillo.core.designsystem.motion.AzMotion
import es.enylrad.azucarillo.core.designsystem.preview.AzPreviewColumn
import es.enylrad.azucarillo.core.designsystem.semantics.contentDescription
import es.enylrad.azucarillo.core.designsystem.theme.AzAccent
import es.enylrad.azucarillo.core.designsystem.theme.AzucarilloTheme
import es.enylrad.azucarillo.core.designsystem.theme.accentColors
import es.enylrad.azucarillo.core.rotation.model.Fingertip
import es.enylrad.azucarillo.core.rotation.model.Side
import es.enylrad.azucarillo.core.rotation.preview.PreviewFingers

/**
 * The child's two hands with a point on every fingertip, each under its side's name. The palms face
 * the child: their left hand is on the screen's left, thumbs outwards. [mark] decides how each point
 * looks; [highlight], when given, lights up that whole finger and its hand's name; with
 * [onFingertipClick], tapping near a fingertip reports it.
 */
@Composable
fun HandsMap(
    mark: (Fingertip) -> SiteMark,
    modifier: Modifier = Modifier,
    highlight: Fingertip? = null,
    onFingertipClick: ((Fingertip) -> Unit)? = null,
    contentDescription: String? = null,
) {
    val colors = AzucarilloTheme.colors
    val accent = accentColors(AzAccent.Fingers, colors.isDark)
    val pulse by rememberSitePulse()
    val marks = Fingertip.ALL.associateWith { fingertip -> key(fingertip) { rememberAnimatedMark(mark(fingertip)) } }
    val lights = rememberLights(highlight)
    Column(modifier) {
        Row(Modifier.fillMaxWidth()) {
            Side.entries.forEach { side -> HandName(side, lit = highlight?.side == side, Modifier.weight(1f)) }
        }
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(HandGeometry.bounds.width / HandGeometry.bounds.height)
                .contentDescription(contentDescription)
                .pointTaps(Fingertip.ALL, HandGeometry.bounds, TAP_REACH, HandGeometry::position, onFingertipClick),
        ) {
            val mapper = Mapper(HandGeometry.bounds, size)
            Side.entries.forEach { side ->
                drawHand(side, mapper, colors.body, colors.bodyOutline) { fingertip ->
                    accent.main.copy(alpha = LIT_ALPHA * (lights[fingertip]?.value ?: 0f))
                }
            }
            val radius = mapper.scale * HandGeometry.POINT_RADIUS
            Fingertip.ALL.forEach { fingertip ->
                val center = mapper.toPx(HandGeometry.position(fingertip))
                drawMark(marks.getValue(fingertip), center, radius, pulse, accent.glow, colors.siteRim, label = null)
            }
        }
    }
}

/** LEFT or RIGHT over its hand, in the fingers' color while it is that hand's turn. */
@Composable
private fun HandName(side: Side, lit: Boolean, modifier: Modifier = Modifier) {
    val colors = AzucarilloTheme.colors
    val color by animateColorAsState(
        if (lit) accentColors(AzAccent.Fingers, colors.isDark).main else colors.textSecondary,
        tween(AzMotion.SLOW),
        label = "handName",
    )
    AzText(
        stringResource(side.loudNameRes),
        modifier = modifier,
        style = AzucarilloTheme.typography.label,
        color = color,
        textAlign = TextAlign.Center,
        maxLines = 1,
    )
}

/**
 * One open palm, each finger under its own [tint]. It has the palm's lines and no nails: seen from the
 * back, left and right would swap.
 */
private fun DrawScope.drawHand(
    side: Side,
    mapper: Mapper,
    fill: Color,
    outline: Color,
    tint: (Fingertip) -> Color,
) {
    val fingers = Fingertip.ALL.filter { it.side == side }.associateWith(HandGeometry::finger)
    val areas = listOf(HandGeometry.wrist(side), HandGeometry.palm(side))
    // Every outline first and every fill on top, so the parts join without lines between them.
    areas.forEach { drawArea(it.inflate(OUTLINE), mapper, outline) }
    fingers.values.forEach { finger -> drawFinger(finger, mapper, outline, grow = OUTLINE) }
    fingers.forEach { (fingertip, finger) ->
        drawFinger(finger, mapper, fill)
        drawFingerTint(finger, mapper, tint(fingertip))
    }
    areas.forEach { drawArea(it, mapper, fill) }
    val line = Stroke(width = mapper.scale * OUTLINE, cap = StrokeCap.Round)
    PalmLines.forEach { (start, bend, end) ->
        val path = Path().apply {
            val from = mapper.toPx(start.onSide(side))
            val control = mapper.toPx(bend.onSide(side))
            val to = mapper.toPx(end.onSide(side))
            moveTo(from.x, from.y)
            quadraticTo(control.x, control.y, to.x, to.y)
        }
        drawPath(path, outline, style = line)
    }
}

private fun DrawScope.drawArea(area: Rect, mapper: Mapper, color: Color) {
    val px = mapper.toPx(area)
    drawRoundRect(color, px.topLeft, px.size, CornerRadius(mapper.scale * PALM_CORNER))
}

/** A finger as one thick line with round ends, [grow] wider on each edge. */
private fun DrawScope.drawFinger(
    finger: HandGeometry.FingerShape,
    mapper: Mapper,
    color: Color,
    grow: Float = 0f,
) {
    val width = (finger.width + 2 * grow) * mapper.scale
    drawLine(color, mapper.toPx(finger.base), mapper.toPx(finger.tip), strokeWidth = width, cap = StrokeCap.Round)
}

/** A [color] over the whole finger that fades away towards the palm, so it never ends in a hard edge. */
private fun DrawScope.drawFingerTint(finger: HandGeometry.FingerShape, mapper: Mapper, color: Color) {
    val tip = mapper.toPx(finger.tip)
    val base = mapper.toPx(finger.base)
    val fade = Brush.linearGradient(listOf(color, color.copy(alpha = 0f)), start = tip, end = base)
    drawLine(fade, base, tip, strokeWidth = finger.width * mapper.scale, cap = StrokeCap.Round)
}

/** The left palm's lines, as start, bend and end: around the thumb, across the middle and under the fingers. */
private val PalmLines = listOf(
    Triple(Offset(-5.9f, 8f), Offset(-3.9f, 8.4f), Offset(-4.3f, 11.1f)),
    Triple(Offset(-5.6f, 7.9f), Offset(-3.8f, 8f), Offset(-2.5f, 9.5f)),
    Triple(Offset(-4.7f, 7.2f), Offset(-3.7f, 8.1f), Offset(-1.9f, 7.9f)),
)

@PreviewLightDark
@Composable
private fun HandsMapPreview() {
    val state = PreviewFingers.state
    AzPreviewColumn {
        HandsMap(mark = fingerRotationMarks(state.next, state.disabled), highlight = state.next)
    }
}

/** Outline and palm lines' width, and the palm's corners, in drawing units. */
private const val OUTLINE = 0.12f
private const val PALM_CORNER = 1.5f

/** How strongly the finger that goes next is tinted. */
private const val LIT_ALPHA = 0.6f

/** How far from a fingertip, in drawing units, a tap still counts: wide, since the closest one wins. */
private const val TAP_REACH = 1.6f
