package es.enylrad.azucarillo.core.sync.data

import android.content.Context
import androidx.core.app.NotificationCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import es.enylrad.azucarillo.core.designsystem.notification.AzNotificationChannel
import es.enylrad.azucarillo.core.designsystem.notification.showAzNotification
import es.enylrad.azucarillo.core.sync.R
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Tells a parent that another phone has linked with the child's, so that a phone nobody expected
 * (someone who saw the QR) doesn't go unnoticed.
 */
@Singleton
class LinkedPhoneNotifier @Inject constructor(@ApplicationContext private val context: Context) {

    fun newPhone(phone: LinkedPhone) {
        val title = phone.name?.let { context.getString(R.string.linked_new_title, it) }
            ?: context.getString(R.string.linked_new_title_unnamed)
        context.showAzNotification(
            channel = CHANNEL,
            id = NOTIFICATION_ID_BASE + (phone.id.hashCode() and PHONE_ID_MASK),
            title = title,
            text = context.getString(R.string.linked_new_text),
            category = NotificationCompat.CATEGORY_STATUS,
        )
    }

    private companion object {
        val CHANNEL =
            AzNotificationChannel("linked_phones", R.string.linked_channel, R.string.linked_channel_description)
        const val NOTIFICATION_ID_BASE = 1000

        /**
         * One notification per phone: its id's hash, cut to 12 bits so the ids stay in a range of their
         * own above [NOTIFICATION_ID_BASE]. Two phones would share one only if their hashes matched there.
         */
        const val PHONE_ID_MASK = 0xFFF
    }
}
