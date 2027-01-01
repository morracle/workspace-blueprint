package com.nseet.app

import android.content.Context
import android.os.Build
import android.util.Log
import org.json.JSONArray
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * On-device diagnostic log.
 *
 * Why this exists: ordinary users cannot use `adb logcat`, and on modern
 * Android an app cannot read other apps' logs. This logger keeps a small,
 * rotating, app-private event/error trail in `filesDir/logs/nseet-log.txt`,
 * captures uncaught crashes with their stack traces, and can assemble a
 * shareable report (device/app info + settings + reminders + the log) that
 * the user sends through the system share sheet.
 *
 * The logger must never crash the app: every disk operation is guarded.
 */
object AppLog {
    private const val TAG = "Nseet"
    private const val LOG_DIR = "logs"
    private const val LOG_FILE = "nseet-log.txt"
    private const val BACKUP_FILE = "nseet-log.txt.1"
    private const val REPORT_DIR = "shared"
    private const val MAX_LOG_BYTES = 256L * 1024L

    private val timestamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.US)
    private val writeLock = Any()

    @Volatile
    private var appContext: Context? = null

    /** Idempotent; call once from BaseActivity.onCreate. */
    fun init(context: Context) {
        if (appContext != null) return
        appContext = context.applicationContext
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            try {
                e("CRASH", "Uncaught exception on thread '${thread.name}'", throwable)
            } catch (_: Throwable) {
                // Logging must not interfere with the default crash flow.
            }
            previous?.uncaughtException(thread, throwable)
        }
        i("AppLog", "diagnostic logger initialized")
    }

    fun d(tag: String, message: String) = write(Log.DEBUG, "D", tag, message, null)
    fun i(tag: String, message: String) = write(Log.INFO, "I", tag, message, null)
    fun w(tag: String, message: String, t: Throwable? = null) = write(Log.WARN, "W", tag, message, t)
    fun e(tag: String, message: String, t: Throwable? = null) = write(Log.ERROR, "E", tag, message, t)

    private fun write(level: Int, marker: String, tag: String, message: String, t: Throwable?) {
        val body = if (t != null) "$message\n${stackTrace(t)}" else message
        // Always mirror to logcat (helps adb testing); this cannot throw.
        try {
            Log.println(level, tag, body)
        } catch (_: Throwable) {
        }
        val ctx = appContext ?: return
        try {
            val line = "${timestamp.format(Date())} $marker/$tag: $body\n"
            synchronized(writeLock) {
                val dir = File(ctx.filesDir, LOG_DIR).apply { mkdirs() }
                val file = File(dir, LOG_FILE)
                if (file.exists() && file.length() > MAX_LOG_BYTES) {
                    val backup = File(dir, BACKUP_FILE)
                    if (backup.exists()) backup.delete()
                    file.renameTo(backup)
                }
                file.appendText(line)
            }
        } catch (_: Throwable) {
            // Never let diagnostics break the app.
        }
    }

    private fun stackTrace(t: Throwable): String {
        val sw = StringWriter()
        t.printStackTrace(PrintWriter(sw))
        return sw.toString()
    }

    /**
     * Builds the shareable plain-text report inside `filesDir/shared/` and
     * returns the file. The custom [LogShareProvider] exposes it to the share
     * target via a content:// URI.
     */
    fun buildReport(context: Context): File {
        init(context)
        val ctx = context.applicationContext
        val store = Store(ctx)

        val settingsText = runCatching { store.loadSettings().toJson().toString(2) }
            .getOrElse { "<settings unavailable: ${it.message}>" }

        val remindersText = runCatching {
            val list = store.loadReminders()
            val arr = JSONArray()
            list.forEach { arr.put(it.toJson()) }
            arr.toString(2)
        }.getOrElse { "<reminders unavailable: ${it.message}>" }

        val logText = runCatching {
            val f = File(File(ctx.filesDir, LOG_DIR), LOG_FILE)
            if (f.exists()) f.readText() else "(no event log yet)"
        }.getOrElse { "<log unreadable: ${it.message}>" }

        val backupText = runCatching {
            val f = File(File(ctx.filesDir, LOG_DIR), BACKUP_FILE)
            if (f.exists()) "\n----- previous log -----\n" + f.readText() else ""
        }.getOrDefault("")

        val report = buildString {
            appendLine("Nseet (نسيت) — diagnostic / data log")
            appendLine("Generated: ${timestamp.format(Date())}")
            appendLine("App version: ${appVersion(ctx)}")
            appendLine("Android: ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
            appendLine("Device: ${Build.MANUFACTURER} ${Build.BRAND} ${Build.MODEL}")
            appendLine("Locale: ${Locale.getDefault()}")
            appendLine()
            appendLine("===== Settings =====")
            appendLine(settingsText)
            appendLine()
            appendLine("===== Reminders =====")
            appendLine(remindersText)
            appendLine()
            appendLine("===== Event / error log =====")
            append(logText)
            append(backupText)
        }

        val dir = File(ctx.filesDir, REPORT_DIR).apply { mkdirs() }
        // Remove older reports so the share folder does not grow without bound.
        dir.listFiles()?.forEach { old ->
            if (old.name.startsWith("nseet-diagnostic-")) old.delete()
        }
        val out = File(dir, "nseet-diagnostic-${System.currentTimeMillis()}.txt")
        out.writeText(report)
        return out
    }

    private fun appVersion(context: Context): String = runCatching {
        val info = context.packageManager.getPackageInfo(context.packageName, 0)
        val code = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) info.longVersionCode else @Suppress("DEPRECATION") info.versionCode.toLong()
        "${info.versionName} ($code)"
    }.getOrDefault("unknown")
}
