package es.enylrad.azucarillo.core.rotation.model

import java.time.LocalDate
import java.time.LocalDateTime

/** One injection that was marked as done. */
data class Injection(
    val id: Long,
    val at: LocalDateTime,
    val meal: Meal,
    val site: Site,
) {
    val day: LocalDate get() = at.toLocalDate()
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

/** How recently a site was used, for the colors of the control map. */
enum class Recency { TODAY, THIS_WEEK, OLDER, NEVER }

/** How often and how recently one site was used. */
data class SiteUsage(val site: Site, val count: Int, val last: LocalDateTime?) {
    fun recency(today: LocalDate): Recency {
        val day = last?.toLocalDate() ?: return Recency.NEVER
        return when {
            !day.isBefore(today) -> Recency.TODAY
            day.isAfter(today.minusWeeks(1)) -> Recency.THIS_WEEK
            else -> Recency.OLDER
        }
    }
}

/** Usage of every site (unused ones too, with a zero count) in [injections]. */
fun usageBySite(injections: List<Injection>): Map<Site, SiteUsage> {
    val bySite = injections.groupBy { it.site }
    return Site.ALL.associateWith { site ->
        val list = bySite[site].orEmpty()
        SiteUsage(site, list.size, list.maxOfOrNull { it.at })
    }
}

/** A correction to an injection already recorded: [before] is deleted ([after] null) or replaced by [after]. */
data class HistoryChange(val before: Injection, val after: Injection?)

/**
 * The zone cursors to set after [change] is applied to [history] (every injection before the
 * change, [HistoryChange.before] included). Only a zone whose latest injection changes is
 * returned: its next site then follows its new latest injection, or, if it has none left, goes back
 * to the deleted site, as Undo does. Any other zone keeps its cursor, so a next site chosen by hand
 * survives corrections to older injections.
 */
fun cursorsAfterChange(history: List<Injection>, change: HistoryChange): Map<Zone, Int> {
    val updated = history.filter { it.id != change.before.id } + listOfNotNull(change.after)
    val zones = setOfNotNull(change.before.site.zone, change.after?.site?.zone)
    return zones.mapNotNull { zone ->
        val latestBefore = history.latestIn(zone)
        val latestAfter = updated.latestIn(zone)
        val same = latestBefore?.id == latestAfter?.id && latestBefore?.site == latestAfter?.site
        if (same) return@mapNotNull null
        val cursor = when {
            latestAfter != null -> Rotation.cursorAfter(latestAfter.site)
            change.before.site.zone == zone -> Rotation.indexOf(change.before.site)
            else -> return@mapNotNull null
        }
        zone to cursor
    }.toMap()
}

/** The most recent injection in [zone]; on equal times, the one recorded last. */
private fun List<Injection>.latestIn(zone: Zone): Injection? =
    filter { it.site.zone == zone }.maxWithOrNull(compareBy<Injection> { it.at }.thenBy { it.id })
