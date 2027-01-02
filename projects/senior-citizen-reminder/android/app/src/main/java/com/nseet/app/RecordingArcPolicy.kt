package com.nseet.app

/** Elapsed-time arc shown on the knob while a voice note is recording (design E). */
object RecordingArcPolicy {
    /** Voice notes have no maximum length; the arc loops once every minute. */
    val MAX_VOICE_NOTE_MS: Long? = null
    const val LOOP_MS = 60_000L

    /** Always the slot "Start reminder" will save, regardless of which existing reminder is selected. */
    @Suppress("UNUSED_PARAMETER")
    fun slot(selectedId: String?, reminders: List<Reminder>): Int =
        ReminderColors.nextSlot(reminders)

    fun color(selectedId: String?, reminders: List<Reminder>, light: Boolean): Int =
        ReminderColors.colorForSlot(slot(selectedId, reminders), light)

    /** Linear progress. Under reduce motion it advances in whole-second steps. */
    fun progress(
        elapsedMs: Long,
        reduceMotion: Boolean,
        maxMs: Long? = MAX_VOICE_NOTE_MS,
    ): Float {
        var e = elapsedMs.coerceAtLeast(0L)
        if (reduceMotion) e = (e / 1000L) * 1000L
        if (maxMs != null && maxMs > 0L) return (e.toDouble() / maxMs.toDouble()).coerceIn(0.0, 1.0).toFloat()
        return ((e % LOOP_MS).toDouble() / LOOP_MS.toDouble()).toFloat()
    }

    /** Milliseconds until the next redraw: ~30 fps normally, aligned to the next second when reduced. */
    fun nextFrameDelay(elapsedMs: Long, reduceMotion: Boolean): Long {
        if (!reduceMotion) return 33L
        return 1000L - (elapsedMs.coerceAtLeast(0L) % 1000L)
    }
}

/** Recording animation choices and smoothed microphone level for A and C. Pure Kotlin. */
object RecordingAnimation {
    const val GLOW = "breathing_glow"
    const val WAVEFORM = "inner_waveform"
    const val ARC = "elapsed_arc"
    const val DEFAULT = ARC
    val OPTIONS = listOf(GLOW, WAVEFORM, ARC)
    const val BAR_COUNT = 9
    val BAR_WEIGHTS = floatArrayOf(0.30f, 0.48f, 0.70f, 0.88f, 1f, 0.88f, 0.70f, 0.48f, 0.30f)

    fun normalize(value: String): String = if (value in OPTIONS) value else DEFAULT

    fun usesMicrophoneLevel(value: String, reduceMotion: Boolean): Boolean =
        !reduceMotion && (normalize(value) == GLOW || normalize(value) == WAVEFORM)

    /** MediaRecorder amplitude to 0..1 on a decibel scale (-50 dB .. -10 dB). */
    fun levelFromAmplitude(amplitude: Int): Float {
        if (amplitude <= 0) return 0f
        val db = 20.0 * kotlin.math.log10(amplitude.coerceAtMost(32767) / 32767.0)
        return ((db + 50.0) / 40.0).toFloat().coerceIn(0f, 1f)
    }

    /** Rise quickly, settle more slowly during pauses. */
    fun smooth(current: Float, target: Float, dtSeconds: Float): Float {
        val dt = dtSeconds.coerceIn(0f, 0.25f)
        val tau = if (target > current) 0.09f else 0.28f
        val next = current + (target - current) * (1f - kotlin.math.exp(-dt / tau))
        return if (next < 0.002f) 0f else next.coerceIn(0f, 1f)
    }

    /** Half-bar length is derived from this full height, as a fraction of the dial radius. */
    fun barHeight(index: Int, level: Float, reduceMotion: Boolean): Float {
        val v = if (reduceMotion) 0.30f else level.coerceIn(0f, 1f)
        return 0.08f + 0.62f * v * BAR_WEIGHTS[index]
    }
}
