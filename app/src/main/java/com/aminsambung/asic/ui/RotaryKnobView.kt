package com.aminsambung.asic.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import kotlin.math.*

class RotaryKnobView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : View(context, attrs) {

    var value: Float = 0.2f
        set(v) {
            field = v.coerceIn(0f, 1f)
            invalidate()
        }
    var onValueChange: ((Float) -> Unit)? = null

    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#22124D") }
    private val tickPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#555566"); strokeWidth = 4f }
    private val tickActivePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FFA000"); strokeWidth = 5f }
    private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val cx = width / 2f; val cy = height / 2f
        val r = min(cx, cy) * 0.72f
        val tickOuter = min(cx, cy) * 0.94f; val tickInner = min(cx, cy) * 0.80f
        val totalTicks = 28; val startAngle = 135f; val sweep = 270f
        for (i in 0..totalTicks) {
            val frac = i.toFloat() / totalTicks
            val rad = Math.toRadians((startAngle + frac * sweep).toDouble())
            val p = if (frac <= value) tickActivePaint else tickPaint
            canvas.drawLine(
                (cx + tickInner * cos(rad)).toFloat(), (cy + tickInner * sin(rad)).toFloat(),
                (cx + tickOuter * cos(rad)).toFloat(), (cy + tickOuter * sin(rad)).toFloat(), p
            )
        }
        canvas.drawCircle(cx, cy, r, bgPaint)
        val dotRad = Math.toRadians((startAngle + value * sweep).toDouble())
        val dotR = r * 0.7f
        canvas.drawCircle((cx + dotR * cos(dotRad)).toFloat(), (cy + dotR * sin(dotRad)).toFloat(), 10f, dotPaint)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.action == MotionEvent.ACTION_MOVE || event.action == MotionEvent.ACTION_DOWN) {
            val dx = event.x - width / 2f; val dy = event.y - height / 2f
            var deg = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat()
            if (deg < 0) deg += 360f
            val norm = ((deg - 135f + 360f) % 360f) / 270f
            if (norm in 0f..1.1f) {
                value = norm.coerceIn(0f, 1f)
                onValueChange?.invoke(value)
            }
            return true
        }
        return super.onTouchEvent(event)
    }
}
