package es.enylrad.azucarillo.feature.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import es.enylrad.azucarillo.core.bodymap.BodyMap
import es.enylrad.azucarillo.core.bodymap.LabeledSiteTemplate
import es.enylrad.azucarillo.core.bodymap.SiteMark
import es.enylrad.azucarillo.core.bodymap.accent
import es.enylrad.azucarillo.core.bodymap.describe
import es.enylrad.azucarillo.core.bodymap.icon
import es.enylrad.azucarillo.core.bodymap.nameRes
import es.enylrad.azucarillo.core.designsystem.component.AzCard
import es.enylrad.azucarillo.core.designsystem.component.AzIcon
import es.enylrad.azucarillo.core.designsystem.component.AzText
import es.enylrad.azucarillo.core.designsystem.motion.azEntrance
import es.enylrad.azucarillo.core.designsystem.preview.AzPreviewScreen
import es.enylrad.azucarillo.core.designsystem.theme.AppAccent
import es.enylrad.azucarillo.core.designsystem.theme.AzAccent
import es.enylrad.azucarillo.core.designsystem.theme.AzIconSize
import es.enylrad.azucarillo.core.designsystem.theme.AzSpacing
import es.enylrad.azucarillo.core.designsystem.theme.AzucarilloTheme
import es.enylrad.azucarillo.core.designsystem.theme.accentColors
import es.enylrad.azucarillo.core.rotation.model.Injection
import es.enylrad.azucarillo.core.rotation.model.Site
import es.enylrad.azucarillo.core.rotation.model.Zone
import es.enylrad.azucarillo.core.rotation.model.usageBySite
import es.enylrad.azucarillo.core.rotation.preview.PreviewRotation
import es.enylrad.azucarillo.core.ui.text.dayLabel
import es.enylrad.azucarillo.core.ui.text.timeLabel
import es.enylrad.azucarillo.feature.editor.InjectionEditor
import java.time.YearMonth

@Composable
internal fun ControlScreen(onBack: () -> Unit, viewModel: ControlViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    ControlContent(state = state, actions = viewModel.actions, onBack = onBack)
}

@Composable
private fun ControlContent(
    state: HistoryUiState<Injection, Site>,
    actions: HistoryActions<Site>,
    onBack: () -> Unit,
) {
    AppAccent(AzAccent.Brand)
    HistoryContent(
        state = state,
        texts = ControlTexts,
        actions = actions,
        onBack = onBack,
        timeAccent = { it.site.zone.accent },
        use = { MealAndSite(it) },
        editor = { id, onDismiss -> InjectionEditor(injectionId = id, onDismiss = onDismiss) },
        map = { onEdit -> InjectionMap(state, actions.onPointClick, onEdit) },
    )
}

/** The body map and templates of the chosen period, colored by recency. */
@Composable
private fun InjectionMap(
    state: HistoryUiState<Injection, Site>,
    onSiteClick: (Site) -> Unit,
    onEdit: ((Injection) -> Unit)?,
) {
    val marks = recencyMarks(state)
    AzCard(Modifier.fillMaxWidth().azEntrance(2), glow = true) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AzSpacing.large),
        ) {
            BodyMap(
                modifier = Modifier.width(BodyMapWidth),
                highlight = state.selected,
                dots = Site.ALL.associateWith { marks(it).fill },
                dotRadius = SITE_DOT_RADIUS,
                onSiteClick = onSiteClick,
                contentDescription = stringResource(R.string.control_body_description),
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(AzSpacing.smallPlus)) {
                AzText(
                    pluralStringResource(R.plurals.control_total, state.uses.size, state.uses.size),
                    style = AzucarilloTheme.typography.headline,
                )
                Zone.entries.forEach { zone -> ZoneCount(zone, state.uses.count { it.site.zone == zone }) }
                Legend()
            }
        }
    }
    SelectedPoint(
        state = state,
        name = { it.describe() },
        row = { injection ->
            stringResource(
                R.string.control_site_row,
                dayLabel(injection.day, state.today),
                timeLabel(injection.at),
                stringResource(injection.meal.nameRes),
            )
        },
        onEdit = onEdit,
        modifier = Modifier.azEntrance(3),
    )
    Zone.entries.forEachIndexed { index, zone ->
        ZoneTemplates(zone, marks, onSiteClick, Modifier.azEntrance(4 + index))
    }
}

/** An injection in its day's card: the meal over the point. */
@Composable
private fun MealAndSite(injection: Injection) {
    Column {
        AzText(stringResource(injection.meal.nameRes), style = AzucarilloTheme.typography.label)
        AzText(
            injection.site.describe(),
            style = AzucarilloTheme.typography.bodySmall,
            color = AzucarilloTheme.colors.textSecondary,
        )
    }
}

@Composable
private fun ZoneCount(zone: Zone, count: Int) {
    val accent = accentColors(zone.accent, AzucarilloTheme.colors.isDark)
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(AzSpacing.small)) {
        AzIcon(zone.icon, contentDescription = null, tint = accent.main, size = AzIconSize.small)
        AzText(
            stringResource(zone.nameRes),
            style = AzucarilloTheme.typography.bodySmall,
            modifier = Modifier.weight(1f),
        )
        AzText(count.toString(), style = AzucarilloTheme.typography.numeric, color = accent.main)
    }
}

/** One zone's templates colored by recency: easy to see which points rest and which repeat. */
@Composable
private fun ZoneTemplates(
    zone: Zone,
    marks: (Site) -> SiteMark,
    onSiteClick: (Site) -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = accentColors(zone.accent, AzucarilloTheme.colors.isDark)
    AzCard(modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AzSpacing.small),
        ) {
            AzIcon(zone.icon, contentDescription = null, tint = accent.main)
            AzText(stringResource(zone.nameRes), style = AzucarilloTheme.typography.title)
        }
        val labelStyle = AzucarilloTheme.typography.label.copy(color = AzucarilloTheme.colors.textSecondary)
        LabeledSiteTemplate(zone, marks, labelStyle, onSiteClick = onSiteClick)
    }
}

/**
 * The preview week, as the map and history tabs see it on the preview day. A function, not a property, so the app
 * never builds it when it loads this file.
 */
private fun previewState(): HistoryUiState<Injection, Site> {
    val newestFirst = PreviewRotation.injections.reversed()
    val today = PreviewRotation.today
    val month = YearMonth.from(today)
    return HistoryUiState(
        loading = false,
        today = today,
        uses = newestFirst,
        usage = usageBySite(newestFirst),
        month = month,
        monthUses = newestFirst.filter { YearMonth.from(it.day) == month },
        firstDay = newestFirst.lastOrNull()?.day,
    )
}

/** [ControlContent] with [state] and no-op callbacks, as each preview needs it. */
@Composable
private fun PreviewControlContent(state: HistoryUiState<Injection, Site>) {
    AzPreviewScreen {
        ControlContent(state = state, actions = HistoryActions(), onBack = {})
    }
}

@PreviewLightDark
@Composable
private fun ControlContentMapPreview() {
    val state = previewState()
    PreviewControlContent(state.copy(selected = state.uses.first().site))
}

@PreviewLightDark
@Composable
private fun ControlContentHistoryPreview() {
    PreviewControlContent(previewState().copy(tab = HistoryTab.History))
}

@PreviewLightDark
@Composable
private fun ControlContentHistoryEmptyPreview() {
    val empty = previewState().copy(
        tab = HistoryTab.History,
        uses = emptyList(),
        usage = emptyMap(),
        monthUses = emptyList(),
        firstDay = null,
    )
    PreviewControlContent(empty)
}

@PreviewLightDark
@Composable
private fun ControlContentParentPreview() {
    PreviewControlContent(previewState().copy(tab = HistoryTab.History, readOnly = true))
}

private val ControlTexts = HistoryTexts(
    title = R.string.control_title,
    titleParent = R.string.control_title_parent,
    total = R.plurals.control_total,
    monthEmpty = R.string.control_month_empty,
)

private val BodyMapWidth = 150.dp

/** The recency dots, in body units: a little bigger than BodyMap's default, so their colors read. */
private const val SITE_DOT_RADIUS = 0.22f
