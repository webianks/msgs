package com.webianks.msgs.ui

import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import kotlin.math.abs
import kotlin.math.min

/** A coloured circle with the contact's initial. Replaces the unmaintained TextDrawable library. */
class AvatarDrawable(name: String) : Drawable() {

    private val letter = name.firstOrNull { it.isLetterOrDigit() }?.uppercaseChar()?.toString() ?: "#"
    private val circle = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = colorFor(name) }
    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFFFFFFF.toInt()
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
    }

    override fun draw(canvas: Canvas) {
        val b = bounds
        val radius = min(b.width(), b.height()) / 2f
        canvas.drawCircle(b.exactCenterX(), b.exactCenterY(), radius, circle)
        text.textSize = radius
        val y = b.exactCenterY() - (text.descent() + text.ascent()) / 2
        canvas.drawText(letter, b.exactCenterX(), y, text)
    }

    override fun setAlpha(alpha: Int) { circle.alpha = alpha; text.alpha = alpha }
    override fun setColorFilter(colorFilter: ColorFilter?) { circle.colorFilter = colorFilter }
    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT

    companion object {
        private val PALETTE = intArrayOf(
            0xFFE57373.toInt(), 0xFFF06292.toInt(), 0xFFBA68C8.toInt(), 0xFF9575CD.toInt(),
            0xFF7986CB.toInt(), 0xFF64B5F6.toInt(), 0xFF4FC3F7.toInt(), 0xFF4DB6AC.toInt(),
            0xFF81C784.toInt(), 0xFFFFB74D.toInt(), 0xFFFF8A65.toInt(), 0xFFA1887F.toInt(),
        )
        fun colorFor(key: String): Int = PALETTE[abs(key.hashCode() % PALETTE.size)]
    }
}
