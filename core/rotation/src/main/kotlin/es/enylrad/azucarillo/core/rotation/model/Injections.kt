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
            day.isAfter(today.minusDays(7)) -> Recency.THIS_WEEK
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
