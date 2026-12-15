package es.enylrad.azucarillo.core.rotation.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import es.enylrad.azucarillo.core.rotation.model.Finger
import es.enylrad.azucarillo.core.rotation.model.Fingertip
import es.enylrad.azucarillo.core.rotation.model.Side
import es.enylrad.azucarillo.core.rotation.model.Zone
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import java.io.File
import java.time.Clock
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneOffset
import kotlin.io.path.createTempDirectory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class FingerRepositoryTest {

    private val file = File(createTempDirectory().toFile(), "rotation.preferences_pb")
    private val clock = Clock.fixed(Instant.parse("2026-12-15T08:00:00.5Z"), ZoneOffset.UTC)
    private val dao = FakeMeasurementDao()

    private val indexLeft = Fingertip(Finger.INDEX, Side.LEFT)
    private val indexRight = Fingertip(Finger.INDEX, Side.RIGHT)
    private val middleLeft = Fingertip(Finger.MIDDLE, Side.LEFT)

    private fun TestScope.dataStore(): DataStore<Preferences> =
        PreferenceDataStoreFactory.create(scope = backgroundScope) { file }

    private fun repository(dataStore: DataStore<Preferences>) = FingerRepository(FingerStore(dataStore), dao, clock)

    private suspend fun FingerRepository.next() = state.first().next

    @Test
    fun `marking records the next finger and moves on`() = runTest {
        val repository = repository(dataStore())
        val receipt = assertNotNull(repository.markMeasured())
        assertEquals(indexLeft, receipt.measurement.fingertip)
        assertEquals(receipt.measurement, repository.measurement(receipt.measurement.id))
        assertEquals(indexRight, repository.next())
    }

    @Test
    fun `undo deletes the check and returns to its finger`() = runTest {
        val repository = repository(dataStore())
        repository.markMeasured()
        repository.undo(assertNotNull(repository.markMeasured()))
        assertEquals(indexRight, repository.next())
        assertEquals(1, dao.all().size)
    }

    @Test
    fun `a check never moves the injections' rotation`() = runTest {
        val dataStore = dataStore()
        val injections = RotationStore(dataStore)
        injections.setCursor(Zone.ARMS, 5)
        val before = injections.current()
        val repository = repository(dataStore)
        repository.markMeasured()
        repository.setFingertipEnabled(indexRight, enabled = false)
        assertEquals(before, injections.current())
        injections.setCursor(Zone.ARMS, 6)
        assertEquals(middleLeft, repository.next())
    }

    @Test
    fun `fingers turned off are skipped, and with none left nothing is recorded`() = runTest {
        val repository = repository(dataStore())
        repository.setFingertipEnabled(indexLeft, enabled = false)
        assertEquals(indexRight, repository.next())
        repository.setFingertipEnabled(indexLeft, enabled = true)
        assertEquals(indexLeft, repository.next())
        Fingertip.ALL.forEach { repository.setFingertipEnabled(it, enabled = false) }
        assertNull(repository.markMeasured())
        assertEquals(emptyList(), dao.all())
    }

    @Test
    fun `correcting the latest check moves the rotation, an older one doesn't`() = runTest {
        val repository = repository(dataStore())
        val older = assertNotNull(repository.markMeasured()).measurement
        val latest = assertNotNull(repository.markMeasured()).measurement
        repository.updateMeasurement(older.id, Fingertip(Finger.THUMB, Side.LEFT), LocalTime.of(7, 0))
        assertEquals(middleLeft, repository.next())
        repository.updateMeasurement(latest.id, middleLeft, LocalTime.of(9, 30))
        assertEquals(Fingertip(Finger.MIDDLE, Side.RIGHT), repository.next())
        assertEquals(latest.day.atTime(9, 30), repository.measurement(latest.id)?.at)
    }

    @Test
    fun `deleting the latest check goes back with it`() = runTest {
        val repository = repository(dataStore())
        val first = assertNotNull(repository.markMeasured()).measurement
        val second = assertNotNull(repository.markMeasured()).measurement
        repository.deleteMeasurement(second.id)
        assertEquals(indexRight, repository.next())
        repository.deleteMeasurement(first.id)
        assertEquals(indexLeft, repository.next())
    }

    @Test
    fun `the next finger can be chosen and the rotation started over`() = runTest {
        val repository = repository(dataStore())
        repository.setNext(middleLeft)
        assertEquals(middleLeft, repository.next())
        repository.resetRotation()
        assertEquals(indexLeft, repository.next())
    }

    @Test
    fun `damaged values fall back to defaults`() = runTest {
        val dataStore = dataStore()
        dataStore.edit {
            it[intPreferencesKey("finger_cursor")] = 12
            it[stringSetPreferencesKey("disabled_fingertips")] = setOf("INDEX_LEFT", "TOE_LEFT")
        }
        assertEquals(FingerState(cursor = 2, disabled = setOf(indexLeft)), repository(dataStore).state.first())
    }
}

/** The table in memory, with the same order and id rules as the real one. */
private class FakeMeasurementDao : MeasurementDao {
    private val rows = MutableStateFlow(emptyList<MeasurementEntity>())
    private var lastId = 0L

    override suspend fun insert(entity: MeasurementEntity): Long {
        rows.value += entity.copy(id = ++lastId)
        return lastId
    }

    override suspend fun update(entity: MeasurementEntity) {
        rows.value = rows.value.map { if (it.id == entity.id) entity else it }
    }

    override suspend fun delete(id: Long) {
        rows.value = rows.value.filter { it.id != id }
    }

    override suspend fun byId(id: Long): MeasurementEntity? = rows.value.firstOrNull { it.id == id }

    override suspend fun all(): List<MeasurementEntity> = rows.value.sortedByDescending { it.at }

    override fun since(fromDay: Long): Flow<List<MeasurementEntity>> =
        rows.map { list -> list.filter { it.day >= fromDay }.sortedByDescending { it.at } }

    override fun between(fromDay: Long, toDay: Long): Flow<List<MeasurementEntity>> =
        since(fromDay).map { list -> list.filter { it.day < toDay } }

    override fun firstDay(): Flow<Long?> = rows.map { list -> list.minOfOrNull { it.day } }
}
