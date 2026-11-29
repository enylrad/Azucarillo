package es.enylrad.azucarillo.core.update.model

/**
 * Updates are distributed without Google Play: each version is a GitHub Release of the private
 * repository with its signed APK (see scripts/publish-release.ps1), read with a fine-grained,
 * read-only token the user enters in Settings.
 */
const val UPDATE_REPOSITORY = "enylrad/Azucarillo"

/** Minimum time between automatic checks; a manual check from Settings always runs. */
const val UPDATE_CHECK_INTERVAL_MILLIS = 6 * 60 * 60 * 1000L

/** The newest published release: its version, its notes and where its APK lives. */
data class AppRelease(
    val version: String,
    val body: String,
    val apkUrl: String,
    val apkSize: Long,
)

enum class UpdateError {
    NO_TOKEN,

    /** GitHub rejected the token: expired, revoked or mistyped. */
    BAD_TOKEN,

    /** No release with an APK, or the token can't see the repository. */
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
