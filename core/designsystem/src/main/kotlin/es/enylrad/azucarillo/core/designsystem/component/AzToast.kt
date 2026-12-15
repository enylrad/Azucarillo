package es.enylrad.azucarillo.core.designsystem.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import es.enylrad.azucarillo.core.designsystem.motion.AzMotion
import es.enylrad.azucarillo.core.designsystem.motion.rememberWhileShowing
import es.enylrad.azucarillo.core.designsystem.preview.AzPreviewColumn
import es.enylrad.azucarillo.core.designsystem.theme.AzSpacing
import es.enylrad.azucarillo.core.designsystem.theme.AzucarilloTheme
import kotlinx.coroutines.delay
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/**
 * Glass toast that slides up from the bottom, stays [duration] and calls [onDismiss].
 * Keeps showing the last text while it slides out. With [actionLabel] it shows a button (such as
 * "Undo") that calls [onAction] and dismisses the toast. [bottomOffset] lifts it above a pinned
 * bottom bar.
 */
@Composable
fun BoxScope.AzToastHost(
    message: String?,
    onDismiss: () -> Unit,
    duration: Duration = AzToastDefaults.Duration,
    actionLabel: String? = null,
    onAction: () -> Unit = {},
    bottomOffset: Dp = 0.dp,
) {
    val lastAction = rememberWhileShowing(actionLabel, showing = message != null)
    val lastMessage = rememberWhileShowing(message, showing = message != null)
    LaunchedEffect(message) {
        if (message != null) {
            delay(duration)
            onDismiss()
        }
    }
    val bottomPadding = if (bottomOffset > 0.dp) bottomOffset else AzSpacing.large
    AnimatedVisibility(
        visible = message != null,
        modifier = Modifier
            .align(Alignment.BottomCenter)
            // A bottom bar already accounts for the navigation bar in its height.
            .then(if (bottomOffset > 0.dp) Modifier else Modifier.navigationBarsPadding())
            .padding(start = AzSpacing.large, end = AzSpacing.large, top = AzSpacing.large, bottom = bottomPadding),
        enter = slideInVertically(AzMotion.bouncy()) { it } + fadeIn(),
        exit = slideOutVertically { it } + fadeOut(),
    ) {
        AzCard(
            modifier = Modifier.fillMaxWidth(),
            glow = true,
            opaque = true,
            contentPadding = PaddingValues(horizontal = AzSpacing.xLarge, vertical = AzSpacing.large),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(AzSpacing.medium),
            ) {
                Box(Modifier.weight(1f)) {
                    AzText(
                        text = lastMessage.orEmpty(),
                        style = AzucarilloTheme.typography.body.copy(fontWeight = FontWeight.SemiBold),
                    )
                }
                lastAction?.let { label ->
                    AzButton(
                        text = label,
                        onClick = {
                            onAction()
                            onDismiss()
                        },
                        style = AzButtonStyle.Secondary,
                    )
                }
            }
        }
    }
}

/** How long toasts stay on screen. */
object AzToastDefaults {
    /** A plain message: long enough to read. */
    val Duration: Duration = 3500.milliseconds

    /** A toast with an action (Undo) stays longer, so there's time to reach it. */
    val WithAction: Duration = 8.seconds
}

@PreviewLightDark
@Composable
private fun AzToastHostPreview() {
    AzPreviewColumn {
        Box(Modifier.fillMaxWidth()) {
            AzToastHost(message = "Done! See you at lunch", onDismiss = {}, actionLabel = "Undo")
        }
    }
}
