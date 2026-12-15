package es.enylrad.azucarillo.core.rotation.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import es.enylrad.azucarillo.core.rotation.model.FingerRound
import es.enylrad.azucarillo.core.rotation.model.Fingertip
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/** The fingers' saved state: where their rotation is and which fingertips are turned off. */
data class FingerState(val cursor: Int = 0, val disabled: Set<Fingertip> = emptySet()) {

    /** The next fingertip to prick, or null when every one is turned off. */
    val next: Fingertip? get() = FingerRound.next(cursor, disabled)
}

/**
 * Reads and writes [FingerState], under its own keys in the same DataStore as [RotationStore]. Read
 * leniently too: unknown or damaged values fall back to defaults.
 */
internal class FingerStore(private val dataStore: DataStore<Preferences>) {

    val state: Flow<FingerState> = dataStore.data.map { it.toState() }.distinctUntilChanged()

    suspend fun current(): FingerState = state.first()

    suspend fun setCursor(cursor: Int) {
        dataStore.edit { it[CURSOR] = FingerRound.normalize(cursor) }
    }

    suspend fun setDisabled(fingertip: Fingertip, disabled: Boolean) {
        dataStore.edit { prefs ->
            val current = prefs[DISABLED].orEmpty()
            prefs[DISABLED] = if (disabled) current + fingertip.key else current - fingertip.key
        }
    }

    /** Replaces the whole state, for restoring a backup. */
    suspend fun replace(state: FingerState) {
        dataStore.edit { prefs ->
            prefs[CURSOR] = FingerRound.normalize(state.cursor)
            prefs[DISABLED] = state.disabled.map { it.key }.toSet()
        }
    }

    private fun Preferences.toState() = FingerState(
        cursor = FingerRound.normalize(this[CURSOR] ?: 0),
        disabled = this[DISABLED].orEmpty().mapNotNull(Fingertip::fromKey).toSet(),
    )

    private companion object {
        val CURSOR = intPreferencesKey("finger_cursor")
        val DISABLED = stringSetPreferencesKey("disabled_fingertips")
    }
}
