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
 * Toggle switch ala kit neumorphism — state OFF (juga gaya saat ON):
 * track flat #D9DAE0 (trough cekung halus, inset gelap di kiri-atas +
 * inset terang di kanan-bawah) dan knob putih raised #F8F9FB.
 * OFF = knob kiri, ON = knob kanan — gaya identik, hanya posisi knob.
 *
 * Tinggi frame visual 47.25 dp = 7.5 mm (bayangan knob sedikit menjorok
 * keluar, dilebihkan di bounds view).
 */
class ToggleView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null, defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var isOn = false
    private var knobProg = 0f // 0 = OFF (kiri), 1 = ON (kanan)

    private val trackCol = Color.parseColor("#D9DAE0")
    private val knobCol = Color.parseColor("#F8F9FB")

    private val pTrack = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = trackCol }
    private val pInTop = Paint(Paint.ANTI_ALIAS_FLAG)
    private val pInLeft = Paint(Paint.ANTI_ALIAS_FLAG)
    private val pInBottom = Paint(Paint.ANTI_ALIAS_FLAG)
    private val pInRight = Paint(Paint.ANTI_ALIAS_FLAG)
    private val pKnobDown = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(140, 80, 86, 100)
        maskFilter = BlurMaskFilter(mm(0.6f), BlurMaskFilter.Blur.NORMAL)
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

    private fun padDp() = mm(1f)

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

        // ---- track: flat trough ----
        canvas.drawRoundRect(frame, r, r, pTrack)
        val band = mm(1.6f)
        pInTop.shader = LinearGradient(
            0f, frame.top, 0f, frame.top + band,
            Color.argb(128, 150, 158, 175), Color.TRANSPARENT, Shader.TileMode.CLAMP,
        )
        pInLeft.shader = LinearGradient(
            frame.left, 0f, frame.left + band, 0f,
            Color.argb(128, 150, 158, 175), Color.TRANSPARENT, Shader.TileMode.CLAMP,
        )
        pInBottom.shader = LinearGradient(
            0f, frame.bottom - band, 0f, frame.bottom,
            Color.TRANSPARENT, Color.argb(235, 255, 255, 255), Shader.TileMode.CLAMP,
        )
        pInRight.shader = LinearGradient(
            frame.right - band, 0f, frame.right, 0f,
            Color.TRANSPARENT, Color.argb(235, 255, 255, 255), Shader.TileMode.CLAMP,
        )
        clip.reset()
        clip.addRoundRect(frame, r, r, Path.Direction.CW)
        canvas.save()
        canvas.clipPath(clip)
        canvas.drawRect(frame.left, frame.top, frame.right, frame.top + band, pInTop)
        canvas.drawRect(frame.left, frame.top, frame.left + band, frame.bottom, pInLeft)
        canvas.drawRect(frame.left, frame.bottom - band, frame.right, frame.bottom, pInBottom)
        canvas.drawRect(frame.right - band, frame.top, frame.right, frame.bottom, pInRight)
        canvas.restore()

        // ---- knob putih raised (diagonal, cahaya dari kiri-atas) ----
        val knobR = mm(3.15f)
        val clearance = mm(0.5f)
        val knobY = frame.top + fh / 2f
        val cx0 = frame.left + clearance + knobR
        val travel = fw - 2 * clearance - 2 * knobR
        val cx = cx0 + travel * knobProg
        canvas.drawCircle(cx + mm(0.3f), knobY + mm(0.3f), knobR, pKnobDown)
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
