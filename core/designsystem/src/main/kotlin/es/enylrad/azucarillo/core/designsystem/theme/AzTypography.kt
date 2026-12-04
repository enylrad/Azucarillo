package es.enylrad.azucarillo.core.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

/** Type scale: chunky, heavy headings for a game-like feel; big, easy-to-read body text. */
@Immutable
data class AzTypography(
    val display: TextStyle,
    val headline: TextStyle,
    val title: TextStyle,
    val body: TextStyle,
    val bodySmall: TextStyle,
    val label: TextStyle,
    val caption: TextStyle,
    /** Tabular numbers, so animated values don't jitter sideways. */
    val numeric: TextStyle,
)

private val base = TextStyle(fontFamily = FontFamily.Default)

internal val DefaultTypography = AzTypography(
    display = base.copy(
        fontSize = 44.sp,
        lineHeight = 48.sp,
        fontWeight = FontWeight.Black,
        letterSpacing = (-0.02).em,
    ),
    headline = base.copy(
        fontSize = 30.sp,
        lineHeight = 36.sp,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = (-0.01).em,
    ),
    title = base.copy(
        fontSize = 20.sp,
        lineHeight = 26.sp,
        fontWeight = FontWeight.Bold,
    ),
    body = base.copy(
        fontSize = 17.sp,
        lineHeight = 24.sp,
        fontWeight = FontWeight.Medium,
    ),
    bodySmall = base.copy(
        fontSize = 15.sp,
        lineHeight = 21.sp,
        fontWeight = FontWeight.Medium,
    ),
    label = base.copy(
        fontSize = 17.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = 0.01.em,
    ),
    caption = base.copy(
        fontSize = 13.sp,
        lineHeight = 17.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.06.em,
    ),
    numeric = base.copy(
        fontSize = 17.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.ExtraBold,
        fontFeatureSettings = TABULAR_FIGURES,
    ),
)

/** OpenType's tabular figures: every digit as wide, so counters don't jiggle as they change. */
private const val TABULAR_FIGURES = "tnum"
