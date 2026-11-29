package es.enylrad.azucarillo.core.reminders

import java.time.LocalDateTime
import java.time.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals

class NextTriggerTest {

    private val now = LocalDateTime.of(2026, 11, 29, 13, 0)

    @Test
    fun `a time still ahead today fires today`() {
        assertEquals(LocalDateTime.of(2026, 11, 29, 14, 0), nextTrigger(now, LocalTime.of(14, 0)))
    }

    @Test
    fun `a time already gone fires tomorrow`() {
        assertEquals(LocalDateTime.of(2026, 11, 30, 8, 0), nextTrigger(now, LocalTime.of(8, 0)))
    }

    @Test
    fun `the exact current minute waits until tomorrow`() {
        assertEquals(LocalDateTime.of(2026, 11, 30, 13, 0), nextTrigger(now, LocalTime.of(13, 0)))
    }
}
