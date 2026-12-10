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
 * Handle Smart Edge — pil seukuran tombol volume fisik, di tepi kanan layar.
 * Dibagi 2 bagian (divider 1dp):
 * - Bagian ATAS: ikon speaker (volume media)
 * - Bagian BAWAH: ikon matahari (kecerahan)
 * Geser atas/bawah di bagian atas = volume; di bagian bawah = kecerahan
 * (bawaan — dapat diubah di Pengaturan; aksi kustom berlaku untuk kedua bagian).
 * Ketuk/tahan = aksi yang dipilih di Pengaturan (bawaan: ketuk = buka/tutup panel,
 * ketuk 2x = bisu media, tahan = panel audio lengkap).
 * Tahan sebentar lalu geser vertikal memindahkan posisi handle.
 * Glyph = flat monochrome (#8B94B4 — sejajar glyph ikon Jam); oranye kit saat ditekan/panel terbuka.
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
    private val glyphVolume = resources.getDrawable(R.drawable.ic_volume, context.theme)?.mutate()
    @Suppress("DEPRECATION")
    private val glyphBrightness = resources.getDrawable(R.drawable.ic_brightness, context.theme)?.mutate()
    private val idleColor = Color.parseColor("#8B94B4")
    private val activeColor = Color.parseColor("#F97316")

    private var panelOpen = false
    private var pressed = false
    private var pulse = 1f
    private var pulseZone: Zone? = null
    private var upScale = 1f
    private var downScale = 1f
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
    private val pulseAnimator = ValueAnimator.ofFloat(1f, 1.24f, 1f).apply {
        duration = 320L
        interpolator = AccelerateDecelerateInterpolator()
        addUpdateListener { anim ->
            val v = anim.animatedValue as Float
            if (pulseZone == Zone.TOP) upScale = v else downScale = v
            invalidate()
        }
    }

    init {
        contentDescription = "Smart Edge — handle volume dan kecerahan"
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
        pulseZone = downZone
        feedback()
        performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        onGesture?.invoke(g, downZone)
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        setMeasuredDimension((30 * dp).toInt(), (108 * dp).toInt())
    }

    private fun glyphColor(zone: Zone): Int =
        if (panelOpen || (pressed && downZone == zone)) activeColor else idleColor

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        val r = w / 2f
        // kartu pil (seperti tombol volume fisik), transparan
        canvas.drawRoundRect(RectF(0.6f * dp, 0.6f * dp, w - 0.6f * dp, h - 0.6f * dp), r, r, pBody)
        canvas.drawRoundRect(RectF(1.1f * dp, 1.1f * dp, w - 1.1f * dp, h - 1.1f * dp), r - 0.5f * dp, r - 0.5f * dp, pStroke)
        // divider dua bagian
        canvas.drawLine(6f * dp, h / 2f, w - 6f * dp, h / 2f, pDivider)
        // glyph dua zona
        drawGlyph(canvas, glyphVolume, Zone.TOP, h * 0.25f, upScale)
        drawGlyph(canvas, glyphBrightness, Zone.BOTTOM, h * 0.75f, downScale)
    }

    private fun drawGlyph(canvas: Canvas, glyph: android.graphics.drawable.Drawable?, zone: Zone, centerY: Float, scale: Float) {
        if (glyph == null) return
        glyph.setTint(glyphColor(zone))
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
                pulseZone = downZone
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
