package es.enylrad.azucarillo.core.preferences.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import es.enylrad.azucarillo.core.preferences.model.AppRole
import es.enylrad.azucarillo.core.preferences.model.ParentAlerts
import es.enylrad.azucarillo.core.preferences.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.Duration

private val Context.userPreferences: DataStore<Preferences> by preferencesDataStore(name = "preferences")

/** The user's app-wide choices, such as the theme and whose phone this is. Holds nothing secret. */
@Singleton
class UserPreferences @Inject constructor(@ApplicationContext context: Context) {

    private val dataStore = context.userPreferences

    val themeMode: Flow<ThemeMode> = dataStore.data
        .map { ThemeMode.fromStored(it[THEME_MODE]) }
        .distinctUntilChanged()

    suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { it[THEME_MODE] = mode.name }
    }

    /** Whose phone this is; null until chosen on the welcome screen. */
    val role: Flow<AppRole?> = dataStore.data
        .map { AppRole.fromStored(it[ROLE]) }
        .distinctUntilChanged()

    suspend fun setRole(role: AppRole?) {
        dataStore.edit { if (role == null) it.remove(ROLE) else it[ROLE] = role.name }
    }

    /** On a parent's phone: whether and when to warn about a meal with no injection recorded. */
    val parentAlerts: Flow<ParentAlerts> = dataStore.data
        .map { stored ->
            ParentAlerts(
                on = stored[PARENT_ALERTS] ?: ParentAlerts.DEFAULT_ON,
                margin = ParentAlerts.marginFromStored(stored[PARENT_ALERT_MARGIN]),
            )
        }
        .distinctUntilChanged()

    suspend fun setParentAlertsOn(on: Boolean) {
        dataStore.edit { it[PARENT_ALERTS] = on }
    }

    suspend fun setParentAlertMargin(margin: Duration) {
        dataStore.edit { it[PARENT_ALERT_MARGIN] = ParentAlerts.marginToStored(margin) }
    }

    private companion object {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ROLE = stringPreferencesKey("role")
        val PARENT_ALERTS = booleanPreferencesKey("parent_alerts")
        val PARENT_ALERT_MARGIN = intPreferencesKey("parent_alert_margin")
    }
}
