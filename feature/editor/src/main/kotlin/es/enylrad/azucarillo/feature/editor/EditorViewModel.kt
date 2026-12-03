package es.enylrad.azucarillo.feature.editor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import es.enylrad.azucarillo.core.rotation.data.RotationRepository
import es.enylrad.azucarillo.core.rotation.model.Injection
import es.enylrad.azucarillo.core.rotation.model.Meal
import es.enylrad.azucarillo.core.rotation.model.Site
import es.enylrad.azucarillo.core.rotation.model.Zone
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import javax.inject.Inject

internal data class EditorUiState(
    val loading: Boolean = true,
    /** The injection as recorded, to show its day and to describe it before deleting. */
    val original: Injection? = null,
    val today: LocalDate = LocalDate.MIN,
    val zone: Zone = Zone.ABDOMEN,
    /** Null while the zone was changed and no point of the new zone has been picked yet. */
    val site: Site? = null,
    val meal: Meal = Meal.BREAKFAST,
    val time: LocalTime = LocalTime.MIDNIGHT,
    val confirmDelete: Boolean = false,
    /** Saved, deleted or gone: the editor should close. */
    val finished: Boolean = false,
) {
    val canSave: Boolean get() = site != null && !loading
}

@HiltViewModel
internal class EditorViewModel @Inject constructor(
    private val repository: RotationRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(EditorUiState())
    val state: StateFlow<EditorUiState> = _state.asStateFlow()

    private var loadedId: Long? = null

    fun load(id: Long) {
        if (loadedId == id) return
        loadedId = id
        _state.value = EditorUiState()
        viewModelScope.launch {
            val injection = repository.injection(id)
            _state.value = if (injection == null) {
                EditorUiState(loading = false, finished = true)
            } else {
                EditorUiState(
                    loading = false,
                    original = injection,
                    today = repository.today(),
                    zone = injection.site.zone,
                    site = injection.site,
                    meal = injection.meal,
                    time = injection.at.toLocalTime(),
                )
            }
        }
    }

    /** The editor closed: forget it, so opening it again reads the injection afresh. */
    fun onClosed() {
        loadedId = null
        _state.value = EditorUiState()
    }

    fun onZoneSelected(zone: Zone) = _state.update {
        if (zone == it.zone) {
            it
        } else {
            // Keep the recorded site only if it belongs to the new zone.
            it.copy(zone = zone, site = it.original?.site?.takeIf { site -> site.zone == zone })
        }
    }

    fun onSiteSelected(site: Site) = _state.update { it.copy(zone = site.zone, site = site) }

    fun onMealSelected(meal: Meal) = _state.update { it.copy(meal = meal) }

    fun onTimeChanged(time: LocalTime) = _state.update { it.copy(time = time) }

    fun onSave() {
        val current = _state.value
        val id = loadedId ?: return
        val site = current.site ?: return
        viewModelScope.launch {
            repository.updateInjection(id, current.meal, site, current.time)
            _state.update { it.copy(finished = true) }
        }
    }

    fun onDeleteRequested() = _state.update { it.copy(confirmDelete = true) }

    fun onDeleteDismissed() = _state.update { it.copy(confirmDelete = false) }

    fun onDeleteConfirmed() {
        val id = loadedId ?: return
        viewModelScope.launch {
            repository.deleteInjection(id)
            _state.update { it.copy(confirmDelete = false, finished = true) }
        }
    }
}
