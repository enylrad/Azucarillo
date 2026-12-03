package es.enylrad.azucarillo.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import es.enylrad.azucarillo.core.rotation.data.RotationRepository
import es.enylrad.azucarillo.core.rotation.model.Injection
import es.enylrad.azucarillo.core.rotation.model.InjectionReceipt
import es.enylrad.azucarillo.core.rotation.model.Meal
import es.enylrad.azucarillo.core.rotation.model.Site
import es.enylrad.azucarillo.core.rotation.model.Zone
import es.enylrad.azucarillo.core.rotation.model.completeDayStreak
import es.enylrad.azucarillo.core.rotation.model.suggestedMeal
import es.enylrad.azucarillo.core.sync.data.SyncRepository
import es.enylrad.azucarillo.core.ui.flow.WhileUiSubscribed
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.time.Duration.Companion.seconds

/** Everything the home screen shows. */
internal data class HomeUiState(
    val loading: Boolean = true,
    val zone: Zone = Zone.ABDOMEN,
    /** The next site of each zone; null for a zone with every site turned off. */
    val next: Map<Zone, Site?> = emptyMap(),
    val disabled: Set<Site> = emptySet(),
    val mealsDoneToday: Set<Meal> = emptySet(),
    /** The meal the next injection will be recorded for. */
    val meal: Meal = Meal.BREAKFAST,
    val streak: Int = 0,
    val todayInjections: List<Injection> = emptyList(),
    /** The injection just marked, while it can still be undone. */
    val justMarked: InjectionReceipt? = null,
    /** Changes on every marked injection, to fire the celebration. */
    val celebration: Int = 0,
    /** The recorded injection open in the editor, if any. */
    val editing: Long? = null,
    /** A parent's phone: the child's day, to look at but not to change. */
    val readOnly: Boolean = false,
) {
    val nextSite: Site? get() = next[zone]
    val allDoneToday: Boolean get() = mealsDoneToday.containsAll(Meal.entries)
}

@HiltViewModel
internal class HomeViewModel @Inject constructor(
    private val repository: RotationRepository,
    sync: SyncRepository,
) : ViewModel() {

    private data class Local(
        val meal: Meal? = null,
        val justMarked: InjectionReceipt? = null,
        val celebration: Int = 0,
        val editing: Long? = null,
        /** On a parent's phone, the zone being looked at; the child's choice stays the child's. */
        val zone: Zone? = null,
    )

    private val local = MutableStateFlow(Local())

    // Re-reads the date and time every minute, so the day rolls over and the meal suggestion
    // follows the clock while the screen stays open.
    private val clock = flow {
        while (true) {
            emit(repository.today() to repository.now())
            delay(TICK)
        }
    }.distinctUntilChanged { (oldDay, oldTime), (newDay, newTime) ->
        oldDay == newDay && oldTime.hour == newTime.hour && oldTime.minute == newTime.minute
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private val history = clock.flatMapLatest { (today, _) ->
        repository.injectionsSince(today.minusDays(HISTORY_DAYS))
    }

    private val content = combine(
        repository.state,
        repository.mealPlan,
        history,
        clock,
        local,
    ) { rotation, plan, injections, (today, now), local ->
        val todays = injections.filter { it.day == today }
        val done = todays.map { it.meal }.toSet()
        HomeUiState(
            loading = false,
            zone = local.zone ?: rotation.selectedZone,
            next = Zone.entries.associateWith { rotation.nextSite(it) },
            disabled = rotation.disabled,
            mealsDoneToday = done,
            meal = local.meal ?: suggestedMeal(now, done, plan),
            streak = completeDayStreak(injections, today),
            todayInjections = todays,
            justMarked = local.justMarked,
            celebration = local.celebration,
            editing = local.editing,
        )
    }

    val state: StateFlow<HomeUiState> = combine(content, sync.parentMode) { content, parent ->
        content.copy(readOnly = parent)
    }.stateIn(viewModelScope, WhileUiSubscribed, HomeUiState())

    fun onZoneSelected(zone: Zone) {
        if (state.value.readOnly) {
            local.update { it.copy(zone = zone) }
        } else {
            viewModelScope.launch { repository.selectZone(zone) }
        }
    }

    /**
     * A meal still to do becomes the one the next injection is for; a meal already done opens its
     * injection (the latest, if there are several) to correct it.
     */
    fun onMealSelected(meal: Meal) {
        if (state.value.readOnly) return
        val recorded = state.value.todayInjections.firstOrNull { it.meal == meal }
        if (recorded != null) {
            // An edit makes the pending undo stale: it would put back the old cursor.
            local.update { it.copy(editing = recorded.id, justMarked = null) }
        } else {
            local.update { it.copy(meal = meal) }
        }
    }

    fun onEditorClosed() {
        local.update { it.copy(editing = null) }
    }

    fun onInjected() {
        val current = state.value
        if (current.readOnly) return
        viewModelScope.launch {
            val receipt = repository.markInjected(current.zone, current.meal) ?: return@launch
            // The suggestion takes over again for the next meal.
            local.update { Local(meal = null, justMarked = receipt, celebration = it.celebration + 1) }
        }
    }

    fun onUndo() {
        val receipt = local.value.justMarked ?: return
        local.update { it.copy(justMarked = null, meal = receipt.injection.meal) }
        viewModelScope.launch { repository.undo(receipt) }
    }

    fun onToastDismissed() {
        local.update { it.copy(justMarked = null) }
    }

    private companion object {
        val TICK = 30.seconds

        /** Enough history for the streak; longer streaks just show this many days. */
        const val HISTORY_DAYS = 120L
    }
}
