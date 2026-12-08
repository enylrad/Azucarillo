package es.enylrad.azucarillo.feature.sites

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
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
import es.enylrad.azucarillo.core.bodymap.LabeledSiteTemplate
import es.enylrad.azucarillo.core.bodymap.accent
import es.enylrad.azucarillo.core.bodymap.enabledMarks
import es.enylrad.azucarillo.core.bodymap.nameRes
import es.enylrad.azucarillo.core.bodymap.rotationMarks
import es.enylrad.azucarillo.core.designsystem.component.AzButton
import es.enylrad.azucarillo.core.designsystem.component.AzButtonStyle
import es.enylrad.azucarillo.core.designsystem.component.AzCard
import es.enylrad.azucarillo.core.designsystem.component.AzDialog
import es.enylrad.azucarillo.core.designsystem.component.AzScreen
import es.enylrad.azucarillo.core.designsystem.component.AzSegmented
import es.enylrad.azucarillo.core.designsystem.component.AzText
import es.enylrad.azucarillo.core.designsystem.motion.azCrossfade
import es.enylrad.azucarillo.core.designsystem.motion.azEntrance
import es.enylrad.azucarillo.core.designsystem.preview.AzPreviewScreen
import es.enylrad.azucarillo.core.designsystem.theme.AppAccent
import es.enylrad.azucarillo.core.designsystem.theme.AzAccent
import es.enylrad.azucarillo.core.designsystem.theme.AzSpacing
import es.enylrad.azucarillo.core.designsystem.theme.AzucarilloTheme
import es.enylrad.azucarillo.core.designsystem.theme.ProvideAccent
import es.enylrad.azucarillo.core.rotation.model.Site
import es.enylrad.azucarillo.core.rotation.model.Zone
import es.enylrad.azucarillo.core.rotation.preview.PreviewRotation

@Composable
internal fun SitesScreen(onBack: () -> Unit, viewModel: SitesViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    SitesContent(
        state = state,
        onBack = onBack,
        onZoneSelected = viewModel::onZoneSelected,
        onModeSelected = viewModel::onModeSelected,
        onSiteClick = viewModel::onSiteClick,
        onEnableAll = viewModel::onEnableAll,
        onResetRequested = viewModel::onResetRequested,
        onResetDismissed = viewModel::onResetDismissed,
        onResetConfirmed = viewModel::onResetConfirmed,
    )
}

@Composable
private fun SitesContent(
    state: SitesUiState,
    onBack: () -> Unit,
    onZoneSelected: (Zone) -> Unit,
    onModeSelected: (SitesMode) -> Unit,
    onSiteClick: (Site) -> Unit,
    onEnableAll: () -> Unit,
    onResetRequested: () -> Unit,
    onResetDismissed: () -> Unit,
    onResetConfirmed: () -> Unit,
) {
    AppAccent(state.zone.accent)
    AzScreen(
        title = stringResource(R.string.sites_title),
        onBack = onBack,
        backDescription = stringResource(R.string.sites_back),
    ) {
        if (state.loading) return@AzScreen
        AzSegmented(
            options = Zone.entries,
            selected = state.zone,
            onSelect = onZoneSelected,
            label = { stringResource(it.nameRes) },
            modifier = Modifier.azEntrance(0),
        )
        AzSegmented(
            options = SitesMode.entries,
            selected = state.mode,
            onSelect = onModeSelected,
            label = { stringResource(it.labelRes) },
            modifier = Modifier.azEntrance(1),
        )
        TemplatesCard(state, onSiteClick, Modifier.azEntrance(2))
        Actions(state, onEnableAll, onResetRequested, Modifier.azEntrance(3))
    }
    if (state.confirmReset) {
        ResetDialog(state.zone, onResetDismissed, onResetConfirmed)
    }
}

/** The mode's hint, the zone's templates and how many of its points are on. */
@Composable
private fun TemplatesCard(state: SitesUiState, onSiteClick: (Site) -> Unit, modifier: Modifier = Modifier) {
    AzCard(modifier.fillMaxWidth(), glow = true) {
        AzText(
            text = stringResource(
                when (state.mode) {
                    SitesMode.Toggle -> R.string.sites_toggle_hint
                    SitesMode.ChooseNext -> R.string.sites_next_hint
                },
            ),
            style = AzucarilloTheme.typography.bodySmall,
            color = AzucarilloTheme.colors.textSecondary,
        )
        AnimatedContent(
            targetState = state.zone,
            transitionSpec = { azCrossfade() },
            label = "sitesZone",
        ) { zone ->
            Templates(zone, state, onSiteClick)
        }
        AzText(
            text = pluralStringResource(
                R.plurals.sites_enabled_count,
                state.enabledCount,
                state.enabledCount,
                Site.all(state.zone).size,
            ),
            style = AzucarilloTheme.typography.label,
            color = AzucarilloTheme.accent.main,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun Actions(
    state: SitesUiState,
    onEnableAll: () -> Unit,
    onResetRequested: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(AzSpacing.smallPlus)) {
        AzButton(
            text = stringResource(R.string.sites_enable_all),
            onClick = onEnableAll,
            icon = Icons.Rounded.DoneAll,
            style = AzButtonStyle.Secondary,
            enabled = state.disabled.any { it.zone == state.zone },
            modifier = Modifier.weight(1f),
        )
        AzButton(
            text = stringResource(R.string.sites_reset),
            onClick = onResetRequested,
            icon = Icons.Rounded.RestartAlt,
            style = AzButtonStyle.Secondary,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun ResetDialog(zone: Zone, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    ProvideAccent(AzAccent.Danger) {
        AzDialog(
            onDismissRequest = onDismiss,
            title = stringResource(R.string.sites_reset_title),
            actions = {
                AzButton(stringResource(R.string.sites_cancel), onDismiss, style = AzButtonStyle.Ghost)
                AzButton(stringResource(R.string.sites_reset_confirm), onConfirm, style = AzButtonStyle.Danger)
            },
        ) {
            AzText(
                stringResource(R.string.sites_reset_text, stringResource(zone.nameRes)),
                color = AzucarilloTheme.colors.textSecondary,
            )
        }
    }
}

/** The zone's templates, both sides together under their LEFT/RIGHT labels. */
@Composable
private fun Templates(zone: Zone, state: SitesUiState, onSiteClick: (Site) -> Unit) {
    val mark = when (state.mode) {
        SitesMode.Toggle -> enabledMarks(state.disabled)
        SitesMode.ChooseNext -> rotationMarks(state.next, state.disabled)
    }
    val activeSide = state.next?.side.takeIf { state.mode == SitesMode.ChooseNext }
    LabeledSiteTemplate(
        zone,
        mark,
        AzucarilloTheme.typography.title,
        activeSide = activeSide,
        onSiteClick = onSiteClick,
    )
}

/** [zone] in [mode], with the preview rotation's turned-off points and next point. */
private fun previewState(zone: Zone, mode: SitesMode): SitesUiState = SitesUiState(
    loading = false,
    zone = zone,
    mode = mode,
    disabled = PreviewRotation.disabled,
    next = PreviewRotation.state.nextSite(zone),
)

/** [SitesContent] with [state] and no-op callbacks, as each preview needs it. */
@Composable
private fun PreviewSitesContent(state: SitesUiState) {
    AzPreviewScreen {
        SitesContent(
            state = state,
            onBack = {},
            onZoneSelected = {},
            onModeSelected = {},
            onSiteClick = {},
            onEnableAll = {},
            onResetRequested = {},
            onResetDismissed = {},
            onResetConfirmed = {},
        )
    }
}

@PreviewLightDark
@Composable
private fun SitesContentTogglePreview() {
    PreviewSitesContent(previewState(Zone.ABDOMEN, SitesMode.Toggle))
}

@PreviewLightDark
@Composable
private fun SitesContentChooseNextPreview() {
    PreviewSitesContent(previewState(Zone.LEGS, SitesMode.ChooseNext))
}

/** Every point of the arms is on, so "All on" is disabled. */
@PreviewLightDark
@Composable
private fun SitesContentAllOnPreview() {
    PreviewSitesContent(previewState(Zone.ARMS, SitesMode.Toggle))
}

@PreviewLightDark
@Composable
private fun ResetDialogPreview() {
    AzPreviewScreen {
        ResetDialog(Zone.ABDOMEN, onDismiss = {}, onConfirm = {})
    }
}

private val SitesMode.labelRes: Int
    get() = when (this) {
        SitesMode.Toggle -> R.string.sites_mode_toggle
        SitesMode.ChooseNext -> R.string.sites_mode_next
    }
