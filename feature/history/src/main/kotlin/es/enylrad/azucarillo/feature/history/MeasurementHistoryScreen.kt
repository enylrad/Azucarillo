package es.enylrad.azucarillo.feature.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import es.enylrad.azucarillo.core.bodymap.HandsMap
import es.enylrad.azucarillo.core.bodymap.describe
import es.enylrad.azucarillo.core.designsystem.component.AzCard
import es.enylrad.azucarillo.core.designsystem.component.AzText
import es.enylrad.azucarillo.core.designsystem.motion.azEntrance
import es.enylrad.azucarillo.core.designsystem.preview.AzPreviewScreen
import es.enylrad.azucarillo.core.designsystem.theme.AppAccent
import es.enylrad.azucarillo.core.designsystem.theme.AzAccent
import es.enylrad.azucarillo.core.designsystem.theme.AzSpacing
import es.enylrad.azucarillo.core.designsystem.theme.AzucarilloTheme
import es.enylrad.azucarillo.core.rotation.model.Fingertip
import es.enylrad.azucarillo.core.rotation.model.Measurement
import es.enylrad.azucarillo.core.rotation.model.usageByFingertip
import es.enylrad.azucarillo.core.rotation.preview.PreviewFingers
import es.enylrad.azucarillo.core.rotation.preview.PreviewRotation
import es.enylrad.azucarillo.core.ui.text.dayLabel
import es.enylrad.azucarillo.core.ui.text.timeLabel
import es.enylrad.azucarillo.feature.editor.MeasurementEditor
import java.time.YearMonth

@Composable
internal fun MeasurementHistoryScreen(
    onBack: () -> Unit,
    viewModel: MeasurementHistoryViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    MeasurementHistoryContent(state = state, actions = viewModel.actions, onBack = onBack)
}

@Composable
private fun MeasurementHistoryContent(
    state: HistoryUiState<Measurement, Fingertip>,
    actions: HistoryActions<Fingertip>,
    onBack: () -> Unit,
) {
    AppAccent(AzAccent.Fingers)
    HistoryContent(
        state = state,
        texts = MeasurementTexts,
        actions = actions,
        onBack = onBack,
        timeAccent = { AzAccent.Fingers },
        use = { AzText(it.fingertip.describe(), style = AzucarilloTheme.typography.label) },
        editor = { id, onDismiss -> MeasurementEditor(measurementId = id, onDismiss = onDismiss) },
        map = { onEdit -> MeasurementMap(state, actions.onPointClick, onEdit) },
    )
}

/** The hands of the chosen period, every fingertip colored by recency. */
@Composable
private fun MeasurementMap(
    state: HistoryUiState<Measurement, Fingertip>,
    onFingertipClick: (Fingertip) -> Unit,
    onEdit: ((Measurement) -> Unit)?,
) {
    AzCard(Modifier.fillMaxWidth().azEntrance(2), glow = true) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AzSpacing.large),
        ) {
            AzText(
                pluralStringResource(R.plurals.measurements_total, state.uses.size, state.uses.size),
                modifier = Modifier.weight(1f),
                style = AzucarilloTheme.typography.headline,
            )
            Legend()
        }
        HandsMap(
            mark = recencyMarks(state),
            modifier = Modifier.padding(top = AzSpacing.medium),
            highlight = state.selected,
            onFingertipClick = onFingertipClick,
            contentDescription = stringResource(R.string.measurements_hands_description),
        )
    }
    SelectedPoint(
        state = state,
        name = { it.describe() },
        row = { measurement ->
            stringResource(
                R.string.measurements_row,
                dayLabel(measurement.day, state.today),
                timeLabel(measurement.at),
            )
        },
        onEdit = onEdit,
        modifier = Modifier.azEntrance(3),
    )
}

/** The preview checks on the preview day. A function, so the app never builds them when it loads this file. */
private fun previewState(): HistoryUiState<Measurement, Fingertip> {
    val newestFirst = PreviewFingers.measurements.reversed()
    val month = YearMonth.from(PreviewRotation.today)
    return HistoryUiState(
        loading = false,
        today = PreviewRotation.today,
        uses = newestFirst,
        usage = usageByFingertip(newestFirst),
        month = month,
        monthUses = newestFirst.filter { YearMonth.from(it.day) == month },
        firstDay = newestFirst.last().day,
    )
}

/** [MeasurementHistoryContent] with [state] and no-op callbacks, as each preview needs it. */
@Composable
private fun PreviewMeasurementHistoryContent(state: HistoryUiState<Measurement, Fingertip>) {
    AzPreviewScreen {
        MeasurementHistoryContent(state = state, actions = HistoryActions(), onBack = {})
    }
}

@PreviewLightDark
@Composable
private fun MeasurementHistoryContentMapPreview() {
    val state = previewState()
    PreviewMeasurementHistoryContent(state.copy(selected = state.uses.first().fingertip))
}

@PreviewLightDark
@Composable
private fun MeasurementHistoryContentHistoryPreview() {
    PreviewMeasurementHistoryContent(previewState().copy(tab = HistoryTab.History))
}

@PreviewLightDark
@Composable
private fun MeasurementHistoryContentHistoryEmptyPreview() {
    val empty = previewState().copy(
        tab = HistoryTab.History,
        uses = emptyList(),
        usage = emptyMap(),
        monthUses = emptyList(),
        firstDay = null,
    )
    PreviewMeasurementHistoryContent(empty)
}

@PreviewLightDark
@Composable
private fun MeasurementHistoryContentParentPreview() {
    PreviewMeasurementHistoryContent(previewState().copy(tab = HistoryTab.History, readOnly = true))
}

private val MeasurementTexts = HistoryTexts(
    title = R.string.measurements_title,
    titleParent = R.string.measurements_title_parent,
    total = R.plurals.measurements_total,
    monthEmpty = R.string.measurements_month_empty,
)
