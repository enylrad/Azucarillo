package es.enylrad.azucarillo.feature.fingers

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import es.enylrad.azucarillo.core.bodymap.HandsMap
import es.enylrad.azucarillo.core.bodymap.describe
import es.enylrad.azucarillo.core.bodymap.fingerRotationMarks
import es.enylrad.azucarillo.core.bodymap.loudNameRes
import es.enylrad.azucarillo.core.bodymap.nameRes
import es.enylrad.azucarillo.core.designsystem.component.AzButton
import es.enylrad.azucarillo.core.designsystem.component.AzButtonDefaults
import es.enylrad.azucarillo.core.designsystem.component.AzCard
import es.enylrad.azucarillo.core.designsystem.component.AzIconButton
import es.enylrad.azucarillo.core.designsystem.component.AzScreen
import es.enylrad.azucarillo.core.designsystem.component.AzText
import es.enylrad.azucarillo.core.designsystem.component.Confetti
import es.enylrad.azucarillo.core.designsystem.component.Mascot
import es.enylrad.azucarillo.core.designsystem.component.MascotMood
import es.enylrad.azucarillo.core.designsystem.motion.AzSwap
import es.enylrad.azucarillo.core.designsystem.motion.azEntrance
import es.enylrad.azucarillo.core.designsystem.preview.AzPreviewScreen
import es.enylrad.azucarillo.core.designsystem.theme.AppAccent
import es.enylrad.azucarillo.core.designsystem.theme.AzAccent
import es.enylrad.azucarillo.core.designsystem.theme.AzSpacing
import es.enylrad.azucarillo.core.designsystem.theme.AzucarilloTheme
import es.enylrad.azucarillo.core.rotation.model.Fingertip
import es.enylrad.azucarillo.core.rotation.model.MeasurementReceipt
import es.enylrad.azucarillo.core.rotation.preview.PreviewFingers

@Composable
internal fun FingersScreen(
    onBack: () -> Unit,
    onOpenSetup: () -> Unit,
    onOpenHistory: () -> Unit,
    viewModel: FingersViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    FingersContent(
        state = state,
        onBack = onBack,
        onMeasured = viewModel::onMeasured,
        onUndo = viewModel::onUndo,
        onToastDismissed = viewModel::onToastDismissed,
        onOpenSetup = onOpenSetup,
        onOpenHistory = onOpenHistory,
    )
}

@Composable
private fun FingersContent(
    state: FingersUiState,
    onBack: () -> Unit,
    onMeasured: () -> Unit,
    onUndo: () -> Unit,
    onToastDismissed: () -> Unit,
    onOpenSetup: () -> Unit,
    onOpenHistory: () -> Unit,
) {
    AppAccent(AzAccent.Fingers)
    val canMark = !state.loading && !state.readOnly && state.next != null
    Box(Modifier.fillMaxSize()) {
        AzScreen(
            title = stringResource(R.string.fingers_title),
            onBack = onBack,
            backDescription = stringResource(R.string.fingers_back),
            actions = { if (!state.loading) HistoryButton(state.readOnly, onOpenHistory) },
            toast = state.justMarked?.let {
                stringResource(R.string.fingers_done_toast, it.measurement.fingertip.describe())
            },
            onToastDismiss = onToastDismissed,
            toastAction = stringResource(R.string.fingers_undo),
            onToastAction = onUndo,
            bottomBar = if (canMark) ({ MeasuredButton(onMeasured) }) else null,
        ) {
            if (state.loading) return@AzScreen
            // The scroll cuts whatever goes past its top, so the card leaves room there for its glow.
            AzCard(Modifier.padding(top = AzSpacing.xxLarge).fillMaxWidth().azEntrance(0), glow = true) {
                if (state.next == null) {
                    NoFingers(onOpenSetup.takeUnless { state.readOnly })
                } else {
                    NextFinger(state, state.next)
                }
            }
        }
        Confetti(trigger = state.celebration.takeIf { it > 0 })
    }
}

@Composable
private fun HistoryButton(readOnly: Boolean, onClick: () -> Unit) {
    AzIconButton(
        Icons.Rounded.Insights,
        stringResource(if (readOnly) R.string.fingers_open_history_parent else R.string.fingers_open_history),
        onClick,
    )
}

/** The finger that goes next, by name and on the hands. It stays put: only what changes is animated. */
@Composable
private fun NextFinger(state: FingersUiState, next: Fingertip) {
    Column(verticalArrangement = Arrangement.spacedBy(AzSpacing.large)) {
        AzText(
            stringResource(if (state.readOnly) R.string.fingers_next_title_parent else R.string.fingers_next_title),
            style = AzucarilloTheme.typography.caption,
            color = AzucarilloTheme.colors.textMuted,
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AzSpacing.medium),
        ) {
            Mascot(
                mood = if (state.justMarked != null) MascotMood.Celebrating else MascotMood.Cheering,
                size = MascotSize,
                celebrateKey = state.celebration.takeIf { it > 0 },
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(AzSpacing.hairline)) {
                AzSwap(next.finger) { finger -> Headline(stringResource(finger.nameRes)) }
                AzSwap(next.side) { side ->
                    Headline(
                        stringResource(R.string.fingers_hand, stringResource(side.loudNameRes)),
                        color = AzucarilloTheme.accent.main,
                    )
                }
            }
        }
        HandsMap(
            mark = fingerRotationMarks(next, state.disabled),
            highlight = next,
            contentDescription = next.describe(),
        )
    }
}

/** One big line that shrinks only if needed: a word like IZQUIERDA must never break. */
@Composable
private fun Headline(text: String, color: Color = Color.Unspecified) {
    val style = AzucarilloTheme.typography.headline
    AzText(
        text,
        // As wide as the column, so a longer or shorter word fades in place without sliding sideways.
        modifier = Modifier.fillMaxWidth(),
        style = style,
        color = color,
        maxLines = 1,
        autoSize = TextAutoSize.StepBased(minFontSize = HeadlineMinSize, maxFontSize = style.fontSize),
    )
}

/** Every finger is off; the child's phone can turn some on ([onOpenSetup] is null on a parent's). */
@Composable
private fun NoFingers(onOpenSetup: (() -> Unit)?) {
    Column(
        Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(AzSpacing.medium),
    ) {
        Mascot(mood = MascotMood.Cheering, size = MascotSize)
        AzText(
            stringResource(if (onOpenSetup == null) R.string.fingers_none_parent else R.string.fingers_none),
            style = AzucarilloTheme.typography.title,
            textAlign = TextAlign.Center,
        )
        if (onOpenSetup != null) {
            AzButton(stringResource(R.string.fingers_choose), onOpenSetup, icon = Icons.Rounded.Tune)
        }
    }
}

@Composable
private fun MeasuredButton(onMeasured: () -> Unit) {
    AzButton(
        text = stringResource(R.string.fingers_measured),
        onClick = onMeasured,
        icon = Icons.Rounded.TouchApp,
        modifier = Modifier
            .fillMaxWidth()
            .height(AzButtonDefaults.MainHeight),
    )
}

/** The preview rotation's next finger. A function, so the app never builds it when it loads this file. */
private fun previewState() = FingersUiState(
    loading = false,
    next = PreviewFingers.state.next,
    disabled = PreviewFingers.disabled,
)

/** [FingersContent] with [state] and no-op callbacks, as each preview needs it. */
@Composable
private fun PreviewFingersContent(state: FingersUiState) {
    AzPreviewScreen {
        FingersContent(
            state = state,
            onBack = {},
            onMeasured = {},
            onUndo = {},
            onToastDismissed = {},
            onOpenSetup = {},
            onOpenHistory = {},
        )
    }
}

@PreviewLightDark
@Composable
private fun FingersContentPreview() {
    PreviewFingersContent(previewState())
}

@PreviewLightDark
@Composable
private fun FingersContentJustMarkedPreview() {
    val receipt = MeasurementReceipt(PreviewFingers.measurements.last(), previousCursor = 0)
    PreviewFingersContent(previewState().copy(justMarked = receipt))
}

@PreviewLightDark
@Composable
private fun FingersContentReadOnlyPreview() {
    PreviewFingersContent(previewState().copy(readOnly = true))
}

@PreviewLightDark
@Composable
private fun FingersContentNoFingersPreview() {
    PreviewFingersContent(FingersUiState(loading = false, disabled = Fingertip.ALL.toSet()))
}

private val MascotSize = 68.dp

/** The smallest the finger's and hand's names may shrink to fit one line. */
private val HeadlineMinSize = 18.sp
