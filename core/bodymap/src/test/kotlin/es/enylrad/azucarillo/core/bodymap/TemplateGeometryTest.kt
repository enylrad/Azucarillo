package es.enylrad.azucarillo.core.bodymap

import es.enylrad.azucarillo.core.rotation.model.Side
import es.enylrad.azucarillo.core.rotation.model.Site
import es.enylrad.azucarillo.core.rotation.model.Zone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class TemplateGeometryTest {

    /** Whether [x] lies past [middle] towards this side; screen x grows to the child's right. */
    private fun Side.holds(x: Float, middle: Float): Boolean = if (this == Side.LEFT) x < middle else x > middle

    @Test
    fun `the long limb column faces outwards on both sides`() {
        listOf(Zone.ARMS, Zone.LEGS).flatMap { Site.all(it) }.forEach { site ->
            val expectedOutside = site.number in LONG_COLUMN
            assertEquals(expectedOutside, site.side.holds(TemplateGeometry.fraction(site).x, HALF), "$site")
        }
    }

    @Test
    fun `every right site mirrors its left one`() {
        Site.ALL.filter { it.side == Side.RIGHT }.forEach { right ->
            val left = TemplateGeometry.position(right.copy(side = Side.LEFT))
            val mirrored = TemplateGeometry.position(right)
            assertEquals(-left.x, mirrored.x, "$right")
            assertEquals(left.y, mirrored.y, "$right")
        }
    }

    @Test
    fun `every site sits on its own side of the template`() {
        Site.ALL.forEach { site ->
            assertTrue(site.side.holds(TemplateGeometry.position(site).x, middle = 0f), "$site")
        }
    }

    private companion object {
        /** The limb template's outer column, the one with four points. */
        val LONG_COLUMN = 4..7

        /** The middle of a paper, as a fraction of its width. */
        const val HALF = 0.5f
    }
}
