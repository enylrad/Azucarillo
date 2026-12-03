package es.enylrad.azucarillo.feature.sites

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import es.enylrad.azucarillo.core.bodymap.SiteTemplate
import es.enylrad.azucarillo.core.bodymap.accent
import es.enylrad.azucarillo.core.bodymap.enabledMarks
import es.enylrad.azucarillo.core.bodymap.nameRes
import es.enylrad.azucarillo.core.bodymap.rotationMarks
import es.enylrad.azucarillo.core.bodymap.templateAspectRatio
import es.enylrad.azucarillo.core.designsystem.component.AzButton
import es.enylrad.azucarillo.core.designsystem.component.AzButtonStyle
import es.enylrad.azucarillo.core.designsystem.component.AzCard
import es.enylrad.azucarillo.core.designsystem.component.AzDialog
import es.enylrad.azucarillo.core.designsystem.component.AzScreen
import es.enylrad.azucarillo.core.designsystem.component.AzSegmented
import es.enylrad.azucarillo.core.designsystem.component.AzText
import es.enylrad.azucarillo.core.designsystem.motion.azEntrance
import es.enylrad.azucarillo.core.designsystem.theme.AppAccent
import es.enylrad.azucarillo.core.designsystem.theme.AzAccent
import es.enylrad.azucarillo.core.designsystem.theme.AzSpacing
import es.enylrad.azucarillo.core.designsystem.theme.AzucarilloTheme
import es.enylrad.azucarillo.core.designsystem.theme.ProvideAccent
import es.enylrad.azucarillo.core.rotation.model.Side
import es.enylrad.azucarillo.core.rotation.model.Site
import es.enylrad.azucarillo.core.rotation.model.Template
import es.enylrad.azucarillo.core.rotation.model.Zone
import es.enylrad.azucarillo.core.rotation.model.template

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
        AzCard(Modifier.fillMaxWidth().azEntrance(2), glow = true) {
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
                transitionSpec = { fadeIn() togetherWith fadeOut() },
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
        Row(Modifier.fillMaxWidth().azEntrance(3), horizontalArrangement = Arrangement.spacedBy(AzSpacing.smallPlus)) {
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
    if (state.confirmReset) {
        ProvideAccent(AzAccent.Danger) {
            AzDialog(
                onDismissRequest = onResetDismissed,
                title = stringResource(R.string.sites_reset_title),
                actions = {
                    AzButton(stringResource(R.string.sites_cancel), onResetDismissed, style = AzButtonStyle.Ghost)
                    AzButton(
                        stringResource(R.string.sites_reset_confirm),
                        onResetConfirmed,
                        style = AzButtonStyle.Danger,
                    )
                },
            ) {
                AzText(
                    stringResource(R.string.sites_reset_text, stringResource(state.zone.nameRes)),
                    color = AzucarilloTheme.colors.textSecondary,
                )
            }
        }
    }
}

/** The abdomen template (both lobes), or the two limb templates side by side. */
@Composable
private fun Templates(zone: Zone, state: SitesUiState, onSiteClick: (Site) -> Unit) {
    val mark = when (state.mode) {
        SitesMode.Toggle -> enabledMarks(state.disabled)
        SitesMode.ChooseNext -> rotationMarks(state.next, state.disabled)
    }
    when (zone.template) {
        Template.ABDOMEN -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
            SideLabels()
            SiteTemplate(
                zone,
                Side.LEFT,
                mark,
                Modifier.fillMaxWidth().aspectRatio(zone.templateAspectRatio),
                onSiteClick = onSiteClick,
            )
        }

        Template.LIMB -> Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(AzSpacing.medium)) {
            Side.entries.forEach { side ->
                Column(
                    Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(AzSpacing.xSmall),
                ) {
                    AzText(stringResource(side.nameRes), style = AzucarilloTheme.typography.title)
                    SiteTemplate(
                        zone,
                        side,
                        mark,
                        Modifier.fillMaxWidth().height(TemplateHeight),
                        onSiteClick = onSiteClick,
                    )
                }
            }
        }
    }
}

@Composable
private fun SideLabels() {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Side.entries.forEach { AzText(stringResource(it.nameRes), style = AzucarilloTheme.typography.title) }
    }
}

private val SitesMode.labelRes: Int
    get() = when (this) {
        SitesMode.Toggle -> R.string.sites_mode_toggle
        SitesMode.ChooseNext -> R.string.sites_mode_next
    }

private val TemplateHeight = 300.dp
