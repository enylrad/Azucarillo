package es.enylrad.azucarillo.core.rotation.model

import java.time.LocalTime
import java.time.temporal.ChronoField
import kotlin.math.abs

/** The five meals of the day, each with an injection. Order is the order of the day. */
enum class Meal(val defaultTime: LocalTime) {
    BREAKFAST(LocalTime.of(8, 0)),
    MID_MORNING(LocalTime.of(11, 0)),
    LUNCH(LocalTime.of(14, 0)),
    AFTERNOON_SNACK(LocalTime.of(17, 30)),
    DINNER(LocalTime.of(21, 0)),
    ;

    companion object {
        fun fromStored(name: String?): Meal? = entries.firstOrNull { it.name == name }
    }
}

/** When each meal is and whether it has a reminder. */
data class MealPlan(
    val times: Map<Meal, LocalTime> = Meal.entries.associateWith { it.defaultTime },
    val reminders: Map<Meal, Boolean> = Meal.entries.associateWith { DEFAULT_REMINDER },
    /** Master switch for every reminder. Off until the user turns them on (and grants the permission). */
    val remindersOn: Boolean = DEFAULT_REMINDERS_ON,
) {
    fun timeOf(meal: Meal): LocalTime = times[meal] ?: meal.defaultTime

    /** Whether [meal]'s own reminder is on, whatever the master switch says. */
    fun reminderOf(meal: Meal): Boolean = reminders[meal] ?: DEFAULT_REMINDER

    fun hasReminder(meal: Meal): Boolean = remindersOn && reminderOf(meal)

    companion object {
        /** Each meal's reminder starts on, so turning on the master switch is enough. */
        const val DEFAULT_REMINDER = true
        const val DEFAULT_REMINDERS_ON = false
    }
}

/**
 * The meal an injection made at [now] is most likely for: the pending meal (no injection yet
 * today) whose time is closest to [now]. When every meal is done, the closest one overall, so the
 * kid can still log an extra injection.
 */
fun suggestedMeal(now: LocalTime, done: Set<Meal>, plan: MealPlan): Meal {
    val pending = Meal.entries.filter { it !in done }.ifEmpty { Meal.entries }
    val minute = now.get(ChronoField.MINUTE_OF_DAY)
    return pending.minBy { abs(plan.timeOf(it).get(ChronoField.MINUTE_OF_DAY) - minute) }
}
