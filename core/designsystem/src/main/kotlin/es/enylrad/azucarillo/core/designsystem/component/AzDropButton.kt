package es.enylrad.azucarillo.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import es.enylrad.azucarillo.core.designsystem.motion.AzMotion
import es.enylrad.azucarillo.core.designsystem.motion.glow
import es.enylrad.azucarillo.core.designsystem.motion.pressScale
import es.enylrad.azucarillo.core.designsystem.preview.AzPreviewColumn
import es.enylrad.azucarillo.core.designsystem.semantics.contentDescription
import es.enylrad.azucarillo.core.designsystem.theme.AzAccent
import es.enylrad.azucarillo.core.designsystem.theme.AzSpacing
import es.enylrad.azucarillo.core.designsystem.theme.AzucarilloTheme
import es.enylrad.azucarillo.core.designsystem.theme.ProvideAccent

object AzDropButtonDefaults {
    /** As tall as a screen's main button, to sit beside it. */
    val Size = AzButtonDefaults.MainHeight
}

/**
 * A button that is itself a drop, in the current accent. It takes taps on its whole square, not only
 * inside the outline. It has no text, so [contentDescription] says what it does.
 */
@Composable
fun AzDropButton(
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = AzDropButtonDefaults.Size,
) {
    val accent = AzucarilloTheme.accent
    val shine = AzucarilloTheme.colors.dropShine
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .size(size)
            .pressScale(interaction, pressedScale = AzMotion.PRESS_ICON)
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick)
            .contentDescription(contentDescription),
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .glow(DropShape, accent.glow.copy(alpha = GLOW_ALPHA), GlowRadius)
                .clip(DropShape)
                .background(accent.gradient)
                .drawBehind {
                    val center = Offset(this.size.width * 0.35f, this.size.height * 0.68f)
                    val glint = Size(this.size.width * 0.09f, this.size.height * 0.22f)
                    rotate(GLINT_TILT, pivot = center) {
                        drawOval(shine, topLeft = center - Offset(glint.width / 2, glint.height / 2), size = glint)
                    }
                },
        )
    }
}

/** A falling drop: round at the bottom and pointed at the top, centered and as tall as its box. */
internal val DropShape: Shape = GenericShape { size, _ ->
    val middle = size.width / 2
    val radius = minOf(size.height * BELLY_RADIUS, middle)
    val belly = Rect(center = Offset(middle, size.height - radius), radius = radius)
    moveTo(middle, 0f)
    cubicTo(middle + radius * 0.3f, size.height * 0.2f, belly.right, size.height * 0.38f, belly.right, belly.center.y)
    arcTo(belly, startAngleDegrees = 0f, sweepAngleDegrees = 180f, forceMoveTo = false)
    cubicTo(belly.left, size.height * 0.38f, middle - radius * 0.3f, size.height * 0.2f, middle, 0f)
    close()
}

@PreviewLightDark
@Composable
private fun AzDropButtonPreview() {
    AzPreviewColumn {
        ProvideAccent(AzAccent.Fingers) {
            // Room for the whole glow, which a preview cuts at its edge.
            AzDropButton(contentDescription = "Measure", onClick = {}, Modifier.padding(AzSpacing.xxLarge))
        }
    }
}

/** The drop's round part, as a share of its height. */
private const val BELLY_RADIUS = 0.37f
private const val GLINT_TILT = -20f
private const val GLOW_ALPHA = 0.5f
private val GlowRadius = 18.dp
