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
import es.enylrad.azucarillo.core.preferences.data.UserPreferences
import es.enylrad.azucarillo.core.preferences.model.AppRole
import es.enylrad.azucarillo.core.preferences.model.ParentAlerts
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
import kotlinx.coroutines.withTimeoutOrNull
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.Duration.Companion.seconds
import es.enylrad.azucarillo.core.designsystem.R as DesignR

/**
 * One alarm per meal. Alarms are inexact (no special permission needed) and repeat by scheduling
 * the next day each time one fires; the notification only shows when that meal still has no
 * injection.
 *
 * - **Child's phone:** at the meal's time, while reminders are on: time to inject.
 * - **A parent's phone:** the meal's time plus the parent's margin, while their alerts are on: it
 *   fetches the latest data first, then warns if the meal still has no injection recorded. Until
 *   it follows a family (just installed, or restored from a backup) it has no child to watch, so
 *   nothing rings.
 */
@Singleton
class MealReminders @Inject constructor(
    @ApplicationContext private val context: Context,
    private val repository: RotationRepository,
    private val sync: SyncRepository,
    preferences: UserPreferences,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    /** The meal plan (the child's, mirrored on a parent's phone) and, on a parent's phone, its alerts. */
    private val setup: Flow<ReminderSetup> = combine(
        repository.mealPlan,
        sync.parentMode,
        preferences.role,
        preferences.parentAlerts,
        ReminderSetup::of,
    )

    /** Follows the setup for as long as the process lives, rescheduling on every change. */
    fun start() {
        scope.launch {
            setup.collect { schedule(it) }
        }
    }

    /** Schedules again from the saved setup, as after a reboot or a change of time zone. */
    suspend fun reschedule() = schedule(setup.first())

    /** Called when a meal's alarm goes off: notifies if it's still pending, then sets tomorrow's. */
    suspend fun onAlarm(meal: Meal) {
        val setup = setup.first()
        // Tomorrow's alarm is set even if checking today's meal fails, or the reminders would stop.
        try {
            if (meal in setup.alarmTimes()) notifyIfPending(meal, setup.parentAlerts)
        } finally {
            schedule(setup)
        }
    }

    private suspend fun notifyIfPending(meal: Meal, parent: ParentAlerts?) {
        if (parent == null) {
            if (meal !in repository.mealsDoneOn(repository.today())) notifyChild(meal)
        } else {
            // The child's phone may have marked it a moment ago: look at the latest data first.
            // Offline, the mirror is all there is, and the text says it may be out of date.
            // Capped well under the time a receiver is kept alive.
            withTimeoutOrNull(REFRESH_TIMEOUT) { sync.refresh() }
            // The meal's day, even when its time plus the margin went past midnight.
            val day = LocalDateTime.now().minusMinutes(parent.marginMinutes.toLong()).toLocalDate()
            if (meal !in repository.mealsDoneOn(day)) notifyParent(meal)
        }
    }

    private fun schedule(setup: ReminderSetup) {
        val alarms = context.getSystemService<AlarmManager>() ?: return
        val now = LocalDateTime.now()
        val times = setup.alarmTimes()
        Meal.entries.forEach { meal ->
            val intent = alarmIntent(meal)
            alarms.cancel(intent)
            times[meal]?.let { time ->
                val at = nextTrigger(now, time).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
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

    private fun notifyChild(meal: Meal) = notify(
        channel = Channel.Child,
        id = NOTIFICATION_ID_BASE + meal.ordinal,
        title = context.getString(R.string.reminders_title, context.getString(meal.nameRes)),
        text = context.getString(R.string.reminders_text),
    )

    private fun notifyParent(meal: Meal) = notify(
        channel = Channel.Parent,
        id = PARENT_NOTIFICATION_ID_BASE + meal.ordinal,
        title = context.getString(R.string.parent_alert_title, context.getString(meal.nameRes)),
        text = context.getString(R.string.parent_alert_text),
    )

    private fun notify(channel: Channel, id: Int, title: String, text: String) {
        val manager = NotificationManagerCompat.from(context)
        if (!manager.areNotificationsEnabled()) return
        ensureChannel(channel)
        val open = context.packageManager.getLaunchIntentForPackage(context.packageName)
            ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        val content = open?.let { PendingIntent.getActivity(context, 0, it, PendingIntent.FLAG_IMMUTABLE) }
        val notification = NotificationCompat.Builder(context, channel.id)
            .setSmallIcon(DesignR.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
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

    private fun ensureChannel(channel: Channel) {
        val manager = context.getSystemService<NotificationManager>() ?: return
        val name = context.getString(channel.nameRes)
        val created = NotificationChannel(channel.id, name, NotificationManager.IMPORTANCE_HIGH)
            .apply { description = context.getString(channel.descriptionRes) }
        manager.createNotificationChannel(created)
    }

    private enum class Channel(val id: String, val nameRes: Int, val descriptionRes: Int) {
        Child("meal_reminders", R.string.reminders_channel, R.string.reminders_channel_description),
        Parent("missed_meals", R.string.parent_alert_channel, R.string.parent_alert_channel_description),
    }

    private companion object {
        const val NOTIFICATION_ID_BASE = 100
        const val PARENT_NOTIFICATION_ID_BASE = 200
        val REFRESH_TIMEOUT = 8.seconds
    }
}

/** What rings on this phone: the meal plan, plus the alerts on a parent's phone (null on the child's). */
internal data class ReminderSetup(val plan: MealPlan, val parentAlerts: ParentAlerts?) {

    companion object {
        /**
         * The setup for a phone [following] a family or not, with its [role]. A parent's phone that
         * follows none has no child to watch: its alerts stay off, and the child's meal reminders,
         * which may have come with a backup, never ring there.
         */
        fun of(plan: MealPlan, following: Boolean, role: AppRole?, alerts: ParentAlerts): ReminderSetup {
            val parentAlerts = when {
                following -> alerts
                role == AppRole.Parent -> ParentAlerts(on = false)
                else -> null
            }
            return ReminderSetup(plan, parentAlerts)
        }
    }

    /**
     * When each meal's alarm rings; meals without one are missing. The child's phone rings at the
     * meals with a reminder; a parent's, at every meal plus the margin, as the child's reminders are
     * the child's choice and the parent wants to know about every meal.
     */
    fun alarmTimes(): Map<Meal, LocalTime> {
        val parent = parentAlerts ?: return Meal.entries.filter(plan::hasReminder).associateWith(plan::timeOf)
        if (!parent.on) return emptyMap()
        return Meal.entries.associateWith { plan.timeOf(it).plusMinutes(parent.marginMinutes.toLong()) }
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
