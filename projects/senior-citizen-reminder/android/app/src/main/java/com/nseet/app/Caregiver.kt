package com.nseet.app

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.Uri
import org.json.JSONObject

/**
 * Optional caregiver alert (2027-01-02). Off by default.
 *
 * When on, and a reminder has fired but is still not acknowledged (not Done, not
 * cancelled, not snoozed) N minutes later, the missed-reminder check runs.
 * SMS delivery was removed (Morad, 2027-01-02: phone charges). Nothing is sent
 * anywhere; an online delivery method comes in a later round. The Settings
 * toggle is labelled "coming soon".
 */
object CaregiverAlert {
    const val ACTION_CHECK = "com.nseet.app.action.CAREGIVER_CHECK"
    const val EXTRA_ID = "reminderId"
    private const val KEY_SENT = "nseet.caregiverSent.v1"

    /** Pure timing rule: missed when enabled, fired, still active, and N minutes have passed since it was due. */
    fun shouldAlert(enabled: Boolean, reminder: Reminder, now: Long, delayMin: Int, alreadyHandled: Boolean): Boolean {
        if (!enabled || alreadyHandled) return false
        if (reminder.status != "active" || !reminder.fired) return false
        return now >= reminder.dueAt + delayMin * 60_000L
    }

    /** When the check for this reminder should run. */
    fun checkAt(reminder: Reminder, delayMin: Int): Long = reminder.dueAt + delayMin * 60_000L

    fun message(task: String, lang: String): String =
        if (lang == "ar") "تنبيه من نسيت: لم يتم تأكيد التذكير \"$task\" بعد."
        else "Nseet alert: the reminder \"$task\" has not been acknowledged yet."

    private fun pi(context: Context, id: String): PendingIntent {
        val intent = Intent(context, CaregiverReceiver::class.java).apply {
            action = ACTION_CHECK
            data = Uri.parse("nseet://caregiver/$id")
            putExtra(EXTRA_ID, id)
        }
        return PendingIntent.getBroadcast(context, id.hashCode(), intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    /** Called when a reminder fires. Schedules the later check only if the feature is on. */
    fun onFired(context: Context, reminder: Reminder) {
        val settings = Store(context).loadSettings()
        if (!settings.caregiverEnabled) return
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val at = maxOf(checkAt(reminder, settings.caregiverDelayMin), System.currentTimeMillis() + 1000L)
        try {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi(context, reminder.id))
            AppLog.i("NseetCaregiver", "check scheduled for " + reminder.id + " in " + settings.caregiverDelayMin + " min")
        } catch (e: Exception) {
            AppLog.w("NseetCaregiver", "could not schedule check", e)
        }
    }

    fun cancel(context: Context, id: String) {
        try {
            (context.getSystemService(Context.ALARM_SERVICE) as AlarmManager).cancel(pi(context, id))
        } catch (_: Exception) {
        }
    }

    private fun sentMap(context: Context): JSONObject = try {
        JSONObject(context.getSharedPreferences("nseet", Context.MODE_PRIVATE).getString(KEY_SENT, "{}") ?: "{}")
    } catch (_: Exception) {
        JSONObject()
    }

    private fun sentKey(r: Reminder) = r.id + "@" + r.dueAt

    fun check(context: Context, id: String) {
        val store = Store(context)
        val settings = store.loadSettings()
        val reminder = store.loadReminders().firstOrNull { it.id == id } ?: return
        val sent = sentMap(context)
        val already = sent.optBoolean(sentKey(reminder), false)
        if (!shouldAlert(settings.caregiverEnabled, reminder, System.currentTimeMillis(), settings.caregiverDelayMin, already)) {
            AppLog.i("NseetCaregiver", "no alert for " + id + " (enabled=" + settings.caregiverEnabled + ", status=" + reminder.status + ", fired=" + reminder.fired + ", sent=" + already + ")")
            return
        }
        // Delivery is not built yet: record the missed reminder only. Nothing is sent.
        AppLog.i("NseetCaregiver", "missed reminder " + id + " [" + reminder.task + "]: delivery coming soon, nothing sent")
    }
}

class CaregiverReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getStringExtra(CaregiverAlert.EXTRA_ID) ?: return
        CaregiverAlert.check(context, id)
    }
}

/**
 * Minimal write-capable provider so the camera app can save a recording into
 * Nseet's own pending-video file (no AndroidX FileProvider).
 * URI: content://com.nseet.app.capture/pending-video.mp4
 */
class CaptureProvider : android.content.ContentProvider() {
    private fun file(): java.io.File? = context?.let { java.io.File(it.cacheDir, "pending-video.mp4") }

    override fun onCreate(): Boolean = true

    override fun openFile(uri: android.net.Uri, mode: String): android.os.ParcelFileDescriptor? {
        if (uri.lastPathSegment != "pending-video.mp4") return null
        val f = file() ?: return null
        val flags = android.os.ParcelFileDescriptor.parseMode(mode)
        return android.os.ParcelFileDescriptor.open(f, flags)
    }

    override fun getType(uri: android.net.Uri): String = "video/mp4"

    override fun query(uri: android.net.Uri, projection: Array<out String>?, selection: String?, selectionArgs: Array<out String>?, sortOrder: String?): android.database.Cursor? {
        val f = file() ?: return null
        val cols = projection ?: arrayOf(android.provider.OpenableColumns.DISPLAY_NAME, android.provider.OpenableColumns.SIZE)
        val c = android.database.MatrixCursor(cols)
        c.addRow(cols.map { if (it == android.provider.OpenableColumns.DISPLAY_NAME) f.name else if (it == android.provider.OpenableColumns.SIZE) f.length() else null }.toTypedArray())
        return c
    }

    override fun insert(uri: android.net.Uri, values: android.content.ContentValues?): android.net.Uri? = null
    override fun update(uri: android.net.Uri, values: android.content.ContentValues?, selection: String?, selectionArgs: Array<out String>?): Int = 0
    override fun delete(uri: android.net.Uri, selection: String?, selectionArgs: Array<out String>?): Int = 0

    companion object {
        const val URI = "content://com.nseet.app.capture/pending-video.mp4"
    }
}
