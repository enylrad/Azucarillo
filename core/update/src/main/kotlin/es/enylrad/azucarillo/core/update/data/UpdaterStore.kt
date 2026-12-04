package es.enylrad.azucarillo.core.update.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

// A file of its own so the backup rules in :app can exclude it: versions before 0.5.0 kept a GitHub token here.
private val Context.updaterDataStore: DataStore<Preferences> by preferencesDataStore(name = UpdaterStore.FILE_NAME)

/** Persistent updater settings: the last check time and the version put off. */
@Singleton
class UpdaterStore internal constructor(private val dataStore: DataStore<Preferences>) {
    @Inject
    constructor(@ApplicationContext context: Context) : this(context.updaterDataStore)

    private val cleaning = Mutex()

    @Volatile
    private var cleaned = false

    /** When the updater last read the latest release, or null if it never has. */
    suspend fun getCheckedAt(): Instant? = preferences()[CHECKED_AT]?.let(Instant::ofEpochMilli)

    suspend fun setCheckedAt(time: Instant) {
        dropLegacyToken()
        dataStore.edit { it[CHECKED_AT] = time.toEpochMilli() }
    }

    /** The version the user postponed with "Later"; automatic checks won't prompt for it again. */
    suspend fun getDismissed(): String? = preferences()[DISMISSED]

    suspend fun setDismissed(version: String) {
        dropLegacyToken()
        dataStore.edit { it[DISMISSED] = version }
    }

    private suspend fun preferences(): Preferences {
        dropLegacyToken()
        return dataStore.data.first()
    }

    /**
     * Versions before 0.5.0 needed a GitHub token to read the releases of what was then a private
     * repository. It is useless now, so it is deleted the first time the store is used.
     */
    private suspend fun dropLegacyToken() {
        if (cleaned) return
        cleaning.withLock {
            if (cleaned) return
            dataStore.edit { it.remove(LEGACY_TOKEN) }
            cleaned = true
        }
    }

    companion object {
        /** Must match the exclusions in :app's backup_rules.xml and data_extraction_rules.xml. */
        const val FILE_NAME = "updater"

        /** Where versions before 0.5.0 kept the GitHub token; kept only to delete it. */
        internal val LEGACY_TOKEN = stringPreferencesKey("update_token")
        internal val CHECKED_AT = longPreferencesKey("update_checked_at")
        internal val DISMISSED = stringPreferencesKey("update_dismissed")
    }
}
