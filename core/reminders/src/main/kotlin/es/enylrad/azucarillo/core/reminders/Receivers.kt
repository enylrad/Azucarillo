package es.enylrad.azucarillo.core.reminders

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import dagger.hilt.android.AndroidEntryPoint
import es.enylrad.azucarillo.core.rotation.model.Meal
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

/** A meal's alarm went off. */
@AndroidEntryPoint
class MealReminderReceiver : BroadcastReceiver() {

    @Inject lateinit var reminders: MealReminders

    override fun onReceive(context: Context, intent: Intent) {
        val meal = Meal.fromStored(intent.getStringExtra(EXTRA_MEAL)) ?: return
        goAsyncWork { reminders.onAlarm(meal) }
    }

    internal companion object {
        const val EXTRA_MEAL = "meal"
    }
}

/** The phone restarted, the app was updated or the clock changed: alarms must be set again. */
@AndroidEntryPoint
class RescheduleReceiver : BroadcastReceiver() {

    @Inject lateinit var reminders: MealReminders

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action !in ACTIONS) return
        goAsyncWork { reminders.reschedule() }
    }

    private companion object {
        // Must match the receiver's intent-filter in AndroidManifest.xml.
        val ACTIONS = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
        )
    }
}

/** Keeps the receiver alive while [block] reads the database and schedules alarms. */
private fun BroadcastReceiver.goAsyncWork(block: suspend () -> Unit) {
    val pending = goAsync()
    CoroutineScope(Dispatchers.Default).launch {
        try {
            block()
        } finally {
            pending.finish()
        }
    }
}
