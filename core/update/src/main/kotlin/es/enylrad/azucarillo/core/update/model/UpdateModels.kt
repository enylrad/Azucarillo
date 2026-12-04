package es.enylrad.azucarillo.core.update.model

import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours

/**
 * Updates are distributed without Google Play: each version is a GitHub Release of the public
 * repository with its signed APK (see scripts/publish-release.ps1), read without any credentials.
 */
const val UPDATE_REPOSITORY = "enylrad/Azucarillo"

/** GitHub's API endpoint for the newest published release of [UPDATE_REPOSITORY]. */
internal const val LATEST_RELEASE_URL = "https://api.github.com/repos/$UPDATE_REPOSITORY/releases/latest"

/** How the release's APK asset, and the copy downloaded from it, end. */
internal const val APK_EXTENSION = ".apk"

/** Minimum time between automatic checks; a manual check from Settings always runs. */
val UPDATE_CHECK_INTERVAL: Duration = 6.hours

/** The newest published release: its version, its notes and where its APK lives. */
data class AppRelease(
    val version: String,
    val body: String,
    val apkUrl: String,
    val apkSize: Long,
)

enum class UpdateError {
    /** GitHub turned the request away for now: too many requests from this network. */
    RATE_LIMITED,

    /** No release with an APK has been published. */
    NOT_FOUND,
    NETWORK,
    DOWNLOAD,

    /** The app may not install packages yet; the system page to allow it has been opened. */
    PERMISSION,

    /** The system refused to install over this build: different signing key or older version. */
    SIGNATURE,
    INSTALL,

    /** The user declined the system install prompt. */
    CANCELLED,
}

class UpdateException(val error: UpdateError, cause: Throwable? = null) : Exception(error.name, cause)

sealed interface UpdateState {
    data object Idle : UpdateState
    data object Checking : UpdateState
    data object UpToDate : UpdateState
    data class Available(val release: AppRelease) : UpdateState
    data class Downloading(val release: AppRelease, val progress: Float) : UpdateState

    /** Handed to the system installer; on success the process is replaced by the new version. */
    data class Installing(val release: AppRelease) : UpdateState
    data class Failed(val error: UpdateError, val release: AppRelease? = null) : UpdateState
}

/** The release the current state refers to, if any. */
val UpdateState.release: AppRelease?
    get() = when (this) {
        is UpdateState.Available -> release
        is UpdateState.Downloading -> release
        is UpdateState.Installing -> release
        is UpdateState.Failed -> release
        UpdateState.Idle, UpdateState.Checking, UpdateState.UpToDate -> null
    }

/** Whether a check, download or install is running, so no other may start. */
val UpdateState.isBusy: Boolean
    get() = this is UpdateState.Checking || this is UpdateState.Downloading || this is UpdateState.Installing
