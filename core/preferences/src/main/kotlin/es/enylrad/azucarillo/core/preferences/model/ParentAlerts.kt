package es.enylrad.azucarillo.core.preferences.model

import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes

/**
 * A parent's phone warns when a meal goes by with no injection recorded on the child's phone:
 * [margin] after the meal's time, while [on].
 */
data class ParentAlerts(
    val on: Boolean = DEFAULT_ON,
    val margin: Duration = DEFAULT_MARGIN,
) {
    companion object {
        /** A parent who links a phone wants to hear about missed meals, until they turn it off. */
        const val DEFAULT_ON = true

        /** The margins to choose from; anything else read from storage falls back to the default. */
        val MARGINS = listOf(30.minutes, 60.minutes, 90.minutes)
        val DEFAULT_MARGIN = 60.minutes

        /** The margin stored as whole [minutes]. */
        fun marginFromStored(minutes: Int?): Duration = minutes?.minutes?.takeIf { it in MARGINS } ?: DEFAULT_MARGIN

        /** What [marginFromStored] reads back: whole minutes, a known margin or the default. */
        fun marginToStored(margin: Duration): Int =
            (margin.takeIf { it in MARGINS } ?: DEFAULT_MARGIN).inWholeMinutes.toInt()
    }
}
