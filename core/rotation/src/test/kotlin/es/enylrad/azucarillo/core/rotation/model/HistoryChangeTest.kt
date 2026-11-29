package es.enylrad.azucarillo.core.rotation.model

import java.time.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals

class HistoryChangeTest {

    private val morning = LocalDateTime.of(2026, 11, 29, 8, 0)

    private fun site(zone: Zone, side: Side, n: Int) = Site(zone, side, n)

    private fun injection(id: Long, hours: Long, site: Site) =
        Injection(id, morning.plusHours(hours), Meal.BREAKFAST, site)

    private val l1 = injection(1, 0, site(Zone.ABDOMEN, Side.LEFT, 1))
    private val r1 = injection(2, 3, site(Zone.ABDOMEN, Side.RIGHT, 1))
    private val l2 = injection(3, 6, site(Zone.ABDOMEN, Side.LEFT, 2))
    private val history = listOf(l1, r1, l2)

    @Test
    fun `deleting the latest goes back to the one before it`() {
        val cursors = cursorsAfterChange(history, HistoryChange(l2, null))
        assertEquals(mapOf(Zone.ABDOMEN to Rotation.cursorAfter(r1.site)), cursors)
    }

    @Test
    fun `deleting an older one leaves the cursor alone`() {
        assertEquals(emptyMap(), cursorsAfterChange(history, HistoryChange(r1, null)))
    }

    @Test
    fun `deleting the only one goes back to its site, as undo does`() {
        val cursors = cursorsAfterChange(listOf(l1), HistoryChange(l1, null))
        assertEquals(mapOf(Zone.ABDOMEN to Rotation.indexOf(l1.site)), cursors)
    }

    @Test
    fun `changing the site of the latest follows the new site`() {
        val moved = l2.copy(site = site(Zone.ABDOMEN, Side.RIGHT, 5))
        val cursors = cursorsAfterChange(history, HistoryChange(l2, moved))
        assertEquals(mapOf(Zone.ABDOMEN to Rotation.cursorAfter(moved.site)), cursors)
    }

    @Test
    fun `changing only the meal of the latest keeps a cursor chosen by hand`() {
        val sameSite = l2.copy(meal = Meal.LUNCH)
        assertEquals(emptyMap(), cursorsAfterChange(history, HistoryChange(l2, sameSite)))
    }

    @Test
    fun `moving the latest to another zone fixes both zones`() {
        val arms = site(Zone.ARMS, Side.LEFT, 3)
        val cursors = cursorsAfterChange(history, HistoryChange(l2, l2.copy(site = arms)))
        assertEquals(
            mapOf(Zone.ABDOMEN to Rotation.cursorAfter(r1.site), Zone.ARMS to Rotation.cursorAfter(arms)),
            cursors,
        )
    }

    @Test
    fun `moving an older one to another zone only fixes the zone it lands in, if it becomes the latest`() {
        val legs = site(Zone.LEGS, Side.RIGHT, 2)
        val cursors = cursorsAfterChange(history, HistoryChange(r1, r1.copy(site = legs)))
        assertEquals(mapOf(Zone.LEGS to Rotation.cursorAfter(legs)), cursors)
    }

    @Test
    fun `moving the latest earlier in time makes the previous one the latest`() {
        val earlier = l2.copy(at = morning.minusHours(1))
        val cursors = cursorsAfterChange(history, HistoryChange(l2, earlier))
        assertEquals(mapOf(Zone.ABDOMEN to Rotation.cursorAfter(r1.site)), cursors)
    }

    @Test
    fun `moving an older one later in time makes it the latest`() {
        val later = l1.copy(at = morning.plusHours(9))
        val cursors = cursorsAfterChange(history, HistoryChange(l1, later))
        assertEquals(mapOf(Zone.ABDOMEN to Rotation.cursorAfter(l1.site)), cursors)
    }
}
