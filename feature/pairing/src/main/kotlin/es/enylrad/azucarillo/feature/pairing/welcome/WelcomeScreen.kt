package es.enylrad.azucarillo.feature.pairing.welcome

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FamilyRestroom
import androidx.compose.material.icons.rounded.Vaccines
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import es.enylrad.azucarillo.core.designsystem.component.AzCard
import es.enylrad.azucarillo.core.designsystem.component.AzIcon
import es.enylrad.azucarillo.core.designsystem.component.AzScreen
import es.enylrad.azucarillo.core.designsystem.component.AzText
import es.enylrad.azucarillo.core.designsystem.component.Mascot
import es.enylrad.azucarillo.core.designsystem.component.MascotMood
import es.enylrad.azucarillo.core.designsystem.motion.azEntrance
import es.enylrad.azucarillo.core.designsystem.preview.AzPreviewScreen
import es.enylrad.azucarillo.core.designsystem.theme.AppAccent
import es.enylrad.azucarillo.core.designsystem.theme.AzAccent
import es.enylrad.azucarillo.core.designsystem.theme.AzIconSize
import es.enylrad.azucarillo.core.designsystem.theme.AzSpacing
import es.enylrad.azucarillo.core.designsystem.theme.AzucarilloTheme
import es.enylrad.azucarillo.core.designsystem.theme.ProvideAccent
import es.enylrad.azucarillo.feature.pairing.R

/** First start on a new phone: is it the child's, or a parent's that will follow the child's? */
@Composable
internal fun WelcomeScreen(onChild: () -> Unit, onParent: () -> Unit) {
    AppAccent(AzAccent.Brand)
    AzScreen(title = null) {
        Column(
            Modifier.fillMaxWidth().padding(top = AzSpacing.xxLarge),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(AzSpacing.medium),
        ) {
            Mascot(MascotMood.Happy, Modifier.azEntrance(0), size = MascotSize)
            AzText(
                stringResource(R.string.welcome_title),
                Modifier.azEntrance(1),
                style = AzucarilloTheme.typography.headline,
                textAlign = TextAlign.Center,
            )
        }
        Spacer(Modifier.height(AzSpacing.small))
        ProvideAccent(AzAccent.Abdomen) {
            RoleCard(
                icon = Icons.Rounded.Vaccines,
                title = stringResource(R.string.welcome_child),
                text = stringResource(R.string.welcome_child_text),
                onClick = onChild,
                modifier = Modifier.azEntrance(2),
            )
        }
        ProvideAccent(AzAccent.Arms) {
            RoleCard(
                icon = Icons.Rounded.FamilyRestroom,
                title = stringResource(R.string.welcome_parent),
                text = stringResource(R.string.welcome_parent_text),
                onClick = onParent,
                modifier = Modifier.azEntrance(3),
            )
        }
    }
}

@Composable
private fun RoleCard(
    icon: ImageVector,
    title: String,
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AzCard(modifier.fillMaxWidth(), glow = true, onClick = onClick) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AzSpacing.large),
        ) {
            AzIcon(icon, contentDescription = null, tint = AzucarilloTheme.accent.main, size = AzIconSize.xLarge)
            Column(verticalArrangement = Arrangement.spacedBy(AzSpacing.xxSmall)) {
                AzText(title, style = AzucarilloTheme.typography.title)
                AzText(text, style = AzucarilloTheme.typography.bodySmall, color = AzucarilloTheme.colors.textSecondary)
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun WelcomeScreenPreview() {
    AzPreviewScreen {
        WelcomeScreen(onChild = {}, onParent = {})
    }
}

private val MascotSize = 120.dp
