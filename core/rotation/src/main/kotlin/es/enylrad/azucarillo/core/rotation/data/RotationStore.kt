package es.enylrad.azucarillo.core.rotation.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import es.enylrad.azucarillo.core.rotation.model.Meal
import es.enylrad.azucarillo.core.rotation.model.MealPlan
import es.enylrad.azucarillo.core.rotation.model.Rotation
import es.enylrad.azucarillo.core.rotation.model.Site
import es.enylrad.azucarillo.core.rotation.model.Zone
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.time.LocalTime
import java.time.temporal.ChronoField

/** The rotation's saved state: where each zone is, which sites are off and the zone last chosen. */
data class RotationState(
    val cursors: Map<Zone, Int> = Zone.entries.associateWith { 0 },
    val disabled: Set<Site> = emptySet(),
    val selectedZone: Zone = DEFAULT_ZONE,
) {
    fun cursorOf(zone: Zone): Int = cursors[zone] ?: 0

    companion object {
        /** The zone chosen before the child picks one. */
        val DEFAULT_ZONE = Zone.ABDOMEN
    }

    /** The next site to inject in [zone], or null when the zone has every site turned off. */
    fun nextSite(zone: Zone): Site? = Rotation.next(zone, cursorOf(zone), disabled)
}

/**
 * Reads and writes [RotationState] and the [MealPlan] in one Preferences DataStore. Every value is
 * stored by name and read leniently: unknown or damaged values fall back to defaults.
 */
internal class RotationStore(private val dataStore: DataStore<Preferences>) {

    val state: Flow<RotationState> = dataStore.data.map { it.toState() }.distinctUntilChanged()

    val mealPlan: Flow<MealPlan> = dataStore.data.map { it.toMealPlan() }.distinctUntilChanged()

    suspend fun current(): RotationState = state.first()

    suspend fun setCursor(zone: Zone, cursor: Int) {
        dataStore.edit { it[cursorKey(zone)] = Rotation.normalize(cursor) }
    }

    suspend fun setDisabled(site: Site, disabled: Boolean) {
        dataStore.edit { prefs ->
            val current = prefs[DISABLED].orEmpty()
            prefs[DISABLED] = if (disabled) current + site.key else current - site.key
        }
    }

    suspend fun selectZone(zone: Zone) {
        dataStore.edit { it[SELECTED_ZONE] = zone.name }
    }

    suspend fun setMealTime(meal: Meal, time: LocalTime) {
        dataStore.edit { it[mealTimeKey(meal)] = time.get(ChronoField.MINUTE_OF_DAY) }
    }

    suspend fun setMealReminder(meal: Meal, enabled: Boolean) {
        dataStore.edit { it[mealReminderKey(meal)] = enabled }
    }

    suspend fun setRemindersOn(enabled: Boolean) {
        dataStore.edit { it[REMINDERS_ON] = enabled }
    }

    /** Replaces the whole rotation and meal plan, for restoring a backup. */
    suspend fun replace(state: RotationState, plan: MealPlan) {
        dataStore.edit { prefs ->
            Zone.entries.forEach { zone -> prefs[cursorKey(zone)] = Rotation.normalize(state.cursorOf(zone)) }
            prefs[DISABLED] = state.disabled.map { it.key }.toSet()
            prefs[SELECTED_ZONE] = state.selectedZone.name
            Meal.entries.forEach { meal ->
                prefs[mealTimeKey(meal)] = plan.timeOf(meal).get(ChronoField.MINUTE_OF_DAY)
                prefs[mealReminderKey(meal)] = plan.reminderOf(meal)
            }
            prefs[REMINDERS_ON] = plan.remindersOn
        }
    }

    /** Applies several changes at once, such as an injection's cursor move. */
    suspend fun edit(block: (MutablePreferences) -> Unit) {
        dataStore.edit(block)
    }

    private fun Preferences.toState() = RotationState(
        cursors = Zone.entries.associateWith { zone -> Rotation.normalize(this[cursorKey(zone)] ?: 0) },
        disabled = this[DISABLED].orEmpty().mapNotNull(Site::fromKey).toSet(),
        selectedZone = Zone.fromStored(this[SELECTED_ZONE]) ?: RotationState.DEFAULT_ZONE,
    )

    private fun Preferences.toMealPlan() = MealPlan(
        times = Meal.entries.associateWith { meal ->
            this[mealTimeKey(meal)]?.takeIf { it in 0 until MINUTES_PER_DAY }
                ?.let { LocalTime.MIDNIGHT.plusMinutes(it.toLong()) } ?: meal.defaultTime
        },
        reminders = Meal.entries.associateWith { meal -> this[mealReminderKey(meal)] ?: MealPlan.DEFAULT_REMINDER },
        remindersOn = this[REMINDERS_ON] ?: MealPlan.DEFAULT_REMINDERS_ON,
    )

    companion object {
        const val FILE_NAME = "rotation"
        private const val MINUTES_PER_DAY = 24 * 60
        private val DISABLED = stringSetPreferencesKey("disabled_sites")
        private val SELECTED_ZONE = stringPreferencesKey("selected_zone")
        private val REMINDERS_ON = booleanPreferencesKey("reminders_on")

        fun cursorKey(zone: Zone) = intPreferencesKey("cursor_${zone.name}")
        private fun mealTimeKey(meal: Meal) = intPreferencesKey("meal_time_${meal.name}")
        private fun mealReminderKey(meal: Meal) = booleanPreferencesKey("meal_reminder_${meal.name}")
    }
}
