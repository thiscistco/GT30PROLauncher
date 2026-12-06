package com.gt30pro.launcher

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.BlurMaskFilter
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
 * Toggle neumorphic ala kit referensi: frame raised + channel cekung
 * (pola sama dengan searchbar). OFF = knob kiri, ON = knob kanan —
 * gaya identik, hanya posisi knob yang berubah.
 */
class ToggleView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null, defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var isOn = false
    private var knobProg = 0f // 0 = OFF (kiri), 1 = ON (kanan)

    private val frameCol = Color.parseColor("#F0F1F5")
    private val chanCol = Color.parseColor("#E2E3EA")
    private val knobCol = Color.parseColor("#F8F9FB")
    private val shadowCol = Color.argb(150, 96, 102, 118)
    private val hiCol = Color.argb(235, 255, 255, 255)
    private val chanShadow = Color.argb(110, 158, 168, 184)

    private val pShadow = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = shadowCol }
    private val pHi = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = hiCol }
    private val pChanShadow = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = chanShadow }
    private val pChanHi = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(235, 255, 255, 255) }
    private val pFrame = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = frameCol }
    private val pChan = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = chanCol }
    private val pKnobShadow = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(140, 96, 102, 118) }
    private val pKnob = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = knobCol }

    init {
        setLayerType(LAYER_TYPE_SOFTWARE, null)
        contentDescription = "Alihkan mode"
        isClickable = true
        isFocusable = true
        background = null
        foreground = null
        stateListAnimator = null
    }

    private var blurred = false

    private fun dp(v: Float): Float = v * resources.displayMetrics.density

    private fun ensureBlur() {
        if (blurred) return
        blurred = true
        val r = dp(2.3f)
        pShadow.maskFilter = BlurMaskFilter(r, BlurMaskFilter.Blur.NORMAL)
        pHi.maskFilter = BlurMaskFilter(r, BlurMaskFilter.Blur.NORMAL)
        pKnobShadow.maskFilter = BlurMaskFilter(dp(1.4f), BlurMaskFilter.Blur.NORMAL)
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val h = MeasureSpec.getSize(heightMeasureSpec).takeIf { it > 0 } ?: dp(47.25f).toInt()
        val w = MeasureSpec.getSize(widthMeasureSpec).takeIf { it > 0 } ?: dp(81f).toInt()
        setMeasuredDimension(w, h)
    }

    override fun onDraw(canvas: Canvas) {
        ensureBlur()
        val w = width.toFloat()
        val h = height.toFloat()
        val r = h / 2f
        // ---- frame raised ----
        canvas.drawRoundRect(RectF(0f, dp(1.4f), w, h - dp(0.1f) + dp(1.4f)), r, r, pShadow)
        canvas.drawRoundRect(RectF(0f, -dp(1.4f), w, h + dp(0.1f) - dp(1.4f)), r, r, pHi)
        canvas.drawRoundRect(RectF(0f, 0f, w, h), r, r, pFrame)
        // ---- channel cekung ----
        val cIn = dp(8.5f)
        val chan = RectF(cIn, cIn, w - cIn, h - cIn)
        val cr = (h - 2 * cIn) / 2f
        canvas.drawRoundRect(chan, cr, cr, pChan)
        // inner shadow atas + inner highlight bawah (tipis)
        canvas.save()
        canvas.clipRect(chan)
        canvas.drawRoundRect(RectF(cIn, cIn, w - cIn, cIn + dp(1.3f)), cr, cr, pChanShadow)
        canvas.drawRoundRect(RectF(cIn, h - cIn - dp(1.2f), w - cIn, h - cIn), cr, cr, pChanHi)
        canvas.restore()
        // ---- knob raised ----
        val knobR = (h - 2 * cIn) / 2f - dp(0.5f)
        val cx0 = cIn + knobR + dp(1.2f)
        val cx1 = w - cIn - knobR - dp(1.2f)
        val cx = cx0 + (cx1 - cx0) * knobProg
        val cy = h / 2f
        canvas.drawCircle(cx, cy + dp(1.6f), knobR, pKnobShadow)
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
