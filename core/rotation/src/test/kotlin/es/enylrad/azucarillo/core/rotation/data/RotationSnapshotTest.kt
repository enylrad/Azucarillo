package es.enylrad.azucarillo.core.rotation.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import es.enylrad.azucarillo.core.rotation.model.Finger
import es.enylrad.azucarillo.core.rotation.model.Fingertip
import es.enylrad.azucarillo.core.rotation.model.Meal
import es.enylrad.azucarillo.core.rotation.model.Side
import es.enylrad.azucarillo.core.rotation.model.Zone
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import java.io.File
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlin.io.path.createTempDirectory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class RotationSnapshotTest {

    private val clock = Clock.fixed(Instant.parse("2026-12-15T08:00:00Z"), ZoneOffset.UTC)
    private val thumb = Fingertip(Finger.THUMB, Side.LEFT)

    /** One phone's data, with an injection and a check marked and a finger turned off. */
    private inner class Phone(scope: TestScope) {
        private val file = File(createTempDirectory().toFile(), "rotation.preferences_pb")
        private val dataStore = PreferenceDataStoreFactory.create(scope = scope.backgroundScope) { file }
        val fingers = FingerRepository(FingerStore(dataStore), FakeMeasurementDao(), clock)
        val rotation = RotationRepository(RotationStore(dataStore), FakeInjectionDao(), fingers, clock)

        suspend fun use() = apply {
            rotation.markInjected(Zone.ARMS, Meal.BREAKFAST)
            fingers.markMeasured()
            fingers.setFingertipEnabled(thumb, enabled = false)
        }
    }

    @Test
    fun `a snapshot restores everything on another phone`() = runTest {
        val snapshot = Phone(this).use().rotation.snapshot()
        val other = Phone(this)
        other.rotation.restore(snapshot)
        assertEquals(snapshot, other.rotation.snapshot())
        assertEquals(setOf(thumb), other.fingers.state.first().disabled)
    }

    @Test
    fun `a backup that says nothing about the checks leaves them as they are`() = runTest {
        val phone = Phone(this).use()
        val before = phone.rotation.snapshot()
        phone.rotation.restore(Phone(this).rotation.snapshot().copy(fingers = null))
        val after = phone.rotation.snapshot()
        assertEquals(emptyList(), after.injections)
        assertEquals(before.fingers, after.fingers)
    }

    @Test
    fun `a backup with no checks deletes them`() = runTest {
        val phone = Phone(this).use()
        assertNotEquals(FingerSnapshot(), phone.rotation.snapshot().fingers)
        phone.rotation.restore(Phone(this).rotation.snapshot())
        assertEquals(FingerSnapshot(), phone.rotation.snapshot().fingers)
    }
}
