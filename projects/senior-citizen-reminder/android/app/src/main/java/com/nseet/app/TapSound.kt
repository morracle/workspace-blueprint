
package com.nseet.app

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.SoundPool
import android.os.SystemClock
import android.view.ActionMode
import android.view.KeyEvent
import android.view.KeyboardShortcutGroup
import android.view.Menu
import android.view.MenuItem
import android.view.MotionEvent
import android.view.SearchEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewGroup
import android.view.Window
import android.view.accessibility.AccessibilityEvent

/**
 * App-wide tap sound: the original "soft" click (res/raw/tick_soft.ogg) plays on every
 * button press, menu/navigation item, toggle, list item, dropdown and key.
 *
 * One central hook per window ([install]) watches touch gestures and plays the click
 * when a tap ends on a clickable view, so individual buttons need no sound code.
 * The Android system click is switched off on every view of the same window.
 *
 * Skipped: the knob ([KnobView]) and views tagged [SKIP_TAG] (the knob steppers, which
 * tick like the knob, and Start reminder, which plays the two-knock confirm).
 * Gating is the knob rule ([FeedbackPolicy.forTapClick]); fast taps are rate limited.
 */
object TapSound {
    const val SKIP_TAG = "nseet:noTapSound"
    private const val TAG = "NseetTap"

    private var pool: SoundPool? = null
    private var softId = 0
    @Volatile private var loaded = false
    private val limiter = TickRateLimiter(60L)

    fun init(context: Context) {
        if (pool != null) return
        try {
            val p = SoundPool.Builder()
                .setMaxStreams(2)
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build(),
                )
                .build()
            p.setOnLoadCompleteListener { _, sampleId, status -> if (status == 0 && sampleId == softId) loaded = true }
            softId = p.load(context.applicationContext, R.raw.tick_soft, 1)
            pool = p
        } catch (e: Exception) {
            AppLog.w(TAG, "tap sound unavailable", e)
        }
    }

    private fun ringerNormal(context: Context): Boolean = try {
        (context.getSystemService(Context.AUDIO_SERVICE) as AudioManager).ringerMode == AudioManager.RINGER_MODE_NORMAL
    } catch (_: Exception) {
        true
    }

    /** Play the soft click for one tap, if the feedback settings and ringer allow it. */
    fun play(context: Context, settings: Settings, what: String) {
        val allowed = FeedbackPolicy.forTapClick(settings.feedbackMode, ringerNormal(context))
        val rateOk = limiter.allow(SystemClock.uptimeMillis(), false)
        if (!allowed || !rateOk) {
            AppLog.i(TAG, "soft click skipped target=" + what + " mode=" + settings.feedbackMode + " allowed=" + allowed + " rateOk=" + rateOk)
            return
        }
        val p = pool
        if (p == null || !loaded) {
            AppLog.i(TAG, "soft click not loaded yet target=" + what)
            return
        }
        val stream = p.play(softId, 0.8f, 0.8f, 1, 0, 1f)
        AppLog.i(TAG, "soft click target=" + what + " mode=" + settings.feedbackMode + " stream=" + stream)
    }

    /** Hook a window (activity or dialog): no system click sounds, soft click on taps. */
    fun install(window: Window?, activity: BaseActivity) {
        val w = window ?: return
        disableSystemSounds(w.decorView)
        val cb = w.callback
        if (cb is TapCallback) return
        if (cb == null) return
        w.callback = TapCallback(cb, activity, w.decorView)
        w.decorView.viewTreeObserver.addOnGlobalLayoutListener { disableSystemSounds(w.decorView) }
    }

    fun disableSystemSounds(v: View) {
        if (v.isSoundEffectsEnabled) {
            v.isSoundEffectsEnabled = false
            disabledCount++
            if (disabledCount == 1 || disabledCount % 25 == 0) AppLog.i(TAG, "system click disabled on views=" + disabledCount)
        }
        if (v is ViewGroup) for (i in 0 until v.childCount) disableSystemSounds(v.getChildAt(i))
    }

    var disabledCount = 0
        private set

    private fun label(v: View): String {
        val t = (v as? android.widget.TextView)?.text?.toString()
        val d = v.contentDescription?.toString()
        return (t ?: d ?: v.javaClass.simpleName).take(30)
    }

    /** Deepest visible view under the screen point, then up to the clickable view that handles it. */
    fun clickTarget(root: View, rx: Float, ry: Float): View? {
        val loc = IntArray(2)
        fun inside(v: View): Boolean {
            if (v.visibility != View.VISIBLE || v.width == 0 || v.height == 0) return false
            v.getLocationOnScreen(loc)
            return rx >= loc[0] && ry >= loc[1] && rx < loc[0] + v.width && ry < loc[1] + v.height
        }
        fun deepest(v: View): View? {
            if (!inside(v)) return null
            if (v is ViewGroup) {
                for (i in v.childCount - 1 downTo 0) {
                    val h = deepest(v.getChildAt(i))
                    if (h != null) return h
                }
            }
            return v
        }
        var v: View? = deepest(root) ?: return null
        var node: View? = v
        while (node != null) {
            if (node is KnobView || node.tag == SKIP_TAG) return null
            node = node.parent as? View
        }
        while (v != null) {
            if (v.isClickable) return if (v.isEnabled) v else null
            v = v.parent as? View
        }
        return null
    }

    fun isKnobSide(v: View): Boolean {
        var node: View? = v
        while (node != null) {
            if (node is KnobView || node.tag == SKIP_TAG) return true
            node = node.parent as? View
        }
        return false
    }

    private class TapCallback(private val base: Window.Callback, private val activity: BaseActivity, private val decor: View) : Window.Callback by base {
        private var downX = 0f
        private var downY = 0f
        private var downAt = 0L
        private var moved = false
        private val slop = ViewConfiguration.get(activity).scaledTouchSlop

        override fun dispatchTouchEvent(event: MotionEvent): Boolean {
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downX = event.rawX
                    downY = event.rawY
                    downAt = event.eventTime
                    moved = false
                }
                MotionEvent.ACTION_MOVE -> {
                    if (Math.hypot((event.rawX - downX).toDouble(), (event.rawY - downY).toDouble()) > slop) moved = true
                }
                MotionEvent.ACTION_UP -> {
                    val held = event.eventTime - downAt
                    if (!moved && held < ViewConfiguration.getLongPressTimeout()) {
                        disableSystemSounds(decor)
                        val target = clickTarget(decor, event.rawX, event.rawY)
                        if (target != null) {
                            TapSound.play(activity, activity.settings, label(target))
                        }
                    }
                }
            }
            return base.dispatchTouchEvent(event)
        }

        /** Keyboard / D-pad activation (Enter, D-pad centre, Space) of the focused clickable view. */
        override fun dispatchKeyEvent(event: KeyEvent): Boolean {
            val k = event.keyCode
            val activate = k == KeyEvent.KEYCODE_DPAD_CENTER || k == KeyEvent.KEYCODE_ENTER ||
                k == KeyEvent.KEYCODE_NUMPAD_ENTER || k == KeyEvent.KEYCODE_SPACE
            if (activate && event.action == KeyEvent.ACTION_UP && event.repeatCount == 0) {
                val focused = decor.findFocus()
                if (focused != null && focused.isClickable && focused.isEnabled &&
                    focused !is android.widget.EditText && !isKnobSide(focused)
                ) {
                    disableSystemSounds(decor)
                    TapSound.play(activity, activity.settings, label(focused) + " (key)")
                }
            }
            return base.dispatchKeyEvent(event)
        }

        // Explicit overrides where the interface has default methods are not needed;
        // delegation covers the rest.
        override fun onPointerCaptureChanged(hasCapture: Boolean) = base.onPointerCaptureChanged(hasCapture)
    }
}
