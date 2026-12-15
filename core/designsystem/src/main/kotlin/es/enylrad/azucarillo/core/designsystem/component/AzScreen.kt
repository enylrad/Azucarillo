package es.enylrad.azucarillo.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import es.enylrad.azucarillo.core.designsystem.motion.AzMotion
import es.enylrad.azucarillo.core.designsystem.motion.azEntrance
import es.enylrad.azucarillo.core.designsystem.motion.pressScale
import es.enylrad.azucarillo.core.designsystem.preview.AzPreviewScreen
import es.enylrad.azucarillo.core.designsystem.theme.AzSpacing
import es.enylrad.azucarillo.core.designsystem.theme.AzucarilloTheme

/**
 * Standard screen: top bar and a scrolling column with system-bar insets. It is transparent: the
 * app draws one [AzBackground] behind its navigation, so screen transitions never show a seam or
 * the window behind. Without a [title] there is no top bar (the content brings its own header).
 * [bottomBar] stays pinned above the navigation bar while the content scrolls behind it, so the
 * main action is always in reach. [toast] shows a transient message, above the bottom bar.
 */
@Composable
fun AzScreen(
    title: String?,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    backDescription: String? = null,
    actions: @Composable () -> Unit = {},
    toast: String? = null,
    onToastDismiss: () -> Unit = {},
    toastAction: String? = null,
    onToastAction: () -> Unit = {},
    bottomBar: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val density = LocalDensity.current
    var barHeight by remember { mutableStateOf(0.dp) }
    // Tighter above a pinned bar, so more of the content fits over it.
    val contentGap = if (bottomBar != null) AzSpacing.medium else AzSpacing.large
    Box(modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .imePadding(),
        ) {
            if (title != null) {
                AzTopBar(title = title, onBack = onBack, backDescription = backDescription, actions = actions)
            } else {
                Spacer(Modifier.height(AzSpacing.xxSmall))
            }
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = AzSpacing.xLarge)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(contentGap),
            ) {
                content()
                // Room for the last card to scroll out from under the pinned bar.
                Spacer(Modifier.height(AzSpacing.xxLarge + barHeight))
            }
        }
        if (bottomBar != null) {
            PinnedBar(onHeightChange = { barHeight = with(density) { it.toDp() } }, content = bottomBar)
        }
        AzToastHost(
            message = toast,
            onDismiss = onToastDismiss,
            duration = if (toastAction != null) AzToastDefaults.WithAction else AzToastDefaults.Duration,
            actionLabel = toastAction,
            onAction = onToastAction,
            bottomOffset = if (bottomBar != null) barHeight else 0.dp,
        )
    }
}

/**
 * [AzScreen]'s bottom bar, pinned above the navigation bar. It reports its height in pixels to
 * [onHeightChange], so the content can leave room to scroll out from under it.
 */
@Composable
private fun BoxScope.PinnedBar(onHeightChange: (Int) -> Unit, content: @Composable () -> Unit) {
    val colors = AzucarilloTheme.colors
    Box(
        Modifier
            .align(Alignment.BottomCenter)
            .fillMaxWidth()
            .onSizeChanged { onHeightChange(it.height) }
            // Fades the content into the background so the bar reads as its own layer.
            .background(
                Brush.verticalGradient(
                    0f to colors.backgroundBottom.copy(alpha = 0f),
                    BAR_FADE_END to colors.backgroundBottom.copy(alpha = BAR_FADE_ALPHA),
                    1f to colors.backgroundBottom,
                ),
            )
            .navigationBarsPadding()
            .padding(
                start = AzSpacing.xLarge,
                end = AzSpacing.xLarge,
                top = AzSpacing.largePlus,
                bottom = AzSpacing.smallPlus,
            ),
    ) {
        content()
    }
}

/** Large title with an optional round back button and trailing actions. */
@Composable
fun AzTopBar(
    title: String,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    backDescription: String? = null,
    actions: @Composable () -> Unit = {},
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = AzSpacing.xLarge, vertical = AzSpacing.medium),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AzSpacing.medium),
    ) {
        if (onBack != null) {
            AzIconButton(Icons.AutoMirrored.Rounded.ArrowBack, backDescription.orEmpty(), onBack)
        }
        AzText(
            text = title,
            style = AzucarilloTheme.typography.headline,
            maxLines = 1,
            modifier = Modifier
                .weight(1f)
                .semantics { heading() }
                .azEntrance(),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(AzSpacing.small)) { actions() }
    }
}

/** Title above a group of cards, with an optional [trailing] control such as a settings button. */
@Composable
fun SectionHeader(text: String, modifier: Modifier = Modifier, trailing: (@Composable () -> Unit)? = null) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AzSpacing.medium),
    ) {
        AzText(
            text = text.uppercase(),
            style = AzucarilloTheme.typography.caption,
            color = AzucarilloTheme.colors.textMuted,
            modifier = Modifier
                .weight(1f)
                .padding(start = AzSpacing.xxSmall, top = AzSpacing.small)
                .semantics { heading() },
        )
        trailing?.invoke()
    }
}

/**
 * Row inside a [AzCard]: icon, title, optional subtitle, and either a chevron when it is
 * tappable or a [trailing] control such as a button.
 */
@Composable
fun AzListRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: ImageVector? = null,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val colors = AzucarilloTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val clickable = if (onClick != null) {
        Modifier
            .pressScale(interaction, pressedScale = AzMotion.PRESS_SURFACE)
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick)
    } else {
        Modifier
    }
    AzRowLayout(title, subtitle, icon, modifier.then(clickable)) {
        if (trailing != null) {
            trailing()
        } else if (onClick != null) {
            AzIcon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = colors.textMuted)
        }
    }
}

/** What [AzListRow] and [AzSwitchRow] share: an icon, the title over the subtitle, and [trailing] at the end. */
@Composable
internal fun AzRowLayout(
    title: String,
    subtitle: String?,
    icon: ImageVector?,
    modifier: Modifier = Modifier,
    textModifier: Modifier = Modifier,
    trailing: @Composable () -> Unit,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = AzSpacing.xSmall),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AzSpacing.large),
    ) {
        if (icon != null) {
            AzIcon(icon, contentDescription = null, tint = AzucarilloTheme.accent.main)
        }
        Column(Modifier.weight(1f).then(textModifier), verticalArrangement = Arrangement.spacedBy(AzSpacing.hairline)) {
            AzText(title, style = AzucarilloTheme.typography.title)
            if (subtitle != null) {
                AzText(
                    subtitle,
                    style = AzucarilloTheme.typography.bodySmall,
                    color = AzucarilloTheme.colors.textSecondary,
                )
            }
        }
        trailing()
    }
}

@PreviewLightDark
@Composable
private fun AzScreenPreview() {
    AzPreviewScreen {
        AzScreen(
            title = "Screen title",
            onBack = {},
            backDescription = "Back",
            actions = { AzIconButton(Icons.Rounded.Settings, contentDescription = "Settings", onClick = {}) },
            bottomBar = { AzButton("Main action", onClick = {}) },
        ) {
            SectionHeader("Section")
            AzCard {
                AzListRow(title = "A row", subtitle = "With a subtitle", icon = Icons.Rounded.Schedule, onClick = {})
                AzListRow(title = "Another row", trailing = { AzSwitch(checked = true) })
            }
        }
    }
}

/** The pinned bar's top fades in over this share of its height, to almost opaque. */
private const val BAR_FADE_END = 0.3f
private const val BAR_FADE_ALPHA = 0.97f
