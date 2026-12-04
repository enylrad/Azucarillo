package es.enylrad.azucarillo.feature.sites

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import es.enylrad.azucarillo.core.rotation.data.RotationRepository
import es.enylrad.azucarillo.core.rotation.model.Site
import es.enylrad.azucarillo.core.rotation.model.Zone
import es.enylrad.azucarillo.core.ui.flow.WhileUiSubscribed
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** What a tap on a point does. */
internal enum class SitesMode {
    /** Turns the point on or off. */
    Toggle,

    /** Makes it the next point of its zone. */
    ChooseNext,
}

internal data class SitesUiState(
    val loading: Boolean = true,
    val zone: Zone = Zone.ABDOMEN,
    val mode: SitesMode = SitesMode.Toggle,
    val disabled: Set<Site> = emptySet(),
    val next: Site? = null,
    val confirmReset: Boolean = false,
) {
    val enabledCount: Int get() = Site.all(zone).count { it !in disabled }
}

@HiltViewModel
internal class SitesViewModel @Inject constructor(
    private val repository: RotationRepository,
) : ViewModel() {

    private data class Local(
        val zone: Zone? = null,
        val mode: SitesMode = SitesMode.Toggle,
        val confirmReset: Boolean = false,
    )

    private val local = MutableStateFlow(Local())

    val state: StateFlow<SitesUiState> = combine(repository.state, local) { rotation, local ->
        // Opens on the zone chosen on the home screen.
        val zone = local.zone ?: rotation.selectedZone
        SitesUiState(
            loading = false,
            zone = zone,
            mode = local.mode,
            disabled = rotation.disabled,
            next = rotation.nextSite(zone),
            confirmReset = local.confirmReset,
        )
    }.stateIn(viewModelScope, WhileUiSubscribed, SitesUiState())

    fun onZoneSelected(zone: Zone) = local.update { it.copy(zone = zone) }

    fun onModeSelected(mode: SitesMode) = local.update { it.copy(mode = mode) }

    fun onSiteClick(site: Site) {
        val current = state.value
        viewModelScope.launch {
            when (current.mode) {
                SitesMode.Toggle -> repository.setSiteEnabled(site, enabled = site in current.disabled)
                SitesMode.ChooseNext -> if (site !in current.disabled) repository.setNext(site)
            }
        }
    }

    fun onEnableAll() {
        val current = state.value
        viewModelScope.launch {
            Site.all(current.zone).filter { it in current.disabled }.forEach { repository.setSiteEnabled(it, true) }
        }
    }

    fun onResetRequested() = local.update { it.copy(confirmReset = true) }

    fun onResetDismissed() = local.update { it.copy(confirmReset = false) }

    fun onResetConfirmed() {
        val zone = state.value.zone
        local.update { it.copy(confirmReset = false) }
        viewModelScope.launch { repository.resetRotation(zone) }
    }
}
