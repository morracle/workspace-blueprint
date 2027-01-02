package com.nseet.app

import android.Manifest
import android.app.Dialog
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.media.AudioAttributes
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.VibrationEffect
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.Vibrator
import android.provider.MediaStore
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.text.Editable
import android.text.InputFilter
import android.text.TextWatcher
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.view.inputmethod.EditorInfo
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.io.File
import java.io.IOException
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Nseet home screen (native port of prototype/index.html + src/app.js):
 * composer (voice note, camera video, stove knob / steppers / number input),
 * active reminders and finished history. One job per screen, big targets, RTL-aware.
 */
class MainActivity : BaseActivity() {

    private lateinit var scroll: ScrollView
    private lateinit var guidanceOverlay: GuidanceOverlay
    private lateinit var saveButton: TextView
    private var guidance = RecordGuidance.State()
    private var guidanceRenderKey: String? = null
    private val guidanceHighlights = ArrayList<View>()
    private var undoBar: LinearLayout? = null
    private lateinit var ringLabel: TextView
    private lateinit var hintView: TextView
    private lateinit var btnMic: LinearLayout
    private lateinit var micIcon: ImageView
    private lateinit var micLabel: TextView
    private lateinit var btnCamera: LinearLayout
    private lateinit var videoChip: LinearLayout
    private lateinit var videoChipText: TextView
    private lateinit var audioChip: LinearLayout
    private lateinit var audioChipText: TextView
    private lateinit var durationControls: LinearLayout
    private lateinit var knobWrap: LinearLayout
    private lateinit var knob: KnobView
    private var knobSound: KnobSound? = null
    private lateinit var steppers: LinearLayout
    private lateinit var btnLess: TextView
    private lateinit var btnMore: TextView
    private lateinit var durationFull: TextView
    private lateinit var numberWrap: LinearLayout
    private lateinit var durationInput: EditText
    private lateinit var durationNumberFull: TextView
    private lateinit var durationOff: TextView
    private lateinit var activeList: LinearLayout
    private lateinit var activeHeader: TextView
    private lateinit var newReminderButton: TextView
    private lateinit var viewNote: TextView
    /** Id of the running reminder shown on the knob, or null when setting a new one. */
    private var selectedReminderId: String? = null
    private var captureWithOutput = false
    private lateinit var draftNote: TextView
    private lateinit var historyList: LinearLayout
    private lateinit var activeEmpty: LinearLayout
    private lateinit var historyEmpty: TextView

    private var reminders: MutableList<Reminder> = ArrayList()
    private var knobMinutes: Int = 30
    private var pendingVideo = false
    private var pendingVideoSeconds = 0
    private var pendingAudio = false
    private var pendingAudioSeconds = 0
    private var mediaRecorder: MediaRecorder? = null
    private var previewPlayer: MediaPlayer? = null
    private var previewId: String? = null
    private var voiceRecording = false
    private var voiceRecordingTouch = false
    private var audioStartAt = 0L
    private var meterLevel = 0f
    private var meterSampleAt = 0L
    private val meterHandler = Handler(Looper.getMainLooper())
    private val meterRunnable = object : Runnable {
        override fun run() {
            val rec = mediaRecorder
            if (!voiceRecording || rec == null || !::knob.isInitialized) {
                if (::knob.isInitialized) {
                    knob.voiceActive = false
                    knob.voiceLevel = 0f
                }
                meterLevel = 0f
                return
            }
            knob.reduceMotion = settings.reduceMotion
            knob.animatorScale = RingMotion.animatorScale(this@MainActivity)
            // Follow the colour the new reminder will get (for example if a reminder ends mid-recording).
            knob.recordingSlot = RecordingArcPolicy.slot(selectedReminderId, reminders)
            val reduced = settings.reduceMotion || knob.animatorScale == 0f
            if (RecordingAnimation.usesMicrophoneLevel(knob.voiceAnimation, reduced)) {
                val now = android.os.SystemClock.elapsedRealtime()
                val dt = if (meterSampleAt == 0L) 0.055f else (now - meterSampleAt) / 1000f
                // Ignore the first sample, which can be zero right after starting.
                val raw = try { rec.maxAmplitude } catch (_: Exception) { 0 }
                if (meterSampleAt != 0L || raw > 0) {
                    meterLevel = RecordingAnimation.smooth(meterLevel, RecordingAnimation.levelFromAmplitude(raw), dt)
                }
                meterSampleAt = now
                knob.voiceLevel = meterLevel
                knob.pushWaveLevel(meterLevel)
                meterHandler.postDelayed(this, 55L)
            } else {
                meterHandler.postDelayed(this, 250L)
            }
        }
    }
    private var inputSource = "manual"
    private var hintKind = ""
    private var hintText = ""

    private var appliedSettings: Settings? = null
    private var updatingNumberInput = false
    private var listening = false
    private var speechRecognizer: SpeechRecognizer? = null
    private var pendingStartVoice = false
    private var alarmLaunchId: String? = null

    // Tied to this activity instance, not to the process: if Android recreates the activity
    // (window resize, rotation, language change) the welcome dialog must come back until a
    // language has actually been chosen (store.welcomeSeen).
    private var welcomeDialog: Dialog? = null

    private val badgeUpdaters = ArrayList<() -> Unit>()
    private val tickHandler = Handler(Looper.getMainLooper())
    private val tickRunnable = object : Runnable {
        override fun run() {
            tick()
            tickHandler.postDelayed(this, 1000L)
        }
    }

    // ---------------------------------------------------------------- lifecycle

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        title = s(R.string.app_title)
        knobMinutes = clampMinutes(settings.defaultDuration)
        reminders = store.loadReminders()
        appliedSettings = settings
        knobSound = try {
            KnobSound(this)
        } catch (e: Exception) {
            AppLog.w("NseetKnob", "knob sounds unavailable", e)
            null
        }
        buildUi()

        if (savedInstanceState != null) {
            knobMinutes = clampMinutes(savedInstanceState.getInt(STATE_KNOB, knobMinutes))
            pendingVideo = savedInstanceState.getBoolean(STATE_VIDEO, false)
            pendingVideoSeconds = savedInstanceState.getInt(STATE_VIDEO_SECONDS, 0)
            pendingAudio = savedInstanceState.getBoolean(STATE_AUDIO, false)
            pendingAudioSeconds = savedInstanceState.getInt(STATE_AUDIO_SECONDS, 0)
            inputSource = savedInstanceState.getString(STATE_SOURCE, "manual") ?: "manual"
            hintText = savedInstanceState.getString(STATE_HINT, "") ?: ""
            hintKind = savedInstanceState.getString(STATE_HINT_KIND, "") ?: ""
            val phase = savedInstanceState.getString("guidancePhase")
            val source = savedInstanceState.getString("guidanceSource")
            if (phase != null && source != null && (pendingAudio || pendingVideo)) {
                guidance = RecordGuidance.State(
                    RecordGuidance.Phase.valueOf(phase),
                    RecordGuidance.Source.valueOf(source),
                    savedInstanceState.getBoolean("guidanceFocus", false),
                )
                guidance = RecordGuidance.changeMode(guidance, settings.recordGuidance).copy(focusTimer = savedInstanceState.getBoolean("guidanceFocus", false) && guidance.phase != RecordGuidance.Phase.IDLE && RecordGuidance.quickStart(settings.recordGuidance))
            }
        }
        durationInput.setText(knobMinutes.toString())
        updateDurationUi()
        renderVideoChip()
        renderAudioChip()
        updateMicUi()
        renderReminders()
        applyHint(hintText, hintKind)

        if (!store.welcomeSeen) {
            showWelcome()
        } else if (savedInstanceState == null) {
            readAloud(s(R.string.home_title))
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt(STATE_KNOB, knobMinutes)
        outState.putBoolean(STATE_VIDEO, pendingVideo)
        outState.putInt(STATE_VIDEO_SECONDS, pendingVideoSeconds)
        outState.putBoolean(STATE_AUDIO, pendingAudio)
        outState.putInt(STATE_AUDIO_SECONDS, pendingAudioSeconds)
        outState.putString(STATE_SOURCE, inputSource)
        outState.putString(STATE_HINT, hintText)
        outState.putString(STATE_HINT_KIND, hintKind)
        if (guidance.phase != RecordGuidance.Phase.IDLE && guidance.source != null) {
            outState.putString("guidancePhase", guidance.phase.name)
            outState.putString("guidanceSource", guidance.source!!.name)
            outState.putBoolean("guidanceFocus", guidance.focusTimer)
        }
    }

    override fun onResume() {
        super.onResume()
        val latest = store.loadSettings()
        val applied = appliedSettings
        if (applied != null && latest != applied) {
            if (latest.copy(voiceAnimation = applied.voiceAnimation, recordGuidance = applied.recordGuidance) == applied) {
                // Only the recording animation changed: apply it in place, keeping the current screen.
                settings = latest
                appliedSettings = latest
                if (::knob.isInitialized && !voiceRecording) {
                    knob.voiceAnimation = RecordingAnimation.normalize(latest.voiceAnimation)
                }
            } else {
                // Language, theme or accessibility option changed in Settings: rebuild everything.
                recreate()
                return
            }
        }
        reminders = store.loadReminders()
        alarmLaunchId = null
        if ((applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE) != 0) {
            // Debug-only test shortcut: "select K" asks the knob to view that reminder.
            val prefs = getSharedPreferences("nseet", MODE_PRIVATE)
            val wanted = prefs.getString("nseet.debugSelect.v1", null)
            if (wanted != null) {
                prefs.edit().remove("nseet.debugSelect.v1").apply()
                selectedReminderId = wanted
            }
        }
        if (::activeList.isInitialized) renderReminders()
        guidance = RecordGuidance.changeMode(guidance, settings.recordGuidance).copy(
            focusTimer = guidance.focusTimer && RecordGuidance.quickStart(settings.recordGuidance)
        )
        renderGuidance()
        if (guidance.focusTimer) scheduleGuidanceFocus()
        tickHandler.removeCallbacks(tickRunnable)
        tickHandler.post(tickRunnable)
        // Ask for notifications only once the welcome choice is made, so the system dialog
        // never lands on top of the welcome sheet.
        if (store.welcomeSeen) askNotificationPermissionOnce()
        if (store.welcomeSeen) askBatteryExemptionOnce()
    }

    /** One-time, explained prompt to exempt Nseet from battery optimisation (reminders stay on time). */
    private fun askBatteryExemptionOnce() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return
        val prefs = getSharedPreferences("nseet", MODE_PRIVATE)
        if (prefs.getBoolean("nseet.batteryAsked.v1", false)) return
        val pm = getSystemService(POWER_SERVICE) as android.os.PowerManager
        if (pm.isIgnoringBatteryOptimizations(packageName)) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        prefs.edit().putBoolean("nseet.batteryAsked.v1", true).apply()
        val c = dialogCard()
        c.addView(tv(s(R.string.settings_batteryTitle), 1.3f, true, palette.ink, Gravity.CENTER))
        c.addView(tv(s(R.string.settings_batteryBody), 1.02f, false, palette.inkSoft, Gravity.START).apply { layoutParams = lp(top = 12f) })
        val d = cardDialog(c)
        c.addView(hugeButton(s(R.string.settings_batteryAllow), Btn.PRIMARY) {
            d.dismiss()
            try {
                startActivity(Intent(android.provider.Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:$packageName")))
            } catch (_: Exception) {
                try {
                    startActivity(Intent(android.provider.Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
                } catch (_: Exception) {
                }
            }
        }, lp(top = 18f))
        c.addView(hugeButton(s(R.string.settings_batteryLater), Btn.GHOST) { d.dismiss() }, lp(top = 10f))
        d.show()
    }

    override fun onPause() {
        super.onPause()
        tickHandler.removeCallbacks(tickRunnable)
        stopVoiceMeter()
        if (voiceRecording) stopVoiceRecording(attach = false)
        stopVoicePreview()
    }

    override fun onDestroy() {
        UndoDeletes.unobserve(this)
        knobSound?.release()
        knobSound = null
        tickHandler.removeCallbacksAndMessages(null)
        stopVoiceMeter()
        try {
            welcomeDialog?.dismiss()
        } catch (_: Exception) {
        }
        welcomeDialog = null
        try {
            speechRecognizer?.destroy()
        } catch (_: Exception) {
        }
        speechRecognizer = null
        try {
            mediaRecorder?.release()
        } catch (_: Exception) {
        }
        mediaRecorder = null
        stopVoicePreview()
        super.onDestroy()
    }

    private fun askNotificationPermissionOnce() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            // Only once ever (persisted); the system remembers a denial.
            if (!store.notifAsked) {
                store.notifAsked = true
                tickHandler.postDelayed({
                    try {
                        requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), REQ_NOTIFICATIONS)
                    } catch (_: Exception) {
                    }
                }, 500L)
            }
        }
    }

    // ---------------------------------------------------------------- UI

    private fun buildUi() {
        val root = FrameLayout(this).apply { background = GlowDrawable(palette) }
        scroll = ScrollView(this).apply {
            isFillViewport = true
            layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
        }
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18f), dp(16f), dp(18f), dp(52f))
        }
        val scrollContent = FrameLayout(this)
        scrollContent.addView(col, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT))
        guidanceOverlay = GuidanceOverlay(this).apply {
            rtl = lang == "ar"
            layoutDirection = if (lang == "ar") View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR
        }
        scrollContent.addView(guidanceOverlay, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
        scroll.addView(scrollContent, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT))
        root.addView(scroll)
        undoBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            isClickable = true
            setPadding(dp(16f), dp(10f), dp(10f), dp(10f))
            background = Ui.solid(this@MainActivity, palette.bg2, 22f, 2f, palette.accent)
            elevation = dp(12f).toFloat()
            accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
            visibility = View.GONE
        }
        root.addView(undoBar, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.WRAP_CONTENT,
            Gravity.BOTTOM,
        ).apply {
            setMargins(dp(12f), dp(12f), dp(12f), dp(16f))
        })
        undoBar?.let { bar ->
            SystemBarSpacing.apply(bar) { _, bottom ->
                val params = bar.layoutParams as FrameLayout.LayoutParams
                params.bottomMargin = dp(16f) + bottom
                bar.layoutParams = params
            }
        }
        UndoDeletes.observe(this) { renderUndoBar() }
        renderUndoBar()
        setContentView(root)

        // ---- top bar
        val top = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val mark = FrameLayout(this).apply {
            background = Ui.solid(this@MainActivity, palette.accent, 16f)
            layoutParams = LinearLayout.LayoutParams(dp(52f), dp(52f))
        }
        mark.addView(icon(R.drawable.ic_clock, 28f, palette.accentInk).apply {
            layoutParams = FrameLayout.LayoutParams(dp(28f), dp(28f), Gravity.CENTER)
        })
        top.addView(mark)
        val brand = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginStart = dp(12f)
                marginEnd = dp(8f)
            }
        }
        brand.addView(tv(s(R.string.app_name), 1.5f, true, palette.ink, Gravity.START))
        brand.addView(tv(s(R.string.app_tagline), 0.88f, false, palette.inkSoft, Gravity.START).apply {
            layoutParams = lp(top = 2f)
        })
        top.addView(brand)
        val settingsBtn = button(s(R.string.common_settings), Btn.GLASS) { openSettings() }
        settingsBtn.minimumHeight = dp(48f)
        settingsBtn.setPadding(dp(16f), dp(10f), dp(16f), dp(10f))
        settingsBtn.layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        top.addView(settingsBtn)
        col.addView(top, lp(top = 4f, bottom = 16f))

        // ---- composer card
        val card = card()
        col.addView(card)

        val headline = tv(s(R.string.home_title), 1.55f, true, palette.ink, Gravity.START).apply {

        }
        card.addView(headline)
        card.addView(tv(s(R.string.home_subtitle), 0.98f, false, palette.inkSoft, Gravity.START).apply {
            layoutParams = lp(top = 6f)
        })

        hintView = tv("", 0.95f, true, palette.inkSoft, Gravity.START).apply {
            accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
            layoutParams = lp(top = 8f)
            visibility = View.GONE
        }
        card.addView(hintView)

        // Voice + camera buttons sit where the task box used to be.
        // Fixed physical positions in both languages: video on the left, voice on the right.
        val actionRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutDirection = View.LAYOUT_DIRECTION_LTR
            layoutParams = lp(top = 16f)
        }
        btnMic = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            isClickable = true
            isFocusable = true
            minimumHeight = dp(112f)
            setPadding(dp(10f), dp(14f), dp(10f), dp(14f))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { leftMargin = dp(6f) }
            setOnClickListener {
                // Accessibility / keyboard activation: click toggles recording.
                toggleVoiceRecording()
            }
            setOnTouchListener { v, event ->
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        v.parent?.requestDisallowInterceptTouchEvent(true)
                        voiceRecordingTouch = true
                        startVoiceRecording()
                        true
                    }
                    MotionEvent.ACTION_UP -> {
                        v.parent?.requestDisallowInterceptTouchEvent(false)
                        if (voiceRecordingTouch) {
                            voiceRecordingTouch = false
                            stopVoiceRecording(attach = true)
                        }
                        true
                    }
                    MotionEvent.ACTION_CANCEL -> {
                        v.parent?.requestDisallowInterceptTouchEvent(false)
                        if (voiceRecordingTouch) {
                            voiceRecordingTouch = false
                            stopVoiceRecording(attach = false)
                        }
                        true
                    }
                    else -> false
                }
            }
        }
        micIcon = icon(R.drawable.ic_mic, 34f, palette.accentInk).apply {
            layoutParams = LinearLayout.LayoutParams(dp(34f), dp(34f))
        }
        btnMic.addView(micIcon)
        micLabel = tv(s(R.string.btn_recordVoice), 0.98f, true, palette.accentInk, Gravity.CENTER).apply {
            layoutParams = lp(top = 6f)
        }
        btnMic.addView(micLabel)
        // Hold-to-record plays its own soft click on press and on release.
        btnMic.tag = TapSound.VOICE_TAG
        styleMicButton()

        btnCamera = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            isClickable = true
            isFocusable = true
            minimumHeight = dp(112f)
            setPadding(dp(10f), dp(14f), dp(10f), dp(14f))
            background = Ui.pressable(
                this@MainActivity,
                GlassBlockDrawable(
                palette, density, 22f,
                blend(palette.glassTop, palette.peri, 0.30f), blend(palette.glassBottom, palette.peri, 0.16f),
                palette.peri, strokeDp = 2f, headerBand = false,
            ),
                withAlpha(palette.peri, 0.28f),
            )
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { rightMargin = dp(6f) }
            setOnClickListener {
                // openCamera() fires hapticOneShot() itself; no tapFeedback()
                // here to avoid doubling the beep/vibration on one press.
                openCamera()
            }
        }
        btnCamera.addView(icon(R.drawable.ic_camera, 34f, palette.peri).apply {
            layoutParams = LinearLayout.LayoutParams(dp(34f), dp(34f))
        })
        btnCamera.addView(tv(s(R.string.btn_camera), 0.98f, true, palette.periInk, Gravity.CENTER).apply {
            layoutParams = lp(top = 6f)
        })
        for (source in RecordGuidance.buttonsLeftToRight()) {
            val button = if (source == RecordGuidance.Source.VOICE) btnMic else btnCamera
            button.layoutDirection = if (lang == "ar") View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR
            button.id = View.generateViewId()
            actionRow.addView(button)
        }
        val readingOrder = RecordGuidance.accessibilityOrder(lang).map {
            if (it == RecordGuidance.Source.VOICE) btnMic else btnCamera
        }
        readingOrder[1].accessibilityTraversalAfter = readingOrder[0].id
        card.addView(actionRow)

        // Attached-video chip
        videoChip = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = Ui.solid(this@MainActivity, palette.accentSoft, 100f, 2f, palette.accent)
            setPadding(dp(14f), dp(6f), dp(8f), dp(6f))
            visibility = View.GONE
            layoutParams = lp(top = 12f)
        }
        videoChipText = tv("", 0.95f, true, palette.ink, Gravity.START).apply {
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        videoChip.addView(videoChipText)
        val removeVideo = TextView(this).apply {
            text = s(R.string.btn_delete)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, baseSp * 0.95f)
            typeface = Ui.typeface(true, settings.clearFont)
            setTextColor(palette.accent)
            gravity = Gravity.CENTER
            isClickable = true
            isFocusable = true
            minimumHeight = dp(48f)
            minimumWidth = dp(64f)
            setPadding(dp(12f), dp(8f), dp(12f), dp(8f))
            background = Ui.pressable(this@MainActivity, Ui.solid(this@MainActivity, 0, 100f), palette.accentSoft)
            setOnClickListener {
                tapFeedback()
                pendingVideo = false
                pendingVideoSeconds = 0
                guidance = RecordGuidance.removed(guidance, RecordGuidance.Source.VIDEO, pendingAudio, false)
                try {
                    store.pendingVideoFile().delete()
                } catch (_: Exception) {
                }
                renderVideoChip()
                renderGuidance()
            }
        }
        videoChip.addView(removeVideo)
        card.addView(videoChip)

        // Attached voice-note chip (hold-to-record microphone).
        audioChip = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = Ui.solid(
                this@MainActivity,
                withAlpha(palette.peri, 0.16f), 100f, 2f, withAlpha(palette.peri, 0.8f),
            )
            setPadding(dp(14f), dp(6f), dp(8f), dp(6f))
            visibility = View.GONE
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            ).apply { topMargin = dp(8f) }
        }
        audioChipText = tv("", 0.95f, true, palette.ink, Gravity.START).apply {
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        audioChip.addView(audioChipText)
        val removeAudio = TextView(this).apply {
            text = s(R.string.btn_delete)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, baseSp * 0.95f)
            typeface = Ui.typeface(true, settings.clearFont)
            setTextColor(palette.peri)
            gravity = Gravity.CENTER
            isClickable = true
            isFocusable = true
            minimumHeight = dp(48f)
            minimumWidth = dp(64f)
            setPadding(dp(12f), dp(8f), dp(12f), dp(8f))
            background = Ui.pressable(this@MainActivity, Ui.solid(this@MainActivity, 0, 100f), palette.periSoft)
            setOnClickListener {
                tapFeedback()
                pendingAudio = false
                pendingAudioSeconds = 0
                guidance = RecordGuidance.removed(guidance, RecordGuidance.Source.VOICE, false, pendingVideo)
                try {
                    store.pendingAudioFile().delete()
                } catch (_: Exception) {
                }
                renderAudioChip()
                renderGuidance()
            }
        }
        audioChip.addView(removeAudio)
        card.addView(audioChip)

        // Duration section
        card.addView(tv(s(R.string.composer_durationLabel), 1.0f, true, palette.accent, Gravity.START).apply {
            layoutParams = lp(top = 20f, bottom = 6f)
        })
        draftNote = tv("", 0.95f, true, palette.inkSoft, Gravity.START).apply {
            visibility = View.GONE
            layoutParams = lp(bottom = 6f)
        }
        card.addView(draftNote)
        // Shown while the knob is viewing a running reminder (tap on its card).
        viewNote = tv("", 0.95f, true, palette.inkSoft, Gravity.START).apply {
            visibility = View.GONE
            layoutParams = lp(bottom = 6f)
        }
        card.addView(viewNote)

        durationControls = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = lp()
        }
        card.addView(durationControls)

        knobWrap = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
        }
        knob = KnobView(this).apply {
            palette = this@MainActivity.palette
            lang = this@MainActivity.lang
            clearFont = settings.clearFont
            reduceMotion = settings.reduceMotion
            voiceAnimation = settings.voiceAnimation
            minutes = knobMinutes
            layoutParams = LinearLayout.LayoutParams(dp(232f), dp(232f))
            onMinutesChanged = { m ->
                knobMinutes = m
                guidanceTimeChosen()
                updateDurationUi()
            }
            onTimerTapped = { guidanceTimeChosen() }
            onDetent = { m, _, atEnd -> knobSound?.detent(settings, m, atEnd) }
            onTurnWhileViewing = { leaveViewing() }
            reduceMotion = settings.reduceMotion
            animatorScale = RingMotion.animatorScale(this@MainActivity)
        }
        knobWrap.addView(knob)
        ringLabel = tv("", 1.0f, true, palette.ink, Gravity.CENTER).apply {
            layoutParams = lp(top = 4f)
            textDirection = View.TEXT_DIRECTION_FIRST_STRONG
        }
        knobWrap.addView(ringLabel)
        newReminderButton = hugeButton(s(R.string.composer_newReminder), Btn.GLASS) { leaveViewing() }.apply {
            visibility = View.GONE
            layoutParams = lp(top = 12f)
        }
        knobWrap.addView(newReminderButton)

        steppers = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = lp(top = 12f)
        }
        btnLess = stepButton("−  " + s(R.string.composer_decrease)) {
            setKnobMinutes(stepDuration(knobMinutes, -1))
        }
        btnMore = stepButton("+  " + s(R.string.composer_increase)) {
            setKnobMinutes(stepDuration(knobMinutes, 1))
        }
        // Steppers tick like the knob, so they skip the app-wide soft tap click.
        btnLess.contentDescription = s(R.string.composer_decrease)
        btnMore.contentDescription = s(R.string.composer_increase)
        btnLess.tag = TapSound.SKIP_TAG
        btnMore.tag = TapSound.SKIP_TAG
        steppers.addView(btnLess, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = dp(6f) })
        steppers.addView(btnMore, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = dp(6f) })
        knobWrap.addView(steppers)

        durationFull = tv("", 0.98f, true, palette.inkSoft, Gravity.CENTER).apply {
            layoutParams = lp(top = 10f)
            accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
        }
        knobWrap.addView(durationFull)
        durationControls.addView(knobWrap)

        numberWrap = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            visibility = View.GONE
        }
        numberWrap.addView(tv(s(R.string.composer_numberLabel), 0.95f, true, palette.accent, Gravity.START))
        durationInput = EditText(this).apply {
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
            imeOptions = EditorInfo.IME_ACTION_DONE
            gravity = Gravity.CENTER
            filters = arrayOf(InputFilter.LengthFilter(3))
            setSelectAllOnFocus(true)
        }
        styleInput(durationInput, 1.7f)
        durationInput.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
            override fun afterTextChanged(s: Editable?) {
                if (updatingNumberInput) return
                if (selectedReminderId != null) {
                    // View only: typing a duration goes back to setting a new reminder.
                    leaveViewing()
                    return
                }
                val value = s?.toString()?.toIntOrNull() ?: return
                knobMinutes = clampMinutes(value)
                guidanceTimeChosen()
                knob.minutes = knobMinutes
                updateDurationUi(skipNumber = true)
            }
        })
        durationInput.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                normalizeNumberInput()
                true
            } else {
                false
            }
        }
        durationInput.setOnFocusChangeListener { _, hasFocus ->
            if (!hasFocus) normalizeNumberInput()
        }
        numberWrap.addView(durationInput, lp(top = 8f))
        durationNumberFull = tv("", 0.98f, true, palette.inkSoft, Gravity.CENTER).apply {
            layoutParams = lp(top = 8f)
        }
        numberWrap.addView(durationNumberFull)
        durationControls.addView(numberWrap)

        durationOff = tv("", 1.0f, false, palette.inkSoft, Gravity.START).apply {
            layoutParams = lp(top = 8f)
            visibility = View.GONE
        }
        card.addView(durationOff)

        val save = hugeButton("✓  " + s(R.string.btn_save), Btn.GOLD) { saveReminder() }
        saveButton = save
        // Start reminder plays the two-knock confirm instead of the soft tap click.
        save.tag = TapSound.SKIP_TAG
        card.addView(save, lp(top = 20f))
        installGuidanceAccessibility()

        // ---- lists
        activeHeader = tv(s(R.string.list_active), 1.3f, true, palette.ink, Gravity.START).apply {
            layoutParams = lp(top = 26f, bottom = 8f)
        }
        col.addView(activeHeader)
        activeEmpty = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = glassCard(22f, palette.glassBorderSoft, strokeDp = 1.5f)
            setPadding(dp(18f), dp(16f), dp(18f), dp(16f))
        }
        activeEmpty.addView(tv(s(R.string.list_empty), 1.02f, true, palette.ink, Gravity.START))
        activeEmpty.addView(tv(s(R.string.list_emptyHint), 0.92f, false, palette.inkSoft, Gravity.START).apply {
            layoutParams = lp(top = 4f)
        })
        col.addView(activeEmpty)
        activeList = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        col.addView(activeList)

        col.addView(tv(s(R.string.list_history), 1.3f, true, palette.ink, Gravity.START).apply {
            layoutParams = lp(top = 24f, bottom = 8f)

        })
        historyEmpty = tv(s(R.string.list_noHistory), 1.0f, false, palette.inkSoft, Gravity.START).apply {
            background = glassCard(22f, palette.glassBorderSoft, strokeDp = 1.5f)
            setPadding(dp(18f), dp(16f), dp(18f), dp(16f))
        }
        col.addView(historyEmpty)
        historyList = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        col.addView(historyList)
    }

    private fun stepButton(text: CharSequence, onClick: () -> Unit): TextView {
        val v = button(text, Btn.GLASS, onClick)
        v.minimumHeight = dp(maxOf(48f, tapDp))
        v.minHeight = v.minimumHeight
        v.minimumWidth = dp(48f)
        v.minWidth = dp(48f)
        v.setPadding(dp(8f), dp(12f), dp(8f), dp(12f))
        v.setTextSize(TypedValue.COMPLEX_UNIT_SP, baseSp * 0.98f)
        v.background = Ui.pressable(
            this,
            WellDrawable(palette, density, 100f),
            palette.accentSoft,
        )
        v.setTextColor(palette.ink)
        return v
    }

    private fun actionButton(text: String, style: Btn, onClick: () -> Unit): TextView {
        val b = button(text, style, onClick)
        b.minimumHeight = dp(if (settings.biggerButtons) 68f else 56f)
        b.setPadding(dp(18f), dp(10f), dp(18f), dp(10f))
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, baseSp * 0.98f)
        return b
    }

    // ---------------------------------------------------------------- hint

    private fun applyHint(text: String, kind: String) {
        hintText = text
        hintKind = kind
        hintView.text = text
        hintView.visibility = if (text.isEmpty()) View.GONE else View.VISIBLE
        hintView.setTextColor(
            when (kind) {
                "ok" -> palette.good
                "error" -> palette.danger
                else -> palette.inkSoft
            },
        )
    }

    // ---------------------------------------------------------------- duration & knob

    private fun setKnobMinutes(minutes: Int) {
        if (selectedReminderId != null) {
            // View only: the steppers return to setting a new reminder, nothing else changes.
            leaveViewing()
            return
        }
        val before = knobMinutes
        knobMinutes = clampMinutes(minutes)
        knob.minutes = knobMinutes
        guidanceTimeChosen()
        updateDurationUi()
        // Stepper buttons tick like the knob.
        if (knobMinutes != before) {
            knobSound?.detent(settings, knobMinutes, knobMinutes == MIN_MINUTES || knobMinutes == MAX_MINUTES)
        }
    }

    private fun normalizeNumberInput() {
        if (durationInput.text.toString() != knobMinutes.toString()) {
            durationInput.setText(knobMinutes.toString())
        }
        durationInput.setSelection(durationInput.text.length)
        updateDurationUi()
    }

    private fun updateDurationUi(skipNumber: Boolean = false) {
        val control = settings.durationControl
        val enabled = settings.knobEnabled
        durationControls.visibility = if (enabled) View.VISIBLE else View.GONE
        durationOff.visibility = if (enabled) View.GONE else View.VISIBLE
        if (!enabled) {
            durationOff.text = s(R.string.composer_knobOff, formatDuration(settings.defaultDuration, lang))
            return
        }
        val showKnob = control == "rotary" || control == "both"
        val showSteppers = control == "steppers" || control == "both"
        val showNumber = control == "number"

        knobWrap.visibility = if (showNumber) View.GONE else View.VISIBLE
        knob.visibility = if (showKnob) View.VISIBLE else View.GONE
        steppers.visibility = if (showSteppers) View.VISIBLE else View.GONE
        numberWrap.visibility = if (showNumber) View.VISIBLE else View.GONE

        val full = formatDuration(knobMinutes, lang)
        knob.minutes = knobMinutes
        knob.contentDescription = s(R.string.composer_knobAria, full)
        updateCountdownRing()
        durationFull.text = full

        setButtonEnabled(btnLess, knobMinutes > MIN_MINUTES)
        setButtonEnabled(btnMore, knobMinutes < MAX_MINUTES)

        if (showNumber) {
            if (!skipNumber && durationInput.text.toString() != knobMinutes.toString()) {
                updatingNumberInput = true
                durationInput.setText(knobMinutes.toString())
                durationInput.setSelection(durationInput.text.length)
                updatingNumberInput = false
            }
            durationInput.contentDescription = s(R.string.composer_knobAria, full)
            durationNumberFull.text = full
        }
    }

    // ---------------------------------------------------------------- video chip

    private fun renderVideoChip() {
        if (!pendingVideo) {
            videoChip.visibility = View.GONE
            return
        }
        videoChipText.text = s(R.string.composer_videoAttached, pendingVideoSeconds.toString())
        videoChip.visibility = View.VISIBLE
    }

    private fun renderAudioChip() {
        if (!::audioChip.isInitialized) return
        if (!pendingAudio) {
            audioChip.visibility = View.GONE
            return
        }
        audioChipText.text = s(R.string.composer_voiceNoteAttached, pendingAudioSeconds.toString())
        audioChip.visibility = View.VISIBLE
    }

    // ---------------------------------------------------------------- voice

    private fun updateMicUi() {
        val active = voiceRecording || listening
        micLabel.text = s(if (active) R.string.btn_recordVoiceStop else R.string.btn_recordVoice)
        btnMic.contentDescription = when {
            voiceRecording -> s(R.string.composer_recordingVoice)
            else -> s(R.string.composer_holdToRecord)
        }
        btnMic.isSelected = active
        styleMicButton()
    }

    private fun styleMicButton() {
        if (!::btnMic.isInitialized || !::micLabel.isInitialized || !::micIcon.isInitialized) return
        val recording = voiceRecording || listening
        val fill = if (recording) palette.gold else palette.accent
        val ink = if (recording) palette.goldInk else palette.accentInk
        btnMic.background = Ui.pressable(
            this,
            keyOrFlat(
                KeyDrawable(
                    palette, density, 22f,
                    lighten(fill, 0.10f), fill,
                    if (recording) palette.lipGold else palette.lipMint,
                    fill,
                ),
                Ui.solid(this, fill, 22f, 2f, fill),
            ),
            withAlpha(ink, 0.22f),
        )
        micLabel.setTextColor(ink)
        micIcon.setColorFilter(ink)
    }

    /** Accessibility / keyboard activation toggles recording; touch uses hold. */
    private fun toggleVoiceRecording() {
        if (voiceRecording) stopVoiceRecording(attach = true) else startVoiceRecording()
    }

    private fun startVoiceRecording() {
        if (!settings.voiceEnabled || voiceRecording) return
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            pendingStartVoice = true
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), REQ_MIC)
            return
        }
        stopSpeaking()
        // Play start haptic/click BEFORE opening the mic so the recording stays clean.
        hapticOneShot(control = FeedbackPolicy.Control.VOICE_RECORD_START)
        try {
            val out = store.pendingAudioFile()
            if (out.exists()) out.delete()
            @Suppress("DEPRECATION")
            val rec = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(this)
            } else {
                MediaRecorder()
            }
            rec.setAudioSource(MediaRecorder.AudioSource.MIC)
            rec.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            rec.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            rec.setAudioChannels(1)
            rec.setAudioEncodingBitRate(96_000)
            rec.setAudioSamplingRate(44_100)
            rec.setOutputFile(out.absolutePath)
            rec.prepare()
            rec.start()
            mediaRecorder = rec
            voiceRecording = true
            endGuidance()
            audioStartAt = System.currentTimeMillis()
            startVoiceMeter()
            updateMicUi()
            applyHint(s(R.string.composer_recordingVoice), "ok")
        } catch (e: Exception) {
            AppLog.e("VoiceNote", "start recording failed", e)
            try {
                mediaRecorder?.release()
            } catch (_: Exception) {
            }
            mediaRecorder = null
            voiceRecording = false
            stopVoiceMeter()
            updateMicUi()
            applyHint(s(R.string.composer_voiceRecordError), "error")
            toast(s(R.string.composer_voiceRecordError))
        }
    }

    private fun stopVoiceRecording(attach: Boolean) {
        val rec = mediaRecorder
        stopVoiceMeter()
        if (rec == null) {
            voiceRecording = false
            updateMicUi()
            return
        }
        val elapsedSec = ((System.currentTimeMillis() - audioStartAt) / 1000L).toInt().coerceAtLeast(1)
        var captured = false
        try {
            rec.stop()
            captured = true
        } catch (e: Exception) {
            // stop() throws when the press was too short to contain audio frames.
            AppLog.w("VoiceNote", "recorder stop failed: ${e.message}")
        }
        try {
            rec.release()
        } catch (_: Exception) {
        }
        mediaRecorder = null
        voiceRecording = false
        try {
            val pending = store.pendingAudioFile()
            if (attach && captured && pending.exists() && pending.length() > 2000L) {
                pendingAudio = true
                pendingAudioSeconds = elapsedSec
                renderAudioChip()
                applyHint(s(R.string.composer_voiceNoteAttached, elapsedSec.toString()), "ok")
                hapticOneShot(control = FeedbackPolicy.Control.VOICE_RECORD_STOP)
                finishRecordingGuidance(RecordGuidance.Source.VOICE)
            } else {
                pendingAudio = false
                pendingAudioSeconds = 0
                pending.delete()
                renderAudioChip()
            }
        } catch (e: Exception) {
            AppLog.e("VoiceNote", "finalize recording failed", e)
        }
        updateMicUi()
    }

    private fun startVoiceMeter() {
        meterLevel = 0f
        meterSampleAt = 0L
        meterHandler.removeCallbacks(meterRunnable)
        if (::knob.isInitialized) {
            knob.reduceMotion = settings.reduceMotion
            knob.animatorScale = RingMotion.animatorScale(this)
            knob.voiceLevel = 0f
            // Read the saved choice at the start of every recording.
            val animation = RecordingAnimation.normalize(store.loadSettings().voiceAnimation)
            knob.beginRecordingArc(RecordingArcPolicy.slot(selectedReminderId, reminders), animation)
            updateCountdownRing()
        }
        meterHandler.post(meterRunnable)
    }

    private fun stopVoiceMeter() {
        meterHandler.removeCallbacks(meterRunnable)
        meterLevel = 0f
        if (::knob.isInitialized) {
            knob.voiceActive = false
            knob.voiceLevel = 0f
        }
    }

    private fun onMicClicked() {
        if (!settings.voiceEnabled) return
        stopSpeaking()
        if (listening) {
            stopVoice()
            return
        }
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            applyHint(s(R.string.composer_voiceUnsupported), "error")
            return
        }
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            pendingStartVoice = true
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), REQ_MIC)
            return
        }
        beginListening()
    }

    private fun beginListening() {
        if (speechRecognizer == null) {
            speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this).also {
                it.setRecognitionListener(voiceListener)
            }
        }
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, if (lang == "ar") "ar-SA" else "en-US")
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, if (lang == "ar") "ar-SA" else "en-US")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
            putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, packageName)
        }
        // Haptic feedback when voice listening starts
        hapticOneShot(control = FeedbackPolicy.Control.DICTATION_START)
        listening = true
        updateMicUi()
        applyHint(s(R.string.composer_listening), "")
        try {
            speechRecognizer?.startListening(intent)
        } catch (_: Exception) {
            listening = false
            updateMicUi()
            applyHint(s(R.string.composer_voiceError), "error")
        }
    }

    /** Soft click + short vibration (used for voice start/stop and camera start).
     * With feedbackMode "chime_only" only the soft click is played (sound only). */
    private fun hapticOneShot(
        sound: Boolean = true,
        control: FeedbackPolicy.Control = FeedbackPolicy.Control.GENERIC_BUTTON,
    ) {
        AppLog.i("NseetFB", "hapticOneShot mode=${settings.feedbackMode} sound=" + sound)
        if (sound) TapSound.playCue(this, settings, control)
        if (settings.feedbackMode != "chime_only") {
            try { (getSystemService(Context.VIBRATOR_SERVICE) as Vibrator).vibrate(VibrationEffect.createOneShot(40, VibrationEffect.DEFAULT_AMPLITUDE)) } catch (e: Exception) { AppLog.w("NseetFB", "action vibration failed", e) }
        }
    }

    private fun stopVoice() {
        try {
            speechRecognizer?.stopListening()
        } catch (_: Exception) {
        }
        // Haptic feedback when voice listening stops
        hapticOneShot(control = FeedbackPolicy.Control.DICTATION_STOP)
        listening = false
        updateMicUi()
        // Confirmation feedback based on feedbackMode:
        // - chime_vibrate / both_video: sound + vibration already played above
        // - chime_only: sound only (no vibration)
        // - spoken: spoken confirmation
        if (settings.feedbackMode == "spoken") {
            speak(s(R.string.composer_voiceHeard))
        }
        applyHint("", "")
    }

    private fun handleVoiceResult(text: String) {
        val parsed = extractTaskAndDuration(text)
        inputSource = "voice"
        val minutes = parsed.minutes
        if (minutes != null && settings.knobEnabled) {
            setKnobMinutes(minutes)
            applyHint(s(R.string.composer_durationFromSpeech, formatDuration(minutes, lang)), "ok")
        } else {
            applyHint("", "")
        }
    }

    private val voiceListener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {
            if (listening) applyHint(s(R.string.composer_listening), "")
        }

        override fun onBeginningOfSpeech() {
            // Wave indicator is driven by updateMicUi() from listening state.
            listening = true
            updateMicUi()
            hapticOneShot(control = FeedbackPolicy.Control.DICTATION_CUE)
        }

        override fun onRmsChanged(rmsdB: Float) = Unit
        override fun onBufferReceived(buffer: ByteArray?) = Unit
        override fun onEndOfSpeech() {
            // Wave indicator is driven by updateMicUi() from listening state.
            listening = false
            updateMicUi()
            hapticOneShot(control = FeedbackPolicy.Control.DICTATION_CUE)
        }

        override fun onError(error: Int) {
            AppLog.w("Voice", "SpeechRecognizer onError code=$error listening=$listening")
            if (!listening) {
                // A late error after we already stopped or got a result: just reset the UI.
                updateMicUi()
                return
            }
            listening = false
            updateMicUi()
            val key = when (error) {
                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> R.string.composer_voiceDenied
                else -> R.string.composer_voiceError
            }
            applyHint(s(key), "error")
        }

        override fun onResults(results: Bundle?) {
            listening = false
            updateMicUi()
            val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
            if (!text.isNullOrBlank()) handleVoiceResult(text) else applyHint("", "")
        }

        override fun onPartialResults(partialResults: Bundle?) = Unit

        override fun onEvent(eventType: Int, params: Bundle?) = Unit
    }

    // ---------------------------------------------------------------- camera

    private fun openCamera() {
        if (!settings.videoEnabled) return
        stopSpeaking()
        hapticOneShot(sound = false)
        try {
            store.pendingVideoFile().delete()
        } catch (_: Exception) {
        }
        captureWithOutput = true
        endGuidance()
        try {
            @Suppress("DEPRECATION")
            startActivityForResult(Intent(this, VideoRecorderActivity::class.java), REQ_VIDEO)
        } catch (e: Exception) {
            AppLog.e("Camera", "failed to open built-in recorder", e)
            applyHint(s(R.string.composer_cameraError), "error")
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != REQ_VIDEO) return
        if (resultCode != RESULT_OK) {
            endGuidance()
            return
        }
        // Confirmation feedback for video recording
        if (settings.feedbackMode == "spoken") {
            speak(s(R.string.composer_videoRecorded))
        } else {
            // Soft click + vibration (helper respects chime_only).
            hapticOneShot(control = FeedbackPolicy.Control.VIDEO_RECORDED)
        }
        val pending = store.pendingVideoFile()
        val uri: Uri? = data?.data
        if (captureWithOutput && pending.exists() && pending.length() > 0L) {
            // The camera wrote straight into our pending file through CaptureProvider.
            captureWithOutput = false
            pendingVideoSeconds = readVideoSeconds(pending)
            pendingVideo = true
            renderVideoChip()
            applyHint("", "")
            finishRecordingGuidance(RecordGuidance.Source.VIDEO)
            AppLog.i("Camera", "recorded video via EXTRA_OUTPUT, " + pending.length() + " bytes")
            return
        }
        captureWithOutput = false
        if (uri == null) {
            AppLog.w("Camera", "camera returned no video")
            return
        }
        try {
            if (pending.exists()) pending.delete()
            val input = contentResolver.openInputStream(uri) ?: throw IOException("no video stream")
            input.use { src ->
                pending.outputStream().use { dst -> src.copyTo(dst) }
            }
            pendingVideoSeconds = readVideoSeconds(pending)
            pendingVideo = true
            renderVideoChip()
            applyHint("", "")
            finishRecordingGuidance(RecordGuidance.Source.VIDEO)
        } catch (e: Exception) {
            AppLog.e("Camera", "failed to import recorded video", e)
            pendingVideo = false
            pendingVideoSeconds = 0
            renderVideoChip()
            applyHint(s(R.string.composer_cameraError), "error")
        }
    }

    private fun readVideoSeconds(file: File): Int {
        return try {
            val mmr = MediaMetadataRetriever()
            mmr.setDataSource(file.absolutePath)
            val ms = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            mmr.release()
            (ms / 1000.0).roundToInt().coerceIn(1, MAX_VIDEO_SECONDS)
        } catch (_: Exception) {
            1
        }
    }

    // ---------------------------------------------------------------- permissions

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        val granted = grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED
        when (requestCode) {
            REQ_MIC -> {
                if (pendingStartVoice) {
                    pendingStartVoice = false
                    // The hold gesture ended during the system dialog; ask the user to hold again.
                    if (granted) applyHint(s(R.string.composer_holdToRecord), "ok")
                    else applyHint(s(R.string.composer_voiceDenied), "error")
                }
            }
        }
    }

    // ---------------------------------------------------------------- reminders list

    private fun remainingBadgeStyle(badge: TextView, color: Int) {
        badge.background = Ui.solid(this, withAlpha(color, 0.22f), 100f, 2f, color)
        // Bright ring colours are for graphics; keep badge text readable in light mode.
        badge.setTextColor(if (palette.isLight && ReminderColors.contrast(color, palette.bg) < 4.5) palette.ink else color)
        badge.setPadding(dp(14f), dp(8f), dp(14f), dp(8f))
        badge.setTextSize(TypedValue.COMPLEX_UNIT_SP, baseSp * 0.95f)
    }

    private fun fillBadge(badge: TextView, reminder: Reminder) {
        val rem = remainingFor(reminder, System.currentTimeMillis())
        val label: String
        val color: Int
        when {
            rem.expired -> {
                label = s(R.string.list_dueNow)
                color = palette.danger
            }
            rem.lessThanMinute -> {
                label = s(R.string.list_lessThanMinute)
                color = palette.danger
            }
            else -> {
                label = s(R.string.list_remaining, formatDuration(rem.roundedMinutes, lang))
                color = palette.accent
            }
        }
        // The 1 s tick calls this every second: skip no-op updates so we do not
        // re-layout and spam accessibility content-changed events every tick.
        if (badge.tag == label && badge.currentTextColor == color) return
        badge.tag = label
        badge.text = label
        remainingBadgeStyle(badge, color)
    }

    private fun metaPill(text: String): TextView = TextView(this).apply {
        this.text = text
        setTextSize(TypedValue.COMPLEX_UNIT_SP, baseSp * 0.86f)
        typeface = Ui.typeface(true, settings.clearFont)
        setTextColor(palette.inkSoft)
        includeFontPadding = false
        background = WellDrawable(palette, density, 100f)
        setPadding(dp(12f), dp(6f), dp(12f), dp(6f))
        layoutParams = ViewGroup.MarginLayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT,
        )
    }

    private fun reminderCard(reminder: Reminder, history: Boolean): View {
        val due = !history && remainingFor(reminder, System.currentTimeMillis()).expired
        val reminderColor = reminderColor(reminder)
        val border = if (history) palette.glassBorder else reminderColor
        val selected = !history && reminder.id == selectedReminderId
        val card: LinearLayout = (if (history) LinearLayout(this).apply { orientation = LinearLayout.VERTICAL } else ReminderCardLayout(this)).apply {
            background = glassCard(22f, border, strokeDp = if (history) 2f else 4f)
            setPadding(dp(18f), dp(18f), dp(18f), dp(18f))
        }
        if (!history) {
            // Full-colour ring in the reminder's colour, with the rotating hue.
            val rim = ReminderRimDrawable(density, 22f, reminderColor, palette.isLight).apply {
                strokeDp = if (selected) 9f else 5f
                reduceMotion = settings.reduceMotion
                animatorScale = RingMotion.animatorScale(this@MainActivity)
            }
            card.foreground = rim
            (card as ReminderCardLayout).rim = rim
            // Tapping a running reminder shows it on the knob. The app-wide soft click plays as usual.
            card.isClickable = true
            card.isFocusable = true
            card.setOnClickListener { onReminderCardTapped(reminder) }
            card.contentDescription = s(R.string.ring_card, ReminderLabels.text(reminder, lang))
            if (selected) {
                // Lift the selected card.
                card.elevation = dp(10f).toFloat()
                card.translationZ = dp(4f).toFloat()
            }
        }

        val top = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val task = tv(ReminderLabels.name(reminder, lang), 1.22f, true, palette.ink, Gravity.START).apply {
            textDirection = View.TEXT_DIRECTION_FIRST_STRONG
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginEnd = dp(8f)
            }
        }
        if (!history) {
            top.addView(colorChip(reminder), LinearLayout.LayoutParams(dp(44f), dp(44f)).apply {
                marginEnd = dp(12f)
            })
            top.removeView(task)
        }
        top.addView(task)

        val badge = TextView(this).apply {
            setTextSize(TypedValue.COMPLEX_UNIT_SP, baseSp * 0.86f)
            typeface = Ui.typeface(true, settings.clearFont)
            includeFontPadding = false
            gravity = Gravity.CENTER
            setPadding(dp(12f), dp(7f), dp(12f), dp(7f))
        }
        if (history) {
            badge.text = s(R.string.list_completed) + " · " + formatClock(reminder.completedAt.takeIf { it > 0 } ?: reminder.dueAt, lang)
            remainingBadgeStyle(badge, palette.good)
        } else {
            fillBadge(badge, reminder)
            badgeUpdaters.add { fillBadge(badge, reminder) }
        }
        top.addView(badge, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        card.addView(top)

        val meta = FlowLayout(this).apply {
            hGap = dp(8f)
            vGap = dp(8f)
            layoutParams = lp(top = 12f)
        }
        meta.addView(metaPill(formatDuration(reminder.minutes, lang)))
        meta.addView(metaPill(if (history) s(R.string.list_completed) else formatClock(reminder.dueAt, lang)))
        meta.addView(metaPill(s(if (reminder.hasVideo) R.string.list_hasVideo else R.string.list_noVideo)))
        card.addView(meta)

        val actions = FlowLayout(this).apply {
            hGap = dp(10f)
            vGap = dp(10f)
            layoutParams = lp(top = 14f)
        }
        if (reminder.hasVideo) {
            actions.addView(actionButton(s(R.string.btn_watchVideo), Btn.GLASS) { openVideo(reminder) })
        }
        if (reminder.hasAudio) {
            actions.addView(actionButton(s(R.string.btn_playVoice), Btn.GLASS) { playVoiceNote(reminder) })
        }
        if (history) {
            actions.addView(actionButton(s(R.string.btn_delete), Btn.DANGER_OUTLINE) { confirmDelete(reminder) })
        } else {
            // Running reminders: a clear X cancel that always asks first.
            actions.addView(actionButton("✕  " + s(R.string.btn_cancelReminder), Btn.DANGER_OUTLINE) { confirmCancel(reminder) })
        }
        if (actions.childCount > 0) card.addView(actions)
        if (!history) {
            val done = hugeButton(s(R.string.btn_done), Btn.PRIMARY) { handleAction("done", reminder) }
            card.addView(done, lp(top = 12f))
        }
        return card
    }

    private fun renderReminders() {
        if (!::activeList.isInitialized) return
        val active = activeReminders(reminders)
        val history = historyReminders(reminders)

        activeList.removeAllViews()
        badgeUpdaters.clear()
        activeEmpty.visibility = if (active.isEmpty()) View.VISIBLE else View.GONE
        selectedReminderId = KnobSelection.reconcile(selectedReminderId, reminders)
        for (r in active) {
            activeList.addView(reminderCard(r, history = false), lp(bottom = 12f))
        }
        renderActiveHeader(active)
        renderKnobMode()

        historyList.removeAllViews()
        historyEmpty.visibility = if (history.isEmpty()) View.VISIBLE else View.GONE
        for (r in history) {
            historyList.addView(reminderCard(r, history = true), lp(bottom = 12f))
        }
        updateCountdownRing()
    }

    // ---------------------------------------------------------------- reminder colours

    private fun reminderColor(reminder: Reminder): Int =
        ReminderColors.colorForSlot(reminder.colorSlot, palette.isLight)

    /** Round chip in the reminder's colour with its number, so colour is never the only cue. */
    private fun colorChip(reminder: Reminder): TextView {
        val color = reminderColor(reminder)
        return TextView(this).apply {
            text = ReminderColors.displayNumber(reminder.colorSlot).toString()
            gravity = Gravity.CENTER
            includeFontPadding = false
            typeface = Ui.typeface(true, settings.clearFont)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, baseSp * 1.05f)
            setTextColor(if (palette.isLight) ReminderColors.lightChipInk(color) else palette.bg)
            background = Ui.oval(this@MainActivity, color, 2f, color)
            contentDescription = s(R.string.list_reminderNumber, ReminderColors.displayNumber(reminder.colorSlot).toString())
        }
    }

    /**
     * The coloured-dots "N active" pill above the dial was removed (redundant with the
     * cards). The list header below keeps a plain count when two or more run.
     */
    private fun renderActiveHeader(active: List<Reminder>) {
        if (!::activeHeader.isInitialized) return
        val text = if (active.size >= 2) {
            s(R.string.list_active) + " · " + s(R.string.list_activeCount, active.size.toString())
        } else {
            s(R.string.list_active)
        }
        if (activeHeader.text.toString() != text) activeHeader.text = text
    }

    private fun onReminderCardTapped(reminder: Reminder) {
        selectedReminderId = KnobSelection.tap(selectedReminderId, reminder.id)
        renderReminders()
        updateCountdownRing()
    }

    /** Back to setting a new reminder (turn, steppers, re-tap, or "New reminder"). */
    private fun leaveViewing() {
        if (selectedReminderId == null) return
        selectedReminderId = KnobSelection.afterKnobTurn(selectedReminderId)
        renderReminders()
        updateCountdownRing()
        updateDurationUi()
    }

    /** Updates the note, the "New reminder" button and the draft note for the current knob mode. */
    private fun renderKnobMode() {
        if (!::viewNote.isInitialized) return
        val viewed = KnobSelection.selected(selectedReminderId, reminders)
        val viewing = viewed != null
        viewNote.visibility = if (viewing) View.VISIBLE else View.GONE
        newReminderButton.visibility = if (viewing) View.VISIBLE else View.GONE
        if (viewing && viewed != null) {
            viewNote.text = s(R.string.composer_viewingNote, viewed.task)
            draftNote.visibility = View.GONE
        } else {
            val note = KnobPolicy.showDraftNote(reminders, System.currentTimeMillis())
            draftNote.visibility = if (note) View.VISIBLE else View.GONE
            draftNote.text = if (note) s(R.string.composer_draftNote) else ""
        }
    }

    private fun confirmCancel(reminder: Reminder) {
        val content = dialogCard(borderColor = reminderColor(reminder))
        val head = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        head.addView(colorChip(reminder), LinearLayout.LayoutParams(dp(44f), dp(44f)).apply { marginEnd = dp(12f) })
        head.addView(tv(s(R.string.cancel_title), 1.3f, true, palette.ink, Gravity.START).apply {
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        })
        content.addView(head)
        content.addView(tv(s(R.string.cancel_body, reminder.task), 1.05f, false, palette.inkSoft, Gravity.START).apply {
            layoutParams = lp(top = 12f)
            textDirection = View.TEXT_DIRECTION_FIRST_STRONG
        })
        val dialog = cardDialog(content)
        val keep = hugeButton(s(R.string.cancel_keep), Btn.PRIMARY) { dialog.dismiss() }
        content.addView(keep, lp(top = 20f))
        val wantsMedia = addMediaOption(content, reminder)
        val yes = hugeButton("✕  " + s(R.string.cancel_confirm), Btn.DANGER_OUTLINE) {
            dialog.dismiss()
            handleAction("delete", reminder, wantsMedia())
        }
        content.addView(yes, lp(top = 12f))
        dialog.show()
    }

    /** Finished reminder: confirm delete, with the optional recording removal. */
    private fun confirmDelete(reminder: Reminder) {
        if (!reminder.hasVideo && !reminder.hasAudio) {
            handleAction("delete", reminder)
            return
        }
        val content = dialogCard(borderColor = palette.glassBorder)
        content.addView(tv(s(R.string.delete_title), 1.3f, true, palette.ink, Gravity.START))
        content.addView(tv(reminder.task, 1.05f, false, palette.inkSoft, Gravity.START).apply {
            layoutParams = lp(top = 12f)
            textDirection = View.TEXT_DIRECTION_FIRST_STRONG
        })
        val wantsMedia = addMediaOption(content, reminder)
        val dialog = cardDialog(content)
        content.addView(hugeButton(s(R.string.cancel_keep), Btn.PRIMARY) { dialog.dismiss() }, lp(top = 20f))
        content.addView(hugeButton(s(R.string.btn_delete), Btn.DANGER_OUTLINE) {
            dialog.dismiss()
            handleAction("delete", reminder, wantsMedia())
        }, lp(top = 12f))
        dialog.show()
    }

    /**
     * Checkbox "Also delete the recording from the phone", off by default.
     * Only shown when the reminder has a video or voice recording. Returns a reader of its state.
     */
    private fun addMediaOption(content: LinearLayout, reminder: Reminder): () -> Boolean {
        if (!reminder.hasVideo && !reminder.hasAudio) return { false }
        var checked = false
        val box = tv("☐  " + s(R.string.delete_mediaOption), 1.02f, true, palette.ink, Gravity.START).apply {
            isClickable = true
            isFocusable = true
            minimumHeight = dp(56f)
            setPadding(dp(16f), dp(12f), dp(16f), dp(12f))
            background = glassCard(18f, palette.glassBorder, strokeDp = 2f)
            layoutParams = lp(top = 16f)
            contentDescription = s(R.string.delete_mediaOption)
        }
        box.setOnClickListener {
            checked = !checked
            box.text = (if (checked) "☑  " else "☐  ") + s(R.string.delete_mediaOption)
            box.contentDescription = s(R.string.delete_mediaOption) + (if (checked) " ✓" else "")
        }
        content.addView(box)
        return { checked }
    }

    private fun handleAction(action: String, reminder: Reminder, deleteMedia: Boolean = false) {
        when (action) {
            "done" -> {
                reminders = reminders.map { if (it.id == reminder.id) markDone(it) else it }.toMutableList()
                store.saveReminders(reminders)
                ReminderScheduler.cancel(this, reminder.id)
                toast(s(R.string.toast_reminderDone, reminder.task))
                renderReminders()
            }
"delete" -> {
                reminders = store.loadReminders()
                if (!reminders.any { it.id == reminder.id }) return
                val current = reminders.first { it.id == reminder.id }
                UndoDeletes.init(this).begin(reminders, current, deleteMedia)
                reminders = reminders.filter { it.id != reminder.id }.toMutableList()
                store.saveReminders(reminders)
                ReminderScheduler.cancel(this, reminder.id)
                if (previewId == reminder.id) stopVoicePreview()
                if (alarmLaunchId == reminder.id) alarmLaunchId = null
                renderReminders()
                renderUndoBar()
            }
        }
    }

    private fun renderUndoBar() {
        val bar = undoBar ?: return
        bar.removeAllViews()
        val entry = UndoDeletes.pending()
        if (entry == null) {
            bar.visibility = View.GONE
            return
        }
        val labels = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        labels.addView(tv(s(R.string.undo_message), 1.12f, true, palette.ink, Gravity.START))
        labels.addView(tv(entry.reminder.task, 1.0f, false, palette.inkSoft, Gravity.START).apply {
            maxLines = 2
            ellipsize = android.text.TextUtils.TruncateAt.END
            textDirection = View.TEXT_DIRECTION_FIRST_STRONG
        })
        bar.addView(labels, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
            marginEnd = dp(10f)
        })
        val undo = button(s(R.string.undo_action), Btn.PRIMARY) {
            val restored = UndoDeletes.undo(this)
            reminders = store.loadReminders()
            renderReminders()
            renderUndoBar()
            if (restored != null) applyHint(s(R.string.undo_restored, restored.task), "ok")
        }.apply {
            minimumWidth = dp(112f)
            minimumHeight = dp(maxOf(64f, tapDp))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, maxOf(22f, baseSp * 1.2f))
            setPadding(dp(20f), dp(10f), dp(20f), dp(10f))
        }
        bar.addView(undo, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        bar.visibility = View.VISIBLE
        bar.bringToFront()
    }    private fun tick() {
        if (!::activeList.isInitialized) return
        val now = System.currentTimeMillis()
        for (update in badgeUpdaters) update()
        updateCountdownRing(now)
        val due = nextDueReminder(reminders, now)
        if (due != null && alarmLaunchId != due.id) {
            alarmLaunchId = due.id
            AlarmActivity.launch(this, due.id)
        }
    }

    /**
     * Drives the knob's mint arc after Start: the next pending reminder winds the
     * same line down toward zero until its alarm fires.
     */
    /**
     * The dial ring. Normally it shows the draft for the NEXT reminder, in the colour
     * that reminder will get (knob protection: never a running countdown). When a
     * card is tapped, it views that running reminder: its colour, its remaining arc
     * and its remaining time, without letting the knob change it.
     */
    private fun updateCountdownRing(now: Long = System.currentTimeMillis()) {
        if (!::knob.isInitialized) return
        selectedReminderId = KnobSelection.reconcile(selectedReminderId, reminders)
        val viewed = KnobSelection.selected(selectedReminderId, reminders)
        val slot = KnobSelection.dialSlot(selectedReminderId, reminders)
        if (voiceRecording) knob.recordingSlot = RecordingArcPolicy.slot(selectedReminderId, reminders)
        knob.ringColor = ReminderColors.colorForSlot(slot, palette.isLight)
        val labelSlot = if (voiceRecording) knob.recordingSlot else slot
        renderGuidance()
        val label = when {
            voiceRecording -> s(R.string.ring_recording, ReminderColors.displayNumber(labelSlot).toString())
            viewed != null -> ReminderLabels.text(viewed, lang)
            else -> s(R.string.ring_new, ReminderColors.displayNumber(labelSlot).toString())
        }
        if (::ringLabel.isInitialized) {
            ringLabel.visibility = if (knob.visibility == View.VISIBLE) View.VISIBLE else View.GONE
            if (ringLabel.text.toString() != label) {
                ringLabel.text = label
                ringLabel.contentDescription = label
            }
        }
        knob.reduceMotion = settings.reduceMotion
        knob.animatorScale = RingMotion.animatorScale(this)
        if (viewed == null) {
            if (knob.viewing) {
                knob.viewing = false
                knob.minutes = knobMinutes
            }
            // Knob protection: the knob ring always shows the draft for the next reminder.
            val next = if (KnobPolicy.knobShowsRunningCountdown()) activeReminders(reminders).firstOrNull { !it.fired } else null
            if (next == null) {
                if (knob.countdownActive) {
                    knob.countdownActive = false
                    knob.countdownFraction = 0f
                }
            } else {
                val total = (next.dueAt - next.createdAt).coerceAtLeast(1L)
                val span = minOf(total, next.minutes * 60_000L).coerceAtLeast(1L)
                val remaining = ((next.dueAt - now).toFloat() / span.toFloat()).coerceIn(0f, 1f)
                knob.countdownActive = true
                knob.countdownFraction = remaining
            }
            val description = s(R.string.composer_knobAria, formatDuration(knobMinutes, lang)) + ", " + label
            if (knob.contentDescription?.toString() != description) knob.contentDescription = description
            renderKnobMode()
            return
        }
        knob.viewing = true
        knob.countdownActive = true
        knob.countdownFraction = KnobSelection.remainingFraction(viewed, now)
        val leftMs = (viewed.dueAt - now).coerceAtLeast(0L)
        if (leftMs < 60_000L) {
            knob.viewMain = ((leftMs + 999L) / 1000L).toString()
            knob.viewUnit = s(R.string.composer_secondsUnit)
        } else {
            val mins = ((leftMs + 59_999L) / 60_000L).toInt()
            knob.viewMain = mins.toString()
            knob.viewUnit = if (lang == "ar") "دقيقة" else "min"
        }
        knob.viewOf = s(R.string.composer_ofDuration, formatDuration(viewed.minutes, lang))
        knob.contentDescription = ReminderLabels.text(viewed, lang) + ", " + knob.viewMain + " " + knob.viewUnit + ", " + knob.viewOf
        renderKnobMode()
    }

    private fun playVoiceNote(reminder: Reminder) {
        if (previewId == reminder.id && previewPlayer?.isPlaying == true) {
            stopVoicePreview()
            return
        }
        stopVoicePreview()
        val file = store.audioFile(reminder.id)
        if (!file.exists()) {
            toast(s(R.string.composer_voiceRecordError))
            return
        }
        stopSpeaking()
        try {
            val mp = MediaPlayer()
            mp.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build(),
            )
            mp.setDataSource(file.absolutePath)
            mp.prepare()
            mp.setOnCompletionListener { stopVoicePreview() }
            mp.setOnErrorListener { _, _, _ ->
                stopVoicePreview()
                true
            }
            mp.start()
            previewPlayer = mp
            previewId = reminder.id
        } catch (e: Exception) {
            AppLog.e("VoiceNote", "voice note preview failed", e)
            stopVoicePreview()
            toast(s(R.string.composer_voiceRecordError))
        }
    }

    private fun stopVoicePreview() {
        val mp = previewPlayer
        previewPlayer = null
        previewId = null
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

    // ---------------------------------------------------------------- record guidance

    private fun timerTarget(): View = when {
        !settings.knobEnabled -> durationOff
        settings.durationControl == "number" -> durationInput
        settings.durationControl == "steppers" -> steppers
        else -> knob
    }

    private fun installGuidanceAccessibility() {
        val controls = listOf(btnMic, btnCamera, knob, steppers, durationInput, durationOff, saveButton)
        controls.forEachIndexed { index, view ->
            if (view.id == View.NO_ID) view.id = View.generateViewId()
        }
        for (view in controls) {
            view.accessibilityDelegate = object : View.AccessibilityDelegate() {
                override fun onInitializeAccessibilityNodeInfo(host: View, info: AccessibilityNodeInfo) {
                    super.onInitializeAccessibilityNodeInfo(host, info)
                    val mode = settings.recordGuidance
                    if (!RecordGuidance.active(guidance, mode)) return
                    val step = when {
                        host === btnMic && guidance.source == RecordGuidance.Source.VOICE -> 1
                        host === btnCamera && guidance.source == RecordGuidance.Source.VIDEO -> 1
                        host === timerTarget() -> 2
                        host === saveButton -> 3
                        else -> 0
                    }
                    if (step == 0) return
                    val extra = if (RecordGuidance.showsSteps(mode)) {
                        guidanceDescription(step)
                    } else if (step == 2) {
                        s(R.string.guidance_quickTimer)
                    } else if (step == 3) {
                        s(R.string.guidance_quickStart, formatDuration(settings.effectiveMinutes(knobMinutes), lang))
                    } else {
                        return
                    }
                    val base = info.contentDescription?.toString()?.takeIf { it.isNotBlank() }
                        ?: info.text?.toString()?.takeIf { it.isNotBlank() }
                        ?: if (host === btnCamera) s(R.string.btn_camera) else ""
                    info.contentDescription = if (base.isBlank()) extra else base + ". " + extra
                    info.addAction(AccessibilityNodeInfo.AccessibilityAction(
                        R.id.guidance_cancel_action,
                        s(R.string.guidance_cancel),
                    ))
                }

                override fun performAccessibilityAction(host: View, action: Int, args: Bundle?): Boolean {
                    if (action == R.id.guidance_cancel_action && RecordGuidance.active(guidance, settings.recordGuidance)) {
                        endGuidance()
                        return true
                    }
                    return super.performAccessibilityAction(host, action, args)
                }
            }
        }
    }

    private fun guidanceDescription(step: Int): String {
        val base = when (step) {
            1 -> s(R.string.guidance_step1)
            2 -> s(R.string.guidance_step2)
            else -> s(R.string.guidance_step3)
        }
        return if (RecordGuidance.completed(guidance, step)) base + " (" + s(R.string.guidance_completed) + ")" else base
    }

    private fun finishRecordingGuidance(source: RecordGuidance.Source) {
        guidance = RecordGuidance.recorded(settings.recordGuidance, source)
        if (guidance.phase != RecordGuidance.Phase.IDLE && selectedReminderId != null) {
            selectedReminderId = null
            renderReminders()
            updateDurationUi()
        }
        renderGuidance()
        if (guidance.focusTimer) scheduleGuidanceFocus()
    }

    private fun guidanceTimeChosen() {
        val next = RecordGuidance.timeChosen(guidance)
        if (next != guidance) {
            guidance = next
            renderGuidance()
        }
    }

    private fun endGuidance() {
        guidance = RecordGuidance.end()
        renderGuidance()
    }

    private fun scheduleGuidanceFocus() {
        if (!::scroll.isInitialized) return
        scroll.postDelayed({
            if (isFinishing || isDestroyed || !hasWindowFocus()) return@postDelayed
            val mode = settings.recordGuidance
            if (!guidance.focusTimer || !RecordGuidance.active(guidance, mode) || !RecordGuidance.quickStart(mode)) return@postDelayed
            val timer = timerTarget()
            if (!timer.isShown) return@postDelayed

            // Bring the timer and, where possible, the Start button into view.
            val content = scroll.getChildAt(0)
            val base = IntArray(2)
            content.getLocationInWindow(base)
            fun topOf(v: View): Int {
                val loc = IntArray(2)
                v.getLocationInWindow(loc)
                return loc[1] - base[1]
            }
            val insets = scroll.rootWindowInsets
            @Suppress("DEPRECATION")
            val topInset = insets?.systemWindowInsetTop ?: 0
            @Suppress("DEPRECATION")
            val bottomInset = insets?.systemWindowInsetBottom ?: 0
            val timerTop = topOf(timer)
            val saveBottom = topOf(saveButton) + saveButton.height
            val visibleTop = scroll.scrollY + topInset
            val visibleBottom = scroll.scrollY + scroll.height - bottomInset
            if (timerTop < visibleTop || saveBottom > visibleBottom) {
                val available = (scroll.height - topInset - bottomInset).coerceAtLeast(0)
                val target = if (saveBottom - timerTop + dp(16f) <= available) {
                    saveBottom + dp(8f) - (scroll.height - bottomInset)
                } else {
                    // Keep Start reachable for one tap, without losing the timer entirely.
                    maxOf(timerTop - topInset, saveBottom + dp(8f) - (scroll.height - bottomInset))
                }
                val y = target.coerceIn(0, maxOf(0, content.height - scroll.height))
                if (settings.reduceMotion || RingMotion.animatorScale(this) == 0f) scroll.scrollTo(0, y)
                else scroll.smoothScrollTo(0, y)
            }
            guidance = RecordGuidance.focusHandled(guidance)
            val accessibility = getSystemService(Context.ACCESSIBILITY_SERVICE) as android.view.accessibility.AccessibilityManager
            if (accessibility.isEnabled) {
                timer.post {
                    timer.performAccessibilityAction(AccessibilityNodeInfo.ACTION_ACCESSIBILITY_FOCUS, null)
                }
            } else if (timer !== durationInput) {
                // Avoid focusing the number field, which would open the keyboard.
                timer.isFocusableInTouchMode = false
                timer.requestFocus()
            }
            renderGuidance()
        }, 250L)
    }

    private fun renderGuidance() {
        if (!::guidanceOverlay.isInitialized || !::saveButton.isInitialized || !::knob.isInitialized) return
        val mode = settings.recordGuidance
        val active = RecordGuidance.active(guidance, mode) && !voiceRecording
        val slot = ReminderColors.nextSlot(reminders)
        val color = ReminderColors.colorForSlot(slot, palette.isLight)
        val timer = timerTarget()
        val key = listOf(guidance.phase, guidance.source, mode, active, color, settings.durationControl, settings.knobEnabled, knobMinutes).joinToString("|")
        if (key == guidanceRenderKey) return
        guidanceRenderKey = key

        guidanceHighlights.forEach { it.foreground = null }
        guidanceHighlights.clear()

        val recorded: View = if (guidance.source == RecordGuidance.Source.VIDEO) btnCamera else btnMic
        guidanceOverlay.targets = listOf(recorded, timer, saveButton)
        for (i in 0..2) {
            val badge = guidanceOverlay.badges[i]
            val show = active && RecordGuidance.showsSteps(mode)
            badge.visibility = if (show) View.VISIBLE else View.GONE
            if (!show) continue
            val step = i + 1
            val completed = RecordGuidance.completed(guidance, step)
            val current = RecordGuidance.current(guidance, step)
            val label = when (step) {
                1 -> s(R.string.guidance_short1)
                2 -> s(R.string.guidance_short2)
                else -> s(R.string.guidance_short3)
            }
            val symbol = if (completed) "✓" else step.toString()
            // Step 2 shows its short label; the buttons themselves already name the other steps.
            badge.text = if (step == 2) symbol + "  " + label else symbol
            badge.setTextSize(TypedValue.COMPLEX_UNIT_SP, if (step == 2) 14f else 15f)
            badge.typeface = Ui.typeface(true, settings.clearFont)
            badge.setTextColor(
                if (current) {
                    if (palette.isLight) ReminderColors.lightChipInk(color) else palette.bg
                } else if (completed) palette.ink else palette.inkSoft,
            )
            val size = dp(30f)
            badge.minimumWidth = size
            badge.minimumHeight = size
            badge.setPadding(if (step == 2) dp(10f) else 0, 0, if (step == 2) dp(10f) else 0, 0)
            badge.background = Ui.solid(
                this,
                if (current) color else palette.bg2,
                100f,
                if (current) 2f else 1.5f,
                if (current || completed) color else palette.line,
            )
            badge.contentDescription = guidanceDescription(step)
            badge.clearAnimation()
        }

        saveButton.text = "✓  " + s(R.string.btn_save)
        if (active) {
            if (RecordGuidance.highlightTimer(guidance, mode)) {
                timer.foreground = Ui.solid(this, Color.TRANSPARENT, 24f, 3f, color)
                guidanceHighlights.add(timer)
            }
            if (RecordGuidance.highlightStart(guidance, mode)) {
                saveButton.foreground = Ui.solid(this, Color.TRANSPARENT, 100f, 4f, if (palette.isLight) palette.ink else color)
                guidanceHighlights.add(saveButton)
            }
        }
        guidanceOverlay.requestLayout()
        guidanceOverlay.invalidate()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus && guidance.focusTimer) scheduleGuidanceFocus()
    }

    // ---------------------------------------------------------------- composer save

    private fun saveReminder() {
        stopSpeaking()
        // Default name follows the active set: lowest number no active reminder uses,
        // lined up with the colour slot (Reminder 1 = mint, Reminder 2 = gold, ...).
        val newSlot = ReminderColors.nextSlot(reminders)
        val task = s(R.string.task_autoNumber, DefaultNames.numberForNew(reminders).toString())
        val minutes = settings.effectiveMinutes(knobMinutes)
        val now = System.currentTimeMillis()
        val id = store.newId(now)
        val hadVideo = pendingVideo
        var hasVideo = false
        if (hadVideo) {
            try {
                val pending = store.pendingVideoFile()
                val dest = store.videoFile(id)
                if (dest.exists()) dest.delete()
                if (pending.exists()) {
                    if (!pending.renameTo(dest)) {
                        pending.copyTo(dest, overwrite = true)
                        pending.delete()
                    }
                    hasVideo = dest.exists()
                }
            } catch (_: Exception) {
                hasVideo = false
            }
        }
        val hadAudio = pendingAudio
        var hasAudio = false
        var savedAudioSeconds = 0
        if (hadAudio) {
            try {
                val pendingAudioFile = store.pendingAudioFile()
                val audioDest = store.audioFile(id)
                if (audioDest.exists()) audioDest.delete()
                if (pendingAudioFile.exists()) {
                    if (!pendingAudioFile.renameTo(audioDest)) {
                        pendingAudioFile.copyTo(audioDest, overwrite = true)
                        pendingAudioFile.delete()
                    }
                    hasAudio = audioDest.exists()
                    savedAudioSeconds = if (hasAudio) pendingAudioSeconds else 0
                }
            } catch (e: Exception) {
                AppLog.e("SaveReminder", "audio persist failed", e)
                hasAudio = false
            }
        }
        val reminder = Reminder(
            id = id,
            task = task,
            minutes = minutes,
            createdAt = now,
            dueAt = now + minutes * 60_000L,
            lang = lang,
            recordedBy = when {
                hasVideo -> "camera"
                hasAudio -> "voice"
                else -> inputSource
            },
            hasVideo = hasVideo,
            videoSeconds = if (hasVideo) pendingVideoSeconds else 0,
            hasAudio = hasAudio,
            audioSeconds = savedAudioSeconds,
            durationSelectedBy = if (settings.knobEnabled) "user" else "default",
        )
        reminders.add(reminder.copy(colorSlot = newSlot))
        selectedReminderId = null
        store.saveReminders(reminders)
        ReminderScheduler.schedule(this, reminder)

        if (!ReminderScheduler.canScheduleExact(this) && !store.exactAsked) {
            store.exactAsked = true
            ReminderScheduler.requestExactAlarmAccess(this)
        }

        pendingVideo = false
        pendingVideoSeconds = 0
        pendingAudio = false
        pendingAudioSeconds = 0
        inputSource = "manual"
        endGuidance()
        renderVideoChip()
        renderAudioChip()
        val msg = s(R.string.composer_savedToast, reminder.task)
        applyHint(msg, "ok")
        toast(msg)
        renderReminders()
        updateCountdownRing()
        knobSound?.confirm(settings)
    }

    // ---------------------------------------------------------------- welcome & navigation

    private fun showWelcome() {
        if (store.welcomeSeen || welcomeDialog?.isShowing == true) return
        val card = dialogCard(borderColor = palette.accent)
        card.gravity = Gravity.CENTER_HORIZONTAL
        card.addView(tv(s(R.string.welcome_title), 1.7f, true, palette.ink, Gravity.CENTER))
        card.addView(tv(s(R.string.welcome_subtitle), 1.08f, false, palette.inkSoft, Gravity.CENTER).apply {
            layoutParams = lp(top = 8f, bottom = 8f)
        })
        val dialog = cardDialog(card, cancelable = false)
        welcomeDialog = dialog
        dialog.setOnDismissListener { if (welcomeDialog === dialog) welcomeDialog = null }
        val ar = hugeButton(s(R.string.welcome_arabic), Btn.PRIMARY) {
            dialog.dismiss()
            chooseLanguage("ar")
        }
        ar.layoutParams = lp(top = 16f, bottom = 12f)
        ar.typeface = Typeface.create("sans-serif", Typeface.BOLD)
        card.addView(ar)
        val en = hugeButton(s(R.string.welcome_english), Btn.GLASS) {
            dialog.dismiss()
            chooseLanguage("en")
        }
        card.addView(en)
        dialog.show()
        readAloud(s(R.string.welcome_title))
    }

    private fun chooseLanguage(language: String) {
        settings = settings.update("lang", language)
        store.saveSettings(settings)
        store.welcomeSeen = true
        recreate()
    }

    private fun openSettings() {
        stopSpeaking()
        startActivity(Intent(this, SettingsActivity::class.java))
    }

    companion object {
        private const val REQ_MIC = 101
        private const val REQ_NOTIFICATIONS = 102
        private const val REQ_VIDEO = 201

        private const val STATE_KNOB = "knob"
        private const val STATE_VIDEO = "video"
        private const val STATE_VIDEO_SECONDS = "videoSeconds"
        private const val STATE_AUDIO = "audio"
        private const val STATE_AUDIO_SECONDS = "audioSeconds"
        private const val STATE_SOURCE = "source"
        private const val STATE_HINT = "hint"
        private const val STATE_HINT_KIND = "hintKind"
    }
}
