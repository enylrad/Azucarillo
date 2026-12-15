package es.enylrad.azucarillo.feature.fingers.setup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import es.enylrad.azucarillo.core.rotation.data.FingerRepository
import es.enylrad.azucarillo.core.rotation.model.Fingertip
import es.enylrad.azucarillo.core.ui.flow.WhileUiSubscribed
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** What a tap on a finger does. */
internal enum class FingerSetupMode {
    /** Turns the finger on or off. */
    Toggle,

    /** Makes it the next one. */
    ChooseNext,
}

internal data class FingerSetupUiState(
    val loading: Boolean = true,
    val mode: FingerSetupMode = FingerSetupMode.Toggle,
    val disabled: Set<Fingertip> = emptySet(),
    val next: Fingertip? = null,
    val confirmReset: Boolean = false,
) {
    val enabledCount: Int get() = Fingertip.ALL.size - disabled.size
}

@HiltViewModel
internal class FingerSetupViewModel @Inject constructor(
    private val repository: FingerRepository,
) : ViewModel() {

    private data class Local(val mode: FingerSetupMode = FingerSetupMode.Toggle, val confirmReset: Boolean = false)

    private val local = MutableStateFlow(Local())

    val state: StateFlow<FingerSetupUiState> = combine(repository.state, local) { fingers, local ->
        FingerSetupUiState(
            loading = false,
            mode = local.mode,
            disabled = fingers.disabled,
            next = fingers.next,
            confirmReset = local.confirmReset,
        )
    }.stateIn(viewModelScope, WhileUiSubscribed, FingerSetupUiState())

    fun onModeSelected(mode: FingerSetupMode) = local.update { it.copy(mode = mode) }

    fun onFingertipClick(fingertip: Fingertip) {
        val current = state.value
        val isOff = fingertip in current.disabled
        viewModelScope.launch {
            when (current.mode) {
                FingerSetupMode.Toggle -> repository.setFingertipEnabled(fingertip, enabled = isOff)
                FingerSetupMode.ChooseNext -> if (!isOff) repository.setNext(fingertip)
            }
        }
    }

    fun onEnableAll() {
        val disabled = state.value.disabled
        viewModelScope.launch { disabled.forEach { repository.setFingertipEnabled(it, enabled = true) } }
    }

    fun onResetRequested() = local.update { it.copy(confirmReset = true) }

    fun onResetDismissed() = local.update { it.copy(confirmReset = false) }

    fun onResetConfirmed() {
        onResetDismissed()
        viewModelScope.launch { repository.resetRotation() }
    }
}
