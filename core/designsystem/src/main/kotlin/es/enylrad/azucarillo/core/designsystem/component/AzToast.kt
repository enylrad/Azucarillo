package es.enylrad.azucarillo.core.designsystem.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import es.enylrad.azucarillo.core.designsystem.theme.AzucarilloTheme
import kotlinx.coroutines.delay

/**
 * Glass toast that slides up from the bottom, stays [durationMillis] and calls [onDismiss].
 * Keeps showing the last text while it slides out. With [actionLabel] it shows a button (such as
 * "Undo") that calls [onAction] and dismisses the toast.
 */
@Composable
fun BoxScope.AzToastHost(
    message: String?,
    onDismiss: () -> Unit,
    durationMillis: Long = 3500,
    actionLabel: String? = null,
    onAction: () -> Unit = {},
) {
    var lastAction by remember { mutableStateOf(actionLabel) }
    if (message != null) lastAction = actionLabel
    var lastMessage by remember { mutableStateOf(message) }
    if (message != null) lastMessage = message
    LaunchedEffect(message) {
        if (message != null) {
            delay(durationMillis)
            onDismiss()
        }
    }
    AnimatedVisibility(
        visible = message != null,
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .navigationBarsPadding()
            .padding(16.dp),
        enter = slideInVertically(spring(dampingRatio = Spring.DampingRatioMediumBouncy)) { it } + fadeIn(),
        exit = slideOutVertically { it } + fadeOut(),
    ) {
        AzCard(modifier = Modifier.fillMaxWidth(), glow = true, opaque = true, contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.weight(1f)) { AzText(lastMessage.orEmpty(), style = AzucarilloTheme.typography.title) }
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
