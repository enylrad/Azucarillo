package es.enylrad.azucarillo.core.designsystem.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import es.enylrad.azucarillo.core.designsystem.motion.pressScale
import es.enylrad.azucarillo.core.designsystem.motion.azEntrance
import es.enylrad.azucarillo.core.designsystem.theme.AzucarilloTheme

/**
 * Standard screen: top bar and a scrolling column with system-bar insets. It is transparent: the
 * app draws one [AzBackground] behind its navigation, so screen transitions never show a seam or
 * the window behind. [toast] shows a transient message over the content.
 */
@Composable
fun AzScreen(
    title: String,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    backDescription: String? = null,
    actions: @Composable () -> Unit = {},
    toast: String? = null,
    onToastDismiss: () -> Unit = {},
    toastAction: String? = null,
    onToastAction: () -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    Box(modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .imePadding(),
        ) {
            AzTopBar(title = title, onBack = onBack, backDescription = backDescription, actions = actions)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                content()
                Spacer(Modifier.height(24.dp))
            }
        }
        AzToastHost(
            message = toast,
            onDismiss = onToastDismiss,
            // A toast with an action (Undo) stays longer, so there's time to reach it.
            durationMillis = if (toastAction != null) ACTION_TOAST_MILLIS else 3500,
            actionLabel = toastAction,
            onAction = onToastAction,
        )
    }
}

/** Large title with an optional round back button and trailing actions. */
@Composable
fun AzTopBar(
    title: String,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    backDescription: String? = null,
    actions: @Composable () -> Unit = {},
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (onBack != null) {
            AzIconButton(Icons.AutoMirrored.Rounded.ArrowBack, backDescription.orEmpty(), onBack)
        }
        AzText(
            text = title,
            style = AzucarilloTheme.typography.headline,
            maxLines = 1,
            modifier = Modifier
                .weight(1f)
                .semantics { heading() }
                .azEntrance(),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { actions() }
    }
}

/** Title above a group of cards, with an optional [trailing] control such as a settings button. */
@Composable
fun SectionHeader(text: String, modifier: Modifier = Modifier, trailing: (@Composable () -> Unit)? = null) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        AzText(
            text = text.uppercase(),
            style = AzucarilloTheme.typography.caption,
            color = AzucarilloTheme.colors.textMuted,
            modifier = Modifier
                .weight(1f)
                .padding(start = 4.dp, top = 8.dp)
                .semantics { heading() },
        )
        trailing?.invoke()
    }
}

/**
 * Row inside a [AzCard]: icon, title, optional subtitle, and either a chevron when it is
 * tappable or a [trailing] control such as a button.
 */
@Composable
fun AzListRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: ImageVector? = null,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val colors = AzucarilloTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val clickable = if (onClick != null) {
        Modifier
            .pressScale(interaction, pressedScale = 0.98f)
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick)
    } else {
        Modifier
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(clickable)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        if (icon != null) {
            Box(contentAlignment = Alignment.Center) {
                AzIcon(icon, contentDescription = null, tint = AzucarilloTheme.accent.main)
            }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            AzText(title, style = AzucarilloTheme.typography.title)
            if (subtitle != null) {
                AzText(subtitle, style = AzucarilloTheme.typography.bodySmall, color = colors.textSecondary)
            }
        }
        if (trailing != null) {
            trailing()
        } else if (onClick != null) {
            AzIcon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = colors.textMuted)
        }
    }
}

private const val ACTION_TOAST_MILLIS = 8000L
