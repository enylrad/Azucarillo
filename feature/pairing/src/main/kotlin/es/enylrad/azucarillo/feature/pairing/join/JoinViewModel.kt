package es.enylrad.azucarillo.feature.pairing.join

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import es.enylrad.azucarillo.core.sync.data.SyncError
import es.enylrad.azucarillo.core.sync.data.SyncException
import es.enylrad.azucarillo.core.sync.data.SyncRepository
import es.enylrad.azucarillo.core.sync.model.PairingCode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Why pairing didn't work, as shown under the button. */
internal enum class JoinProblem { NotACode, InvalidCode, Offline, NewerVersion, ScanFailed, Failed }

internal data class JoinUiState(
    val name: String = "",
    /** Debug builds only: a code typed or pasted instead of scanned, for testing on emulators. */
    val typedCode: String = "",
    val busy: Boolean = false,
    val problem: JoinProblem? = null,
)

@HiltViewModel
internal class JoinViewModel @Inject constructor(private val sync: SyncRepository) : ViewModel() {

    private val _state = MutableStateFlow(JoinUiState())
    val state: StateFlow<JoinUiState> = _state.asStateFlow()

    fun onNameChange(name: String) = _state.update { it.copy(name = name.take(NAME_MAX)) }

    fun onTypedCodeChange(code: String) = _state.update { it.copy(typedCode = code) }

    fun onScanFailed() = _state.update { it.copy(problem = JoinProblem.ScanFailed) }

    /** A code from the scanner (or typed): joins the family; the app opens by itself once it worked. */
    fun onCode(text: String) {
        if (_state.value.busy) return
        val code = PairingCode.parse(text)
        if (code == null) {
            _state.update { it.copy(problem = JoinProblem.NotACode) }
            return
        }
        _state.update { it.copy(busy = true, problem = null) }
        viewModelScope.launch {
            val problem = try {
                sync.join(code, _state.value.name)
                null
            } catch (e: SyncException) {
                when (e.error) {
                    SyncError.InvalidCode, SyncError.Revoked, SyncError.Unreadable -> JoinProblem.InvalidCode
                    SyncError.Offline -> JoinProblem.Offline
                    SyncError.NewerVersion -> JoinProblem.NewerVersion
                    SyncError.Failed -> JoinProblem.Failed
                }
            }
            _state.update { it.copy(busy = false, problem = problem) }
        }
    }

    private companion object {
        const val NAME_MAX = 40
    }
}
