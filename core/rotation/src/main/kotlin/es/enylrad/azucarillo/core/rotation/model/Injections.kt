package es.enylrad.azucarillo.core.rotation.model

import java.time.LocalDate
import java.time.LocalDateTime

/** One injection that was marked as done. */
data class Injection(
    override val id: Long,
    override val at: LocalDateTime,
    val meal: Meal,
    val site: Site,
) : PointUse<Site> {
    override val point: Site get() = site
}

/** What marking an injection changed, so it can be undone exactly. */
data class InjectionReceipt(
    val injection: Injection,
    /** The zone's cursor before the injection moved it. */
    val previousCursor: Int,
)

/**
 * Days in a row, ending today, with an injection for every meal. A today still in progress
 * doesn't break the streak: it then counts up to yesterday.
 */
fun completeDayStreak(injections: List<Injection>, today: LocalDate): Int {
    val mealsByDay = injections.groupBy { it.day }.mapValues { (_, list) -> list.map { it.meal }.toSet() }
    fun complete(day: LocalDate) = mealsByDay[day]?.containsAll(Meal.entries) == true
    var day = if (complete(today)) today else today.minusDays(1)
    var streak = 0
    while (complete(day)) {
        streak++
        day = day.minusDays(1)
    }
    return streak
}

/** Usage of every site (unused ones too, with a zero count) in [injections]. */
fun usageBySite(injections: List<Injection>): Map<Site, PointUsage> = usageOf(Site.ALL, injections)

/** A correction to an injection already recorded: [before] is deleted ([after] null) or replaced by [after]. */
data class HistoryChange(val before: Injection, val after: Injection?)

/**
 * The zone cursors to set after [change] is applied to [history] (every injection before the
 * change, [HistoryChange.before] included). Only the zones whose cursor moves are returned, see
 * [Round.cursorAfterCorrection].
 */
fun cursorsAfterChange(history: List<Injection>, change: HistoryChange): Map<Zone, Int> {
    val updated = history.filter { it.id != change.before.id } + listOfNotNull(change.after)
    val zones = setOfNotNull(change.before.site.zone, change.after?.site?.zone)
    return zones.mapNotNull { zone ->
        val cursor = Rotation.round(zone).cursorAfterCorrection(history.inZone(zone), updated.inZone(zone))
        cursor?.let { zone to it }
    }.toMap()
}

private fun List<Injection>.inZone(zone: Zone): List<Injection> = filter { it.site.zone == zone }
