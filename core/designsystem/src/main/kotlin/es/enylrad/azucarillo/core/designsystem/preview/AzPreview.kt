package es.enylrad.azucarillo.core.designsystem.preview

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import es.enylrad.azucarillo.core.designsystem.component.AzBackground
import es.enylrad.azucarillo.core.designsystem.theme.AzSpacing
import es.enylrad.azucarillo.core.designsystem.theme.AzucarilloTheme
import es.enylrad.azucarillo.core.designsystem.theme.LocalContentColor

/**
 * A whole screen in a preview: the theme, and the background `MainActivity` draws behind every
 * screen, since screens are transparent. Light or dark follows the preview's ui mode, as
 * `@PreviewLightDark` sets it.
 */
@Composable
fun AzPreviewScreen(content: @Composable () -> Unit) {
    AzucarilloTheme {
        AzBackground { content() }
    }
}

/**
 * Components in a preview, stacked with room around them on the app's background color. Unlike
 * [AzPreviewScreen] it takes only the space its content needs.
 */
@Composable
fun AzPreviewColumn(content: @Composable ColumnScope.() -> Unit) {
    AzucarilloTheme {
        val colors = AzucarilloTheme.colors
        CompositionLocalProvider(LocalContentColor provides colors.textPrimary) {
            Column(
                modifier = Modifier
                    .background(colors.backgroundBottom)
                    .padding(AzSpacing.large),
                verticalArrangement = Arrangement.spacedBy(AzSpacing.medium),
                content = content,
            )
        }
    }
}
