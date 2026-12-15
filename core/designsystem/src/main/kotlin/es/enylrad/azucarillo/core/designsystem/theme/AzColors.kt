package es.enylrad.azucarillo.core.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/** Base palette of a theme. Accents live in [AzAccent], since they follow the chosen body zone. */
@Immutable
data class AzColors(
    val isDark: Boolean,
    /** Two ends of the screen background gradient. */
    val backgroundTop: Color,
    val backgroundBottom: Color,
    /** The brand-tinted light blob drifting over the background, next to the accent ones. */
    val backgroundGlow: Color,
    /** Fill of cards: translucent so the background glow shows through. */
    val glass: Color,
    /** Fill of controls on cards (text fields, segmented tracks, chips). */
    val glassStrong: Color,
    /** Thin luminous edge of card surfaces. */
    val glassBorder: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    /** Text and icons drawn on an accent-filled surface; [AccentColors.onFill] when the accent is at hand. */
    val onAccent: Color,
    val scrim: Color,
    /** Skin tone of the body drawings, and the line around them. */
    val body: Color,
    val bodyOutline: Color,
    /** The sugar-cube mascot. */
    val mascot: Color,
    val mascotShade: Color,
    /** The mascot's eyes and mouth. Its body is white in both themes, so this ink is too. */
    val mascotInk: Color,
    /** The glint in the mascot's eyes. */
    val mascotShine: Color,
    /** The mascot's shadow on the floor. */
    val mascotShadow: Color,
    /** A plain card's soft shadow, darker on the dark theme where it has to show at all. */
    val cardShadow: Color,
    /** Light catching the top of a card's glass. */
    val cardSheen: Color,
    /** The halo that sets the highlighted point apart from its zone on the body. */
    val siteHalo: Color,
    /** The faint light rim around every point of a template. */
    val siteRim: Color,
    /** The glint on the blood drop button. */
    val dropShine: Color,
    /** A QR code's light and dark modules: black on white in both themes, so any camera reads it. */
    val qrLight: Color,
    val qrDark: Color,
)

internal val DarkColors = AzColors(
    isDark = true,
    backgroundTop = AzPalette.Night850,
    backgroundBottom = AzPalette.Night950,
    backgroundGlow = AzPalette.Violet700,
    glass = AzPalette.White.copy(alpha = 0.10f),
    glassStrong = AzPalette.White.copy(alpha = 0.15f),
    glassBorder = AzPalette.White.copy(alpha = 0.20f),
    textPrimary = AzPalette.White,
    textSecondary = AzPalette.Night200,
    textMuted = AzPalette.Night400,
    onAccent = AzPalette.Night900,
    scrim = AzPalette.Black.copy(alpha = 0.70f),
    body = AzPalette.Night700,
    bodyOutline = AzPalette.Night500,
    mascot = AzPalette.White,
    mascotShade = AzPalette.Night100,
    mascotInk = AzPalette.Plum900,
    mascotShine = AzPalette.White,
    mascotShadow = AzPalette.Black.copy(alpha = 0.35f),
    cardShadow = AzPalette.Black.copy(alpha = 0.3f),
    cardSheen = AzPalette.White.copy(alpha = 0.05f),
    siteHalo = AzPalette.White,
    siteRim = AzPalette.White.copy(alpha = 0.35f),
    dropShine = AzPalette.White.copy(alpha = 0.6f),
    qrLight = AzPalette.White,
    qrDark = AzPalette.Black,
)

internal val LightColors = AzColors(
    isDark = false,
    backgroundTop = AzPalette.Cream,
    backgroundBottom = AzPalette.Blush,
    backgroundGlow = AzPalette.Peach,
    glass = AzPalette.White.copy(alpha = 0.70f),
    glassStrong = AzPalette.White.copy(alpha = 0.90f),
    glassBorder = AzPalette.White.copy(alpha = 0.50f),
    textPrimary = AzPalette.Plum900,
    textSecondary = AzPalette.Plum600,
    textMuted = AzPalette.Plum400,
    onAccent = AzPalette.White,
    scrim = AzPalette.Plum900.copy(alpha = 0.40f),
    body = AzPalette.Skin,
    bodyOutline = AzPalette.SkinShade,
    mascot = AzPalette.White,
    mascotShade = AzPalette.Night50,
    mascotInk = AzPalette.Plum900,
    mascotShine = AzPalette.White,
    mascotShadow = AzPalette.Black.copy(alpha = 0.12f),
    cardShadow = AzPalette.Black.copy(alpha = 0.06f),
    cardSheen = AzPalette.White.copy(alpha = 0.25f),
    siteHalo = AzPalette.White,
    siteRim = AzPalette.White.copy(alpha = 0.35f),
    dropShine = AzPalette.White.copy(alpha = 0.6f),
    qrLight = AzPalette.White,
    qrDark = AzPalette.Black,
)

/**
 * Meaning-based accents: the brand color, one per body zone (so the whole screen tints with the
 * zone the kid picks), blood red for the fingers' blood sugar checks, gold for rewards and red for
 * destructive actions.
 */
enum class AzAccent { Brand, Abdomen, Arms, Legs, Fingers, Gold, Danger }

/**
 * One accent resolved for the current theme: [main] for fills and text, [glow] for halos and [onFill] for
 * what is written on the fill.
 */
@Immutable
data class AccentColors(val main: Color, val glow: Color, val onFill: Color) {
    /** The accent's fill, from [main] on the left to [glow] on the right, as on primary buttons. */
    val gradient: Brush get() = Brush.horizontalGradient(listOf(main, glow))
}

internal fun AzAccent.colors(dark: Boolean): AccentColors {
    val (main, glow) = with(AzPalette) {
        when (this@colors) {
            AzAccent.Brand -> if (dark) Violet300 to Violet500 else Violet600 to Violet400
            AzAccent.Abdomen -> if (dark) Orange400 to Orange500 else Orange600 to Orange300
            AzAccent.Arms -> if (dark) Sky300 to Sky500 else Sky600 to Sky400
            AzAccent.Legs -> if (dark) Green300 to Green500 else Green600 to Green400
            AzAccent.Fingers -> if (dark) Blood400 to Blood500 else Blood600 to Blood500
            AzAccent.Gold -> if (dark) Gold300 to Gold500 else Gold600 to Gold400
            AzAccent.Danger -> if (dark) Red400 to Red500 else Red600 to Red400
        }
    }
    // Blood red is deep enough for white in both themes; the dark theme's other accents need dark ink.
    val onFill = if (this == AzAccent.Fingers) AzPalette.White else (if (dark) DarkColors else LightColors).onAccent
    return AccentColors(main, glow, onFill)
}

/** Resolves any accent for the current theme, for drawings that show several zones at once. */
fun accentColors(accent: AzAccent, dark: Boolean): AccentColors = accent.colors(dark)
