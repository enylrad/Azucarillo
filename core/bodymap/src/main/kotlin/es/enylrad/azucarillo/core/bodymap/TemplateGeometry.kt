package es.enylrad.azucarillo.core.bodymap

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import es.enylrad.azucarillo.core.rotation.model.Side
import es.enylrad.azucarillo.core.rotation.model.Site
import es.enylrad.azucarillo.core.rotation.model.Template
import es.enylrad.azucarillo.core.rotation.model.Zone
import es.enylrad.azucarillo.core.rotation.model.template

/**
 * Where each point sits on the two paper templates, measured from the photos of the real ones, in
 * template units. Screen left is the child's own left ("as you see yourself").
 *
 * - Abdomen: two lobes around the navel. On each, 1 to 5 run down the outer arc (1 at the top,
 *   5 at the bottom near the middle) and 6, 7 come back up the inside.
 * - Limb (thigh, also used on the arm): two columns; 1 to 3 down one, 4 to 7 up the other.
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

    private val limb: Map<Int, Offset> = mapOf(
        1 to Offset(1.3f, 1.2f),
        2 to Offset(1.3f, 3.4f),
        3 to Offset(1.3f, 5.6f),
        4 to Offset(-1.3f, 6.7f),
        5 to Offset(-1.3f, 4.5f),
        6 to Offset(-1.3f, 2.3f),
        7 to Offset(-1.3f, 0.1f),
    )

    /** Bounds of each template drawing, points plus a margin for the template's body. */
    val abdomenBounds = Rect(-4.6f, 1.5f, 4.6f, 8.3f)
    val limbBounds = Rect(-2.4f, -1.0f, 2.4f, 7.8f)

    /** The navel, drawn between the abdomen lobes. */
    val navel = Offset(0f, 5.2f)

    fun bounds(template: Template): Rect = when (template) {
        Template.ABDOMEN -> abdomenBounds
        Template.LIMB -> limbBounds
    }

    /**
     * Position of [site] on its template. Abdomen sites carry their side (mirrored lobes); a limb
     * template holds one side only, so both sides share the same positions.
     */
    fun position(site: Site): Offset = when (site.zone.template) {
        Template.ABDOMEN -> abdomenLeft.getValue(site.number).let { left ->
            if (site.side == Side.LEFT) left else left.copy(x = -left.x)
        }

        Template.LIMB -> limb.getValue(site.number)
    }

    /** Position of [site] as a fraction (0..1) of its template's bounds. */
    fun fraction(site: Site): Offset {
        val area = bounds(site.zone.template)
        val point = position(site)
        return Offset((point.x - area.left) / area.width, (point.y - area.top) / area.height)
    }

    /**
     * The sites one template drawing shows: the abdomen template holds both sides, a limb template
     * only [side] (one template per arm or leg).
     */
    fun sitesOf(zone: Zone, side: Side): List<Site> = when (zone.template) {
        Template.ABDOMEN -> Site.all(zone)
        Template.LIMB -> Site.all(zone).filter { it.side == side }
    }
}
