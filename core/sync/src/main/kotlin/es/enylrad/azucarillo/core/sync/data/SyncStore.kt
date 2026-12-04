package es.enylrad.azucarillo.core.sync.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import es.enylrad.azucarillo.core.common.time.toStoredDateTime
import es.enylrad.azucarillo.core.common.time.toStoredText
import es.enylrad.azucarillo.core.crypto.TokenCipher
import es.enylrad.azucarillo.core.sync.model.PairingCode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.time.LocalDateTime
import javax.inject.Inject
import javax.inject.Singleton

private val Context.syncDataStore: DataStore<Preferences> by preferencesDataStore(name = SyncStore.FILE_NAME)

/** The family this phone shares with or follows. */
data class Family(
    val code: PairingCode,
    /** This is the child's phone, which writes the data; otherwise a parent's, which reads it. */
    val owner: Boolean,
)

/**
 * The family this phone belongs to. The pairing code holds the family key, so it's stored sealed
 * with [TokenCipher] and this file is left out of Android backups.
 */
@Singleton
class SyncStore @Inject constructor(
    @ApplicationContext context: Context,
    private val cipher: TokenCipher,
) {
    private val dataStore = context.syncDataStore

    val family: Flow<Family?> = dataStore.data.map { prefs ->
        val code = prefs[PAIRING]?.let(cipher::open)?.let(PairingCode::parse) ?: return@map null
        Family(code, owner = prefs[OWNER] ?: false)
    }.distinctUntilChanged()

    /** Child: when the data last reached the server. Parent: when the child's phone last changed it. */
    val lastSync: Flow<LocalDateTime?> = dataStore.data.map { prefs ->
        prefs[LAST_SYNC]?.toStoredDateTime()
    }.distinctUntilChanged()

    suspend fun save(family: Family) {
        dataStore.edit {
            it[PAIRING] = cipher.seal(family.code.toUri())
            it[OWNER] = family.owner
            it.remove(LAST_SYNC)
            it.remove(KNOWN_PHONES)
        }
    }

    /** Parent: the other phones linked when this one last looked, to notice a new one; null before the first look. */
    suspend fun knownPhones(): Set<String>? = dataStore.data.first()[KNOWN_PHONES]

    suspend fun setKnownPhones(ids: Set<String>) {
        dataStore.edit { it[KNOWN_PHONES] = ids }
    }

    suspend fun setLastSync(time: LocalDateTime) {
        dataStore.edit { it[LAST_SYNC] = time.toStoredText() }
    }

    suspend fun clear() {
        dataStore.edit { it.clear() }
    }

    companion object {
        /** Holds the family key: kept out of Android backups (see backup_rules.xml). */
        const val FILE_NAME = "sync"
        private val PAIRING = stringPreferencesKey("pairing")
        private val OWNER = booleanPreferencesKey("owner")
        private val LAST_SYNC = stringPreferencesKey("last_sync")
        private val KNOWN_PHONES = stringSetPreferencesKey("known_phones")
    }
}
