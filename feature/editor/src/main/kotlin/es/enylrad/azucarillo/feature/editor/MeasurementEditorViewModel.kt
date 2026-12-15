package es.enylrad.azucarillo.feature.editor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import es.enylrad.azucarillo.core.rotation.data.FingerRepository
import es.enylrad.azucarillo.core.rotation.model.Fingertip
import es.enylrad.azucarillo.core.rotation.model.Measurement
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalDate
import java.time.LocalTime
import javax.inject.Inject

internal data class MeasurementEditorUiState(
    /** The check as recorded, to show its day and to describe it before deleting; null until it loads. */
    val original: Measurement? = null,
    val today: LocalDate = LocalDate.MIN,
    val fingertip: Fingertip? = null,
    val time: LocalTime = LocalTime.MIDNIGHT,
    val confirmDelete: Boolean = false,
    /** Saved, deleted or gone: the editor should close. */
    val finished: Boolean = false,
)

@HiltViewModel
internal class MeasurementEditorViewModel @Inject constructor(
    private val repository: FingerRepository,
    private val clock: Clock,
) : ViewModel() {

    private val _state = MutableStateFlow(MeasurementEditorUiState())
    val state: StateFlow<MeasurementEditorUiState> = _state.asStateFlow()

    private var loadedId: Long? = null

    fun load(id: Long) {
        if (loadedId == id) return
        loadedId = id
        _state.value = MeasurementEditorUiState()
        viewModelScope.launch {
            val measurement = repository.measurement(id)
            _state.value = if (measurement == null) {
                MeasurementEditorUiState(finished = true)
            } else {
                MeasurementEditorUiState(
                    original = measurement,
                    today = LocalDate.now(clock),
                    fingertip = measurement.fingertip,
                    time = measurement.at.toLocalTime(),
                )
            }
        }
    }

    /** The editor closed: forget it, so opening it again reads the check afresh. */
    fun onClosed() {
        loadedId = null
        _state.value = MeasurementEditorUiState()
    }

    fun onFingertipSelected(fingertip: Fingertip) = _state.update { it.copy(fingertip = fingertip) }

    fun onTimeChanged(time: LocalTime) = _state.update { it.copy(time = time) }

    fun onSave() {
        val current = _state.value
        val id = loadedId ?: return
        val fingertip = current.fingertip ?: return
        viewModelScope.launch {
            repository.updateMeasurement(id, fingertip, current.time)
            _state.update { it.copy(finished = true) }
        }
    }

    fun onDeleteRequested() = _state.update { it.copy(confirmDelete = true) }

    fun onDeleteDismissed() = _state.update { it.copy(confirmDelete = false) }

    fun onDeleteConfirmed() {
        val id = loadedId ?: return
        viewModelScope.launch {
            repository.deleteMeasurement(id)
            _state.update { it.copy(confirmDelete = false, finished = true) }
        }
    }
}
