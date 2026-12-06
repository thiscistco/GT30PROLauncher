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
 * Toggle neumorphic persis pratinjau:
 *  - frame raised #F0F1F5, radius penuh, shadow lurus ke bawah .45mm/.9mm blur
 *  - channel cekung #E2E3EA, inset 1.01mm, inner shadow diagonal
 *    (atas-kiri rgba(158,168,184,.7) blur 1.95mm) + inner highlight
 *    (bawah-kanan rgba(255,255,255,.95) blur 1.95mm)
 *  - knob #F8F9FB, shadow lurus ke bawah .25mm/.55mm + highlight lurus ke atas .15mm/.4mm
 *  - OFF = knob kiri, ON = knob kanan — gaya identik, hanya posisi knob.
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
    private val chanCol = Color.parseColor("#E2E3EA")
    private val knobCol = Color.parseColor("#F8F9FB")

    private val pFrameShadow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(128, 80, 86, 100)
        maskFilter = BlurMaskFilter(mm(0.9f), BlurMaskFilter.Blur.NORMAL)
    }
    private val pFrame = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = frameCol }
    private val pChan = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = chanCol }
    private val pChanTop = Paint(Paint.ANTI_ALIAS_FLAG)
    private val pChanLeft = Paint(Paint.ANTI_ALIAS_FLAG)
    private val pChanBottom = Paint(Paint.ANTI_ALIAS_FLAG)
    private val pChanRight = Paint(Paint.ANTI_ALIAS_FLAG)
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

        // ---- frame raised: shadow lurus ke bawah lalu isi ----
        canvas.drawRoundRect(
            RectF(frame.left, frame.top + mm(0.45f), frame.right, frame.bottom + mm(0.45f)),
            r, r, pFrameShadow,
        )
        canvas.drawRoundRect(frame, r, r, pFrame)

        // ---- channel cekung ----
        val ci = mm(1.01f)
        val chan = RectF(frame.left + ci, frame.top + ci, frame.right - ci, frame.bottom - ci)
        val cr = chan.height() / 2f
        canvas.drawRoundRect(chan, cr, cr, pChan)
        val band = mm(1.95f)
        pChanTop.shader = LinearGradient(
            0f, chan.top, 0f, chan.top + band,
            Color.argb(178, 158, 168, 184), Color.TRANSPARENT, Shader.TileMode.CLAMP,
        )
        pChanLeft.shader = LinearGradient(
            chan.left, 0f, chan.left + band, 0f,
            Color.argb(178, 158, 168, 184), Color.TRANSPARENT, Shader.TileMode.CLAMP,
        )
        pChanBottom.shader = LinearGradient(
            0f, chan.bottom - band, 0f, chan.bottom,
            Color.TRANSPARENT, Color.argb(242, 255, 255, 255), Shader.TileMode.CLAMP,
        )
        pChanRight.shader = LinearGradient(
            chan.right - band, 0f, chan.right, 0f,
            Color.TRANSPARENT, Color.argb(242, 255, 255, 255), Shader.TileMode.CLAMP,
        )
        clip.reset()
        clip.addRoundRect(chan, cr, cr, Path.Direction.CW)
        canvas.save()
        canvas.clipPath(clip)
        canvas.drawRect(chan.left, chan.top, chan.right, chan.top + band, pChanTop)
        canvas.drawRect(chan.left, chan.top, chan.left + band, chan.bottom, pChanLeft)
        canvas.drawRect(chan.left, chan.bottom - band, chan.right, chan.bottom, pChanBottom)
        canvas.drawRect(chan.right - band, chan.top, chan.right, chan.bottom, pChanRight)
        canvas.restore()

        // ---- knob raised ----
        val knobR = mm(2.85f)
        val knobY = frame.top + mm(0.9f) + knobR
        val cx0 = frame.left + mm(0.98f) + knobR
        val cx1 = cx0 + mm(5.08f)
        val cx = cx0 + (cx1 - cx0) * knobProg
        // shadow lurus ke bawah + highlight lurus ke atas
        canvas.drawCircle(cx, knobY + mm(0.25f), knobR, pKnobDown)
        canvas.drawCircle(cx, knobY - mm(0.15f), knobR, pKnobUp)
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
