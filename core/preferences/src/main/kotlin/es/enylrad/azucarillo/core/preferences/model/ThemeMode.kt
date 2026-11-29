package es.enylrad.azucarillo.core.preferences.model

/** How the user wants the light or dark theme chosen. */
enum class ThemeMode {
    /** Follow the system's dark theme setting. The default. */
    System,
    Light,
    Dark,
    ;

    companion object {
        /** Reads a stored name; unknown or missing values fall back to [System]. */
        fun fromStored(name: String?): ThemeMode = entries.firstOrNull { it.name == name } ?: System
    }
}
