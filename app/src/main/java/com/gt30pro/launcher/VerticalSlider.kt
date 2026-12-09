package com.gt30pro.launcher

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.util.AttributeSet
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View

/**
 * Slider vertikal minimalis (Smart Edge): track tipis #DFE0E6, fill dari bawah
 * (warna per instans), knob putih ber-bayangan lembut. Interaksi sentuh penuh;
 * perubahan nilai via [onProgressChanged].
 */
class VerticalSlider @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null, defStyleAttr: Int = 0,
) : View(context, attrs, defStyleAttr) {

    var max: Int = 100
        set(value) {
            field = value.coerceAtLeast(1)
            invalidate()
        }
    var progress: Int = 0
        set(value) {
            if (field != value.coerceIn(0, max)) {
                field = value.coerceIn(0, max)
                invalidate()
            }
        }
    var fillColor: Int = Color.parseColor("#F97316")
        set(value) {
            field = value
            invalidate()
        }
    var onProgressChanged: ((Int) -> Unit)? = null

    private val dp = resources.displayMetrics.density
    private val trackHalf = 2.6f * dp
    private val knobR = 8.6f * dp
    private val inset = knobR + 1.5f * dp

    private val pShadow = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(90, 43, 47, 54) }
    private val pTrack = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#DFE0E6")
        strokeWidth = trackHalf * 2f
        strokeCap = Paint.Cap.ROUND
    }
    private val pFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        strokeWidth = trackHalf * 2f
        strokeCap = Paint.Cap.ROUND
    }
    private val pKnob = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
    private val pKnobRing = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#E3E4EA")
        style = Paint.Style.STROKE
        strokeWidth = 1.1f * dp
    }

    private var lastHapticTick = -1

    init {
        isClickable = true
        isFocusable = true
        contentDescription = "Slider"
    }

    private fun trackTop() = inset
    private fun trackBottom() = height - inset

    private fun yFor(value: Int): Float {
        val t = value.toFloat() / max
        return trackBottom() - t * (trackBottom() - trackTop())
    }

    private fun setFromY(y: Float, fromUser: Boolean) {
        val top = trackTop()
        val bottom = trackBottom()
        val t = ((bottom - y) / (bottom - top)).coerceIn(0f, 1f)
        val v = Math.round(t * max)
        if (v != progress) {
            progress = v
            if (fromUser) {
                onProgressChanged?.invoke(v)
                // tick halus saat melintasi batas tiap 10%
                val tick = v * 10 / max
                if (tick != lastHapticTick) {
                    lastHapticTick = tick
                    performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                }
            }
        }
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val w = (44 * dp).toInt()
        setMeasuredDimension(
            resolveSize(w, widthMeasureSpec),
            resolveSize((132 * dp).toInt(), heightMeasureSpec),
        )
    }

    override fun onDraw(canvas: Canvas) {
        pFill.color = fillColor
        val cx = width / 2f
        val top = trackTop()
        val bottom = trackBottom()
        val knobY = yFor(progress)

        // track
        canvas.drawLine(cx, top, cx, bottom, pTrack)
        // fill dari bawah
        if (knobY < bottom) canvas.drawLine(cx, bottom, cx, knobY, pFill)
        // bayangan knob lembut
        canvas.drawCircle(cx, knobY + 1.6f * dp, knobR, pShadow)
        // knob
        canvas.drawCircle(cx, knobY, knobR, pKnob)
        canvas.drawCircle(cx, knobY, knobR - 0.5f * dp, pKnobRing)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                if (event.actionMasked == MotionEvent.ACTION_DOWN) lastHapticTick = progress * 10 / max
                setFromY(event.y, fromUser = true)
                return true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> return true
        }
        return super.onTouchEvent(event)
    }
}
