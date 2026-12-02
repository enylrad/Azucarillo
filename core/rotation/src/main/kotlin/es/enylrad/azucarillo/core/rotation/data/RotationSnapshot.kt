package es.enylrad.azucarillo.core.rotation.data

import es.enylrad.azucarillo.core.rotation.model.Injection
import es.enylrad.azucarillo.core.rotation.model.MealPlan

/** Everything the rotation keeps: the history, where each zone is and the meal plan. */
data class RotationSnapshot(
    /** Oldest or newest first, either way; ids are not kept. */
    val injections: List<Injection>,
    val state: RotationState,
    val mealPlan: MealPlan,
)
