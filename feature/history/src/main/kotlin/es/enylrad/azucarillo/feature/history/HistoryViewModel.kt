package es.enylrad.azucarillo.feature.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import es.enylrad.azucarillo.core.rotation.data.RotationRepository
import es.enylrad.azucarillo.core.rotation.model.PointUsage
import es.enylrad.azucarillo.core.rotation.model.PointUse
import es.enylrad.azucarillo.core.sync.data.SyncRepository
import es.enylrad.azucarillo.core.ui.flow.WhileUiSubscribed
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import java.time.LocalDate
import java.time.YearMonth

/** Where a history screen reads its uses from; every list comes newest first. */
internal class HistorySource<U : PointUse<P>, P : Any>(
    val since: (LocalDate) -> Flow<List<U>>,
    val inMonth: (YearMonth) -> Flow<List<U>>,
    val firstDay: Flow<LocalDate?>,
    val usage: (List<U>) -> Map<P, PointUsage>,
)

/** The map and monthly history of one rotation's [source]; [rotation] only tells the day. */
internal abstract class HistoryViewModel<U : PointUse<P>, P : Any>(
    source: HistorySource<U, P>,
    rotation: RotationRepository,
    sync: SyncRepository,
) : ViewModel() {

    private val period = MutableStateFlow(Period.Week)
    private val selected = MutableStateFlow<P?>(null)
    private val tab = MutableStateFlow(HistoryTab.Map)
    private val month = MutableStateFlow(YearMonth.from(rotation.today()))

    @OptIn(ExperimentalCoroutinesApi::class)
    private val history = combine(
        month.flatMapLatest { month -> source.inMonth(month).map { month to it } },
        source.firstDay,
    ) { (month, list), firstDay ->
        MonthHistory(month, list, firstDay)
    }

    // Moves on at midnight while the screen stays open, so the period and the colors stay current.
    private val today = rotation.clockByMinute.map { (day, _) -> day }.distinctUntilChanged()

    @OptIn(ExperimentalCoroutinesApi::class)
    private val uses = combine(period, today, ::Pair).flatMapLatest { (period, today) ->
        source.since(today.minusDays(period.days - 1)).map { today to it }
    }

    private val content = combine(
        period,
        uses,
        selected,
        tab,
        history,
    ) { period, (today, list), selected, tab, history ->
        HistoryUiState(
            loading = false,
            today = today,
            period = period,
            uses = list,
            usage = source.usage(list),
            selected = selected,
            tab = tab,
            month = history.month,
            monthUses = history.uses,
            firstDay = history.firstDay,
        )
    }

    val state: StateFlow<HistoryUiState<U, P>> = combine(content, sync.parentMode) { content, parent ->
        content.copy(readOnly = parent)
    }.stateIn(viewModelScope, WhileUiSubscribed, HistoryUiState())

    /** What the screen can ask for. */
    val actions = HistoryActions<P>(
        onTabSelected = { value -> tab.update { value } },
        onPeriodSelected = { value -> period.update { value } },
        // Tapping the selected point again closes its details.
        onPointClick = { point -> selected.update { if (it == point) null else point } },
        onPreviousMonth = { if (state.value.canGoBack) month.update { it.minusMonths(1) } },
        onNextMonth = { if (state.value.canGoForward) month.update { it.plusMonths(1) } },
    )
}

private data class MonthHistory<U>(val month: YearMonth, val uses: List<U>, val firstDay: LocalDate?)
