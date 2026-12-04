package com.example.mimeproductivity.ui.stock

import android.graphics.Canvas
import android.graphics.Paint
import android.text.style.ReplacementSpan

// A chip cannot hold a child view, so the count badge is drawn inside its text.
class PillSpan(private val background: Int, private val foreground: Int) : ReplacementSpan() {

    override fun getSize(
        paint: Paint, text: CharSequence, start: Int, end: Int, fm: Paint.FontMetricsInt?
    ): Int = (paint.measureText(text, start, end) * SCALE + paint.textSize).toInt()

    override fun draw(
        canvas: Canvas, text: CharSequence, start: Int, end: Int,
        x: Float, top: Int, y: Int, bottom: Int, paint: Paint
    ) {
        val pill = Paint(paint).apply { textSize = paint.textSize * SCALE }
        val width = pill.measureText(text, start, end) + paint.textSize
        val centre = y + (paint.ascent() + paint.descent()) / 2
        val half = paint.textSize * HALF_HEIGHT
        pill.color = background
        canvas.drawRoundRect(x, centre - half, x + width, centre + half, half, half, pill)
        pill.color = foreground
        val baseline = centre - (pill.ascent() + pill.descent()) / 2
        canvas.drawText(text, start, end, x + paint.textSize / 2, baseline, pill)
    }

    private companion object {
        const val SCALE = 0.85f
        const val HALF_HEIGHT = 0.75f
    }
}
