package com.nseet.app

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import org.json.JSONObject

/** Pure undo state: media is kept until the six-second window ends without an undo. */
class UndoDeleteController(
    private val now: () -> Long,
    private val onFinalize: (Entry) -> Unit,
    private val onChange: (Entry?) -> Unit = {},
) {
    data class Entry(
        val reminder: Reminder,
        val index: Int,
        val deleteVideo: Boolean,
        val deleteAudio: Boolean,
        val expiresAt: Long,
    )

    var pending: Entry? = null
        private set

    fun begin(current: List<Reminder>, reminder: Reminder, deleteMedia: Boolean): Entry {
        finish()
        val plan = MediaDeletePolicy.plan(reminder, current.filter { it.id != reminder.id } + reminder, deleteMedia)
        val entry = Entry(
            reminder = reminder,
            index = current.indexOfFirst { it.id == reminder.id }.coerceAtLeast(0),
            deleteVideo = plan.video,
            deleteAudio = plan.audio,
            expiresAt = now() + WINDOW_MS,
        )
        pending = entry
        onChange(entry)
        return entry
    }

    fun undo(): Entry? {
        val entry = pending ?: return null
        if (now() >= entry.expiresAt) {
            finish()
            return null
        }
        pending = null
        onChange(null)
        return entry
    }

    fun expire() {
        val entry = pending ?: return
        if (now() >= entry.expiresAt) finish()
    }

    fun finish() {
        val entry = pending ?: return
        pending = null
        onFinalize(entry)
        onChange(null)
    }

    fun discard() {
        pending = null
        onChange(null)
    }

    companion object {
        const val WINDOW_MS = 6_000L

        fun restore(current: List<Reminder>, entry: Entry): MutableList<Reminder> {
            val out = ArrayList(current)
            val restored = entry.reminder
            if (out.any { it.id == restored.id }) return out
            out.add(entry.index.coerceIn(0, out.size), restored)
            if (restored.status == "active" && restored.colorSlot >= 0) {
                for (i in out.indices) {
                    val other = out[i]
                    if (other.id != restored.id && other.status == "active" && other.colorSlot == restored.colorSlot) {
                        val used = out.filter { it.status == "active" }.map { it.colorSlot }.toSet()
                        var free = 0
                        while (free in used) free++
                        out[i] = other.copy(colorSlot = free)
                    }
                }
            }
            return out
        }
    }
}

/** Process-wide undo, so recreating the home screen does not lose the undo window. */
object UndoDeletes {
    private val handler = Handler(Looper.getMainLooper())
    private var controller: UndoDeleteController? = null
    private var listener: (() -> Unit)? = null
    private var listenerOwner: Any? = null
    private val timer = Runnable {
        controller?.expire()
        val left = remaining()
        if (controller?.pending != null) startTimer(left)
    }

    fun init(context: Context): UndoDeleteController {
        controller?.let { return it }
        val app = context.applicationContext
        val prefs = app.getSharedPreferences("nseet_undo", Context.MODE_PRIVATE)
        val store = Store(app)
        fun deleteFiles(id: String, video: Boolean, audio: Boolean) {
            val exists = store.loadReminders().any { it.id == id }
            if (!exists) {
                if (video) store.deleteVideo(id)
                if (audio) store.deleteAudio(id)
            }
            AppLog.i("NseetMedia", "finalized delete " + id + " video=" + (video && !exists) + " audio=" + (audio && !exists))
        }
        // The process ended before the undo window closed: honour the original deletion.
        prefs.getString("pending", null)?.let { raw ->
            try {
                val o = JSONObject(raw)
                deleteFiles(o.getString("id"), o.optBoolean("video"), o.optBoolean("audio"))
            } catch (_: Exception) {
            }
            prefs.edit().remove("pending").commit()
        }
        lateinit var c: UndoDeleteController
        c = UndoDeleteController(
            now = { SystemClock.elapsedRealtime() },
            onFinalize = { e ->
                deleteFiles(e.reminder.id, e.deleteVideo, e.deleteAudio)
                prefs.edit().remove("pending").commit()
            },
            onChange = { e ->
                if (e != null && (e.deleteVideo || e.deleteAudio)) {
                    prefs.edit().putString(
                        "pending",
                        JSONObject().put("id", e.reminder.id).put("video", e.deleteVideo).put("audio", e.deleteAudio).toString(),
                    ).commit()
                } else {
                    prefs.edit().remove("pending").commit()
                }
                ReminderColors.reservedSlot =
                    if (e != null && e.reminder.status == "active") e.reminder.colorSlot else ReminderColors.NO_SLOT
                handler.removeCallbacks(timer)
                if (e != null) startTimer(UndoDeleteController.WINDOW_MS)
                listener?.invoke()
            },
        )
        controller = c
        return c
    }

    private fun startTimer(delay: Long) {
        handler.removeCallbacks(timer)
        handler.postDelayed(timer, delay.coerceAtLeast(1L))
    }

    fun pending(): UndoDeleteController.Entry? = controller?.pending

    private fun remaining(): Long =
        (controller?.pending?.expiresAt ?: 0L) - SystemClock.elapsedRealtime()

    fun observe(owner: Any, callback: () -> Unit) {
        listenerOwner = owner
        listener = callback
    }

    fun unobserve(owner: Any) {
        if (listenerOwner === owner) {
            listenerOwner = null
            listener = null
        }
    }

    fun undo(context: Context): Reminder? {
        val c = init(context)
        val entry = c.undo() ?: return null
        val store = Store(context)
        val restored = UndoDeleteController.restore(store.loadReminders(), entry)
        store.saveReminders(restored)
        val r = restored.first { it.id == entry.reminder.id }
        if (r.status == "active") {
            if (!r.fired) ReminderScheduler.schedule(context, r)
            else CaregiverAlert.onFired(context, r)
        }
        return r
    }
}
