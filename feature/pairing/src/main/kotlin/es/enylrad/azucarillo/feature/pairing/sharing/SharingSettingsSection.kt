package es.enylrad.azucarillo.feature.pairing.sharing

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import es.enylrad.azucarillo.core.designsystem.component.AzButton
import es.enylrad.azucarillo.core.designsystem.component.AzButtonStyle
import es.enylrad.azucarillo.core.designsystem.component.AzCard
import es.enylrad.azucarillo.core.designsystem.component.AzDialog
import es.enylrad.azucarillo.core.designsystem.component.AzText
import es.enylrad.azucarillo.core.designsystem.component.SectionHeader
import es.enylrad.azucarillo.core.designsystem.preview.AzPreviewColumn
import es.enylrad.azucarillo.core.designsystem.preview.AzPreviewScreen
import es.enylrad.azucarillo.core.designsystem.theme.AzAccent
import es.enylrad.azucarillo.core.designsystem.theme.AzSpacing
import es.enylrad.azucarillo.core.designsystem.theme.AzucarilloTheme
import es.enylrad.azucarillo.core.designsystem.theme.ProvideAccent
import es.enylrad.azucarillo.core.sync.data.LinkedPhone
import es.enylrad.azucarillo.core.sync.data.SyncError
import es.enylrad.azucarillo.core.sync.data.SyncStatus
import es.enylrad.azucarillo.core.sync.model.FamilyCrypto
import es.enylrad.azucarillo.core.sync.model.PairingCode
import es.enylrad.azucarillo.feature.pairing.R
import es.enylrad.azucarillo.feature.pairing.join.PrivacyNote
import java.time.LocalDateTime
import kotlin.time.Duration.Companion.minutes
import kotlin.time.toJavaDuration

/**
 * The sharing block of the Settings screen. On the child's phone: share with the parents, show
 * the pairing QR, see who follows. On a parent's phone: how fresh the data is, and unlinking.
 * Shows nothing when this build can't share.
 */
@Composable
fun SharingSettingsSection(modifier: Modifier = Modifier) {
    val viewModel: SharingViewModel = hiltViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    SharingSettingsContent(
        state = state,
        onStart = viewModel::onStart,
        onToggleCode = viewModel::onToggleCode,
        onAsk = viewModel::onAsk,
        onConfirm = viewModel::onConfirm,
        onDismiss = viewModel::onDismiss,
        modifier = modifier,
    )
}

@Composable
private fun SharingSettingsContent(
    state: SharingUiState,
    onStart: () -> Unit,
    onToggleCode: () -> Unit,
    onAsk: (SharingConfirm) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val status = state.status
    if (status == SyncStatus.Unavailable) return
    Column(modifier, verticalArrangement = Arrangement.spacedBy(AzSpacing.large)) {
        SectionHeader(
            stringResource(if (status is SyncStatus.Following) R.string.following_title else R.string.sharing_title),
        )
        AzCard {
            Column(verticalArrangement = Arrangement.spacedBy(AzSpacing.mediumPlus)) {
                when (status) {
                    SyncStatus.Unavailable -> Unit

                    SyncStatus.Off -> SharingOff(state, onStart = onStart)

                    is SyncStatus.Sharing -> SharingOn(
                        status = status,
                        state = state,
                        onToggleCode = onToggleCode,
                        onNewCode = { onAsk(SharingConfirm.NewCode) },
                        onStop = { onAsk(SharingConfirm.Stop) },
                    )

                    is SyncStatus.Following -> Following(status, onUnlink = { onAsk(SharingConfirm.Unlink) })
                }
                PrivacyNote()
            }
        }
    }
    state.confirm?.let { confirm ->
        ConfirmDialog(confirm, onConfirm = onConfirm, onDismiss = onDismiss)
    }
}

@Composable
private fun SharingOff(state: SharingUiState, onStart: () -> Unit) {
    Secondary(stringResource(R.string.sharing_off))
    AzButton(
        text = stringResource(R.string.sharing_start),
        onClick = onStart,
        icon = Icons.Rounded.Share,
        loading = state.busy,
        modifier = Modifier.fillMaxWidth(),
    )
    if (state.startFailed) Problem(stringResource(R.string.sharing_start_failed))
}

@Composable
private fun SharingOn(
    status: SyncStatus.Sharing,
    state: SharingUiState,
    onToggleCode: () -> Unit,
    onNewCode: () -> Unit,
    onStop: () -> Unit,
) {
    AzText(
        if (status.viewers.isEmpty()) {
            stringResource(R.string.sharing_viewers_none)
        } else {
            stringResource(R.string.sharing_viewers, viewerNames(status.viewers))
        },
        style = AzucarilloTheme.typography.title,
    )
    Secondary(
        status.lastSync?.let { stringResource(R.string.sharing_last_sync, relative(it)) }
            ?: stringResource(R.string.sharing_never_synced),
    )
    status.problem?.let { Problem(stringResource(it.sharingText())) }
    AzButton(
        text = stringResource(if (state.showCode) R.string.sharing_hide_code else R.string.sharing_show_code),
        onClick = onToggleCode,
        style = AzButtonStyle.Secondary,
        icon = Icons.Rounded.QrCode2,
        modifier = Modifier.fillMaxWidth(),
    )
    AnimatedVisibility(state.showCode) {
        Column(
            Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(AzSpacing.smallPlus),
        ) {
            QrCode(
                text = status.code.toUri(),
                contentDescription = stringResource(R.string.sharing_code_description),
                modifier = Modifier.fillMaxWidth().widthIn(max = QrMaxWidth),
            )
            Secondary(stringResource(R.string.sharing_code_hint), textAlign = TextAlign.Center)
        }
    }
    // Stacked: side by side, the labels get cut off on a phone.
    Column(Modifier.fillMaxWidth()) {
        AzButton(
            text = stringResource(R.string.sharing_new_code),
            onClick = onNewCode,
            style = AzButtonStyle.Ghost,
            icon = Icons.Rounded.Refresh,
            enabled = !state.busy,
            modifier = Modifier.fillMaxWidth(),
        )
        AzButton(
            text = stringResource(R.string.sharing_stop),
            onClick = onStop,
            style = AzButtonStyle.Ghost,
            icon = Icons.Rounded.LinkOff,
            enabled = !state.busy,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** "Mum, Dad (this phone), a phone": the linked phones by the names they gave. */
@Composable
private fun viewerNames(viewers: List<LinkedPhone>): String = viewers.map { phone ->
    val name = phone.name
    when {
        phone.thisPhone && name != null -> stringResource(R.string.viewer_this_phone, name)
        phone.thisPhone -> stringResource(R.string.viewer_this_phone_unnamed)
        else -> name ?: stringResource(R.string.sharing_viewer_unnamed)
    }
}.joinToString(NAME_SEPARATOR)

@Composable
private fun Following(status: SyncStatus.Following, onUnlink: () -> Unit) {
    AzText(stringResource(R.string.following_text), style = AzucarilloTheme.typography.title)
    Secondary(
        status.lastUpdate?.let { stringResource(R.string.following_last_update, relative(it)) }
            ?: stringResource(R.string.following_never),
    )
    status.problem?.let { Problem(stringResource(it.followingText())) }
    if (status.viewers.isNotEmpty()) {
        AzText(
            stringResource(R.string.sharing_viewers, viewerNames(status.viewers)),
            style = AzucarilloTheme.typography.body,
        )
        Secondary(stringResource(R.string.following_viewers_hint))
    }
    AzButton(
        text = stringResource(R.string.following_unlink),
        onClick = onUnlink,
        style = AzButtonStyle.Secondary,
        icon = Icons.Rounded.LinkOff,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun ConfirmDialog(confirm: SharingConfirm, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    val (title, text, action) = when (confirm) {
        SharingConfirm.NewCode -> Triple(
            R.string.sharing_new_code_title,
            R.string.sharing_new_code_text,
            R.string.sharing_new_code_confirm,
        )

        SharingConfirm.Stop -> Triple(
            R.string.sharing_stop_title,
            R.string.sharing_stop_text,
            R.string.sharing_stop_confirm,
        )

        SharingConfirm.Unlink -> Triple(
            R.string.following_unlink_title,
            R.string.following_unlink_text,
            R.string.following_unlink,
        )
    }
    ProvideAccent(AzAccent.Danger) {
        AzDialog(
            onDismissRequest = onDismiss,
            title = stringResource(title),
            actions = {
                AzButton(stringResource(R.string.sharing_cancel), onDismiss, style = AzButtonStyle.Ghost)
                AzButton(stringResource(action), onConfirm, style = AzButtonStyle.Danger)
            },
        ) {
            AzText(stringResource(text), color = AzucarilloTheme.colors.textSecondary)
        }
    }
}

@Composable
private fun Secondary(text: String, textAlign: TextAlign? = null) {
    AzText(
        text,
        style = AzucarilloTheme.typography.bodySmall,
        color = AzucarilloTheme.colors.textSecondary,
        textAlign = textAlign,
    )
}

@Composable
private fun Problem(text: String) {
    AzText(text, style = AzucarilloTheme.typography.bodySmall, color = AzucarilloTheme.danger.main)
}

private fun SyncError.sharingText(): Int = when (this) {
    SyncError.Offline -> R.string.sharing_problem_offline
    else -> R.string.sharing_problem_failed
}

/** A made-up family: its QR scans, but no phone could join with it. */
private val previewCode = PairingCode("preview-family", "preview-secret", ByteArray(FamilyCrypto.KEY_BYTES))

private val previewViewers = listOf(
    LinkedPhone(id = "mum", name = "Mum", thisPhone = false),
    LinkedPhone(id = "dad", name = "Dad", thisPhone = true),
)

/** [SharingSettingsContent] with [state] and no-op callbacks, as each preview needs it. */
@Composable
private fun PreviewSharingSettingsContent(state: SharingUiState) {
    AzPreviewColumn {
        SharingSettingsContent(
            state = state,
            onStart = {},
            onToggleCode = {},
            onAsk = {},
            onConfirm = {},
            onDismiss = {},
        )
    }
}

@PreviewLightDark
@Composable
private fun SharingSettingsContentOffPreview() {
    PreviewSharingSettingsContent(SharingUiState(status = SyncStatus.Off))
}

@PreviewLightDark
@Composable
private fun SharingSettingsContentStartFailedPreview() {
    PreviewSharingSettingsContent(SharingUiState(status = SyncStatus.Off, startFailed = true))
}

@PreviewLightDark
@Composable
private fun SharingSettingsContentSharingPreview() {
    val lastSync = LocalDateTime.now().minus(PreviewSyncAge.toJavaDuration())
    val status = SyncStatus.Sharing(previewCode, previewViewers, lastSync, problem = null)
    PreviewSharingSettingsContent(SharingUiState(status = status, showCode = true))
}

/** Nobody follows yet, nothing was sent, and there's no connection. */
@PreviewLightDark
@Composable
private fun SharingSettingsContentSharingProblemPreview() {
    val status = SyncStatus.Sharing(previewCode, viewers = emptyList(), lastSync = null, problem = SyncError.Offline)
    PreviewSharingSettingsContent(SharingUiState(status = status))
}

/** A parent's phone. */
@PreviewLightDark
@Composable
private fun SharingSettingsContentFollowingPreview() {
    val lastUpdate = LocalDateTime.now().minus(PreviewSyncAge.toJavaDuration())
    val status = SyncStatus.Following(previewViewers, lastUpdate, problem = null)
    PreviewSharingSettingsContent(SharingUiState(status = status))
}

@PreviewLightDark
@Composable
private fun ConfirmDialogPreview() {
    AzPreviewScreen {
        ConfirmDialog(SharingConfirm.Stop, onConfirm = {}, onDismiss = {})
    }
}

/** How long ago the previews last synced. */
private val PreviewSyncAge = 5.minutes

/** The QR code stays scannable without filling a tablet's screen. */
private val QrMaxWidth = 320.dp

private const val NAME_SEPARATOR = ", "
