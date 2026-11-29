package es.enylrad.azucarillo.core.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/** Base palette of a theme. Accents live in [AzAccent], since they follow the chosen body zone. */
@Immutable
data class AzColors(
    val isDark: Boolean,
    /** Two ends of the screen background gradient. */
    val backgroundTop: Color,
    val backgroundBottom: Color,
    /** Fill of cards: translucent so the background glow shows through. */
    val glass: Color,
    /** Fill of controls on cards (text fields, segmented tracks, chips). */
    val glassStrong: Color,
    /** Thin luminous edge of card surfaces. */
    val glassBorder: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    /** Text and icons drawn on an accent-filled surface. */
    val onAccent: Color,
    val scrim: Color,
    /** Skin tone of the body drawings, and the line around them. */
    val body: Color,
    val bodyOutline: Color,
    /** The sugar-cube mascot. */
    val mascot: Color,
    val mascotShade: Color,
)

internal val DarkColors = AzColors(
    isDark = true,
    backgroundTop = Color(0xFF1C1446),
    backgroundBottom = Color(0xFF0B0820),
    glass = Color(0x1AFFFFFF),
    glassStrong = Color(0x26FFFFFF),
    glassBorder = Color(0x33FFFFFF),
    textPrimary = Color(0xFFFFFFFF),
    textSecondary = Color(0xFFC9C2EE),
    textMuted = Color(0xFF8A82B8),
    onAccent = Color(0xFF140E33),
    scrim = Color(0xB3000000),
    body = Color(0xFF3A2F72),
    bodyOutline = Color(0xFF6E62B8),
    mascot = Color(0xFFFFFFFF),
    mascotShade = Color(0xFFD9D3FF),
)

internal val LightColors = AzColors(
    isDark = false,
    backgroundTop = Color(0xFFFFF4E6),
    backgroundBottom = Color(0xFFFFE0F0),
    glass = Color(0xB3FFFFFF),
    glassStrong = Color(0xE6FFFFFF),
    glassBorder = Color(0x80FFFFFF),
    textPrimary = Color(0xFF2A1A55),
    textSecondary = Color(0xFF5E4E8C),
    textMuted = Color(0xFF9A8EBF),
    onAccent = Color(0xFFFFFFFF),
    scrim = Color(0x662A1A55),
    body = Color(0xFFFFE3CC),
    bodyOutline = Color(0xFFE2B48F),
    mascot = Color(0xFFFFFFFF),
    mascotShade = Color(0xFFEDE6FF),
)

/**
 * Meaning-based accents: the brand color, one per body zone (so the whole screen tints with the
 * zone the kid picks), gold for rewards and red for destructive actions.
 */
enum class AzAccent { Brand, Abdomen, Arms, Legs, Gold, Danger }

/** One accent resolved for the current theme: [main] for fills and text, [glow] for halos. */
@Immutable
data class AccentColors(val main: Color, val glow: Color)

internal fun AzAccent.colors(dark: Boolean): AccentColors = when (this) {
    AzAccent.Brand -> if (dark) AccentColors(Color(0xFFB28CFF), Color(0xFF8A5CFF)) else AccentColors(Color(0xFF7B4DFF), Color(0xFFA77DFF))
    AzAccent.Abdomen -> if (dark) AccentColors(Color(0xFFFF6FB0), Color(0xFFFF3D94)) else AccentColors(Color(0xFFF0358A), Color(0xFFFF7DB8))
    AzAccent.Arms -> if (dark) AccentColors(Color(0xFF5CD2FF), Color(0xFF1FB2FF)) else AccentColors(Color(0xFF0B97E0), Color(0xFF5CCBFF))
    AzAccent.Legs -> if (dark) AccentColors(Color(0xFF8CF06A), Color(0xFF4FD834)) else AccentColors(Color(0xFF2FA81E), Color(0xFF7FE05E))
    AzAccent.Gold -> if (dark) AccentColors(Color(0xFFFFD45C), Color(0xFFFFB31F)) else AccentColors(Color(0xFFE59A00), Color(0xFFFFC94A))
    AzAccent.Danger -> if (dark) AccentColors(Color(0xFFFF6B86), Color(0xFFFF3D63)) else AccentColors(Color(0xFFD8264B), Color(0xFFFF6B86))
}

/** Resolves any accent for the current theme, for drawings that show several zones at once. */
fun accentColors(accent: AzAccent, dark: Boolean): AccentColors = accent.colors(dark)
