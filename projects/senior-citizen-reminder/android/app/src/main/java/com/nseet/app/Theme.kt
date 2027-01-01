package com.nseet.app

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PixelFormat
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
        )
    }
    // Dark glass (default)
    return Palette(
        bg = c(0xFF081512), bg2 = c(0xFF0C1F1B),
        glowMint = c(0x1A6FD9C4), glowGold = c(0x10F2C14E), glowPeri = c(0x148C9EF5),
        glassTop = c(0xE014342E), glassBottom = c(0xE00E2823),
        glassBorder = c(0xB36FD9C4), glassBorderSoft = c(0x526FD9C4),
        well = c(0xBD030C0A), wellBorder = c(0x14FFFFFF),
        ink = c(0xFFF7FBFA), inkSoft = c(0xFFB7C9C4), line = c(0x476FD9C4),
        accent = c(0xFF6FD9C4), accentInk = c(0xFF04211C), accentSoft = c(0x296FD9C4),
        gold = c(0xFFF2C14E), goldInk = c(0xFF1F1503), goldSoft = c(0x24F2C14E),
        peri = c(0xFF8C9EF5), periInk = c(0xFFCDD5FF), periSoft = c(0x2E8C9EF5),
        good = c(0xFF86E06A), danger = c(0xFFFF7A6E), dangerInk = c(0xFF2A0805), dangerSoft = c(0x29FF7A6E),
        dial1 = c(0xFF1E4F45), dial2 = c(0xFF0B2420), dial3 = c(0xFF05110F),
        tick = c(0x57FFFFFF), track = c(0x1AFFFFFF), isLight = false,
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
