package com.gt30pro.launcher

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.util.AttributeSet
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View

/**
 * Slider vertikal minimalis (Smart Edge): groove CEKUNG (inset neumorphic) —
 * crescent bayangan di tepi atas + highlight di tepi bawah, badan #DCDCE1;
 * fill gradient dari bawah; knob putih ber-ring tipis.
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
    private val trackHalf = 4.6f * dp
    private val fillHalf = 2.5f * dp
    private val knobR = 8.2f * dp
    private val inset = knobR + 2f * dp

    private val pGrooveBottom = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE // highlight tepi bawah groove → kesan cekung
    }
    private val pGrooveTop = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#B9BAC1") // bayangan tepi atas groove → kesan cekung
    }
    private val pGroove = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#DCDCE1") }
    private val pFill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val pKnobShadow = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(95, 43, 47, 54) }
    private val pKnob = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
    private val pKnobRing = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#E3E4EA")
        style = Paint.Style.STROKE
        strokeWidth = 1.1f * dp
    }

    private var lastHapticTick = -1

    private fun trackTop() = inset
    private fun trackBottom() = height - inset

    private fun yFor(value: Int): Float {
        val t = value.toFloat() / max
        return trackBottom() - t * (trackBottom() - trackTop())
    }

    private fun lighten(color: Int, amount: Float): Int {
        val a = Color.alpha(color)
        val r = (Color.red(color) + (255 - Color.red(color)) * amount).toInt().coerceIn(0, 255)
        val g = (Color.green(color) + (255 - Color.green(color)) * amount).toInt().coerceIn(0, 255)
        val b = (Color.blue(color) + (255 - Color.blue(color)) * amount).toInt().coerceIn(0, 255)
        return Color.argb(a, r, g, b)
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
                val tick = v * 10 / max
                if (tick != lastHapticTick) {
                    lastHapticTick = tick
                    performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                }
            }
        }
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val w = (40 * dp).toInt()
        setMeasuredDimension(
            resolveSize(w, widthMeasureSpec),
            resolveSize((150 * dp).toInt(), heightMeasureSpec),
        )
    }

    override fun onDraw(canvas: Canvas) {
        val cx = width / 2f
        val top = trackTop()
        val bottom = trackBottom()
        val knobY = yFor(progress)
        val r = trackHalf
        val shift = 1.25f * dp

        // 1) crescent tepi bawah (highlight putih) & tepi atas (bayangan) DIGAMBAR DI BAWAH groove
        canvas.drawRoundRect(RectF(cx - r, top + shift, cx + r, bottom + shift), r, r, pGrooveBottom)
        canvas.drawRoundRect(RectF(cx - r, top - shift, cx + r, bottom - shift), r, r, pGrooveTop)
        // 2) badan groove menutupi bagian tengah → tersisa crescent top/bottom: kesan CEKUNG
        canvas.drawRoundRect(RectF(cx - r, top, cx + r, bottom), r, r, pGroove)
        // 3) fill dari bawah (gradient vertikal: terang di atas → pekat di bawah)
        if (knobY < bottom - 0.5f) {
            pFill.shader = LinearGradient(
                0f, knobY, 0f, bottom,
                lighten(fillColor, 0.40f), fillColor,
                Shader.TileMode.CLAMP,
            )
            canvas.drawRoundRect(
                RectF(cx - fillHalf, knobY, cx + fillHalf, bottom),
                fillHalf, fillHalf, pFill,
            )
        }
        // 4) knob putih ber-bayangan lembut + ring tipis
        canvas.drawCircle(cx, knobY + 1.8f * dp, knobR, pKnobShadow)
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
