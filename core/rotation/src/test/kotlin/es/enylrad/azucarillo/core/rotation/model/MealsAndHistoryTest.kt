package es.enylrad.azucarillo.core.rotation.model

import java.time.LocalDate
import java.time.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals

class MealsAndHistoryTest {

    private val plan = MealPlan()
    private val today = LocalDate.of(2026, 11, 29)
    private val site = Site(Zone.ABDOMEN, Side.LEFT, 1)

    private fun injection(day: LocalDate, meal: Meal, injectedSite: Site = site) =
        Injection(0, day.atTime(meal.defaultTime), meal, injectedSite)

    private fun fullDay(day: LocalDate) = Meal.entries.map { injection(day, it) }

    @Test
    fun `suggests the closest pending meal`() {
        assertEquals(Meal.BREAKFAST, suggestedMeal(LocalTime.of(8, 20), emptySet(), plan))
        assertEquals(Meal.LUNCH, suggestedMeal(LocalTime.of(13, 10), setOf(Meal.BREAKFAST, Meal.MID_MORNING), plan))
    }

    @Test
    fun `skips meals already done`() {
        assertEquals(Meal.MID_MORNING, suggestedMeal(LocalTime.of(8, 30), setOf(Meal.BREAKFAST), plan))
    }

    @Test
    fun `with every meal done suggests the closest one`() {
        assertEquals(Meal.DINNER, suggestedMeal(LocalTime.of(22, 0), Meal.entries.toSet(), plan))
    }

    @Test
    fun `uses the plan's own times`() {
        val late = plan.copy(times = plan.times + (Meal.BREAKFAST to LocalTime.of(10, 0)))
        assertEquals(Meal.BREAKFAST, suggestedMeal(LocalTime.of(10, 10), emptySet(), late))
    }

    @Test
    fun `reminders need the master switch`() {
        assertEquals(false, plan.hasReminder(Meal.LUNCH))
        val on = plan.copy(remindersOn = true, reminders = plan.reminders + (Meal.LUNCH to false))
        assertEquals(false, on.hasReminder(Meal.LUNCH))
        assertEquals(true, on.hasReminder(Meal.DINNER))
    }

    @Test
    fun `streak counts complete days in a row`() {
        val log = fullDay(today) + fullDay(today.minusDays(1)) + fullDay(today.minusDays(3))
        assertEquals(2, completeDayStreak(log, today))
    }

    @Test
    fun `a day in progress doesn't break the streak`() {
        val log = listOf(injection(today, Meal.BREAKFAST)) + fullDay(today.minusDays(1)) + fullDay(today.minusDays(2))
        assertEquals(2, completeDayStreak(log, today))
    }

    @Test
    fun `no complete days means no streak`() {
        assertEquals(0, completeDayStreak(listOf(injection(today.minusDays(1), Meal.LUNCH)), today))
    }

    @Test
    fun `usage counts and dates every site`() {
        val other = Site(Zone.LEGS, Side.RIGHT, 4)
        val log = listOf(
            injection(today.minusDays(10), Meal.LUNCH),
            injection(today, Meal.BREAKFAST),
            injection(today.minusDays(3), Meal.DINNER, other),
        )
        val usage = usageBySite(log)
        assertEquals(42, usage.size)
        assertEquals(2, usage.getValue(site).count)
        assertEquals(Recency.TODAY, usage.getValue(site).recency(today))
        assertEquals(Recency.THIS_WEEK, usage.getValue(other).recency(today))
        assertEquals(Recency.NEVER, usage.getValue(Site(Zone.ARMS, Side.LEFT, 1)).recency(today))
        assertEquals(Recency.OLDER, usageBySite(log.take(1)).getValue(site).recency(today))
    }
}
