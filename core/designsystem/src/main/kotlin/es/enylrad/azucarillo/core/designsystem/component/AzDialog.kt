package es.enylrad.azucarillo.core.designsystem.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import es.enylrad.azucarillo.core.designsystem.motion.AzMotion
import es.enylrad.azucarillo.core.designsystem.preview.AzPreviewColumn
import es.enylrad.azucarillo.core.designsystem.theme.AzSpacing
import es.enylrad.azucarillo.core.designsystem.theme.AzucarilloTheme

/**
 * Glass dialog that springs in. [actions] go in a right-aligned row; pass [AzButton]s.
 * [dismissible] = false keeps it open on outside taps and back, for work in progress.
 */
@Composable
fun AzDialog(
    onDismissRequest: () -> Unit,
    title: String,
    modifier: Modifier = Modifier,
    dismissible: Boolean = true,
    actions: @Composable () -> Unit,
    content: @Composable () -> Unit,
) {
    // A preview draws one still frame: the dialog already in, not the invisible start of its entrance.
    val inPreview = LocalInspectionMode.current
    val visible = remember { MutableTransitionState(inPreview).apply { targetState = true } }
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(dismissOnBackPress = dismissible, dismissOnClickOutside = dismissible),
    ) {
        AnimatedVisibility(
            visibleState = visible,
            enter = fadeIn() + scaleIn(
                initialScale = ENTER_SCALE,
                animationSpec = AzMotion.bouncy(),
            ),
        ) {
            AzCard(
                modifier = modifier.fillMaxWidth(),
                glow = true,
                opaque = true,
                contentPadding = PaddingValues(AzSpacing.xxLarge),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(AzSpacing.large)) {
                    AzText(title, style = AzucarilloTheme.typography.headline)
                    // Long content scrolls between the fixed title and actions on small screens.
                    Column(
                        Modifier
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(AzSpacing.large),
                    ) {
                        content()
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = AzSpacing.xxSmall),
                        horizontalArrangement = Arrangement.spacedBy(AzSpacing.small, Alignment.End),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        actions()
                    }
                }
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun AzDialogPreview() {
    AzPreviewColumn {
        AzDialog(
            onDismissRequest = {},
            title = "Erase everything?",
            actions = {
                AzButton("Cancel", onClick = {}, style = AzButtonStyle.Ghost)
                AzButton("Erase", onClick = {}, style = AzButtonStyle.Danger)
            },
        ) {
            AzText("It can't be undone.", color = AzucarilloTheme.colors.textSecondary)
        }
    }
}

/** A dialog springs up from slightly smaller, so it feels like it pops toward the child. */
private const val ENTER_SCALE = 0.85f
