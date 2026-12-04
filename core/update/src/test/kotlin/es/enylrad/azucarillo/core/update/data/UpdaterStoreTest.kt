package es.enylrad.azucarillo.core.update.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import java.io.File
import java.time.Instant
import kotlin.io.path.createTempDirectory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class UpdaterStoreTest {

    private val file = File(createTempDirectory().toFile(), "updater.preferences_pb")

    @Test
    fun `a github token saved by an older version is deleted and the rest is kept`() = runTest {
        val dataStore = PreferenceDataStoreFactory.create(scope = backgroundScope) { file }
        val checkedAt = Instant.parse("2026-12-01T10:00:00Z")
        dataStore.edit {
            it[UpdaterStore.LEGACY_TOKEN] = "sealed:old-token"
            it[UpdaterStore.CHECKED_AT] = checkedAt.toEpochMilli()
            it[UpdaterStore.DISMISSED] = "0.4.2"
        }
        val store = UpdaterStore(dataStore)

        assertEquals(checkedAt, store.getCheckedAt())
        assertEquals("0.4.2", store.getDismissed())
        assertNull(dataStore.data.first()[UpdaterStore.LEGACY_TOKEN])
    }

    @Test
    fun `the check time and the postponed version are saved`() = runTest {
        val dataStore = PreferenceDataStoreFactory.create(scope = backgroundScope) { file }
        val store = UpdaterStore(dataStore)
        val now = Instant.parse("2026-12-04T11:30:00Z")

        store.setCheckedAt(now)
        store.setDismissed("0.5.0")

        assertEquals(now, store.getCheckedAt())
        assertEquals("0.5.0", store.getDismissed())
    }
}
