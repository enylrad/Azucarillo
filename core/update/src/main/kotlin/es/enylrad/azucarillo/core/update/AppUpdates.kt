package es.enylrad.azucarillo.core.update

import es.enylrad.azucarillo.core.common.AppInfo
import es.enylrad.azucarillo.core.common.version.isNewer
import es.enylrad.azucarillo.core.update.data.UpdatePlatform
import es.enylrad.azucarillo.core.update.data.UpdaterStore
import es.enylrad.azucarillo.core.update.model.AppRelease
import es.enylrad.azucarillo.core.update.model.UPDATE_CHECK_INTERVAL
import es.enylrad.azucarillo.core.update.model.UpdateError
import es.enylrad.azucarillo.core.update.model.UpdateException
import es.enylrad.azucarillo.core.update.model.UpdateState
import es.enylrad.azucarillo.core.update.model.isBusy
import es.enylrad.azucarillo.core.update.model.parseLatestRelease
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Duration
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.toKotlinDuration

/**
 * Entry point of the in-app updater: checks for a newer release, downloads and installs it.
 * A singleton that owns its own scope, so leaving a screen never cancels a download in progress.
 */
@Singleton
class AppUpdates @Inject constructor(
    private val store: UpdaterStore,
    private val platform: UpdatePlatform,
    appInfo: AppInfo,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    // Serialises checks and installs, so an automatic check and a tap never overlap.
    private val mutex = Mutex()

    private val _state = MutableStateFlow<UpdateState>(UpdateState.Idle)
    val state: StateFlow<UpdateState> = _state.asStateFlow()

    private val _dialogVisible = MutableStateFlow(false)

    /** Whether the update dialog should be shown; a check that finds a new version raises it. */
    val dialogVisible: StateFlow<Boolean> = _dialogVisible.asStateFlow()

    val currentVersion: String = appInfo.versionName

    /**
     * A [manual] check (from Settings) always runs and reports errors. The automatic one, on app
     * start, runs at most every [UPDATE_CHECK_INTERVAL], stays silent without a token and
     * doesn't prompt again for a version the user postponed.
     */
    fun check(manual: Boolean) {
        if (_state.value.isBusy) return
        scope.launch {
            mutex.withLock {
                if (_state.value.isBusy) return@launch
                val token = store.getToken()
                if (token == null) {
                    if (manual) _state.value = UpdateState.Failed(UpdateError.NO_TOKEN)
                    return@launch
                }
                val now = Instant.now()
                val checkedAt = store.getCheckedAt()
                val sinceLastCheck = checkedAt?.let { Duration.between(it, now).toKotlinDuration() }
                if (!manual && sinceLastCheck != null && sinceLastCheck < UPDATE_CHECK_INTERVAL) return@launch
                _state.value = UpdateState.Checking
                platform.clearDownloads()
                val next = try {
                    val release = parseLatestRelease(platform.fetchLatest(token))
                        ?: throw UpdateException(UpdateError.NOT_FOUND)
                    store.setCheckedAt(now)
                    if (isNewer(release.version, currentVersion)) {
                        UpdateState.Available(release)
                    } else {
                        UpdateState.UpToDate
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    UpdateState.Failed((e as? UpdateException)?.error ?: UpdateError.NETWORK)
                }
                _state.value = next
                if (next is UpdateState.Available && (manual || store.getDismissed() != next.release.version)) {
                    _dialogVisible.value = true
                }
            }
        }
    }

    fun showDialog() {
        _dialogVisible.value = true
    }

    /** Hides the dialog while a download or install keeps going. */
    fun hideDialog() {
        _dialogVisible.value = false
    }

    /** "Later": hides the dialog and keeps automatic checks from prompting for this version. */
    fun postpone() {
        releaseInHand()?.let { release -> scope.launch { store.setDismissed(release.version) } }
        _dialogVisible.value = false
    }

    /** Downloads and installs the release found by the last check. */
    fun update() {
        if (_state.value.isBusy) return
        val release = releaseInHand() ?: return
        _state.value = UpdateState.Downloading(release, 0f)
        scope.launch {
            mutex.withLock {
                try {
                    val token = store.getToken() ?: throw UpdateException(UpdateError.NO_TOKEN)
                    val path = platform.download(release, token) { _state.value = UpdateState.Downloading(release, it) }
                    _state.value = UpdateState.Installing(release)
                    val started = platform.install(path) { error ->
                        _state.value = when (error) {
                            null -> UpdateState.Installing(release)
                            UpdateError.CANCELLED -> UpdateState.Available(release)
                            else -> UpdateState.Failed(error, release)
                        }
                    }
                    if (!started) _state.value = UpdateState.Failed(UpdateError.PERMISSION, release)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    _state.value = UpdateState.Failed((e as? UpdateException)?.error ?: UpdateError.DOWNLOAD, release)
                }
            }
        }
    }

    private fun releaseInHand(): AppRelease? = when (val state = _state.value) {
        is UpdateState.Available -> state.release
        is UpdateState.Failed -> state.release
        else -> null
    }
}
