package es.enylrad.azucarillo.feature.home

import androidx.compose.animation.AnimatedContent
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
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import es.enylrad.azucarillo.core.bodymap.BodyMap
import es.enylrad.azucarillo.core.bodymap.MealChip
import es.enylrad.azucarillo.core.bodymap.SiteTemplate
import es.enylrad.azucarillo.core.bodymap.accent
import es.enylrad.azucarillo.core.bodymap.describe
import es.enylrad.azucarillo.core.bodymap.icon
import es.enylrad.azucarillo.core.bodymap.loudNameRes
import es.enylrad.azucarillo.core.bodymap.nameRes
import es.enylrad.azucarillo.core.bodymap.rotationMarks
import es.enylrad.azucarillo.core.designsystem.component.AzButton
import es.enylrad.azucarillo.core.designsystem.component.AzButtonDefaults
import es.enylrad.azucarillo.core.designsystem.component.AzButtonStyle
import es.enylrad.azucarillo.core.designsystem.component.AzCard
import es.enylrad.azucarillo.core.designsystem.component.AzDropButton
import es.enylrad.azucarillo.core.designsystem.component.AzIcon
import es.enylrad.azucarillo.core.designsystem.component.AzIconButton
import es.enylrad.azucarillo.core.designsystem.component.AzScreen
import es.enylrad.azucarillo.core.designsystem.component.AzText
import es.enylrad.azucarillo.core.designsystem.component.Confetti
import es.enylrad.azucarillo.core.designsystem.component.Mascot
import es.enylrad.azucarillo.core.designsystem.component.MascotMood
import es.enylrad.azucarillo.core.designsystem.motion.AzMotion
import es.enylrad.azucarillo.core.designsystem.motion.AzSwap
import es.enylrad.azucarillo.core.designsystem.motion.azEntrance
import es.enylrad.azucarillo.core.designsystem.motion.glow
import es.enylrad.azucarillo.core.designsystem.motion.pressScale
import es.enylrad.azucarillo.core.designsystem.preview.AzPreviewScreen
import es.enylrad.azucarillo.core.designsystem.theme.AccentColors
import es.enylrad.azucarillo.core.designsystem.theme.AppAccent
import es.enylrad.azucarillo.core.designsystem.theme.AzAccent
import es.enylrad.azucarillo.core.designsystem.theme.AzIconSize
import es.enylrad.azucarillo.core.designsystem.theme.AzSpacing
import es.enylrad.azucarillo.core.designsystem.theme.AzStroke
import es.enylrad.azucarillo.core.designsystem.theme.AzucarilloTheme
import es.enylrad.azucarillo.core.designsystem.theme.ProvideAccent
import es.enylrad.azucarillo.core.designsystem.theme.accentColors
import es.enylrad.azucarillo.core.rotation.model.InjectionReceipt
import es.enylrad.azucarillo.core.rotation.model.Meal
import es.enylrad.azucarillo.core.rotation.model.Site
import es.enylrad.azucarillo.core.rotation.model.Zone
import es.enylrad.azucarillo.core.rotation.preview.PreviewRotation
import es.enylrad.azucarillo.feature.editor.InjectionEditor
import es.enylrad.azucarillo.feature.pairing.following.FollowingNote

@Composable
internal fun HomeScreen(
    onOpenSettings: () -> Unit,
    onOpenControl: () -> Unit,
    onOpenSites: () -> Unit,
    onOpenFingers: () -> Unit,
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
        onOpenFingers = onOpenFingers,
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
    onOpenFingers: () -> Unit,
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
            bottomBar = if (state.loading) null else ({ HomeActions(state, onInjected, onOpenFingers) }),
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
        SpeechBubble(state, Modifier.weight(1f))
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

/** The mascot's speech bubble: the day's progress, the streak and, on a parent's phone, how fresh the data is. */
@Composable
private fun SpeechBubble(state: HomeUiState, modifier: Modifier = Modifier) {
    AzCard(
        modifier.semantics(mergeDescendants = true) { heading() },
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
            Streak(state.streak)
        }
        // A parent's phone says how fresh the child's data is.
        if (state.readOnly) {
            Spacer(Modifier.height(AzSpacing.xxSmall))
            FollowingNote()
        }
    }
}

/** How many days in a row every meal had its injection, in gold. */
@Composable
private fun Streak(days: Int) {
    ProvideAccent(AzAccent.Gold) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AzSpacing.xxSmall),
        ) {
            AzIcon(
                Icons.Rounded.LocalFireDepartment,
                contentDescription = null,
                tint = AzucarilloTheme.accent.main,
                size = AzIconSize.xSmall,
            )
            AzText(
                pluralStringResource(R.plurals.home_streak, days, days),
                style = AzucarilloTheme.typography.label,
                color = AzucarilloTheme.accent.main,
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
    Column(modifier, verticalArrangement = Arrangement.spacedBy(AzSpacing.xSmall)) {
        AzText(
            stringResource(R.string.home_today),
            style = AzucarilloTheme.typography.caption,
            color = AzucarilloTheme.colors.textMuted,
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Meal.entries.forEach { meal ->
                MealChip(
                    meal,
                    selected = meal == selected,
                    onClick = onSelect?.let { { it(meal) } },
                    done = meal in done,
                )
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
                                Brush.verticalGradient(listOf(accent.fill, accent.fillEnd))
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
                        size = AzIconSize.large,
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

/**
 * The star of the screen: where the next injection goes, on the body and on the template. The card
 * slides towards the zone picked, as the tiles above are laid out; within a zone it stays put and
 * only what changes is animated.
 */
@Composable
private fun NextInjectionCard(state: HomeUiState, onOpenSites: () -> Unit, modifier: Modifier = Modifier) {
    // The animated content fills the card and carries its padding: while it changes it is clipped to
    // its own bounds, which would otherwise cut the glows and what slides short of the card's edge.
    AzCard(modifier.fillMaxWidth(), glow = true, contentPadding = PaddingValues()) {
        AnimatedContent(
            targetState = state.zone to state.nextSite,
            transitionSpec = {
                val popIn = scaleIn(initialScale = NEXT_SITE_POP_SCALE, animationSpec = AzMotion.bouncy())
                val toTheRight = targetState.first >= initialState.first
                val share = if (toTheRight) NEXT_SITE_SLIDE_SHARE else -NEXT_SITE_SLIDE_SHARE
                (slideInHorizontally { (it * share).toInt() } + fadeIn() + popIn)
                    .togetherWith(slideOutHorizontally { -(it * share).toInt() } + fadeOut())
            },
            contentKey = { (zone, site) -> zone to (site == null) },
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
    Column(Modifier.padding(AzSpacing.xLarge), verticalArrangement = Arrangement.spacedBy(AzSpacing.small)) {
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
            NumberBadge(site.number, accent)
            SiteName(site, accent, Modifier.weight(1f))
            BodyMap(
                modifier = Modifier.width(BodyPreviewWidth),
                highlight = site,
                showLabels = false,
                contentDescription = stringResource(R.string.home_body_description),
            )
        }
        SiteTemplate(
            zone = site.zone,
            mark = rotationMarks(site, disabled),
            modifier = Modifier
                .fillMaxWidth()
                .height(TemplateHeight),
            activeSide = site.side,
            contentDescription = site.describe(),
        )
    }
}

/** The point's number in a glowing circle of the zone's [accent]. */
@Composable
private fun NumberBadge(number: Int, accent: AccentColors) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(NumberBadgeSize)
            .glow(CircleShape, accent.glow.copy(alpha = BADGE_GLOW_ALPHA), BadgeGlowRadius)
            .clip(CircleShape)
            .background(Brush.linearGradient(listOf(accent.fill, accent.fillEnd))),
    ) {
        AzSwap(number) { shown ->
            AzText(
                shown.toString(),
                style = AzucarilloTheme.typography.display,
                color = AzucarilloTheme.colors.onAccent,
            )
        }
    }
}

/** Zone, side and point, one line each, shrinking only if needed: a word like IZQUIERDA must never break. */
@Composable
private fun SiteName(site: Site, accent: AccentColors, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(AzSpacing.hairline)) {
        val headline = AzucarilloTheme.typography.headline
        val fit = TextAutoSize.StepBased(minFontSize = HeadlineMinSize, maxFontSize = headline.fontSize)
        AzText(stringResource(site.zone.nameRes), style = headline, maxLines = 1, autoSize = fit)
        // As wide as the column, so a longer or shorter word fades in place without sliding sideways.
        AzSwap(site.side) { side ->
            AzText(
                stringResource(side.loudNameRes),
                modifier = Modifier.fillMaxWidth(),
                style = headline,
                color = accent.main,
                maxLines = 1,
                autoSize = fit,
            )
        }
        AzSwap(site.number) { number ->
            AzText(
                stringResource(R.string.home_point, number),
                modifier = Modifier.fillMaxWidth(),
                style = AzucarilloTheme.typography.bodySmall,
                color = AzucarilloTheme.colors.textSecondary,
                maxLines = 1,
                autoSize = TextAutoSize.StepBased(
                    minFontSize = PointMinSize,
                    maxFontSize = AzucarilloTheme.typography.bodySmall.fontSize,
                ),
            )
        }
    }
}

/** Every point of [zone] is off; the child's phone can turn some on ([onOpenSites] is null on a parent's). */
@Composable
private fun NoSites(zone: Zone, onOpenSites: (() -> Unit)?) {
    Column(
        Modifier.fillMaxWidth().padding(AzSpacing.xLarge),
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

/**
 * The injection's button and, always in the same corner, the drop that opens the blood sugar checks. The
 * drop stays alone when there's nothing to inject: a zone with every point off, or a parent's phone.
 */
@Composable
private fun HomeActions(state: HomeUiState, onInjected: () -> Unit, onOpenFingers: () -> Unit) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AzSpacing.small, Alignment.End),
    ) {
        if (!state.readOnly && state.nextSite != null) {
            InjectButton(state.meal, onInjected, Modifier.weight(1f))
        }
        ProvideAccent(AzAccent.Fingers) {
            AzDropButton(
                stringResource(if (state.readOnly) R.string.home_open_fingers_parent else R.string.home_open_fingers),
                onOpenFingers,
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
            .height(AzButtonDefaults.MainHeight)
            .semantics { stateDescription = forMeal },
    )
}

/**
 * Home at lunch on the preview day, from the same rotation, plan and history every preview shares.
 * A function, not a property, so the app never builds it when it loads this file.
 */
private fun previewState(): HomeUiState = homeUiState(
    rotation = PreviewRotation.state,
    plan = PreviewRotation.mealPlan,
    injections = PreviewRotation.injections,
    today = PreviewRotation.today,
    now = PreviewRotation.mealPlan.timeOf(Meal.LUNCH),
    local = HomeLocal(),
)

/** [HomeContent] with [state] and no-op callbacks, as each preview needs it. */
@Composable
private fun PreviewHomeContent(state: HomeUiState) {
    AzPreviewScreen {
        HomeContent(
            state = state,
            onZoneSelected = {},
            onMealSelected = {},
            onInjected = {},
            onUndo = {},
            onToastDismissed = {},
            onEditorClosed = {},
            onOpenSettings = {},
            onOpenControl = {},
            onOpenSites = {},
            onOpenFingers = {},
        )
    }
}

@PreviewLightDark
@Composable
private fun HomeContentPreview() {
    PreviewHomeContent(previewState())
}

@PreviewLightDark
@Composable
private fun HomeContentJustMarkedPreview() {
    val receipt = InjectionReceipt(PreviewRotation.injections.last(), previousCursor = 0)
    PreviewHomeContent(previewState().copy(justMarked = receipt))
}

@PreviewLightDark
@Composable
private fun HomeContentAllDonePreview() {
    PreviewHomeContent(previewState().copy(mealsDoneToday = Meal.entries.toSet()))
}

@PreviewLightDark
@Composable
private fun HomeContentReadOnlyPreview() {
    PreviewHomeContent(previewState().copy(readOnly = true))
}

@PreviewLightDark
@Composable
private fun HomeContentNoSitesPreview() {
    val state = previewState()
    PreviewHomeContent(state.copy(next = state.next + (state.zone to null)))
}

private val HeaderMascotSize = 52.dp
private val TopButtonSize = 32.dp

/** The zone tiles' glow and edge, in each tile's accent. */
private const val ZONE_GLOW_ALPHA = 0.55f
private val ZoneGlowRadius = 20.dp
private const val ZONE_EDGE_ALPHA = 0.35f

/** Another zone's next site swaps in sideways, a third of the way, and pops a little as it lands. */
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
