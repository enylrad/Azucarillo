package es.enylrad.azucarillo.feature.update.settings

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import es.enylrad.azucarillo.core.designsystem.component.AzButton
import es.enylrad.azucarillo.core.designsystem.component.AzButtonStyle
import es.enylrad.azucarillo.core.designsystem.component.AzCard
import es.enylrad.azucarillo.core.designsystem.component.AzText
import es.enylrad.azucarillo.core.designsystem.component.SectionHeader
import es.enylrad.azucarillo.core.designsystem.motion.azCrossfade
import es.enylrad.azucarillo.core.designsystem.preview.AzPreviewColumn
import es.enylrad.azucarillo.core.designsystem.theme.AzSpacing
import es.enylrad.azucarillo.core.designsystem.theme.AzucarilloTheme
import es.enylrad.azucarillo.core.update.model.UpdateError
import es.enylrad.azucarillo.core.update.model.UpdateState
import es.enylrad.azucarillo.core.update.model.isBusy
import es.enylrad.azucarillo.feature.update.R
import es.enylrad.azucarillo.feature.update.common.messageRes
import es.enylrad.azucarillo.feature.update.common.previewRelease

/** The updater block of the Settings screen: what it does and a manual check. */
@Composable
fun UpdateSettingsSection(modifier: Modifier = Modifier) {
    val viewModel: UpdateSettingsViewModel = hiltViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    UpdateSettingsContent(state = state, onEvent = viewModel::onEvent, modifier = modifier)
}

@Composable
private fun UpdateSettingsContent(
    state: UpdateState,
    onEvent: (UpdateSettingsEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(AzSpacing.large)) {
        SectionHeader(stringResource(R.string.update_settings_title))
        AzCard {
            Column(verticalArrangement = Arrangement.spacedBy(AzSpacing.mediumPlus)) {
                AzText(
                    text = stringResource(R.string.update_settings_hint),
                    style = AzucarilloTheme.typography.bodySmall,
                    color = AzucarilloTheme.colors.textMuted,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(AzSpacing.small),
                ) {
                    AzButton(
                        text = stringResource(R.string.update_settings_check),
                        onClick = { onEvent(UpdateSettingsEvent.CheckForUpdate) },
                        style = AzButtonStyle.Secondary,
                        icon = Icons.Rounded.Refresh,
                        loading = state == UpdateState.Checking,
                        enabled = !state.isBusy,
                    )
                    AnimatedVisibility(
                        visible = state is UpdateState.Available || state is UpdateState.Downloading ||
                            state is UpdateState.Installing,
                        enter = fadeIn(),
                        exit = fadeOut(),
                    ) {
                        AzButton(
                            text = stringResource(R.string.update_settings_show),
                            onClick = { onEvent(UpdateSettingsEvent.ShowUpdate) },
                        )
                    }
                }
                UpdateStatus(state)
            }
        }
    }
}

@Composable
private fun UpdateStatus(state: UpdateState) {
    AnimatedContent(
        targetState = state,
        contentKey = { it::class },
        transitionSpec = { azCrossfade() },
        label = "updateStatus",
    ) { current ->
        val style = AzucarilloTheme.typography.bodySmall
        val muted = AzucarilloTheme.colors.textSecondary
        when (current) {
            UpdateState.Checking -> AzText(
                stringResource(R.string.update_settings_checking),
                style = style,
                color = muted,
            )

            UpdateState.UpToDate -> AzText(
                stringResource(R.string.update_settings_up_to_date),
                style = style,
                color = muted,
            )

            is UpdateState.Available -> AzText(
                text = stringResource(R.string.update_settings_available, current.release.version),
                style = style,
                color = AzucarilloTheme.accent.main,
            )

            is UpdateState.Failed -> AzText(
                text = stringResource(current.error.messageRes()),
                style = style,
                color = AzucarilloTheme.danger.main,
            )

            UpdateState.Idle, is UpdateState.Downloading, is UpdateState.Installing -> Unit
        }
    }
}

/** [UpdateSettingsContent] in [state], with no-op events. */
@Composable
private fun PreviewUpdateSettingsContent(state: UpdateState) {
    AzPreviewColumn {
        UpdateSettingsContent(state = state, onEvent = {})
    }
}

@PreviewLightDark
@Composable
private fun UpdateSettingsContentPreview() {
    PreviewUpdateSettingsContent(UpdateState.Idle)
}

@PreviewLightDark
@Composable
private fun UpdateSettingsContentCheckingPreview() {
    PreviewUpdateSettingsContent(UpdateState.Checking)
}

@PreviewLightDark
@Composable
private fun UpdateSettingsContentUpToDatePreview() {
    PreviewUpdateSettingsContent(UpdateState.UpToDate)
}

@PreviewLightDark
@Composable
private fun UpdateSettingsContentAvailablePreview() {
    PreviewUpdateSettingsContent(UpdateState.Available(previewRelease))
}

@PreviewLightDark
@Composable
private fun UpdateSettingsContentFailedPreview() {
    PreviewUpdateSettingsContent(UpdateState.Failed(UpdateError.NETWORK))
}
