package es.enylrad.azucarillo.core.designsystem.theme

import androidx.compose.ui.unit.dp

/**
 * Gaps and padding, on a 2 dp grid from tightest to roomiest. Screens and components take their
 * spacing from here instead of writing `dp` values, so the rhythm stays the same everywhere.
 */
object AzSpacing {
    /** Between stacked lines of text, like a title and its subtitle. */
    val hairline = 2.dp
    val xxSmall = 4.dp
    val xSmall = 6.dp
    val small = 8.dp
    val smallPlus = 10.dp
    val medium = 12.dp
    val mediumPlus = 14.dp

    /** The usual gap between the cards and sections of a screen. */
    val large = 16.dp
    val largePlus = 18.dp

    /** A screen's side margin and a card's inner padding. */
    val xLarge = 20.dp
    val xxLarge = 24.dp
}
