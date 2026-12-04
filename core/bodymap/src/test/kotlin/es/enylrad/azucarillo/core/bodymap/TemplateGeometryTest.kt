package es.enylrad.azucarillo.core.bodymap

import es.enylrad.azucarillo.core.rotation.model.Side
import es.enylrad.azucarillo.core.rotation.model.Site
import es.enylrad.azucarillo.core.rotation.model.Zone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class TemplateGeometryTest {

    /** Screen x grows to the child's right, so the outside of a limb is negative x on the left one. */
    private fun Site.isOutside(): Boolean {
        val x = TemplateGeometry.position(this).x
        return if (side == Side.LEFT) x < 0f else x > 0f
    }

    @Test
    fun `the long limb column faces outwards on both sides`() {
        listOf(Zone.ARMS, Zone.LEGS).flatMap { Site.all(it) }.forEach { site ->
            val expectedOutside = site.number in LONG_COLUMN
            assertEquals(expectedOutside, site.isOutside(), "$site")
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
    fun `every abdomen site sits on its own side of the navel`() {
        Site.all(Zone.ABDOMEN).forEach { site -> assertTrue(site.isOutside(), "$site") }
    }

    private companion object {
        /** The limb template's outer column, the one with four points. */
        val LONG_COLUMN = 4..7
    }
}
