package com.nseet.app

import android.app.Activity
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings

/**
 * Schedules reminders with AlarmManager (exact when the platform allows it) and
 * posts the full-screen "time to check" notification that wakes the phone.
 */
object ReminderScheduler {
    const val CHANNEL_ID = "nseet_alarm"
    const val ALARM_NOTIFICATION_ID = 2001
    const val ACTION_DUE = "com.nseet.app.action.REMINDER_DUE"
    const val EXTRA_ID = "reminderId"

    private fun pendingIntent(context: Context, id: String): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = ACTION_DUE
            data = Uri.parse("nseet://reminder/$id")
            putExtra(EXTRA_ID, id)
        }
        return PendingIntent.getBroadcast(
            context,
            id.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    fun canScheduleExact(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        return am.canScheduleExactAlarms()
    }

    /** Ask the user for the "Alarms & reminders" special access (Android 12+). */
    fun requestExactAlarmAccess(activity: Activity) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || canScheduleExact(activity)) return
        try {
            activity.startActivity(
                Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${activity.packageName}")),
            )
        } catch (_: Exception) {
        }
    }

    fun schedule(context: Context, reminder: Reminder) {
        if (reminder.status != "active" || reminder.fired) return
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pi = pendingIntent(context, reminder.id)
        val triggerAt = maxOf(reminder.dueAt, System.currentTimeMillis() + 100L)
        // setAlarmClock: exact, fires in Doze, survives reboot re-arming, and is exempt
        // from the Android 12+ exact-alarm permission. Falls back if the platform refuses.
        try {
            val show = PendingIntent.getActivity(
                context,
                reminder.id.hashCode(),
                Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            am.setAlarmClock(AlarmManager.AlarmClockInfo(triggerAt, show), pi)
            AppLog.i("NseetAlarm", "scheduled " + reminder.id + " with setAlarmClock at " + triggerAt)
            return
        } catch (e: Exception) {
            AppLog.w("NseetAlarm", "setAlarmClock failed, falling back", e)
        }
        try {
            if (canScheduleExact(context)) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
            }
        } catch (_: SecurityException) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
        }
    }

    fun cancel(context: Context, id: String) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        am.cancel(pendingIntent(context, id))
        if (id == currentNotifiedId) {
            cancelNotification(context)
            currentNotifiedId = null
        }
    }

    /** Re-arm every active, not-yet-fired reminder (after boot, app update or clock change). */
    fun rescheduleAll(context: Context) {
        val reminders = Store(context).loadReminders()
        for (r in reminders) {
            if (r.status == "active" && !r.fired) schedule(context, r)
        }
    }

    // ---------------------------------------------------------------- notifications

    @Volatile
    private var currentNotifiedId: String? = null

    private fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (nm.getNotificationChannel(CHANNEL_ID) != null) return
        val channel = NotificationChannel(CHANNEL_ID, "Nseet reminders", NotificationManager.IMPORTANCE_HIGH).apply {
            description = "Time to check reminders"
            setSound(null, null) // The alarm screen plays its own chime / speech.
            enableVibration(false)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }
        nm.createNotificationChannel(channel)
    }

    fun alarmActivityIntent(context: Context, id: String): Intent =
        Intent(context, AlarmActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            putExtra(EXTRA_ID, id)
        }

    /** Full-screen-intent notification: the reliable way to show an alarm over the lock screen. */
    fun notifyDue(context: Context, reminder: Reminder) {
        ensureChannel(context)
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val full = PendingIntent.getActivity(
            context,
            reminder.id.hashCode(),
            alarmActivityIntent(context, reminder.id),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(context, CHANNEL_ID)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(context)
        }
        val lang = Store(context).loadSettings().lang
        val title = if (lang == "ar") "حان وقت التحقق" else "Time to check"
        @Suppress("DEPRECATION")
        val notification = builder
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(reminder.task)
            .setColor(ReminderColors.colorForSlot(reminder.colorSlot, light = false))
            .setCategory(Notification.CATEGORY_ALARM)
            .setPriority(Notification.PRIORITY_MAX)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(true)
            .setContentIntent(full)
            .setFullScreenIntent(full, true)
            .build()
        try {
            nm.notify(ALARM_NOTIFICATION_ID, notification)
            currentNotifiedId = reminder.id
        } catch (_: SecurityException) {
            // POST_NOTIFICATIONS not granted (Android 13+): the direct activity start below still tries.
        }
    }

    fun cancelNotification(context: Context) {
        try {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.cancel(ALARM_NOTIFICATION_ID)
        } catch (_: Exception) {
        }
    }
}

/** Fired by AlarmManager when a reminder is due. */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getStringExtra(ReminderScheduler.EXTRA_ID) ?: return
        val store = Store(context)
        val reminders = store.loadReminders()
        val reminder = reminders.firstOrNull { it.id == id } ?: return
        if (reminder.status != "active" || reminder.fired) return
        val now = System.currentTimeMillis()
        val updated = reminder.copy(fired = true)
        store.saveReminders(reminders.map { if (it.id == id) updated else it })

        ReminderScheduler.notifyDue(context, updated)
        AppLog.i("NseetAlarm", "reminder due: " + id + " at " + now)
        CaregiverAlert.onFired(context, updated)
        // Also try to open the alarm screen directly (works when the app is in the foreground
        // or the OS allows it; the full-screen notification covers the lock-screen case).
        try {
            context.startActivity(ReminderScheduler.alarmActivityIntent(context, id))
        } catch (_: Exception) {
        }
    }
}

/** Re-arms reminders after reboot, app update or manual clock change. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_LOCKED_BOOT_COMPLETED,
            -> try {
                ReminderScheduler.rescheduleAll(context)
                AppLog.i("NseetAlarm", "re-armed reminders after " + intent.action)
            } catch (e: Exception) {
                // Before first unlock credential-protected storage is unavailable; BOOT_COMPLETED follows.
                AppLog.w("NseetAlarm", "re-arm skipped for " + intent.action, e)
            }
        }
    }
}
