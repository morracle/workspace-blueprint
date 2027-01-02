package com.nseet.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log

/**
 * DEBUG BUILDS ONLY (src/debug). Test shortcuts driven by adb, so smoke runs need no scrolling.
 *
 *   adb shell am broadcast -n com.nseet.app/.DebugReceiver -a com.nseet.app.DEBUG --es cmd <command> [--es value <v>]
 *
 * cmd: home | settings | alarm | playback | create | clear | lang | select
 *   create: --es durations "5,10,15" (minutes, one reminder each)
 *   lang:   --es value ar|en
 *   select: --es value K (1-based position in the active list, by due time)
 */
class DebugReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val cmd = intent.getStringExtra("cmd") ?: "home"
        val value = intent.getStringExtra("value")
        val store = Store(context)
        var msg = "ok"
        try {
            when (cmd) {
                "home" -> open(context, Intent(context, MainActivity::class.java))
                "settings" -> open(context, Intent(context, SettingsActivity::class.java))
                "alarm" -> {
                    val r = activeReminders(store.loadReminders()).firstOrNull()
                    if (r == null) msg = "no active reminder" else open(context, ReminderScheduler.alarmActivityIntent(context, r.id))
                }
                "playback" -> {
                    val r = store.loadReminders().firstOrNull { it.hasVideo && store.videoFile(it.id).exists() }
                    if (r == null) msg = "no recording" else open(context, Intent(context, DebugPlaybackActivity::class.java).putExtra("id", r.id))
                }
                "create" -> {
                    val durations = (intent.getStringExtra("durations") ?: value ?: "5").split(',').mapNotNull { it.trim().toIntOrNull() }
                    val list = store.loadReminders()
                    val lang = store.loadSettings().lang
                    val now = System.currentTimeMillis()
                    for ((i, m) in durations.withIndex()) {
                        val slot = ReminderColors.nextSlot(list)
                        val n = DefaultNames.numberForNew(list)
                        val mins = m.coerceIn(1, MAX_MINUTES) // debug only: allows short test reminders such as 2 min
                        val r = Reminder(
                            id = store.newId(now + i),
                            task = if (lang == "ar") "تذكير $n" else "Reminder $n",
                            minutes = mins,
                            createdAt = now,
                            dueAt = now + mins * 60_000L,
                            lang = lang,
                            colorSlot = slot,
                        )
                        list.add(r)
                        ReminderScheduler.schedule(context, r)
                    }
                    store.saveReminders(list)
                    msg = "created " + durations.size
                    open(context, Intent(context, MainActivity::class.java))
                }
                "setting" -> {
                    val key = intent.getStringExtra("key") ?: ""
                    if (key in listOf("durationControl", "mode", "voiceAnimation", "feedbackMode", "recordGuidance")) {
                        store.saveSettings(store.loadSettings().update(key, value ?: ""))
                        msg = "setting " + key + "=" + value
                        open(context, Intent(context, MainActivity::class.java))
                    } else msg = "unsupported setting"
                }
                "attach" -> {
                    // Attach test fixtures previously placed in the app's cache directory.
                    val list = store.loadReminders()
                    val idx = list.indexOfFirst { it.status == "active" }
                    if (idx >= 0) {
                        var r = list[idx]
                        val audio = java.io.File(context.cacheDir, "debug-audio.m4a")
                        val video = java.io.File(context.cacheDir, "debug-video.mp4")
                        if ((value == "audio" || value == "both") && audio.exists()) {
                            audio.copyTo(store.audioFile(r.id), overwrite = true)
                            r = r.copy(hasAudio = true, audioSeconds = 3)
                        }
                        if ((value == "video" || value == "both") && video.exists()) {
                            video.copyTo(store.videoFile(r.id), overwrite = true)
                            r = r.copy(hasVideo = true, videoSeconds = 3)
                        }
                        list[idx] = r
                        store.saveReminders(list)
                        msg = "attached audio=" + r.hasAudio + " video=" + r.hasVideo
                    }
                    open(context, Intent(context, MainActivity::class.java))
                }
                "clear" -> {
                    UndoDeletes.init(context).discard()
                    for (r in store.loadReminders()) ReminderScheduler.cancel(context, r.id)
                    store.saveReminders(emptyList())
                    msg = "cleared"
                    open(context, Intent(context, MainActivity::class.java))
                }
                "lang" -> {
                    if (value == "ar" || value == "en") {
                        store.saveSettings(store.loadSettings().update("lang", value))
                        msg = "lang " + value
                    } else msg = "lang must be ar or en"
                    open(context, Intent(context, MainActivity::class.java))
                }
                "select" -> {
                    val k = value?.toIntOrNull() ?: 0
                    val active = activeReminders(store.loadReminders())
                    if (k in 1..active.size) {
                        context.getSharedPreferences("nseet", Context.MODE_PRIVATE).edit()
                            .putString("nseet.debugSelect.v1", active[k - 1].id).apply()
                        msg = "selected " + k
                    } else msg = "no reminder " + k
                    open(context, Intent(context, MainActivity::class.java))
                }
                else -> msg = "unknown cmd " + cmd
            }
        } catch (e: Exception) {
            msg = "error " + e.message
        }
        Log.i("NseetDebug", "cmd=" + cmd + " -> " + msg)
        resultData = msg
    }

    private fun open(context: Context, intent: Intent) {
        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP))
    }
}
