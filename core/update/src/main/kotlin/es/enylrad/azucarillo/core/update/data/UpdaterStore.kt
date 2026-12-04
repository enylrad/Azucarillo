package es.enylrad.azucarillo.core.update.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import es.enylrad.azucarillo.core.crypto.TokenCipher
import es.enylrad.azucarillo.core.crypto.read
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

// A file of its own so the backup rules in :app can exclude it: it holds the user's GitHub token.
private val Context.updaterDataStore: DataStore<Preferences> by preferencesDataStore(name = UpdaterStore.FILE_NAME)

/** Persistent updater settings: the token (sealed with [TokenCipher]), the last check time and the version put off. */
@Singleton
class UpdaterStore internal constructor(
    private val dataStore: DataStore<Preferences>,
    private val cipher: TokenCipher,
) {
    @Inject
    constructor(@ApplicationContext context: Context, cipher: TokenCipher) : this(context.updaterDataStore, cipher)

    private val sealing = Mutex()

    @Volatile
    private var sealedChecked = false

    /** The user's read-only GitHub token, null when not set. */
    val token: Flow<String?> = flow {
        sealPlainToken()
        emitAll(dataStore.data.map { cipher.read(it[TOKEN]).value?.trim()?.ifEmpty { null } })
    }

    suspend fun getToken(): String? = token.first()

    suspend fun setToken(token: String) {
        dataStore.edit { if (token.isBlank()) it.remove(TOKEN) else it[TOKEN] = cipher.seal(token.trim()) }
    }

    /** When the updater last read the latest release, or null if it never has. */
    suspend fun getCheckedAt(): Instant? = dataStore.data.first()[CHECKED_AT]?.let(Instant::ofEpochMilli)

    suspend fun setCheckedAt(time: Instant) {
        dataStore.edit { it[CHECKED_AT] = time.toEpochMilli() }
    }

    /** The version the user postponed with "Later"; automatic checks won't prompt for it again. */
    suspend fun getDismissed(): String? = dataStore.data.first()[DISMISSED]

    suspend fun setDismissed(version: String) {
        dataStore.edit { it[DISMISSED] = version }
    }

    /** Versions before 0.3.0 stored the token as plain text; seal it the first time it is read. */
    private suspend fun sealPlainToken() {
        if (sealedChecked) return
        sealing.withLock {
            if (sealedChecked) return
            dataStore.edit { prefs ->
                val stored = cipher.read(prefs[TOKEN])
                if (stored.needsSealing) prefs[TOKEN] = cipher.seal(stored.value!!)
            }
            sealedChecked = true
        }
    }

    companion object {
        /** Must match the exclusions in :app's backup_rules.xml and data_extraction_rules.xml. */
        const val FILE_NAME = "updater"
        internal val TOKEN = stringPreferencesKey("update_token")
        private val CHECKED_AT = longPreferencesKey("update_checked_at")
        private val DISMISSED = stringPreferencesKey("update_dismissed")
    }
}
