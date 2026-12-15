package es.enylrad.azucarillo.core.designsystem.component

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Vaccines
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.Dp
import es.enylrad.azucarillo.core.designsystem.preview.AzPreviewColumn
import es.enylrad.azucarillo.core.designsystem.theme.AzIconSize
import es.enylrad.azucarillo.core.designsystem.theme.AzucarilloTheme
import es.enylrad.azucarillo.core.designsystem.theme.LocalContentColor

/** Text in the app's type scale; color defaults to the surrounding content color. */
@Composable
fun AzText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = AzucarilloTheme.typography.body,
    color: Color = Color.Unspecified,
    textAlign: TextAlign? = null,
    maxLines: Int = Int.MAX_VALUE,
    autoSize: TextAutoSize? = null,
) {
    val resolved = color.takeOrElse { style.color.takeOrElse { LocalContentColor.current } }
    BasicText(
        text = text,
        modifier = modifier,
        style = style.copy(color = resolved, textAlign = textAlign ?: style.textAlign),
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        autoSize = autoSize,
    )
}

/** A vector icon tinted with the content color unless told otherwise. */
@Composable
fun AzIcon(
    imageVector: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = Color.Unspecified,
    size: Dp = AzIconSize.medium,
) {
    Image(
        imageVector = imageVector,
        contentDescription = contentDescription,
        modifier = modifier.size(size),
        colorFilter = ColorFilter.tint(tint.takeOrElse { LocalContentColor.current }),
    )
}

@PreviewLightDark
@Composable
private fun AzTextPreview() {
    val typography = AzucarilloTheme.typography
    AzPreviewColumn {
        AzText("Headline", style = typography.headline)
        AzText("Title", style = typography.title)
        AzText("Body")
        AzText("Small body, secondary", style = typography.bodySmall, color = AzucarilloTheme.colors.textSecondary)
        AzIcon(Icons.Rounded.Vaccines, contentDescription = null, tint = AzucarilloTheme.accent.main)
    }
}
