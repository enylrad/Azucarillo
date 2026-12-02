package es.enylrad.azucarillo.core.reminders

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.getSystemService
import dagger.hilt.android.qualifiers.ApplicationContext
import es.enylrad.azucarillo.core.designsystem.R as DesignR
import es.enylrad.azucarillo.core.rotation.data.RotationRepository
import es.enylrad.azucarillo.core.rotation.model.Meal
import es.enylrad.azucarillo.core.rotation.model.MealPlan
import es.enylrad.azucarillo.core.sync.data.SyncRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton

/**
 * One reminder per meal, at the meal's time, while reminders are on. Alarms are inexact (no
 * special permission needed) and repeat by scheduling the next day each time one fires. The
 * notification only shows when that meal has no injection yet today.
 */
@Singleton
class MealReminders @Inject constructor(
    @ApplicationContext private val context: Context,
    private val repository: RotationRepository,
    private val sync: SyncRepository,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    /**
     * The plan whose reminders ring on this phone. A parent's phone mirrors the child's plan, but
     * those reminders are the child's: none ring there.
     */
    private val plan: Flow<MealPlan> = combine(repository.mealPlan, sync.parentMode) { plan, parent ->
        if (parent) plan.copy(remindersOn = false) else plan
    }

    /** Follows the meal plan for as long as the process lives, rescheduling on every change. */
    fun start() {
        scope.launch {
            plan.collect { schedule(it) }
        }
    }

    /** Schedules again from the saved plan, as after a reboot or a change of time zone. */
    suspend fun reschedule() = schedule(plan.first())

    /** Called when a meal's alarm goes off: notifies if it's still pending, then sets tomorrow's. */
    suspend fun onAlarm(meal: Meal) {
        val plan = plan.first()
        if (plan.hasReminder(meal) && meal !in repository.mealsDoneOn(repository.today())) {
            notify(meal)
        }
        schedule(plan)
    }

    private fun schedule(plan: MealPlan) {
        val alarms = context.getSystemService<AlarmManager>() ?: return
        val now = LocalDateTime.now()
        Meal.entries.forEach { meal ->
            val intent = alarmIntent(meal)
            alarms.cancel(intent)
            if (plan.hasReminder(meal)) {
                val at = nextTrigger(now, plan.timeOf(meal)).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, intent)
            }
        }
    }

    private fun alarmIntent(meal: Meal): PendingIntent = PendingIntent.getBroadcast(
        context,
        meal.ordinal,
        Intent(context, MealReminderReceiver::class.java).putExtra(MealReminderReceiver.EXTRA_MEAL, meal.name),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    private fun notify(meal: Meal) {
        val manager = NotificationManagerCompat.from(context)
        if (!manager.areNotificationsEnabled()) return
        ensureChannel()
        val open = context.packageManager.getLaunchIntentForPackage(context.packageName)
            ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        val content = open?.let { PendingIntent.getActivity(context, 0, it, PendingIntent.FLAG_IMMUTABLE) }
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(DesignR.drawable.ic_notification)
            .setContentTitle(context.getString(R.string.reminders_title, context.getString(meal.nameRes)))
            .setContentText(context.getString(R.string.reminders_text))
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(content)
            .setAutoCancel(true)
            .build()
        // Checked above: the permission may still be revoked between the check and here.
        try {
            manager.notify(NOTIFICATION_ID_BASE + meal.ordinal, notification)
        } catch (_: SecurityException) {
        }
    }

    private fun ensureChannel() {
        val manager = context.getSystemService<NotificationManager>() ?: return
        val channel = NotificationChannel(CHANNEL_ID, context.getString(R.string.reminders_channel), NotificationManager.IMPORTANCE_HIGH)
            .apply { description = context.getString(R.string.reminders_channel_description) }
        manager.createNotificationChannel(channel)
    }

    private companion object {
        const val CHANNEL_ID = "meal_reminders"
        const val NOTIFICATION_ID_BASE = 100
    }
}

/** The next moment at [time]: today if it's still ahead, otherwise tomorrow. */
internal fun nextTrigger(now: LocalDateTime, time: LocalTime): LocalDateTime {
    val today = now.toLocalDate().atTime(time)
    return if (today.isAfter(now)) today else today.plusDays(1)
}

private val Meal.nameRes: Int
    get() = when (this) {
        Meal.BREAKFAST -> R.string.reminders_meal_breakfast
        Meal.MID_MORNING -> R.string.reminders_meal_mid_morning
        Meal.LUNCH -> R.string.reminders_meal_lunch
        Meal.AFTERNOON_SNACK -> R.string.reminders_meal_afternoon_snack
        Meal.DINNER -> R.string.reminders_meal_dinner
    }
