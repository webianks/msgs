package com.webianks.msgs.ui

import android.view.View
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding

/**
 * Pads a view by the system bar (and optionally keyboard) insets, on top of its own XML padding.
 * Needed because apps targeting Android 15+ are always drawn edge to edge.
 */
fun View.padForSystemBars(top: Boolean = false, bottom: Boolean = false, ime: Boolean = false, sides: Boolean = true) {
    val start = paddingStart; val end = paddingEnd; val initialTop = paddingTop; val initialBottom = paddingBottom
    ViewCompat.setOnApplyWindowInsetsListener(this) { v, insets ->
        val types = WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout() or
            (if (ime) WindowInsetsCompat.Type.ime() else 0)
        val bars = insets.getInsets(types)
        v.updatePadding(
            left = if (sides) start + bars.left else start,
            right = if (sides) end + bars.right else end,
            top = if (top) initialTop + bars.top else initialTop,
            bottom = if (bottom) initialBottom + bars.bottom else initialBottom,
        )
        insets
    }
}

/** Adds the system bar insets to a view's bottom and end margins (for floating buttons). */
fun View.padForSystemBarsAsMargin() {
    val lp = layoutParams as? android.view.ViewGroup.MarginLayoutParams ?: return
    val initialBottom = lp.bottomMargin; val initialEnd = lp.marginEnd
    ViewCompat.setOnApplyWindowInsetsListener(this) { v, insets ->
        val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
        (v.layoutParams as android.view.ViewGroup.MarginLayoutParams).apply {
            bottomMargin = initialBottom + bars.bottom
            marginEnd = initialEnd + maxOf(bars.left, bars.right)
        }
        v.requestLayout()
        insets
    }
}
