
package com.nseet.app

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.SoundPool
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator

/**
 * Plays the original knob sounds (res/raw, OGG) through SoundPool with low latency,
 * and the matching haptic tick. Gating lives in [FeedbackPolicy.forKnobTick];
 * rate limiting lives in [TickRateLimiter].
 */
class KnobSound(context: Context) {
    private val app = context.applicationContext
    private val pool: SoundPool = SoundPool.Builder()
        .setMaxStreams(3)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build(),
        )
        .build()
    private val loaded = HashSet<Int>()
    private val ids = HashMap<String, Int>()
    private val limiter = TickRateLimiter(40L)

    init {
        pool.setOnLoadCompleteListener { _, sampleId, status ->
            if (status == 0) synchronized(loaded) { loaded.add(sampleId) }
        }
        ids[FeedbackPolicy.KNOB_WOODY] = pool.load(app, R.raw.tick_woody, 1)
        ids[FeedbackPolicy.KNOB_SOFT] = pool.load(app, R.raw.tick_soft, 1)
        ids[FeedbackPolicy.KNOB_GLASSY] = pool.load(app, R.raw.tick_glassy, 1)
        ids["thunk"] = pool.load(app, R.raw.detent_end_thunk, 1)
        ids["confirm"] = pool.load(app, R.raw.set_confirm_two_knock, 1)
    }

    private fun ringerNormal(): Boolean = try {
        (app.getSystemService(Context.AUDIO_SERVICE) as AudioManager).ringerMode == AudioManager.RINGER_MODE_NORMAL
    } catch (_: Exception) {
        true
    }

    private fun play(key: String, rate: Float, volume: Float) {
        val id = ids[key] ?: return
        val ok = synchronized(loaded) { loaded.contains(id) }
        if (!ok) {
            AppLog.i("NseetKnob", "sound " + key + " not loaded yet")
            return
        }
        val stream = pool.play(id, volume, volume, 1, 0, rate.coerceIn(0.5f, 2f))
        AppLog.i("NseetKnob", "play " + key + " rate=" + rate + " stream=" + stream)
    }

    private fun haptic(ms: Long) {
        try {
            val v = app.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            v.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE))
        } catch (e: Exception) {
            AppLog.w("NseetKnob", "knob haptic failed", e)
        }
    }

    /** One detent crossed by the user (knob turn, keys, accessibility scroll, steppers). */
    fun detent(settings: Settings, minutes: Int, atEnd: Boolean) {
        val ch = FeedbackPolicy.forKnobTick(settings.feedbackMode, settings.vibrateOnTap, settings.knobSound, ringerNormal())
        val allowed = limiter.allow(SystemClock.uptimeMillis(), atEnd)
        AppLog.i(
            "NseetKnob",
            "detent minutes=" + minutes + " end=" + atEnd + " mode=" + settings.feedbackMode +
                " vibrateOnTap=" + settings.vibrateOnTap + " knobSound=" + settings.knobSound +
                " sound=" + ch.sound + " haptic=" + ch.haptic + " allowed=" + allowed,
        )
        if (!allowed) return
        if (ch.sound) {
            if (atEnd) play("thunk", 1f, 0.8f) else play(settings.knobSound, FeedbackPolicy.knobTickRate(minutes), 0.75f)
        }
        if (ch.haptic) haptic(if (atEnd) 30L else 12L)
    }

    /** Start reminder: two-knock confirm (sound) plus a short haptic. */
    fun confirm(settings: Settings) {
        val ch = FeedbackPolicy.forKnobTick(settings.feedbackMode, settings.vibrateOnTap, settings.knobSound, ringerNormal())
        AppLog.i(
            "NseetKnob",
            "confirm mode=" + settings.feedbackMode + " knobSound=" + settings.knobSound +
                " sound=" + ch.sound + " haptic=" + ch.haptic,
        )
        if (ch.sound) play("confirm", 1f, 0.85f)
        if (ch.haptic) haptic(24L)
    }

    fun release() {
        try {
            pool.release()
        } catch (_: Exception) {
        }
    }
}
