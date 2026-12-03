package es.enylrad.azucarillo.core.ui.flow

import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.WhileSubscribed
import kotlin.time.Duration.Companion.seconds

/**
 * How screen state flows are shared: kept alive for a few seconds after the screen stops
 * collecting, so a rotation or a quick trip to another app doesn't restart the upstream work.
 */
val WhileUiSubscribed: SharingStarted = SharingStarted.WhileSubscribed(5.seconds)
