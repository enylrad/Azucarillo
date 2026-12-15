package es.enylrad.azucarillo.feature.editor

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import es.enylrad.azucarillo.core.bodymap.HandsMap
import es.enylrad.azucarillo.core.bodymap.describe
import es.enylrad.azucarillo.core.bodymap.fingerSelectionMarks
import es.enylrad.azucarillo.core.designsystem.component.AzButton
import es.enylrad.azucarillo.core.designsystem.component.AzButtonStyle
import es.enylrad.azucarillo.core.designsystem.component.AzDialog
import es.enylrad.azucarillo.core.designsystem.component.AzText
import es.enylrad.azucarillo.core.designsystem.preview.AzPreviewScreen
import es.enylrad.azucarillo.core.designsystem.theme.AzAccent
import es.enylrad.azucarillo.core.designsystem.theme.AzucarilloTheme
import es.enylrad.azucarillo.core.designsystem.theme.ProvideAccent
import es.enylrad.azucarillo.core.rotation.model.Fingertip
import es.enylrad.azucarillo.core.rotation.preview.PreviewFingers
import es.enylrad.azucarillo.core.rotation.preview.PreviewRotation
import es.enylrad.azucarillo.core.ui.text.dayLabel
import es.enylrad.azucarillo.core.ui.text.timeLabel
import java.time.LocalTime

/**
 * Dialog to correct a recorded blood sugar check, for when the child marked the wrong finger or time:
 * change either of them, or delete it. Made to be embedded, as [InjectionEditor] is.
 */
@Composable
fun MeasurementEditor(measurementId: Long, onDismiss: () -> Unit) {
    val viewModel: MeasurementEditorViewModel = hiltViewModel(key = "measurement-editor")
    LaunchedEffect(measurementId) { viewModel.load(measurementId) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val close = {
        viewModel.onClosed()
        onDismiss()
    }
    LaunchedEffect(state.finished) { if (state.finished) close() }
    if (state.original == null) return
    MeasurementEditorDialog(
        state = state,
        onDismiss = close,
        onFingertipSelected = viewModel::onFingertipSelected,
        onTimeChanged = viewModel::onTimeChanged,
        onSave = viewModel::onSave,
        onDeleteRequested = viewModel::onDeleteRequested,
    )
    if (state.confirmDelete) {
        DeleteMeasurementDialog(
            state = state,
            onDismiss = viewModel::onDeleteDismissed,
            onConfirm = viewModel::onDeleteConfirmed,
        )
    }
}

@Composable
private fun MeasurementEditorDialog(
    state: MeasurementEditorUiState,
    onDismiss: () -> Unit,
    onFingertipSelected: (Fingertip) -> Unit,
    onTimeChanged: (LocalTime) -> Unit,
    onSave: () -> Unit,
    onDeleteRequested: () -> Unit,
) {
    val original = state.original ?: return
    ProvideAccent(AzAccent.Fingers) {
        AzDialog(
            onDismissRequest = onDismiss,
            title = stringResource(R.string.measurement_editor_title),
            actions = {
                AzButton(stringResource(R.string.editor_cancel), onDismiss, style = AzButtonStyle.Ghost)
                AzButton(stringResource(R.string.editor_save), onSave)
            },
        ) {
            AzText(
                stringResource(
                    R.string.editor_recorded,
                    dayLabel(original.day, state.today),
                    timeLabel(original.at),
                    original.fingertip.describe(),
                ),
                style = AzucarilloTheme.typography.bodySmall,
                color = AzucarilloTheme.colors.textSecondary,
            )
            Caption(stringResource(R.string.measurement_editor_finger))
            HandsMap(
                mark = fingerSelectionMarks(state.fingertip),
                highlight = state.fingertip,
                onFingertipClick = onFingertipSelected,
                contentDescription = state.fingertip?.describe(),
            )
            TimeChoice(state.time, onTimeChanged)
            DeleteButton(stringResource(R.string.measurement_editor_delete), onDeleteRequested)
        }
    }
}

@Composable
private fun DeleteMeasurementDialog(state: MeasurementEditorUiState, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    val original = state.original ?: return
    ConfirmDeleteDialog(
        title = stringResource(R.string.measurement_editor_delete_title),
        text = stringResource(
            R.string.measurement_editor_delete_text,
            dayLabel(original.day, state.today),
            timeLabel(original.at),
            original.fingertip.describe(),
        ),
        onDismiss = onDismiss,
        onConfirm = onConfirm,
    )
}

/**
 * The editor opened on the preview day's check, as the view model loads it. A function, not a property, so the
 * app never builds it when it loads this file.
 */
private fun previewState(): MeasurementEditorUiState {
    val measurement = PreviewFingers.measurements.last()
    return MeasurementEditorUiState(
        original = measurement,
        today = PreviewRotation.today,
        fingertip = measurement.fingertip,
        time = measurement.at.toLocalTime(),
    )
}

@PreviewLightDark
@Composable
private fun MeasurementEditorDialogPreview() {
    AzPreviewScreen {
        MeasurementEditorDialog(
            state = previewState(),
            onDismiss = {},
            onFingertipSelected = {},
            onTimeChanged = {},
            onSave = {},
            onDeleteRequested = {},
        )
    }
}

@PreviewLightDark
@Composable
private fun DeleteMeasurementDialogPreview() {
    AzPreviewScreen {
        DeleteMeasurementDialog(previewState(), onDismiss = {}, onConfirm = {})
    }
}
