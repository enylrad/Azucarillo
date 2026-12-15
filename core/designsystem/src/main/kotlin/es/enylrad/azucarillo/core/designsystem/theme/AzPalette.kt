package es.enylrad.azucarillo.core.designsystem.theme

import androidx.compose.ui.graphics.Color

/**
 * Every raw color of the app, named once. Nothing outside the theme uses these directly: screens
 * and components read the roles in [AzColors] and [AccentColors], which pick from here, so a color
 * changes in one place and a role can move to another color without touching its users.
 *
 * Families run from light (low number) to dark (high number).
 */
internal object AzPalette {
    // Pure white and black: glass, highlights, shadows and the QR code.
    val White = Color.White
    val Black = Color.Black

    // Night: the dark theme's violet neutrals.
    val Night50 = Color(0xFFEDE6FF)
    val Night100 = Color(0xFFD9D3FF)
    val Night200 = Color(0xFFC9C2EE)
    val Night400 = Color(0xFF8A82B8)
    val Night500 = Color(0xFF6E62B8)
    val Night700 = Color(0xFF3A2F72)
    val Night850 = Color(0xFF1C1446)
    val Night900 = Color(0xFF140E33)
    val Night950 = Color(0xFF0B0820)

    // Plum: the light theme's ink.
    val Plum400 = Color(0xFF9A8EBF)
    val Plum600 = Color(0xFF5E4E8C)
    val Plum900 = Color(0xFF2A1A55)

    // Warm: the light theme's background and the body drawings' skin.
    val Cream = Color(0xFFFFF4E6)
    val Blush = Color(0xFFFFE0F0)
    val Peach = Color(0xFFFFC2A8)
    val Skin = Color(0xFFFFE3CC)
    val SkinShade = Color(0xFFE2B48F)

    // Violet: the brand.
    val Violet300 = Color(0xFFB28CFF)
    val Violet400 = Color(0xFFA77DFF)
    val Violet500 = Color(0xFF8A5CFF)
    val Violet600 = Color(0xFF7B4DFF)
    val Violet700 = Color(0xFF5B3DD6)

    // Orange: the tummy. Halfway between Blood and Gold, so it reads as neither.
    val Orange300 = Color(0xFFFF9A5C)
    val Orange400 = Color(0xFFFF9142)
    val Orange500 = Color(0xFFFF6F1F)
    val Orange600 = Color(0xFFE85D04)

    // Sky: the arms.
    val Sky300 = Color(0xFF5CD2FF)
    val Sky400 = Color(0xFF5CCBFF)
    val Sky500 = Color(0xFF1FB2FF)
    val Sky600 = Color(0xFF0B97E0)

    // Green: the legs.
    val Green300 = Color(0xFF8CF06A)
    val Green400 = Color(0xFF7FE05E)
    val Green500 = Color(0xFF4FD834)
    val Green600 = Color(0xFF2FA81E)

    // Gold: achievements.
    val Gold300 = Color(0xFFFFD45C)
    val Gold400 = Color(0xFFFFC94A)
    val Gold500 = Color(0xFFFFB31F)
    val Gold600 = Color(0xFFE59A00)

    // Red: destructive actions.
    val Red400 = Color(0xFFFF6B86)
    val Red500 = Color(0xFFFF3D63)
    val Red600 = Color(0xFFD8264B)

    // Blood: the fingers' blood sugar checks. Deeper and warmer than Red.
    val Blood400 = Color(0xFFFF4B3E)
    val Blood500 = Color(0xFFD92B2B)
    val Blood600 = Color(0xFFB3121D)
}
