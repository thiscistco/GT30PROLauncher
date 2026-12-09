package com.gt30pro.launcher

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.os.SystemClock
import android.util.AttributeSet
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View

/**
 * Panel Smart Edge berbentuk pil seukuran tombol volume fisik (dibagi 2 bagian):
 * - Bagian ATAS (volume): gesek atas/bawah = media volume +/-, ketuk = bisu media,
 *   tahan = buka panel volume lengkap.
 * - Bagian BAWAH (kecerahan): gesek atas/bawah = kecerahan layar +/-, ketuk = kecerahan otomatis.
 * Glyph = flat monochrome seperti glyph ikon Jam (#8B94B4); oranye kit saat sedang digesek.
 */
class EdgeRockerView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null, defStyleAttr: Int = 0,
) : View(context, attrs, defStyleAttr) {

    enum class Zone { VOLUME, BRIGHTNESS }

    var onStep: ((Zone, Int) -> Unit)? = null
    var onAdjustEnd: ((Zone) -> Unit)? = null
    var onTap: ((Zone) -> Unit)? = null
    var onHold: (() -> Unit)? = null

    private val dp = resources.displayMetrics.density
    private val slop = 8f * dp
    private val stepPx = 15f * dp
    private val holdMs = 500L
    private val tapMs = 250L

    private val pBody = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#BFF7F8FB") }
    private val pStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#66E7E8EC")
        style = Paint.Style.STROKE
        strokeWidth = 1.1f * dp
    }
    private val pDivider = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#D9DAE0")
        strokeWidth = 1f * dp
    }

    @Suppress("DEPRECATION")
    private val glyphVolume = resources.getDrawable(R.drawable.ic_volume, context.theme)?.mutate()?.apply {
        setTint(Color.parseColor("#8B94B4"))
    }
    @Suppress("DEPRECATION")
    private val glyphBrightness = resources.getDrawable(R.drawable.ic_brightness, context.theme)?.mutate()?.apply {
        setTint(Color.parseColor("#8B94B4"))
    }
    private val scrubColor = Color.parseColor("#F97316")
    private val idleColor = Color.parseColor("#8B94B4")

    private var downX = 0f
    private var downY = 0f
    private var lastY = 0f
    private var downTime = 0L
    private var zone: Zone? = null
    private var acc = 0f
    private var steps = 0
    private var holdFired = false
    private var volScale = 1f
    private var brightScale = 1f
    private var pulseZone: Zone? = null

    private val mainHandler = android.os.Handler(android.os.Looper.getMainLooper())
    private val holdRunnable = Runnable {
        if (steps == 0 && zone != null) {
            holdFired = true
            performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
            onHold?.invoke()
        }
    }
    private val pulseAnimator = android.animation.ValueAnimator.ofFloat(1f, 1.28f, 1f).apply {
        duration = 260L
        interpolator = android.view.animation.AccelerateDecelerateInterpolator()
        addUpdateListener { anim ->
            val v = anim.animatedValue as Float
            if (pulseZone == Zone.VOLUME) volScale = v else brightScale = v
            invalidate()
        }
    }

    init {
        contentDescription = "Panel volume dan kecerahan — gesek atas bawah"
        isLongClickable = false
        isClickable = true
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        setMeasuredDimension((30 * dp).toInt(), (108 * dp).toInt())
    }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        val r = w / 2f
        // kartu pil (tombol volume fisik)
        canvas.drawRoundRect(RectF(0.6f * dp, 0.6f * dp, w - 0.6f * dp, h - 0.6f * dp), r, r, pBody)
        canvas.drawRoundRect(RectF(1.1f * dp, 1.1f * dp, w - 1.1f * dp, h - 1.1f * dp), r - 0.5f * dp, r - 0.5f * dp, pStroke)
        // divider dua bagian
        canvas.drawLine(6f * dp, h / 2f, w - 6f * dp, h / 2f, pDivider)
        // glyph dua zona
        drawGlyph(canvas, glyphVolume, Zone.VOLUME, h * 0.25f, volScale)
        drawGlyph(canvas, glyphBrightness, Zone.BRIGHTNESS, h * 0.75f, brightScale)
    }

    private fun drawGlyph(canvas: Canvas, glyph: android.graphics.drawable.Drawable?, zone: Zone, centerY: Float, scale: Float) {
        if (glyph == null) return
        glyph.setTint(if (scrubZone() == zone) scrubColor else idleColor)
        val size = (17 * dp) * scale
        val cx = width / 2f
        glyph.setBounds(
            (cx - size / 2f).toInt(),
            (centerY - size / 2f).toInt(),
            (cx + size / 2f).toInt(),
            (centerY + size / 2f).toInt(),
        )
        glyph.draw(canvas)
    }

    private fun scrubZone(): Zone? = if (steps > 0 || holdFired) zone else null

    private fun fire(delta: Int) {
        val z = zone ?: return
        steps += kotlin.math.abs(delta)
        pulseZone = z
        try {
            if (pulseAnimator.isRunning) pulseAnimator.cancel()
            pulseAnimator.start()
        } catch (_: Exception) {
        }
        performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        invalidate()
        onStep?.invoke(z, delta)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = event.rawX
                downY = event.rawY
                lastY = event.rawY
                downTime = event.eventTime
                zone = if (event.y < height / 2f) Zone.VOLUME else Zone.BRIGHTNESS
                acc = 0f
                steps = 0
                holdFired = false
                mainHandler.removeCallbacks(holdRunnable)
                mainHandler.postDelayed(holdRunnable, holdMs)
                parent?.requestDisallowInterceptTouchEvent(true)
                invalidate()
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                val raw = event.rawY
                val total = raw - downY
                if (kotlin.math.abs(total) > slop) mainHandler.removeCallbacks(holdRunnable)
                val dy = raw - lastY
                lastY = raw
                acc += dy
                while (acc <= -stepPx) {
                    fire(+1) // gesek ke atas = naik
                    acc += stepPx
                }
                while (acc >= stepPx) {
                    fire(-1) // gesek ke bawah = turun
                    acc -= stepPx
                }
                return true
            }
            MotionEvent.ACTION_UP -> {
                mainHandler.removeCallbacks(holdRunnable)
                val z = zone
                val totalDy = event.rawY - downY
                when {
                    holdFired -> holdFired = false
                    steps > 0 -> onAdjustEnd?.invoke(z ?: Zone.VOLUME)
                    kotlin.math.abs(totalDy) <= slop && event.eventTime - downTime <= tapMs ->
                        z?.let { onTap?.invoke(it) }
                    else -> Unit
                }
                zone = null
                steps = 0
                acc = 0f
                invalidate()
                return true
            }
            MotionEvent.ACTION_CANCEL -> {
                mainHandler.removeCallbacks(holdRunnable)
                zone = null
                steps = 0
                acc = 0f
                invalidate()
                return true
            }
        }
        return super.onTouchEvent(event)
    }
}
