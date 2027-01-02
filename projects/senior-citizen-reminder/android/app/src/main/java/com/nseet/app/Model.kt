package com.nseet.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.Calendar
import java.util.Locale
import java.util.UUID
import kotlin.math.roundToInt

// ---------------------------------------------------------------- duration maths
// Mirrors prototype/src/knob.js: 5..120 minutes in 5-minute steps, Western digits only.

const val MIN_MINUTES = 5
const val MAX_MINUTES = 120
const val STEP_MINUTES = 5
const val SNOOZE_MINUTES = 5
const val MAX_VIDEO_SECONDS = 60

fun clampMinutes(value: Int): Int {
    val stepped = (value / STEP_MINUTES.toDouble()).roundToInt() * STEP_MINUTES
    return stepped.coerceIn(MIN_MINUTES, MAX_MINUTES)
}

/** Change the draft duration by whole steps, within the supported 5..120 minute range. */
fun stepDuration(current: Int, direction: Int): Int =
    clampMinutes(current + direction * STEP_MINUTES)

/** Pointer angle in degrees clockwise from 12 o'clock. */
fun angleForMinutes(minutes: Int): Float {
    val m = clampMinutes(minutes)
    return (225f + ((m - MIN_MINUTES).toFloat() / (MAX_MINUTES - MIN_MINUTES)) * 270f) % 360f
}

/** Inverse of [angleForMinutes]; snaps to the nearest 5 minutes. */
fun minutesForAngle(angle: Float): Int {
    var delta = ((angle - 225f) % 360f + 360f) % 360f
    if (delta > 270f) {
        delta = if (delta - 270f < 360f - delta) 270f else 0f
    }
    val raw = MIN_MINUTES + (delta / 270f) * (MAX_MINUTES - MIN_MINUTES)
    return clampMinutes(raw.roundToInt())
}

/** Clockwise angle from 12 o'clock for a screen point relative to the knob centre. */
fun pointerAngle(dx: Float, dy: Float): Float =
    Math.toDegrees(Math.atan2(dx.toDouble(), -dy.toDouble())).toFloat()

/** Turn Arabic-Indic digits (٠-٩ and ۰-۹) into Western digits — used when parsing speech. */
fun toWesternDigits(value: String): String = buildString(value.length) {
    for (ch in value) {
        when (ch) {
            in '\u0660'..'\u0669' -> append(('0' + (ch - '\u0660')))
            in '\u06F0'..'\u06F9' -> append(('0' + (ch - '\u06F0')))
            else -> append(ch)
        }
    }
}

private fun arabicUnit(value: Int, hour: Boolean): String {
    if (hour) {
        return when {
            value == 1 -> "ساعة"
            value == 2 -> "ساعتان"
            value in 3..10 -> "ساعات"
            else -> "ساعة"
        }
    }
    return when {
        value == 1 -> "دقيقة"
        value == 2 -> "دقيقتان"
        value in 3..10 -> "دقائق"
        else -> "دقيقة"
    }
}

/** Format a duration in one language. Numerals are always Western (0-9). */
fun formatDuration(minutes: Int, lang: String): String {
    val total = clampMinutes(minutes)
    val h = total / 60
    val m = total % 60
    if (lang == "ar") {
        val pieces = ArrayList<String>()
        if (h > 0) pieces.add(if (h == 2 && m == 0) "ساعتان" else "$h ${arabicUnit(h, true)}")
        if (m > 0) pieces.add("$m ${arabicUnit(m, false)}")
        return pieces.joinToString(" و")
    }
    val pieces = ArrayList<String>()
    if (h > 0) pieces.add("$h hr")
    if (m > 0) pieces.add("$m min")
    return pieces.joinToString(" ")
}

data class KnobLabel(val main: String, val unit: String, val full: String)

fun knobLabel(minutes: Int, lang: String): KnobLabel {
    val total = clampMinutes(minutes)
    return KnobLabel(
        main = total.toString(),
        unit = if (lang == "ar") "دقيقة" else "min",
        full = formatDuration(total, lang),
    )
}

/** Format a time like 14:05 in the requested language, always with Western digits. */
fun formatClock(timestamp: Long, lang: String): String {
    val cal = Calendar.getInstance().apply { timeInMillis = timestamp }
    val h24 = cal.get(Calendar.HOUR_OF_DAY)
    val minute = cal.get(Calendar.MINUTE)
    val h12 = if (h24 % 12 == 0) 12 else h24 % 12
    val suffix = if (lang == "ar") {
        if (h24 < 12) "ص" else "م"
    } else {
        if (h24 < 12) "AM" else "PM"
    }
    return String.format(Locale.US, "%d:%02d %s", h12, minute, suffix)
}

// ---------------------------------------------------------------- settings

data class Settings(
    val lang: String = "ar",
    val mode: String = "dark",
    val textSize: String = "medium",
    val highContrast: Boolean = false,
    val clearFont: Boolean = false,
    val moreSpacing: Boolean = false,
    val biggerButtons: Boolean = false,
    val reduceMotion: Boolean = false,
    val vibrateOnTap: Boolean = true,
    val readAloud: Boolean = false,
    val voiceEnabled: Boolean = true,
    val videoEnabled: Boolean = true,
    val knobEnabled: Boolean = true,
    val durationControl: String = "rotary",
    val defaultDuration: Int = 30,
    val feedbackMode: String = "chime_vibrate",
    val voiceAnimation: String = RecordingAnimation.DEFAULT,
    val recordGuidance: String = RecordGuidance.DEFAULT,
    /** Knob tick sound: woody (default), glassy, or off. A saved "soft" loads as woody. */
    val knobSound: String = "woody",
    /** Caregiver alert (off by default): flag a fired reminder that is not acknowledged (delivery method coming later; nothing is sent yet). */
    val caregiverEnabled: Boolean = false,
    val caregiverPhone: String = "",
    /** Minutes after a reminder fires before the caregiver is alerted: 5, 10 or 15. */
    val caregiverDelayMin: Int = 10,
    val caregiverTelegramEnabled: Boolean = false,
    val caregiverTelegramChatId: String = "",
    val caregiverNtfyEnabled: Boolean = false,
    val caregiverNtfyTopic: String = "",
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("lang", lang)
        put("mode", mode)
        put("textSize", textSize)
        put("highContrast", highContrast)
        put("clearFont", clearFont)
        put("moreSpacing", moreSpacing)
        put("biggerButtons", biggerButtons)
        put("reduceMotion", reduceMotion)
        put("vibrateOnTap", vibrateOnTap)
        put("readAloud", readAloud)
        put("voiceEnabled", voiceEnabled)
        put("videoEnabled", videoEnabled)
        put("knobEnabled", knobEnabled)
        put("durationControl", durationControl)
        put("defaultDuration", defaultDuration)
        put("feedbackMode", feedbackMode)
        put("voiceAnimation", voiceAnimation)
        put("recordGuidance", recordGuidance)
        put("knobSound", knobSound)
        put("caregiverEnabled", caregiverEnabled)
        put("caregiverPhone", caregiverPhone)
        put("caregiverDelayMin", caregiverDelayMin)
        put("caregiverTelegramEnabled", caregiverTelegramEnabled)
        put("caregiverTelegramChatId", caregiverTelegramChatId)
        put("caregiverNtfyEnabled", caregiverNtfyEnabled)
        put("caregiverNtfyTopic", caregiverNtfyTopic)
    }

    /** Returns new settings with one key changed (or unchanged if the value is invalid). */
    fun update(key: String, value: Any): Settings = when (key) {
        "lang" -> if (value is String && value in ENUMS["lang"]!!) copy(lang = value) else this
        "mode" -> if (value is String && value in ENUMS["mode"]!!) copy(mode = value) else this
        "textSize" -> if (value is String && value in ENUMS["textSize"]!!) copy(textSize = value) else this
        "durationControl" -> if (value is String && value in ENUMS["durationControl"]!!) copy(durationControl = value) else this
        "feedbackMode" -> if (value is String && value in ENUMS["feedbackMode"]!!) copy(feedbackMode = value) else this
        "voiceAnimation" -> if (value is String && value in ENUMS["voiceAnimation"]!!) copy(voiceAnimation = value) else this
        "recordGuidance" -> if (value is String && value in ENUMS["recordGuidance"]!!) copy(recordGuidance = value) else this
        "knobSound" -> if (value is String && value in ENUMS["knobSound"]!!) copy(knobSound = value) else this
        "defaultDuration" -> if (value is Number) copy(defaultDuration = clampMinutes(value.toInt())) else this
        "highContrast" -> if (value is Boolean) copy(highContrast = value) else this
        "clearFont" -> if (value is Boolean) copy(clearFont = value) else this
        "moreSpacing" -> if (value is Boolean) copy(moreSpacing = value) else this
        "biggerButtons" -> if (value is Boolean) copy(biggerButtons = value) else this
        "reduceMotion" -> if (value is Boolean) copy(reduceMotion = value) else this
        "vibrateOnTap" -> if (value is Boolean) copy(vibrateOnTap = value) else this
        "readAloud" -> if (value is Boolean) copy(readAloud = value) else this
        "voiceEnabled" -> if (value is Boolean) copy(voiceEnabled = value) else this
        "videoEnabled" -> if (value is Boolean) copy(videoEnabled = value) else this
        "knobEnabled" -> if (value is Boolean) copy(knobEnabled = value) else this
        "caregiverEnabled" -> if (value is Boolean) copy(caregiverEnabled = value) else this
        "caregiverPhone" -> if (value is String) copy(caregiverPhone = value.filter { it.isDigit() || it == '+' }.take(20)) else this
        "caregiverDelayMin" -> (if (value is Number) value.toInt() else value.toString().toIntOrNull())?.takeIf { it in listOf(5, 10, 15) }?.let { copy(caregiverDelayMin = it) } ?: this
        "caregiverTelegramEnabled" -> if (value is Boolean) copy(caregiverTelegramEnabled = value) else this
        "caregiverTelegramChatId" -> if (value is String) copy(caregiverTelegramChatId = value.trim().filter { it.isDigit() || it == '-' }.take(32)) else this
        "caregiverNtfyEnabled" -> if (value is Boolean) copy(caregiverNtfyEnabled = value) else this
        "caregiverNtfyTopic" -> if (value is String) copy(caregiverNtfyTopic = value.trim().filter { it.isLetterOrDigit() || it == '-' || it == '_' }.take(64)) else this
        else -> this
    }

    /** Minutes a new reminder should get, given the knob value. */
    fun effectiveMinutes(knobMinutes: Int): Int =
        if (!knobEnabled) clampMinutes(defaultDuration) else clampMinutes(knobMinutes)

    fun boolValue(key: String): Boolean = when (key) {
        "highContrast" -> highContrast
        "clearFont" -> clearFont
        "moreSpacing" -> moreSpacing
        "biggerButtons" -> biggerButtons
        "reduceMotion" -> reduceMotion
        "vibrateOnTap" -> vibrateOnTap
        "readAloud" -> readAloud
        "voiceEnabled" -> voiceEnabled
        "videoEnabled" -> videoEnabled
        "knobEnabled" -> knobEnabled
        "caregiverEnabled" -> caregiverEnabled
        "caregiverTelegramEnabled" -> caregiverTelegramEnabled
        "caregiverNtfyEnabled" -> caregiverNtfyEnabled
        else -> false
    }

    companion object {
        val ENUMS: Map<String, List<String>> = mapOf(
            "lang" to listOf("ar", "en"),
            "mode" to listOf("dark", "light"),
            "textSize" to listOf("small", "medium", "large", "xlarge"),
            "durationControl" to listOf("rotary", "steppers", "both", "number"),
            "feedbackMode" to listOf("chime_vibrate", "spoken", "both_video", "chime_only"),
            "voiceAnimation" to RecordingAnimation.OPTIONS,
            "recordGuidance" to RecordGuidance.OPTIONS,
            "knobSound" to listOf("woody", "glassy", "off"),
        )
        val DEFAULT_DURATION_OPTIONS = listOf(15, 30, 45, 60, 90, 120)
        val TEXT_SIZE_SP = mapOf("small" to 16f, "medium" to 18f, "large" to 21f, "xlarge" to 24f)

        /** Merge unknown input with defaults and sanitise every field. */
        fun fromJson(raw: JSONObject?): Settings {
            if (raw == null) return Settings()
            var s = Settings()
            for ((key, allowed) in ENUMS) {
                var v = raw.optString(key, "")
                if (key == "knobSound" && v.isNotEmpty()) v = FeedbackPolicy.migrateKnobSound(v)
                if (v in allowed) s = s.update(key, v)
            }
            for (key in listOf(
                "highContrast", "clearFont", "moreSpacing", "biggerButtons", "reduceMotion",
                "vibrateOnTap", "readAloud", "voiceEnabled", "videoEnabled", "knobEnabled",
                "caregiverEnabled", "caregiverTelegramEnabled", "caregiverNtfyEnabled",
            )) {
                if (raw.has(key) && raw.opt(key) is Boolean) s = s.update(key, raw.optBoolean(key))
            }
            if (raw.has("defaultDuration")) {
                val d = raw.optInt("defaultDuration", 30)
                s = s.update("defaultDuration", d)
            }
            if (raw.has("caregiverPhone")) s = s.update("caregiverPhone", raw.optString("caregiverPhone", ""))
            if (raw.has("caregiverDelayMin")) s = s.update("caregiverDelayMin", raw.optInt("caregiverDelayMin", 10))
            if (raw.has("caregiverTelegramChatId")) s = s.update("caregiverTelegramChatId", raw.optString("caregiverTelegramChatId", ""))
            if (raw.has("caregiverNtfyTopic")) s = s.update("caregiverNtfyTopic", raw.optString("caregiverNtfyTopic", ""))
            return s
        }
    }
}

// ---------------------------------------------------------------- reminders

data class Reminder(
    val id: String,
    val task: String,
    val minutes: Int,
    val createdAt: Long,
    val dueAt: Long,
    val status: String = "active",
    val lang: String = "ar",
    val recordedBy: String = "manual",
    val hasVideo: Boolean = false,
    val videoSeconds: Int = 0,
    val hasAudio: Boolean = false,
    val audioSeconds: Int = 0,
    val durationSelectedBy: String = "default",
    val durationControlType: String = "rotary",
    val fired: Boolean = false,
    val completedAt: Long = 0L,
    val snoozedCount: Int = 0,
    /** Colour slot among active reminders (see ReminderColors); -1 = not assigned yet. */
    val colorSlot: Int = ReminderColors.NO_SLOT,
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("task", task)
        put("minutes", minutes)
        put("createdAt", createdAt)
        put("dueAt", dueAt)
        put("status", status)
        put("lang", lang)
        put("recordedBy", recordedBy)
        put("hasVideo", hasVideo)
        put("videoSeconds", videoSeconds)
        put("hasAudio", hasAudio)
        put("audioSeconds", audioSeconds)
        put("durationSelectedBy", durationSelectedBy)
        put("durationControlType", durationControlType)
        put("fired", fired)
        put("completedAt", completedAt)
        put("snoozedCount", snoozedCount)
        put("colorSlot", colorSlot)
    }

    companion object {
        fun fromJson(o: JSONObject): Reminder? {
            val id = o.optString("id", "")
            val task = o.optString("task", "")
            if (id.isEmpty() || task.isEmpty() || !o.has("dueAt")) return null
            return Reminder(
                id = id,
                task = task,
                minutes = clampMinutes(o.optInt("minutes", 30)),
                createdAt = o.optLong("createdAt", 0L),
                dueAt = o.optLong("dueAt", 0L),
                status = o.optString("status", "active"),
                lang = o.optString("lang", "ar"),
                recordedBy = o.optString("recordedBy", "manual"),
                hasVideo = o.optBoolean("hasVideo", false),
                videoSeconds = o.optInt("videoSeconds", 0),
                hasAudio = o.optBoolean("hasAudio", false),
                audioSeconds = o.optInt("audioSeconds", 0),
                durationSelectedBy = o.optString("durationSelectedBy", "default"),
                durationControlType = o.optString("durationControlType", "rotary"),
                fired = o.optBoolean("fired", false),
                completedAt = o.optLong("completedAt", 0L),
                snoozedCount = o.optInt("snoozedCount", 0),
                colorSlot = o.optInt("colorSlot", ReminderColors.NO_SLOT),
            )
        }
    }
}

fun isValidTask(task: String): Boolean = task.trim().isNotEmpty()

fun activeReminders(list: List<Reminder>): List<Reminder> =
    list.filter { it.status == "active" }.sortedBy { it.dueAt }

fun historyReminders(list: List<Reminder>): List<Reminder> =
    list.filter { it.status == "done" }.sortedByDescending { it.completedAt }

fun nextDueReminder(list: List<Reminder>, now: Long): Reminder? =
    activeReminders(list).firstOrNull { !it.fired && it.dueAt <= now }

fun markDone(reminder: Reminder, now: Long = System.currentTimeMillis()): Reminder =
    reminder.copy(status = "done", completedAt = now, fired = true)

fun snoozeReminder(
    reminder: Reminder,
    now: Long = System.currentTimeMillis(),
    minutes: Int = SNOOZE_MINUTES,
): Reminder = reminder.copy(
    dueAt = now + minutes * 60_000L,
    fired = false,
    snoozedCount = reminder.snoozedCount + 1,
)

/** Short remaining-time label data for an active reminder (mirrors prototype formatRemaining). */
data class RemainingText(val expired: Boolean, val lessThanMinute: Boolean, val minutes: Int, val roundedMinutes: Int)

fun remainingFor(reminder: Reminder, now: Long): RemainingText {
    val ms = (reminder.dueAt - now).coerceAtLeast(0L)
    val mins = ((ms + 59_999L) / 60_000L).toInt()
    val rounded = maxOf(5, Math.round(mins / 5.0).toInt() * 5)
    return RemainingText(expired = ms <= 0L, lessThanMinute = ms in 1..59_999L, minutes = mins, roundedMinutes = rounded)
}

// ---------------------------------------------------------------- storage

class Store(context: Context) {
    private val appContext: Context = context.applicationContext
    private val prefs = appContext.getSharedPreferences("nseet", Context.MODE_PRIVATE)
    /** Separate app-private prefs for secrets (e.g. Telegram bot token); never exported in logs. */
    private val secretPrefs = appContext.getSharedPreferences("nseet_secrets", Context.MODE_PRIVATE)

    fun loadSettings(): Settings = try {
        if (prefs.contains(KEY_SETTINGS)) Settings.fromJson(JSONObject(prefs.getString(KEY_SETTINGS, "{}") ?: "{}")) else Settings()
    } catch (e: Exception) {
        Settings()
    }

    fun saveSettings(s: Settings) {
        prefs.edit().putString(KEY_SETTINGS, s.toJson().toString()).apply()
    }

    fun loadReminders(): MutableList<Reminder> {
        val out = ArrayList<Reminder>()
        try {
            val raw = prefs.getString(KEY_REMINDERS, "[]") ?: "[]"
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                Reminder.fromJson(o)?.let { out.add(it) }
            }
        } catch (_: Exception) {
        }
        return ArrayList(ReminderColors.assignMissingSlots(out))
    }

    fun saveReminders(list: List<Reminder>) {
        val arr = JSONArray()
        for (r in list) arr.put(r.toJson())
        prefs.edit().putString(KEY_REMINDERS, arr.toString()).apply()
    }

    var welcomeSeen: Boolean
        get() = prefs.getBoolean(KEY_WELCOME_SEEN, false)
        set(value) {
            prefs.edit().putBoolean(KEY_WELCOME_SEEN, value).apply()
        }

    /** True once we have asked for the "Alarms & reminders" special access. */
    var exactAsked: Boolean
        get() = prefs.getBoolean(KEY_EXACT_ASKED, false)
        set(value) {
            prefs.edit().putBoolean(KEY_EXACT_ASKED, value).apply()
        }

    /** True once we have asked for the Android 13+ notification permission. */
    var notifAsked: Boolean
        get() = prefs.getBoolean(KEY_NOTIF_ASKED, false)
        set(value) {
            prefs.edit().putBoolean(KEY_NOTIF_ASKED, value).apply()
        }

    private fun videosDir(): File = File(appContext.filesDir, "videos").apply { mkdirs() }

    fun videoFile(id: String): File = File(videosDir(), "$id.mp4")

    fun pendingVideoFile(): File = File(appContext.cacheDir, "pending-video.mp4")

    fun deleteVideo(id: String) {
        try {
            videoFile(id).delete()
        } catch (_: Exception) {
        }
    }

    fun clearVideos() {
        try {
            videosDir().listFiles()?.forEach { it.delete() }
            pendingVideoFile().delete()
        } catch (_: Exception) {
        }
    }

    private fun audiosDir(): File = File(appContext.filesDir, "audios").apply { mkdirs() }

    fun audioFile(id: String): File = File(audiosDir(), "$id.m4a")

    fun pendingAudioFile(): File = File(appContext.cacheDir, "pending-audio.m4a")

    fun deleteAudio(id: String) {
        try {
            audioFile(id).delete()
        } catch (_: Exception) {
        }
    }

    fun clearAudios() {
        try {
            audiosDir().listFiles()?.forEach { it.delete() }
            pendingAudioFile().delete()
        } catch (_: Exception) {
        }
    }

    /** Telegram bot token: stored only in app-private secret prefs, never logged. */
    var caregiverTelegramToken: String
        get() = secretPrefs.getString(KEY_TELEGRAM_TOKEN, "") ?: ""
        set(value) {
            secretPrefs.edit().putString(KEY_TELEGRAM_TOKEN, value.trim()).apply()
        }

    data class CaregiverStatus(val ok: Boolean, val channel: String, val atMillis: Long, val reason: String = "")

    fun recordCaregiverStatus(ok: Boolean, channel: String, atMillis: Long = System.currentTimeMillis(), reason: String = "") {
        prefs.edit()
            .putString("nseet.cgStatusReason.v1", reason)
            .putBoolean(KEY_CG_STATUS_OK, ok)
            .putString(KEY_CG_STATUS_CHANNEL, channel)
            .putLong(KEY_CG_STATUS_AT, atMillis)
            .apply()
    }

    fun loadCaregiverStatus(): CaregiverStatus? {
        val at = prefs.getLong(KEY_CG_STATUS_AT, 0L)
        if (at <= 0L) return null
        return CaregiverStatus(
            ok = prefs.getBoolean(KEY_CG_STATUS_OK, false),
            channel = prefs.getString(KEY_CG_STATUS_CHANNEL, "") ?: "",
            atMillis = at,
            reason = prefs.getString("nseet.cgStatusReason.v1", "") ?: "",
        )
    }

    /** Monotonic counter used to give untitled reminders distinct numbers. */
    fun nextTaskNumber(): Int {
        val n = prefs.getInt(KEY_TASK_SEQ, 0) + 1
        prefs.edit().putInt(KEY_TASK_SEQ, n).apply()
        return n
    }

    fun newId(now: Long = System.currentTimeMillis()): String =
        "r" + java.lang.Long.toString(now, 36) + "-" + UUID.randomUUID().toString().take(8)

    companion object {
        const val KEY_SETTINGS = "nseet.settings.v1"
        const val KEY_REMINDERS = "nseet.reminders.v1"
        const val KEY_WELCOME_SEEN = "nseet.welcome.v1"
        const val KEY_EXACT_ASKED = "nseet.exactAsked.v1"
        const val KEY_NOTIF_ASKED = "nseet.notifAsked.v1"
        const val KEY_TASK_SEQ = "nseet.taskSeq.v1"
        private const val KEY_TELEGRAM_TOKEN = "nseet.telegramBotToken.v1"
        private const val KEY_CG_STATUS_OK = "nseet.cgStatusOk.v1"
        private const val KEY_CG_STATUS_CHANNEL = "nseet.cgStatusChannel.v1"
        const val KEY_CG_STATUS_AT = "nseet.cgStatusAt.v1"
    }
}
