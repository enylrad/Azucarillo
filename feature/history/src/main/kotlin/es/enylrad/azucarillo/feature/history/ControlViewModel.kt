package es.enylrad.azucarillo.feature.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import es.enylrad.azucarillo.core.rotation.data.RotationRepository
import es.enylrad.azucarillo.core.rotation.model.Injection
import es.enylrad.azucarillo.core.rotation.model.Site
import es.enylrad.azucarillo.core.rotation.model.SiteUsage
import es.enylrad.azucarillo.core.rotation.model.Zone
import es.enylrad.azucarillo.core.rotation.model.usageBySite
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import java.time.LocalDate
import javax.inject.Inject

/** How far back the control map looks. */
internal enum class Period(val days: Long) {
    Today(1),
    Week(7),
    Month(30),
}

internal data class ControlUiState(
    val loading: Boolean = true,
    val today: LocalDate = LocalDate.MIN,
    val period: Period = Period.Week,
    /** Injections in the period, newest first. */
    val injections: List<Injection> = emptyList(),
    val usage: Map<Site, SiteUsage> = emptyMap(),
    val selected: Site? = null,
) {
    val byDay: List<Pair<LocalDate, List<Injection>>> get() = injections.groupBy { it.day }.toList()

    fun countIn(zone: Zone): Int = injections.count { it.site.zone == zone }

    /** Injections at the selected site, newest first. */
    val selectedInjections: List<Injection> get() = injections.filter { it.site == selected }
}

@HiltViewModel
internal class ControlViewModel @Inject constructor(
    private val repository: RotationRepository,
) : ViewModel() {

    private val period = MutableStateFlow(Period.Week)
    private val selected = MutableStateFlow<Site?>(null)

    @OptIn(ExperimentalCoroutinesApi::class)
    private val injections = period.flatMapLatest { p ->
        val today = repository.today()
        repository.injectionsSince(today.minusDays(p.days - 1)).map { today to it }
    }

    val state: StateFlow<ControlUiState> = combine(period, injections, selected) { period, (today, list), selected ->
        ControlUiState(
            loading = false,
            today = today,
            period = period,
            injections = list,
            usage = usageBySite(list),
            selected = selected,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ControlUiState())

    fun onPeriodSelected(value: Period) = period.update { value }

    /** Tapping the selected site again closes its details. */
    fun onSiteClick(site: Site) = selected.update { if (it == site) null else site }
}
