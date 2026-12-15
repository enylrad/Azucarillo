package es.enylrad.azucarillo.core.rotation.model

import java.time.LocalDate
import java.time.LocalDateTime

/** One recorded use of a [point] of a [Round]. */
interface PointUse<out P> {
    val id: Long
    val at: LocalDateTime
    val point: P

    val day: LocalDate get() = at.toLocalDate()
}

/** The most recent use; on equal times, the one recorded last. */
internal fun <P> List<PointUse<P>>.latest(): PointUse<P>? =
    maxWithOrNull(compareBy<PointUse<P>> { it.at }.thenBy { it.id })

/** How recently a point was used, for the colors of the control map. */
enum class Recency { TODAY, THIS_WEEK, OLDER, NEVER }

/** How often and how recently one point was used. */
data class PointUsage(val count: Int, val last: LocalDateTime?) {
    fun recency(today: LocalDate): Recency {
        val day = last?.toLocalDate() ?: return Recency.NEVER
        return when {
            !day.isBefore(today) -> Recency.TODAY
            day.isAfter(today.minusWeeks(1)) -> Recency.THIS_WEEK
            else -> Recency.OLDER
        }
    }
}

/** Usage of every one of [points] (unused ones too, with a zero count) in [uses]. */
internal fun <P> usageOf(points: List<P>, uses: List<PointUse<P>>): Map<P, PointUsage> {
    val byPoint = uses.groupBy { it.point }
    return points.associateWith { point ->
        val list = byPoint[point].orEmpty()
        PointUsage(list.size, list.maxOfOrNull { it.at })
    }
}
