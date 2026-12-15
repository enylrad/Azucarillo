package es.enylrad.azucarillo.core.bodymap

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import es.enylrad.azucarillo.core.bodymap.TemplateGeometry.onLimbSide
import es.enylrad.azucarillo.core.rotation.model.Side
import es.enylrad.azucarillo.core.rotation.model.Site
import es.enylrad.azucarillo.core.rotation.model.Template
import es.enylrad.azucarillo.core.rotation.model.template

/** Mirrors a left-side position, around x = 0, onto [side]; the left side keeps it as it is. */
internal fun Offset.onSide(side: Side): Offset = if (side == Side.LEFT) this else copy(x = -x)

/**
 * Where each point sits on the two paper templates, measured from the photos of the real ones, in
 * template units. Screen left is the child's own left ("as you see yourself").
 *
 * - Abdomen: two lobes around the navel. On each, 1 to 5 run down the outer arc (1 at the top,
 *   5 at the bottom near the middle) and 6, 7 come back up the inside.
 * - Limb (thigh, also used on the arm): two columns; 1 to 3 down the inner one, 4 to 7 up the
 *   outer one.
 *
 * Both templates show both sides together, mirrored, so the wide part (the abdomen's outer arc,
 * the limb's long column) always faces away from the body's middle.
 */
internal object TemplateGeometry {

    /** Radius of a point's circle, in template units. */
    const val SITE_RADIUS = 0.58f

    private val abdomenLeft: Map<Int, Offset> = mapOf(
        1 to Offset(-2.8f, 2.5f),
        2 to Offset(-3.4f, 3.8f),
        3 to Offset(-3.7f, 5.3f),
        4 to Offset(-2.9f, 6.5f),
        5 to Offset(-1.6f, 7.3f),
        6 to Offset(-2.2f, 5.0f),
        7 to Offset(-1.8f, 3.5f),
    )

    /** The left limb template's points, centered on its own strip; [onLimbSide] places it. */
    private val limbLeft: Map<Int, Offset> = mapOf(
        1 to Offset(1.3f, 1.2f),
        2 to Offset(1.3f, 3.4f),
        3 to Offset(1.3f, 5.6f),
        4 to Offset(-1.3f, 6.7f),
        5 to Offset(-1.3f, 4.5f),
        6 to Offset(-1.3f, 2.3f),
        7 to Offset(-1.3f, 0.1f),
    )

    /** One limb template's paper strip and, with a margin for the points, its bounds, centered on x = 0. */
    private val limbPaper = Rect(-2.3f, -0.9f, 2.3f, 7.7f)
    private val limbPaperBounds = Rect(-2.4f, -1.0f, 2.4f, 7.8f)

    /** Bounds of each template drawing, points plus a margin for the template's body. */
    private val abdomenBounds = Rect(-4.6f, 1.5f, 4.6f, 8.3f)
    private val limbBounds = Rect(
        topLeft = limbPaperBounds.onLimbSide(Side.LEFT).topLeft,
        bottomRight = limbPaperBounds.onLimbSide(Side.RIGHT).bottomRight,
    )

    /** The navel, drawn between the abdomen lobes. */
    val navel = Offset(0f, 5.2f)

    fun bounds(template: Template): Rect = when (template) {
        Template.ABDOMEN -> abdomenBounds
        Template.LIMB -> limbBounds
    }

    /** The paper strip of the limb template for [side], in template units. */
    fun limbStrip(side: Side): Rect = limbPaper.onLimbSide(side)

    /**
     * Position of [site] on its template: the left side's position, mirrored for the right side.
     * Each template holds both sides: the abdomen's two lobes, or the two limb strips side by side.
     */
    fun position(site: Site): Offset = when (site.zone.template) {
        Template.ABDOMEN -> abdomenLeft.getValue(site.number).onSide(site.side)
        Template.LIMB -> limbLeft.getValue(site.number).onLimbSide(site.side)
    }

    /**
     * Position of [site] as a fraction (0..1) of the paper it is on: the whole abdomen template, or
     * the one limb strip of its side. The body map places each fraction on that paper's spot.
     */
    fun fraction(site: Site): Offset {
        val area = when (site.zone.template) {
            Template.ABDOMEN -> abdomenBounds
            Template.LIMB -> limbPaperBounds.onLimbSide(site.side)
        }
        val point = position(site)
        return Offset((point.x - area.left) / area.width, (point.y - area.top) / area.height)
    }

    /** Moves a point of the left limb strip from its own center to its place on [side]'s strip. */
    private fun Offset.onLimbSide(side: Side): Offset = copy(x = x - LIMB_STRIP_CENTER).onSide(side)

    private fun Rect.onLimbSide(side: Side): Rect {
        val left = translate(-LIMB_STRIP_CENTER, 0f)
        return if (side == Side.LEFT) left else Rect(-left.right, left.top, -left.left, left.bottom)
    }

    /** How far each limb strip's center sits from the middle: half a strip plus a gap between the two. */
    private const val LIMB_STRIP_CENTER = 3.0f
}
