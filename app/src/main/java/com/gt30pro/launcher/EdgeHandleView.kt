package com.gt30pro.launcher

import android.animation.ValueAnimator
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
import android.view.animation.AccelerateDecelerateInterpolator

/**
 * Handle Smart Edge ("pil" tipis di tepi kanan layar): overlay sistem.
 * Menggambar pil raised neumorphic dengan 3 garis grip #8B94B4
 * (oranye saat panel terbuka). Ketuk/gesek memicu [onGesture];
 * tahan sebentar lalu geser vertikal memicu [onReposition].
 */
class EdgeHandleView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null, defStyleAttr: Int = 0,
) : View(context, attrs, defStyleAttr) {

    enum class Gesture { TAP, DOUBLE_TAP, HOLD, SWIPE_LEFT, SWIPE_RIGHT, SWIPE_UP, SWIPE_DOWN }

    var onGesture: ((Gesture) -> Unit)? = null
    var onRepositionStart: (() -> Unit)? = null
    /** Total pergeseran Y (px) sejak jari menekan — dipakai controller untuk memindahkan jendela. */
    var onReposition: ((Float) -> Unit)? = null
    var onRepositionEnd: (() -> Unit)? = null

    private val dp = resources.displayMetrics.density
    private val slop = 8f * dp
    private val swipePx = 26f * dp
    private val tapMs = 250L
    private val doubleTapMs = 320L
    private val holdMs = 480L
    private val repositionDelayMs = 140L

    private val pShadow = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(96, 43, 47, 54) }
    private val pBody = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#F2F3F7") }
    private val pEdge = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#E3E4EA")
        style = Paint.Style.STROKE
        strokeWidth = 1.1f * dp
    }
    private val pGrip = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#8B94B4")
        strokeWidth = 2.3f * dp
        strokeCap = Paint.Cap.ROUND
    }
    private val pGripActive = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#F97316")
        strokeWidth = 2.3f * dp
        strokeCap = Paint.Cap.ROUND
    }
    private val pDot = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#F97316") }

    private var panelOpen = false
    private var pressed = false
    private var pulse = 1f
    private var downX = 0f
    private var downY = 0f
    private var downTime = 0L
    private var repositioning = false
    private var consumed = false
    private var lastTapTime = 0L

    private val mainHandler = android.os.Handler(android.os.Looper.getMainLooper())
    private val holdRunnable = Runnable {
        if (!repositioning) {
            consumed = true
            dispatch(Gesture.HOLD)
        }
    }
    private val pulseAnimator = ValueAnimator.ofFloat(1f, 1.22f, 1f).apply {
        duration = 340L
        interpolator = AccelerateDecelerateInterpolator()
        addUpdateListener { pulse = it.animatedValue as Float; invalidate() }
    }

    init {
        contentDescription = "Smart Edge — ketuk, gesek, atau tahan"
        isLongClickable = false
    }

    fun setPanelOpen(open: Boolean) {
        if (panelOpen != open) {
            panelOpen = open
            invalidate()
        }
    }

    /** Umpan balik singkat saat gesture berhasil dikenali. */
    fun feedback() {
        try {
            if (!pulseAnimator.isRunning) pulseAnimator.start()
        } catch (_: Exception) {
        }
    }

    private fun dispatch(g: Gesture) {
        feedback()
        performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        onGesture?.invoke(g)
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        setMeasuredDimension((30 * dp).toInt(), (96 * dp).toInt())
    }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        val radius = w / 2f
        val scale = pulse * (if (pressed) 0.92f else 1f)
        canvas.save()
        canvas.scale(scale, scale, w / 2f, h / 2f)

        // bayangan tipis di bawah pil
        canvas.drawRoundRect(RectF(1f * dp, 2.4f * dp, w - 1f * dp, h - 0.4f * dp), radius, radius, pShadow)
        // badan pil raised
        canvas.drawRoundRect(RectF(0f, 0f, w, h - 2.4f * dp), radius, radius, pBody)
        canvas.drawRoundRect(RectF(0.6f * dp, 0.6f * dp, w - 0.6f * dp, h - 3.0f * dp), radius - dp, radius - dp, pEdge)
        // 3 garis grip
        val gripPaint = if (panelOpen) pGripActive else pGrip
        val cy = (h - 2.4f * dp) / 2f
        val lineHalf = w * 0.21f
        val gap = 8.6f * dp
        for (i in -1..1) {
            val y = cy + i * gap
            canvas.drawLine(w / 2f - lineHalf, y, w / 2f + lineHalf, y, gripPaint)
        }
        // titik oranye kecil sebagai aksen kit
        canvas.drawCircle(w / 2f, cy + 16.5f * dp, 2.1f * dp, pDot)
        canvas.restore()
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = event.rawX
                downY = event.rawY
                downTime = event.eventTime
                repositioning = false
                consumed = false
                pressed = true
                mainHandler.removeCallbacks(holdRunnable)
                mainHandler.postDelayed(holdRunnable, holdMs)
                parent?.requestDisallowInterceptTouchEvent(true)
                invalidate()
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                val dx = event.rawX - downX
                val dy = event.rawY - downY
                if (!repositioning) {
                    val vertical = kotlin.math.abs(dy) > slop && kotlin.math.abs(dy) > kotlin.math.abs(dx) * 1.15f
                    if (event.eventTime - downTime > repositionDelayMs && vertical) {
                        repositioning = true
                        mainHandler.removeCallbacks(holdRunnable)
                        onRepositionStart?.invoke()
                    }
                }
                if (repositioning) onReposition?.invoke(dy)
                return true
            }
            MotionEvent.ACTION_UP -> {
                mainHandler.removeCallbacks(holdRunnable)
                pressed = false
                invalidate()
                val dx = event.rawX - downX
                val dy = event.rawY - downY
                when {
                    repositioning -> {
                        repositioning = false
                        onRepositionEnd?.invoke()
                    }
                    consumed -> consumed = false
                    dist(dx, dy) <= slop && event.eventTime - downTime <= tapMs -> {
                        val now = SystemClock.uptimeMillis()
                        if (now - lastTapTime <= doubleTapMs) {
                            lastTapTime = 0L
                            dispatch(Gesture.DOUBLE_TAP)
                        } else {
                            lastTapTime = now
                            dispatch(Gesture.TAP)
                        }
                    }
                    kotlin.math.abs(dx) >= swipePx && kotlin.math.abs(dx) > kotlin.math.abs(dy) ->
                        dispatch(if (dx < 0) Gesture.SWIPE_LEFT else Gesture.SWIPE_RIGHT)
                    kotlin.math.abs(dy) >= swipePx && kotlin.math.abs(dy) >= kotlin.math.abs(dx) ->
                        dispatch(if (dy < 0) Gesture.SWIPE_UP else Gesture.SWIPE_DOWN)
                    else -> Unit
                }
                return true
            }
            MotionEvent.ACTION_CANCEL -> {
                mainHandler.removeCallbacks(holdRunnable)
                pressed = false
                repositioning = false
                invalidate()
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    private fun dist(dx: Float, dy: Float): Float = kotlin.math.hypot(dx, dy)
}
