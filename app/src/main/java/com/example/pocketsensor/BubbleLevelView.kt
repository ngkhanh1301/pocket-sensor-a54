package com.example.pocketsensor

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.util.AttributeSet
import android.view.View
import kotlin.math.hypot
import kotlin.math.min

class BubbleLevelView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var tiltXDeg: Float = 0f
    private var tiltYDeg: Float = 0f
    private var isBalanced: Boolean = true

    private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 4f
        color = Color.parseColor("#334155")
    }

    private val fillBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.parseColor("#0B1120")
    }

    private val crosshairPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2f
        color = Color.parseColor("#1E293B")
    }

    private val targetPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 3f
        color = Color.parseColor("#10B981")
    }

    private val bubblePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.parseColor("#10B981")
    }

    private val bubbleHighlightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.argb(90, 255, 255, 255)
    }

    fun updateAngles(xDeg: Float, yDeg: Float, balanced: Boolean) {
        tiltXDeg = xDeg
        tiltYDeg = yDeg
        isBalanced = balanced
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val cx = width / 2f
        val cy = height / 2f
        val maxRadius = min(width, height) / 2f - 24f
        if (maxRadius <= 0f) return

        // Nền tròn
        canvas.drawCircle(cx, cy, maxRadius, fillBgPaint)
        canvas.drawCircle(cx, cy, maxRadius, ringPaint)
        canvas.drawCircle(cx, cy, maxRadius * 0.65f, crosshairPaint)
        canvas.drawCircle(cx, cy, maxRadius * 0.30f, crosshairPaint)

        // Đường chữ thập
        canvas.drawLine(cx - maxRadius, cy, cx + maxRadius, cy, crosshairPaint)
        canvas.drawLine(cx, cy - maxRadius, cx, cy + maxRadius, crosshairPaint)

        val bubbleRadius = maxRadius * 0.16f
        val targetRadius = bubbleRadius + 10f
        targetPaint.color = if (isBalanced) {
            Color.parseColor("#10B981")
        } else {
            Color.parseColor("#475569")
        }
        canvas.drawCircle(cx, cy, targetRadius, targetPaint)

        // Giới hạn hiển thị +/- 30 độ trên mặt thước
        val usableRadius = maxRadius - bubbleRadius - 8f
        val normX = (tiltXDeg / 30f).coerceIn(-1f, 1f)
        val normY = (tiltYDeg / 30f).coerceIn(-1f, 1f)
        var dx = -normX * usableRadius
        var dy = normY * usableRadius

        val dist = hypot(dx, dy)
        if (dist > usableRadius) {
            dx = dx / dist * usableRadius
            dy = dy / dist * usableRadius
        }

        bubblePaint.color = if (isBalanced) {
            Color.parseColor("#10B981")
        } else {
            Color.parseColor("#06B6D4")
        }
        val bx = cx + dx
        val by = cy + dy
        canvas.drawCircle(bx, by, bubbleRadius, bubblePaint)
        canvas.drawCircle(bx - bubbleRadius * 0.28f, by - bubbleRadius * 0.28f, bubbleRadius * 0.28f, bubbleHighlightPaint)
    }
}
