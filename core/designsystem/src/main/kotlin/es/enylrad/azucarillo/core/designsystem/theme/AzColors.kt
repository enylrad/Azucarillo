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
    /** How bright the background's blobs are: more on the light theme, where they would wash out. */
    val backgroundGlowAlpha: Float,
    /** Fill of cards: translucent so the background glow shows through. */
    val glass: Color,
    /** Fill of controls on cards (text fields, segmented tracks, chips). */
    val glassStrong: Color,
    /** Thin luminous edge of card surfaces. */
    val glassBorder: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    /** Text and icons drawn on an accent's [AccentColors.fill]. White in both themes: the fills are deep enough. */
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
    /**
     * How strong a glowing card's halo is. It also shows through the glass, so the dark theme keeps it low for the
     * text on the card to stand out.
     */
    val cardGlowAlpha: Float,
    /** A template's tint: a little stronger on the dark theme, where the same tint looks dimmer. */
    val templateAlpha: Float,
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
    backgroundGlowAlpha = 0.32f,
    glass = AzPalette.White.copy(alpha = 0.10f),
    glassStrong = AzPalette.White.copy(alpha = 0.15f),
    glassBorder = AzPalette.White.copy(alpha = 0.20f),
    textPrimary = AzPalette.White,
    textSecondary = AzPalette.Night200,
    textMuted = AzPalette.Night300,
    onAccent = AzPalette.White,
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
    cardGlowAlpha = 0.25f,
    templateAlpha = 0.22f,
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
    backgroundGlowAlpha = 0.45f,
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
    cardGlowAlpha = 0.45f,
    templateAlpha = 0.18f,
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
 * One accent resolved for the current theme: [main] for text, icons and edges over the background, [fill]
 * and [fillEnd] for what is filled with the accent and written on in [AzColors.onAccent], [glow] for halos and
 * [label] for the text of a button without a fill.
 * The dark theme needs them apart: text has to be light to be read, and fills deep to be written on.
 */
@Immutable
data class AccentColors(
    val main: Color,
    val fill: Color,
    val fillEnd: Color,
    val glow: Color,
    val label: Color,
) {
    /** The accent's fill, from [fill] on the left to [fillEnd] on the right, as on primary buttons. */
    val gradient: Brush get() = Brush.horizontalGradient(listOf(fill, fillEnd))
}

internal fun AzAccent.colors(dark: Boolean): AccentColors = if (dark) darkColors() else lightColors()

private fun AzAccent.darkColors(): AccentColors = with(AzPalette) {
    when (this@darkColors) {
        AzAccent.Brand -> darkAccent(main = Violet300, fill = Violet600, fillEnd = Violet700, glow = Violet500)
        AzAccent.Abdomen -> darkAccent(main = Orange200, fill = Orange700, fillEnd = Orange800, glow = Orange500)
        AzAccent.Arms -> darkAccent(main = Sky300, fill = Sky700, fillEnd = Sky800, glow = Sky500)
        AzAccent.Legs -> darkAccent(main = Green300, fill = Green700, fillEnd = Green800, glow = Green500)
        AzAccent.Fingers -> darkAccent(main = Blood200, fill = Blood500, fillEnd = Blood600, glow = Blood500)
        AzAccent.Gold -> darkAccent(main = Gold300, fill = Gold700, fillEnd = Gold800, glow = Gold500)
        AzAccent.Danger -> darkAccent(main = Red300, fill = Red600, fillEnd = Red700, glow = Red500)
    }
}

private fun AzAccent.lightColors(): AccentColors = with(AzPalette) {
    when (this@lightColors) {
        AzAccent.Brand -> lightAccent(Violet600, Violet400)
        AzAccent.Abdomen -> lightAccent(Orange600, Orange300)
        AzAccent.Arms -> lightAccent(Sky600, Sky400)
        AzAccent.Legs -> lightAccent(Green600, Green400)
        AzAccent.Fingers -> lightAccent(Blood600, Blood500)
        AzAccent.Gold -> lightAccent(Gold600, Gold400)
        AzAccent.Danger -> lightAccent(Red600, Red400)
    }
}

/** On the dark theme labels are white and the accent stays on the icon and the edge: as text it is hard to read. */
private fun darkAccent(main: Color, fill: Color, fillEnd: Color, glow: Color) =
    AccentColors(main = main, fill = fill, fillEnd = fillEnd, glow = glow, label = AzPalette.White)

/** On the light theme one deep color does for both text and fills, and fills end in their halo's color. */
private fun lightAccent(main: Color, glow: Color) =
    AccentColors(main = main, fill = main, fillEnd = glow, glow = glow, label = main)

/** Resolves any accent for the current theme, for drawings that show several zones at once. */
fun accentColors(accent: AzAccent, dark: Boolean): AccentColors = accent.colors(dark)
