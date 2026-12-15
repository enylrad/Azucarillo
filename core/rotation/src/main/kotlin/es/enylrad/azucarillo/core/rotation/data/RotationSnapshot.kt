package es.enylrad.azucarillo.core.rotation.data

import es.enylrad.azucarillo.core.rotation.model.Injection
import es.enylrad.azucarillo.core.rotation.model.MealPlan
import es.enylrad.azucarillo.core.rotation.model.Measurement

/** Everything the app records: the injections, where each zone is, the meal plan and the blood sugar checks. */
data class RotationSnapshot(
    /** Oldest or newest first, either way; ids are not kept. */
    val injections: List<Injection>,
    val state: RotationState,
    val mealPlan: MealPlan,
    /** Null when the source says nothing about the checks, as a backup older than them: they stay as they are. */
    val fingers: FingerSnapshot?,
)

/** Everything the blood sugar checks keep: their history and where the fingers' rotation is. */
data class FingerSnapshot(
    /** Oldest or newest first, either way; ids are not kept. */
    val measurements: List<Measurement> = emptyList(),
    val state: FingerState = FingerState(),
)
