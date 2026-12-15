package es.enylrad.azucarillo.feature.history

import androidx.annotation.PluralsRes
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.runtime.Immutable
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import es.enylrad.azucarillo.core.bodymap.SiteMark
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
import es.enylrad.azucarillo.core.designsystem.theme.AzAccent
import es.enylrad.azucarillo.core.designsystem.theme.AzIconSize
import es.enylrad.azucarillo.core.designsystem.theme.AzSpacing
import es.enylrad.azucarillo.core.designsystem.theme.AzStroke
import es.enylrad.azucarillo.core.designsystem.theme.AzucarilloTheme
import es.enylrad.azucarillo.core.designsystem.theme.accentColors
import es.enylrad.azucarillo.core.rotation.model.PointUse
import es.enylrad.azucarillo.core.rotation.model.Recency
import es.enylrad.azucarillo.core.ui.text.dayLabel
import es.enylrad.azucarillo.core.ui.text.timeLabel
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

/** The words that change from one history screen to another. */
@Immutable
internal class HistoryTexts(
    @param:StringRes val title: Int,
    /** The title on a parent's phone, where the history isn't theirs. */
    @param:StringRes val titleParent: Int,
    /** How many uses there are. */
    @param:PluralsRes val total: Int,
    @param:StringRes val monthEmpty: Int,
)

/**
 * The screen every rotation's history shares: a [map] tab for a period and a tab with a month's uses, day
 * by day. A row of a day shows its time in [timeAccent] and then [use]. Tapping it opens [editor], to
 * fix or delete that use; on a parent's phone the history is the child's and nothing opens.
 */
@Composable
internal fun <U : PointUse<P>, P : Any> HistoryContent(
    state: HistoryUiState<U, P>,
    texts: HistoryTexts,
    actions: HistoryActions<P>,
    onBack: () -> Unit,
    timeAccent: (U) -> AzAccent,
    use: @Composable (U) -> Unit,
    editor: @Composable (id: Long, onDismiss: () -> Unit) -> Unit,
    map: @Composable ColumnScope.(onEdit: ((U) -> Unit)?) -> Unit,
) {
    var editing by rememberSaveable { mutableStateOf<Long?>(null) }
    val onEdit: ((U) -> Unit)? = if (state.readOnly) null else { edited -> editing = edited.id }
    AzScreen(
        title = stringResource(if (state.readOnly) texts.titleParent else texts.title),
        onBack = onBack,
        backDescription = stringResource(R.string.control_back),
    ) {
        if (state.loading) return@AzScreen
        AzSegmented(
            options = HistoryTab.entries,
            selected = state.tab,
            onSelect = actions.onTabSelected,
            label = { stringResource(it.labelRes) },
            modifier = Modifier.azEntrance(0),
        )
        AnimatedContent(
            targetState = state.tab,
            transitionSpec = { azCrossfade() },
            label = "historyTab",
        ) { tab ->
            Column(verticalArrangement = Arrangement.spacedBy(AzSpacing.large)) {
                when (tab) {
                    HistoryTab.Map -> {
                        PeriodPicker(state.period, actions.onPeriodSelected, Modifier.azEntrance(1))
                        map(onEdit)
                    }

                    HistoryTab.History -> {
                        MonthPicker(state, texts, actions, Modifier.azEntrance(1))
                        MonthDays(state, texts, timeAccent, onEdit, use)
                    }
                }
            }
        }
    }
    editing?.takeUnless { state.readOnly }?.let { id -> editor(id) { editing = null } }
}

@Composable
private fun PeriodPicker(period: Period, onSelect: (Period) -> Unit, modifier: Modifier = Modifier) {
    AzSegmented(
        options = Period.entries,
        selected = period,
        onSelect = onSelect,
        label = { stringResource(it.labelRes) },
        modifier = modifier,
    )
}

/** One month of uses, day by day. */
@Composable
private fun <U : PointUse<P>, P : Any> MonthDays(
    state: HistoryUiState<U, P>,
    texts: HistoryTexts,
    timeAccent: (U) -> AzAccent,
    onEdit: ((U) -> Unit)?,
    use: @Composable (U) -> Unit,
) {
    AnimatedContent(
        targetState = state.month to state.byDay,
        transitionSpec = { azCrossfade() },
        contentKey = { it.first },
        label = "historyMonth",
    ) { (_, days) ->
        Column(verticalArrangement = Arrangement.spacedBy(AzSpacing.large)) {
            if (days.isEmpty()) {
                AzText(stringResource(texts.monthEmpty), color = AzucarilloTheme.colors.textSecondary)
            }
            days.forEach { (day, list) -> DayCard(day, state.today, list, timeAccent, onEdit, use) }
        }
    }
}

/** The month on show and its total, with arrows to move between months. */
@Composable
private fun MonthPicker(
    state: HistoryUiState<*, *>,
    texts: HistoryTexts,
    actions: HistoryActions<*>,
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
                actions.onPreviousMonth,
                enabled = state.canGoBack,
            )
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                AzText(name, style = AzucarilloTheme.typography.title, textAlign = TextAlign.Center)
                AzText(
                    pluralStringResource(texts.total, state.monthUses.size, state.monthUses.size),
                    style = AzucarilloTheme.typography.bodySmall,
                    color = AzucarilloTheme.colors.textSecondary,
                )
            }
            AzIconButton(
                Icons.Rounded.ChevronRight,
                stringResource(R.string.control_month_next),
                actions.onNextMonth,
                enabled = state.canGoForward,
            )
        }
    }
}

/** Colors each point by how recently it was used in the period, with its use count. */
@Composable
internal fun <P : Any> recencyMarks(state: HistoryUiState<*, P>): (P) -> SiteMark {
    val colors = AzucarilloTheme.colors
    val byRecency = Recency.entries.associateWith { recencyColor(it) }
    return { point ->
        val recency = state.usage[point]?.recency(state.today) ?: Recency.NEVER
        SiteMark(
            fill = byRecency.getValue(recency),
            content = if (recency == Recency.NEVER) colors.textMuted else colors.onAccent,
            pulse = point == state.selected,
        )
    }
}

/** What each color of [recencyMarks] means. */
@Composable
internal fun Legend() {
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

/** Details of the tapped point, called [name]: how many times it was used in the period and when, a [row] per use. */
@Composable
internal fun <U : PointUse<P>, P : Any> SelectedPoint(
    state: HistoryUiState<U, P>,
    name: @Composable (P) -> String,
    row: @Composable (U) -> String,
    onEdit: ((U) -> Unit)?,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(visible = state.selected != null, modifier = modifier) {
        val point = state.selected ?: return@AnimatedVisibility
        val list = state.selectedUses
        AzCard(Modifier.fillMaxWidth()) {
            AzText(name(point), style = AzucarilloTheme.typography.title)
            AzText(
                pluralStringResource(R.plurals.control_site_count, list.size, list.size),
                style = AzucarilloTheme.typography.bodySmall,
                color = AzucarilloTheme.colors.textSecondary,
            )
            list.take(MAX_POINT_ROWS).forEach { use ->
                EditableRow(onClick = onEdit?.let { { it(use) } }) {
                    AzText(row(use), style = AzucarilloTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun <U : PointUse<*>> DayCard(
    day: LocalDate,
    today: LocalDate,
    uses: List<U>,
    timeAccent: (U) -> AzAccent,
    onEdit: ((U) -> Unit)?,
    content: @Composable (U) -> Unit,
) {
    val timeStyle = AzucarilloTheme.typography.numeric
    val timeModifier = Modifier.width(widestTimeWidth(timeStyle))
    AzCard(Modifier.fillMaxWidth()) {
        AzText(dayLabel(day, today), style = AzucarilloTheme.typography.title)
        uses.forEach { use ->
            val accent = accentColors(timeAccent(use), AzucarilloTheme.colors.isDark)
            EditableRow(onClick = onEdit?.let { { it(use) } }) {
                AzText(timeLabel(use.at), modifier = timeModifier, style = timeStyle, color = accent.main)
                Box(Modifier.weight(1f)) { content(use) }
            }
        }
    }
}

/**
 * How wide the app's language writes its widest time in [style], so every row's text starts at the same place
 * whatever the hour, in any language and at any font size.
 */
@Composable
private fun widestTimeWidth(style: TextStyle): Dp {
    val measurer = rememberTextMeasurer()
    val labels = WidestTimes.map { timeLabel(it) }
    val widest = remember(measurer, labels, style) { labels.maxOf { measurer.measure(it, style).size.width } }
    return with(LocalDensity.current) { widest.toDp() }
}

/** A history row that opens its use in the editor, with a pencil to say so; plain without [onClick]. */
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

private const val MAX_POINT_ROWS = 8
private val LegendDotSize = 12.dp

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
