package com.gt30pro.launcher

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.accessibility.AccessibilityEvent
import android.view.View
import android.view.animation.DecelerateInterpolator

/**
 * Toggle neumorphic ala kit referensi: track raised sewarna latar (OFF,
 * knob kiri) / terisi biru periwinkle (ON, knob kanan).
 * Bayangan digambar manual agar deterministik di semua API.
 */
class ToggleView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null, defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var isOn = false
    private var knobProg = 0f // 0 = OFF (kiri), 1 = ON (kanan)

    private val trackOff = Color.parseColor("#EBECF0")
    private val trackOn = Color.parseColor("#93B9F8")
    private val knobCol = Color.parseColor("#F8F9FB")
    private val shadowCol = Color.argb(150, 96, 102, 118)
    private val hiCol = Color.argb(235, 255, 255, 255)
    private val insetDark = Color.argb(110, 46, 66, 120)

    private val pShadow = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = shadowCol }
    private val pHi = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = hiCol }
    private val pInset = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = insetDark }
    private val pTrack = Paint(Paint.ANTI_ALIAS_FLAG)
    private val pKnobShadow = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = shadowCol }
    private val pKnob = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = knobCol }

    init {
        contentDescription = "Alihkan mode"
        isClickable = true
    }

    private fun dp(v: Float): Float = v * resources.displayMetrics.density

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val h = MeasureSpec.getSize(heightMeasureSpec).takeIf { it > 0 } ?: dp(63f).toInt()
        val w = MeasureSpec.getSize(widthMeasureSpec).takeIf { it > 0 } ?: dp(108f).toInt()
        setMeasuredDimension(w, h)
    }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        val r = h / 2f
        val inset = dp(1.2f)
        // OFF raised: bayangan bawah + highlight atas di belakang track
        if (knobProg < 1f) {
            canvas.drawRoundRect(RectF(inset, inset + dp(1.6f) * (1f - knobProg), w - inset, h - inset + dp(1.6f) * (1f - knobProg)), r, r, pShadow)
            canvas.drawRoundRect(RectF(inset, inset - dp(1.6f) * (1f - knobProg), w - inset, h - inset - dp(1.6f) * (1f - knobProg)), r, r, pHi)
        }
        // track dasar (OFF) lalu isi biru dengan alpha = knobProg
        pTrack.color = trackOff
        canvas.drawRoundRect(RectF(inset, inset, w - inset, h - inset), r, r, pTrack)
        if (knobProg > 0f) {
            pTrack.color = Color.argb(
                (255 * knobProg).toInt().coerceIn(0, 255),
                Color.red(trackOn), Color.green(trackOn), Color.blue(trackOn)
            )
            canvas.drawRoundRect(RectF(inset, inset, w - inset, h - inset), r, r, pTrack)
            // inner shadow atas saat ON
            pInset.alpha = (110 * knobProg).toInt().coerceIn(0, 255)
            canvas.drawRoundRect(RectF(inset, inset, w - inset, inset + dp(2.4f)), r, r, pInset)
            pInset.alpha = 110
        }
        // knob
        val knobR = r - dp(2.6f)
        val cx0 = r + dp(0.4f)
        val cx1 = w - r - dp(0.4f)
        val cx = cx0 + (cx1 - cx0) * knobProg
        val cy = h / 2f
        canvas.drawCircle(cx, cy + dp(1.5f), knobR, pKnobShadow)
        canvas.drawCircle(cx, cy, knobR, pKnob)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean = when (event.action) {
        MotionEvent.ACTION_DOWN -> true
        MotionEvent.ACTION_UP -> {
            toggle()
            performClick()
            true
        }
        else -> super.onTouchEvent(event)
    }

    fun toggle() {
        isOn = !isOn
        val target = if (isOn) 1f else 0f
        ValueAnimator.ofFloat(knobProg, target).apply {
            duration = 180
            interpolator = DecelerateInterpolator(1.6f)
            addUpdateListener { anim ->
                knobProg = anim.animatedValue as Float
                invalidate()
            }
            start()
        }
        sendAccessibilityEvent(AccessibilityEvent.TYPE_VIEW_CLICKED)
    }

    override fun performClick(): Boolean {
        super.performClick()
        return true
    }
}
