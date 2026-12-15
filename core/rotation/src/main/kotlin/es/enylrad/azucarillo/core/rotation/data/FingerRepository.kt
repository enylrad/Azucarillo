package es.enylrad.azucarillo.core.rotation.data

import es.enylrad.azucarillo.core.rotation.model.FingerRound
import es.enylrad.azucarillo.core.rotation.model.Fingertip
import es.enylrad.azucarillo.core.rotation.model.Measurement
import es.enylrad.azucarillo.core.rotation.model.MeasurementReceipt
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Clock
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.YearMonth
import javax.inject.Inject
import javax.inject.Singleton

/**
 * The single entry point to the blood sugar checks: which finger goes next, marking and undoing
 * checks, the fingertips turned off and the history. Independent of [RotationRepository]: a check
 * never moves the injections' rotation nor counts for a meal.
 */
@Singleton
class FingerRepository @Inject internal constructor(
    private val store: FingerStore,
    private val dao: MeasurementDao,
    private val clock: Clock,
) {
    // Marking and undoing read the cursor and then write it: never let two interleave.
    private val mutex = Mutex()

    val state: Flow<FingerState> = store.state

    /** Checks from [from] (inclusive) until now, newest first. */
    fun measurementsSince(from: LocalDate): Flow<List<Measurement>> = dao.since(from.toEpochDay()).map { it.toModels() }

    /** Checks in [month], newest first. */
    fun measurementsIn(month: YearMonth): Flow<List<Measurement>> {
        val firstDay = month.atDay(1).toEpochDay()
        val nextMonth = month.plusMonths(1).atDay(1).toEpochDay()
        return dao.between(firstDay, nextMonth).map { it.toModels() }
    }

    /** The day of the oldest recorded check, or null when there are none. */
    fun firstMeasurementDay(): Flow<LocalDate?> = dao.firstDay().map { it?.let(LocalDate::ofEpochDay) }

    /**
     * Records a check at the next fingertip and moves on. Returns what it did, for [undo], or null
     * when every fingertip is turned off.
     */
    suspend fun markMeasured(): MeasurementReceipt? = mutex.withLock {
        val state = store.current()
        val fingertip = state.next ?: return@withLock null
        val at = LocalDateTime.now(clock).withNano(0)
        val id = dao.insert(MeasurementEntity.from(at, fingertip))
        store.setCursor(FingerRound.cursorAfter(fingertip))
        MeasurementReceipt(Measurement(id, at, fingertip), previousCursor = state.cursor)
    }

    /** Takes back a marked check: the record goes and the rotation returns to that fingertip. */
    suspend fun undo(receipt: MeasurementReceipt) = mutex.withLock {
        dao.delete(receipt.measurement.id)
        store.setCursor(receipt.previousCursor)
    }

    /** One recorded check, or null if it no longer exists. */
    suspend fun measurement(id: Long): Measurement? = dao.byId(id)?.toModel()

    /**
     * Corrects a recorded check: its fingertip and time (it stays on its day). The rotation follows
     * the latest check if that one changes, see [es.enylrad.azucarillo.core.rotation.model.Round].
     */
    suspend fun updateMeasurement(id: Long, fingertip: Fingertip, time: LocalTime) = correct(id) { before ->
        val after = before.copy(fingertip = fingertip, at = before.day.atTime(time.withNano(0)))
        dao.update(MeasurementEntity.from(after.at, after.fingertip, id))
    }

    /** Deletes a recorded check; if it was the latest, the rotation goes back with it. */
    suspend fun deleteMeasurement(id: Long) = correct(id) { dao.delete(id) }

    suspend fun setFingertipEnabled(fingertip: Fingertip, enabled: Boolean) = store.setDisabled(fingertip, !enabled)

    /** Starts again from the first fingertip. */
    suspend fun resetRotation() = mutex.withLock { store.setCursor(0) }

    /** Makes [fingertip] the next one, for when a check was done somewhere else. */
    suspend fun setNext(fingertip: Fingertip) = mutex.withLock { store.setCursor(FingerRound.indexOf(fingertip)) }

    /** Everything the checks keep, for [RotationRepository.snapshot]. */
    internal suspend fun snapshot(): FingerSnapshot = mutex.withLock {
        FingerSnapshot(dao.all().toModels(), store.current())
    }

    /** Replaces the whole history and rotation with [snapshot]'s, for [RotationRepository.restore]. */
    internal suspend fun restore(snapshot: FingerSnapshot) = mutex.withLock {
        dao.replaceAll(snapshot.measurements.map { MeasurementEntity.from(it.at, it.fingertip) })
        store.replace(snapshot.state)
    }

    /** Emits after any change to the history or the rotation. */
    internal val changes: Flow<Unit> = combine(dao.count(), store.state) { _, _ -> }

    /** Runs [change] on the check [id], if it still exists, and moves the cursor if the latest check changed. */
    private suspend fun correct(id: Long, change: suspend (Measurement) -> Unit) = mutex.withLock {
        val history = dao.all().toModels()
        val before = history.firstOrNull { it.id == id } ?: return@withLock
        change(before)
        FingerRound.cursorAfterCorrection(history, dao.all().toModels())?.let { store.setCursor(it) }
    }

    private fun List<MeasurementEntity>.toModels(): List<Measurement> = mapNotNull { it.toModel() }
}
