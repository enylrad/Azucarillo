package es.enylrad.azucarillo.feature.update.settings

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import es.enylrad.azucarillo.core.update.AppUpdates
import es.enylrad.azucarillo.core.update.model.UpdateState
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

internal sealed interface UpdateSettingsEvent {
    data object CheckForUpdate : UpdateSettingsEvent
    data object ShowUpdate : UpdateSettingsEvent
}

@HiltViewModel
internal class UpdateSettingsViewModel @Inject constructor(private val updates: AppUpdates) : ViewModel() {

    val state: StateFlow<UpdateState> = updates.state

    fun onEvent(event: UpdateSettingsEvent) {
        when (event) {
            UpdateSettingsEvent.CheckForUpdate -> updates.check(manual = true)
            UpdateSettingsEvent.ShowUpdate -> updates.showDialog()
        }
    }
}
