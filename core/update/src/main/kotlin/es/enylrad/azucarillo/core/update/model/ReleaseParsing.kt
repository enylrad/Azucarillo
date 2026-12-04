package es.enylrad.azucarillo.core.update.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
private data class GitHubRelease(
    @SerialName("tag_name") val tagName: String,
    val body: String? = null,
    val draft: Boolean = false,
    val assets: List<GitHubAsset> = emptyList(),
)

@Serializable
private data class GitHubAsset(val name: String, val url: String, val size: Long)

private val githubJson = Json { ignoreUnknownKeys = true }

private val sectionHeader = Regex("""^##\s*(\w+)\s*$""")

/** A file attached to a GitHub release; [url] is the API URL that serves its bytes. */
data class ReleaseAsset(val name: String, val url: String, val size: Long)

/** Every asset of a release response, or an empty list for a draft. */
fun parseReleaseAssets(json: String): List<ReleaseAsset> {
    val release = githubJson.decodeFromString<GitHubRelease>(json)
    if (release.draft) return emptyList()
    return release.assets.map { ReleaseAsset(it.name, it.url, it.size) }
}

/**
 * GitHub's "latest release" response reduced to what the updater needs. Returns null when the
 * release carries no APK (for instance while its assets are still uploading).
 */
fun parseLatestRelease(json: String): AppRelease? {
    val release = githubJson.decodeFromString<GitHubRelease>(json)
    if (release.draft) return null
    val apk = release.assets.firstOrNull { it.name.endsWith(APK_EXTENSION) } ?: return null
    return AppRelease(
        version = release.tagName.removePrefix(TAG_PREFIX),
        body = release.body.orEmpty(),
        apkUrl = apk.url,
        apkSize = apk.size,
    )
}

/**
 * The part of a release's notes written in [language] ("en", "es", "ca"). Release notes hold one
 * section per language, `## EN`, `## ES` and `## CA` (see release-notes/); without the requested
 * section, the English one, and without sections at all, the whole body.
 */
fun releaseNotes(body: String, language: String): String {
    val sections = mutableMapOf<String, StringBuilder>()
    var current: StringBuilder? = null
    for (line in body.lines()) {
        val header = sectionHeader.matchEntire(line.trim())
        if (header != null) {
            current = StringBuilder().also { sections[header.groupValues[1].lowercase()] = it }
        } else {
            current?.appendLine(line)
        }
    }
    fun section(key: String) = sections[key]?.toString()?.trim()?.ifEmpty { null }
    return section(language.lowercase()) ?: section(FALLBACK_LANGUAGE) ?: body.trim()
}

/** Releases are tagged `v<versionName>` (see the release steps in CLAUDE.md); the version is the rest. */
private const val TAG_PREFIX = "v"

/** The app's default language (`res/values`), used for notes without a section in the user's one. */
private const val FALLBACK_LANGUAGE = "en"
