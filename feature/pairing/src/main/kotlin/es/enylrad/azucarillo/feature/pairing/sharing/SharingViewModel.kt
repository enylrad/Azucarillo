package es.enylrad.azucarillo.feature.pairing.sharing

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import es.enylrad.azucarillo.core.sync.data.SyncException
import es.enylrad.azucarillo.core.sync.data.SyncRepository
import es.enylrad.azucarillo.core.sync.data.SyncStatus
import es.enylrad.azucarillo.core.ui.flow.WhileUiSubscribed
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** A step that asks first, because the parents' phones stop seeing the data. */
internal enum class SharingConfirm { NewCode, Stop, Unlink }

internal data class SharingUiState(
    val status: SyncStatus = SyncStatus.Unavailable,
    /** The QR is hidden until asked for, so it isn't on screen whenever Settings is open. */
    val showCode: Boolean = false,
    val busy: Boolean = false,
    /** Turning sharing on didn't work (usually no connection). */
    val startFailed: Boolean = false,
    val confirm: SharingConfirm? = null,
)

@HiltViewModel
internal class SharingViewModel @Inject constructor(private val sync: SyncRepository) : ViewModel() {

    private val local = MutableStateFlow(SharingUiState())

    val state: StateFlow<SharingUiState> = combine(local, sync.status) { local, status -> local.copy(status = status) }
        .stateIn(viewModelScope, WhileUiSubscribed, SharingUiState())

    fun onStart() = whileBusy(showCodeAfter = true) { sync.startSharing() }

    fun onToggleCode() = local.update { it.copy(showCode = !it.showCode) }

    fun onAsk(confirm: SharingConfirm) = local.update { it.copy(confirm = confirm) }

    fun onDismiss() = local.update { it.copy(confirm = null) }

    fun onConfirm() {
        val confirm = local.value.confirm ?: return
        local.update { it.copy(confirm = null) }
        when (confirm) {
            SharingConfirm.NewCode -> whileBusy(showCodeAfter = true) { sync.newCode() }
            SharingConfirm.Stop, SharingConfirm.Unlink -> whileBusy(showCodeAfter = false) { sync.stop() }
        }
    }

    private fun whileBusy(showCodeAfter: Boolean, block: suspend () -> Unit) {
        if (local.value.busy) return
        local.update { it.copy(busy = true, startFailed = false) }
        viewModelScope.launch {
            val ok = try {
                block()
                true
            } catch (_: SyncException) {
                false
            }
            local.update { it.copy(busy = false, startFailed = !ok, showCode = ok && showCodeAfter) }
        }
    }
}
