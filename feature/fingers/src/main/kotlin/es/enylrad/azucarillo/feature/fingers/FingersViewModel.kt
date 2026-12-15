package es.enylrad.azucarillo.feature.fingers

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import es.enylrad.azucarillo.core.rotation.data.FingerRepository
import es.enylrad.azucarillo.core.rotation.model.Fingertip
import es.enylrad.azucarillo.core.rotation.model.MeasurementReceipt
import es.enylrad.azucarillo.core.sync.data.SyncRepository
import es.enylrad.azucarillo.core.ui.flow.WhileUiSubscribed
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

internal data class FingersUiState(
    val loading: Boolean = true,
    /** The fingertip that goes next; null when every one is turned off. */
    val next: Fingertip? = null,
    val disabled: Set<Fingertip> = emptySet(),
    /** The check just marked, while it can still be undone. */
    val justMarked: MeasurementReceipt? = null,
    /** Changes on every marked check, to fire the celebration. */
    val celebration: Int = 0,
    /** A parent's phone: the child's fingers, to look at but not to change. */
    val readOnly: Boolean = false,
)

@HiltViewModel
internal class FingersViewModel @Inject constructor(
    private val repository: FingerRepository,
    sync: SyncRepository,
) : ViewModel() {

    private data class Local(val justMarked: MeasurementReceipt? = null, val celebration: Int = 0)

    private val local = MutableStateFlow(Local())

    val state: StateFlow<FingersUiState> = combine(repository.state, local, sync.parentMode) { fingers, local, parent ->
        FingersUiState(
            loading = false,
            next = fingers.next,
            disabled = fingers.disabled,
            justMarked = local.justMarked,
            celebration = local.celebration,
            readOnly = parent,
        )
    }.stateIn(viewModelScope, WhileUiSubscribed, FingersUiState())

    fun onMeasured() {
        if (state.value.readOnly) return
        viewModelScope.launch {
            val receipt = repository.markMeasured() ?: return@launch
            local.update { Local(justMarked = receipt, celebration = it.celebration + 1) }
        }
    }

    fun onUndo() {
        val receipt = local.value.justMarked ?: return
        onToastDismissed()
        viewModelScope.launch { repository.undo(receipt) }
    }

    fun onToastDismissed() = local.update { it.copy(justMarked = null) }
}
