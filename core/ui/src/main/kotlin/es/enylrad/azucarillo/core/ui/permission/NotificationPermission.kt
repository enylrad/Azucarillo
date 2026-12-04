package es.enylrad.azucarillo.core.ui.permission

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.ChecksSdkIntAtLeast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat

/** Asks for the notification permission where Android needs it, then says whether notifications may be shown. */
fun interface NotificationPermission {
    fun request(onResult: (granted: Boolean) -> Unit)
}

/**
 * The system prompt for notifications (Android 13+). [NotificationPermission.request] asks only
 * while the permission is missing; otherwise, and on older versions, it answers true at once.
 */
@Composable
fun rememberNotificationPermission(): NotificationPermission {
    val context = LocalContext.current
    val pending = remember { mutableStateOf<((Boolean) -> Unit)?>(null) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        pending.value?.invoke(granted)
        pending.value = null
    }
    return remember(context, launcher) {
        NotificationPermission { onResult ->
            if (context.needsNotificationPermission()) {
                pending.value = onResult
                launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                onResult(true)
            }
        }
    }
}

/** True only on Android 13+, which is what lets [Manifest.permission.POST_NOTIFICATIONS] be asked for. */
@ChecksSdkIntAtLeast(api = Build.VERSION_CODES.TIRAMISU)
private fun Context.needsNotificationPermission(): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return false
    val state = ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
    return state != PackageManager.PERMISSION_GRANTED
}
