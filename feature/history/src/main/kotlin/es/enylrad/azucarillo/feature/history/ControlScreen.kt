package es.enylrad.azucarillo.feature.history

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.Dp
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
import es.enylrad.azucarillo.core.bodymap.recencyColor
import es.enylrad.azucarillo.core.designsystem.component.AzCard
import es.enylrad.azucarillo.core.designsystem.component.AzIcon
import es.enylrad.azucarillo.core.designsystem.component.AzIconButton
import es.enylrad.azucarillo.core.designsystem.component.AzScreen
import es.enylrad.azucarillo.core.designsystem.component.AzSegmented
import es.enylrad.azucarillo.core.designsystem.component.AzText
import es.enylrad.azucarillo.core.designsystem.motion.AzMotion
import es.enylrad.azucarillo.core.designsystem.motion.azCrossfade
import es.enylrad.azucarillo.core.designsystem.motion.azEntrance
import es.enylrad.azucarillo.core.designsystem.motion.pressScale
import es.enylrad.azucarillo.core.designsystem.preview.AzPreviewScreen
import es.enylrad.azucarillo.core.designsystem.theme.AppAccent
import es.enylrad.azucarillo.core.designsystem.theme.AzAccent
import es.enylrad.azucarillo.core.designsystem.theme.AzIconSize
import es.enylrad.azucarillo.core.designsystem.theme.AzSpacing
import es.enylrad.azucarillo.core.designsystem.theme.AzStroke
import es.enylrad.azucarillo.core.designsystem.theme.AzucarilloTheme
import es.enylrad.azucarillo.core.designsystem.theme.accentColors
import es.enylrad.azucarillo.core.rotation.model.Injection
import es.enylrad.azucarillo.core.rotation.model.Recency
import es.enylrad.azucarillo.core.rotation.model.Site
import es.enylrad.azucarillo.core.rotation.model.Zone
import es.enylrad.azucarillo.core.rotation.model.usageBySite
import es.enylrad.azucarillo.core.rotation.preview.PreviewRotation
import es.enylrad.azucarillo.core.ui.text.dayLabel
import es.enylrad.azucarillo.core.ui.text.timeLabel
import es.enylrad.azucarillo.feature.editor.InjectionEditor
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter

@Composable
internal fun ControlScreen(onBack: () -> Unit, viewModel: ControlViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    ControlContent(
        state = state,
        onBack = onBack,
        onTabSelected = viewModel.actions.onTabSelected,
        onPeriodSelected = viewModel.actions.onPeriodSelected,
        onSiteClick = viewModel.actions.onPointClick,
        onPreviousMonth = viewModel.actions.onPreviousMonth,
        onNextMonth = viewModel.actions.onNextMonth,
    )
}

@Composable
private fun ControlContent(
    state: HistoryUiState<Injection, Site>,
    onBack: () -> Unit,
    onTabSelected: (HistoryTab) -> Unit,
    onPeriodSelected: (Period) -> Unit,
    onSiteClick: (Site) -> Unit,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
) {
    AppAccent(AzAccent.Brand)
    // The injection open in the editor; any history row opens it, to fix or delete it. On a
    // parent's phone the history is the child's: nothing opens.
    var editing by rememberSaveable { mutableStateOf<Long?>(null) }
    val onEdit: ((Injection) -> Unit)? = if (state.readOnly) null else { injection -> editing = injection.id }
    AzScreen(
        title = stringResource(if (state.readOnly) R.string.control_title_parent else R.string.control_title),
        onBack = onBack,
        backDescription = stringResource(R.string.control_back),
    ) {
        if (state.loading) return@AzScreen
        AzSegmented(
            options = HistoryTab.entries,
            selected = state.tab,
            onSelect = onTabSelected,
            label = { stringResource(it.labelRes) },
            modifier = Modifier.azEntrance(0),
        )
        AnimatedContent(
            targetState = state.tab,
            transitionSpec = { azCrossfade() },
            label = "controlTab",
        ) { tab ->
            Column(verticalArrangement = Arrangement.spacedBy(AzSpacing.large)) {
                when (tab) {
                    HistoryTab.Map -> MapTab(state, onPeriodSelected, onSiteClick, onEdit)
                    HistoryTab.History -> HistoryTab(state, onPreviousMonth, onNextMonth, onEdit)
                }
            }
        }
    }
    editing?.takeUnless { state.readOnly }?.let { id ->
        InjectionEditor(injectionId = id, onDismiss = { editing = null })
    }
}

/** The body map and templates of the chosen period, colored by recency. */
@Composable
private fun MapTab(
    state: HistoryUiState<Injection, Site>,
    onPeriodSelected: (Period) -> Unit,
    onSiteClick: (Site) -> Unit,
    onEdit: ((Injection) -> Unit)?,
) {
    AzSegmented(
        options = Period.entries,
        selected = state.period,
        onSelect = onPeriodSelected,
        label = { stringResource(it.labelRes) },
        modifier = Modifier.azEntrance(1),
    )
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
    SelectedSite(state, onEdit, Modifier.azEntrance(3))
    Zone.entries.forEachIndexed { index, zone ->
        ZoneTemplates(zone, marks, onSiteClick, Modifier.azEntrance(4 + index))
    }
}

/** One month of injections, day by day, with arrows to move between months. */
@Composable
private fun HistoryTab(
    state: HistoryUiState<Injection, Site>,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onEdit: ((Injection) -> Unit)?,
) {
    MonthPicker(state, onPreviousMonth, onNextMonth, Modifier.azEntrance(1))
    AnimatedContent(
        targetState = state.month to state.byDay,
        transitionSpec = { azCrossfade() },
        contentKey = { it.first },
        label = "historyMonth",
    ) { (_, days) ->
        Column(verticalArrangement = Arrangement.spacedBy(AzSpacing.large)) {
            if (days.isEmpty()) {
                AzText(stringResource(R.string.control_month_empty), color = AzucarilloTheme.colors.textSecondary)
            }
            days.forEach { (day, list) -> DayCard(day, state.today, list, onEdit) }
        }
    }
}

@Composable
private fun MonthPicker(
    state: HistoryUiState<Injection, Site>,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val locale = LocalConfiguration.current.locales[0]
    val name = state.month.format(DateTimeFormatter.ofPattern("LLLL yyyy", locale))
        .replaceFirstChar { it.titlecase(locale) }
    AzCard(modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            AzIconButton(
                Icons.Rounded.ChevronLeft,
                stringResource(R.string.control_month_previous),
                onPrevious,
                enabled = state.canGoBack,
            )
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                AzText(name, style = AzucarilloTheme.typography.title, textAlign = TextAlign.Center)
                AzText(
                    pluralStringResource(
                        R.plurals.control_total,
                        state.monthUses.size,
                        state.monthUses.size,
                    ),
                    style = AzucarilloTheme.typography.bodySmall,
                    color = AzucarilloTheme.colors.textSecondary,
                )
            }
            AzIconButton(
                Icons.Rounded.ChevronRight,
                stringResource(R.string.control_month_next),
                onNext,
                enabled = state.canGoForward,
            )
        }
    }
}

/** Colors each site by how recently it was used in the period, with its use count. */
@Composable
private fun recencyMarks(state: HistoryUiState<Injection, Site>): (Site) -> SiteMark {
    val colors = AzucarilloTheme.colors
    val byRecency = Recency.entries.associateWith { recencyColor(it) }
    return { site ->
        val recency = state.usage[site]?.recency(state.today) ?: Recency.NEVER
        SiteMark(
            fill = byRecency.getValue(recency),
            content = if (recency == Recency.NEVER) colors.textMuted else colors.onAccent,
            pulse = site == state.selected,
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

@Composable
private fun Legend() {
    Column(verticalArrangement = Arrangement.spacedBy(AzSpacing.xxSmall)) {
        Recency.entries.forEach { recency ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(AzSpacing.xSmall),
            ) {
                Box(
                    Modifier
                        .size(LegendDotSize)
                        .clip(CircleShape)
                        .background(recencyColor(recency))
                        .border(AzStroke.thin, AzucarilloTheme.colors.bodyOutline, CircleShape),
                )
                AzText(
                    stringResource(recency.labelRes),
                    style = AzucarilloTheme.typography.caption,
                    color = AzucarilloTheme.colors.textSecondary,
                )
            }
        }
    }
}

/** Details of the tapped site: how many times and when it was used in the period. */
@Composable
private fun SelectedSite(
    state: HistoryUiState<Injection, Site>,
    onEdit: ((Injection) -> Unit)?,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(visible = state.selected != null, modifier = modifier) {
        val site = state.selected ?: return@AnimatedVisibility
        val list = state.selectedUses
        AzCard(Modifier.fillMaxWidth()) {
            AzText(site.describe(), style = AzucarilloTheme.typography.title)
            AzText(
                pluralStringResource(R.plurals.control_site_count, list.size, list.size),
                style = AzucarilloTheme.typography.bodySmall,
                color = AzucarilloTheme.colors.textSecondary,
            )
            list.take(MAX_SITE_ROWS).forEach { injection ->
                EditableRow(onClick = onEdit?.let { { it(injection) } }) {
                    AzText(
                        stringResource(
                            R.string.control_site_row,
                            dayLabel(injection.day, state.today),
                            timeLabel(injection.at),
                            stringResource(injection.meal.nameRes),
                        ),
                        style = AzucarilloTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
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

@Composable
private fun DayCard(day: LocalDate, today: LocalDate, injections: List<Injection>, onEdit: ((Injection) -> Unit)?) {
    val timeStyle = AzucarilloTheme.typography.numeric
    val timeModifier = Modifier.width(widestTimeWidth(timeStyle))
    AzCard(Modifier.fillMaxWidth()) {
        AzText(dayLabel(day, today), style = AzucarilloTheme.typography.title)
        injections.forEach { injection ->
            val accent = accentColors(injection.site.zone.accent, AzucarilloTheme.colors.isDark)
            EditableRow(onClick = onEdit?.let { { it(injection) } }) {
                AzText(timeLabel(injection.at), modifier = timeModifier, style = timeStyle, color = accent.main)
                Column(Modifier.weight(1f)) {
                    AzText(stringResource(injection.meal.nameRes), style = AzucarilloTheme.typography.label)
                    AzText(
                        injection.site.describe(),
                        style = AzucarilloTheme.typography.bodySmall,
                        color = AzucarilloTheme.colors.textSecondary,
                    )
                }
            }
        }
    }
}

/**
 * How wide the app's language writes its widest time in [style], so every row's meal starts at the same place
 * whatever the hour, in any language and at any font size.
 */
@Composable
private fun widestTimeWidth(style: TextStyle): Dp {
    val measurer = rememberTextMeasurer()
    val labels = WidestTimes.map { timeLabel(it) }
    val widest = remember(measurer, labels, style) { labels.maxOf { measurer.measure(it, style).size.width } }
    return with(LocalDensity.current) { widest.toDp() }
}

/** A history row that opens its injection in the editor, with a pencil to say so; plain without [onClick]. */
@Composable
private fun EditableRow(onClick: (() -> Unit)?, content: @Composable RowScope.() -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val editable = if (onClick == null) {
        Modifier
    } else {
        Modifier
            .pressScale(interaction, AzMotion.PRESS_SURFACE)
            .clickable(
                interaction,
                indication = null,
                role = Role.Button,
                onClickLabel = stringResource(R.string.control_edit),
                onClick = onClick,
            )
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(editable)
            .padding(vertical = AzSpacing.xxSmall),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AzSpacing.smallPlus),
    ) {
        content()
        if (onClick != null) {
            AzIcon(
                Icons.Rounded.Edit,
                contentDescription = null,
                tint = AzucarilloTheme.colors.textMuted,
                size = AzIconSize.xxSmall,
            )
        }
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
        ControlContent(
            state = state,
            onBack = {},
            onTabSelected = {},
            onPeriodSelected = {},
            onSiteClick = {},
            onPreviousMonth = {},
            onNextMonth = {},
        )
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

private const val MAX_SITE_ROWS = 8

/**
 * Times that take the most room once written: a two-digit hour, in the morning and in the evening, since the
 * marker for each (AM and PM, or their translations) may differ in width. Digits are tabular, so the minutes
 * don't matter.
 */
private val WidestTimes = listOf(LocalTime.of(10, 0), LocalTime.of(22, 0))

private val HistoryTab.labelRes: Int
    get() = when (this) {
        HistoryTab.Map -> R.string.control_tab_map
        HistoryTab.History -> R.string.control_tab_history
    }

private val Period.labelRes: Int
    get() = when (this) {
        Period.Today -> R.string.control_period_today
        Period.Week -> R.string.control_period_week
        Period.Month -> R.string.control_period_month
    }

private val Recency.labelRes: Int
    get() = when (this) {
        Recency.TODAY -> R.string.control_recency_today
        Recency.THIS_WEEK -> R.string.control_recency_week
        Recency.OLDER -> R.string.control_recency_older
        Recency.NEVER -> R.string.control_recency_never
    }

private val BodyMapWidth = 150.dp

/** The recency dots, in body units: a little bigger than BodyMap's default, so their colors read. */
private const val SITE_DOT_RADIUS = 0.22f
private val LegendDotSize = 12.dp
