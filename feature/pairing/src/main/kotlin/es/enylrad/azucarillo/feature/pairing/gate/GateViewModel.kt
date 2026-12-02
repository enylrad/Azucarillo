package es.enylrad.azucarillo.feature.pairing.gate

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import es.enylrad.azucarillo.core.preferences.data.UserPreferences
import es.enylrad.azucarillo.core.preferences.model.AppRole
import es.enylrad.azucarillo.core.rotation.data.RotationRepository
import es.enylrad.azucarillo.core.sync.data.Family
import es.enylrad.azucarillo.core.sync.data.SyncRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

internal sealed interface Gate {
    data object Loading : Gate
    data object Welcome : Gate
    data object Join : Gate
    data class App(val parent: Boolean) : Gate

    companion object {
        fun of(resolved: Boolean, role: AppRole?, family: Family?): Gate = when {
            !resolved -> Loading
            role == null -> Welcome
            role == AppRole.Parent && family == null -> Join
            else -> App(parent = role == AppRole.Parent)
        }
    }
}

@HiltViewModel
internal class GateViewModel @Inject constructor(
    private val preferences: UserPreferences,
    private val sync: SyncRepository,
    private val rotation: RotationRepository,
) : ViewModel() {

    private val resolved = MutableStateFlow(false)

    val gate: StateFlow<Gate> = combine(resolved, preferences.role, sync.family, Gate::of)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Gate.Loading)

    init {
        viewModelScope.launch {
            // Phones that were in use before the parent mode existed are the child's: they never
            // see the welcome screen. So is every phone when this build can't share.
            if (preferences.role.first() == null && (!sync.available || rotation.snapshot().injections.isNotEmpty())) {
                preferences.setRole(AppRole.Child)
            }
            resolved.value = true
        }
    }

    fun onChild() = setRole(AppRole.Child)

    fun onParent() = setRole(AppRole.Parent)

    fun onBackToWelcome() = setRole(null)

    private fun setRole(role: AppRole?) {
        viewModelScope.launch { preferences.setRole(role) }
    }
}
