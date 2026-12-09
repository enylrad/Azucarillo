package es.enylrad.azucarillo.feature.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import es.enylrad.azucarillo.core.bodymap.LabeledSiteTemplate
import es.enylrad.azucarillo.core.bodymap.MealChip
import es.enylrad.azucarillo.core.bodymap.MealChipSize
import es.enylrad.azucarillo.core.bodymap.accent
import es.enylrad.azucarillo.core.bodymap.describe
import es.enylrad.azucarillo.core.bodymap.nameRes
import es.enylrad.azucarillo.core.bodymap.selectionMarks
import es.enylrad.azucarillo.core.designsystem.component.AzButton
import es.enylrad.azucarillo.core.designsystem.component.AzButtonStyle
import es.enylrad.azucarillo.core.designsystem.component.AzDialog
import es.enylrad.azucarillo.core.designsystem.component.AzSegmented
import es.enylrad.azucarillo.core.designsystem.component.AzText
import es.enylrad.azucarillo.core.designsystem.component.AzTimeStepper
import es.enylrad.azucarillo.core.designsystem.component.TimeStepperDescriptions
import es.enylrad.azucarillo.core.designsystem.preview.AzPreviewScreen
import es.enylrad.azucarillo.core.designsystem.theme.AzAccent
import es.enylrad.azucarillo.core.designsystem.theme.AzSpacing
import es.enylrad.azucarillo.core.designsystem.theme.AzucarilloTheme
import es.enylrad.azucarillo.core.designsystem.theme.ProvideAccent
import es.enylrad.azucarillo.core.rotation.model.Meal
import es.enylrad.azucarillo.core.rotation.model.Site
import es.enylrad.azucarillo.core.rotation.model.Zone
import es.enylrad.azucarillo.core.rotation.preview.PreviewRotation
import es.enylrad.azucarillo.core.ui.text.dayLabel
import es.enylrad.azucarillo.core.ui.text.timeLabel
import java.time.LocalTime

/**
 * Dialog to correct a recorded injection, for when the child marked the wrong point, zone, meal or
 * time: change any of them, or delete it. Embedded by the home and control screens.
 */
@Composable
fun InjectionEditor(injectionId: Long, onDismiss: () -> Unit) {
    val viewModel: EditorViewModel = hiltViewModel(key = "injection-editor")
    LaunchedEffect(injectionId) { viewModel.load(injectionId) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val close = {
        viewModel.onClosed()
        onDismiss()
    }
    LaunchedEffect(state.finished) { if (state.finished) close() }
    if (state.loading || state.original == null) return
    EditorDialog(
        state = state,
        onDismiss = close,
        onZoneSelected = viewModel::onZoneSelected,
        onSiteSelected = viewModel::onSiteSelected,
        onMealSelected = viewModel::onMealSelected,
        onTimeChanged = viewModel::onTimeChanged,
        onSave = viewModel::onSave,
        onDeleteRequested = viewModel::onDeleteRequested,
    )
    if (state.confirmDelete) {
        DeleteDialog(state, onDismiss = viewModel::onDeleteDismissed, onConfirm = viewModel::onDeleteConfirmed)
    }
}

@Composable
private fun EditorDialog(
    state: EditorUiState,
    onDismiss: () -> Unit,
    onZoneSelected: (Zone) -> Unit,
    onSiteSelected: (Site) -> Unit,
    onMealSelected: (Meal) -> Unit,
    onTimeChanged: (LocalTime) -> Unit,
    onSave: () -> Unit,
    onDeleteRequested: () -> Unit,
) {
    val colors = AzucarilloTheme.colors
    val original = state.original ?: return
    ProvideAccent(state.zone.accent) {
        AzDialog(
            onDismissRequest = onDismiss,
            title = stringResource(R.string.editor_title),
            actions = {
                AzButton(stringResource(R.string.editor_cancel), onDismiss, style = AzButtonStyle.Ghost)
                AzButton(stringResource(R.string.editor_save), onSave, enabled = state.canSave)
            },
        ) {
            AzText(
                stringResource(
                    R.string.editor_recorded,
                    dayLabel(original.day, state.today),
                    timeLabel(original.at),
                    original.site.describe(),
                ),
                style = AzucarilloTheme.typography.bodySmall,
                color = colors.textSecondary,
            )
            AzSegmented(
                options = Zone.entries,
                selected = state.zone,
                onSelect = onZoneSelected,
                label = { stringResource(it.nameRes) },
            )
            Caption(stringResource(R.string.editor_point))
            Templates(state.zone, state.site, onSiteSelected)
            Caption(stringResource(R.string.editor_meal))
            MealChoice(state.meal, onMealSelected)
            Caption(stringResource(R.string.editor_time))
            AzTimeStepper(
                time = state.time,
                onTimeChange = onTimeChanged,
                compact = true,
                descriptions = TimeStepperDescriptions(
                    hourMinus = stringResource(R.string.editor_hour_minus),
                    hourPlus = stringResource(R.string.editor_hour_plus),
                    minuteMinus = stringResource(R.string.editor_minute_minus),
                    minutePlus = stringResource(R.string.editor_minute_plus),
                ),
            )
            Spacer(Modifier.height(AzSpacing.xxSmall))
            ProvideAccent(AzAccent.Danger) {
                AzButton(
                    text = stringResource(R.string.editor_delete),
                    onClick = onDeleteRequested,
                    icon = Icons.Rounded.Delete,
                    style = AzButtonStyle.Secondary,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun Caption(text: String) {
    AzText(text.uppercase(), style = AzucarilloTheme.typography.caption, color = AzucarilloTheme.colors.textMuted)
}

/** The zone's templates, both sides together; tapping a point picks it. */
@Composable
private fun Templates(zone: Zone, selected: Site?, onSiteSelected: (Site) -> Unit) {
    val marks = selectionMarks(selected)
    LabeledSiteTemplate(zone, marks, AzucarilloTheme.typography.label, onSiteClick = onSiteSelected)
}

/** The five meals as small round buttons; the chosen one is filled. */
@Composable
private fun MealChoice(selected: Meal, onSelect: (Meal) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Meal.entries.forEach { meal ->
            MealChip(meal, selected = meal == selected, onClick = { onSelect(meal) }, size = MealChipSize.Compact)
        }
    }
}

@Composable
private fun DeleteDialog(state: EditorUiState, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    val original = state.original ?: return
    ProvideAccent(AzAccent.Danger) {
        AzDialog(
            onDismissRequest = onDismiss,
            title = stringResource(R.string.editor_delete_title),
            actions = {
                AzButton(stringResource(R.string.editor_cancel), onDismiss, style = AzButtonStyle.Ghost)
                AzButton(stringResource(R.string.editor_delete_confirm), onConfirm, style = AzButtonStyle.Danger)
            },
        ) {
            AzText(
                stringResource(
                    R.string.editor_delete_text,
                    dayLabel(original.day, state.today),
                    timeLabel(original.at),
                    stringResource(original.meal.nameRes),
                    original.site.describe(),
                ),
                color = AzucarilloTheme.colors.textSecondary,
            )
        }
    }
}

/**
 * The editor opened on the preview day's latest injection, as the view model loads it. A function, not a property,
 * so the app never builds it when it loads this file.
 */
private fun previewState(): EditorUiState {
    val injection = PreviewRotation.injections.last()
    return EditorUiState(
        loading = false,
        original = injection,
        today = PreviewRotation.today,
        zone = injection.site.zone,
        site = injection.site,
        meal = injection.meal,
        time = injection.at.toLocalTime(),
    )
}

/** [EditorDialog] with [state] and no-op callbacks, as each preview needs it. */
@Composable
private fun PreviewEditorDialog(state: EditorUiState) {
    AzPreviewScreen {
        EditorDialog(
            state = state,
            onDismiss = {},
            onZoneSelected = {},
            onSiteSelected = {},
            onMealSelected = {},
            onTimeChanged = {},
            onSave = {},
            onDeleteRequested = {},
        )
    }
}

@PreviewLightDark
@Composable
private fun EditorDialogPreview() {
    PreviewEditorDialog(previewState())
}

/** Another zone chosen and no point of it picked yet, so it can't be saved. */
@PreviewLightDark
@Composable
private fun EditorDialogNoSitePreview() {
    val state = previewState()
    val otherZone = Zone.entries.first { it != state.zone }
    PreviewEditorDialog(state.copy(zone = otherZone, site = null))
}

@PreviewLightDark
@Composable
private fun DeleteDialogPreview() {
    AzPreviewScreen {
        DeleteDialog(previewState(), onDismiss = {}, onConfirm = {})
    }
}
