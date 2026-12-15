package es.enylrad.azucarillo.core.designsystem.component

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import es.enylrad.azucarillo.core.designsystem.motion.AzMotion
import es.enylrad.azucarillo.core.designsystem.motion.glow
import es.enylrad.azucarillo.core.designsystem.motion.pressScale
import es.enylrad.azucarillo.core.designsystem.preview.AzPreviewColumn
import es.enylrad.azucarillo.core.designsystem.theme.AccentColors
import es.enylrad.azucarillo.core.designsystem.theme.AzIconSize
import es.enylrad.azucarillo.core.designsystem.theme.AzSpacing
import es.enylrad.azucarillo.core.designsystem.theme.AzStroke
import es.enylrad.azucarillo.core.designsystem.theme.AzucarilloTheme
import es.enylrad.azucarillo.core.designsystem.theme.LocalContentColor

enum class AzButtonStyle {
    /** Accent gradient with a glow: the main action of a screen. */
    Primary,

    /** Glass fill with accent text. */
    Secondary,

    /** Danger gradient: destructive actions. */
    Danger,

    /** Text only. */
    Ghost,
}

object AzButtonDefaults {
    /** A screen's main action: taller than a normal button, easy to hit. */
    val MainHeight = 60.dp
}

/** Pill button. [loading] swaps the label for a spinner without changing the button's size. */
@Composable
fun AzButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: AzButtonStyle = AzButtonStyle.Primary,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    loading: Boolean = false,
) {
    val colors = AzucarilloTheme.colors
    val accent = if (style == AzButtonStyle.Danger) AzucarilloTheme.danger else AzucarilloTheme.accent
    val shape = AzucarilloTheme.shapes.pill
    val interaction = remember { MutableInteractionSource() }
    val active = enabled && !loading
    val contentAlpha by animateEnabledAlphaAsState(enabled, label = "buttonAlpha")
    val filled = style == AzButtonStyle.Primary || style == AzButtonStyle.Danger
    val contentColor by animateColorAsState(
        when {
            filled -> colors.onAccent

            // Over the dark background the accent stays on the icon and the edge: as text it is hard to read.
            colors.isDark -> colors.textPrimary

            else -> accent.main
        },
        tween(AzMotion.MEDIUM),
        label = "buttonContent",
    )
    Box(
        modifier = modifier
            .alpha(contentAlpha)
            .pressScale(interaction)
            .then(style.background(accent, colors.glassStrong, shape, enabled))
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = active,
                role = Role.Button,
                onClick = onClick,
            )
            .defaultMinSize(minHeight = MinHeight)
            .padding(horizontal = AzSpacing.xxLarge, vertical = AzSpacing.mediumPlus),
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(LocalContentColor provides contentColor) {
            LabelOrSpinner(text, icon, loading, contentColor, iconColor = if (filled) contentColor else accent.main)
        }
    }
}

/** What sits behind the label in this style; [glassFill] is the secondary style's. */
private fun AzButtonStyle.background(accent: AccentColors, glassFill: Color, shape: Shape, enabled: Boolean): Modifier =
    when (this) {
        AzButtonStyle.Primary, AzButtonStyle.Danger ->
            Modifier
                .glow(shape, accent.glow.copy(alpha = GLOW_ALPHA), if (enabled) GlowRadius else 0.dp)
                .clip(shape)
                .background(accent.gradient)

        AzButtonStyle.Secondary ->
            Modifier
                .clip(shape)
                .background(glassFill)
                .border(AzStroke.thin, accent.main.copy(alpha = SECONDARY_EDGE_ALPHA), shape)

        AzButtonStyle.Ghost -> Modifier.clip(shape)
    }

/** The icon and label, or a spinner of the same size while [loading]. */
@Composable
private fun LabelOrSpinner(
    text: String,
    icon: ImageVector?,
    loading: Boolean,
    contentColor: Color,
    iconColor: Color,
) {
    AnimatedContent(
        targetState = loading,
        transitionSpec = { (fadeIn() + scaleIn(initialScale = AzMotion.POP_IN_SCALE)) togetherWith fadeOut() },
        label = "buttonLoading",
    ) { isLoading ->
        if (isLoading) {
            AzSpinner(size = SpinnerSize, color = contentColor)
        } else {
            Row(
                horizontalArrangement = Arrangement.spacedBy(AzSpacing.smallPlus),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (icon != null) AzIcon(icon, contentDescription = null, tint = iconColor, size = AzIconSize.xSmall)
                AzText(text, style = AzucarilloTheme.typography.label, maxLines = 1)
            }
        }
    }
}

object AzIconButtonDefaults {
    /** Big enough for a child's thumb, small enough for a top bar. */
    val Size = 46.dp
}

/**
 * Round glass button for an icon, such as the top bar's back and settings buttons. [loading] swaps
 * the icon for a spinner, as [AzButton] does.
 */
@Composable
fun AzIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = Color.Unspecified,
    enabled: Boolean = true,
    loading: Boolean = false,
    size: Dp = AzIconButtonDefaults.Size,
) {
    val colors = AzucarilloTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val alpha by animateEnabledAlphaAsState(enabled, label = "iconButtonAlpha")
    Box(
        modifier = modifier
            .size(size)
            .alpha(alpha)
            .pressScale(interaction, pressedScale = AzMotion.PRESS_ICON)
            .clip(CircleShape)
            .background(colors.glass)
            .border(AzStroke.thin, colors.glassBorder, CircleShape)
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled && !loading,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        AnimatedContent(
            targetState = loading,
            transitionSpec = { (fadeIn() + scaleIn(initialScale = AzMotion.POP_IN_SCALE)) togetherWith fadeOut() },
            label = "iconButtonLoading",
        ) { isLoading ->
            if (isLoading) {
                AzSpinner(size = AzIconSize.xSmall, color = tint.takeOrElse { AzucarilloTheme.accent.main })
            } else {
                AzIcon(icon, contentDescription, tint = tint, size = size * ICON_SHARE)
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun AzButtonPreview() {
    AzPreviewColumn {
        AzButtonStyle.entries.forEach { style -> AzButton(style.name, onClick = {}, style = style) }
        AzButton("With an icon", onClick = {}, icon = Icons.Rounded.Check)
        AzButton("Disabled", onClick = {}, enabled = false)
        AzButton("Loading", onClick = {}, loading = true)
    }
}

@PreviewLightDark
@Composable
private fun AzIconButtonPreview() {
    AzPreviewColumn {
        Row(horizontalArrangement = Arrangement.spacedBy(AzSpacing.medium)) {
            AzIconButton(Icons.Rounded.Settings, contentDescription = "Settings", onClick = {})
            AzIconButton(Icons.Rounded.Settings, contentDescription = "Settings", onClick = {}, enabled = false)
            AzIconButton(Icons.Rounded.Settings, contentDescription = "Settings", onClick = {}, loading = true)
        }
    }
}

/** Fades a button out while it is disabled and back in when it is enabled again. */
@Composable
private fun animateEnabledAlphaAsState(enabled: Boolean, label: String): State<Float> = animateFloatAsState(
    if (enabled) 1f else DISABLED_ALPHA,
    tween(AzMotion.MEDIUM),
    label = label,
)

/** Disabled buttons fade but stay readable, so a child still sees what they will do. */
private const val DISABLED_ALPHA = 0.45f
private const val GLOW_ALPHA = 0.5f
private const val SECONDARY_EDGE_ALPHA = 0.35f
private val GlowRadius = 18.dp

/** Big enough for a child's thumb. */
private val MinHeight = 52.dp
private val SpinnerSize = 22.dp

/** The icon's size as a share of its round button. */
private const val ICON_SHARE = 0.48f
