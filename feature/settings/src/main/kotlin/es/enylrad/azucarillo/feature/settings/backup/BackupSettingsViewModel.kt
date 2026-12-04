package es.enylrad.azucarillo.feature.settings.backup

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import es.enylrad.azucarillo.core.backup.data.AutoBackup
import es.enylrad.azucarillo.core.backup.data.AutoBackupState
import es.enylrad.azucarillo.core.backup.data.BackupRepository
import es.enylrad.azucarillo.core.backup.model.Backup
import es.enylrad.azucarillo.core.backup.model.BackupError
import es.enylrad.azucarillo.core.backup.model.BackupException
import es.enylrad.azucarillo.core.backup.model.BackupFiles
import es.enylrad.azucarillo.core.ui.flow.WhileUiSubscribed
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

/** What the last export, import or folder change did, shown under the buttons. */
internal sealed interface BackupMessage {
    data object Exported : BackupMessage
    data class Restored(val count: Int) : BackupMessage
    data object ExportFailed : BackupMessage
    data class ImportFailed(val error: BackupError) : BackupMessage
    data object FolderFailed : BackupMessage
}

internal data class BackupUiState(
    val auto: AutoBackupState = AutoBackupState(),
    val busy: Boolean = false,
    val message: BackupMessage? = null,
    /** A backup read from a file, waiting for the user to confirm replacing everything with it. */
    val pending: Backup? = null,
)

@HiltViewModel
internal class BackupSettingsViewModel @Inject constructor(
    private val repository: BackupRepository,
    private val autoBackup: AutoBackup,
) : ViewModel() {

    private val local = MutableStateFlow(BackupUiState())

    val state: StateFlow<BackupUiState> = combine(local, autoBackup.state) { local, auto -> local.copy(auto = auto) }
        .stateIn(viewModelScope, WhileUiSubscribed, BackupUiState())

    /** The name the file picker suggests for an export. */
    fun exportName(): String = BackupFiles.dailyName(LocalDate.now())

    fun onExport(uri: Uri?) {
        uri ?: return
        whileBusy {
            runCatching { repository.export(uri) }
                .fold({ BackupMessage.Exported }, { BackupMessage.ExportFailed })
        }
    }

    fun onImportPicked(uri: Uri?) {
        uri ?: return
        local.update { it.copy(busy = true, message = null) }
        viewModelScope.launch {
            try {
                val backup = repository.read(uri)
                local.update { it.copy(busy = false, pending = backup) }
            } catch (e: BackupException) {
                local.update { it.copy(busy = false, message = BackupMessage.ImportFailed(e.error)) }
            }
        }
    }

    fun onImportConfirmed() {
        val backup = local.value.pending ?: return
        local.update { it.copy(pending = null) }
        whileBusy {
            runCatching { repository.restore(backup) }
                .fold(
                    { BackupMessage.Restored(backup.injections.size) },
                    { BackupMessage.ImportFailed(BackupError.Unreadable) },
                )
        }
    }

    fun onImportDismissed() = local.update { it.copy(pending = null) }

    fun onFolderPicked(uri: Uri?) {
        uri ?: return
        whileBusy {
            runCatching { autoBackup.enable(uri) }
                .fold({ ok -> if (ok) null else BackupMessage.FolderFailed }, { BackupMessage.FolderFailed })
        }
    }

    fun onAutoOff() {
        viewModelScope.launch { autoBackup.disable() }
    }

    private fun whileBusy(block: suspend () -> BackupMessage?) {
        local.update { it.copy(busy = true, message = null) }
        viewModelScope.launch {
            val message = block()
            local.update { it.copy(busy = false, message = message) }
        }
    }
}
