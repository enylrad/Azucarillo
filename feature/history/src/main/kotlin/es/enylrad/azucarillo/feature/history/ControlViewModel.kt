package es.enylrad.azucarillo.feature.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import es.enylrad.azucarillo.core.rotation.data.RotationRepository
import es.enylrad.azucarillo.core.rotation.model.Injection
import es.enylrad.azucarillo.core.rotation.model.PointUsage
import es.enylrad.azucarillo.core.rotation.model.Site
import es.enylrad.azucarillo.core.rotation.model.Zone
import es.enylrad.azucarillo.core.rotation.model.usageBySite
import es.enylrad.azucarillo.core.sync.data.SyncRepository
import es.enylrad.azucarillo.core.ui.flow.WhileUiSubscribed
import kotlinx.coroutines.ExperimentalCoroutinesApi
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
import javax.inject.Inject

/** How far back the control map looks. */
internal enum class Period(val days: Long) {
    Today(1),
    Week(7),
    Month(30),
}

/** The two halves of the control screen. */
internal enum class ControlTab { Map, History }

internal data class ControlUiState(
    val loading: Boolean = true,
    val today: LocalDate = LocalDate.MIN,
    val period: Period = Period.Week,
    /** Injections in the period, newest first. */
    val injections: List<Injection> = emptyList(),
    val usage: Map<Site, PointUsage> = emptyMap(),
    val selected: Site? = null,
    val tab: ControlTab = ControlTab.Map,
    /** The month the history tab shows. */
    val month: YearMonth = PlaceholderMonth,
    /** Injections in [month], newest first. */
    val monthInjections: List<Injection> = emptyList(),
    /** The day of the oldest injection, or null when there are none. */
    val firstDay: LocalDate? = null,
    /** A parent's phone: the child's history, to look at but not to change. */
    val readOnly: Boolean = false,
) {
    /** The history tab's days, newest first. */
    val byDay: List<Pair<LocalDate, List<Injection>>> get() = monthInjections.groupBy { it.day }.toList()

    /** There is an older month with injections to go back to. */
    val canGoBack: Boolean get() = firstDay != null && month > YearMonth.from(firstDay)

    /** The history never goes past the current month. */
    val canGoForward: Boolean get() = month < YearMonth.from(today)

    fun countIn(zone: Zone): Int = injections.count { it.site.zone == zone }

    /** Injections at the selected site, newest first. */
    val selectedInjections: List<Injection> get() = injections.filter { it.site == selected }
}

@HiltViewModel
internal class ControlViewModel @Inject constructor(
    private val repository: RotationRepository,
    sync: SyncRepository,
) : ViewModel() {

    private val period = MutableStateFlow(Period.Week)
    private val selected = MutableStateFlow<Site?>(null)
    private val tab = MutableStateFlow(ControlTab.Map)
    private val month = MutableStateFlow(YearMonth.from(repository.today()))

    @OptIn(ExperimentalCoroutinesApi::class)
    private val history = combine(
        month.flatMapLatest { month -> repository.injectionsIn(month).map { month to it } },
        repository.firstInjectionDay(),
    ) { (month, list), firstDay ->
        MonthHistory(month, list, firstDay)
    }

    // Moves on at midnight while the screen stays open, so the period and the colors stay current.
    private val today = repository.clockByMinute.map { (day, _) -> day }.distinctUntilChanged()

    @OptIn(ExperimentalCoroutinesApi::class)
    private val injections = combine(period, today, ::Pair).flatMapLatest { (period, today) ->
        repository.injectionsSince(today.minusDays(period.days - 1)).map { today to it }
    }

    private val content = combine(
        period,
        injections,
        selected,
        tab,
        history,
    ) { period, (today, list), selected, tab, history ->
        ControlUiState(
            loading = false,
            today = today,
            period = period,
            injections = list,
            usage = usageBySite(list),
            selected = selected,
            tab = tab,
            month = history.month,
            monthInjections = history.injections,
            firstDay = history.firstDay,
        )
    }

    val state: StateFlow<ControlUiState> = combine(content, sync.parentMode) { content, parent ->
        content.copy(readOnly = parent)
    }.stateIn(viewModelScope, WhileUiSubscribed, ControlUiState())

    fun onPeriodSelected(value: Period) = period.update { value }

    fun onTabSelected(value: ControlTab) = tab.update { value }

    fun onPreviousMonth() {
        if (state.value.canGoBack) month.update { it.minusMonths(1) }
    }

    fun onNextMonth() {
        if (state.value.canGoForward) month.update { it.plusMonths(1) }
    }

    /** Tapping the selected site again closes its details. */
    fun onSiteClick(site: Site) = selected.update { if (it == site) null else site }
}

private data class MonthHistory(val month: YearMonth, val injections: List<Injection>, val firstDay: LocalDate?)

/** Any month will do until the real one loads: the control screen draws nothing while loading. */
private val PlaceholderMonth = YearMonth.of(2000, 1)
