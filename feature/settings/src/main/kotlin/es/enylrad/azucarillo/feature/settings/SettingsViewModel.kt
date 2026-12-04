package es.enylrad.azucarillo.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import es.enylrad.azucarillo.core.common.AppInfo
import es.enylrad.azucarillo.core.preferences.data.UserPreferences
import es.enylrad.azucarillo.core.preferences.model.ParentAlerts
import es.enylrad.azucarillo.core.preferences.model.ThemeMode
import es.enylrad.azucarillo.core.rotation.data.RotationRepository
import es.enylrad.azucarillo.core.rotation.model.Meal
import es.enylrad.azucarillo.core.rotation.model.MealPlan
import es.enylrad.azucarillo.core.sync.data.SyncRepository
import es.enylrad.azucarillo.core.ui.flow.WhileUiSubscribed
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalTime
import javax.inject.Inject
import kotlin.time.Duration

@HiltViewModel
internal class SettingsViewModel @Inject constructor(
    appInfo: AppInfo,
    private val preferences: UserPreferences,
    private val repository: RotationRepository,
    sync: SyncRepository,
) : ViewModel() {

    val versionName: String = appInfo.versionName

    /**
     * A parent's phone: the points, meal times and backups belong to the child's phone, so they
     * aren't shown. Null until known, so nothing flashes in and out.
     */
    val parentMode: StateFlow<Boolean?> = sync.parentMode
        .stateIn(viewModelScope, WhileUiSubscribed, null)

    val themeMode: StateFlow<ThemeMode> = preferences.themeMode
        .stateIn(viewModelScope, WhileUiSubscribed, ThemeMode.System)

    val mealPlan: StateFlow<MealPlan> = repository.mealPlan
        .stateIn(viewModelScope, WhileUiSubscribed, MealPlan())

    /** A parent's phone: whether, and how long after each meal, it warns about a missed injection. */
    val parentAlerts: StateFlow<ParentAlerts> = preferences.parentAlerts
        .stateIn(viewModelScope, WhileUiSubscribed, ParentAlerts())

    fun onThemeModeChange(mode: ThemeMode) {
        viewModelScope.launch { preferences.setThemeMode(mode) }
    }

    fun onRemindersChange(enabled: Boolean) {
        viewModelScope.launch { repository.setRemindersOn(enabled) }
    }

    fun onMealReminderChange(meal: Meal, enabled: Boolean) {
        viewModelScope.launch { repository.setMealReminder(meal, enabled) }
    }

    fun onParentAlertsChange(on: Boolean) {
        viewModelScope.launch { preferences.setParentAlertsOn(on) }
    }

    fun onParentAlertMarginChange(margin: Duration) {
        viewModelScope.launch { preferences.setParentAlertMargin(margin) }
    }

    fun onMealTimeChange(meal: Meal, time: LocalTime) {
        viewModelScope.launch { repository.setMealTime(meal, time) }
    }
}
