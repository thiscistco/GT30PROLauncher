package com.gt30pro.launcher

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.accessibility.AccessibilityEvent
import android.view.View
import android.view.animation.DecelerateInterpolator

/**
 * Toggle switch BINGKAI ala kit neumorphism (baris 3): bingkai tipis raised
 * #F0F1F5 dengan rim terang di kiri-atas + rim gelap di kanan-bawah; interior
 * flat #EBECF0 (sama dengan latar) dengan bevel halus di sisi dalam bingkai.
 * Knob CEMBUNG (baris 1) #F8F9FB. OFF = knob kiri, ON = knob kanan —
 * gaya identik, hanya posisi knob.
 *
 * Bounds view lebih besar dari frame visual (padding internal) sehingga
 * semua bayangan tergambar penuh (tidak terpotong). Frame visual tetap
 * 81 x 47.25 dp.
 */
class ToggleView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null, defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var isOn = false
    private var knobProg = 0f // 0 = OFF (kiri), 1 = ON (kanan)

    private val frameCol = Color.parseColor("#F0F1F5")
    private val innerCol = Color.parseColor("#EBECF0")
    private val knobCol = Color.parseColor("#F8F9FB")

    // --- bingkai raised (baris 3): rim terang kiri-atas, rim gelap kanan-bawah
    private val pFrameShadow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(128, 80, 86, 100)
        maskFilter = BlurMaskFilter(mm(0.9f), BlurMaskFilter.Blur.NORMAL)
    }
    private val pFrameHi = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(235, 255, 255, 255)
        maskFilter = BlurMaskFilter(mm(0.5f), BlurMaskFilter.Blur.NORMAL)
    }
    private val pFrame = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = frameCol }
    // --- interior flat + bevel sisi dalam bingkai
    private val pInner = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = innerCol }
    private val pInTop = Paint(Paint.ANTI_ALIAS_FLAG)
    private val pInLeft = Paint(Paint.ANTI_ALIAS_FLAG)
    private val pInBottom = Paint(Paint.ANTI_ALIAS_FLAG)
    private val pInRight = Paint(Paint.ANTI_ALIAS_FLAG)
    // --- knob cembung (baris 1)
    private val pKnobDown = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(140, 96, 102, 118)
        maskFilter = BlurMaskFilter(mm(0.55f), BlurMaskFilter.Blur.NORMAL)
    }
    private val pKnobUp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(230, 255, 255, 255)
        maskFilter = BlurMaskFilter(mm(0.4f), BlurMaskFilter.Blur.NORMAL)
    }
    private val pKnob = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = knobCol }
    private val clip = Path()

    init {
        setLayerType(LAYER_TYPE_SOFTWARE, null)
        contentDescription = "Alihkan mode"
        isClickable = true
        isFocusable = true
        background = null
        foreground = null
        stateListAnimator = null
    }

    private fun dp(v: Float): Float = v * resources.displayMetrics.density
    private fun mm(v: Float): Float = dp(v * 6.3f)

    private fun padDp() = mm(2f)

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val p = padDp()
        setMeasuredDimension((dp(81f) + 2 * p).toInt(), (dp(47.25f) + 2 * p).toInt())
    }

    override fun onDraw(canvas: Canvas) {
        val p = padDp()
        val fw = width.toFloat() - 2 * p
        val fh = height.toFloat() - 2 * p
        val frame = RectF(p, p, p + fw, p + fh)
        val r = fh / 2f

        // ---- bingkai raised: rim terang kiri-atas + rim gelap kanan-bawah ----
        canvas.drawRoundRect(
            RectF(frame.left + mm(0.45f), frame.top + mm(0.45f), frame.right + mm(0.45f), frame.bottom + mm(0.45f)),
            r, r, pFrameShadow,
        )
        canvas.drawRoundRect(
            RectF(frame.left - mm(0.2f), frame.top - mm(0.2f), frame.right - mm(0.2f), frame.bottom - mm(0.2f)),
            r, r, pFrameHi,
        )
        canvas.drawRoundRect(frame, r, r, pFrame)

        // ---- interior flat + bevel sisi dalam bingkai ----
        val ring = mm(1.2f)
        val inner = RectF(frame.left + ring, frame.top + ring, frame.right - ring, frame.bottom - ring)
        val ir = inner.height() / 2f
        canvas.drawRoundRect(inner, ir, ir, pInner)
        val band = mm(1.5f)
        pInTop.shader = LinearGradient(
            0f, inner.top, 0f, inner.top + band,
            Color.argb(178, 150, 158, 175), Color.TRANSPARENT, Shader.TileMode.CLAMP,
        )
        pInLeft.shader = LinearGradient(
            inner.left, 0f, inner.left + band, 0f,
            Color.argb(178, 150, 158, 175), Color.TRANSPARENT, Shader.TileMode.CLAMP,
        )
        pInBottom.shader = LinearGradient(
            0f, inner.bottom - band, 0f, inner.bottom,
            Color.TRANSPARENT, Color.argb(242, 255, 255, 255), Shader.TileMode.CLAMP,
        )
        pInRight.shader = LinearGradient(
            inner.right - band, 0f, inner.right, 0f,
            Color.TRANSPARENT, Color.argb(242, 255, 255, 255), Shader.TileMode.CLAMP,
        )
        clip.reset()
        clip.addRoundRect(inner, ir, ir, Path.Direction.CW)
        canvas.save()
        canvas.clipPath(clip)
        canvas.drawRect(inner.left, inner.top, inner.right, inner.top + band, pInTop)
        canvas.drawRect(inner.left, inner.top, inner.left + band, inner.bottom, pInLeft)
        canvas.drawRect(inner.left, inner.bottom - band, inner.right, inner.bottom, pInBottom)
        canvas.drawRect(inner.right - band, inner.top, inner.right, inner.bottom, pInRight)
        canvas.restore()

        // ---- knob cembung: diagonal, cahaya dari kiri-atas ----
        val knobR = mm(2.4f)
        val clearance = mm(0.3f)
        val knobY = frame.top + fh / 2f
        val cx0 = frame.left + ring + clearance + knobR
        val travel = fw - 2 * ring - 2 * clearance - 2 * knobR
        val cx = cx0 + travel * knobProg
        canvas.drawCircle(cx + mm(0.25f), knobY + mm(0.25f), knobR, pKnobDown)
        canvas.drawCircle(cx - mm(0.15f), knobY - mm(0.15f), knobR, pKnobUp)
        canvas.drawCircle(cx, knobY, knobR, pKnob)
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
