package es.enylrad.azucarillo.core.preferences.model

/**
 * A parent's phone warns when a meal goes by with no injection recorded on the child's phone:
 * [marginMinutes] after the meal's time, while [on].
 */
data class ParentAlerts(
    val on: Boolean = DEFAULT_ON,
    val marginMinutes: Int = DEFAULT_MARGIN,
) {
    companion object {
        /** A parent who links a phone wants to hear about missed meals, until they turn it off. */
        const val DEFAULT_ON = true

        /** The margins to choose from; anything else read from storage falls back to the default. */
        val MARGINS = listOf(30, 60, 90)
        const val DEFAULT_MARGIN = 60

        fun marginFromStored(value: Int?): Int = value?.takeIf { it in MARGINS } ?: DEFAULT_MARGIN
    }
}
