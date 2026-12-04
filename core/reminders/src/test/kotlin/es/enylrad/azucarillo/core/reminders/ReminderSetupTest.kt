package es.enylrad.azucarillo.core.reminders

import es.enylrad.azucarillo.core.preferences.model.AppRole
import es.enylrad.azucarillo.core.preferences.model.ParentAlerts
import es.enylrad.azucarillo.core.rotation.model.Meal
import es.enylrad.azucarillo.core.rotation.model.MealPlan
import java.time.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.minutes

class ReminderSetupTest {

    private val plan = MealPlan(
        times = Meal.entries.associateWith { it.defaultTime } + (Meal.DINNER to LocalTime.of(23, 0)),
        reminders = Meal.entries.associateWith { it != Meal.LUNCH },
        remindersOn = true,
    )

    @Test
    fun `the child's phone rings at the meals with a reminder`() {
        val times = ReminderSetup(plan, parentAlerts = null).alarmTimes()
        assertEquals(Meal.entries - Meal.LUNCH, times.keys.toList())
        assertEquals(Meal.BREAKFAST.defaultTime, times[Meal.BREAKFAST])
    }

    @Test
    fun `the child's phone rings at none while reminders are off`() {
        assertEquals(emptyMap(), ReminderSetup(plan.copy(remindersOn = false), parentAlerts = null).alarmTimes())
    }

    @Test
    fun `a parent's phone rings at every meal plus the margin, whatever the child's reminders`() {
        val times = ReminderSetup(plan.copy(remindersOn = false), ParentAlerts(margin = 30.minutes)).alarmTimes()
        assertEquals(Meal.entries, times.keys.toList())
        assertEquals(Meal.LUNCH.defaultTime.plusMinutes(30), times[Meal.LUNCH])
        // Past midnight it wraps: the alarm rings early the next day.
        assertEquals(LocalTime.of(23, 30), times[Meal.DINNER])
        val alarms = ReminderSetup(plan, ParentAlerts(margin = 90.minutes)).alarmTimes()
        assertEquals(LocalTime.of(0, 30), alarms[Meal.DINNER])
    }

    @Test
    fun `a parent's phone rings at none while its alerts are off`() {
        assertEquals(emptyMap(), ReminderSetup(plan, ParentAlerts(on = false)).alarmTimes())
    }

    @Test
    fun `a parent's phone that follows no family rings at none`() {
        assertEquals(emptyMap(), ReminderSetup.of(plan, following = false, AppRole.Parent, ParentAlerts()).alarmTimes())
    }

    @Test
    fun `the role decides whose alarms ring`() {
        val child = ReminderSetup.of(plan, following = false, AppRole.Child, ParentAlerts())
        assertEquals(ReminderSetup(plan, parentAlerts = null), child)
        val parent = ReminderSetup.of(plan, following = true, AppRole.Parent, ParentAlerts(margin = 30.minutes))
        assertEquals(ParentAlerts(margin = 30.minutes), parent.parentAlerts)
    }

    @Test
    fun `an unknown stored margin falls back to the default`() {
        assertEquals(ParentAlerts.DEFAULT_MARGIN, ParentAlerts.marginFromStored(45))
        assertEquals(90.minutes, ParentAlerts.marginFromStored(90))
        assertEquals(90, ParentAlerts.marginToStored(90.minutes))
        assertEquals(ParentAlerts.DEFAULT_MARGIN, ParentAlerts.marginFromStored(null))
    }
}
