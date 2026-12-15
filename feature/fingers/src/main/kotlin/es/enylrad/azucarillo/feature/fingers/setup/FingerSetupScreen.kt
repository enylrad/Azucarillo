package es.enylrad.azucarillo.feature.fingers.setup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import es.enylrad.azucarillo.core.bodymap.HandsMap
import es.enylrad.azucarillo.core.bodymap.fingerEnabledMarks
import es.enylrad.azucarillo.core.bodymap.fingerRotationMarks
import es.enylrad.azucarillo.core.designsystem.component.AzButton
import es.enylrad.azucarillo.core.designsystem.component.AzButtonStyle
import es.enylrad.azucarillo.core.designsystem.component.AzCard
import es.enylrad.azucarillo.core.designsystem.component.AzDialog
import es.enylrad.azucarillo.core.designsystem.component.AzScreen
import es.enylrad.azucarillo.core.designsystem.component.AzSegmented
import es.enylrad.azucarillo.core.designsystem.component.AzText
import es.enylrad.azucarillo.core.designsystem.motion.azEntrance
import es.enylrad.azucarillo.core.designsystem.preview.AzPreviewScreen
import es.enylrad.azucarillo.core.designsystem.theme.AppAccent
import es.enylrad.azucarillo.core.designsystem.theme.AzAccent
import es.enylrad.azucarillo.core.designsystem.theme.AzSpacing
import es.enylrad.azucarillo.core.designsystem.theme.AzucarilloTheme
import es.enylrad.azucarillo.core.designsystem.theme.ProvideAccent
import es.enylrad.azucarillo.core.rotation.model.Fingertip
import es.enylrad.azucarillo.core.rotation.preview.PreviewFingers
import es.enylrad.azucarillo.feature.fingers.R

@Composable
internal fun FingerSetupScreen(onBack: () -> Unit, viewModel: FingerSetupViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    FingerSetupContent(
        state = state,
        onBack = onBack,
        onModeSelected = viewModel::onModeSelected,
        onFingertipClick = viewModel::onFingertipClick,
        onEnableAll = viewModel::onEnableAll,
        onResetRequested = viewModel::onResetRequested,
        onResetDismissed = viewModel::onResetDismissed,
        onResetConfirmed = viewModel::onResetConfirmed,
    )
}

@Composable
private fun FingerSetupContent(
    state: FingerSetupUiState,
    onBack: () -> Unit,
    onModeSelected: (FingerSetupMode) -> Unit,
    onFingertipClick: (Fingertip) -> Unit,
    onEnableAll: () -> Unit,
    onResetRequested: () -> Unit,
    onResetDismissed: () -> Unit,
    onResetConfirmed: () -> Unit,
) {
    AppAccent(AzAccent.Fingers)
    AzScreen(
        title = stringResource(R.string.finger_setup_title),
        onBack = onBack,
        backDescription = stringResource(R.string.fingers_back),
    ) {
        if (state.loading) return@AzScreen
        AzSegmented(
            options = FingerSetupMode.entries,
            selected = state.mode,
            onSelect = onModeSelected,
            label = { stringResource(it.labelRes) },
            modifier = Modifier.azEntrance(0),
        )
        HandsCard(state, onFingertipClick, Modifier.azEntrance(1))
        Actions(
            allOn = state.disabled.isEmpty(),
            onEnableAll = onEnableAll,
            onResetRequested = onResetRequested,
            modifier = Modifier.azEntrance(2),
        )
    }
    if (state.confirmReset) ResetDialog(onResetDismissed, onResetConfirmed)
}

/** The mode's hint, the hands and how many fingers are on. */
@Composable
private fun HandsCard(state: FingerSetupUiState, onFingertipClick: (Fingertip) -> Unit, modifier: Modifier = Modifier) {
    AzCard(modifier.fillMaxWidth(), glow = true) {
        AzText(
            stringResource(state.mode.hintRes),
            style = AzucarilloTheme.typography.bodySmall,
            color = AzucarilloTheme.colors.textSecondary,
        )
        HandsMap(
            mark = when (state.mode) {
                FingerSetupMode.Toggle -> fingerEnabledMarks(state.disabled)
                FingerSetupMode.ChooseNext -> fingerRotationMarks(state.next, state.disabled)
            },
            modifier = Modifier.padding(vertical = AzSpacing.medium),
            highlight = state.next.takeIf { state.mode == FingerSetupMode.ChooseNext },
            onFingertipClick = onFingertipClick,
        )
        AzText(
            pluralStringResource(
                R.plurals.finger_setup_enabled_count,
                state.enabledCount,
                state.enabledCount,
                Fingertip.ALL.size,
            ),
            style = AzucarilloTheme.typography.label,
            color = AzucarilloTheme.accent.main,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun Actions(
    allOn: Boolean,
    onEnableAll: () -> Unit,
    onResetRequested: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(AzSpacing.smallPlus)) {
        AzButton(
            text = stringResource(R.string.finger_setup_enable_all),
            onClick = onEnableAll,
            icon = Icons.Rounded.DoneAll,
            style = AzButtonStyle.Secondary,
            enabled = !allOn,
            modifier = Modifier.weight(1f),
        )
        AzButton(
            text = stringResource(R.string.finger_setup_reset),
            onClick = onResetRequested,
            icon = Icons.Rounded.RestartAlt,
            style = AzButtonStyle.Secondary,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun ResetDialog(onDismiss: () -> Unit, onConfirm: () -> Unit) {
    ProvideAccent(AzAccent.Danger) {
        AzDialog(
            onDismissRequest = onDismiss,
            title = stringResource(R.string.finger_setup_reset_title),
            actions = {
                AzButton(stringResource(R.string.finger_setup_cancel), onDismiss, style = AzButtonStyle.Ghost)
                AzButton(stringResource(R.string.finger_setup_reset_confirm), onConfirm, style = AzButtonStyle.Danger)
            },
        ) {
            AzText(
                stringResource(R.string.finger_setup_reset_text),
                color = AzucarilloTheme.colors.textSecondary,
            )
        }
    }
}

private val FingerSetupMode.labelRes: Int
    get() = when (this) {
        FingerSetupMode.Toggle -> R.string.finger_setup_mode_toggle
        FingerSetupMode.ChooseNext -> R.string.finger_setup_mode_next
    }

private val FingerSetupMode.hintRes: Int
    get() = when (this) {
        FingerSetupMode.Toggle -> R.string.finger_setup_toggle_hint
        FingerSetupMode.ChooseNext -> R.string.finger_setup_next_hint
    }

/** [FingerSetupContent] in [mode] with [disabled] fingers and no-op callbacks, as each preview needs it. */
@Composable
private fun PreviewFingerSetupContent(
    mode: FingerSetupMode,
    disabled: Set<Fingertip> = PreviewFingers.disabled,
) {
    AzPreviewScreen {
        FingerSetupContent(
            state = FingerSetupUiState(
                loading = false,
                mode = mode,
                disabled = disabled,
                next = PreviewFingers.state.next,
            ),
            onBack = {},
            onModeSelected = {},
            onFingertipClick = {},
            onEnableAll = {},
            onResetRequested = {},
            onResetDismissed = {},
            onResetConfirmed = {},
        )
    }
}

@PreviewLightDark
@Composable
private fun FingerSetupContentTogglePreview() {
    PreviewFingerSetupContent(FingerSetupMode.Toggle)
}

@PreviewLightDark
@Composable
private fun FingerSetupContentChooseNextPreview() {
    PreviewFingerSetupContent(FingerSetupMode.ChooseNext)
}

/** Every finger is on, so "All on" is disabled. */
@PreviewLightDark
@Composable
private fun FingerSetupContentAllOnPreview() {
    PreviewFingerSetupContent(FingerSetupMode.Toggle, disabled = emptySet())
}

@PreviewLightDark
@Composable
private fun ResetDialogPreview() {
    AzPreviewScreen {
        ResetDialog(onDismiss = {}, onConfirm = {})
    }
}
