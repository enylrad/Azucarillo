package es.enylrad.azucarillo.core.designsystem.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.Dp
import es.enylrad.azucarillo.core.designsystem.motion.AzMotion
import es.enylrad.azucarillo.core.designsystem.motion.rememberWhileShowing
import es.enylrad.azucarillo.core.designsystem.preview.AzPreviewColumn
import es.enylrad.azucarillo.core.designsystem.theme.AzSpacing
import es.enylrad.azucarillo.core.designsystem.theme.AzStroke
import es.enylrad.azucarillo.core.designsystem.theme.AzucarilloTheme

/**
 * Single-line glass text field. The edge lights up in the accent while focused and turns red on
 * [error], whose message slides in below.
 */
@Composable
fun AzTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    error: String? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    trailing: (@Composable () -> Unit)? = null,
    enabled: Boolean = true,
) {
    val colors = AzucarilloTheme.colors
    val accent = AzucarilloTheme.accent
    val danger = AzucarilloTheme.danger
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val edge by animateColorAsState(
        when {
            error != null -> danger.main
            focused -> accent.main
            else -> colors.glassBorder
        },
        tween(AzMotion.MEDIUM),
        label = "fieldEdge",
    )
    Column(modifier, verticalArrangement = Arrangement.spacedBy(AzSpacing.xSmall)) {
        AzText(
            text = label,
            style = AzucarilloTheme.typography.caption,
            color = if (focused) accent.main else colors.textSecondary,
        )
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            enabled = enabled,
            singleLine = true,
            textStyle = AzucarilloTheme.typography.body.copy(color = colors.textPrimary),
            cursorBrush = SolidColor(accent.main),
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            visualTransformation = visualTransformation,
            interactionSource = interaction,
            modifier = Modifier.fillMaxWidth(),
            decorationBox = { inner ->
                DecorationBox(
                    edge = edge,
                    edgeWidth = if (focused || error != null) AzStroke.focused else AzStroke.thin,
                    placeholder = placeholder.takeIf { value.isEmpty() },
                    trailing = trailing,
                    inner = inner,
                )
            },
        )
        val shownError = rememberWhileShowing(error, showing = error != null)
        AnimatedVisibility(
            visible = error != null,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically(),
        ) {
            AzText(shownError.orEmpty(), style = AzucarilloTheme.typography.bodySmall, color = danger.main)
        }
    }
}

/** The field's glass box around the typed text ([inner]), with the [placeholder] behind it while it is empty. */
@Composable
private fun DecorationBox(
    edge: Color,
    edgeWidth: Dp,
    placeholder: String?,
    trailing: (@Composable () -> Unit)?,
    inner: @Composable () -> Unit,
) {
    val colors = AzucarilloTheme.colors
    val shape = AzucarilloTheme.shapes.control
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.glassStrong)
            .border(edgeWidth, edge, shape)
            .padding(
                start = AzSpacing.large,
                end = if (trailing != null) AzSpacing.xSmall else AzSpacing.large,
                top = AzSpacing.mediumPlus,
                bottom = AzSpacing.mediumPlus,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.weight(1f)) {
            if (placeholder != null) {
                AzText(placeholder, color = colors.textMuted, maxLines = 1)
            }
            inner()
        }
        trailing?.invoke()
    }
}

@PreviewLightDark
@Composable
private fun AzTextFieldPreview() {
    AzPreviewColumn {
        AzTextField(value = "", onValueChange = {}, label = "Empty", placeholder = "A placeholder")
        AzTextField(value = "Some text", onValueChange = {}, label = "Filled")
        AzTextField(value = "Wrong", onValueChange = {}, label = "With an error", error = "That doesn't work.")
        AzTextField(value = "Can't change", onValueChange = {}, label = "Disabled", enabled = false)
    }
}
