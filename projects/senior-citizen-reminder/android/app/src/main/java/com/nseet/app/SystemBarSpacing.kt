package com.nseet.app

import android.os.Build
import android.view.View
import android.view.WindowInsets

/** Keeps new fixed controls clear of the status and navigation bars, including edge-to-edge windows. */
object SystemBarSpacing {
    fun apply(view: View, onInsets: (top: Int, bottom: Int) -> Unit) {
        var lastTop = -1
        var lastBottom = -1
        fun update() {
            val insets = view.rootWindowInsets ?: return
            val top: Int
            val bottom: Int
            if (Build.VERSION.SDK_INT >= 30) {
                val bars = insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
                top = bars.top
                bottom = bars.bottom
            } else {
                @Suppress("DEPRECATION")
                val t = insets.systemWindowInsetTop
                @Suppress("DEPRECATION")
                val b = insets.systemWindowInsetBottom
                top = t
                bottom = b
            }
            val parent = view.parent as? View
            val loc = IntArray(2)
            (parent ?: view).getLocationOnScreen(loc)
            val parentHeight = (parent ?: view).height
            val screen = if (Build.VERSION.SDK_INT >= 30) {
                view.context.getSystemService(android.view.WindowManager::class.java).currentWindowMetrics.bounds.height()
            } else {
                view.rootView.height
            }
            val needTop = (top - loc[1]).coerceAtLeast(0)
            val needBottom = (loc[1] + parentHeight - (screen - bottom)).coerceAtLeast(0)
            if (needTop != lastTop || needBottom != lastBottom) {
                lastTop = needTop
                lastBottom = needBottom
                onInsets(needTop, needBottom)
            }
        }
        view.addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(v: View) {
                v.post { update() }
            }
            override fun onViewDetachedFromWindow(v: View) = Unit
        })
        view.setOnApplyWindowInsetsListener { v, insets ->
            v.post { update() }
            insets
        }
    }
}
