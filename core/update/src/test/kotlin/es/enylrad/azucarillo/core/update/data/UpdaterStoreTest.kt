package es.enylrad.azucarillo.core.update.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import es.enylrad.azucarillo.core.crypto.AesGcmTokenCipher
import es.enylrad.azucarillo.core.crypto.TokenCipher
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import java.io.File
import javax.crypto.KeyGenerator
import kotlin.io.path.createTempDirectory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class UpdaterStoreTest {

    private val key = KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()
    private val cipher = AesGcmTokenCipher { key }
    private val file = File(createTempDirectory().toFile(), "updater.preferences_pb")

    @Test
    fun `a github token saved by an older version is read and then sealed`() = runTest {
        val dataStore = PreferenceDataStoreFactory.create(scope = backgroundScope) { file }
        dataStore.edit { it[UpdaterStore.TOKEN] = "github_pat_old" }
        val store = UpdaterStore(dataStore, cipher)

        assertEquals("github_pat_old", store.getToken())
        val stored = dataStore.data.first()[UpdaterStore.TOKEN]!!
        assertTrue(stored.startsWith(TokenCipher.SEALED_PREFIX))
        assertFalse("github_pat_old" in stored)
    }

    @Test
    fun `tokens are trimmed, sealed, and blank clears them`() = runTest {
        val dataStore = PreferenceDataStoreFactory.create(scope = backgroundScope) { file }
        val store = UpdaterStore(dataStore, cipher)
        store.setToken("  ghp_new \n")
        assertEquals("ghp_new", store.getToken())
        assertTrue(dataStore.data.first()[UpdaterStore.TOKEN]!!.startsWith(TokenCipher.SEALED_PREFIX))

        store.setToken(" ")
        assertNull(store.getToken())
    }
}
