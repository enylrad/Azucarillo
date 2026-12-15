package es.enylrad.azucarillo.feature.settings.backup

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.core.net.toUri
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import es.enylrad.azucarillo.core.backup.data.AutoBackupState
import es.enylrad.azucarillo.core.backup.model.Backup
import es.enylrad.azucarillo.core.backup.model.BackupError
import es.enylrad.azucarillo.core.backup.model.BackupFiles
import es.enylrad.azucarillo.core.designsystem.component.AzButton
import es.enylrad.azucarillo.core.designsystem.component.AzButtonStyle
import es.enylrad.azucarillo.core.designsystem.component.AzCard
import es.enylrad.azucarillo.core.designsystem.component.AzDialog
import es.enylrad.azucarillo.core.designsystem.component.AzSwitchRow
import es.enylrad.azucarillo.core.designsystem.component.AzText
import es.enylrad.azucarillo.core.designsystem.component.SectionHeader
import es.enylrad.azucarillo.core.designsystem.motion.azCrossfade
import es.enylrad.azucarillo.core.designsystem.preview.AzPreviewColumn
import es.enylrad.azucarillo.core.designsystem.preview.AzPreviewScreen
import es.enylrad.azucarillo.core.designsystem.theme.AzAccent
import es.enylrad.azucarillo.core.designsystem.theme.AzSpacing
import es.enylrad.azucarillo.core.designsystem.theme.AzucarilloTheme
import es.enylrad.azucarillo.core.designsystem.theme.ProvideAccent
import es.enylrad.azucarillo.core.preferences.model.ThemeMode
import es.enylrad.azucarillo.core.rotation.preview.PreviewRotation
import es.enylrad.azucarillo.core.ui.text.timeLabel
import es.enylrad.azucarillo.feature.settings.R
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/**
 * The backup block of the Settings screen: save everything to a file or restore it from one, and
 * an optional daily copy into a folder. Files go wherever the user picks; no account is needed.
 */
@Composable
internal fun BackupSettingsSection(modifier: Modifier = Modifier) {
    val viewModel: BackupSettingsViewModel = hiltViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    // The system pickers: they also show Drive, OneDrive and other apps that store files.
    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument(BackupFiles.MIME),
        viewModel::onExport,
    )
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
        viewModel::onImportPicked,
    )
    val folderLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree(),
        viewModel::onFolderPicked,
    )
    BackupSettingsContent(
        state = state,
        onExport = { exportLauncher.launch(viewModel.exportName()) },
        // Some apps hand out JSON as plain text or as unknown binary; the backup's content decides.
        onImport = { importLauncher.launch(IMPORT_TYPES) },
        onAutoChange = { on -> if (on) folderLauncher.launch(null) else viewModel.onAutoOff() },
        onChooseFolder = { folderLauncher.launch(state.auto.folder) },
        modifier = modifier,
    )
    state.pending?.let { backup ->
        RestoreDialog(backup, onConfirm = viewModel::onImportConfirmed, onDismiss = viewModel::onImportDismissed)
    }
}

@Composable
private fun BackupSettingsContent(
    state: BackupUiState,
    onExport: () -> Unit,
    onImport: () -> Unit,
    onAutoChange: (Boolean) -> Unit,
    onChooseFolder: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AzucarilloTheme.colors
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(AzSpacing.large)) {
        SectionHeader(stringResource(R.string.backup_title))
        AzCard {
            Column(verticalArrangement = Arrangement.spacedBy(AzSpacing.mediumPlus)) {
                AzText(
                    stringResource(R.string.backup_summary),
                    style = AzucarilloTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(AzSpacing.smallPlus)) {
                    AzButton(
                        text = stringResource(R.string.backup_export),
                        onClick = onExport,
                        style = AzButtonStyle.Secondary,
                        icon = Icons.Rounded.FileUpload,
                        enabled = !state.busy,
                        modifier = Modifier.weight(1f),
                    )
                    AzButton(
                        text = stringResource(R.string.backup_import),
                        onClick = onImport,
                        style = AzButtonStyle.Secondary,
                        icon = Icons.Rounded.FileDownload,
                        enabled = !state.busy,
                        modifier = Modifier.weight(1f),
                    )
                }
                BackupStatus(state.message)
                AzSwitchRow(
                    title = stringResource(R.string.backup_auto),
                    subtitle = autoSubtitle(state),
                    icon = Icons.Rounded.FolderOpen,
                    checked = state.auto.folder != null,
                    onCheckedChange = onAutoChange,
                    enabled = !state.busy,
                )
                if (state.auto.folder != null && state.auto.failed) {
                    AzText(
                        stringResource(R.string.backup_auto_failed),
                        style = AzucarilloTheme.typography.bodySmall,
                        color = AzucarilloTheme.danger.main,
                    )
                    AzButton(
                        text = stringResource(R.string.backup_auto_choose),
                        onClick = onChooseFolder,
                        style = AzButtonStyle.Ghost,
                    )
                }
            }
        }
    }
}

@Composable
private fun autoSubtitle(state: BackupUiState): String {
    val auto = state.auto
    if (auto.folder == null) return stringResource(R.string.backup_auto_off)
    val folder = auto.folderName ?: stringResource(R.string.backup_auto_folder_unknown)
    val last = auto.lastBackup ?: return stringResource(R.string.backup_auto_on_never, folder)
    return stringResource(R.string.backup_auto_on, folder, whenLabel(last))
}

@Composable
private fun BackupStatus(message: BackupMessage?) {
    AnimatedContent(
        targetState = message,
        transitionSpec = { azCrossfade() },
        label = "backupStatus",
    ) { current ->
        val style = AzucarilloTheme.typography.bodySmall
        when (current) {
            null -> Unit

            BackupMessage.Exported -> AzText(
                stringResource(R.string.backup_exported),
                style = style,
                color = AzucarilloTheme.accent.main,
            )

            is BackupMessage.Restored -> AzText(
                pluralStringResource(R.plurals.backup_restored, current.count, current.count),
                style = style,
                color = AzucarilloTheme.accent.main,
            )

            BackupMessage.ExportFailed -> AzText(
                stringResource(R.string.backup_export_failed),
                style = style,
                color = AzucarilloTheme.danger.main,
            )

            BackupMessage.FolderFailed -> AzText(
                stringResource(R.string.backup_auto_failed),
                style = style,
                color = AzucarilloTheme.danger.main,
            )

            is BackupMessage.ImportFailed -> AzText(
                stringResource(
                    when (current.error) {
                        BackupError.Unreadable -> R.string.backup_import_unreadable
                        BackupError.NewerFormat -> R.string.backup_import_newer
                    },
                ),
                style = style,
                color = AzucarilloTheme.danger.main,
            )
        }
    }
}

/** Restoring replaces everything, so it says what the file holds and asks first. */
@Composable
private fun RestoreDialog(backup: Backup, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    val count = backup.injections.size
    val made = backup.exportedAtTime?.let { whenLabel(it) } ?: stringResource(R.string.backup_restore_date_unknown)
    ProvideAccent(AzAccent.Danger) {
        AzDialog(
            onDismissRequest = onDismiss,
            title = stringResource(R.string.backup_restore_title),
            actions = {
                AzButton(stringResource(R.string.backup_restore_cancel), onDismiss, style = AzButtonStyle.Ghost)
                AzButton(stringResource(R.string.backup_restore_confirm), onConfirm, style = AzButtonStyle.Danger)
            },
        ) {
            AzText(
                pluralStringResource(R.plurals.backup_restore_text, count, made, count),
                color = AzucarilloTheme.colors.textSecondary,
            )
            AzText(
                if (backup.fingers == null) {
                    stringResource(R.string.backup_restore_checks_kept)
                } else {
                    stringResource(R.string.backup_restore_checks, backup.measurements.size)
                },
                color = AzucarilloTheme.colors.textSecondary,
            )
        }
    }
}

@Composable
private fun whenLabel(time: LocalDateTime): String {
    val today = LocalDate.now()
    val clock = timeLabel(time)
    return when (time.toLocalDate()) {
        today -> stringResource(R.string.backup_today, clock)
        today.minusDays(1) -> stringResource(R.string.backup_yesterday, clock)
        else -> time.format(DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT))
    }
}

/** The daily copy on, into a made-up folder, last made yesterday. */
private fun previewAutoOn(): AutoBackupState = AutoBackupState(
    folder = "content://preview/backups".toUri(),
    folderName = "Backups",
    lastBackup = LocalDateTime.now().minusDays(1),
)

/** [BackupSettingsContent] in [state], with no-op callbacks. */
@Composable
private fun PreviewBackupSettingsContent(state: BackupUiState) {
    AzPreviewColumn {
        BackupSettingsContent(state = state, onExport = {}, onImport = {}, onAutoChange = {}, onChooseFolder = {})
    }
}

@PreviewLightDark
@Composable
private fun BackupSettingsContentPreview() {
    PreviewBackupSettingsContent(BackupUiState())
}

/** The daily copy on, just after restoring the preview history. */
@PreviewLightDark
@Composable
private fun BackupSettingsContentRestoredPreview() {
    val restored = BackupMessage.Restored(PreviewRotation.injections.size)
    PreviewBackupSettingsContent(BackupUiState(auto = previewAutoOn(), message = restored))
}

@PreviewLightDark
@Composable
private fun BackupSettingsContentAutoFailedPreview() {
    PreviewBackupSettingsContent(BackupUiState(auto = previewAutoOn().copy(failed = true)))
}

@PreviewLightDark
@Composable
private fun BackupSettingsContentImportFailedPreview() {
    PreviewBackupSettingsContent(BackupUiState(message = BackupMessage.ImportFailed(BackupError.NewerFormat)))
}

@PreviewLightDark
@Composable
private fun RestoreDialogPreview() {
    val now = LocalDateTime.now()
    val backup = Backup.of(PreviewRotation.snapshot, ThemeMode.System, PREVIEW_APP_VERSION, now)
    AzPreviewScreen {
        RestoreDialog(backup, onConfirm = {}, onDismiss = {})
    }
}

/** A backup made before the app recorded blood sugar checks. */
@PreviewLightDark
@Composable
private fun RestoreDialogWithoutChecksPreview() {
    val snapshot = PreviewRotation.snapshot.copy(fingers = null)
    val backup = Backup.of(snapshot, ThemeMode.System, PREVIEW_APP_VERSION, LocalDateTime.now())
    AzPreviewScreen {
        RestoreDialog(backup, onConfirm = {}, onDismiss = {})
    }
}

/** Some providers label a .json file as plain text or as bytes, so the picker offers those too. */
private val IMPORT_TYPES = arrayOf(BackupFiles.MIME, "text/*", "application/octet-stream")

/** The version the previewed backup was made with; made up, so previews don't change on every release. */
private const val PREVIEW_APP_VERSION = "1.0.0"
