package es.enylrad.azucarillo.core.rotation.model

import java.time.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RoundTest {

    private data class Use(override val id: Long, override val at: LocalDateTime, override val point: String) :
        PointUse<String>

    private val round = Round(listOf("a", "b", "c"))
    private val morning = LocalDateTime.of(2026, 12, 15, 8, 0)
    private val first = Use(1, morning, "a")
    private val second = Use(2, morning.plusHours(1), "b")

    @Test
    fun `goes through every point and starts again`() {
        var cursor = 0
        val used = List(4) {
            val next = round.next(cursor, emptySet())!!
            cursor = round.cursorAfter(next)
            next
        }
        assertEquals(listOf("a", "b", "c", "a"), used)
    }

    @Test
    fun `skips disabled points, also past the end`() {
        assertEquals("c", round.next(1, setOf("b")))
        assertEquals("a", round.next(2, setOf("c")))
        assertNull(round.next(0, setOf("a", "b", "c")))
    }

    @Test
    fun `a cursor out of range comes back into it`() {
        assertEquals(1, round.normalize(4))
        assertEquals(2, round.normalize(-1))
    }

    @Test
    fun `points before the next one are done`() {
        assertTrue(round.isDone("a", next = "b"))
        assertFalse(round.isDone("b", next = "b"))
        assertFalse(round.isDone("c", next = "b"))
    }

    @Test
    fun `a correction moves the cursor only when the latest use changes`() {
        val both = listOf(first, second)
        assertNull(round.cursorAfterCorrection(both, listOf(second)))
        assertEquals(1, round.cursorAfterCorrection(both, listOf(first)))
        assertEquals(0, round.cursorAfterCorrection(both, listOf(first, second.copy(point = "c"))))
        assertEquals(0, round.cursorAfterCorrection(listOf(first), emptyList()))
    }

    @Test
    fun `on equal times the one recorded last is the latest`() {
        val sameTime = second.copy(at = first.at)
        assertEquals(second.id, listOf(sameTime, first).latest()?.id)
    }

    @Test
    fun `a round can't be empty`() {
        assertFailsWith<IllegalArgumentException> { Round(emptyList<String>()) }
    }
}
