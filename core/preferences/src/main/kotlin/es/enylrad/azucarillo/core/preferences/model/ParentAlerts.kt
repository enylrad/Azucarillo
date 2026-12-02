package es.enylrad.azucarillo.core.preferences.model

/**
 * A parent's phone warns when a meal goes by with no injection recorded on the child's phone:
 * [marginMinutes] after the meal's time, while [on].
 */
data class ParentAlerts(
    val on: Boolean = true,
    val marginMinutes: Int = DEFAULT_MARGIN,
) {
    companion object {
        /** The margins to choose from; anything else read from storage falls back to the default. */
        val MARGINS = listOf(30, 60, 90)
        const val DEFAULT_MARGIN = 60

        fun marginFromStored(value: Int?): Int = value?.takeIf { it in MARGINS } ?: DEFAULT_MARGIN
    }
}
