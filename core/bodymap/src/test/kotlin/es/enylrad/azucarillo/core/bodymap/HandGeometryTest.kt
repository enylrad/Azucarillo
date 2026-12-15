package es.enylrad.azucarillo.core.bodymap

import es.enylrad.azucarillo.core.rotation.model.Finger
import es.enylrad.azucarillo.core.rotation.model.Fingertip
import es.enylrad.azucarillo.core.rotation.model.Side
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class HandGeometryTest {

    @Test
    fun `the left hand is on the left and the right one on the right`() {
        Fingertip.ALL.forEach { fingertip ->
            val x = HandGeometry.position(fingertip).x
            assertTrue(if (fingertip.side == Side.LEFT) x < 0f else x > 0f, "$fingertip")
        }
    }

    @Test
    fun `from the thumb to the little finger, each one is closer to the other hand`() {
        val outsideIn = listOf(Finger.THUMB, Finger.INDEX, Finger.MIDDLE, Finger.RING, Finger.LITTLE)
        Side.entries.forEach { side ->
            val distances = outsideIn.map { abs(HandGeometry.position(Fingertip(it, side)).x) }
            assertEquals(distances.sortedDescending(), distances, "$side")
        }
    }

    @Test
    fun `the right hand mirrors the left one`() {
        Finger.entries.forEach { finger ->
            val left = HandGeometry.position(Fingertip(finger, Side.LEFT))
            val right = HandGeometry.position(Fingertip(finger, Side.RIGHT))
            assertEquals(left.copy(x = -left.x), right, "$finger")
        }
    }

    @Test
    fun `no two points touch`() {
        val positions = Fingertip.ALL.map(HandGeometry::position)
        positions.forEachIndexed { i, position ->
            positions.drop(i + 1).forEach { other ->
                assertTrue((position - other).getDistance() > 2 * HandGeometry.POINT_RADIUS, "$position, $other")
            }
        }
    }
}
