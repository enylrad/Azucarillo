package es.enylrad.azucarillo.core.designsystem.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/** Corner radii shared by every component. */
@Immutable
data class AzShapes(
    val card: RoundedCornerShape = RoundedCornerShape(32.dp),
    val control: RoundedCornerShape = RoundedCornerShape(22.dp),
    val pill: RoundedCornerShape = RoundedCornerShape(percent = 50),
)

private val LocalAzColors = staticCompositionLocalOf { DarkColors }
private val LocalAzTypography = staticCompositionLocalOf { DefaultTypography }
private val LocalAzShapes = staticCompositionLocalOf { AzShapes() }
private val LocalAppAccent = staticCompositionLocalOf<MutableState<AzAccent>?> { null }

// Not static: the accent animates, and only readers should recompose on each frame.
private val LocalAccent = compositionLocalOf { AzAccent.Brand.colors(dark = true) }

/** Default color for [es.enylrad.azucarillo.core.designsystem.component.AzText] and icons. */
val LocalContentColor = staticCompositionLocalOf { Color.Unspecified }

/** Accessors for the current theme, as `AzucarilloTheme.colors.textPrimary`. */
object AzucarilloTheme {
    val colors: AzColors
        @Composable @ReadOnlyComposable
        get() = LocalAzColors.current
    val typography: AzTypography
        @Composable @ReadOnlyComposable
        get() = LocalAzTypography.current
    val shapes: AzShapes
        @Composable @ReadOnlyComposable
        get() = LocalAzShapes.current

    /** The accent in effect here, already animated by [ProvideAccent]. */
    val accent: AccentColors
        @Composable @ReadOnlyComposable
        get() = LocalAccent.current

    /** Danger colors for the current theme, for destructive actions inside any accent. */
    val danger: AccentColors
        @Composable @ReadOnlyComposable
        get() = AzAccent.Danger.colors(LocalAzColors.current.isDark)
}

@Composable
fun AzucarilloTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    val colors = if (darkTheme) DarkColors else LightColors
    val appAccent = remember { mutableStateOf(AzAccent.Brand) }
    CompositionLocalProvider(
        LocalAzColors provides colors,
        LocalAzTypography provides DefaultTypography,
        LocalAzShapes provides AzShapes(),
        LocalContentColor provides colors.textPrimary,
        LocalAppAccent provides appAccent,
    ) {
        ProvideAccent(appAccent.value, content)
    }
}

/**
 * Sets the app-wide accent from a screen: the shared background and every screen take it, and it
 * stays when navigating until another screen sets one. Use [ProvideAccent] for a local override,
 * such as a danger dialog.
 */
@Composable
fun AppAccent(accent: AzAccent) {
    val appAccent = LocalAppAccent.current
    SideEffect { appAccent?.value = accent }
}

/**
 * Sets the accent for [content], cross-fading from the previous one so a change (another body
 * zone, say) recolors glows, buttons and the background smoothly.
 */
@Composable
fun ProvideAccent(accent: AzAccent, content: @Composable () -> Unit) {
    val target = accent.colors(LocalAzColors.current.isDark)
    val main by animateColorAsState(target.main, tween(ACCENT_FADE_MILLIS), label = "accentMain")
    val glow by animateColorAsState(target.glow, tween(ACCENT_FADE_MILLIS), label = "accentGlow")
    val fill by animateColorAsState(target.fill, tween(ACCENT_FADE_MILLIS), label = "accentFill")
    val fillEnd by animateColorAsState(target.fillEnd, tween(ACCENT_FADE_MILLIS), label = "accentFillEnd")
    val label by animateColorAsState(target.label, tween(ACCENT_FADE_MILLIS), label = "accentLabel")
    val accentColors = AccentColors(main, fill, fillEnd, glow, label)
    CompositionLocalProvider(LocalAccent provides accentColors, content = content)
}

private const val ACCENT_FADE_MILLIS = 700
