
package com.nseet.app

/**
 * Pure decision logic for which feedback channels a user action should use.
 *
 * 'feedbackMode' (see [Settings] / Model.kt ENUMS) is primarily the
 * "when a reminder is due" style, but on 2026-12-31 the user chose to also
 * gate generic button-tap feedback by it:
 *  - [MODE_CHIME_VIBRATE] ("chime_vibrate"): chime + vibration
 *  - [MODE_CHIME_ONLY]    ("chime_only"):    chime only
 *  - [MODE_SPOKEN]        ("spoken"):        speech only — no chime/vibration
 *  - [MODE_BOTH_VIDEO]    ("both_video"):    chime + vibration + speech + alarm video
 *
 * Keeping this free of Android framework types lets the matrix be unit-tested.
 */
object FeedbackPolicy {
    const val MODE_CHIME_VIBRATE = "chime_vibrate"
    const val MODE_SPOKEN = "spoken"
    const val MODE_BOTH_VIDEO = "both_video"
    const val MODE_CHIME_ONLY = "chime_only"

    data class Channels(
        val chime: Boolean,
        val vibration: Boolean,
        val speech: Boolean,
    )

    /** Channels for alarm/reminder feedback — the mode's primary meaning. */
    fun forAlarm(mode: String): Channels = Channels(
        chime = mode == MODE_CHIME_VIBRATE || mode == MODE_BOTH_VIDEO || mode == MODE_CHIME_ONLY,
        vibration = mode == MODE_CHIME_VIBRATE || mode == MODE_BOTH_VIDEO,
        speech = mode == MODE_SPOKEN || mode == MODE_BOTH_VIDEO,
    )

    /**
     * Channels for a generic button tap.
     *
     * The chime follows the mode's chime channel. The short tap vibration
     * additionally requires the user's [vibrateOnTap] switch AND a mode that
     * allows vibration. In [MODE_SPOKEN] taps are silent (speech is reserved
     * for reminders and voice/video confirmations).
     */
    fun forTap(mode: String, vibrateOnTap: Boolean): Channels {
        val base = forAlarm(mode)
        return base.copy(vibration = base.vibration && vibrateOnTap)
    }

    const val KNOB_WOODY = "woody"
    const val KNOB_SOFT = "soft"
    const val KNOB_GLASSY = "glassy"
    const val KNOB_OFF = "off"

    data class KnobChannels(
        /** Play the knob tick / thunk / confirm sound. */
        val sound: Boolean,
        /** Play the short haptic tick. */
        val haptic: Boolean,
    )

    /**
     * Channels for one knob detent (and the Start reminder two-knock confirm).
     *
     * Sound follows the mode's chime channel (silent in [MODE_SPOKEN]), needs the
     * phone ringer in normal mode, and is off when the "Knob sound" setting is
     * [KNOB_OFF]. The haptic follows [vibrateOnTap], like selectionFeedback() in
     * BaseActivity, so it still confirms in spoken mode.
     */
    fun forKnobTick(mode: String, vibrateOnTap: Boolean, knobSound: String, ringerNormal: Boolean): KnobChannels {
        val chimeAllowed = forAlarm(mode).chime
        return KnobChannels(
            sound = chimeAllowed && ringerNormal && knobSound != KNOB_OFF,
            haptic = vibrateOnTap,
        )
    }

    /**
     * Sound for the app-wide soft tap click (buttons, menus, toggles, dropdowns).
     * Same sound rule as the knob ticks: the mode's chime channel (silent in
     * [MODE_SPOKEN]) and the phone ringer in normal mode. The knob sound choice
     * does not affect taps; tap vibration stays with [forTap].
     */
    fun forTapClick(mode: String, ringerNormal: Boolean): Boolean = forAlarm(mode).chime && ringerNormal

    enum class Control {
        GENERIC_BUTTON,
        VOICE_RECORD_START,
        VOICE_RECORD_STOP,
        DICTATION_START,
        DICTATION_STOP,
        DICTATION_CUE,
        VOICE_PLAYBACK,
        VIDEO_RECORD,
        VIDEO_RECORDED,
        VIDEO_OPEN,
        VIDEO_PLAY_PAUSE,
        VIDEO_REWIND,
        VIDEO_FORWARD,
        VIDEO_SEEK,
        ALARM,
        KNOB,
        START_REMINDER,
    }

    enum class Sound { SOFT_CLICK, ALARM_CHIME, KNOB_TICK, TWO_KNOCK }

    /** Every button and media control uses the soft click; only three sounds are preserved. */
    fun soundFor(control: Control): Sound = when (control) {
        Control.ALARM -> Sound.ALARM_CHIME
        Control.KNOB -> Sound.KNOB_TICK
        Control.START_REMINDER -> Sound.TWO_KNOCK
        Control.GENERIC_BUTTON,
        Control.VOICE_RECORD_START,
        Control.VOICE_RECORD_STOP,
        Control.DICTATION_START,
        Control.DICTATION_STOP,
        Control.DICTATION_CUE,
        Control.VOICE_PLAYBACK,
        Control.VIDEO_RECORD,
        Control.VIDEO_RECORDED,
        Control.VIDEO_OPEN,
        Control.VIDEO_PLAY_PAUSE,
        Control.VIDEO_REWIND,
        Control.VIDEO_FORWARD,
        Control.VIDEO_SEEK -> Sound.SOFT_CLICK
    }

    fun softClickFor(control: Control, mode: String, ringerNormal: Boolean): Boolean =
        soundFor(control) == Sound.SOFT_CLICK && forTapClick(mode, ringerNormal)

    fun videoControl(resourceName: String?, seekBar: Boolean): Control = when {
        seekBar || resourceName == "mediacontroller_progress" -> Control.VIDEO_SEEK
        resourceName == "ffwd" || resourceName == "next" -> Control.VIDEO_FORWARD
        resourceName == "rew" || resourceName == "prev" -> Control.VIDEO_REWIND
        resourceName == "pause" -> Control.VIDEO_PLAY_PAUSE
        else -> Control.GENERIC_BUTTON
    }

    /** Knob choices offered in Settings (2027-01-02: Woody, Glassy, Off; Soft became the tap sound). */
    val KNOB_CHOICES = listOf(KNOB_WOODY, KNOB_GLASSY, KNOB_OFF)

    /** A saved knob sound of "soft" (or anything unknown) becomes the Woody default. */
    fun migrateKnobSound(saved: String): String = if (saved in KNOB_CHOICES) saved else KNOB_WOODY

    /**
     * Playback rate for a tick. Like the Really Good Scale intro's rising run, the
     * pitch goes up one semitone (x2^(1/12), about +6%) per 5-minute step, and the
     * run repeats every [KNOB_RISE_CYCLE] steps so the range stays capped
     * (1.0 to about 1.19). 5 min starts at 1.0 (the ~660 Hz woody tick).
     */
    fun knobTickRate(minutes: Int): Float {
        val step = ((minutes - MIN_MINUTES) / 5).coerceAtLeast(0)
        val semi = step % KNOB_RISE_CYCLE
        return Math.pow(2.0, semi / 12.0).toFloat()
    }

    /** Steps in one rising run before the tick pitch starts again. */
    const val KNOB_RISE_CYCLE = 4
}

/**
 * Limits how often knob ticks play during fast spins: at most one tick per
 * [minIntervalMs]. Reaching an end (5 or 120 min) always plays, so the limit
 * "thunk" is never dropped. Pure Kotlin; time is passed in.
 */
class TickRateLimiter(private val minIntervalMs: Long = 40L) {
    private var lastMs: Long = Long.MIN_VALUE / 2

    fun allow(nowMs: Long, atEnd: Boolean): Boolean {
        if (atEnd) {
            lastMs = nowMs
            return true
        }
        if (nowMs - lastMs < minIntervalMs) return false
        lastMs = nowMs
        return true
    }

    fun reset() {
        lastMs = Long.MIN_VALUE / 2
    }
}
