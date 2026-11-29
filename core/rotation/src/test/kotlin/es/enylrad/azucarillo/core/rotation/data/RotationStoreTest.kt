package es.enylrad.azucarillo.core.rotation.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import es.enylrad.azucarillo.core.rotation.model.Meal
import es.enylrad.azucarillo.core.rotation.model.Side
import es.enylrad.azucarillo.core.rotation.model.Site
import es.enylrad.azucarillo.core.rotation.model.Zone
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import java.io.File
import java.time.LocalTime
import kotlin.io.path.createTempDirectory
import kotlin.test.Test
import kotlin.test.assertEquals

class RotationStoreTest {

    private val file = File(createTempDirectory().toFile(), "rotation.preferences_pb")

    @Test
    fun `an empty store starts every zone at 1 left`() = runTest {
        val store = RotationStore(PreferenceDataStoreFactory.create(scope = backgroundScope) { file })
        val state = store.current()
        Zone.entries.forEach { assertEquals(Site(it, Side.LEFT, 1), state.nextSite(it)) }
        assertEquals(Zone.ABDOMEN, state.selectedZone)
    }

    @Test
    fun `zones keep their own cursor and disabled sites are skipped`() = runTest {
        val store = RotationStore(PreferenceDataStoreFactory.create(scope = backgroundScope) { file })
        store.setCursor(Zone.LEGS, 4)
        store.setDisabled(Site(Zone.LEGS, Side.LEFT, 3), disabled = true)
        val state = store.current()
        assertEquals(Site(Zone.LEGS, Side.RIGHT, 3), state.nextSite(Zone.LEGS))
        assertEquals(Site(Zone.ARMS, Side.LEFT, 1), state.nextSite(Zone.ARMS))

        store.setDisabled(Site(Zone.LEGS, Side.LEFT, 3), disabled = false)
        assertEquals(Site(Zone.LEGS, Side.LEFT, 3), store.current().nextSite(Zone.LEGS))
    }

    @Test
    fun `damaged values fall back to defaults`() = runTest {
        val dataStore = PreferenceDataStoreFactory.create(scope = backgroundScope) { file }
        dataStore.edit {
            it[intPreferencesKey("cursor_ARMS")] = 99
            it[stringSetPreferencesKey("disabled_sites")] = setOf("ARMS_LEFT_1", "nonsense", "ARMS_UP_2")
            it[stringPreferencesKey("selected_zone")] = "NECK"
            it[intPreferencesKey("meal_time_LUNCH")] = 5000
        }
        val store = RotationStore(dataStore)
        val state = store.current()
        assertEquals(setOf(Site(Zone.ARMS, Side.LEFT, 1)), state.disabled)
        assertEquals(99 % 14, state.cursorOf(Zone.ARMS))
        assertEquals(Zone.ABDOMEN, state.selectedZone)
        assertEquals(Meal.LUNCH.defaultTime, store.mealPlan.first().timeOf(Meal.LUNCH))
    }

    @Test
    fun `meal plan changes are saved`() = runTest {
        val store = RotationStore(PreferenceDataStoreFactory.create(scope = backgroundScope) { file })
        store.setMealTime(Meal.DINNER, LocalTime.of(20, 15))
        store.setMealReminder(Meal.BREAKFAST, false)
        store.setRemindersOn(true)
        val plan = store.mealPlan.first()
        assertEquals(LocalTime.of(20, 15), plan.timeOf(Meal.DINNER))
        assertEquals(false, plan.hasReminder(Meal.BREAKFAST))
        assertEquals(true, plan.hasReminder(Meal.DINNER))
    }
}
