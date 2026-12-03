package es.enylrad.azucarillo.core.designsystem.component

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import es.enylrad.azucarillo.core.designsystem.motion.glow
import es.enylrad.azucarillo.core.designsystem.motion.pressScale
import es.enylrad.azucarillo.core.designsystem.theme.AzucarilloTheme

/**
 * Translucent card with a thin luminous edge. With [glow] it casts a soft halo in the current
 * accent, used for the one card that matters most on a screen. [opaque] puts the screen's own
 * background under the glass, for cards shown over the system scrim (dialogs, toasts). Size changes
 * animate.
 */
@Composable
fun AzCard(
    modifier: Modifier = Modifier,
    glow: Boolean = false,
    opaque: Boolean = false,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(20.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = AzucarilloTheme.colors
    val accent = AzucarilloTheme.accent
    val shape = AzucarilloTheme.shapes.card
    val interaction = remember { MutableInteractionSource() }
    val edge = Brush.linearGradient(
        listOf(
            colors.glassBorder,
            if (glow) accent.main.copy(alpha = 0.55f) else colors.glassBorder.copy(alpha = 0.05f),
        ),
    )
    val clickable = if (onClick != null) {
        Modifier
            .pressScale(interaction, pressedScale = 0.98f)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
    } else {
        Modifier
    }
    val shadow = Color.Black.copy(alpha = if (colors.isDark) 0.3f else 0.06f)
    val sheen = Color.White.copy(alpha = if (colors.isDark) 0.05f else 0.25f)
    Column(
        modifier = modifier
            .then(clickable)
            .glow(
                shape = shape,
                color = if (glow) accent.glow.copy(alpha = 0.45f) else shadow,
                radius = if (glow) 32.dp else 18.dp,
                offsetY = if (glow) 6.dp else 4.dp,
            )
            .clip(shape)
            .then(if (opaque) Modifier.background(colors.backgroundTop) else Modifier)
            .background(colors.glass)
            .background(Brush.verticalGradient(listOf(sheen, Color.Transparent)))
            .border(1.dp, edge, shape)
            .animateContentSize(spring(stiffness = Spring.StiffnessMediumLow))
            .padding(contentPadding),
        content = content,
    )
}
