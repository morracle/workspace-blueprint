package com.nseet.app

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.util.TypedValue

/**
 * Good Scale-inspired visual tokens, mirroring prototype/styles.css:
 * deep pine canvas, translucent mint-edged glass, dark "wells", gold primary,
 * periwinkle secondary, mint confirm, green done, coral due; plus light and
 * high-contrast variants.
 */
data class Palette(
    val bg: Int,
    val bg2: Int,
    val glowMint: Int,
    val glowGold: Int,
    val glowPeri: Int,
    val glassTop: Int,
    val glassBottom: Int,
    val glassBorder: Int,
    val glassBorderSoft: Int,
    val well: Int,
    val wellBorder: Int,
    val ink: Int,
    val inkSoft: Int,
    val line: Int,
    val accent: Int,
    val accentInk: Int,
    val accentSoft: Int,
    val gold: Int,
    val goldInk: Int,
    val goldSoft: Int,
    val peri: Int,
    val periInk: Int,
    val periSoft: Int,
    val good: Int,
    val danger: Int,
    val dangerInk: Int,
    val dangerSoft: Int,
    val dial1: Int,
    val dial2: Int,
    val dial3: Int,
    val tick: Int,
    val track: Int,
    val isLight: Boolean,
    // Glass v2 tokens (Really Good Scale study, sampled values). See
    // design_assets/really-good-scale/palette.md.
    val rimLight: Int,
    val rimDeep: Int,
    val innerWall: Int,
    val specular: Int,
    val lipMint: Int,
    val lipGold: Int,
    val lipPeri: Int,
    val headerTop: Int,
    val headerBottom: Int,
    val goldGloss: Int,
    /** False in high contrast: draw flat fills with plain borders, no lips or highlights. */
    val glassFx: Boolean,
)

private fun c(hex: Long): Int = hex.toInt()

fun paletteFor(s: Settings): Palette {
    if (s.highContrast) {
        return Palette(
            bg = c(0xFF000000), bg2 = c(0xFF000000),
            glowMint = 0, glowGold = 0, glowPeri = 0,
            glassTop = c(0xFF0A0A0A), glassBottom = c(0xFF0A0A0A),
            glassBorder = c(0xFFFFFFFF), glassBorderSoft = c(0xFFFFFFFF),
            well = c(0xFF000000), wellBorder = c(0xFFFFFFFF),
            ink = c(0xFFFFFFFF), inkSoft = c(0xFFF2F2F2), line = c(0xFFFFFFFF),
            accent = c(0xFFFFD400), accentInk = c(0xFF000000), accentSoft = c(0xFF262200),
            gold = c(0xFFFFD400), goldInk = c(0xFF000000), goldSoft = c(0xFF262200),
            peri = c(0xFF9FD8FF), periInk = c(0xFFFFFFFF), periSoft = c(0xFF0A2233),
            good = c(0xFF4DE38A), danger = c(0xFFFF6B61), dangerInk = c(0xFF000000), dangerSoft = c(0xFF3A0F0C),
            dial1 = c(0xFF1A1A1A), dial2 = c(0xFF101010), dial3 = c(0xFF050505),
            tick = c(0x99FFFFFF), track = c(0xFF333333), isLight = false,
            rimLight = c(0xFFFFFFFF), rimDeep = c(0xFFFFFFFF), innerWall = 0,
            specular = 0, lipMint = c(0xFFFFFFFF), lipGold = c(0xFFFFFFFF), lipPeri = c(0xFFFFFFFF),
            headerTop = c(0xFF0A0A0A), headerBottom = c(0xFF0A0A0A), goldGloss = c(0xFFFFD400),
            glassFx = false,
        )
    }
    if (s.mode == "light") {
        return Palette(
            bg = c(0xFFE6F2EE), bg2 = c(0xFFF3FAF7),
            glowMint = c(0x1F0E7C6B), glowGold = c(0x1AD99A12), glowPeri = c(0x145566D6),
            glassTop = c(0xF5FFFFFF), glassBottom = c(0xEBFFFFFF),
            glassBorder = c(0xA30E7C6B), glassBorderSoft = c(0x4D0E7C6B),
            well = c(0xEBF4FBF8), wellBorder = c(0x330E7C6B),
            ink = c(0xFF0B2620), inkSoft = c(0xFF3A544B), line = c(0x420E7C6B),
            accent = c(0xFF0E7C6B), accentInk = c(0xFFFFFFFF), accentSoft = c(0x1F0E7C6B),
            gold = c(0xFFD99A12), goldInk = c(0xFF1F1503), goldSoft = c(0x29D99A12),
            peri = c(0xFF5566D6), periInk = c(0xFF26348F), periSoft = c(0x1F5566D6),
            good = c(0xFF15733A), danger = c(0xFFB3261E), dangerInk = c(0xFFFFFFFF), dangerSoft = c(0x1AB3261E),
            dial1 = c(0xFFFFFFFF), dial2 = c(0xFFE6F1ED), dial3 = c(0xFFCFE0DA),
            tick = c(0x520B2620), track = c(0xFFCDE0DA), isLight = true,
            rimLight = c(0xFF3FA898), rimDeep = c(0xFF0B6557), innerWall = c(0x330E7C6B),
            specular = c(0xB3FFFFFF), lipMint = c(0xFF085E53), lipGold = c(0xFF9A6A0C), lipPeri = c(0xFF3B4AA8),
            headerTop = c(0xFFFFFFFF), headerBottom = c(0xFFE3F1EC), goldGloss = c(0xFFFFE3A8),
            glassFx = true,
        )
    }
    // Dark glass (default)
    return Palette(
        bg = c(0xFF081717), bg2 = c(0xFF0B1E1E),
        glowMint = c(0x146FD9C4), glowGold = c(0x0CF2C14E), glowPeri = c(0x108DBAF2),
        glassTop = c(0xF02C4949), glassBottom = c(0xF01A3839),
        glassBorder = c(0xFF6FD9C4), glassBorderSoft = c(0x996FD9C4),
        well = c(0xFF0A1E1F), wellBorder = c(0xFF173334),
        ink = c(0xFFF7FBFA), inkSoft = c(0xFFD4DFDC), line = c(0x476FD9C4),
        accent = c(0xFF6CD9CF), accentInk = c(0xFF04211C), accentSoft = c(0x296FD9C4),
        gold = c(0xFFFFD06A), goldInk = c(0xFF081717), goldSoft = c(0x24F2C14E),
        peri = c(0xFF8DBAF2), periInk = c(0xFFD6E6FC), periSoft = c(0x2E8C9EF5),
        good = c(0xFF86E06A), danger = c(0xFFFF7A6E), dangerInk = c(0xFF2A0805), dangerSoft = c(0x29FF7A6E),
        dial1 = c(0xFF2C4949), dial2 = c(0xFF0F2425), dial3 = c(0xFF091B1C),
        tick = c(0x8C6FD9C4), track = c(0x1AFFFFFF), isLight = false,
            rimLight = c(0xFF86E0D7), rimDeep = c(0xFF4FB3A8), innerWall = c(0xFF1A3939),
            specular = c(0x2EFFFFFF), lipMint = c(0xFF087573), lipGold = c(0xFFA87822), lipPeri = c(0xFF3F5A9E),
            headerTop = c(0xFF284445), headerBottom = c(0xFF203E3F), goldGloss = c(0xFFFFDD95),
            glassFx = true,
    )
}

fun withAlpha(color: Int, alpha: Float): Int {
    val a = (alpha.coerceIn(0f, 1f) * 255f + 0.5f).toInt()
    return (color and 0x00FFFFFF) or (a shl 24)
}

fun blend(from: Int, to: Int, t: Float): Int {
    val f = t.coerceIn(0f, 1f)
    val a = (Color.alpha(from) + (Color.alpha(to) - Color.alpha(from)) * f).toInt()
    val r = (Color.red(from) + (Color.red(to) - Color.red(from)) * f).toInt()
    val g = (Color.green(from) + (Color.green(to) - Color.green(from)) * f).toInt()
    val b = (Color.blue(from) + (Color.blue(to) - Color.blue(from)) * f).toInt()
    return Color.argb(a, r, g, b)
}

fun lighten(color: Int, f: Float): Int = blend(color, Color.WHITE, f)
fun darken(color: Int, f: Float): Int = blend(color, Color.BLACK, f)

/** Pine canvas with soft mint / periwinkle / gold glows for the translucent glass to pick up. */
class GlowDrawable(private val p: Palette) : Drawable() {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    override fun draw(canvas: Canvas) {
        val b = bounds
        val w = b.width().toFloat()
        val h = b.height().toFloat()
        if (w <= 0f || h <= 0f) return

        paint.style = Paint.Style.FILL
        paint.shader = LinearGradient(0f, 0f, 0f, h, p.bg2, p.bg, Shader.TileMode.CLAMP)
        canvas.drawRect(b, paint)

        val span = maxOf(w, h)
        glow(canvas, w * 0.10f, -h * 0.06f, span * 0.62f, p.glowMint)
        glow(canvas, w * 1.02f, h * 0.06f, span * 0.55f, p.glowPeri)
        glow(canvas, w * 0.50f, h * 1.08f, span * 0.64f, p.glowGold)
        paint.shader = null
    }

    private fun glow(canvas: Canvas, cx: Float, cy: Float, radius: Float, color: Int) {
        if (Color.alpha(color) == 0) return
        paint.shader = RadialGradient(cx, cy, radius, color, color and 0x00FFFFFF, Shader.TileMode.CLAMP)
        canvas.drawRect(bounds, paint)
    }

    override fun setAlpha(alpha: Int) {
        paint.alpha = alpha
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {
        paint.colorFilter = colorFilter
    }

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}

/** Small drawing helpers shared by activities and custom views. */
object Ui {
    fun dp(ctx: Context, v: Float): Int = (v * ctx.resources.displayMetrics.density + 0.5f).toInt()
    fun dp(ctx: Context, v: Int): Int = dp(ctx, v.toFloat())

    var uiLang: String = "ar"
    private var atkinsonRegular: Typeface? = null
    private var atkinsonBold: Typeface? = null
    private var arabicRegular: Typeface? = null
    private var arabicBold: Typeface? = null

    fun initFonts(ctx: Context) {
        if (atkinsonRegular != null) return
        atkinsonRegular = loadFont(ctx, R.font.atkinson_hyperlegible_regular)
        atkinsonBold = loadFont(ctx, R.font.atkinson_hyperlegible_bold)
        arabicRegular = loadFont(ctx, R.font.noto_sans_arabic_regular)
        arabicBold = loadFont(ctx, R.font.noto_sans_arabic_bold)
    }

    private fun loadFont(ctx: Context, id: Int): Typeface? = try {
        ctx.resources.getFont(id)
    } catch (_: Exception) {
        null
    }

    /**
     * Clear-font option: Atkinson Hyperlegible for English, Noto Sans Arabic for Arabic.
     * Falls back to the system sans-serif if a bundled file cannot be loaded.
     */
    fun typeface(bold: Boolean, clearFont: Boolean): Typeface {
        if (clearFont) {
            val chosen = if (uiLang == "ar") {
                if (bold) arabicBold else arabicRegular
            } else {
                if (bold) atkinsonBold else atkinsonRegular
            }
            if (chosen != null) return chosen
        }
        return Typeface.create("sans-serif", if (bold) Typeface.BOLD else Typeface.NORMAL)
    }

    fun gradient(ctx: Context, top: Int, bottom: Int, radiusDp: Float, strokeDp: Float = 0f, strokeColor: Int = 0): GradientDrawable =
        GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, intArrayOf(top, bottom)).apply {
            cornerRadius = dp(ctx, radiusDp).toFloat()
            if (strokeDp > 0f) setStroke(dp(ctx, strokeDp), strokeColor)
        }

    fun solid(ctx: Context, fill: Int, radiusDp: Float, strokeDp: Float = 0f, strokeColor: Int = 0): GradientDrawable =
        GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            setColor(fill)
            cornerRadius = dp(ctx, radiusDp).toFloat()
            if (strokeDp > 0f) setStroke(dp(ctx, strokeDp), strokeColor)
        }

    fun oval(ctx: Context, fill: Int, strokeDp: Float = 0f, strokeColor: Int = 0): GradientDrawable =
        GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(fill)
            if (strokeDp > 0f) setStroke(dp(ctx, strokeDp), strokeColor)
        }

    fun pressable(ctx: Context, bg: Drawable, rippleColor: Int): Drawable =
        RippleDrawable(ColorStateList.valueOf(rippleColor), bg, null)

    fun sp(ctx: Context, value: Float): Float = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, value, ctx.resources.displayMetrics)
}

// ============================================================================
// Glass v2: thick polished glass drawn with gradients only (works on API 26+).
// ============================================================================

/**
 * "Glass block" surface for cards and glass buttons:
 *  - bottom lip in [Palette.rimDeep] under the face (depth),
 *  - face: vertical gradient top -> bottom,
 *  - optional lighter header band across the top (cards),
 *  - static specular sheen from the top edge,
 *  - darker inner wall line just inside the rim,
 *  - rim stroke lit on top ([Palette.rimLight]) and deeper at the bottom ([Palette.rimDeep]).
 * High contrast ([Palette.glassFx] false) draws the old flat fill with a plain border.
 */
class GlassBlockDrawable(
    private val p: Palette,
    private val density: Float,
    private val radiusDp: Float,
    private val top: Int,
    private val bottom: Int,
    private val border: Int,
    private val strokeDp: Float = 2f,
    private val headerBand: Boolean = true,
    private val lip: Boolean = true,
) : Drawable() {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rect = RectF()
    private val clip = Path()
    private fun dp(v: Float) = v * density

    override fun draw(canvas: Canvas) {
        val b = bounds
        if (b.width() <= 0 || b.height() <= 0) return
        val r = dp(radiusDp)
        val lipH = if (lip && p.glassFx) dp(3f) else 0f
        val inset = dp(strokeDp) / 2f

        if (!p.glassFx) {
            rect.set(b.left + inset, b.top + inset, b.right - inset, b.bottom - inset)
            paint.shader = null
            paint.style = Paint.Style.FILL
            paint.color = top
            canvas.drawRoundRect(rect, r, r, paint)
            if (strokeDp > 0f) {
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = dp(strokeDp)
                paint.color = border
                canvas.drawRoundRect(rect, r, r, paint)
            }
            return
        }

        // Bottom lip.
        if (lipH > 0f) {
            rect.set(b.left + inset, b.top + lipH, b.right - inset, b.bottom - inset)
            paint.shader = null
            paint.style = Paint.Style.FILL
            paint.color = p.rimDeep
            canvas.drawRoundRect(rect, r, r, paint)
        }

        // Face.
        val faceBottom = b.bottom - lipH
        rect.set(b.left.toFloat(), b.top.toFloat(), b.right.toFloat(), faceBottom)
        clip.reset()
        clip.addRoundRect(rect, r, r, Path.Direction.CW)
        canvas.save()
        canvas.clipPath(clip)
        paint.style = Paint.Style.FILL
        paint.shader = LinearGradient(0f, rect.top, 0f, rect.bottom, top, bottom, Shader.TileMode.CLAMP)
        canvas.drawRect(rect, paint)

        // Header band: lighter slate across the top ~22% (at least 26 dp), fading into the face.
        if (headerBand) {
            val bandH = maxOf(dp(26f), rect.height() * 0.22f).coerceAtMost(rect.height() * 0.5f)
            paint.shader = LinearGradient(
                0f, rect.top, 0f, rect.top + bandH,
                intArrayOf(p.headerTop, p.headerBottom, p.headerBottom and 0x00FFFFFF),
                floatArrayOf(0f, 0.75f, 1f), Shader.TileMode.CLAMP,
            )
            canvas.drawRect(rect.left, rect.top, rect.right, rect.top + bandH, paint)
        }

        // Static specular sheen along the top edge.
        if (Color.alpha(p.specular) > 0) {
            val sheenH = minOf(dp(34f), rect.height() * 0.35f)
            paint.shader = LinearGradient(0f, rect.top, 0f, rect.top + sheenH, p.specular, p.specular and 0x00FFFFFF, Shader.TileMode.CLAMP)
            canvas.drawRect(rect.left, rect.top, rect.right, rect.top + sheenH, paint)
        }
        paint.shader = null
        canvas.restore()

        // Inner wall line.
        if (Color.alpha(p.innerWall) > 0) {
            val wi = dp(strokeDp) + dp(1.5f)
            rect.set(b.left + wi, b.top + wi, b.right - wi, faceBottom - wi)
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = dp(1f)
            paint.color = p.innerWall
            canvas.drawRoundRect(rect, (r - wi).coerceAtLeast(0f), (r - wi).coerceAtLeast(0f), paint)
        }

        // Lit rim.
        rect.set(b.left + inset, b.top + inset, b.right - inset, faceBottom - inset)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = dp(strokeDp)
        val mid = if (Color.alpha(border) > 0) border else p.glassBorder
        paint.shader = LinearGradient(
            0f, rect.top, 0f, rect.bottom,
            intArrayOf(p.rimLight, mid, p.rimDeep), floatArrayOf(0f, 0.45f, 1f), Shader.TileMode.CLAMP,
        )
        canvas.drawRoundRect(rect, r, r, paint)
        paint.shader = null
    }

    override fun isStateful(): Boolean = false
    override fun setAlpha(alpha: Int) { paint.alpha = alpha }
    override fun setColorFilter(colorFilter: ColorFilter?) { paint.colorFilter = colorFilter }
    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}

/**
 * Chunky tactile key for primary actions: a darker same-hue lip, a bright face
 * sitting on it, and a soft top sheen. When pressed the face moves down onto the
 * lip. High contrast draws a flat fill with a plain border.
 */
class KeyDrawable(
    private val p: Palette,
    private val density: Float,
    private val radiusDp: Float,
    private val faceTop: Int,
    private val faceBottom: Int,
    private val lipColor: Int,
    private val flatBorder: Int,
) : Drawable() {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rect = RectF()
    private val clip = Path()
    private var pressed = false
    private fun dp(v: Float) = v * density

    override fun isStateful(): Boolean = true

    override fun onStateChange(state: IntArray): Boolean {
        val now = state.contains(android.R.attr.state_pressed)
        if (now == pressed) return false
        pressed = now
        invalidateSelf()
        return true
    }

    override fun draw(canvas: Canvas) {
        val b = bounds
        if (b.width() <= 0 || b.height() <= 0) return
        val r = dp(radiusDp)
        if (!p.glassFx) {
            val inset = dp(1f)
            rect.set(b.left + inset, b.top + inset, b.right - inset, b.bottom - inset)
            paint.shader = null
            paint.style = Paint.Style.FILL
            paint.color = faceTop
            canvas.drawRoundRect(rect, r, r, paint)
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = dp(2f)
            paint.color = flatBorder
            canvas.drawRoundRect(rect, r, r, paint)
            return
        }
        val lipH = dp(5f)
        // Lip (full shape, visible below the face).
        rect.set(b.left.toFloat(), b.top.toFloat(), b.right.toFloat(), b.bottom.toFloat())
        paint.shader = null
        paint.style = Paint.Style.FILL
        paint.color = lipColor
        canvas.drawRoundRect(rect, r, r, paint)

        // Face.
        val shift = if (pressed) dp(3f) else 0f
        rect.set(b.left.toFloat(), b.top + shift, b.right.toFloat(), b.bottom - lipH + shift)
        clip.reset()
        clip.addRoundRect(rect, r, r, Path.Direction.CW)
        canvas.save()
        canvas.clipPath(clip)
        paint.shader = LinearGradient(0f, rect.top, 0f, rect.bottom, faceTop, faceBottom, Shader.TileMode.CLAMP)
        canvas.drawRect(rect, paint)
        val sheen = if (p.isLight) withAlpha(Color.WHITE, 0.45f) else withAlpha(Color.WHITE, 0.22f)
        val sheenH = rect.height() * 0.45f
        paint.shader = LinearGradient(0f, rect.top, 0f, rect.top + sheenH, sheen, sheen and 0x00FFFFFF, Shader.TileMode.CLAMP)
        canvas.drawRect(rect.left, rect.top, rect.right, rect.top + sheenH, paint)
        paint.shader = null
        // Thin lit edge on top of the face.
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = dp(1.5f)
        paint.color = withAlpha(Color.WHITE, if (p.isLight) 0.55f else 0.35f)
        canvas.drawRoundRect(rect, r, r, paint)
        canvas.restore()
    }

    override fun setAlpha(alpha: Int) { paint.alpha = alpha }
    override fun setColorFilter(colorFilter: ColorFilter?) { paint.colorFilter = colorFilter }
    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}

/** Dark recessed "well" with a thin inner wall line, for inputs and number pills. */
class WellDrawable(
    private val p: Palette,
    private val density: Float,
    private val radiusDp: Float,
) : Drawable() {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rect = RectF()
    private fun dp(v: Float) = v * density

    override fun draw(canvas: Canvas) {
        val b = bounds
        val r = dp(radiusDp)
        val inset = dp(1f)
        rect.set(b.left + inset, b.top + inset, b.right - inset, b.bottom - inset)
        paint.shader = null
        paint.style = Paint.Style.FILL
        paint.color = p.well
        canvas.drawRoundRect(rect, r, r, paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = dp(1.5f)
        paint.color = if (p.glassFx) p.wellBorder else p.wellBorder
        canvas.drawRoundRect(rect, r, r, paint)
        if (p.glassFx) {
            // Inner shadow line at the top of the well.
            val wi = dp(3f)
            rect.set(b.left + wi, b.top + wi, b.right - wi, b.bottom - wi)
            paint.strokeWidth = dp(1f)
            paint.shader = LinearGradient(0f, rect.top, 0f, rect.bottom, withAlpha(Color.BLACK, if (p.isLight) 0.10f else 0.45f), 0x00000000, Shader.TileMode.CLAMP)
            canvas.drawRoundRect(rect, (r - wi).coerceAtLeast(0f), (r - wi).coerceAtLeast(0f), paint)
            paint.shader = null
        }
    }

    override fun setAlpha(alpha: Int) { paint.alpha = alpha }
    override fun setColorFilter(colorFilter: ColorFilter?) { paint.colorFilter = colorFilter }
    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}
