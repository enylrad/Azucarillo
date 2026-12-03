package es.enylrad.azucarillo.feature.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import es.enylrad.azucarillo.core.bodymap.BodyMap
import es.enylrad.azucarillo.core.bodymap.SiteTemplate
import es.enylrad.azucarillo.core.bodymap.accent
import es.enylrad.azucarillo.core.bodymap.describe
import es.enylrad.azucarillo.core.bodymap.icon
import es.enylrad.azucarillo.core.bodymap.loudNameRes
import es.enylrad.azucarillo.core.bodymap.nameRes
import es.enylrad.azucarillo.core.bodymap.rotationMarks
import es.enylrad.azucarillo.core.designsystem.component.AzButton
import es.enylrad.azucarillo.core.designsystem.component.AzButtonStyle
import es.enylrad.azucarillo.core.designsystem.component.AzCard
import es.enylrad.azucarillo.core.designsystem.component.AzIcon
import es.enylrad.azucarillo.core.designsystem.component.AzIconButton
import es.enylrad.azucarillo.core.designsystem.component.AzScreen
import es.enylrad.azucarillo.core.designsystem.component.AzText
import es.enylrad.azucarillo.core.designsystem.component.Confetti
import es.enylrad.azucarillo.core.designsystem.component.Mascot
import es.enylrad.azucarillo.core.designsystem.component.MascotMood
import es.enylrad.azucarillo.core.designsystem.motion.AzMotion
import es.enylrad.azucarillo.core.designsystem.motion.azEntrance
import es.enylrad.azucarillo.core.designsystem.motion.glow
import es.enylrad.azucarillo.core.designsystem.motion.pressScale
import es.enylrad.azucarillo.core.designsystem.theme.AppAccent
import es.enylrad.azucarillo.core.designsystem.theme.AzAccent
import es.enylrad.azucarillo.core.designsystem.theme.AzSpacing
import es.enylrad.azucarillo.core.designsystem.theme.AzStroke
import es.enylrad.azucarillo.core.designsystem.theme.AzucarilloTheme
import es.enylrad.azucarillo.core.designsystem.theme.ProvideAccent
import es.enylrad.azucarillo.core.designsystem.theme.accentColors
import es.enylrad.azucarillo.core.rotation.model.Meal
import es.enylrad.azucarillo.core.rotation.model.Site
import es.enylrad.azucarillo.core.rotation.model.Zone
import es.enylrad.azucarillo.feature.editor.InjectionEditor
import es.enylrad.azucarillo.feature.pairing.following.FollowingNote

@Composable
internal fun HomeScreen(
    onOpenSettings: () -> Unit,
    onOpenControl: () -> Unit,
    onOpenSites: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    HomeContent(
        state = state,
        onZoneSelected = viewModel::onZoneSelected,
        onMealSelected = viewModel::onMealSelected,
        onInjected = viewModel::onInjected,
        onUndo = viewModel::onUndo,
        onToastDismissed = viewModel::onToastDismissed,
        onEditorClosed = viewModel::onEditorClosed,
        onOpenSettings = onOpenSettings,
        onOpenControl = onOpenControl,
        onOpenSites = onOpenSites,
    )
}

@Composable
private fun HomeContent(
    state: HomeUiState,
    onZoneSelected: (Zone) -> Unit,
    onMealSelected: (Meal) -> Unit,
    onInjected: () -> Unit,
    onUndo: () -> Unit,
    onToastDismissed: () -> Unit,
    onEditorClosed: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenControl: () -> Unit,
    onOpenSites: () -> Unit,
) {
    AppAccent(state.zone.accent)
    val toast = state.justMarked?.let { receipt ->
        stringResource(R.string.home_done_toast, receipt.injection.site.describe())
    }
    Box(Modifier.fillMaxSize()) {
        AzScreen(
            title = null,
            toast = toast,
            onToastDismiss = onToastDismissed,
            toastAction = stringResource(R.string.home_undo),
            onToastAction = onUndo,
            // Pinned, so the main action never needs a scroll on a small phone.
            bottomBar = if (!state.loading && !state.readOnly && state.nextSite != null) {
                { InjectButton(state.meal, onInjected) }
            } else {
                null
            },
        ) {
            if (state.loading) return@AzScreen
            Header(state, onOpenControl, onOpenSettings, Modifier.azEntrance(0))
            MealPicker(
                state.meal,
                state.mealsDoneToday,
                onMealSelected.takeUnless { state.readOnly },
                Modifier.azEntrance(1),
            )
            ZonePicker(state.zone, state.readOnly, onZoneSelected, Modifier.azEntrance(2))
            NextInjectionCard(state, onOpenSites, Modifier.azEntrance(3))
        }
        Confetti(trigger = state.celebration.takeIf { it > 0 })
    }
    state.editing?.takeUnless { state.readOnly }?.let { id ->
        InjectionEditor(injectionId = id, onDismiss = onEditorClosed)
    }
}

/**
 * The screen's header, all in one row: the mascot, its speech bubble (the day's progress and the
 * streak) and the buttons to the control screen and settings, one above the other.
 */
@Composable
private fun Header(
    state: HomeUiState,
    onOpenControl: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val mood = when {
        state.justMarked != null -> MascotMood.Celebrating
        state.allDoneToday -> MascotMood.Happy
        else -> MascotMood.Cheering
    }
    Row(
        modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AzSpacing.smallPlus),
    ) {
        Mascot(mood = mood, size = HeaderMascotSize, celebrateKey = state.celebration.takeIf { it > 0 })
        AzCard(
            Modifier
                .weight(1f)
                .semantics(mergeDescendants = true) { heading() },
            contentPadding = PaddingValues(horizontal = AzSpacing.medium, vertical = AzSpacing.small),
        ) {
            val left = Meal.entries.size - state.mealsDoneToday.size
            AzText(
                text = when {
                    state.justMarked != null -> stringResource(R.string.home_bubble_done)
                    state.readOnly && state.allDoneToday -> stringResource(R.string.home_bubble_all_done_parent)
                    state.readOnly -> pluralStringResource(R.plurals.home_bubble_left_parent, left, left)
                    state.allDoneToday -> stringResource(R.string.home_bubble_all_done)
                    else -> pluralStringResource(R.plurals.home_bubble_left, left, left)
                },
                style = AzucarilloTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
            )
            if (state.streak > 0) {
                Spacer(Modifier.height(AzSpacing.xxSmall))
                ProvideAccent(AzAccent.Gold) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(AzSpacing.xxSmall),
                    ) {
                        AzIcon(
                            Icons.Rounded.LocalFireDepartment,
                            contentDescription = null,
                            tint = AzucarilloTheme.accent.main,
                            size = StreakIconSize,
                        )
                        AzText(
                            pluralStringResource(R.plurals.home_streak, state.streak, state.streak),
                            style = AzucarilloTheme.typography.label,
                            color = AzucarilloTheme.accent.main,
                        )
                    }
                }
            }
            // A parent's phone says how fresh the child's data is.
            if (state.readOnly) {
                Spacer(Modifier.height(AzSpacing.xxSmall))
                FollowingNote()
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(AzSpacing.xxSmall)) {
            AzIconButton(
                Icons.Rounded.Insights,
                stringResource(if (state.readOnly) R.string.home_open_control_parent else R.string.home_open_control),
                onOpenControl,
                size = TopButtonSize,
            )
            AzIconButton(
                Icons.Rounded.Settings,
                stringResource(R.string.home_open_settings),
                onOpenSettings,
                size = TopButtonSize,
            )
        }
    }
}

/**
 * Today's five meals: ticked when done; the selected one is what the next injection is for.
 * Without [onSelect] (a parent's phone) they can only be looked at.
 */
@Composable
private fun MealPicker(selected: Meal, done: Set<Meal>, onSelect: ((Meal) -> Unit)?, modifier: Modifier = Modifier) {
    val colors = AzucarilloTheme.colors
    val accent = AzucarilloTheme.accent
    val gold = accentColors(AzAccent.Gold, colors.isDark)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(AzSpacing.xSmall)) {
        AzText(
            stringResource(R.string.home_today),
            style = AzucarilloTheme.typography.caption,
            color = colors.textMuted,
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Meal.entries.forEach { meal ->
                val isSelected = meal == selected
                val isDone = meal in done
                val glowRadius = if (isSelected) MealGlowRadius else 0.dp
                val interaction = remember { MutableInteractionSource() }
                val selectable = if (onSelect == null) {
                    Modifier
                } else {
                    Modifier
                        .pressScale(interaction, AzMotion.PRESS_CHIP)
                        .clickable(interaction, indication = null, role = Role.RadioButton) { onSelect(meal) }
                }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .width(MealChipWidth)
                        .then(selectable),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(MealCircleSize)
                            .glow(CircleShape, accent.glow.copy(alpha = MEAL_GLOW_ALPHA), glowRadius)
                            .clip(CircleShape)
                            .background(
                                when {
                                    isDone -> gold.main
                                    isSelected -> accent.main
                                    else -> colors.glassStrong
                                },
                            )
                            .border(
                                if (isSelected) SelectedMealBorder else AzStroke.thin,
                                if (isSelected) accent.main else colors.glassBorder,
                                CircleShape,
                            ),
                    ) {
                        AzIcon(
                            imageVector = if (isDone) Icons.Rounded.Check else meal.icon,
                            contentDescription = null,
                            tint = if (isDone || isSelected) colors.onAccent else colors.textPrimary,
                            size = MealIconSize,
                        )
                    }
                    Spacer(Modifier.height(AzSpacing.xxSmall))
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
}

/** Three big tiles, one per zone, each in its own color. On a parent's phone they only change the view. */
@Composable
private fun ZonePicker(selected: Zone, readOnly: Boolean, onSelect: (Zone) -> Unit, modifier: Modifier = Modifier) {
    val colors = AzucarilloTheme.colors
    Column(modifier, verticalArrangement = Arrangement.spacedBy(AzSpacing.xSmall)) {
        AzText(
            stringResource(if (readOnly) R.string.home_where_parent else R.string.home_where),
            style = AzucarilloTheme.typography.caption,
            color = colors.textMuted,
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(AzSpacing.smallPlus)) {
            Zone.entries.forEach { zone ->
                val accent = accentColors(zone.accent, colors.isDark)
                val isSelected = zone == selected
                val interaction = remember { MutableInteractionSource() }
                val shape = AzucarilloTheme.shapes.control
                val glowRadius = if (isSelected) ZoneGlowRadius else 0.dp
                val edge = if (isSelected) accent.main else accent.main.copy(alpha = ZONE_EDGE_ALPHA)
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(AzSpacing.xSmall),
                    modifier = Modifier
                        .weight(1f)
                        .pressScale(interaction, AzMotion.PRESS_TILE)
                        .glow(shape, accent.glow.copy(alpha = ZONE_GLOW_ALPHA), glowRadius)
                        .clip(shape)
                        .background(
                            if (isSelected) {
                                Brush.verticalGradient(listOf(accent.main, accent.glow))
                            } else {
                                Brush.verticalGradient(listOf(colors.glassStrong, colors.glass))
                            },
                        )
                        .border(AzStroke.thick, edge, shape)
                        .clickable(interaction, indication = null, role = Role.RadioButton) { onSelect(zone) }
                        .padding(vertical = AzSpacing.smallPlus),
                ) {
                    AzIcon(
                        zone.icon,
                        contentDescription = null,
                        tint = if (isSelected) colors.onAccent else accent.main,
                        size = ZoneIconSize,
                    )
                    AzText(
                        stringResource(zone.nameRes),
                        style = AzucarilloTheme.typography.label,
                        color = if (isSelected) colors.onAccent else colors.textPrimary,
                    )
                }
            }
        }
    }
}

/** The star of the screen: where the next injection goes, on the body and on the template. */
@Composable
private fun NextInjectionCard(state: HomeUiState, onOpenSites: () -> Unit, modifier: Modifier = Modifier) {
    AzCard(modifier.fillMaxWidth(), glow = true) {
        AnimatedContent(
            targetState = state.zone to state.nextSite,
            transitionSpec = {
                val bounce = spring<Float>(dampingRatio = Spring.DampingRatioMediumBouncy)
                val popIn = scaleIn(initialScale = NEXT_SITE_POP_SCALE, animationSpec = bounce)
                (slideInHorizontally { (it * NEXT_SITE_SLIDE_SHARE).toInt() } + fadeIn() + popIn)
                    .togetherWith(slideOutHorizontally { -(it * NEXT_SITE_SLIDE_SHARE).toInt() } + fadeOut())
            },
            label = "nextSite",
        ) { (zone, site) ->
            if (site == null) {
                NoSites(zone, onOpenSites.takeUnless { state.readOnly })
            } else {
                NextSite(site, state.disabled, state.readOnly)
            }
        }
    }
}

@Composable
private fun NextSite(site: Site, disabled: Set<Site>, readOnly: Boolean) {
    val colors = AzucarilloTheme.colors
    val accent = accentColors(site.zone.accent, colors.isDark)
    Column(verticalArrangement = Arrangement.spacedBy(AzSpacing.small)) {
        AzText(
            stringResource(if (readOnly) R.string.home_next_title_parent else R.string.home_next_title),
            style = AzucarilloTheme.typography.caption,
            color = colors.textMuted,
        )
        // Number, zone and side, with the body beside them showing where the template goes.
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AzSpacing.medium),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(NumberBadgeSize)
                    .glow(CircleShape, accent.glow.copy(alpha = BADGE_GLOW_ALPHA), BadgeGlowRadius)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(accent.main, accent.glow))),
            ) {
                AzText(site.number.toString(), style = AzucarilloTheme.typography.display, color = colors.onAccent)
            }
            // One line each, shrinking only if needed: a word like IZQUIERDA must never break.
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(AzSpacing.hairline)) {
                val headline = AzucarilloTheme.typography.headline
                val fit = TextAutoSize.StepBased(minFontSize = HeadlineMinSize, maxFontSize = headline.fontSize)
                AzText(stringResource(site.zone.nameRes), style = headline, maxLines = 1, autoSize = fit)
                AzText(
                    stringResource(site.side.loudNameRes),
                    style = headline,
                    color = accent.main,
                    maxLines = 1,
                    autoSize = fit,
                )
                AzText(
                    stringResource(R.string.home_point, site.number),
                    style = AzucarilloTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    maxLines = 1,
                    autoSize = TextAutoSize.StepBased(
                        minFontSize = PointMinSize,
                        maxFontSize = AzucarilloTheme.typography.bodySmall.fontSize,
                    ),
                )
            }
            BodyMap(
                modifier = Modifier.width(BodyPreviewWidth),
                highlight = site,
                showLabels = false,
                contentDescription = stringResource(R.string.home_body_description),
            )
        }
        // The template, as wide as the card.
        SiteTemplate(
            zone = site.zone,
            side = site.side,
            mark = rotationMarks(site, disabled),
            modifier = Modifier
                .fillMaxWidth()
                .height(TemplateHeight),
            contentDescription = site.describe(),
        )
    }
}

/** Every point of [zone] is off; the child's phone can turn some on ([onOpenSites] is null on a parent's). */
@Composable
private fun NoSites(zone: Zone, onOpenSites: (() -> Unit)?) {
    Column(
        Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(AzSpacing.medium),
    ) {
        Mascot(mood = MascotMood.Cheering, size = EmptyMascotSize)
        AzText(
            stringResource(
                if (onOpenSites == null) R.string.home_no_sites_parent else R.string.home_no_sites,
                stringResource(zone.nameRes),
            ),
            style = AzucarilloTheme.typography.title,
            textAlign = TextAlign.Center,
        )
        if (onOpenSites != null) {
            AzButton(
                stringResource(R.string.home_choose_sites),
                onOpenSites,
                icon = Icons.Rounded.Tune,
                style = AzButtonStyle.Secondary,
            )
        }
    }
}

@Composable
private fun InjectButton(meal: Meal, onInjected: () -> Unit, modifier: Modifier = Modifier) {
    val forMeal = stringResource(R.string.home_for_meal, stringResource(meal.nameRes))
    AzButton(
        // The meal it counts for is the one highlighted above; TalkBack reads it here too.
        text = stringResource(R.string.home_injected),
        onClick = onInjected,
        icon = Icons.Rounded.TouchApp,
        modifier = modifier
            .fillMaxWidth()
            .height(InjectedButtonHeight)
            .semantics { stateDescription = forMeal },
    )
}

private val HeaderMascotSize = 52.dp
private val StreakIconSize = 20.dp
private val TopButtonSize = 32.dp

/** The meal chips: room for a two-line name under a round icon, the selected one ringed. */
private val MealChipWidth = 62.dp
private val MealCircleSize = 46.dp
private val MealIconSize = 24.dp
private val MealLabelSize = 11.sp
private val SelectedMealBorder = 3.dp
private const val MEAL_GLOW_ALPHA = 0.5f
private val MealGlowRadius = 14.dp

/** The zone tiles, each in its own accent. */
private val ZoneIconSize = 28.dp
private const val ZONE_GLOW_ALPHA = 0.55f
private val ZoneGlowRadius = 20.dp
private const val ZONE_EDGE_ALPHA = 0.35f

/** The next site swaps in sideways, a third of the way, and pops a little as it lands. */
private const val NEXT_SITE_SLIDE_SHARE = 1f / 3
private const val NEXT_SITE_POP_SCALE = 0.92f
private val NumberBadgeSize = 68.dp
private const val BADGE_GLOW_ALPHA = 0.6f
private val BadgeGlowRadius = 18.dp

/** The smallest the site's name and number may shrink to fit one line. */
private val HeadlineMinSize = 18.sp
private val PointMinSize = 12.sp
private val BodyPreviewWidth = 58.dp
private val TemplateHeight = 190.dp
private val EmptyMascotSize = 72.dp

/** The main action: taller than a normal button, easy to hit. */
private val InjectedButtonHeight = 60.dp
