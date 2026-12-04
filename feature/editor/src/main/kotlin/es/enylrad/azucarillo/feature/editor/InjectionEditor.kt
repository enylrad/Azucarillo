package es.enylrad.azucarillo.feature.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import es.enylrad.azucarillo.core.bodymap.SiteTemplate
import es.enylrad.azucarillo.core.bodymap.accent
import es.enylrad.azucarillo.core.bodymap.describe
import es.enylrad.azucarillo.core.bodymap.icon
import es.enylrad.azucarillo.core.bodymap.nameRes
import es.enylrad.azucarillo.core.bodymap.selectionMarks
import es.enylrad.azucarillo.core.bodymap.templateAspectRatio
import es.enylrad.azucarillo.core.designsystem.component.AzButton
import es.enylrad.azucarillo.core.designsystem.component.AzButtonStyle
import es.enylrad.azucarillo.core.designsystem.component.AzDialog
import es.enylrad.azucarillo.core.designsystem.component.AzIcon
import es.enylrad.azucarillo.core.designsystem.component.AzSegmented
import es.enylrad.azucarillo.core.designsystem.component.AzText
import es.enylrad.azucarillo.core.designsystem.component.AzTimeStepper
import es.enylrad.azucarillo.core.designsystem.component.TimeStepperDescriptions
import es.enylrad.azucarillo.core.designsystem.motion.AzMotion
import es.enylrad.azucarillo.core.designsystem.motion.pressScale
import es.enylrad.azucarillo.core.designsystem.theme.AzAccent
import es.enylrad.azucarillo.core.designsystem.theme.AzIconSize
import es.enylrad.azucarillo.core.designsystem.theme.AzSpacing
import es.enylrad.azucarillo.core.designsystem.theme.AzStroke
import es.enylrad.azucarillo.core.designsystem.theme.AzucarilloTheme
import es.enylrad.azucarillo.core.designsystem.theme.ProvideAccent
import es.enylrad.azucarillo.core.rotation.model.Meal
import es.enylrad.azucarillo.core.rotation.model.Side
import es.enylrad.azucarillo.core.rotation.model.Site
import es.enylrad.azucarillo.core.rotation.model.Template
import es.enylrad.azucarillo.core.rotation.model.Zone
import es.enylrad.azucarillo.core.rotation.model.template
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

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
                    original.at.format(TIME),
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

/** The zone's template(s); tapping a point picks it. */
@Composable
private fun Templates(zone: Zone, selected: Site?, onSiteSelected: (Site) -> Unit) {
    val marks = selectionMarks(selected)
    when (zone.template) {
        Template.ABDOMEN -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Side.entries.forEach { AzText(stringResource(it.nameRes), style = AzucarilloTheme.typography.label) }
            }
            SiteTemplate(
                zone,
                Side.LEFT,
                marks,
                Modifier.fillMaxWidth().aspectRatio(zone.templateAspectRatio),
                onSiteClick = onSiteSelected,
            )
        }

        Template.LIMB -> Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(AzSpacing.smallPlus),
        ) {
            Side.entries.forEach { side ->
                Column(
                    Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(AzSpacing.xxSmall),
                ) {
                    AzText(stringResource(side.nameRes), style = AzucarilloTheme.typography.label)
                    SiteTemplate(
                        zone,
                        side,
                        marks,
                        Modifier.fillMaxWidth().height(TemplateHeight),
                        onSiteClick = onSiteSelected,
                    )
                }
            }
        }
    }
}

/** The five meals as small round buttons; the chosen one is filled. */
@Composable
private fun MealChoice(selected: Meal, onSelect: (Meal) -> Unit) {
    val colors = AzucarilloTheme.colors
    val accent = AzucarilloTheme.accent
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Meal.entries.forEach { meal ->
            val isSelected = meal == selected
            val interaction = remember { MutableInteractionSource() }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .width(MealChipWidth)
                    .pressScale(interaction, AzMotion.PRESS_CHIP)
                    .clickable(interaction, indication = null, role = Role.RadioButton) { onSelect(meal) },
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(MealCircleSize)
                        .clip(CircleShape)
                        .background(if (isSelected) accent.main else colors.glassStrong)
                        .border(
                            if (isSelected) AzStroke.thick else AzStroke.thin,
                            if (isSelected) accent.main else colors.glassBorder,
                            CircleShape,
                        ),
                ) {
                    AzIcon(
                        meal.icon,
                        contentDescription = null,
                        tint = if (isSelected) colors.onAccent else colors.textPrimary,
                        size = AzIconSize.small,
                    )
                }
                AzText(
                    stringResource(meal.nameRes),
                    style = AzucarilloTheme.typography.caption.copy(fontSize = MealLabelSize, letterSpacing = 0.sp),
                    color = if (isSelected) accent.main else colors.textSecondary,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                )
            }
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
                    original.at.format(TIME),
                    stringResource(original.meal.nameRes),
                    original.site.describe(),
                ),
                color = AzucarilloTheme.colors.textSecondary,
            )
        }
    }
}

@Composable
private fun dayLabel(day: LocalDate, today: LocalDate): String = when (day) {
    today -> stringResource(R.string.editor_today)
    today.minusDays(1) -> stringResource(R.string.editor_yesterday)
    else -> day.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM))
}

private val TIME = DateTimeFormatter.ofPattern("HH:mm")

private val TemplateHeight = 170.dp

/** The meal chips, smaller than on the home screen to fit inside the dialog. */
private val MealChipWidth = 52.dp
private val MealCircleSize = 40.dp
private val MealLabelSize = 10.sp
