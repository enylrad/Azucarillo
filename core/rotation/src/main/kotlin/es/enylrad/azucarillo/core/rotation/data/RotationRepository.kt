package es.enylrad.azucarillo.core.rotation.data

import es.enylrad.azucarillo.core.rotation.model.HistoryChange
import es.enylrad.azucarillo.core.rotation.model.Injection
import es.enylrad.azucarillo.core.rotation.model.InjectionReceipt
import es.enylrad.azucarillo.core.rotation.model.Meal
import es.enylrad.azucarillo.core.rotation.model.MealPlan
import es.enylrad.azucarillo.core.rotation.model.Rotation
import es.enylrad.azucarillo.core.rotation.model.Site
import es.enylrad.azucarillo.core.rotation.model.Zone
import es.enylrad.azucarillo.core.rotation.model.cursorsAfterChange
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Clock
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.Duration.Companion.seconds

/**
 * The single entry point to the rotation: where each zone goes next, marking and undoing
 * injections, the sites turned off, the meal plan and the history. Each zone moves on its own, and
 * only when an injection is marked in it.
 *
 * The blood sugar checks have their own [FingerRepository]; only [snapshot], [restore] and [changes]
 * cover both, so a backup or a parent's phone never holds one without the other.
 */
@Singleton
class RotationRepository @Inject internal constructor(
    private val store: RotationStore,
    private val dao: InjectionDao,
    private val fingers: FingerRepository,
    private val clock: Clock,
) {
    // Marking and undoing read the cursor and then write it: never let two interleave.
    private val mutex = Mutex()

    val state: Flow<RotationState> = store.state

    val mealPlan: Flow<MealPlan> = store.mealPlan

    fun today(): LocalDate = LocalDate.now(clock)

    fun now(): LocalTime = LocalTime.now(clock)

    /**
     * The date and the time to the minute, now and again each time the minute changes, so screens
     * left open roll over at midnight and follow the time of day.
     */
    val clockByMinute: Flow<Pair<LocalDate, LocalTime>> = flow {
        while (true) {
            emit(today() to now().truncatedTo(ChronoUnit.MINUTES))
            delay(CLOCK_TICK)
        }
    }.distinctUntilChanged()

    /** Injections from [from] (inclusive) until now, newest first. */
    fun injectionsSince(from: LocalDate): Flow<List<Injection>> =
        dao.since(from.toEpochDay()).map { rows -> rows.mapNotNull { it.toModel() } }

    /** Injections in [month], newest first. */
    fun injectionsIn(month: YearMonth): Flow<List<Injection>> {
        val firstDay = month.atDay(1).toEpochDay()
        val nextMonth = month.plusMonths(1).atDay(1).toEpochDay()
        return dao.between(firstDay, nextMonth).map { rows -> rows.mapNotNull { it.toModel() } }
    }

    /** The day of the oldest recorded injection, or null when there are none. */
    fun firstInjectionDay(): Flow<LocalDate?> = dao.firstDay().map { it?.let(LocalDate::ofEpochDay) }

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

    /** One recorded injection, or null if it no longer exists. */
    suspend fun injection(id: Long): Injection? = dao.byId(id)?.toModel()

    /**
     * Corrects a recorded injection: its meal, site and time (it stays on its day). A zone whose
     * latest injection changes follows it, see [cursorsAfterChange].
     */
    suspend fun updateInjection(id: Long, meal: Meal, site: Site, time: LocalTime) = mutex.withLock {
        val history = dao.all().mapNotNull { it.toModel() }
        val before = history.firstOrNull { it.id == id } ?: return@withLock
        val after = before.copy(meal = meal, site = site, at = before.day.atTime(time.withNano(0)))
        dao.update(InjectionEntity.from(after.at, after.meal, after.site, id = id))
        applyCursors(cursorsAfterChange(history, HistoryChange(before, after)))
    }

    /** Deletes a recorded injection; if it was its zone's latest, the zone goes back with it. */
    suspend fun deleteInjection(id: Long) = mutex.withLock {
        val history = dao.all().mapNotNull { it.toModel() }
        val before = history.firstOrNull { it.id == id } ?: return@withLock
        dao.delete(id)
        applyCursors(cursorsAfterChange(history, HistoryChange(before, null)))
    }

    /** Everything recorded, the blood sugar checks too, for a backup. */
    suspend fun snapshot(): RotationSnapshot = mutex.withLock {
        RotationSnapshot(
            injections = dao.all().mapNotNull { it.toModel() },
            state = store.current(),
            mealPlan = store.mealPlan.first(),
            fingers = fingers.snapshot(),
        )
    }

    /** Replaces everything with [snapshot]'s; the blood sugar checks only if it says anything about them. */
    suspend fun restore(snapshot: RotationSnapshot) = mutex.withLock {
        dao.replaceAll(snapshot.injections.map { InjectionEntity.from(it.at, it.meal, it.site) })
        store.replace(snapshot.state, snapshot.mealPlan)
        snapshot.fingers?.let { fingers.restore(it) }
    }

    /** Emits after any change to what [snapshot] holds. */
    val changes: Flow<Unit> =
        combine(dao.count(), store.state, store.mealPlan, fingers.changes) { _, _, _, _ -> }

    private suspend fun applyCursors(cursors: Map<Zone, Int>) {
        cursors.forEach { (zone, cursor) -> store.setCursor(zone, cursor) }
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

/** How often [RotationRepository.clockByMinute] looks at the clock: a new minute shows within this. */
private val CLOCK_TICK = 30.seconds
