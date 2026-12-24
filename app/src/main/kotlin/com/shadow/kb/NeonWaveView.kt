package com.shadow.kb

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.util.AttributeSet
import android.view.View
import android.view.animation.LinearInterpolator
import kotlin.math.sin

class NeonWaveView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    private var phase = 0f
    private var primaryColor = Color.parseColor("#FF007F")
    private var secondaryColor = Color.parseColor("#A020F0")

    private val wavePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 5f
    }

    private val path = Path()

    private val animator = ValueAnimator.ofFloat(0f, (Math.PI * 2).toFloat()).apply {
        duration = 3200L
        repeatCount = ValueAnimator.INFINITE
        interpolator = LinearInterpolator()
        addUpdateListener {
            phase = it.animatedValue as Float
            invalidate()
        }
    }

    fun setWaveColors(primaryHex: String, secondaryHex: String) {
        primaryColor = runCatching { Color.parseColor(primaryHex) }.getOrDefault(Color.parseColor("#FF007F"))
        secondaryColor = runCatching { Color.parseColor(secondaryHex) }.getOrDefault(Color.parseColor("#A020F0"))
        invalidate()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (!animator.isRunning) animator.start()
    }

    override fun onDetachedFromWindow() {
        animator.cancel()
        super.onDetachedFromWindow()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        drawWave(canvas, w, h, h * 0.35f, 18f, 0.022f, phase, primaryColor)
        drawWave(canvas, w, h, h * 0.72f, 24f, 0.016f, phase * 1.3f, secondaryColor)
    }

    private fun drawWave(
        canvas: Canvas,
        w: Float,
        h: Float,
        baseY: Float,
        amp: Float,
        freq: Float,
        shift: Float,
        color: Int
    ) {
        path.reset()
        wavePaint.color = color
        var x = 0f
        while (x <= w) {
            val y = baseY + amp * sin((x * freq) + shift).toFloat()
            if (x == 0f) path.moveTo(x, y) else path.lineTo(x, y)
            x += 16f
        }
        canvas.drawPath(path, wavePaint)
        wavePaint.alpha = 70
        path.lineTo(w, h)
        path.lineTo(0f, h)
        path.close()
        wavePaint.alpha = 255
    }
}
