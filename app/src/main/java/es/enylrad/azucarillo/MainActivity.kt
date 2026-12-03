package es.enylrad.azucarillo

import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import dagger.hilt.android.AndroidEntryPoint
import es.enylrad.azucarillo.core.designsystem.component.AzBackground
import es.enylrad.azucarillo.core.designsystem.theme.AzucarilloTheme
import es.enylrad.azucarillo.core.preferences.data.UserPreferences
import es.enylrad.azucarillo.core.preferences.model.ThemeMode
import es.enylrad.azucarillo.core.update.AppUpdates
import es.enylrad.azucarillo.feature.pairing.gate.PairingGate
import es.enylrad.azucarillo.feature.update.dialog.UpdateDialogHost
import es.enylrad.azucarillo.navigation.AzucarilloNavHost
import javax.inject.Inject
import kotlinx.coroutines.launch

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var appUpdates: AppUpdates

    @Inject
    lateinit var userPreferences: UserPreferences

    /** The saved theme; null until DataStore answers, a few ms after launch. */
    private var themeMode: ThemeMode? by mutableStateOf(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        // Before super.onCreate: it swaps the launch theme for the app's one.
        val splash = installSplashScreen()
        super.onCreate(savedInstanceState)
        // The splash stays until the saved theme is known, so a theme forced in Settings never
        // flashes the system one first.
        splash.setKeepOnScreenCondition { themeMode == null }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                userPreferences.themeMode.collect { themeMode = it }
            }
        }
        enableEdgeToEdge()
        setContent {
            // Never null once the splash is gone; the check only satisfies the type.
            val mode = themeMode ?: return@setContent
            val dark = mode.isDark()
            SystemBarsFor(dark)
            AzucarilloTheme(darkTheme = dark) {
                // One background for every screen: transitions slide content over it.
                AzBackground {
                    // Welcome and pairing first; then the app itself.
                    PairingGate { AzucarilloNavHost() }
                }
                UpdateDialogHost()
            }
        }
    }

    override fun onStart() {
        super.onStart()
        // Throttled and silent without a token, so it is cheap to call on every start.
        appUpdates.check(manual = false)
    }

    /**
     * Transparent bars whose icons follow the app's theme rather than the system's, and a window
     * color to match: the night resource only follows the system, not a theme forced in Settings.
     */
    @Composable
    private fun SystemBarsFor(dark: Boolean) {
        DisposableEffect(dark) {
            val style = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark }
            enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
            window.setBackgroundDrawable(ColorDrawable(if (dark) WINDOW_DARK else WINDOW_LIGHT))
            onDispose {}
        }
    }

    private companion object {
        // Match res/values*/themes.xml.
        const val WINDOW_DARK = 0xFF1C1446.toInt()
        const val WINDOW_LIGHT = 0xFFFFF4E6.toInt()
    }
}

@Composable
private fun ThemeMode.isDark(): Boolean = when (this) {
    ThemeMode.System -> isSystemInDarkTheme()
    ThemeMode.Light -> false
    ThemeMode.Dark -> true
}
