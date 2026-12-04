package es.enylrad.azucarillo.core.designsystem.semantics

import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics

/** Describes a drawing to screen readers; with a null [description] it stays decorative. */
fun Modifier.contentDescription(description: String?): Modifier =
    if (description == null) this else semantics { contentDescription = description }
