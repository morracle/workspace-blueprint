package com.nseet.app

import android.app.Activity
import android.app.Dialog
import android.content.Context
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.MediaController
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import android.widget.VideoView
import org.json.JSONObject
import java.util.Locale

enum class Btn { GLASS, PRIMARY, GOLD, GHOST, DANGER_OUTLINE, PERI, DANGER }

/**
 * Shared plumbing: applies the app's language (Arabic RTL / English LTR) as the
 * Activity's locale, loads settings + palette, and offers small factories for the
 * Good Scale-styled views (there is no XML layout; the UI is built in code).
 */
abstract class BaseActivity : Activity() {
    lateinit var store: Store
    lateinit var settings: Settings
    lateinit var palette: Palette

    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var pendingSpeech: String? = null
    private var speechDoneCallback: (() -> Unit)? = null

    override fun attachBaseContext(newBase: Context) {
        val prefs = newBase.applicationContext.getSharedPreferences("nseet", Context.MODE_PRIVATE)
        val s = try {
            if (prefs.contains(Store.KEY_SETTINGS)) {
                Settings.fromJson(JSONObject(prefs.getString(Store.KEY_SETTINGS, "{}") ?: "{}"))
            } else {
                Settings()
            }
        } catch (e: Exception) {
            Settings()
        }
        val locale = Locale(s.lang)
        Locale.setDefault(locale)
        val config = Configuration(newBase.resources.configuration)
        config.setLocale(locale)
        config.setLayoutDirection(locale)
        super.attachBaseContext(newBase.createConfigurationContext(config))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AppLog.init(applicationContext)
        Ui.initFonts(applicationContext)
        store = Store(this)
        CaregiverConsent.migrate(applicationContext)
        UndoDeletes.init(applicationContext)
        reloadSettings()
        TapSound.init(applicationContext)
        TapSound.install(window, this)
    }

    /** Re-read settings, rebuild the palette and apply system bar colours. */
    fun reloadSettings() {
        settings = store.loadSettings()
        palette = paletteFor(settings)
        Ui.uiLang = settings.lang
        window.statusBarColor = palette.bg
        window.navigationBarColor = palette.bg
        window.setBackgroundDrawable(ColorDrawable(palette.bg))
        window.decorView.setBackgroundColor(palette.bg)
        @Suppress("DEPRECATION")
        var flags = window.decorView.systemUiVisibility
        @Suppress("DEPRECATION")
        val lightFlags = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
        @Suppress("DEPRECATION")
        flags = if (settings.mode == "light" && !settings.highContrast) flags or lightFlags else flags and lightFlags.inv()
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility = flags
        window.decorView.layoutDirection =
            if (settings.lang == "ar") View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR
    }

    val lang: String get() = settings.lang
    val baseSp: Float get() = Settings.TEXT_SIZE_SP[settings.textSize] ?: 18f
    val tapDp: Float get() = if (settings.biggerButtons) 80f else 64f
    val gapDp: Float get() = if (settings.moreSpacing) 24f else 16f
    val cardPadDp: Float get() = if (settings.moreSpacing) 26f else 20f

    fun dp(v: Float): Int = Ui.dp(this, v)
    fun dp(v: Int): Int = Ui.dp(this, v)

    fun s(resId: Int): String = getString(resId)
    fun s(resId: Int, vararg args: Any): String = getString(resId, *args)

    /** LinearLayout params helper with dp margins (margins are start/end so they mirror in RTL). */
    fun lp(
        w: Int = ViewGroup.LayoutParams.MATCH_PARENT,
        h: Int = ViewGroup.LayoutParams.WRAP_CONTENT,
        top: Float = 0f,
        bottom: Float = 0f,
        start: Float = 0f,
        end: Float = 0f,
        weight: Float = 0f,
    ): LinearLayout.LayoutParams = LinearLayout.LayoutParams(w, h).apply {
        setMargins(dp(start), dp(top), dp(end), dp(bottom))
        marginStart = dp(start)
        marginEnd = dp(end)
        this.weight = weight
    }

    fun gap(parent: LinearLayout, heightDp: Float) {
        parent.addView(View(this), LinearLayout.LayoutParams(1, dp(heightDp)))
    }

    fun divider(color: Int = palette.line): View = View(this).apply {
        background = Ui.solid(this@BaseActivity, color, 2f)
        layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(1.5f))
    }

    fun icon(resId: Int, sizeDp: Float, tint: Int): ImageView = ImageView(this).apply {
        setImageResource(resId)
        setColorFilter(tint)
        layoutParams = LinearLayout.LayoutParams(dp(sizeDp), dp(sizeDp))
        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
    }

    // ---------------------------------------------------------------- text + buttons

    fun tv(
        text: CharSequence = "",
        mult: Float = 1f,
        bold: Boolean = false,
        color: Int = palette.ink,
        gravity: Int = Gravity.START,
    ): TextView = TextView(this).apply {
        this.text = text
        setTextSize(TypedValue.COMPLEX_UNIT_SP, baseSp * mult)
        typeface = Ui.typeface(bold, settings.clearFont)
        setTextColor(color)
        this.gravity = gravity
        includeFontPadding = false
        if (settings.moreSpacing) setLineSpacing(0f, 1.3f)
    }

    fun pill(
        text: CharSequence,
        fill: Int,
        stroke: Int,
        color: Int,
        mult: Float = 0.92f,
        strokeDp: Float = 2f,
    ): TextView = tv(text, mult, true, color, Gravity.CENTER).apply {
        background = Ui.solid(this@BaseActivity, fill, 100f, strokeDp, stroke)
        setPadding(dp(14f), dp(6f), dp(14f), dp(6f))
    }

    fun styleButton(v: TextView, style: Btn) {
        val bg: Drawable
        val fg: Int
        val ripple: Int
        when (style) {
            Btn.PRIMARY -> {
                bg = keyOrFlat(
                    KeyDrawable(palette, density, 100f, lighten(palette.accent, 0.22f), darken(palette.accent, 0.04f), palette.lipMint, palette.accent),
                    Ui.gradient(this, lighten(palette.accent, 0.22f), darken(palette.accent, 0.04f), 100f, 2f, palette.accent),
                )
                fg = palette.accentInk
                ripple = withAlpha(Color.WHITE, 0.22f)
            }
            Btn.GOLD -> {
                bg = keyOrFlat(
                    KeyDrawable(palette, density, 100f, palette.goldGloss, palette.gold, palette.lipGold, palette.gold),
                    Ui.gradient(this, lighten(palette.gold, 0.18f), darken(palette.gold, 0.05f), 100f, 2f, palette.gold),
                )
                fg = palette.goldInk
                ripple = withAlpha(Color.BLACK, 0.18f)
            }
            Btn.PERI -> {
                bg = Ui.gradient(this, withAlpha(palette.peri, 0.36f), withAlpha(palette.peri, 0.16f), 24f, 2f, palette.peri)
                fg = palette.periInk
                ripple = withAlpha(palette.peri, 0.28f)
            }
            Btn.GHOST -> {
                bg = Ui.solid(this, Color.TRANSPARENT, 100f)
                fg = palette.accent
                ripple = palette.accentSoft
            }
            Btn.DANGER_OUTLINE -> {
                bg = Ui.solid(this, palette.dangerSoft, 100f, 2f, palette.danger)
                fg = palette.danger
                ripple = withAlpha(palette.danger, 0.22f)
            }
            Btn.DANGER -> {
                bg = Ui.solid(this, palette.danger, 100f, 2f, palette.danger)
                fg = palette.dangerInk
                ripple = withAlpha(Color.WHITE, 0.2f)
            }
            Btn.GLASS -> {
                bg = GlassBlockDrawable(
                    palette, density, 100f, palette.glassTop, palette.glassBottom, palette.glassBorderSoft,
                    strokeDp = 2f, headerBand = false,
                )
                fg = palette.ink
                ripple = palette.accentSoft
            }
        }
        v.setTextColor(fg)
        v.background = Ui.pressable(this, bg, ripple)
        v.alpha = if (v.isEnabled) 1f else 0.45f
    }

    val density: Float get() = resources.displayMetrics.density

    /** Chunky key look, except in high contrast where the old flat style stays. */
    fun keyOrFlat(key: Drawable, flat: Drawable): Drawable = if (palette.glassFx) key else flat

    /** Glass-block card background (header band, lit rim, inner wall, bottom lip). */
    fun glassCard(radiusDp: Float = 26f, borderColor: Int = palette.glassBorder, top: Int = palette.glassTop, bottom: Int = palette.glassBottom, strokeDp: Float = 2f): Drawable =
        GlassBlockDrawable(palette, density, radiusDp, top, bottom, borderColor, strokeDp)

    fun button(text: CharSequence, style: Btn = Btn.GLASS, onClick: () -> Unit): TextView {
        val v = TextView(this).apply {
            this.text = text
            gravity = Gravity.CENTER
            isClickable = true
            isFocusable = true
            minimumHeight = dp(tapDp)
            setPadding(dp(22f), dp(12f), dp(22f), dp(12f))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, baseSp * 1.05f)
            typeface = Ui.typeface(true, settings.clearFont)
            includeFontPadding = false
            setOnClickListener {
                tapFeedback()
                onClick()
            }
        }
        styleButton(v, style)
        return v
    }

    fun hugeButton(text: CharSequence, style: Btn, onClick: () -> Unit): TextView =
        button(text, style, onClick).apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            minimumHeight = dp(tapDp + 16f)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, baseSp * 1.2f)
            setPadding(dp(24f), dp(16f), dp(24f), dp(16f))
        }

    fun setButtonEnabled(v: TextView, enabled: Boolean) {
        v.isEnabled = enabled
        v.alpha = if (enabled) 1f else 0.42f
    }

    // ---------------------------------------------------------------- containers

    fun page(): Pair<ScrollView, LinearLayout> {
        val scroll = ScrollView(this).apply {
            background = GlowDrawable(palette)
            isFillViewport = true
            layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        }
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18f), dp(18f), dp(18f), dp(52f))
        }
        scroll.addView(col, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT))
        return scroll to col
    }

    fun card(
        radiusDp: Float = 26f,
        borderColor: Int = palette.glassBorder,
        top: Int = palette.glassTop,
        bottom: Int = palette.glassBottom,
        strokeDp: Float = 2f,
    ): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        background = glassCard(radiusDp, borderColor, top, bottom, strokeDp)
        setPadding(dp(cardPadDp), dp(cardPadDp), dp(cardPadDp), dp(cardPadDp))
        layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
    }

    fun dialogCard(
        borderColor: Int = palette.glassBorder,
        top: Int = palette.glassTop,
        bottom: Int = palette.glassBottom,
    ): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        background = glassCard(30f, borderColor, top, bottom, 2f)
        setPadding(dp(24f), dp(24f), dp(24f), dp(24f))
        layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
    }

    fun styleInput(et: EditText, mult: Float = 1.25f) {
        et.background = WellDrawable(palette, density, 18f)
        et.setTextColor(palette.ink)
        et.setHintTextColor(withAlpha(palette.inkSoft, 0.85f))
        et.setTextSize(TypedValue.COMPLEX_UNIT_SP, baseSp * mult)
        et.typeface = Ui.typeface(true, settings.clearFont)
        et.setPadding(dp(18f), dp(12f), dp(18f), dp(12f))
        et.minimumHeight = dp(tapDp + 6f)
        et.includeFontPadding = false
    }

    fun cardDialog(
        content: LinearLayout,
        cancelable: Boolean = true,
        widthFraction: Float = 0.9f,
        maxWidthDp: Float = 560f,
        scrollable: Boolean = false,
    ): Dialog {
        val dialog = Dialog(this)
        val wrap = FrameLayout(this).apply { setPadding(dp(16f), dp(16f), dp(16f), dp(16f)) }
        if (scrollable) {
            val scroller = android.widget.ScrollView(this)
            scroller.addView(content)
            wrap.addView(scroller)
        } else {
            wrap.addView(content)
        }
        dialog.setContentView(wrap)
        dialog.setCancelable(cancelable)
        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        dialog.window?.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
        dialog.window?.setDimAmount(0.64f)
        dialog.setOnShowListener {
            val w = minOf((resources.displayMetrics.widthPixels * widthFraction).toInt(), dp(maxWidthDp))
            dialog.window?.setLayout(w, ViewGroup.LayoutParams.WRAP_CONTENT)
            TapSound.install(dialog.window, this)
        }
        return dialog
    }

    // ---------------------------------------------------------------- video playback

    /** Play a reminder's private on-device video in a glass dialog (or say it is gone). */
    fun openVideo(reminder: Reminder) {
        val file = store.videoFile(reminder.id)
        val card = dialogCard()
        card.addView(tv(s(R.string.video_title), 1.15f, true, palette.ink, Gravity.CENTER))
        val video: VideoView?
        if (!file.exists()) {
            video = null
            card.addView(tv(s(R.string.video_missing), 1f, false, palette.danger, Gravity.CENTER).apply {
                layoutParams = lp(top = 16f, bottom = 8f)
            })
        } else {
            val h = (resources.displayMetrics.widthPixels * 0.58f).toInt().coerceAtMost(dp(300f))
            video = object : VideoView(this@BaseActivity) {
                // Keep the video's aspect ratio and centre it in the dialog.
                override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
                    val w = MeasureSpec.getSize(widthMeasureSpec)
                    setMeasuredDimension(w, MeasureSpec.getSize(heightMeasureSpec))
                }
            }.apply {
                layoutParams = lp(h = h, top = 14f, bottom = 14f)

                // A SurfaceView draws behind the window. An opaque background on the view is
                // painted over that hole, which hid the picture (black screen, sound only).
                // No background here, and media-overlay order keeps it above the dialog window
                // but below the dialog's own views.
                setZOrderMediaOverlay(true)
            }
            val frame = FrameLayout(this).apply {
                layoutParams = lp(top = 14f, bottom = 14f)
            }
            video.layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, h, Gravity.CENTER)
            frame.addView(video)
            card.addView(frame)
        }
        val dialog = cardDialog(card)
        val close = button(s(R.string.video_close), Btn.PRIMARY) { dialog.dismiss() }
        close.layoutParams = lp(top = 4f)
        card.addView(close)
        dialog.setOnDismissListener {
            try {
                video?.stopPlayback()
            } catch (_: Exception) {
            }
        }
        dialog.show()
        if (video != null) {
            video.setVideoPath(file.absolutePath)
            val controller: MediaController = TapSound.mediaController(this)
            controller.setAnchorView(video)
            video.setMediaController(controller)
            video.setOnPreparedListener { mp ->
                mp.isLooping = false
                try {
                    video.start()
                } catch (_: Exception) {
                }
            }
            video.setOnErrorListener { _, _, _ ->
                toast(s(R.string.video_missing))
                true
            }
        }
    }

    // ---------------------------------------------------------------- feedback

    /**
     * Generic button-tap feedback.
     *
     * The web prototype gated taps by `vibrateOnTap` only (a 15 ms vibration).
     * On 2026-12-31 the user chose to ALSO gate taps by the global
     * `feedbackMode`, using the same channel table as alarm feedback
     * (see AlarmActivity.playFeedback):
     *   chime_vibrate -> beep + vibration (vibration still needs vibrateOnTap)
     *   both_video    -> beep + vibration for taps (the video part is alarm-only)
     *   chime_only    -> beep only
     *   spoken        -> taps are silent: speech is reserved for reminders and
     *                    voice/video confirmations, not every button press
     * Revert this table to the prototype rule (vibrateOnTap only) if the
     * experiment feels wrong.
     */
    fun tapFeedback() {
        val channels = FeedbackPolicy.forTap(settings.feedbackMode, settings.vibrateOnTap)
        AppLog.i(
            "NseetFB",
            "tapFeedback mode=${settings.feedbackMode} vibrateOnTap=${settings.vibrateOnTap} " +
                "chime=${channels.chime} vibe=${channels.vibration}",
        )
        // 2027-01-02: the old tap beep is removed; the soft click (TapSound) is the tap sound.
        if (channels.vibration) {
            try {
                val vibrator = getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
                vibrator.vibrate(VibrationEffect.createOneShot(15, VibrationEffect.DEFAULT_AMPLITUDE))
            } catch (e: Exception) {
                AppLog.w("NseetFB", "tap vibration failed", e)
            }
        }
    }

    /**
     * Confirmation cue for changing a setting (choice chip / switch). This is the
     * explicit "it changed" feedback the user asked for: a short tactile tick when
     * vibration is enabled, plus the app beep in chime modes. In `spoken` mode the
     * beep is suppressed (speech owns that mode) but the haptic tick still confirms.
     */
    fun selectionFeedback() {
        try {
            if (settings.vibrateOnTap) {
                val vibrator = getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
                vibrator.vibrate(VibrationEffect.createOneShot(24, VibrationEffect.DEFAULT_AMPLITUDE))
            }
        } catch (_: Exception) {
        }
        // 2027-01-02: no beep here any more; the soft click (TapSound) plays on the tap.
    }

    fun toast(text: CharSequence) {
        Toast.makeText(this, text, Toast.LENGTH_SHORT).show()
    }

    /** Speak text via Android TTS (used by read-aloud and the alarm's spoken mode). */
    fun speak(text: String, onDone: (() -> Unit)? = null) {
        if (text.isBlank()) {
            onDone?.invoke()
            return
        }
        pendingSpeech = text
        speechDoneCallback = onDone
        val fireDone: () -> Unit = {
            val cb = speechDoneCallback
            speechDoneCallback = null
            if (cb != null) runOnUiThread { cb() }
        }
        val installListener: (TextToSpeech) -> Unit = { engine ->
            engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) = Unit
                override fun onDone(utteranceId: String?) { fireDone() }
                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) { fireDone() }
                override fun onError(utteranceId: String?, errorCode: Int) { fireDone() }
            })
        }
        if (tts == null) {
            tts = TextToSpeech(applicationContext) { status ->
                ttsReady = status == TextToSpeech.SUCCESS
                if (ttsReady) {
                    tts?.let(installListener)
                    val langOk = applySpeechLanguage()
                    val say = pendingSpeech
                    pendingSpeech = null
                    if (say != null && langOk) {
                        val r = tts?.speak(say, TextToSpeech.QUEUE_FLUSH, null, "nseet")
                        if (r != TextToSpeech.SUCCESS) fireDone()
                    } else if (say != null) {
                        fireDone()
                    }
                } else {
                    pendingSpeech = null
                    fireDone()
                }
            }
        } else if (ttsReady) {
            try {
                tts?.let(installListener)
                if (!applySpeechLanguage()) {
                    pendingSpeech = null
                    fireDone()
                    return
                }
                val r = tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "nseet")
                pendingSpeech = null
                if (r != TextToSpeech.SUCCESS) fireDone()
            } catch (_: Exception) {
                pendingSpeech = null
                fireDone()
            }
        }
    }

    /** Use the app language; if that voice is missing, stay quiet instead of speaking another language. */
    private fun applySpeechLanguage(): Boolean = try {
        val locale = if (settings.lang == "ar") Locale("ar") else Locale.US
        val result = tts?.setLanguage(locale) ?: TextToSpeech.LANG_NOT_SUPPORTED
        val ok = result != TextToSpeech.LANG_MISSING_DATA && result != TextToSpeech.LANG_NOT_SUPPORTED
        if (!ok) AppLog.i("NseetTTS", "language " + settings.lang + " unavailable; not speaking")
        ok
    } catch (_: Exception) {
        false
    }

    fun readAloud(text: String) {
        if (settings.readAloud) speak(text)
    }

    fun stopSpeaking() {
        pendingSpeech = null
        speechDoneCallback = null
        try {
            tts?.stop()
        } catch (_: Exception) {
        }
    }

    override fun onDestroy() {
        try {
            tts?.stop()
            tts?.shutdown()
        } catch (_: Exception) {
        }
        tts = null
        ttsReady = false
        super.onDestroy()
    }
}
