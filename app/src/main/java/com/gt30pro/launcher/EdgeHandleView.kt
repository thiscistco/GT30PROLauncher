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
 * Handle EdgeGT — garis tipis di tepi kanan layar.
 * Dibagi 2 zona sentuh tak terlihat (setengah atas / setengah bawah):
 * - Zona ATAS: geser atas/bawah = volume media
 * - Zona BAWAH: geser atas/bawah = kecerahan
 * (bawaan — dapat diubah di Pengaturan; aksi kustom berlaku untuk kedua bagian).
 * Ketuk/tahan = aksi yang dipilih di Pengaturan (bawaan: ketuk = buka/tutup panel,
 * ketuk 2x = bisu media, tahan = panel audio lengkap).
 * Tahan sebentar lalu geser vertikal memindahkan posisi handle.
 * Tampilan: satu garis kapsul; abu-biru redup (#8B94B4) saat idle, oranye kit (#F97316) saat ditekan/panel terbuka.
 */
class EdgeHandleView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null, defStyleAttr: Int = 0,
) : View(context, attrs, defStyleAttr) {

    enum class Gesture { TAP, DOUBLE_TAP, HOLD, SWIPE_LEFT, SWIPE_RIGHT, SWIPE_UP, SWIPE_DOWN }

    /** Bagian handle tempat sentuhan dimulai: bagian atas pil atau bagian bawah. */
    enum class Zone { TOP, BOTTOM }

    var onGesture: ((Gesture, Zone) -> Unit)? = null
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

    private val pLine = Paint(Paint.ANTI_ALIAS_FLAG)
    private val idleColor = Color.parseColor("#BF8B94B4")
    private val activeColor = Color.parseColor("#F97316")

    private var panelOpen = false
    private var pressed = false
    private var linePulse = 1f
    private var downX = 0f
    private var downY = 0f
    private var downTime = 0L
    private var downZone = Zone.TOP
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
    private val pulseAnimator = ValueAnimator.ofFloat(1f, 1.6f, 1f).apply {
        duration = 280L
        interpolator = AccelerateDecelerateInterpolator()
        addUpdateListener { anim ->
            linePulse = anim.animatedValue as Float
            invalidate()
        }
    }

    init {
        contentDescription = "EdgeGT — garis gestur tepi kanan"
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
        onGesture?.invoke(g, downZone)
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        setMeasuredDimension((16 * dp).toInt(), (108 * dp).toInt())
    }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        val lineH = 76f * dp
        val lineW = 4f * dp * linePulse
        val cx = w / 2f
        val cy = h / 2f
        pLine.color = if (panelOpen || pressed) activeColor else idleColor
        // satu garis kapsul vertikal — tanpa ikon, tanpa divider
        canvas.drawRoundRect(
            RectF(cx - lineW / 2f, cy - lineH / 2f, cx + lineW / 2f, cy + lineH / 2f),
            lineW / 2f,
            lineW / 2f,
            pLine,
        )
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = event.rawX
                downY = event.rawY
                downTime = event.eventTime
                downZone = if (event.y < height / 2f) Zone.TOP else Zone.BOTTOM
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
