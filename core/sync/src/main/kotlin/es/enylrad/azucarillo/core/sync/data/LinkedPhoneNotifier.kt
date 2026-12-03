package es.enylrad.azucarillo.core.sync.data

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.getSystemService
import dagger.hilt.android.qualifiers.ApplicationContext
import es.enylrad.azucarillo.core.sync.R
import javax.inject.Inject
import javax.inject.Singleton
import es.enylrad.azucarillo.core.designsystem.R as DesignR

/**
 * Tells a parent that another phone has linked with the child's, so that a phone nobody expected
 * (someone who saw the QR) doesn't go unnoticed.
 */
@Singleton
class LinkedPhoneNotifier @Inject constructor(@ApplicationContext private val context: Context) {

    fun newPhone(phone: LinkedPhone) {
        val manager = NotificationManagerCompat.from(context)
        if (!manager.areNotificationsEnabled()) return
        ensureChannel()
        val title = phone.name?.let { context.getString(R.string.linked_new_title, it) }
            ?: context.getString(R.string.linked_new_title_unnamed)
        val text = context.getString(R.string.linked_new_text)
        val open = context.packageManager.getLaunchIntentForPackage(context.packageName)
            ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(DesignR.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(open?.let { PendingIntent.getActivity(context, 0, it, PendingIntent.FLAG_IMMUTABLE) })
            .setAutoCancel(true)
            .build()
        // Checked above: the permission may still be revoked between the check and here.
        try {
            manager.notify(NOTIFICATION_ID_BASE + (phone.id.hashCode() and 0xFFF), notification)
        } catch (_: SecurityException) {
        }
    }

    private fun ensureChannel() {
        val manager = context.getSystemService<NotificationManager>() ?: return
        val name = context.getString(R.string.linked_channel)
        val channel = NotificationChannel(CHANNEL_ID, name, NotificationManager.IMPORTANCE_HIGH)
            .apply { description = context.getString(R.string.linked_channel_description) }
        manager.createNotificationChannel(channel)
    }

    private companion object {
        const val CHANNEL_ID = "linked_phones"
        const val NOTIFICATION_ID_BASE = 1000
    }
}
