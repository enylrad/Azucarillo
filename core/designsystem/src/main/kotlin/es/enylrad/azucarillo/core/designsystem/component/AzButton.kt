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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import es.enylrad.azucarillo.core.designsystem.motion.AzMotion
import es.enylrad.azucarillo.core.designsystem.motion.glow
import es.enylrad.azucarillo.core.designsystem.motion.pressScale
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
    val contentAlpha by animateFloatAsState(if (enabled) 1f else 0.45f, tween(AzMotion.MEDIUM), label = "buttonAlpha")
    val filled = style == AzButtonStyle.Primary || style == AzButtonStyle.Danger
    val contentColor by animateColorAsState(
        when {
            filled -> colors.onAccent
            else -> accent.main
        },
        tween(AzMotion.MEDIUM),
        label = "buttonContent",
    )
    val background = when (style) {
        AzButtonStyle.Primary, AzButtonStyle.Danger ->
            Modifier
                .glow(shape, accent.glow.copy(alpha = 0.5f), if (enabled) 18.dp else 0.dp)
                .clip(shape)
                .background(Brush.horizontalGradient(listOf(accent.main, accent.glow)))

        AzButtonStyle.Secondary ->
            Modifier
                .clip(shape)
                .background(colors.glassStrong)
                .border(1.dp, accent.main.copy(alpha = 0.35f), shape)

        AzButtonStyle.Ghost -> Modifier.clip(shape)
    }
    Box(
        modifier = modifier
            .alpha(contentAlpha)
            .pressScale(interaction)
            .then(background)
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = active,
                role = Role.Button,
                onClick = onClick,
            )
            .defaultMinSize(minHeight = 52.dp)
            .padding(horizontal = 24.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(LocalContentColor provides contentColor) {
            AnimatedContent(
                targetState = loading,
                transitionSpec = { (fadeIn() + scaleIn(initialScale = 0.8f)) togetherWith fadeOut() },
                label = "buttonLoading",
            ) { isLoading ->
                if (isLoading) {
                    AzSpinner(size = 22.dp, color = contentColor)
                } else {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (icon != null) AzIcon(icon, contentDescription = null, size = 20.dp)
                        AzText(text, style = AzucarilloTheme.typography.label, maxLines = 1)
                    }
                }
            }
        }
    }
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
    size: Dp = 46.dp,
) {
    val colors = AzucarilloTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val alpha by animateFloatAsState(if (enabled) 1f else 0.45f, tween(AzMotion.MEDIUM), label = "iconButtonAlpha")
    Box(
        modifier = modifier
            .size(size)
            .alpha(alpha)
            .pressScale(interaction, pressedScale = 0.88f)
            .clip(CircleShape)
            .background(colors.glass)
            .border(1.dp, colors.glassBorder, CircleShape)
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
            transitionSpec = { (fadeIn() + scaleIn(initialScale = 0.8f)) togetherWith fadeOut() },
            label = "iconButtonLoading",
        ) { isLoading ->
            if (isLoading) {
                AzSpinner(size = 20.dp, color = if (tint == Color.Unspecified) AzucarilloTheme.accent.main else tint)
            } else {
                AzIcon(icon, contentDescription, tint = tint, size = size * 0.48f)
            }
        }
    }
}
