package es.enylrad.azucarillo.core.designsystem.theme

import androidx.compose.ui.unit.dp

/**
 * Icon sizes, from the smallest hint beside a text to the big icon of a choice. Screens and
 * components size their icons from here instead of writing `dp` values.
 */
object AzIconSize {
    /** Beside a line of small text, such as an edit or lock hint. */
    val xxSmall = 18.dp
    val xSmall = 20.dp
    val small = 22.dp

    /** The usual icon, and [AzIcon][es.enylrad.azucarillo.core.designsystem.component.AzIcon]'s default. */
    val medium = 24.dp
    val large = 28.dp

    /** The one big icon of a card offering a choice. */
    val xLarge = 40.dp
}
