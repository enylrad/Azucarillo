package es.enylrad.azucarillo.feature.update.common

import es.enylrad.azucarillo.core.update.model.AppRelease

/**
 * A made-up release for the updater's previews. Its notes are English only, the section every language falls back
 * to, since Spanish and Valencian text belongs in string resources. Nothing downloads it.
 */
internal val previewRelease = AppRelease(
    version = "1.1.0",
    body = """
        ## EN
        - **Home**: the next point pulses so it's easier to spot.
    """.trimIndent(),
    apkUrl = "https://example.com/app-release.apk",
    apkSize = 0,
)
