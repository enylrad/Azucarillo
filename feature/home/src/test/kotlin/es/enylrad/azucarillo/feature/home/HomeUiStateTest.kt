package es.enylrad.azucarillo.feature.home

import es.enylrad.azucarillo.core.rotation.data.RotationState
import es.enylrad.azucarillo.core.rotation.model.Injection
import es.enylrad.azucarillo.core.rotation.model.Meal
import es.enylrad.azucarillo.core.rotation.model.MealPlan
import es.enylrad.azucarillo.core.rotation.model.Side
import es.enylrad.azucarillo.core.rotation.model.Site
import es.enylrad.azucarillo.core.rotation.model.Zone
import java.time.LocalDate
import java.time.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class HomeUiStateTest {

    private val today = LocalDate.of(2026, 12, 2)
    private val breakfastTime = Meal.BREAKFAST.defaultTime
    private val site = Site(Zone.ABDOMEN, Side.LEFT, 1)

    private fun injection(day: LocalDate, meal: Meal) = Injection(
        id = meal.ordinal.toLong(),
        at = day.atTime(meal.defaultTime),
        meal = meal,
        site = site,
    )

    private fun state(
        injections: List<Injection> = emptyList(),
        rotation: RotationState = RotationState(),
        now: LocalTime = breakfastTime,
        local: HomeLocal = HomeLocal(),
    ) = homeUiState(rotation, MealPlan(), injections, today, now, local)

    @Test
    fun `only today's injections count as done`() {
        val yesterday = injection(today.minusDays(1), Meal.BREAKFAST)
        val lunch = injection(today, Meal.LUNCH)

        val state = state(injections = listOf(yesterday, lunch))

        assertEquals(setOf(Meal.LUNCH), state.mealsDoneToday)
        assertEquals(listOf(lunch), state.todayInjections)
    }

    @Test
    fun `the meal closest to now is suggested`() {
        assertEquals(Meal.BREAKFAST, state(now = breakfastTime).meal)
    }

    @Test
    fun `a chosen meal overrides the suggestion`() {
        val state = state(now = breakfastTime, local = HomeLocal(meal = Meal.DINNER))

        assertEquals(Meal.DINNER, state.meal)
    }

    @Test
    fun `the child's chosen zone is shown`() {
        val state = state(rotation = RotationState(selectedZone = Zone.ARMS))

        assertEquals(Zone.ARMS, state.zone)
    }

    @Test
    fun `a parent's zone overrides the child's`() {
        val rotation = RotationState(selectedZone = Zone.ABDOMEN)

        val state = state(rotation = rotation, local = HomeLocal(zone = Zone.LEGS))

        assertEquals(Zone.LEGS, state.zone)
        assertEquals(rotation.nextSite(Zone.LEGS), state.nextSite)
    }

    @Test
    fun `a zone with every point off has no next site`() {
        val rotation = RotationState(disabled = Site.all(Zone.ARMS).toSet(), selectedZone = Zone.ARMS)

        val state = state(rotation = rotation)

        assertNull(state.nextSite)
        assertNull(state.next.getValue(Zone.ARMS))
        assertNotNull(state.next.getValue(Zone.ABDOMEN))
        assertNotNull(state.next.getValue(Zone.LEGS))
    }

    @Test
    fun `every meal injected today is all done`() {
        val state = state(injections = Meal.entries.map { injection(today, it) })

        assertTrue(state.allDoneToday)
    }

    @Test
    fun `a meal still to do is not all done`() {
        val meals = Meal.entries - Meal.DINNER

        val state = state(injections = meals.map { injection(today, it) })

        assertFalse(state.allDoneToday)
    }
}
