package com.gt30pro.launcher

import android.content.Context
import android.animation.ValueAnimator
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import android.view.accessibility.AccessibilityEvent
import android.view.animation.DecelerateInterpolator

/**
 * Toggle ON/OFF tanpa glyph (dua varian):
 * - Varian PENUH (default, bar bawah Super App / App Drawer — "dikembalikan", v1.98):
 *   ring RAISED #F7F8FC (bayangan periwinkle kanan-bawah + glow putih kiri-atas),
 *   channel CEKUNG #DBDEE8 (OFF) / #B5765F (ON), knob putih raised.
 * - Varian COMPACT (`compact = true`, halaman Pengaturan): tanpa ring, ukuran kecil
 *   agar pas di baris pengaturan; ON #B5765F yang sama.
 * Frame varian penuh 81 x 47.25 dp = 12.86 x 7.5 mm; compact 54 x 26 dp.
 */
class ToggleView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null, defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var isOn = false
    private var knobProg = 0f // 0 = OFF (kiri), 1 = ON (kanan)
    private var switchListener: ((Boolean) -> Unit)? = null

    /** true = varian kecil untuk Pengaturan; false = varian penuh bar bawah (default). */
    var compact: Boolean = false
        set(value) {
            if (field != value) {
                field = value
                requestLayout()
                invalidate()
            }
        }

    private fun dp(v: Float): Float = v * resources.displayMetrics.density
    private fun mm(v: Float): Float = dp(v * 6.3f)
    private fun trackW() = if (compact) dp(54f) else dp(81f)
    private fun trackH() = if (compact) dp(26f) else dp(47.25f)
    private fun pad() = if (compact) mm(2.0f) else mm(3.2f)
    private fun ringInset() = mm(0.85f) // tebal ring varian penuh

    // ---- ring RAISED (varian penuh) ----
    private val pRing = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#F7F8FC") }
    private val pRingShadow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(153, 139, 148, 180)  // periwinkle, alpha .6
        maskFilter = BlurMaskFilter(mm(1.3f), BlurMaskFilter.Blur.NORMAL)
    }
    private val pRingGlow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(115, 255, 255, 255)  // glow putih, alpha .45
        maskFilter = BlurMaskFilter(mm(1.1f), BlurMaskFilter.Blur.NORMAL)
    }
    // ---- channel CEKUNG ----
    private val pTrack = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#DBDEE8") }
    private val pInsetDark = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb((255 * 0.4f).toInt(), 139, 148, 180)
        style = Paint.Style.STROKE
        strokeWidth = mm(1.3f)
        maskFilter = BlurMaskFilter(mm(1.2f), BlurMaskFilter.Blur.NORMAL)
    }
    private val pInsetLight = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb((255 * 0.7f).toInt(), 255, 255, 255)
        style = Paint.Style.STROKE
        strokeWidth = mm(1.3f)
        maskFilter = BlurMaskFilter(mm(1.2f), BlurMaskFilter.Blur.NORMAL)
    }
    private val pTrackOn = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#B5765F") }
    // ---- knob putih raised ----
    private val pKnobDown = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb((255 * 0.45f).toInt(), 60, 50, 40)
        maskFilter = BlurMaskFilter(mm(0.7f), BlurMaskFilter.Blur.NORMAL)
    }
    private val pKnobUp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb((255 * 0.7f).toInt(), 255, 255, 255)
        maskFilter = BlurMaskFilter(mm(0.5f), BlurMaskFilter.Blur.NORMAL)
    }
    private val pKnob = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FCFCFE") }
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

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val p = pad()
        setMeasuredDimension((trackW() + 2 * p).toInt(), (trackH() + 2 * p).toInt())
    }

    override fun onDraw(canvas: Canvas) {
        val p = pad()
        val fw = width.toFloat() - 2 * p
        val fh = height.toFloat() - 2 * p

        // ---- ring RAISED (hanya varian penuh) ----
        var track = RectF(p, p + fh * 0.06f, p + fw, p + fh * 0.94f)
        if (!compact) {
            val frame = RectF(p, p, p + fw, p + fh)
            val fr = fh / 2f
            canvas.drawRoundRect(
                RectF(frame.left + mm(0.9f), frame.top + mm(0.9f), frame.right + mm(0.9f), frame.bottom + mm(0.9f)),
                fr, fr, pRingShadow,
            )
            canvas.drawRoundRect(
                RectF(frame.left - mm(0.6f), frame.top - mm(0.6f), frame.right - mm(0.6f), frame.bottom - mm(0.6f)),
                fr, fr, pRingGlow,
            )
            canvas.drawRoundRect(frame, fr, fr, pRing)
            track = RectF(frame.left + ringInset(), frame.top + ringInset(), frame.right - ringInset(), frame.bottom - ringInset())
        }
        val tr = track.height() / 2f

        // ---- channel OFF (cekung) ----
        canvas.drawRoundRect(track, tr, tr, pTrack)
        val dOff = mm(0.7f)
        clip.reset()
        clip.addRoundRect(track, tr, tr, Path.Direction.CW)
        canvas.save()
        canvas.clipPath(clip)
        canvas.drawRoundRect(RectF(track.left + dOff, track.top + dOff, track.right + dOff, track.bottom + dOff), tr, tr, pInsetDark)
        canvas.drawRoundRect(RectF(track.left - dOff, track.top - dOff, track.right - dOff, track.bottom - dOff), tr, tr, pInsetLight)
        canvas.restore()

        // ---- channel ON (fill aksen, alpha sesuai progres knob) ----
        if (knobProg > 0f) {
            pTrackOn.alpha = (knobProg * 255f).toInt().coerceIn(0, 255)
            canvas.drawRoundRect(track, tr, tr, pTrackOn)
        }

        // ---- knob putih raised ----
        val clearance = mm(0.55f)
        val knobR = (track.height() / 2f) - clearance
        val knobY = track.centerY()
        val cx0 = track.left + clearance + knobR
        val travel = track.width() - 2 * clearance - 2 * knobR
        val cx = cx0 + travel * knobProg
        canvas.drawCircle(cx + mm(0.3f), knobY + mm(0.35f), knobR, pKnobDown)
        canvas.drawCircle(cx - mm(0.18f), knobY - mm(0.2f), knobR, pKnobUp)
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

    /** Daftarkan listener perubahan state. Dipanggil setelah tap maupun setSwitchState. */
    fun setOnSwitchListener(listener: ((Boolean) -> Unit)?) {
        switchListener = listener
    }

    /**
     * Set state switch secara programmatik. Listener dipanggil SEKALIGUS.
     * Bila state tidak berubah, tidak ada apa-apa yang dipicu.
     */
    fun setSwitchState(on: Boolean, animate: Boolean = true) {
        if (on == isOn) {
            return
        }
        isOn = on
        val target = if (on) 1f else 0f
        if (!animate) {
            knobProg = target
            invalidate()
            switchListener?.invoke(isOn)
            return
        }
        ValueAnimator.ofFloat(knobProg, target).apply {
            duration = 180
            interpolator = DecelerateInterpolator(1.6f)
            addUpdateListener { anim ->
                knobProg = anim.animatedValue as Float
                invalidate()
            }
            start()
        }
        switchListener?.invoke(isOn)
        sendAccessibilityEvent(AccessibilityEvent.TYPE_VIEW_CLICKED)
    }

    fun toggle() = setSwitchState(!isOn, true)

    override fun performClick(): Boolean {
        super.performClick()
        return true
    }
}
