package es.enylrad.azucarillo.core.rotation.data

import es.enylrad.azucarillo.core.rotation.model.Injection
import es.enylrad.azucarillo.core.rotation.model.InjectionReceipt
import es.enylrad.azucarillo.core.rotation.model.Meal
import es.enylrad.azucarillo.core.rotation.model.MealPlan
import es.enylrad.azucarillo.core.rotation.model.Rotation
import es.enylrad.azucarillo.core.rotation.model.Site
import es.enylrad.azucarillo.core.rotation.model.Zone
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Clock
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import javax.inject.Inject
import javax.inject.Singleton

/**
 * The single entry point to the rotation: where each zone goes next, marking and undoing
 * injections, the sites turned off, the meal plan and the history. Each zone moves on its own, and
 * only when an injection is marked in it.
 */
@Singleton
class RotationRepository @Inject internal constructor(
    private val store: RotationStore,
    private val dao: InjectionDao,
    private val clock: Clock,
) {
    // Marking and undoing read the cursor and then write it: never let two interleave.
    private val mutex = Mutex()

    val state: Flow<RotationState> = store.state

    val mealPlan: Flow<MealPlan> = store.mealPlan

    fun today(): LocalDate = LocalDate.now(clock)

    fun now(): LocalTime = LocalTime.now(clock)

    /** Injections from [from] (inclusive) until now, newest first. */
    fun injectionsSince(from: LocalDate): Flow<List<Injection>> =
        dao.since(from.toEpochDay()).map { rows -> rows.mapNotNull { it.toModel() } }

    /** The meals that already have an injection on [day]. */
    suspend fun mealsDoneOn(day: LocalDate): Set<Meal> =
        dao.onDay(day.toEpochDay()).mapNotNull { it.toModel()?.meal }.toSet()

    /**
     * Records an injection for [meal] at the next site of [zone] and moves that zone on. Returns
     * what it did, for [undo], or null when the zone has no site turned on.
     */
    suspend fun markInjected(zone: Zone, meal: Meal): InjectionReceipt? = mutex.withLock {
        val state = store.current()
        val site = state.nextSite(zone) ?: return@withLock null
        val at = LocalDateTime.now(clock)
        val id = dao.insert(InjectionEntity.from(at, meal, site))
        store.setCursor(zone, Rotation.cursorAfter(site))
        InjectionReceipt(Injection(id, at.withNano(0), meal, site), previousCursor = state.cursorOf(zone))
    }

    /** Takes back a marked injection: the record goes and its zone returns to that site. */
    suspend fun undo(receipt: InjectionReceipt) = mutex.withLock {
        dao.delete(receipt.injection.id)
        store.setCursor(receipt.injection.site.zone, receipt.previousCursor)
    }

    suspend fun setSiteEnabled(site: Site, enabled: Boolean) = store.setDisabled(site, !enabled)

    /** Starts [zone] again from 1 left. */
    suspend fun resetRotation(zone: Zone) = mutex.withLock { store.setCursor(zone, 0) }

    /** Makes [site] the next one of its zone, for when an injection went somewhere else. */
    suspend fun setNext(site: Site) = mutex.withLock { store.setCursor(site.zone, Rotation.indexOf(site)) }

    suspend fun selectZone(zone: Zone) = store.selectZone(zone)

    suspend fun setMealTime(meal: Meal, time: LocalTime) = store.setMealTime(meal, time)

    suspend fun setMealReminder(meal: Meal, enabled: Boolean) = store.setMealReminder(meal, enabled)

    suspend fun setRemindersOn(enabled: Boolean) = store.setRemindersOn(enabled)
}
