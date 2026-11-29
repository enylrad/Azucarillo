package es.enylrad.azucarillo.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import es.enylrad.azucarillo.core.common.AppInfo
import es.enylrad.azucarillo.core.preferences.data.UserPreferences
import es.enylrad.azucarillo.core.preferences.model.ThemeMode
import es.enylrad.azucarillo.core.rotation.data.RotationRepository
import es.enylrad.azucarillo.core.rotation.model.Meal
import es.enylrad.azucarillo.core.rotation.model.MealPlan
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalTime
import javax.inject.Inject

@HiltViewModel
internal class SettingsViewModel @Inject constructor(
    appInfo: AppInfo,
    private val preferences: UserPreferences,
    private val repository: RotationRepository,
) : ViewModel() {

    val versionName: String = appInfo.versionName

    val themeMode: StateFlow<ThemeMode> = preferences.themeMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ThemeMode.System)

    val mealPlan: StateFlow<MealPlan> = repository.mealPlan
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), MealPlan())

    fun onThemeModeChange(mode: ThemeMode) {
        viewModelScope.launch { preferences.setThemeMode(mode) }
    }

    fun onRemindersChange(enabled: Boolean) {
        viewModelScope.launch { repository.setRemindersOn(enabled) }
    }

    fun onMealReminderChange(meal: Meal, enabled: Boolean) {
        viewModelScope.launch { repository.setMealReminder(meal, enabled) }
    }

    fun onMealTimeChange(meal: Meal, time: LocalTime) {
        viewModelScope.launch { repository.setMealTime(meal, time) }
    }
}
