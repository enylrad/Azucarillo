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
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import es.enylrad.azucarillo.core.designsystem.motion.AzMotion
import es.enylrad.azucarillo.core.designsystem.motion.glow
import es.enylrad.azucarillo.core.designsystem.motion.pressScale
import es.enylrad.azucarillo.core.designsystem.preview.AzPreviewColumn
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
    val glowAlpha = if (colors.isDark) GLOW_ALPHA_DARK else GLOW_ALPHA_LIGHT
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
    Column(
        modifier = modifier
            .then(clickable)
            .glow(
                shape = shape,
                color = if (glow) accent.glow.copy(alpha = glowAlpha) else colors.cardShadow,
                radius = if (glow) GlowRadius else ShadowRadius,
                offsetY = if (glow) GlowOffset else ShadowOffset,
            )
            .clip(shape)
            .then(if (opaque) Modifier.background(colors.backgroundTop) else Modifier)
            .background(colors.glass)
            .background(Brush.verticalGradient(listOf(colors.cardSheen, Color.Transparent)))
            .border(AzStroke.thin, edge, shape)
            .animateContentSize(spring(stiffness = Spring.StiffnessMediumLow))
            .padding(contentPadding),
        content = content,
    )
}

@PreviewLightDark
@Composable
private fun AzCardPreview() {
    AzPreviewColumn {
        AzCard { AzText("A plain card") }
        AzCard(glow = true) { AzText("The card that matters most, glowing") }
        AzCard(opaque = true, onClick = {}) { AzText("An opaque card you can tap") }
    }
}

/** The edge fades from the glass border into the accent (glowing card) or into nothing. */
private const val GLOW_EDGE_ALPHA = 0.55f
private const val FADED_EDGE_ALPHA = 0.05f

/** How far a plain card's shadow spreads and drops. */
private val ShadowRadius = 18.dp
private val ShadowOffset = 4.dp

/**
 * The halo of the one card that matters most on a screen. It also shows through the glass, so the dark theme
 * keeps it low for the text on the card to stand out.
 */
private const val GLOW_ALPHA_LIGHT = 0.45f
private const val GLOW_ALPHA_DARK = 0.25f
private val GlowRadius = 32.dp
private val GlowOffset = 6.dp
