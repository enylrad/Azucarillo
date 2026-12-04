package es.enylrad.azucarillo.feature.update.settings

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import es.enylrad.azucarillo.core.designsystem.component.AzButton
import es.enylrad.azucarillo.core.designsystem.component.AzButtonStyle
import es.enylrad.azucarillo.core.designsystem.component.AzCard
import es.enylrad.azucarillo.core.designsystem.component.AzIconButton
import es.enylrad.azucarillo.core.designsystem.component.AzText
import es.enylrad.azucarillo.core.designsystem.component.AzTextField
import es.enylrad.azucarillo.core.designsystem.component.SectionHeader
import es.enylrad.azucarillo.core.designsystem.motion.azCrossfade
import es.enylrad.azucarillo.core.designsystem.theme.AzSpacing
import es.enylrad.azucarillo.core.designsystem.theme.AzucarilloTheme
import es.enylrad.azucarillo.core.update.model.UpdateState
import es.enylrad.azucarillo.core.update.model.isBusy
import es.enylrad.azucarillo.feature.update.R
import es.enylrad.azucarillo.feature.update.common.messageRes

/** The updater block of the Settings screen: the GitHub token and a manual check. */
@Composable
fun UpdateSettingsSection(modifier: Modifier = Modifier) {
    val viewModel: UpdateSettingsViewModel = hiltViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    UpdateSettingsContent(
        token = viewModel.token,
        state = state,
        onEvent = viewModel::onEvent,
        modifier = modifier,
    )
}

@Composable
private fun UpdateSettingsContent(
    token: String,
    state: UpdateState,
    onEvent: (UpdateSettingsEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    var tokenVisible by rememberSaveable { mutableStateOf(false) }
    val tokenTransformation = if (tokenVisible) VisualTransformation.None else PasswordVisualTransformation()
    val toggleLabel = if (tokenVisible) R.string.update_settings_token_hide else R.string.update_settings_token_show
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(AzSpacing.large)) {
        SectionHeader(stringResource(R.string.update_settings_title))
        AzCard {
            Column(verticalArrangement = Arrangement.spacedBy(AzSpacing.mediumPlus)) {
                AzTextField(
                    value = token,
                    onValueChange = { onEvent(UpdateSettingsEvent.TokenChanged(it)) },
                    label = stringResource(R.string.update_settings_token),
                    visualTransformation = tokenTransformation,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, autoCorrectEnabled = false),
                    trailing = {
                        AzIconButton(
                            icon = if (tokenVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                            contentDescription = stringResource(toggleLabel),
                            onClick = { tokenVisible = !tokenVisible },
                            tint = AzucarilloTheme.colors.textSecondary,
                        )
                    },
                )
                AzText(
                    text = stringResource(R.string.update_settings_token_hint),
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
