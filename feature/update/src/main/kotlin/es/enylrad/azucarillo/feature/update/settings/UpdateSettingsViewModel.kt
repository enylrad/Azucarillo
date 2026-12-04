package es.enylrad.azucarillo.feature.update.settings

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import es.enylrad.azucarillo.core.update.AppUpdates
import es.enylrad.azucarillo.core.update.data.UpdaterStore
import es.enylrad.azucarillo.core.update.model.UpdateState
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

internal sealed interface UpdateSettingsEvent {
    data class TokenChanged(val token: String) : UpdateSettingsEvent
    data object CheckForUpdate : UpdateSettingsEvent
    data object ShowUpdate : UpdateSettingsEvent
}

@HiltViewModel
internal class UpdateSettingsViewModel @Inject constructor(
    private val store: UpdaterStore,
    private val updates: AppUpdates,
) : ViewModel() {

    val state: StateFlow<UpdateState> = updates.state

    /**
     * The token as typed. Held as Compose state, not a Flow from DataStore, so the text field
     * updates synchronously: an asynchronous round trip drops or reorders keystrokes.
     */
    var token by mutableStateOf("")
        private set
    private var edited = false

    init {
        viewModelScope.launch {
            val saved = store.getToken().orEmpty()
            // Don't overwrite what the user started typing before the stored value arrived.
            if (!edited) token = saved
        }
    }

    fun onEvent(event: UpdateSettingsEvent) {
        when (event) {
            is UpdateSettingsEvent.TokenChanged -> {
                edited = true
                token = event.token
                viewModelScope.launch { store.setToken(event.token) }
            }

            UpdateSettingsEvent.CheckForUpdate -> viewModelScope.launch {
                // Save the latest keystroke first so the check uses the token as typed.
                store.setToken(token)
                updates.check(manual = true)
            }

            UpdateSettingsEvent.ShowUpdate -> updates.showDialog()
        }
    }
}
