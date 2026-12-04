package es.enylrad.azucarillo.core.designsystem.notification

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.annotation.StringRes
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.getSystemService
import es.enylrad.azucarillo.core.designsystem.R

/** One of the app's notification channels: its id and the strings that name it in the system settings. */
class AzNotificationChannel(val id: String, @param:StringRes val nameRes: Int, @param:StringRes val descriptionRes: Int)

/**
 * Shows a high-priority notification with the app's icon that opens the app when tapped, creating
 * its [channel] first. Does nothing while notifications aren't allowed.
 */
fun Context.showAzNotification(channel: AzNotificationChannel, id: Int, title: String, text: String, category: String) {
    val manager = NotificationManagerCompat.from(this)
    if (!manager.areNotificationsEnabled()) return
    ensureChannel(channel)
    val open = packageManager.getLaunchIntentForPackage(packageName)
        ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
    val content = open?.let { PendingIntent.getActivity(this, 0, it, PendingIntent.FLAG_IMMUTABLE) }
    val notification = NotificationCompat.Builder(this, channel.id)
        .setSmallIcon(R.drawable.ic_notification)
        .setContentTitle(title)
        .setContentText(text)
        .setStyle(NotificationCompat.BigTextStyle().bigText(text))
        .setCategory(category)
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .setContentIntent(content)
        .setAutoCancel(true)
        .build()
    // Checked above: the permission may still be revoked between the check and here.
    try {
        manager.notify(id, notification)
    } catch (_: SecurityException) {
    }
}

private fun Context.ensureChannel(channel: AzNotificationChannel) {
    val manager = getSystemService<NotificationManager>() ?: return
    val created = NotificationChannel(channel.id, getString(channel.nameRes), NotificationManager.IMPORTANCE_HIGH)
        .apply { description = getString(channel.descriptionRes) }
    manager.createNotificationChannel(created)
}
