package com.nseet.app

/**
 * Pure decision logic for which feedback channels a user action should use.
 *
 * `feedbackMode` (see [Settings] / Model.kt ENUMS) is primarily the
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
}
