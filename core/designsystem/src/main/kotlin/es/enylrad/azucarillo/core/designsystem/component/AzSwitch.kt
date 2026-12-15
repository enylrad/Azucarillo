package es.enylrad.azucarillo.core.designsystem.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import es.enylrad.azucarillo.core.designsystem.motion.AzMotion
import es.enylrad.azucarillo.core.designsystem.motion.glow
import es.enylrad.azucarillo.core.designsystem.motion.pressScale
import es.enylrad.azucarillo.core.designsystem.preview.AzPreviewColumn
import es.enylrad.azucarillo.core.designsystem.theme.AccentColors
import es.enylrad.azucarillo.core.designsystem.theme.AzStroke
import es.enylrad.azucarillo.core.designsystem.theme.AzucarilloTheme

private val TrackWidth = 52.dp
private val TrackHeight = 30.dp
private val ThumbSize = 22.dp
private val ThumbInset = 4.dp
private const val GLOW_ALPHA = 0.45f
private val GlowRadius = 10.dp
private val GlowOffset = 2.dp

/** A disabled switch fades more than its text, which must stay readable. */
private const val DISABLED_TRACK_ALPHA = 0.4f
private const val DISABLED_TEXT_ALPHA = 0.5f

/**
 * On/off toggle: a glass track that fills with the accent gradient and glows when on, with a
 * thumb that springs across. Purely visual; [AzSwitchRow] makes a whole row toggle it.
 */
@Composable
fun AzSwitch(checked: Boolean, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val colors = AzucarilloTheme.colors
    val accent = AzucarilloTheme.accent
    val thumbOffset by animateDpAsState(
        if (checked) TrackWidth - ThumbSize - ThumbInset else ThumbInset,
        AzMotion.bouncy(),
        label = "switchThumb",
    )
    val thumbColor by animateColorAsState(
        targetValue = if (checked) accent.onFill else colors.textSecondary,
        label = "switchThumbColor",
    )
    val fill by animateColorAsState(if (checked) accent.main else Color.Transparent, label = "switchFill")
    val fillEnd by animateColorAsState(if (checked) accent.glow else Color.Transparent, label = "switchFillEnd")
    val thumbGlow = accent.glow.copy(alpha = GLOW_ALPHA)
    Box(
        modifier = modifier
            .size(TrackWidth, TrackHeight)
            .alpha(if (enabled) 1f else DISABLED_TRACK_ALPHA)
            .then(if (checked) Modifier.glow(CircleShape, thumbGlow, GlowRadius, offsetY = GlowOffset) else Modifier)
            .clip(CircleShape)
            .background(colors.glassStrong)
            .background(AccentColors(fill, fillEnd, accent.onFill).gradient)
            .border(AzStroke.thin, colors.glassBorder, CircleShape),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            Modifier
                .offset { IntOffset(thumbOffset.roundToPx(), 0) }
                .size(ThumbSize)
                .clip(CircleShape)
                .background(thumbColor),
        )
    }
}

/** A settings row with a title, an optional subtitle and icon, and an [AzSwitch]; the whole row toggles. */
@Composable
fun AzSwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: ImageVector? = null,
    enabled: Boolean = true,
) {
    val interaction = remember { MutableInteractionSource() }
    val toggle = Modifier
        .pressScale(interaction, pressedScale = AzMotion.PRESS_SURFACE)
        .toggleable(
            value = checked,
            enabled = enabled,
            role = Role.Switch,
            interactionSource = interaction,
            indication = null,
            onValueChange = onCheckedChange,
        )
    AzRowLayout(
        title = title,
        subtitle = subtitle,
        icon = icon,
        modifier = modifier.then(toggle),
        textModifier = Modifier.alpha(if (enabled) 1f else DISABLED_TEXT_ALPHA),
    ) {
        AzSwitch(checked = checked, enabled = enabled)
    }
}

@PreviewLightDark
@Composable
private fun AzSwitchRowPreview() {
    AzPreviewColumn {
        AzSwitchRow(title = "On", checked = true, onCheckedChange = {})
        AzSwitchRow(
            title = "Off, with an icon",
            checked = false,
            onCheckedChange = {},
            subtitle = "A line that explains it",
            icon = Icons.Rounded.Notifications,
        )
        AzSwitchRow(title = "Disabled", checked = true, onCheckedChange = {}, enabled = false)
    }
}
