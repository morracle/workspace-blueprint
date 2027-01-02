package com.nseet.app

import android.content.Context
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.SweepGradient
import android.graphics.drawable.Drawable
import android.os.SystemClock
import android.provider.Settings
import android.widget.LinearLayout

/**
 * Rotating "hue" highlight on reminder rings (2027-01-02).
 *
 * The ring itself is drawn fully in the reminder's colour; the existing lit
 * highlight (the hue) is kept, tinted toward that colour, and travels slowly
 * around the ring: one turn every [TURN_MS] (5 s), calm enough for older users.
 *
 * Pure maths here so the JVM unit tests can cover it.
 */
object RingMotion {
    const val TURN_MS = 5000L
    /** Where the static hue sits when motion is reduced: upper-left, like the old specular highlight. */
    const val STATIC_ANGLE = 205f

    /** Rotate only when the app's Reduce motion is off and system animations are on. */
    fun rotationEnabled(reduceMotion: Boolean, animatorScale: Float): Boolean =
        !reduceMotion && animatorScale > 0f

    /** Hue angle in degrees for a point in time. Static when rotation is disabled. */
    fun hueAngle(elapsedMs: Long, reduceMotion: Boolean, animatorScale: Float): Float {
        if (!rotationEnabled(reduceMotion, animatorScale)) return STATIC_ANGLE
        val t = ((elapsedMs % TURN_MS) + TURN_MS) % TURN_MS
        return t.toFloat() / TURN_MS.toFloat() * 360f
    }

    /** System animator duration scale (0 when the user turned animations off). */
    fun animatorScale(context: Context): Float = try {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
    } catch (_: Exception) {
        1f
    }

    /** Lighter tint of the ring colour, so the hue belongs to that reminder's colour. */
    fun hueTint(color: Int, light: Boolean): Int {
        val amount = if (light) 0.45f else 0.85f
        fun ch(shift: Int): Int {
            val v = (color shr shift) and 0xFF
            return (v + ((255 - v) * amount)).toInt().coerceIn(0, 255)
        }
        return (0xFF shl 24) or (ch(16) shl 16) or (ch(8) shl 8) or ch(0)
    }
}

/**
 * Which running reminder the knob is showing (2027-01-02).
 *
 * null = the knob sets the NEXT reminder (normal mode). Otherwise the knob is a
 * view of that running reminder: turning it never changes the reminder, it only
 * returns the knob to new-reminder mode.
 */
object KnobSelection {
    /** Tap a card: select it, or go back to new-reminder mode if it was already selected. */
    fun tap(selectedId: String?, tappedId: String): String? =
        if (selectedId == tappedId) null else tappedId

    /** Turning the knob (or a stepper) while viewing returns to new-reminder mode. */
    fun afterKnobTurn(selectedId: String?): String? = null

    /** The selection survives only while that reminder is still active. */
    fun reconcile(selectedId: String?, list: List<Reminder>): String? {
        if (selectedId == null) return null
        val r = list.firstOrNull { it.id == selectedId } ?: return null
        return if (r.status == "active") selectedId else null
    }

    fun selected(selectedId: String?, list: List<Reminder>): Reminder? {
        val id = reconcile(selectedId, list) ?: return null
        return list.firstOrNull { it.id == id }
    }

    /** Colour slot the dial ring shows: the viewed reminder's slot, else the next free slot. */
    fun dialSlot(selectedId: String?, list: List<Reminder>): Int {
        val r = selected(selectedId, list)
        if (r != null) return if (r.colorSlot < 0) 0 else r.colorSlot
        return ReminderColors.nextSlot(list)
    }

    /** Remaining fraction 0..1 of the viewed reminder, against its chosen duration. */
    fun remainingFraction(r: Reminder, now: Long): Float {
        val total = (r.dueAt - r.createdAt).coerceAtLeast(1L)
        val span = minOf(total, r.minutes * 60_000L).coerceAtLeast(1L)
        return ((r.dueAt - now).toFloat() / span.toFloat()).coerceIn(0f, 1f)
    }

    /** Turning the knob while viewing never changes a running reminder. */
    fun knobTurnChangesViewedReminder(): Boolean = false
}

/**
 * Default names for untitled reminders (2027-01-02).
 *
 * The number follows the active set: the lowest number no active reminder is
 * using, lined up with the colour slot (slot 0 = "Reminder 1" = mint). The old
 * stored counter (nseet.taskSeq.v1) and finished history are ignored, so after an
 * update with nothing running the next reminder is "Reminder 1" again.
 */
object DefaultNames {
    fun numberForNew(list: List<Reminder>, @Suppress("UNUSED_PARAMETER") storedCounter: Int = 0): Int =
        ReminderColors.displayNumber(ReminderColors.nextSlot(list))
}

/** Mix [a] toward [b] by [t] (0..1). */
internal fun mixColor(a: Int, b: Int, t: Float): Int {
    fun ch(shift: Int): Int {
        val va = (a shr shift) and 0xFF
        val vb = (b shr shift) and 0xFF
        return (va + (vb - va) * t).toInt().coerceIn(0, 255)
    }
    return (0xFF shl 24) or (ch(16) shl 16) or (ch(8) shl 8) or ch(0)
}

/** Sweep shader with one soft bright band, rotated to [angle]. */
internal fun hueShader(cx: Float, cy: Float, tint: Int, angle: Float): SweepGradient {
    val clear = tint and 0x00FFFFFF
    val shader = SweepGradient(
        cx, cy,
        intArrayOf(clear, clear, tint, clear, clear),
        floatArrayOf(0f, 0.40f, 0.5f, 0.60f, 1f),
    )
    val m = Matrix()
    m.setRotate(angle, cx, cy)
    shader.setLocalMatrix(m)
    return shader
}

/**
 * Full-colour rim for a running reminder's card, with the rotating hue on top.
 * Drawn as the card's foreground so it sits over the glass edge.
 */
class ReminderRimDrawable(
    private val density: Float,
    private val radiusDp: Float,
    private val color: Int,
    private val light: Boolean,
) : Drawable() {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val rect = RectF()
    var strokeDp: Float = 5f
    var reduceMotion: Boolean = false
    var animatorScale: Float = 1f

    val wantsAnimation: Boolean get() = RingMotion.rotationEnabled(reduceMotion, animatorScale)

    private fun dp(v: Float) = v * density

    override fun draw(canvas: Canvas) {
        val b = bounds
        if (b.width() <= 0 || b.height() <= 0) return
        val inset = dp(strokeDp) / 2f + dp(1f)
        rect.set(b.left + inset, b.top + inset, b.right - inset, b.bottom - inset)
        val r = dp(radiusDp)
        // Whole ring in the reminder's colour.
        paint.shader = null
        paint.strokeWidth = dp(strokeDp)
        paint.color = color
        canvas.drawRoundRect(rect, r, r, paint)
        // Rotating hue: a soft lighter band of the same colour travelling around the rim.
        val angle = RingMotion.hueAngle(SystemClock.uptimeMillis(), reduceMotion, animatorScale)
        val cx = rect.centerX()
        val cy = rect.centerY()
        paint.shader = hueShader(cx, cy, RingMotion.hueTint(color, light), angle)
        paint.strokeWidth = dp(strokeDp) * 0.8f
        canvas.drawRoundRect(rect, r, r, paint)
        paint.shader = null
    }

    override fun setAlpha(alpha: Int) { paint.alpha = alpha }
    override fun setColorFilter(colorFilter: ColorFilter?) { paint.colorFilter = colorFilter }
    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}

/** Card container that keeps its rim's hue moving only while it is on screen. */
class ReminderCardLayout(context: Context) : LinearLayout(context) {
    var rim: ReminderRimDrawable? = null

    init {
        orientation = VERTICAL
    }

    override fun dispatchDraw(canvas: Canvas) {
        super.dispatchDraw(canvas)
        val r = rim ?: return
        if (r.wantsAnimation && isShown && windowVisibility == VISIBLE && hasWindowFocus()) {
            postInvalidateOnAnimation()
        }
    }

    override fun onWindowFocusChanged(hasWindowFocus: Boolean) {
        super.onWindowFocusChanged(hasWindowFocus)
        if (hasWindowFocus) invalidate()
    }

    override fun onWindowVisibilityChanged(visibility: Int) {
        super.onWindowVisibilityChanged(visibility)
        if (visibility == VISIBLE) invalidate()
    }

    override fun onVisibilityAggregated(isVisible: Boolean) {
        super.onVisibilityAggregated(isVisible)
        if (isVisible) invalidate()
    }
}

