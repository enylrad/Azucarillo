package es.enylrad.azucarillo.core.designsystem.theme

import androidx.compose.ui.unit.dp

/** Border widths shared by every component, so edges read the same on cards, fields and chips. */
object AzStroke {
    /** The usual glass edge. */
    val thin = 1.dp

    /** A focused or invalid text field. */
    val focused = 1.5.dp

    /** A selected chip or tile. */
    val thick = 2.dp
}
