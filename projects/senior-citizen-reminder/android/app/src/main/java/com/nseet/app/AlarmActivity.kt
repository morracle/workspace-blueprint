package com.nseet.app

import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.ToneGenerator
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

/**
 * Full-screen "Time to check" alarm. Shown by ReminderReceiver (notification full-screen
 * intent / direct start) or by MainActivity's tick. Plays the feedback chosen in Settings:
 * chime + vibration, spoken words, everything plus video, or chime only.
 */
class AlarmActivity : BaseActivity() {
    private var reminderId: String? = null
    private var tone: ToneGenerator? = null
    private var voicePlayer: MediaPlayer? = null
    private val handler = Handler(Looper.getMainLooper())
    private var beepsLeft = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ReminderScheduler.cancelNotification(this)

        // Show over the lock screen and keep the screen on while the alarm is visible.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                    WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON,
            )
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        reminderId = intent.getStringExtra(ReminderScheduler.EXTRA_ID)
        val reminders = store.loadReminders()
        val reminder = reminders.firstOrNull { it.id == reminderId && it.status == "active" }
        if (reminder == null) {
            finish()
            return
        }
        // Mark as fired so the app's tick loop does not open the alarm repeatedly.
        if (!reminder.fired) {
            val fired = reminder.copy(fired = true)
            store.saveReminders(reminders.map { if (it.id == fired.id) fired else it })
        }
        buildUi(reminder)
        playFeedback(reminder)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        val next = intent.getStringExtra(ReminderScheduler.EXTRA_ID)
        if (next != null && next != reminderId) {
            stopAlert()
            reminderId = next
            recreate()
        }
    }

    private fun buildUi(reminder: Reminder) {
        val root = FrameLayout(this).apply { background = GlowDrawable(palette) }
        val scroll = ScrollView(this).apply {
            isFillViewport = true
            layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
        }
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(16f), dp(28f), dp(16f), dp(32f))
        }
        scroll.addView(col, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT))
        root.addView(scroll)
        // Make the whole screen talk to TalkBack / read-aloud as the alarm dialog.
        root.contentDescription = s(R.string.alarm_title)
        setContentView(root)

        val card = card(radiusDp = 28f, borderColor = ReminderColors.colorForSlot(reminder.colorSlot, palette.isLight), strokeDp = 4f)
        card.gravity = Gravity.CENTER_HORIZONTAL
        col.addView(card)

        val iconWrap = FrameLayout(this).apply {
            background = Ui.oval(this@AlarmActivity, palette.goldSoft, 3f, palette.gold)
            layoutParams = LinearLayout.LayoutParams(dp(108f), dp(108f))
        }
        iconWrap.addView(icon(R.drawable.ic_alarm, 56f, palette.gold).apply {
            layoutParams = FrameLayout.LayoutParams(dp(56f), dp(56f), Gravity.CENTER)
        })
        card.addView(iconWrap)

        val title = tv(s(R.string.alarm_title), 1.55f, true, palette.ink, Gravity.CENTER).apply {
            layoutParams = lp(top = 18f)
        }
        card.addView(title)
        card.addView(pill(
            s(R.string.alarm_due, formatDuration(reminder.minutes, lang)),
            palette.goldSoft,
            palette.gold,
            palette.gold,
            1.0f,
        ).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            ).apply {
                topMargin = dp(12f)
                gravity = Gravity.CENTER_HORIZONTAL
            }
        })
        card.addView(tv(reminder.task, 2.05f, true, palette.ink, Gravity.CENTER).apply {
            layoutParams = lp(top = 16f, bottom = 8f)
            textDirection = View.TEXT_DIRECTION_FIRST_STRONG
            setLineSpacing(0f, 1.15f)
        })

        gap(card, 16f)

        if (reminder.hasAudio) {
            val playNote = hugeButton("▶  " + s(R.string.btn_playVoice), Btn.PERI) {
                playVoiceNote(reminder, loop = false, replaceAlarm = true)
                readAloud(s(R.string.btn_playVoice))
            }
            card.addView(playNote, lp(bottom = 12f))
        }
        if (reminder.hasVideo) {
            val watch = hugeButton("▶  " + s(R.string.btn_watchVideo), Btn.PERI) { openVideo(reminder) }
            card.addView(watch, lp(bottom = 12f))
        }
        val done = hugeButton(s(R.string.btn_done), Btn.PRIMARY) { finishWithDone(reminder) }
        done.minimumHeight = dp(tapDp + 24f)
        card.addView(done, lp(bottom = 12f))
        val snooze = hugeButton(s(R.string.btn_snooze), Btn.GLASS) { finishWithSnooze(reminder) }
        card.addView(snooze)

        readAloud(s(R.string.alarm_spoken, reminder.task))
    }

    private fun finishWithDone(reminder: Reminder) {
        val reminders = store.loadReminders()
        store.saveReminders(reminders.map { if (it.id == reminder.id) markDone(it) else it })
        ReminderScheduler.cancel(this, reminder.id)
        ReminderScheduler.cancelNotification(this)
        Toast.makeText(applicationContext, s(R.string.toast_reminderDone, reminder.task), Toast.LENGTH_SHORT).show()
        stopAlert()
        finish()
    }

    private fun finishWithSnooze(reminder: Reminder) {
        val reminders = store.loadReminders()
        var updated: Reminder? = null
        val next = reminders.map {
            if (it.id == reminder.id) {
                snoozeReminder(it).also { s -> updated = s }
            } else {
                it
            }
        }
        store.saveReminders(next)
        updated?.let { ReminderScheduler.schedule(this, it) }
        Toast.makeText(applicationContext, s(R.string.toast_reminderSnoozed), Toast.LENGTH_SHORT).show()
        stopAlert()
        finish()
    }

    // ---------------------------------------------------------------- feedback

    private fun playFeedback(reminder: Reminder) {
        val mode = settings.feedbackMode
        val channels = FeedbackPolicy.forAlarm(mode)

        if (channels.chime) startChime()
        if (channels.vibration) vibratePattern()
        if (reminder.hasAudio) {
            // The recorded voice note is the message: loop it as the alarm sound
            // instead of reading the (possibly auto-numbered) title aloud.
            playVoiceNote(reminder, loop = true, replaceAlarm = false)
        } else if (channels.speech) {
            speak(s(R.string.alarm_spoken, reminder.task))
        }
        if (mode == "both_video" && reminder.hasVideo) {
            handler.postDelayed({ if (!isFinishing) openVideo(reminder) }, 350L)
        }
    }

    private fun playVoiceNote(reminder: Reminder, loop: Boolean, replaceAlarm: Boolean) {
        stopVoiceNote()
        val file = store.audioFile(reminder.id)
        if (!file.exists()) return
        if (replaceAlarm) {
            // Manual replay: silence the repeating alarm chime/vibration first.
            handler.removeCallbacksAndMessages(null)
            try {
                tone?.stopTone()
                tone?.release()
            } catch (_: Exception) {
            }
            tone = null
            beepsLeft = 0
            stopSpeaking()
        }
        try {
            val mp = MediaPlayer()
            mp.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(if (loop) AudioAttributes.USAGE_ALARM else AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build(),
            )
            mp.setDataSource(file.absolutePath)
            mp.isLooping = loop
            mp.setOnErrorListener { _, _, _ ->
                stopVoiceNote()
                true
            }
            mp.prepare()
            mp.start()
            voicePlayer = mp
        } catch (e: Exception) {
            AppLog.e("Alarm", "voice note playback failed", e)
            stopVoiceNote()
        }
    }

    private fun stopVoiceNote() {
        val mp = voicePlayer
        voicePlayer = null
        if (mp != null) {
            try {
                if (mp.isPlaying) mp.stop()
            } catch (_: Exception) {
            }
            try {
                mp.release()
            } catch (_: Exception) {
            }
        }
    }

    private fun startChime() {
        try {
            tone = ToneGenerator(AudioManager.STREAM_ALARM, 92)
        } catch (_: Exception) {
            tone = null
            return
        }
        beepsLeft = 6
        alarmBeep()
    }

    private fun alarmBeep() {
        if (beepsLeft <= 0 || isFinishing) return
        beepsLeft--
        try {
            tone?.startTone(ToneGenerator.TONE_PROP_BEEP2, 450)
        } catch (_: Exception) {
        }
        handler.postDelayed({ alarmBeep() }, 850L)
    }

    private fun vibratePattern() {
        try {
            val vibrator = getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            val pattern = longArrayOf(0L, 700L, 250L, 700L, 250L, 700L)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createWaveform(pattern, -1))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(pattern, -1)
            }
        } catch (_: Exception) {
        }
    }

    private fun stopAlert() {
        handler.removeCallbacksAndMessages(null)
        try {
            tone?.stopTone()
            tone?.release()
        } catch (_: Exception) {
        }
        tone = null
        stopVoiceNote()
        stopSpeaking()
        try {
            val vibrator = getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            vibrator.cancel()
        } catch (_: Exception) {
        }
    }

    override fun onDestroy() {
        stopAlert()
        super.onDestroy()
    }

    companion object {
        fun launch(context: Context, id: String) {
            try {
                context.startActivity(ReminderScheduler.alarmActivityIntent(context, id))
            } catch (_: Exception) {
            }
        }
    }
}
