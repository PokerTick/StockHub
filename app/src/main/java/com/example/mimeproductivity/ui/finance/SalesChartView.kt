package com.example.mimeproductivity.ui.finance

import android.content.Context
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader
import android.util.AttributeSet
import android.view.View
import androidx.core.content.ContextCompat
import com.example.mimeproductivity.R

// Drawn with Canvas so the chart needs no extra library.
class SalesChartView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : View(context, attrs) {

    private var values: List<Long> = emptyList()

    private val lineWidth = resources.getDimension(R.dimen.chart_line)
    private val dotRadius = resources.getDimension(R.dimen.chart_dot)
    private val inset = dotRadius + lineWidth

    private val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        color = ContextCompat.getColor(context, R.color.surface_container_highest)
        strokeWidth = resources.getDimension(R.dimen.chart_grid)
        val dash = resources.getDimension(R.dimen.chart_dash)
        pathEffect = DashPathEffect(floatArrayOf(dash, dash), 0f)
    }
    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        color = ContextCompat.getColor(context, R.color.primary)
        strokeWidth = lineWidth
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.primary)
    }
    private val dotRingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.surface)
    }
    private val line = Path()
    private val area = Path()

    // Only for the layout editor preview, which cannot run the ViewModel.
    private val preview = if (isInEditMode) {
        ContextCompat.getDrawable(context, R.drawable.chart_sales_placeholder)
    } else {
        null
    }

    fun setValues(values: List<Long>) {
        this.values = values
        invalidate()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        fillPaint.shader = LinearGradient(
            0f, 0f, 0f, h.toFloat(),
            ContextCompat.getColor(context, R.color.chart_fill),
            ContextCompat.getColor(context, R.color.chart_fill_end),
            Shader.TileMode.CLAMP,
        )
    }

    override fun onDraw(canvas: Canvas) {
        preview?.let {
            it.setBounds(0, 0, width, height)
            it.draw(canvas)
            return
        }
        // Top padding keeps the peak point clear of the peak badge above the chart.
        val top = paddingTop + inset
        val bottom = height - inset
        for (step in 0..GRID_LINES) {
            val y = top + (bottom - top) * step / GRID_LINES
            canvas.drawLine(0f, y, width.toFloat(), y, gridPaint)
        }
        if (values.size < 2) return

        val max = values.max().coerceAtLeast(1L).toFloat()
        // Points sit in the middle of each column so they line up with the day labels below.
        val column = width.toFloat() / values.size
        val xs = values.indices.map { column * it + column / 2 }
        val ys = values.map { bottom - (bottom - top) * (it / max) }

        line.reset()
        line.moveTo(xs[0], ys[0])
        for (i in 1 until xs.size) {
            val midX = (xs[i - 1] + xs[i]) / 2
            line.cubicTo(midX, ys[i - 1], midX, ys[i], xs[i], ys[i])
        }
        area.set(line)
        area.lineTo(xs.last(), bottom)
        area.lineTo(xs.first(), bottom)
        area.close()
        canvas.drawPath(area, fillPaint)
        canvas.drawPath(line, linePaint)

        if (values.max() > 0) {
            val peak = values.indexOf(values.max())
            canvas.drawCircle(xs[peak], ys[peak], dotRadius, dotRingPaint)
            canvas.drawCircle(xs[peak], ys[peak], dotRadius - lineWidth, dotPaint)
        }
    }

    private companion object {
        const val GRID_LINES = 3
    }
}
