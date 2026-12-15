package es.enylrad.azucarillo.feature.history

import androidx.compose.runtime.Immutable
import es.enylrad.azucarillo.core.rotation.model.PointUsage
import es.enylrad.azucarillo.core.rotation.model.PointUse
import java.time.LocalDate
import java.time.YearMonth

/** How far back the map looks. */
internal enum class Period(val days: Long) {
    Today(1),
    Week(7),
    Month(30),
}

/** The two halves of a history screen. */
internal enum class HistoryTab { Map, History }

/** A history screen's state: the recorded uses [U] of the points [P] of a rotation. */
internal data class HistoryUiState<U : PointUse<P>, P : Any>(
    val loading: Boolean = true,
    val today: LocalDate = LocalDate.MIN,
    val period: Period = Period.Week,
    /** Uses in the period, newest first. */
    val uses: List<U> = emptyList(),
    val usage: Map<P, PointUsage> = emptyMap(),
    val selected: P? = null,
    val tab: HistoryTab = HistoryTab.Map,
    /** The month the history tab shows. */
    val month: YearMonth = PlaceholderMonth,
    /** Uses in [month], newest first. */
    val monthUses: List<U> = emptyList(),
    /** The day of the oldest use, or null when there are none. */
    val firstDay: LocalDate? = null,
    /** A parent's phone: the child's history, to look at but not to change. */
    val readOnly: Boolean = false,
) {
    /** The history tab's days, newest first. */
    val byDay: List<Pair<LocalDate, List<U>>> get() = monthUses.groupBy { it.day }.toList()

    /** There is an older month with uses to go back to. */
    val canGoBack: Boolean get() = firstDay != null && month > YearMonth.from(firstDay)

    /** The history never goes past the current month. */
    val canGoForward: Boolean get() = month < YearMonth.from(today)

    /** Uses of the selected point, newest first. */
    val selectedUses: List<U> get() = uses.filter { it.point == selected }
}

/** What the child or a parent can do on a history screen, besides editing. */
@Immutable
internal class HistoryActions<P : Any>(
    val onTabSelected: (HistoryTab) -> Unit = {},
    val onPeriodSelected: (Period) -> Unit = {},
    val onPointClick: (P) -> Unit = {},
    val onPreviousMonth: () -> Unit = {},
    val onNextMonth: () -> Unit = {},
)

/** Any month will do until the real one loads: the screen draws nothing while loading. */
private val PlaceholderMonth = YearMonth.of(2000, 1)
