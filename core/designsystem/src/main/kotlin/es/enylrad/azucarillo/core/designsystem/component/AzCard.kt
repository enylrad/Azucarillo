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
import es.enylrad.azucarillo.core.designsystem.motion.AzMotion
import es.enylrad.azucarillo.core.designsystem.motion.glow
import es.enylrad.azucarillo.core.designsystem.motion.pressScale
import es.enylrad.azucarillo.core.designsystem.theme.AzSpacing
import es.enylrad.azucarillo.core.designsystem.theme.AzStroke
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
    contentPadding: PaddingValues = PaddingValues(AzSpacing.xLarge),
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = AzucarilloTheme.colors
    val accent = AzucarilloTheme.accent
    val shape = AzucarilloTheme.shapes.card
    val interaction = remember { MutableInteractionSource() }
    val edge = Brush.linearGradient(
        listOf(
            colors.glassBorder,
            if (glow) accent.main.copy(alpha = GLOW_EDGE_ALPHA) else colors.glassBorder.copy(alpha = FADED_EDGE_ALPHA),
        ),
    )
    val clickable = if (onClick != null) {
        Modifier
            .pressScale(interaction, pressedScale = AzMotion.PRESS_SURFACE)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
    } else {
        Modifier
    }
    val shadow = Color.Black.copy(alpha = if (colors.isDark) DARK_SHADOW_ALPHA else LIGHT_SHADOW_ALPHA)
    val sheen = Color.White.copy(alpha = if (colors.isDark) DARK_SHEEN_ALPHA else LIGHT_SHEEN_ALPHA)
    Column(
        modifier = modifier
            .then(clickable)
            .glow(
                shape = shape,
                color = if (glow) accent.glow.copy(alpha = GLOW_ALPHA) else shadow,
                radius = if (glow) GlowRadius else ShadowRadius,
                offsetY = if (glow) GlowOffset else ShadowOffset,
            )
            .clip(shape)
            .then(if (opaque) Modifier.background(colors.backgroundTop) else Modifier)
            .background(colors.glass)
            .background(Brush.verticalGradient(listOf(sheen, Color.Transparent)))
            .border(AzStroke.thin, edge, shape)
            .animateContentSize(spring(stiffness = Spring.StiffnessMediumLow))
            .padding(contentPadding),
        content = content,
    )
}

/** The edge fades from the glass border into the accent (glowing card) or into nothing. */
private const val GLOW_EDGE_ALPHA = 0.55f
private const val FADED_EDGE_ALPHA = 0.05f

/** A plain card casts a soft shadow, darker on the dark theme where it has to show at all. */
private const val DARK_SHADOW_ALPHA = 0.3f
private const val LIGHT_SHADOW_ALPHA = 0.06f
private val ShadowRadius = 18.dp
private val ShadowOffset = 4.dp

/** Light catching the top of the glass. */
private const val DARK_SHEEN_ALPHA = 0.05f
private const val LIGHT_SHEEN_ALPHA = 0.25f

/** The halo of the one card that matters most on a screen. */
private const val GLOW_ALPHA = 0.45f
private val GlowRadius = 32.dp
private val GlowOffset = 6.dp
