package com.example.pocketsensor

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.util.AttributeSet
import android.view.View
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

class CompassView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var azimuthDeg: Float = 0f

    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.parseColor("#0B1120")
    }

    private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 5f
        color = Color.parseColor("#334155")
    }

    private val tickPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 3f
        color = Color.parseColor("#64748B")
    }

    private val majorTickPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 5f
        color = Color.parseColor("#E2E8F0")
    }

    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#F8FAFC")
        textSize = 42f
        textAlign = Paint.Align.CENTER
        isFakeBoldText = true
    }

    private val northPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.parseColor("#EF4444")
    }

    private val southPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.parseColor("#94A3B8")
    }

    private val centerDotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.parseColor("#F8FAFC")
    }

    private val markerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.parseColor("#10B981")
    }

    fun updateAzimuth(degrees: Float) {
        azimuthDeg = degrees
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val cx = width / 2f
        val cy = height / 2f
        val radius = min(width, height) / 2f - 28f
        if (radius <= 0f) return

        // Mũi tên đánh dấu đỉnh điện thoại
        val markerPath = Path().apply {
            moveTo(cx, cy - radius - 22f)
            lineTo(cx - 12f, cy - radius - 2f)
            lineTo(cx + 12f, cy - radius - 2f)
            close()
        }
        canvas.drawPath(markerPath, markerPaint)

        // Vòng la bàn nền
        canvas.drawCircle(cx, cy, radius, bgPaint)
        canvas.drawCircle(cx, cy, radius, ringPaint)

        // Xoay đĩa la bàn ngược góc azimuth để chữ B (Bắc) luôn chỉ hướng Bắc thực
        canvas.save()
        canvas.rotate(-azimuthDeg, cx, cy)

        for (angle in 0 until 360 step 15) {
            val rad = Math.toRadians((angle - 90).toDouble())
            val isMajor = angle % 90 == 0
            val innerR = if (isMajor) radius - 26f else radius - 14f
            val x1 = cx + (cos(rad) * innerR).toFloat()
            val y1 = cy + (sin(rad) * innerR).toFloat()
            val x2 = cx + (cos(rad) * (radius - 4f)).toFloat()
            val y2 = cy + (sin(rad) * (radius - 4f)).toFloat()
            canvas.drawLine(x1, y1, x2, y2, if (isMajor) majorTickPaint else tickPaint)
        }

        val labelR = radius - 64f
        textPaint.textSize = (radius * 0.17f).coerceIn(28f, 48f)
        val fontOffset = -(textPaint.descent() + textPaint.ascent()) / 2f

        textPaint.color = Color.parseColor("#EF4444")
        canvas.drawText("B", cx, cy - labelR + fontOffset, textPaint)
        textPaint.color = Color.parseColor("#F8FAFC")
        canvas.drawText("Đ", cx + labelR, cy + fontOffset, textPaint)
        canvas.drawText("N", cx, cy + labelR + fontOffset, textPaint)
        canvas.drawText("T", cx - labelR, cy + fontOffset, textPaint)

        // Kim chỉ Bắc (đỏ) và Nam (xám)
        val needleLen = radius * 0.48f
        val needleHalfW = radius * 0.06f
        val northPath = Path().apply {
            moveTo(cx, cy - needleLen)
            lineTo(cx - needleHalfW, cy)
            lineTo(cx + needleHalfW, cy)
            close()
        }
        val southPath = Path().apply {
            moveTo(cx, cy + needleLen)
            lineTo(cx - needleHalfW, cy)
            lineTo(cx + needleHalfW, cy)
            close()
        }
        canvas.drawPath(northPath, northPaint)
        canvas.drawPath(southPath, southPaint)
        canvas.drawCircle(cx, cy, 10f, centerDotPaint)

        canvas.restore()
    }
}
