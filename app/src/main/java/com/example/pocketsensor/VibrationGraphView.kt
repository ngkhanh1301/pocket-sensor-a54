package com.example.pocketsensor

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.util.AttributeSet
import android.view.View

class VibrationGraphView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private val maxPoints = 80
    private val samples = ArrayDeque<Float>(maxPoints)
    private var maxScale = 5f

    private val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2f
        color = Color.parseColor("#1E293B")
    }

    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 5f
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        color = Color.parseColor("#10B981")
    }

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.argb(40, 16, 185, 129)
    }

    fun addSample(magnitude: Float) {
        if (samples.size >= maxPoints) {
            samples.removeFirst()
        }
        samples.addLast(magnitude)

        val currentMax = samples.maxOrNull() ?: 0f
        maxScale = when {
            currentMax > 12f -> 20f
            currentMax > 6f -> 12f
            currentMax > 3f -> 6f
            else -> 4f
        }
        invalidate()
    }

    fun clear() {
        samples.clear()
        maxScale = 4f
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        val pad = 16f
        val plotH = h - pad * 2f
        if (plotH <= 0f || w <= 0f) return

        // Lưới ngang
        for (i in 0..4) {
            val y = pad + (plotH / 4f) * i
            canvas.drawLine(0f, y, w, y, gridPaint)
        }

        if (samples.size < 2) return

        val stepX = w / (maxPoints - 1).toFloat()
        val startIdx = maxPoints - samples.size

        val linePath = Path()
        val fillPath = Path()

        samples.forEachIndexed { i, value ->
            val x = (startIdx + i) * stepX
            val norm = (value / maxScale).coerceIn(0f, 1f)
            val y = pad + plotH * (1f - norm)
            if (i == 0) {
                linePath.moveTo(x, y)
                fillPath.moveTo(x, pad + plotH)
                fillPath.lineTo(x, y)
            } else {
                linePath.lineTo(x, y)
                fillPath.lineTo(x, y)
            }
        }

        val lastX = (startIdx + samples.size - 1) * stepX
        fillPath.lineTo(lastX, pad + plotH)
        fillPath.close()

        val latest = samples.lastOrNull() ?: 0f
        linePaint.color = when {
            latest > 5f -> Color.parseColor("#EF4444")
            latest > 1.5f -> Color.parseColor("#F59E0B")
            else -> Color.parseColor("#10B981")
        }

        canvas.drawPath(fillPath, fillPaint)
        canvas.drawPath(linePath, linePaint)
    }
}
