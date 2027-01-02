package com.nseet.app

/**
 * Sequential alarm playback policy (2027-01-02).
 *
 * Root cause of the old distortion: ToneGenerator beeps overlapped looping voice notes,
 * TTS read-aloud, video auto-open (350 ms later), and heavy 3x700 ms vibration with no
 * audio focus. This policy enforces strictly sequential steps — gentle vibration, clean
 * glass chime (once before voice/speech/video, or twice when chime-only), then at most
 * one follow-up (video, voice note, or speech) after the chime finishes — and repeats
 * calmly every 30 s while undismissed.
 */
object AlarmSequencePolicy {
    const val CHIME_VOLUME = 0.75f
    const val REPEAT_INTERVAL_MS = 30_000L
    const val CHIME_GAP_MS = 350L
    const val POST_CHIME_GAP_MS = 250L
    val GENTLE_VIBRATION_PATTERN = longArrayOf(0L, 220L, 180L, 220L)

    enum class Step {
        VIBRATE,
        CHIME,
        VOICE_NOTE,
        SPEECH,
        VIDEO,
    }

    data class CyclePlan(
        val steps: List<Step>,
        val repeatAfterMs: Long?,
    )

    fun planCycle(
        channels: FeedbackPolicy.Channels,
        hasAudio: Boolean,
        autoOpenVideo: Boolean,
        readAloud: Boolean,
    ): CyclePlan {
        val followUp: Step? = when {
            autoOpenVideo -> Step.VIDEO
            hasAudio -> Step.VOICE_NOTE
            channels.speech || readAloud -> Step.SPEECH
            else -> null
        }

        val steps = ArrayList<Step>()
        if (channels.vibration) {
            // Gentle vibration plays first, separate from speech/voice note.
            steps.add(Step.VIBRATE)
        }
        if (channels.chime) {
            // Single clean ping once per repeat cycle (no stacked strikes).
            steps.add(Step.CHIME)
        }
        if (followUp != null) {
            steps.add(followUp)
        }

        // Opening video hands control to the player; don't repeat behind it.
        val repeatMs = if (followUp == Step.VIDEO || steps.isEmpty()) null else REPEAT_INTERVAL_MS
        return CyclePlan(steps = steps, repeatAfterMs = repeatMs)
    }

    /** True when the given step uses audio and should hold transient audio focus. */
    fun needsAudioFocus(step: Step): Boolean =
        step == Step.CHIME || step == Step.VOICE_NOTE || step == Step.SPEECH

    /** True when starting a manual replay or video must silence every active alarm channel first. */
    fun stopsActiveAlarmOnManualAction(): Boolean = true
}
