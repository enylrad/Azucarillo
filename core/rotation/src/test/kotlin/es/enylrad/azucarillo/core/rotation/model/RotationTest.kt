package es.enylrad.azucarillo.core.rotation.model

import es.enylrad.azucarillo.core.rotation.model.Side.LEFT
import es.enylrad.azucarillo.core.rotation.model.Side.RIGHT
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RotationTest {

    private fun site(side: Side, n: Int, zone: Zone = Zone.ABDOMEN) = Site(zone, side, n)

    /** Follows the rotation [count] times from the start, as if marking each injection. */
    private fun walk(zone: Zone, count: Int, disabled: Set<Site> = emptySet()): List<Site> {
        var cursor = 0
        return List(count) {
            val next = Rotation.next(zone, cursor, disabled)!!
            cursor = Rotation.cursorAfter(next)
            next
        }
    }

    @Test
    fun `sides alternate on each number`() {
        val expected = (1..SITES_PER_SIDE).flatMap { listOf(site(LEFT, it), site(RIGHT, it)) }
        assertEquals(expected, walk(Zone.ABDOMEN, 14))
    }

    @Test
    fun `starts with number one on the left`() {
        assertEquals(site(LEFT, 1, Zone.LEGS), Rotation.next(Zone.LEGS, 0, emptySet()))
    }

    @Test
    fun `starts again after the last site`() {
        val sites = walk(Zone.ARMS, 16)
        assertEquals(site(RIGHT, 7, Zone.ARMS), sites[13])
        assertEquals(site(LEFT, 1, Zone.ARMS), sites[14])
        assertEquals(site(RIGHT, 1, Zone.ARMS), sites[15])
    }

    @Test
    fun `skips disabled sites`() {
        val disabled = setOf(site(RIGHT, 1), site(LEFT, 2))
        assertEquals(listOf(site(LEFT, 1), site(RIGHT, 2), site(LEFT, 3)), walk(Zone.ABDOMEN, 3, disabled))
    }

    @Test
    fun `disabling the current site moves on to the next one`() {
        val cursor = Rotation.indexOf(site(LEFT, 4))
        assertEquals(site(LEFT, 4), Rotation.next(Zone.ABDOMEN, cursor, emptySet()))
        assertEquals(site(RIGHT, 4), Rotation.next(Zone.ABDOMEN, cursor, setOf(site(LEFT, 4))))
        // Turning it back on returns to it: the cursor never moved.
        assertEquals(site(LEFT, 4), Rotation.next(Zone.ABDOMEN, cursor, emptySet()))
    }

    @Test
    fun `wraps around past disabled sites at the end`() {
        val cursor = Rotation.indexOf(site(RIGHT, 7))
        assertEquals(site(LEFT, 1), Rotation.next(Zone.ABDOMEN, cursor, setOf(site(RIGHT, 7))))
    }

    @Test
    fun `a zone with every site disabled has no next site`() {
        assertNull(Rotation.next(Zone.LEGS, 3, Site.all(Zone.LEGS).toSet()))
    }

    @Test
    fun `sites disabled in another zone don't matter`() {
        val disabled = Site.all(Zone.ARMS).toSet()
        assertEquals(site(LEFT, 1), Rotation.next(Zone.ABDOMEN, 0, disabled))
    }

    @Test
    fun `a damaged cursor is brought back into range`() {
        assertEquals(site(LEFT, 1), Rotation.next(Zone.ABDOMEN, Rotation.SIZE, emptySet()))
        assertEquals(site(RIGHT, 7), Rotation.next(Zone.ABDOMEN, -1, emptySet()))
    }

    @Test
    fun `sites before the next one are done this round`() {
        val next = site(RIGHT, 3)
        assertTrue(Rotation.isDoneThisRound(site(LEFT, 3), next))
        assertTrue(Rotation.isDoneThisRound(site(RIGHT, 1), next))
        assertFalse(Rotation.isDoneThisRound(next, next))
        assertFalse(Rotation.isDoneThisRound(site(LEFT, 4), next))
        assertFalse(Rotation.isDoneThisRound(site(LEFT, 1, Zone.LEGS), next))
    }

    @Test
    fun `site keys read back`() {
        Site.ALL.forEach { assertEquals(it, Site.fromKey(it.key)) }
        assertNull(Site.fromKey("ABDOMEN_LEFT_8"))
        assertNull(Site.fromKey("NECK_LEFT_1"))
        assertNull(Site.fromKey("garbage"))
    }

    @Test
    fun `there are fourteen sites per zone`() {
        Zone.entries.forEach { assertEquals(14, Site.all(it).distinct().size) }
        assertEquals(42, Site.ALL.size)
    }

    @Test
    fun `arms and legs share the limb template`() {
        assertEquals(Template.ABDOMEN, Zone.ABDOMEN.template)
        assertEquals(Template.LIMB, Zone.ARMS.template)
        assertEquals(Template.LIMB, Zone.LEGS.template)
    }
}
