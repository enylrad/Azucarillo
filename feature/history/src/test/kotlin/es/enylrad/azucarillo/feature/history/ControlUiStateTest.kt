package es.enylrad.azucarillo.feature.history

import java.time.LocalDate
import java.time.YearMonth
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ControlUiStateTest {

    private val today = LocalDate.of(2026, 12, 2)

    @Test
    fun `the current month can go back to older injections but not forward`() {
        val state = ControlUiState(today = today, month = YearMonth.of(2026, 12), firstDay = LocalDate.of(2026, 10, 5))
        assertTrue(state.canGoBack)
        assertFalse(state.canGoForward)
    }

    @Test
    fun `the month of the first injection is the oldest one`() {
        val state = ControlUiState(today = today, month = YearMonth.of(2026, 10), firstDay = LocalDate.of(2026, 10, 5))
        assertFalse(state.canGoBack)
        assertTrue(state.canGoForward)
    }

    @Test
    fun `without injections there is nowhere to go`() {
        val state = ControlUiState(today = today, month = YearMonth.of(2026, 12), firstDay = null)
        assertFalse(state.canGoBack)
        assertFalse(state.canGoForward)
    }
}
