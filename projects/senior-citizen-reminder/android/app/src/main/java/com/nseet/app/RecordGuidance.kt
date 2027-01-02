package com.nseet.app

import android.content.Context
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.ViewTreeObserver
import android.widget.FrameLayout
import android.widget.TextView

/** Pure state for the optional guidance shown after a voice or video recording. */
object RecordGuidance {
    const val BOTH = "steps_and_quick"
    const val STEPS = "steps"
    const val QUICK = "quick"
    const val OFF = "off"
    const val DEFAULT = BOTH
    val OPTIONS = listOf(BOTH, STEPS, QUICK, OFF)

    enum class Source { VOICE, VIDEO }
    enum class Phase { IDLE, SET_TIME, START }

    data class State(
        val phase: Phase = Phase.IDLE,
        val source: Source? = null,
        val focusTimer: Boolean = false,
    )

    const val AUTO_START = false

    fun normalize(mode: String): String = if (mode in OPTIONS) mode else DEFAULT
    fun showsSteps(mode: String): Boolean = normalize(mode).let { it == BOTH || it == STEPS }
    fun quickStart(mode: String): Boolean = normalize(mode).let { it == BOTH || it == QUICK }

    fun recorded(mode: String, source: Source): State {
        if (normalize(mode) == OFF) return State()
        return State(Phase.SET_TIME, source, focusTimer = quickStart(mode))
    }

    fun focusHandled(state: State): State = state.copy(focusTimer = false)

    fun timeChosen(state: State): State =
        if (state.phase == Phase.SET_TIME) state.copy(phase = Phase.START, focusTimer = false) else state

    fun changeMode(state: State, mode: String): State =
        if (normalize(mode) == OFF) State() else state.copy(focusTimer = false)

    fun removed(state: State, removed: Source, hasVoice: Boolean, hasVideo: Boolean): State {
        if (state.phase == Phase.IDLE) return state
        if (state.source != removed) return state
        return when {
            removed == Source.VOICE && hasVideo -> state.copy(source = Source.VIDEO, focusTimer = false)
            removed == Source.VIDEO && hasVoice -> state.copy(source = Source.VOICE, focusTimer = false)
            else -> State()
        }
    }

    fun end(): State = State()

    fun active(state: State, mode: String): Boolean = state.phase != Phase.IDLE && normalize(mode) != OFF

    fun highlightTimer(state: State, mode: String): Boolean =
        active(state, mode) && state.phase == Phase.SET_TIME

    fun highlightStart(state: State, mode: String): Boolean =
        active(state, mode) && (state.phase == Phase.START || quickStart(mode))

    fun completed(state: State, step: Int): Boolean = when (state.phase) {
        Phase.IDLE -> false
        Phase.SET_TIME -> step == 1
        Phase.START -> step == 1 || step == 2
    }

    fun current(state: State, step: Int): Boolean =
        (state.phase == Phase.SET_TIME && step == 2) || (state.phase == Phase.START && step == 3)

    /** Physical left-to-right order of the recording buttons, identical in Arabic and English. */
    fun buttonsLeftToRight(): List<Source> = listOf(Source.VIDEO, Source.VOICE)

    /** TalkBack follows the reading direction: left to right in English, right to left in Arabic. */
    fun accessibilityOrder(lang: String): List<Source> =
        if (lang == "ar") buttonsLeftToRight().reversed() else buttonsLeftToRight()
}

/** Static badges placed over the scrolling content. Does not intercept touches. */
class GuidanceOverlay(context: Context) : FrameLayout(context) {
    val badges: List<TextView> = List(3) {
        TextView(context).apply {
            gravity = Gravity.CENTER
            includeFontPadding = false
            visibility = View.GONE
            isClickable = false
            isFocusable = false
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_YES
        }
    }
    var targets: List<View?> = listOf(null, null, null)
    var rtl: Boolean = false
    private val density = context.resources.displayMetrics.density

    init {
        clipChildren = false
        clipToPadding = false
        badges.forEach { addView(it, LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP or Gravity.LEFT)) }
    }

    private fun px(v: Float) = (v * density + 0.5f).toInt()
    private val preDraw = ViewTreeObserver.OnPreDrawListener {
        place()
        true
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        viewTreeObserver.addOnPreDrawListener(preDraw)
    }

    override fun onDetachedFromWindow() {
        viewTreeObserver.removeOnPreDrawListener(preDraw)
        super.onDetachedFromWindow()
    }

    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
        super.onLayout(changed, l, t, r, b)
        place()
    }

    private fun place() {
        val origin = IntArray(2)
        getLocationInWindow(origin)
        for (i in badges.indices) {
            val badge = badges[i]
            if (badge.visibility != View.VISIBLE) continue
            val target = targets.getOrNull(i)
            if (target == null || !target.isShown) {
                if (badge.alpha != 0f) badge.alpha = 0f
                continue
            }
            if (badge.alpha != 1f) badge.alpha = 1f
            val loc = IntArray(2)
            target.getLocationInWindow(loc)
            val tx = loc[0] - origin[0]
            val ty = loc[1] - origin[1]
            val w = badge.width
            val x = when (i) {
                0 -> if (rtl) tx + target.width - w + px(4f) else tx - px(4f)
                1 -> tx - px(28f)
                else -> if (rtl) tx + target.width - w - px(12f) else tx + px(12f)
            }.coerceIn(0, maxOf(0, width - w))
            val y = when (i) {
                0 -> ty - px(8f)
                1 -> ty + px(4f)
                else -> ty + (target.height - badge.height) / 2
            }
            val dx = (x - badge.left).toFloat()
            val dy = (y - badge.top).toFloat()
            if (badge.translationX != dx) badge.translationX = dx
            if (badge.translationY != dy) badge.translationY = dy
        }
    }
}
