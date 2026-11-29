package es.enylrad.azucarillo.core.common

/**
 * Build information of the running app. Provided by :app from its BuildConfig, so library modules
 * can read the version without depending on the application module.
 */
data class AppInfo(
    val versionName: String,
    val versionCode: Int,
)
