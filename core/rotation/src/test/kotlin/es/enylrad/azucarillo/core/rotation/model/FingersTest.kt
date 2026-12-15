package es.enylrad.azucarillo.core.rotation.model

import es.enylrad.azucarillo.core.rotation.model.Side.LEFT
import es.enylrad.azucarillo.core.rotation.model.Side.RIGHT
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class FingersTest {

    @Test
    fun `goes from each finger to the same one of the other hand, through all ten`() {
        val expected = listOf(Finger.INDEX, Finger.MIDDLE, Finger.RING, Finger.LITTLE, Finger.THUMB)
            .flatMap { listOf(Fingertip(it, LEFT), Fingertip(it, RIGHT)) }
        assertEquals(10, expected.size)
        assertEquals(expected, FingerRound.order)
    }

    @Test
    fun `starts again on the left index after the right thumb`() {
        val cursor = FingerRound.cursorAfter(Fingertip(Finger.THUMB, RIGHT))
        assertEquals(Fingertip(Finger.INDEX, LEFT), FingerRound.next(cursor, emptySet()))
    }

    @Test
    fun `keys are the stored ones and read back`() {
        assertEquals("INDEX_LEFT", Fingertip(Finger.INDEX, LEFT).key)
        Fingertip.ALL.forEach { assertEquals(it, Fingertip.fromKey(it.key)) }
    }

    @Test
    fun `unknown keys are ignored, an injection site's too`() {
        listOf("", "INDEX", "TOE_LEFT", "INDEX_UP", "ABDOMEN_LEFT_3").forEach { assertNull(Fingertip.fromKey(it)) }
        assertNull(Site.fromKey("INDEX_LEFT"))
    }

    @Test
    fun `usage covers every fingertip`() {
        val today = LocalDate.of(2026, 12, 15)
        val index = Fingertip(Finger.INDEX, LEFT)
        val usage = usageByFingertip(listOf(Measurement(1, today.atTime(8, 0), index)))
        assertEquals(10, usage.size)
        assertEquals(Recency.TODAY, usage.getValue(index).recency(today))
        assertEquals(Recency.NEVER, usage.getValue(Fingertip(Finger.THUMB, RIGHT)).recency(today))
    }
}
