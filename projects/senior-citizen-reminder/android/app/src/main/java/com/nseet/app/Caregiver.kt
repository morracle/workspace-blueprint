package com.nseet.app

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.Uri
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.URL
import java.security.SecureRandom
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.net.ssl.HttpsURLConnection

/**
 * Optional online caregiver alerts (Telegram bot + ntfy push). Off by default.
 *
 * When enabled and a fired reminder is still not acknowledged after [Settings.caregiverDelayMin]
 * minutes, sends a free HTTPS alert over Telegram and/or ntfy directly from the phone with no
 * cloud service or SMS charges. Never sends anything while [Settings.caregiverEnabled] is false,
 * and never logs the Telegram bot token.
 */
object CaregiverAlert {
    const val ACTION_CHECK = "com.nseet.app.action.CAREGIVER_CHECK"
    const val EXTRA_ID = "reminderId"
    const val MIN_NTFY_TOPIC_LENGTH = 20
    private const val KEY_SENT = "nseet.caregiverSent.v1"
    private const val TOPIC_ALPHABET = "abcdefghjkmnpqrstuvwxyz23456789"
    private val rng = SecureRandom()

    data class SendPlan(
        val sendTelegram: Boolean,
        val sendNtfy: Boolean,
    ) {
        val any: Boolean get() = sendTelegram || sendNtfy
    }

    data class TelegramRequest(val url: String, val jsonBody: String)
    data class NtfyRequest(val url: String, val headers: Map<String, String>, val body: String)
    data class DeliveryResult(val ok: Boolean, val httpCode: Int, val error: String? = null)

    /** Pure timing rule: missed when enabled, fired, still active, and N minutes have passed since it was due. */
    fun shouldAlert(enabled: Boolean, reminder: Reminder, now: Long, delayMin: Int, alreadyHandled: Boolean): Boolean {
        if (!enabled || alreadyHandled) return false
        if (reminder.status != "active" || !reminder.fired) return false
        return now >= reminder.dueAt + delayMin * 60_000L
    }

    /** Pure send-policy decision: never sends anything while the master toggle is off. */
    fun decideSendPlan(
        enabled: Boolean,
        telegramEnabled: Boolean,
        telegramToken: String,
        telegramChatId: String,
        ntfyEnabled: Boolean,
        ntfyTopic: String,
    ): SendPlan {
        if (!enabled) return SendPlan(sendTelegram = false, sendNtfy = false)
        val tg = telegramEnabled && telegramToken.trim().isNotEmpty() && telegramChatId.trim().isNotEmpty()
        val ntfy = ntfyEnabled && ntfyTopic.trim().length >= MIN_NTFY_TOPIC_LENGTH
        return SendPlan(sendTelegram = tg, sendNtfy = ntfy)
    }

    /** When the check for this reminder should run. */
    fun checkAt(reminder: Reminder, delayMin: Int): Long = reminder.dueAt + delayMin * 60_000L

    fun message(task: String, lang: String): String =
        if (lang == "ar") "تنبيه من نسيت: لم يتم تأكيد التذكير «$task» بعد."
        else "Nseet alert: the reminder \"$task\" has not been acknowledged yet."

    fun message(task: String, timeText: String, lang: String): String =
        if (lang == "ar") "تنبيه من نسيت: لم يتم تأكيد التذكير «$task» (موعده $timeText) بعد."
        else "Nseet alert: the reminder \"$task\" (due at $timeText) has not been acknowledged yet."

    fun testMessage(lang: String): String =
        if (lang == "ar") "تنبيه تجريبي من نسيت: إشعارات مقدّم الرعاية تعمل بشكل صحيح."
        else "Nseet test alert: caregiver notifications are working."

    fun formatTime(millis: Long): String =
        SimpleDateFormat("HH:mm", Locale.US).format(Date(millis))

    /** Generates a private random ntfy topic (30 chars, >= 20 chars). */
    fun generateNtfyTopic(): String = buildString(30) {
        append("nseet-")
        repeat(24) {
            append(TOPIC_ALPHABET[rng.nextInt(TOPIC_ALPHABET.length)])
        }
    }

    fun buildTelegramRequest(token: String, chatId: String, text: String): TelegramRequest {
        val body = JSONObject().apply {
            put("chat_id", chatId.trim())
            put("text", text)
        }.toString()
        return TelegramRequest(
            url = "https://api.telegram.org/bot${token.trim()}/sendMessage",
            jsonBody = body,
        )
    }

    fun buildTelegramGetUpdatesUrl(token: String): String =
        "https://api.telegram.org/bot${token.trim()}/getUpdates?limit=20"

    /** Extracts the most recent chat ID from a Telegram getUpdates JSON response. */
    fun parseChatIdFromUpdates(jsonText: String): String? {
        return try {
            val root = JSONObject(jsonText)
            if (!root.optBoolean("ok", false)) return null
            val arr = root.optJSONArray("result") ?: return null
            for (i in arr.length() - 1 downTo 0) {
                val item = arr.optJSONObject(i) ?: continue
                val chat = item.optJSONObject("message")?.optJSONObject("chat")
                    ?: item.optJSONObject("my_chat_member")?.optJSONObject("chat")
                    ?: item.optJSONObject("channel_post")?.optJSONObject("chat")
                if (chat != null && chat.has("id")) {
                    return chat.getLong("id").toString()
                }
            }
            null
        } catch (_: Exception) {
            null
        }
    }

    fun buildNtfyRequest(topic: String, title: String, text: String): NtfyRequest =
        NtfyRequest(
            url = "https://ntfy.sh/${topic.trim()}",
            headers = mapOf(
                "Title" to title,
                "Priority" to "high",
                "Content-Type" to "text/plain; charset=utf-8",
            ),
            body = text,
        )

    // ---------------------------------------------------------------- HTTPS delivery (background)

    fun sendTelegram(token: String, chatId: String, text: String): DeliveryResult {
        if (token.isBlank() || chatId.isBlank()) return DeliveryResult(false, 0, "missing_config")
        val req = buildTelegramRequest(token, chatId, text)
        return postWithRetry(
            urlString = req.url,
            headers = mapOf("Content-Type" to "application/json; charset=utf-8"),
            body = req.jsonBody,
            channel = "Telegram",
        )
    }

    fun sendNtfy(topic: String, text: String): DeliveryResult {
        if (topic.trim().length < MIN_NTFY_TOPIC_LENGTH) return DeliveryResult(false, 0, "invalid_topic")
        val req = buildNtfyRequest(topic, "Nseet Caregiver Alert", text)
        return postWithRetry(
            urlString = req.url,
            headers = req.headers,
            body = req.body,
            channel = "ntfy",
        )
    }

    fun findTelegramChatId(token: String): Pair<String?, Int> {
        if (token.isBlank()) return null to 0
        var conn: HttpsURLConnection? = null
        return try {
            conn = (URL(buildTelegramGetUpdatesUrl(token)).openConnection() as HttpsURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8_000
                readTimeout = 10_000
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.use { BufferedReader(InputStreamReader(it, Charsets.UTF_8)).readText() } ?: ""
            if (code in 200..299) {
                parseChatIdFromUpdates(text) to code
            } else {
                AppLog.w("NseetCaregiver", "Telegram getUpdates HTTP $code")
                null to code
            }
        } catch (e: Exception) {
            AppLog.w("NseetCaregiver", "Telegram getUpdates failed: " + e.javaClass.simpleName)
            null to 0
        } finally {
            conn?.disconnect()
        }
    }

    private fun postWithRetry(
        urlString: String,
        headers: Map<String, String>,
        body: String,
        channel: String,
    ): DeliveryResult {
        var last = DeliveryResult(false, 0, "not_attempted")
        for (attempt in 1..2) {
            last = postOnce(urlString, headers, body, channel)
            if (last.ok) return last
            // Don't retry client errors (e.g. 400/401/403/404 invalid token/chat)
            if (last.httpCode in 400..499) return last
            if (attempt == 1) {
                try {
                    Thread.sleep(2_000L)
                } catch (_: InterruptedException) {
                    break
                }
            }
        }
        return last
    }

    private fun postOnce(
        urlString: String,
        headers: Map<String, String>,
        body: String,
        channel: String,
    ): DeliveryResult {
        var conn: HttpsURLConnection? = null
        return try {
            conn = (URL(urlString).openConnection() as HttpsURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                connectTimeout = 8_000
                readTimeout = 10_000
                for ((k, v) in headers) setRequestProperty(k, v)
            }
            val bytes = body.toByteArray(Charsets.UTF_8)
            conn.setFixedLengthStreamingMode(bytes.size)
            conn.outputStream.use { it.write(bytes) }
            val code = conn.responseCode
            val ok = code in 200..299
            if (ok) {
                AppLog.i("NseetCaregiver", "$channel alert sent (HTTP $code)")
                DeliveryResult(true, code)
            } else {
                AppLog.w("NseetCaregiver", "$channel alert failed (HTTP $code)")
                DeliveryResult(false, code, "http_$code")
            }
        } catch (e: Exception) {
            // Never log e.message directly for Telegram because URL exceptions can contain the URL/token.
            AppLog.w("NseetCaregiver", "$channel alert error: " + e.javaClass.simpleName)
            DeliveryResult(false, 0, e.javaClass.simpleName)
        } finally {
            conn?.disconnect()
        }
    }

    // ---------------------------------------------------------------- scheduling & triggers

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
            Store(context).recordCaregiverStatus(false, "Caregiver", reason = "scheduling")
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

    fun check(context: Context, id: String, onFinished: (() -> Unit)? = null) {
        val appCtx = context.applicationContext
        val store = Store(appCtx)
        val settings = store.loadSettings()
        val reminder = store.loadReminders().firstOrNull { it.id == id }
        if (reminder == null) {
            onFinished?.invoke()
            return
        }
        val sent = sentMap(appCtx)
        val already = sent.optBoolean(sentKey(reminder), false)
        if (!shouldAlert(settings.caregiverEnabled, reminder, System.currentTimeMillis(), settings.caregiverDelayMin, already)) {
            AppLog.i("NseetCaregiver", "no alert for " + id + " (enabled=" + settings.caregiverEnabled + ", status=" + reminder.status + ", fired=" + reminder.fired + ", sent=" + already + ")")
            onFinished?.invoke()
            return
        }
        val token = store.caregiverTelegramToken
        val plan = decideSendPlan(
            enabled = settings.caregiverEnabled,
            telegramEnabled = settings.caregiverTelegramEnabled,
            telegramToken = token,
            telegramChatId = settings.caregiverTelegramChatId,
            ntfyEnabled = settings.caregiverNtfyEnabled,
            ntfyTopic = settings.caregiverNtfyTopic,
        )
        if (!plan.any) {
            AppLog.i("NseetCaregiver", "missed reminder " + id + " but no online channel configured")
            store.recordCaregiverStatus(false, "Caregiver", reason = "config")
            onFinished?.invoke()
            return
        }

        // Mark handled immediately to prevent duplicate sends.
        sent.put(sentKey(reminder), true)
        appCtx.getSharedPreferences("nseet", Context.MODE_PRIVATE).edit().putString(KEY_SENT, sent.toString()).apply()

        val text = message(reminder.task, formatTime(reminder.dueAt), settings.lang)
        Thread {
            try {
                val results = ArrayList<Pair<String, DeliveryResult>>()
                if (plan.sendTelegram) {
                    results.add("Telegram" to deliverTelegram(appCtx, token, settings.caregiverTelegramChatId, text))
                }
                if (plan.sendNtfy) {
                    results.add("ntfy" to deliverNtfy(appCtx, settings.caregiverNtfyTopic, text))
                }
                CaregiverDetails.combined(results)?.let { (channel, res) ->
                    store.recordCaregiverStatus(res.ok, channel, reason = CaregiverDetails.reason(res))
                }
            } catch (e: Exception) {
                AppLog.w("NseetCaregiver", "alert error: " + e.javaClass.simpleName)
                store.recordCaregiverStatus(false, "Caregiver", reason = "unknown")
            } finally {
                onFinished?.invoke()
            }
        }.start()
    }

    private fun deliverTelegram(context: Context, token: String, chatId: String, text: String): DeliveryResult {
        if (!CaregiverConsent.allowed(context, "telegram", CaregiverConsent.telegramKey(token, chatId))) {
            return DeliveryResult(false, 0, "needs_preview")
        }
        return withConnectivity(context, sendTelegram(token, chatId, text))
    }

    private fun deliverNtfy(context: Context, topic: String, text: String): DeliveryResult {
        if (!CaregiverConsent.allowed(context, "ntfy", CaregiverConsent.ntfyKey(topic))) {
            return DeliveryResult(false, 0, "needs_preview")
        }
        return withConnectivity(context, sendNtfy(topic, text))
    }

    private fun withConnectivity(context: Context, result: DeliveryResult): DeliveryResult {
        if (result.ok || result.httpCode != 0) return result
        return try {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as android.net.ConnectivityManager
            val network = cm.activeNetwork
            val caps = if (network != null) cm.getNetworkCapabilities(network) else null
            if (caps == null || !caps.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET)) {
                result.copy(error = "offline")
            } else result
        } catch (_: Exception) {
            result
        }
    }

    fun sendTestTelegramAsync(context: Context, onResult: (DeliveryResult) -> Unit) {
        val appCtx = context.applicationContext
        val store = Store(appCtx)
        val settings = store.loadSettings()
        val token = store.caregiverTelegramToken
        val chatId = settings.caregiverTelegramChatId
        val text = testMessage(settings.lang)
        Thread {
            val res = deliverTelegram(appCtx, token, chatId, text)
            store.recordCaregiverStatus(res.ok, "Telegram", reason = CaregiverDetails.reason(res))
            onResult(res)
        }.start()
    }

    fun sendTestNtfyAsync(context: Context, onResult: (DeliveryResult) -> Unit) {
        val appCtx = context.applicationContext
        val store = Store(appCtx)
        val settings = store.loadSettings()
        val topic = settings.caregiverNtfyTopic
        val text = testMessage(settings.lang)
        Thread {
            val res = deliverNtfy(appCtx, topic, text)
            store.recordCaregiverStatus(res.ok, "ntfy", reason = CaregiverDetails.reason(res))
            onResult(res)
        }.start()
    }
}

class CaregiverReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getStringExtra(CaregiverAlert.EXTRA_ID) ?: return
        val pending = goAsync()
        CaregiverAlert.check(context, id) {
            try {
                pending.finish()
            } catch (_: Exception) {
            }
        }
    }
}
