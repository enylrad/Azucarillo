package es.enylrad.azucarillo.core.designsystem.motion

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith

/** How an `AnimatedContent` swaps one content for another: a plain cross-fade, the same on every screen. */
fun azCrossfade(): ContentTransform = fadeIn() togetherWith fadeOut()
