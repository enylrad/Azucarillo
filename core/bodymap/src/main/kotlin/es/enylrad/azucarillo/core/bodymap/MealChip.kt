package es.enylrad.azucarillo.core.bodymap

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import es.enylrad.azucarillo.core.designsystem.component.AzIcon
import es.enylrad.azucarillo.core.designsystem.component.AzText
import es.enylrad.azucarillo.core.designsystem.motion.AzMotion
import es.enylrad.azucarillo.core.designsystem.motion.glow
import es.enylrad.azucarillo.core.designsystem.motion.pressScale
import es.enylrad.azucarillo.core.designsystem.preview.AzPreviewColumn
import es.enylrad.azucarillo.core.designsystem.theme.AzAccent
import es.enylrad.azucarillo.core.designsystem.theme.AzIconSize
import es.enylrad.azucarillo.core.designsystem.theme.AzSpacing
import es.enylrad.azucarillo.core.designsystem.theme.AzStroke
import es.enylrad.azucarillo.core.designsystem.theme.AzucarilloTheme
import es.enylrad.azucarillo.core.designsystem.theme.accentColors
import es.enylrad.azucarillo.core.rotation.model.Meal
import es.enylrad.azucarillo.core.rotation.preview.PreviewRotation

/** How big a [MealChip] is: room for a two-line name under a round icon. */
enum class MealChipSize(val width: Dp, val circle: Dp, val label: TextUnit, val icon: Dp, val glows: Boolean) {
    Regular(width = 62.dp, circle = 46.dp, label = 11.sp, icon = AzIconSize.medium, glows = true),

    /** Smaller and without the glow, to fit inside a dialog. */
    Compact(width = 52.dp, circle = 40.dp, label = 10.sp, icon = AzIconSize.small, glows = false),
}

/**
 * A meal as a round icon over its name. The [selected] one is filled and ringed in the accent; a
 * [done] one turns gold with a check. Without [onClick] it only shows.
 */
@Composable
fun MealChip(
    meal: Meal,
    selected: Boolean,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    done: Boolean = false,
    size: MealChipSize = MealChipSize.Regular,
) {
    val colors = AzucarilloTheme.colors
    val accent = AzucarilloTheme.accent
    val gold = accentColors(AzAccent.Gold, colors.isDark)
    val interaction = remember { MutableInteractionSource() }
    val clickable = if (onClick == null) {
        Modifier
    } else {
        Modifier
            .pressScale(interaction, AzMotion.PRESS_CHIP)
            .clickable(interaction, indication = null, role = Role.RadioButton, onClick = onClick)
    }
    val glowRadius = if (selected && size.glows) GlowRadius else 0.dp
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.width(size.width).then(clickable),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(size.circle)
                .glow(CircleShape, accent.glow.copy(alpha = GLOW_ALPHA), glowRadius)
                .clip(CircleShape)
                .background(
                    when {
                        done -> gold.main
                        selected -> accent.main
                        else -> colors.glassStrong
                    },
                )
                .border(
                    if (selected) AzStroke.thick else AzStroke.thin,
                    if (selected) accent.main else colors.glassBorder,
                    CircleShape,
                ),
        ) {
            AzIcon(
                imageVector = if (done) Icons.Rounded.Check else meal.icon,
                contentDescription = null,
                tint = if (done || selected) colors.onAccent else colors.textPrimary,
                size = size.icon,
            )
        }
        Spacer(Modifier.height(AzSpacing.xxSmall))
        AzText(
            stringResource(meal.nameRes),
            style = AzucarilloTheme.typography.caption.copy(fontSize = size.label, letterSpacing = 0.sp),
            color = if (selected) accent.main else colors.textSecondary,
            textAlign = TextAlign.Center,
            maxLines = 2,
        )
    }
}

@PreviewLightDark
@Composable
private fun MealChipPreview() {
    val done = PreviewRotation.injections.filter { it.day == PreviewRotation.today }.map { it.meal }.toSet()
    val selected = Meal.entries.first { it !in done }
    AzPreviewColumn {
        MealChipSize.entries.forEach { size ->
            Row {
                Meal.entries.forEach { meal ->
                    MealChip(meal, selected = meal == selected, onClick = {}, done = meal in done, size = size)
                }
            }
        }
    }
}

private const val GLOW_ALPHA = 0.5f
private val GlowRadius = 14.dp
