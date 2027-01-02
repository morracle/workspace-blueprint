package com.nseet.app

import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Toast
import android.widget.VideoView

/**
 * Full-screen "Time to check" alarm. Plays feedback strictly sequentially via
 * [AlarmSequencePolicy]: gentle vibration, clean glass chime (res/raw/alert_glass.ogg
 * at 0.75 player volume, leaving system volume untouched), then voice note, speech,
 * or video after the chime ends. Requests transient audio focus and releases it
 * afterwards, and repeats slowly every 30 s while undismissed.
 */
class AlarmActivity : BaseActivity() {
    private var reminderId: String? = null
    private var activeReminder: Reminder? = null
    private var chimePlayer: MediaPlayer? = null
    private var voicePlayer: MediaPlayer? = null
    private var focusRequest: AudioFocusRequest? = null
    private val handler = Handler(Looper.getMainLooper())
    private var sequenceToken = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ReminderScheduler.cancelNotification(this)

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
        activeReminder = reminder
        if (!reminder.fired) {
            val fired = reminder.copy(fired = true)
            store.saveReminders(reminders.map { if (it.id == fired.id) fired else it })
            activeReminder = fired
        }
        buildUi(reminder)
        startAlarmSequence(reminder)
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

    private var alarmVideoFrame: FrameLayout? = null
    private var alarmVideo: VideoView? = null
    private var alarmIcon: View? = null

    private fun buildUi(reminder: Reminder) {
        // A calm, static screen: no glass effects or decorative animation during an alarm.
        window.setWindowAnimations(0)
        @Suppress("DEPRECATION")
        overridePendingTransition(0, 0)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(palette.bg)
            setPadding(dp(16f), dp(20f), dp(16f), dp(16f))
        }
        val color = ReminderColors.colorForSlot(reminder.colorSlot, palette.isLight)
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            background = Ui.solid(this@AlarmActivity, palette.bg2, 24f, 3f, color)
            setPadding(dp(20f), dp(18f), dp(20f), dp(18f))
        }
        header.addView(tv(s(R.string.alarm_title), 1.1f, true, palette.inkSoft, Gravity.CENTER))
        val reminderText = ReminderLabels.name(reminder, lang)
        header.addView(tv(reminderText, 1.85f, true, palette.ink, Gravity.CENTER).apply {
            layoutParams = lp(top = 10f)
            textDirection = View.TEXT_DIRECTION_FIRST_STRONG
            setLineSpacing(0f, 1.15f)
            maxLines = 4
            ellipsize = android.text.TextUtils.TruncateAt.END
        })
        header.addView(tv(
            s(R.string.alarm_due, formatDuration(reminder.minutes, lang)),
            0.95f, false, palette.inkSoft, Gravity.CENTER,
        ).apply { layoutParams = lp(top = 10f) })
        root.addView(header, lp())

        val scroll = ScrollView(this).apply { isFillViewport = true }
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(0, dp(16f), 0, dp(12f))
        }
        scroll.addView(col, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT))
        root.addView(scroll, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))

        if (reminderText.length > 70) {
            col.addView(tv(reminderText, 1.2f, true, palette.ink, Gravity.CENTER).apply {
                layoutParams = lp(bottom = 16f)
                textDirection = View.TEXT_DIRECTION_FIRST_STRONG
            })
        }

        val iconWrap = FrameLayout(this).apply {
            background = Ui.oval(this@AlarmActivity, palette.bg2, 2f, palette.line)
            layoutParams = LinearLayout.LayoutParams(dp(88f), dp(88f))
        }
        iconWrap.addView(icon(R.drawable.ic_alarm, 44f, palette.inkSoft).apply {
            layoutParams = FrameLayout.LayoutParams(dp(44f), dp(44f), Gravity.CENTER)
        })
        alarmIcon = iconWrap
        col.addView(iconWrap)

        alarmVideoFrame = FrameLayout(this).apply {
            visibility = View.GONE
            layoutParams = lp()
        }
        col.addView(alarmVideoFrame)
        gap(col, 16f)

        if (reminder.hasAudio) {
            val playNote = button("▶  " + s(R.string.btn_playVoice), Btn.PERI) {
                playManualVoiceReplay(reminder)
            }
            col.addView(playNote, lp(bottom = 12f))
        }
        if (reminder.hasVideo) {
            val watch = button("▶  " + s(R.string.btn_watchVideo), Btn.PERI) {
                playAlarmVideo(reminder)
            }
            col.addView(watch, lp(bottom = 12f))
        }

        // Fixed footer: the same Done button is always at the very bottom, in every mode.
        val footer = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val snooze = button(s(R.string.btn_snooze), Btn.GHOST) { finishWithSnooze(reminder) }
        snooze.minimumHeight = dp(maxOf(56f, tapDp))
        footer.addView(snooze, lp(bottom = 8f))
        val done = hugeButton(s(R.string.alarm_stopDone), Btn.PRIMARY) { finishWithDone(reminder) }
        done.minimumHeight = dp(tapDp + 16f)
        done.background = Ui.pressable(
            this,
            Ui.solid(this, palette.accent, 24f),
            withAlpha(palette.accentInk, 0.18f),
        )
        done.setTextColor(palette.accentInk)
        footer.addView(done, lp())
        root.addView(footer, lp())
        SystemBarSpacing.apply(root) { top, bottom ->
            root.setPadding(dp(16f), dp(20f) + top, dp(16f), dp(16f) + bottom)
        }
        setContentView(root)
    }

    /** Play the video inside the alarm screen so the reminder text and Done button stay put. */
    private fun playAlarmVideo(reminder: Reminder) {
        stopAlert()
        val frame = alarmVideoFrame ?: return
        frame.removeAllViews()
        frame.visibility = View.VISIBLE
        alarmIcon?.visibility = View.GONE
        val file = store.videoFile(reminder.id)
        if (!file.exists()) {
            frame.addView(tv(s(R.string.video_missing), 1f, false, palette.danger, Gravity.CENTER))
            return
        }
        val h = (resources.displayMetrics.heightPixels * 0.32f).toInt().coerceAtMost(dp(300f))
        val video = object : VideoView(this) {
            override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
                setMeasuredDimension(MeasureSpec.getSize(widthMeasureSpec), MeasureSpec.getSize(heightMeasureSpec))
            }
        }
        alarmVideo = video
        frame.addView(video, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, h, Gravity.CENTER))
        video.setVideoPath(file.absolutePath)
        video.setOnPreparedListener { mp ->
            mp.isLooping = false
            if (alarmVideo === video && !isFinishing) video.start()
        }
        video.setOnErrorListener { _, _, _ ->
            stopAlarmVideo()
            frame.addView(tv(s(R.string.video_missing), 1f, false, palette.danger, Gravity.CENTER))
            true
        }
    }

    private fun stopAlarmVideo() {
        val video = alarmVideo
        alarmVideo = null
        if (video != null) {
            try {
                video.stopPlayback()
            } catch (_: Exception) {
            }
        }
        alarmVideoFrame?.removeAllViews()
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

    // ---------------------------------------------------------------- sequential controller

    private fun startAlarmSequence(reminder: Reminder) {
        stopAlert()
        val mode = settings.feedbackMode
        val channels = FeedbackPolicy.forAlarm(mode)
        val plan = AlarmSequencePolicy.planCycle(
            channels = channels,
            hasAudio = reminder.hasAudio,
            autoOpenVideo = mode == "both_video" && reminder.hasVideo,
            readAloud = settings.readAloud,
        )
        if (plan.steps.isEmpty()) return
        val token = ++sequenceToken
        AppLog.i("Alarm", "sequence start: " + plan.steps.joinToString("->"))
        runStep(reminder, plan, 0, token)
    }

    private fun runStep(reminder: Reminder, plan: AlarmSequencePolicy.CyclePlan, index: Int, token: Int) {
        if (token != sequenceToken || isFinishing) return
        if (index >= plan.steps.size) {
            releaseAudioFocus()
            val repeatMs = plan.repeatAfterMs
            if (repeatMs != null) {
                handler.postDelayed({
                    if (token == sequenceToken && !isFinishing) {
                        runStep(reminder, plan, 0, token)
                    }
                }, repeatMs)
            }
            return
        }

        val step = plan.steps[index]
        val advance: (Long) -> Unit = { delayMs ->
            if (token == sequenceToken && !isFinishing) {
                if (delayMs <= 0L) {
                    runStep(reminder, plan, index + 1, token)
                } else {
                    handler.postDelayed({ runStep(reminder, plan, index + 1, token) }, delayMs)
                }
            }
        }

        if (AlarmSequencePolicy.needsAudioFocus(step)) {
            requestAudioFocus(AudioAttributes.USAGE_ALARM)
        }

        when (step) {
            AlarmSequencePolicy.Step.VIBRATE -> {
                vibrateGentle()
                // If followed immediately by CHIME, start chime right away (vibration finishes ~0.6s
                // while chime is 2.8s, keeping vibration completely separate from speech/voice).
                // If followed directly by SPEECH/VOICE_NOTE (no chime), wait for vibration to finish.
                val next = plan.steps.getOrNull(index + 1)
                val waitMs = if (next == AlarmSequencePolicy.Step.CHIME) 0L else 700L
                advance(waitMs)
            }
            AlarmSequencePolicy.Step.CHIME -> {
                val next = plan.steps.getOrNull(index + 1)
                val gapMs = if (next == AlarmSequencePolicy.Step.CHIME) {
                    AlarmSequencePolicy.CHIME_GAP_MS
                } else {
                    AlarmSequencePolicy.POST_CHIME_GAP_MS
                }
                playGlassChime { advance(gapMs) }
            }
            AlarmSequencePolicy.Step.VOICE_NOTE -> {
                playVoiceNoteOnce(reminder, AudioAttributes.USAGE_ALARM) { advance(0L) }
            }
            AlarmSequencePolicy.Step.SPEECH -> {
                var advanced = false
                val doneOnce = {
                    if (!advanced) {
                        advanced = true
                        advance(0L)
                    }
                }
                // Fallback timeout in case TTS engine never invokes onDone.
                handler.postDelayed({ if (token == sequenceToken) doneOnce() }, 12_000L)
                speak(s(R.string.alarm_spoken, reminder.task)) {
                    if (token == sequenceToken) doneOnce()
                }
            }
            AlarmSequencePolicy.Step.VIDEO -> {
                stopAlert()
                if (!isFinishing) playAlarmVideo(reminder)
            }
        }
    }

    private fun playManualVoiceReplay(reminder: Reminder) {
        stopAlert()
        val token = ++sequenceToken
        requestAudioFocus(AudioAttributes.USAGE_MEDIA)
        playVoiceNoteOnce(reminder, AudioAttributes.USAGE_MEDIA) {
            if (token == sequenceToken) releaseAudioFocus()
        }
    }

    private fun playGlassChime(onComplete: () -> Unit) {
        stopChime()
        try {
            val mp = MediaPlayer()
            mp.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build(),
            )
            val afd = resources.openRawResourceFd(R.raw.alert_glass)
            mp.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
            afd.close()
            mp.isLooping = false
            mp.setVolume(AlarmSequencePolicy.CHIME_VOLUME, AlarmSequencePolicy.CHIME_VOLUME)
            mp.setOnCompletionListener {
                stopChime()
                onComplete()
            }
            mp.setOnErrorListener { _, _, _ ->
                stopChime()
                onComplete()
                true
            }
            mp.prepare()
            mp.start()
            chimePlayer = mp
        } catch (e: Exception) {
            AppLog.e("Alarm", "glass chime failed", e)
            stopChime()
            onComplete()
        }
    }

    private fun stopChime() {
        val mp = chimePlayer
        chimePlayer = null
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

    private fun playVoiceNoteOnce(reminder: Reminder, usage: Int, onComplete: () -> Unit) {
        stopVoiceNote()
        val file = store.audioFile(reminder.id)
        if (!file.exists()) {
            onComplete()
            return
        }
        try {
            val mp = MediaPlayer()
            mp.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(usage)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build(),
            )
            mp.setDataSource(file.absolutePath)
            mp.isLooping = false
            mp.setOnCompletionListener {
                stopVoiceNote()
                onComplete()
            }
            mp.setOnErrorListener { _, _, _ ->
                stopVoiceNote()
                onComplete()
                true
            }
            mp.prepare()
            mp.start()
            voicePlayer = mp
        } catch (e: Exception) {
            AppLog.e("Alarm", "voice note playback failed", e)
            stopVoiceNote()
            onComplete()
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

    private fun vibrateGentle() {
        try {
            val vibrator = getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            val pattern = AlarmSequencePolicy.GENTLE_VIBRATION_PATTERN
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createWaveform(pattern, -1))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(pattern, -1)
            }
        } catch (_: Exception) {
        }
    }

    private fun requestAudioFocus(usage: Int) {
        if (focusRequest != null) return
        try {
            val am = getSystemService(Context.AUDIO_SERVICE) as AudioManager
            val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(usage)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build(),
                )
                .setOnAudioFocusChangeListener { change ->
                    if (change == AudioManager.AUDIOFOCUS_LOSS) {
                        stopAlert()
                    }
                }
                .build()
            am.requestAudioFocus(req)
            focusRequest = req
        } catch (_: Exception) {
        }
    }

    private fun releaseAudioFocus() {
        val req = focusRequest ?: return
        focusRequest = null
        try {
            val am = getSystemService(Context.AUDIO_SERVICE) as AudioManager
            am.abandonAudioFocusRequest(req)
        } catch (_: Exception) {
        }
    }

    private fun stopAlert() {
        stopAlarmVideo()
        sequenceToken++
        handler.removeCallbacksAndMessages(null)
        stopChime()
        stopVoiceNote()
        stopSpeaking()
        try {
            val vibrator = getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            vibrator.cancel()
        } catch (_: Exception) {
        }
        releaseAudioFocus()
    }

    override fun onStop() {
        stopAlarmVideo()
        super.onStop()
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
