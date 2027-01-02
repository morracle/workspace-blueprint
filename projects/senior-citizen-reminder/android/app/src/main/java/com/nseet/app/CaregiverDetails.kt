package com.nseet.app

import android.content.Context
import java.security.MessageDigest

/** Pure text for the consent preview and for delivery failures. Never includes the bot token. */
object CaregiverDetails {
    data class Preview(
        val destinations: List<String>,
        val message: String,
        val example: Boolean,
    )

    fun preview(
        reminders: List<Reminder>,
        lang: String,
        telegram: Boolean,
        chatId: String,
        ntfy: Boolean,
        topic: String,
        now: Long = System.currentTimeMillis(),
    ): Preview {
        val destinations = ArrayList<String>()
        if (telegram) {
            destinations.add(
                if (lang == "ar") "تيليغرام · محادثة " + chatId.trim() + " (عبر بوت تيليغرام الخاص بك)"
                else "Telegram chat " + chatId.trim() + " (via your Telegram bot)",
            )
        }
        if (ntfy) destinations.add("ntfy · https://ntfy.sh/" + topic.trim())
        val r = activeReminders(reminders).firstOrNull { !it.fired }
        val text = if (r != null) {
            CaregiverAlert.message(r.task, CaregiverAlert.formatTime(r.dueAt), lang)
        } else {
            val sample = if (lang == "ar") "تذكير 1" else "Reminder 1"
            CaregiverAlert.message(sample, CaregiverAlert.formatTime(now), lang)
        }
        return Preview(destinations, text, r == null)
    }

    fun reason(result: CaregiverAlert.DeliveryResult): String {
        if (result.ok) return ""
        return when {
            result.error == "missing_config" || result.error == "invalid_topic" || result.error == "no_channel" -> "config"
            result.error == "needs_preview" -> "preview"
            result.error == "scheduling" -> "scheduling"
            result.httpCode == 401 || result.httpCode == 403 -> "auth"
            result.httpCode == 400 || result.httpCode == 404 -> "destination"
            result.httpCode == 429 -> "rate"
            result.httpCode >= 300 -> "server"
            result.error in listOf("UnknownHostException", "ConnectException", "NoRouteToHostException", "SocketException", "offline") -> "offline"
            result.error == "SocketTimeoutException" -> "timeout"
            result.error?.startsWith("SSL") == true -> "secure"
            else -> "unknown"
        }
    }

    fun status(ok: Boolean, reason: String, lang: String): String {
        if (ok) return if (lang == "ar") "تم إرسال آخر تنبيه" else "Last alert sent"
        val ar = lang == "ar"
        val why = when (reason) {
            "offline" -> if (ar) "لا يوجد اتصال بالإنترنت" else "no internet"
            "timeout" -> if (ar) "انتهت مهلة الاتصال" else "the connection timed out"
            "auth" -> if (ar) "تم رفض رمز البوت أو صلاحية الوصول" else "access was denied; check the bot token"
            "destination" -> if (ar) "المحادثة أو العنوان غير صحيح" else "the chat or destination is incorrect"
            "rate" -> if (ar) "طلبات كثيرة؛ حاول لاحقاً" else "too many requests; try again later"
            "server" -> if (ar) "الخدمة لم تقبل التنبيه" else "the service rejected the alert"
            "config" -> if (ar) "إعدادات الإرسال غير مكتملة" else "delivery settings are incomplete"
            "preview" -> if (ar) "تغيّرت الوجهة؛ أوقف القناة وفعّلها مجدداً لتأكيدها" else "the destination changed; turn the channel off and on to confirm it"
            "scheduling" -> if (ar) "تعذّر جدولة التنبيه" else "the alert could not be scheduled"
            "secure" -> if (ar) "تعذّر إنشاء اتصال آمن" else "a secure connection could not be made"
            else -> if (ar) "تعذّر إرسال التنبيه" else "the alert could not be sent"
        }
        return if (ar) "فشل آخر تنبيه: $why" else "Last alert failed: $why"
    }

    /** Keep a failure visible even if another channel succeeds during the same alert. */
    fun combined(results: List<Pair<String, CaregiverAlert.DeliveryResult>>): Pair<String, CaregiverAlert.DeliveryResult>? =
        results.firstOrNull { !it.second.ok } ?: results.lastOrNull()

    fun fingerprint(kind: String, destination: String): String {
        val data = kind.length.toString() + ":" + kind + destination.trim()
        val bytes = MessageDigest.getInstance("SHA-256").digest(data.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it.toInt() and 0xff) }
    }
}

/** Remembers which destination the user confirmed in the preview. */
object CaregiverConsent {
    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences("nseet_caregiver_consent", Context.MODE_PRIVATE)

    fun telegramKey(token: String, chatId: String) = CaregiverDetails.fingerprint("telegram:" + token.trim(), chatId)
    fun ntfyKey(topic: String) = CaregiverDetails.fingerprint("ntfy", topic)

    /** Preserve channels that were already enabled by an older version. */
    @Synchronized fun migrate(context: Context) {
        val p = prefs(context)
        if (p.getBoolean("initialized", false)) return
        val store = Store(context)
        val s = store.loadSettings()
        val e = p.edit().putBoolean("initialized", true)
        if (s.caregiverTelegramEnabled) e.putString("telegram", telegramKey(store.caregiverTelegramToken, s.caregiverTelegramChatId))
        if (s.caregiverNtfyEnabled) e.putString("ntfy", ntfyKey(s.caregiverNtfyTopic))
        e.commit()
    }

    fun approve(context: Context, channel: String, key: String) {
        migrate(context)
        prefs(context).edit().putString(channel, key).apply()
    }

    fun allowed(context: Context, channel: String, key: String): Boolean {
        migrate(context)
        return prefs(context).getString(channel, null) == key
    }
}
