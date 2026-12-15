package es.enylrad.azucarillo.core.rotation.preview

import es.enylrad.azucarillo.core.rotation.data.RotationSnapshot
import es.enylrad.azucarillo.core.rotation.data.RotationState
import es.enylrad.azucarillo.core.rotation.model.Injection
import es.enylrad.azucarillo.core.rotation.model.Meal
import es.enylrad.azucarillo.core.rotation.model.MealPlan
import es.enylrad.azucarillo.core.rotation.model.Rotation
import es.enylrad.azucarillo.core.rotation.model.Side
import es.enylrad.azucarillo.core.rotation.model.Site
import es.enylrad.azucarillo.core.rotation.model.Zone
import java.time.LocalDate

/**
 * Made-up rotation data for Compose previews, shared so every screen shows the same story: a week of
 * injections following the rotation, two points turned off, and today with breakfast and the
 * morning snack done. Never the child's data.
 */
object PreviewRotation {

    /** The day previews take as today. */
    val today: LocalDate = LocalDate.of(2026, 3, 16)

    val mealPlan: MealPlan = MealPlan()

    /** Points turned off in settings. */
    val disabled: Set<Site> = setOf(Site(Zone.ABDOMEN, Side.RIGHT, 7), Site(Zone.LEGS, Side.LEFT, 1))

    /** Oldest first; each meal takes the next zone in turn, and each zone follows its rotation. */
    val injections: List<Injection> = buildList {
        val cursors = Zone.entries.associateWith { 0 }.toMutableMap()
        for (daysAgo in DAYS_OF_HISTORY - 1 downTo 0) {
            val day = today.minusDays(daysAgo.toLong())
            val meals = if (daysAgo == 0) Meal.entries.take(MEALS_DONE_TODAY) else Meal.entries
            for (meal in meals) {
                val zone = Zone.entries[size % Zone.entries.size]
                val site = Rotation.next(zone, cursors.getValue(zone), disabled) ?: continue
                add(Injection(id = size.toLong(), at = day.atTime(mealPlan.timeOf(meal)), meal = meal, site = site))
                cursors[zone] = Rotation.cursorAfter(site)
            }
        }
    }

    /** Where each zone goes on after [injections], with [disabled] turned off. */
    val state: RotationState = RotationState(
        cursors = Zone.entries.associateWith { zone ->
            injections.lastOrNull { it.site.zone == zone }?.let { Rotation.cursorAfter(it.site) } ?: 0
        },
        disabled = disabled,
    )

    val snapshot: RotationSnapshot get() = RotationSnapshot(injections, state, mealPlan, PreviewFingers.snapshot)

    private const val DAYS_OF_HISTORY = 7
    private const val MEALS_DONE_TODAY = 2
}
