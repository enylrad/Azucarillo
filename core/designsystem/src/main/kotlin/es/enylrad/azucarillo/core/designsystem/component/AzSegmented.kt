package es.enylrad.azucarillo.core.designsystem.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import es.enylrad.azucarillo.core.designsystem.motion.AzMotion
import es.enylrad.azucarillo.core.designsystem.motion.glow
import es.enylrad.azucarillo.core.designsystem.preview.AzPreviewColumn
import es.enylrad.azucarillo.core.designsystem.theme.AzSpacing
import es.enylrad.azucarillo.core.designsystem.theme.AzStroke
import es.enylrad.azucarillo.core.designsystem.theme.AzucarilloTheme

/** Choice between a few options with a glowing thumb that springs to the selected one. */
@Composable
fun <T> AzSegmented(
    options: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
    label: @Composable (T) -> String,
    modifier: Modifier = Modifier,
) {
    val colors = AzucarilloTheme.colors
    val accent = AzucarilloTheme.accent
    val shape = AzucarilloTheme.shapes.pill
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(Height)
            .clip(shape)
            .background(colors.glassStrong)
            .border(AzStroke.thin, colors.glassBorder, shape)
            .padding(AzSpacing.xxSmall),
    ) {
        val itemWidth = maxWidth / options.size
        val index = options.indexOf(selected).coerceAtLeast(0)
        val thumbOffset by animateDpAsState(
            itemWidth * index,
            AzMotion.bouncy(),
            label = "segmentThumb",
        )
        Box(
            Modifier
                .offset { IntOffset(thumbOffset.roundToPx(), 0) }
                .width(itemWidth)
                .fillMaxHeight()
                .glow(shape, accent.glow.copy(alpha = GLOW_ALPHA), GlowRadius, offsetY = GlowOffset)
                .clip(shape)
                .background(accent.gradient),
        )
        Row(Modifier.fillMaxWidth()) {
            options.forEach { option ->
                val isSelected = option == selected
                val textColor by animateColorAsState(
                    targetValue = if (isSelected) colors.onAccent else colors.textSecondary,
                    label = "segmentText",
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .semantics { this.selected = isSelected }
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.Tab,
                        ) { onSelect(option) },
                    contentAlignment = Alignment.Center,
                ) {
                    AzText(label(option), style = AzucarilloTheme.typography.label, color = textColor, maxLines = 1)
                }
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun AzSegmentedPreview() {
    val options = listOf("System", "Light", "Dark")
    AzPreviewColumn {
        AzSegmented(options = options, selected = options.first(), onSelect = {}, label = { it })
        AzSegmented(options = options, selected = options.last(), onSelect = {}, label = { it })
    }
}

private val Height = 48.dp
private const val GLOW_ALPHA = 0.5f
private val GlowRadius = 12.dp
private val GlowOffset = 2.dp
