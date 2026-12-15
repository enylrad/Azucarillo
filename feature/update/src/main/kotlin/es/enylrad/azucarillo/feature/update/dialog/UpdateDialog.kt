package es.enylrad.azucarillo.feature.update.dialog

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.intl.Locale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import es.enylrad.azucarillo.core.designsystem.component.AzButton
import es.enylrad.azucarillo.core.designsystem.component.AzButtonStyle
import es.enylrad.azucarillo.core.designsystem.component.AzDialog
import es.enylrad.azucarillo.core.designsystem.component.AzProgressBar
import es.enylrad.azucarillo.core.designsystem.component.AzText
import es.enylrad.azucarillo.core.designsystem.motion.azCrossfade
import es.enylrad.azucarillo.core.designsystem.preview.AzPreviewScreen
import es.enylrad.azucarillo.core.designsystem.theme.AzSpacing
import es.enylrad.azucarillo.core.designsystem.theme.AzucarilloTheme
import es.enylrad.azucarillo.core.update.model.UpdateError
import es.enylrad.azucarillo.core.update.model.UpdateState
import es.enylrad.azucarillo.core.update.model.release
import es.enylrad.azucarillo.core.update.model.releaseNotes
import es.enylrad.azucarillo.feature.update.R
import es.enylrad.azucarillo.feature.update.common.messageRes
import es.enylrad.azucarillo.feature.update.common.previewRelease

/**
 * Shows the update dialog over whatever screen is open whenever the updater raises it.
 * Place it once, next to the app's navigation host.
 */
@Composable
fun UpdateDialogHost() {
    val viewModel: UpdateDialogViewModel = hiltViewModel()
    val visible by viewModel.visible.collectAsStateWithLifecycle()
    val state by viewModel.state.collectAsStateWithLifecycle()
    if (visible) {
        UpdateDialog(
            state = state,
            onUpdate = viewModel::onUpdate,
            onHide = viewModel::onHide,
            onPostpone = viewModel::onPostpone,
        )
    }
}

@Composable
private fun UpdateDialog(state: UpdateState, onUpdate: () -> Unit, onHide: () -> Unit, onPostpone: () -> Unit) {
    val release = state.release ?: return
    val working = state is UpdateState.Downloading || state is UpdateState.Installing
    AzDialog(
        // Dismissing mid-download only hides the dialog; the download carries on.
        onDismissRequest = if (working) onHide else onPostpone,
        title = stringResource(R.string.update_title, release.version),
        actions = {
            if (!working) {
                AzButton(stringResource(R.string.update_later), onPostpone, style = AzButtonStyle.Ghost)
            }
            when (state) {
                is UpdateState.Available -> AzButton(stringResource(R.string.update_now), onUpdate)
                is UpdateState.Failed -> AzButton(stringResource(R.string.update_retry), onUpdate)
                else -> AzButton(stringResource(R.string.update_hide), onHide, style = AzButtonStyle.Secondary)
            }
        },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(AzSpacing.medium)) {
            AzText(
                text = releaseNotes(release.body, Locale.current.language),
                style = AzucarilloTheme.typography.bodySmall,
                color = AzucarilloTheme.colors.textSecondary,
                modifier = Modifier
                    .heightIn(max = NotesMaxHeight)
                    .verticalScroll(rememberScrollState()),
            )
            AnimatedContent(
                targetState = state,
                contentKey = { it::class },
                transitionSpec = { azCrossfade() },
                label = "updateProgress",
            ) { current ->
                UpdateProgress(current)
            }
        }
    }
}

/** How the download or the install is going, or why it failed; nothing before it starts. */
@Composable
private fun UpdateProgress(state: UpdateState) {
    Column(verticalArrangement = Arrangement.spacedBy(AzSpacing.small)) {
        when (state) {
            is UpdateState.Downloading -> {
                val percent = (state.progress * PERCENT).toInt()
                AzProgressBar(progress = state.progress)
                AzText(
                    text = stringResource(R.string.update_downloading, percent),
                    style = AzucarilloTheme.typography.caption,
                    color = AzucarilloTheme.colors.textSecondary,
                )
            }

            is UpdateState.Installing -> {
                AzProgressBar(progress = null)
                AzText(
                    text = stringResource(R.string.update_installing),
                    style = AzucarilloTheme.typography.caption,
                    color = AzucarilloTheme.colors.textSecondary,
                )
            }

            is UpdateState.Failed -> AzText(
                text = stringResource(state.error.messageRes()),
                style = AzucarilloTheme.typography.bodySmall,
                color = AzucarilloTheme.danger.main,
            )

            else -> Unit
        }
    }
}

/** [UpdateDialog] in [state], with no-op callbacks. */
@Composable
private fun PreviewUpdateDialog(state: UpdateState) {
    AzPreviewScreen {
        UpdateDialog(state, onUpdate = {}, onHide = {}, onPostpone = {})
    }
}

@PreviewLightDark
@Composable
private fun UpdateDialogPreview() {
    PreviewUpdateDialog(UpdateState.Available(previewRelease))
}

@PreviewLightDark
@Composable
private fun UpdateDialogDownloadingPreview() {
    PreviewUpdateDialog(UpdateState.Downloading(previewRelease, progress = PREVIEW_PROGRESS))
}

@PreviewLightDark
@Composable
private fun UpdateDialogInstallingPreview() {
    PreviewUpdateDialog(UpdateState.Installing(previewRelease))
}

@PreviewLightDark
@Composable
private fun UpdateDialogFailedPreview() {
    PreviewUpdateDialog(UpdateState.Failed(UpdateError.DOWNLOAD, previewRelease))
}

/** Long release notes scroll instead of pushing the buttons off screen. */
private val NotesMaxHeight = 320.dp
private const val PERCENT = 100

/** How far the previewed download has got. */
private const val PREVIEW_PROGRESS = 0.4f
