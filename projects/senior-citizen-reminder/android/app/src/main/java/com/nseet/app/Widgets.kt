package com.nseet.app

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.os.SystemClock
import android.os.Bundle
import android.util.AttributeSet
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.LinearLayout
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * The stove-top rotary knob: one 270° mint arc, dark glass dial, gold marker, big
 * white numeral. The mint arc stays full while choosing a time; after Start it
 * depletes toward zero at a rate set by the chosen duration.
 */
class KnobView(context: Context) : View(context) {
    var minutes: Int = 30
        set(value) {
            val c = clampMinutes(value)
            if (field != c) {
                field = c
                invalidate()
            }
        }
    var lang: String = "ar"
        set(value) {
            field = value
            invalidate()
        }
    var clearFont: Boolean = false
        set(value) {
            field = value
            invalidate()
        }
    var palette: Palette? = null
        set(value) {
            field = value
            invalidate()
        }
    var interactive: Boolean = true
    var onMinutesChanged: ((Int) -> Unit)? = null

    /**
     * Called when the USER moves the knob by one or more detents (touch, keys,
     * accessibility scroll). Arguments: new minutes, direction (+1/-1), atEnd.
     * Not called when code sets [minutes]. MainActivity plays the tick here.
     */
    var onDetent: ((Int, Int, Boolean) -> Unit)? = null

    /** When true, the mint arc shows the next reminder's time winding down. */
    var countdownActive: Boolean = false
        set(value) {
            if (field != value) {
                field = value
                invalidate()
            }
        }

    /** Remaining fraction 0..1 of the active reminder's countdown. */
    var countdownFraction: Float = 0f
        set(value) {
            val c = value.coerceIn(0f, 1f)
            if (field != c) {
                field = c
                invalidate()
            }
        }

    var reduceMotion: Boolean = false
        set(value) {
            if (field != value) {
                field = value
                invalidate()
            }
        }

    var voiceAnimation: String = "jelly"
        set(value) {
            if (field != value) {
                field = value
                invalidate()
            }
        }

    /** Live microphone level 0..1 while a voice note is recording. */
    var voiceLevel: Float = 0f
        set(value) {
            val c = value.coerceIn(0f, 1f)
            if (field != c) {
                field = c
                if (voiceActive) invalidate()
            }
        }

    /** Full colour of the dial ring: the slot being set, or the viewed reminder's slot. */
    var ringColor: Int = 0
        set(value) {
            if (field != value) {
                field = value
                invalidate()
            }
        }

    /** System animator duration scale; 0 means animations are off. */
    var animatorScale: Float = 1f
        set(value) {
            if (field != value) {
                field = value
                invalidate()
            }
        }

    /**
     * Viewing a running reminder (tap on its card). The knob is then only a view:
     * the ring shows that reminder's remaining arc, the centre shows its remaining
     * time, and any turn returns the knob to new-reminder mode without changing
     * the reminder or the draft.
     */
    var viewing: Boolean = false
        set(value) {
            if (field != value) {
                field = value
                invalidate()
            }
        }
    var viewMain: String = ""
    var viewUnit: String = ""
    var viewOf: String = ""

    /** Called when the user turns the knob (touch, keys, accessibility) while [viewing]. */
    var onTurnWhileViewing: (() -> Unit)? = null

    var voiceActive: Boolean = false
        set(value) {
            if (field != value) {
                field = value
                if (!value) {
                    voiceLevel = 0f
                    lastWaterFrameNs = 0L
                }
                invalidate()
            }
        }

    private val density = resources.displayMetrics.density
    private fun dp(v: Float) = v * density
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val dialClip = Path()
    private val mintPath = Path()
    private var waterPhase = 0f
    private var lastWaterFrameNs = 0L

    init {
        isFocusable = true
        isClickable = true
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_YES
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val desired = dp(236f).toInt()
        val w = resolveSize(desired, widthMeasureSpec)
        val h = resolveSize(desired, heightMeasureSpec)
        val s = minOf(w, h)
        setMeasuredDimension(s, s)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val p = palette ?: return
        val w = width.toFloat()
        val h = height.toFloat()
        val cx = w / 2f
        val cy = h / 2f
        val R = minOf(w, h) / 2f - dp(4f)
        val trackW = dp(10f)
        val arcR = R - trackW / 2f
        val rect = RectF(cx - arcR, cy - arcR, cx + arcR, cy + arcR)

        // Arc track (270°, from bottom-left clockwise; 225° from 12 o'clock = 135° in canvas angles).
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = trackW
        paint.strokeCap = Paint.Cap.ROUND
        val ringBase = if (ringColor != 0) ringColor else p.accent
        // Viewing a running reminder: the whole ring carries its colour (dimmed),
        // and the remaining part is drawn full strength on top, so the colour
        // stays visible even when little time is left.
        paint.color = if (viewing) withAlpha(ringBase, 0.38f) else p.track
        paint.shader = null
        canvas.drawArc(rect, 135f, 270f, false, paint)

        // Detent ticks (25 positions: 5..120 in steps of 5).
        paint.strokeCap = Paint.Cap.BUTT
        paint.strokeWidth = dp(2f)
        paint.color = p.tick
        val tickR = R - trackW - dp(7f)
        for (i in 0..24) {
            val rad = Math.toRadians((135f + i * 270f / 24f).toDouble())
            val c = cos(rad).toFloat()
            val s = sin(rad).toFloat()
            val len = if (i % 4 == 0) dp(8f) else dp(5f)
            canvas.drawLine(cx + c * (tickR - len), cy + s * (tickR - len), cx + c * tickR, cy + s * tickR, paint)
        }

        // Full mint arc while choosing a time; after Start it drains from full to empty.
        val sweep = if (countdownActive) 270f * countdownFraction else 270f
        paint.strokeCap = Paint.Cap.ROUND
        paint.strokeWidth = trackW
        val ring = if (ringColor != 0) ringColor else p.accent
        paint.color = ring
        paint.style = Paint.Style.STROKE
        paint.shader = null
        if (sweep > 0f) {
            if (voiceActive && !reduceMotion) {
                drawWigglingMintArc(canvas, cx, cy, arcR, sweep)
            } else {
                canvas.drawArc(rect, 135f, sweep, false, paint)
            }
        }

        // Rotating hue on top: soft lighter band of the ring's own colour travelling around it.
        // While viewing, it travels around the whole ring; otherwise along the coloured arc.
        if (viewing || sweep > 0f) {
            val hueAngle = RingMotion.hueAngle(SystemClock.uptimeMillis(), reduceMotion, animatorScale)
            paint.shader = hueShader(cx, cy, RingMotion.hueTint(ring, p.isLight), hueAngle)
            paint.strokeWidth = trackW * 0.8f
            canvas.drawArc(rect, 135f, if (viewing) 270f else sweep, false, paint)
            paint.shader = null
            paint.strokeWidth = trackW
        }

        // Dark glass dial face.
        val dialR = R * 0.74f
        paint.style = Paint.Style.FILL
        paint.strokeCap = Paint.Cap.BUTT
        paint.shader = RadialGradient(
            cx - dialR * 0.30f, cy - dialR * 0.35f, dialR * 1.8f,
            intArrayOf(p.dial1, p.dial2, p.dial3), floatArrayOf(0f, 0.58f, 1f), Shader.TileMode.CLAMP,
        )
        canvas.drawCircle(cx, cy, dialR, paint)
        paint.shader = null
        if (p.glassFx) {
            // Recessed dark well behind the big numeral.
            paint.style = Paint.Style.FILL
            paint.color = p.well
            canvas.drawCircle(cx, cy, dialR * 0.66f, paint)
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = dp(1.5f)
            paint.color = p.wellBorder
            canvas.drawCircle(cx, cy, dialR * 0.66f, paint)
        }
        if (voiceActive) drawVoiceAnimation(canvas, p, cx, cy, dialR)
        // Glass rim: lit on top, deeper at the bottom, with a darker inner wall line.
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = dp(if (p.glassFx) 3.5f else 3f)
        if (p.glassFx) {
            paint.shader = LinearGradient(
                0f, cy - dialR, 0f, cy + dialR,
                intArrayOf(p.rimLight, p.glassBorder, p.rimDeep), floatArrayOf(0f, 0.45f, 1f), Shader.TileMode.CLAMP,
            )
        } else {
            paint.color = p.glassBorder
        }
        canvas.drawCircle(cx, cy, dialR, paint)
        paint.shader = null
        if (p.glassFx) {
            paint.strokeWidth = dp(1f)
            paint.color = p.innerWall
            canvas.drawCircle(cx, cy, dialR - dp(3f), paint)
            // Static specular crescent on the upper-left of the dial.
            paint.strokeWidth = dp(4f)
            paint.strokeCap = Paint.Cap.ROUND
            paint.color = if (p.isLight) withAlpha(Color.WHITE, 0.75f) else withAlpha(Color.WHITE, 0.18f)
            val sr = dialR - dp(9f)
            canvas.drawArc(RectF(cx - sr, cy - sr, cx + sr, cy + sr), 205f, 55f, false, paint)
            paint.strokeCap = Paint.Cap.BUTT
        }

        // Gold marker bar near the top, rotated clockwise by the pointer angle.
        canvas.save()
        canvas.rotate(angleForMinutes(minutes), cx, cy)
        paint.style = Paint.Style.FILL
        paint.color = p.gold
        val mw = dp(5f)
        val mh = dp(16f)
        val top = cy - dialR + dp(5f)
        val mr = RectF(cx - mw, top, cx + mw, top + mh)
        canvas.drawRoundRect(mr, dp(3f), dp(3f), paint)
        canvas.restore()

        // Centre: big white numeral + unit.
        val label = knobLabel(minutes, lang)
        paint.style = Paint.Style.FILL
        paint.textAlign = Paint.Align.CENTER
        paint.typeface = Ui.typeface(true, clearFont)
        paint.color = p.ink
        if (viewing) {
            // Remaining time big, unit under it, original duration smaller below.
            paint.textSize = dialR * 0.56f
            val valueBaseline = cy + dialR * 0.04f
            canvas.drawText(viewMain, cx, valueBaseline, paint)
            paint.color = p.inkSoft
            paint.textSize = dialR * 0.18f
            canvas.drawText(viewUnit, cx, valueBaseline + dialR * 0.27f, paint)
            paint.textSize = dialR * 0.15f
            canvas.drawText(viewOf, cx, valueBaseline + dialR * 0.50f, paint)
        } else {
            paint.textSize = dialR * 0.62f
            val valueBaseline = cy + dialR * 0.10f
            canvas.drawText(label.main, cx, valueBaseline, paint)
            paint.color = p.inkSoft
            paint.textSize = dialR * 0.19f
            canvas.drawText(label.unit, cx, valueBaseline + dialR * 0.34f, paint)
        }

        if (voiceActive && !reduceMotion) {
            val now = System.nanoTime()
            if (lastWaterFrameNs != 0L) {
                val dt = ((now - lastWaterFrameNs) / 1_000_000_000f).coerceIn(0f, 0.05f)
                waterPhase += dt * (0.85f + 1.6f * voiceLevel)
            }
            lastWaterFrameNs = now
            postInvalidateOnAnimation()
        } else if ((sweep > 0f || viewing) && RingMotion.rotationEnabled(reduceMotion, animatorScale) &&
            isShown && windowVisibility == VISIBLE && hasWindowFocus()
        ) {
            // Keep the hue turning while the dial is on screen and the app is in front.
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

    /** Outer mint ring ripples while the microphone is recording. */
    private fun drawWigglingMintArc(canvas: Canvas, cx: Float, cy: Float, arcR: Float, sweep: Float) {
        val level = (0.16f + 0.84f * voiceLevel).coerceIn(0f, 1f)
        val amp = dp(4.8f + 7.4f * level)
        val steps = 72
        mintPath.reset()
        for (i in 0..steps) {
            val t = i / steps.toFloat()
            val angle = Math.toRadians((135f + sweep * t).toDouble())
            val wobble = sin(waterPhase * 2.4f + t * 11f) * amp +
                sin(waterPhase * 1.3f + t * 6.5f) * amp * 0.45f
            val r = arcR + wobble
            val x = cx + cos(angle).toFloat() * r
            val y = cy + sin(angle).toFloat() * r
            if (i == 0) mintPath.moveTo(x, y) else mintPath.lineTo(x, y)
        }
        canvas.drawPath(mintPath, paint)
    }

    private fun drawVoiceAnimation(canvas: Canvas, p: Palette, cx: Float, cy: Float, dialR: Float) {
        when (voiceAnimation) {
            "liquid" -> drawLiquidFill(canvas, p, cx, cy, dialR)
            "light" -> drawUnderwaterLight(canvas, p, cx, cy, dialR)
            "breath" -> drawBreathingJelly(canvas, p, cx, cy, dialR)
            "glow" -> drawCalmRimGlow(canvas, p, cx, cy, dialR)
            else -> drawWaterSurface(canvas, p, cx, cy, dialR)
        }
    }

    private fun clipDial(canvas: Canvas, cx: Float, cy: Float, dialR: Float) {
        canvas.save()
        dialClip.reset()
        dialClip.addCircle(cx, cy, dialR - dp(2f), Path.Direction.CW)
        canvas.clipPath(dialClip)
        paint.shader = null
    }

    /** Mint liquid that rises and sloshes with the microphone level. */
    private fun drawLiquidFill(canvas: Canvas, p: Palette, cx: Float, cy: Float, dialR: Float) {
        val level = (0.16f + 0.84f * voiceLevel).coerceIn(0f, 1f)
        clipDial(canvas, cx, cy, dialR)
        val fill = dialR * (0.22f + 0.62f * level)
        val surfaceY = cy + dialR - fill
        val amp = dialR * (0.04f + 0.08f * level)
        mintPath.reset()
        mintPath.moveTo(cx - dialR, cy + dialR)
        var x = cx - dialR
        while (x <= cx + dialR) {
            val y = surfaceY + sin(waterPhase * 1.4f + (x - cx) / dialR * 3.2f) * amp
            mintPath.lineTo(x, y)
            x += dp(3f)
        }
        mintPath.lineTo(cx + dialR, cy + dialR)
        mintPath.close()
        paint.style = Paint.Style.FILL
        paint.color = withAlpha(p.accent, 0.28f + 0.22f * level)
        canvas.drawPath(mintPath, paint)
        mintPath.reset()
        x = cx - dialR
        mintPath.moveTo(x, surfaceY + sin(waterPhase * 1.4f + (x - cx) / dialR * 3.2f) * amp)
        while (x <= cx + dialR) {
            val y = surfaceY + sin(waterPhase * 1.4f + (x - cx) / dialR * 3.2f) * amp
            mintPath.lineTo(x, y)
            x += dp(3f)
        }
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = dp(3.5f + 2.5f * level)
        paint.strokeCap = Paint.Cap.ROUND
        paint.color = withAlpha(p.ink, 0.22f + 0.20f * level)
        canvas.drawPath(mintPath, paint)
        canvas.restore()
    }

    /** Soft drifting light patches, like sun through water. */
    private fun drawUnderwaterLight(canvas: Canvas, p: Palette, cx: Float, cy: Float, dialR: Float) {
        val level = (0.16f + 0.84f * voiceLevel).coerceIn(0f, 1f)
        clipDial(canvas, cx, cy, dialR)
        paint.style = Paint.Style.FILL
        paint.color = withAlpha(p.accent, 0.14f + 0.16f * level)
        canvas.drawCircle(cx, cy, dialR, paint)
        for (i in 0..3) {
            val drift = waterPhase * (0.35f + i * 0.08f) + i * 1.4f
            val bx = cx + cos(drift) * dialR * 0.28f
            val by = cy + sin(drift * 0.7f + i) * dialR * 0.24f
            val rx = dialR * (0.28f + 0.10f * level + 0.05f * sin(drift))
            val ry = dialR * (0.16f + 0.08f * level)
            paint.color = withAlpha(if (i % 2 == 0) p.accent else p.ink, 0.20f + 0.22f * level)
            canvas.save()
            canvas.rotate(18f * i + waterPhase * 8f, bx, by)
            canvas.drawOval(RectF(bx - rx, by - ry, bx + rx, by + ry), paint)
            canvas.restore()
        }
        canvas.restore()
    }

    /** One soft mass that swells and settles with the voice. */
    private fun drawBreathingJelly(canvas: Canvas, p: Palette, cx: Float, cy: Float, dialR: Float) {
        val level = (0.16f + 0.84f * voiceLevel).coerceIn(0f, 1f)
        clipDial(canvas, cx, cy, dialR)
        val pulse = 0.5f + 0.5f * sin(waterPhase * 1.1f)
        val rx = dialR * (0.38f + 0.24f * level + 0.08f * pulse)
        val ry = dialR * (0.32f + 0.20f * level + 0.07f * (1f - pulse))
        paint.style = Paint.Style.FILL
        paint.color = withAlpha(p.accent, 0.28f + 0.28f * level)
        canvas.drawOval(RectF(cx - rx, cy - ry, cx + rx, cy + ry), paint)
        paint.color = withAlpha(p.ink, 0.16f + 0.16f * level)
        canvas.drawOval(
            RectF(cx - rx * 0.55f, cy - ry * 0.70f, cx + rx * 0.15f, cy - ry * 0.10f),
            paint,
        )
        canvas.restore()
    }

    /** Quiet inner rim that brightens and thickens with the voice. */
    private fun drawCalmRimGlow(canvas: Canvas, p: Palette, cx: Float, cy: Float, dialR: Float) {
        val level = (0.16f + 0.84f * voiceLevel).coerceIn(0f, 1f)
        val pulse = 0.5f + 0.5f * sin(waterPhase * 1.3f)
        clipDial(canvas, cx, cy, dialR)
        paint.style = Paint.Style.FILL
        paint.color = withAlpha(p.accent, 0.06f + 0.10f * level)
        canvas.drawCircle(cx, cy, dialR, paint)
        paint.style = Paint.Style.STROKE
        paint.strokeCap = Paint.Cap.ROUND
        paint.strokeWidth = dp(6f + 8f * level + 2f * pulse)
        paint.color = withAlpha(p.accent, 0.28f + 0.40f * level)
        canvas.drawCircle(cx, cy, dialR - dp(8f), paint)
        canvas.restore()
    }

    /** Thick jelly shimmer on the inner dial, driven by the live microphone level. */
    private fun drawWaterSurface(canvas: Canvas, p: Palette, cx: Float, cy: Float, dialR: Float) {
        val level = (0.16f + 0.84f * voiceLevel).coerceIn(0f, 1f)
        canvas.save()
        dialClip.reset()
        dialClip.addCircle(cx, cy, dialR - dp(2f), Path.Direction.CW)
        canvas.clipPath(dialClip)

        paint.shader = null
        paint.style = Paint.Style.FILL
        paint.color = withAlpha(p.accent, 0.12f + 0.18f * level)
        canvas.drawCircle(cx, cy, dialR, paint)

        // Soft filled blobs that squash slowly, like jelly rather than thin water lines.
        for (i in 0..2) {
            val wobble = waterPhase * (0.55f + i * 0.12f) + i * 1.7f
            val bx = cx + cos(wobble) * dialR * (0.16f + 0.10f * level)
            val by = cy + sin(wobble * 0.82f + i) * dialR * (0.14f + 0.12f * level)
            val rx = dialR * (0.34f + 0.10f * level + 0.06f * sin(wobble * 1.3f))
            val ry = dialR * (0.26f + 0.12f * level + 0.07f * cos(wobble * 1.1f))
            paint.style = Paint.Style.FILL
            paint.color = withAlpha(if (i == 1) p.ink else p.accent, 0.10f + 0.16f * level)
            canvas.drawOval(RectF(bx - rx, by - ry, bx + rx, by + ry), paint)
        }

        paint.style = Paint.Style.STROKE
        paint.strokeCap = Paint.Cap.ROUND
        for (i in 0..2) {
            val ripple = ((waterPhase * 0.12f + i / 3f) % 1f)
            val radius = dialR * (0.22f + 0.70f * ripple)
            paint.strokeWidth = dp(5.5f + 4.5f * level) * (1f - ripple * 0.35f)
            paint.color = withAlpha(p.accent, (0.22f + 0.28f * level) * (1f - ripple))
            canvas.drawCircle(cx, cy, radius, paint)
        }

        paint.style = Paint.Style.FILL
        paint.color = withAlpha(p.ink, 0.12f + 0.16f * level)
        val shineX = cx - dialR * 0.26f + sin(waterPhase * 0.45f) * dialR * 0.06f
        val shineY = cy - dialR * 0.32f + cos(waterPhase * 0.38f) * dialR * 0.04f
        canvas.drawOval(
            RectF(
                shineX - dialR * 0.22f,
                shineY - dialR * 0.12f,
                shineX + dialR * 0.22f,
                shineY + dialR * 0.12f,
            ),
            paint,
        )
        canvas.restore()
    }

    override fun onDetachedFromWindow() {
        voiceActive = false
        super.onDetachedFromWindow()
    }

    private fun updateFromTouch(event: MotionEvent) {
        if (viewing) {
            // View only: a turn leaves viewing mode and never moves the draft or the reminder.
            onTurnWhileViewing?.invoke()
            return
        }
        val dx = event.x - width / 2f
        val dy = event.y - height / 2f
        if (hypot(dx.toDouble(), dy.toDouble()) < dp(18f)) return
        val next = minutesForAngle(pointerAngle(dx, dy))
        if (next != minutes) {
            val direction = if (next > minutes) 1 else -1
            minutes = next
            onDetent?.invoke(next, direction, next == MIN_MINUTES || next == MAX_MINUTES)
            onMinutesChanged?.invoke(next)
            sendAccessibilityEvent(AccessibilityEvent.TYPE_VIEW_SELECTED)
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (!interactive) return false
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                parent?.requestDisallowInterceptTouchEvent(true)
                updateFromTouch(event)
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                updateFromTouch(event)
                return true
            }
            MotionEvent.ACTION_UP -> {
                parent?.requestDisallowInterceptTouchEvent(false)
                performClick()
                return true
            }
            MotionEvent.ACTION_CANCEL -> {
                parent?.requestDisallowInterceptTouchEvent(false)
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    override fun performClick(): Boolean {
        super.performClick()
        return true
    }

    private fun nudge(direction: Int) {
        if (viewing) {
            onTurnWhileViewing?.invoke()
            return
        }
        val next = clampMinutes(minutes + direction * STEP_MINUTES)
        if (next == minutes) return
        val dir = if (next > minutes) 1 else -1
        minutes = next
        onDetent?.invoke(next, dir, next == MIN_MINUTES || next == MAX_MINUTES)
        onMinutesChanged?.invoke(next)
        sendAccessibilityEvent(AccessibilityEvent.TYPE_VIEW_SELECTED)
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        when (keyCode) {
            KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_PAGE_UP -> {
                nudge(1)
                return true
            }
            KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_DPAD_DOWN, KeyEvent.KEYCODE_PAGE_DOWN -> {
                nudge(-1)
                return true
            }
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun onInitializeAccessibilityNodeInfo(info: AccessibilityNodeInfo) {
        super.onInitializeAccessibilityNodeInfo(info)
        info.className = "android.widget.SeekBar"
        info.rangeInfo = AccessibilityNodeInfo.RangeInfo.obtain(
            AccessibilityNodeInfo.RangeInfo.RANGE_TYPE_INT,
            MIN_MINUTES.toFloat(), MAX_MINUTES.toFloat(), minutes.toFloat(),
        )
        if (minutes < MAX_MINUTES) info.addAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD)
        if (minutes > MIN_MINUTES) info.addAction(AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD)
        if (contentDescription.isNullOrEmpty()) {
            contentDescription = knobLabel(minutes, lang).full
        }
    }

    override fun performAccessibilityAction(action: Int, args: Bundle?): Boolean {
        when (action) {
            AccessibilityNodeInfo.ACTION_SCROLL_FORWARD -> {
                nudge(1)
                return true
            }
            AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD -> {
                nudge(-1)
                return true
            }
        }
        return super.performAccessibilityAction(action, args)
    }
}

/** Pill toggle switch, drawn to match the glass theme (mirrors .switch in styles.css). */
/** Downward chevron drawn at the end of a closed dropdown field. */
class ChevronView(context: Context) : View(context) {
    lateinit var palette: Palette
    private val density = resources.displayMetrics.density
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        paint.strokeWidth = 3f * density
        paint.color = if (::palette.isInitialized) palette.accent else Color.WHITE
        val path = Path()
        path.moveTo(w * 0.22f, h * 0.38f)
        path.lineTo(w * 0.50f, h * 0.66f)
        path.lineTo(w * 0.78f, h * 0.38f)
        canvas.drawPath(path, paint)
    }
}

class SwitchView(context: Context) : View(context) {
    var checked: Boolean = false
        set(value) {
            if (field != value) {
                field = value
                invalidate()
            }
        }
    var onChange: ((Boolean) -> Unit)? = null
    var palette: Palette? = null
        set(value) {
            field = value
            invalidate()
        }

    private val density = resources.displayMetrics.density
    private fun dp(v: Float) = v * density
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    init {
        isClickable = true
        isFocusable = true
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val w = resolveSize(dp(74f).toInt() + paddingLeft + paddingRight, widthMeasureSpec)
        val h = resolveSize(dp(48f).toInt() + paddingTop + paddingBottom, heightMeasureSpec)
        setMeasuredDimension(w, h)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val p = palette ?: return
        val w = width.toFloat()
        val h = height.toFloat()
        val trackH = dp(40f)
        val top = (h - trackH) / 2f
        val r = trackH / 2f
        val inset = dp(1.5f)

        paint.style = Paint.Style.FILL
        paint.color = if (checked) p.accent else p.well
        canvas.drawRoundRect(RectF(inset, top, w - inset, top + trackH), r, r, paint)

        paint.style = Paint.Style.STROKE
        paint.strokeWidth = dp(2f)
        paint.color = if (checked) p.accent else p.glassBorderSoft
        canvas.drawRoundRect(RectF(inset, top + inset, w - inset, top + trackH - inset), r, r, paint)

        val thumbR = dp(14f)
        val rtl = layoutDirection == LAYOUT_DIRECTION_RTL
        val atRight = checked != rtl
        val thumbCx = if (atRight) w - dp(4f) - thumbR else dp(4f) + thumbR
        paint.style = Paint.Style.FILL
        paint.color = if (checked) p.accentInk else p.inkSoft
        canvas.drawCircle(thumbCx, h / 2f, thumbR, paint)
    }

    override fun performClick(): Boolean {
        super.performClick()
        checked = !checked
        onChange?.invoke(checked)
        return true
    }

    override fun onInitializeAccessibilityNodeInfo(info: AccessibilityNodeInfo) {
        super.onInitializeAccessibilityNodeInfo(info)
        info.className = "android.widget.Switch"
        info.isCheckable = true
        info.isChecked = checked
        info.text = contentDescription
    }
}

/** Minimal wrapping row that respects RTL (no Flexbox dependency). */
class FlowLayout @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : ViewGroup(context, attrs) {
    var hGap: Int = 0
    var vGap: Int = 0

    override fun generateDefaultLayoutParams(): LayoutParams =
        MarginLayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT)

    override fun generateLayoutParams(attrs: AttributeSet?): LayoutParams = MarginLayoutParams(context, attrs)

    override fun checkLayoutParams(p: LayoutParams?): Boolean = p is MarginLayoutParams

    private class Row(val children: List<View>, val width: Int, val height: Int)

    private fun collectRows(
        available: Int,
        doMeasure: Boolean,
        widthSpec: Int,
        heightSpec: Int,
    ): Pair<List<Row>, IntArray> {
        val rows = ArrayList<Row>()
        var row = ArrayList<View>()
        var rowW = 0
        var rowH = 0
        var maxW = 0
        var totalH = 0

        fun flush() {
            if (row.isNotEmpty()) {
                rows.add(Row(row, rowW, rowH))
                maxW = maxOf(maxW, rowW)
                totalH += rowH
                row = ArrayList()
                rowW = 0
                rowH = 0
            }
        }

        for (i in 0 until childCount) {
            val child = getChildAt(i)
            if (child.visibility == GONE) continue
            val lp = child.layoutParams as MarginLayoutParams
            if (doMeasure) measureChildWithMargins(child, widthSpec, 0, heightSpec, 0)
            val cw = child.measuredWidth + lp.leftMargin + lp.rightMargin
            val ch = child.measuredHeight + lp.topMargin + lp.bottomMargin
            if (row.isNotEmpty() && rowW + hGap + cw > available) flush()
            if (row.isNotEmpty()) rowW += hGap
            row.add(child)
            rowW += cw
            rowH = maxOf(rowH, ch)
        }
        flush()
        totalH += vGap * maxOf(0, rows.size - 1)
        return rows to intArrayOf(maxW, totalH)
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val wMode = MeasureSpec.getMode(widthMeasureSpec)
        val wSize = MeasureSpec.getSize(widthMeasureSpec)
        val available = if (wMode == MeasureSpec.UNSPECIFIED) 100_000 else wSize - paddingLeft - paddingRight
        val (_, dims) = collectRows(available, true, widthMeasureSpec, heightMeasureSpec)
        setMeasuredDimension(
            resolveSize(dims[0] + paddingLeft + paddingRight, widthMeasureSpec),
            resolveSize(dims[1] + paddingTop + paddingBottom, heightMeasureSpec),
        )
    }

    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
        val available = width - paddingLeft - paddingRight
        val (rows, _) = collectRows(available, false, 0, 0)
        val rtl = layoutDirection == LAYOUT_DIRECTION_RTL
        var y = paddingTop
        for (row in rows) {
            var x = if (rtl) width - paddingRight - row.width else paddingLeft
            for (child in row.children) {
                val lp = child.layoutParams as MarginLayoutParams
                val left = x + lp.leftMargin
                child.layout(left, y + lp.topMargin, left + child.measuredWidth, y + lp.topMargin + child.measuredHeight)
                x += lp.leftMargin + child.measuredWidth + lp.rightMargin + hGap
            }
            y += row.height + vGap
        }
    }

    companion object {
        fun layoutParams(): LinearLayout.LayoutParams =
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
    }
}
