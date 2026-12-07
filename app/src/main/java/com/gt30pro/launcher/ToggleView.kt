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
 * Toggle switch standar ON/OFF (tanpa glyph ikon):
 * track pill OFF = #DBDEE8 (cekung lembut), ON = #B5765F (aksen launcher),
 * knob putih raised bergeser ke sisi aktif dengan animasi.
 * Frame visual 81 x 47.25 dp = 12.86 x 7.5 mm (sama seperti sebelumnya).
 */
class ToggleView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null, defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var isOn = false
    private var knobProg = 0f // 0 = OFF (kiri), 1 = ON (kanan)
    private var switchListener: ((Boolean) -> Unit)? = null

    // track OFF: isian cekung
    private val pTrack = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#DBDEE8") }
    private val pInsetDark = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb((255 * 0.4f).toInt(), 139, 148, 180)
        style = Paint.Style.STROKE
        strokeWidth = mm(1.4f)
        maskFilter = BlurMaskFilter(mm(1.2f), BlurMaskFilter.Blur.NORMAL)
    }
    private val pInsetLight = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb((255 * 0.7f).toInt(), 255, 255, 255)
        style = Paint.Style.STROKE
        strokeWidth = mm(1.4f)
        maskFilter = BlurMaskFilter(mm(1.2f), BlurMaskFilter.Blur.NORMAL)
    }
    // track ON: aksen launcher fill penuh (seperti switch standar)
    private val pTrackOn = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#B5765F") }
    // knob putih raised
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

    private fun dp(v: Float): Float = v * resources.displayMetrics.density
    private fun mm(v: Float): Float = dp(v * 6.3f)

    private fun pad() = mm(3.2f)

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val p = pad()
        setMeasuredDimension((dp(81f) + 2 * p).toInt(), (dp(47.25f) + 2 * p).toInt())
    }

    override fun onDraw(canvas: Canvas) {
        val p = pad()
        val fw = width.toFloat() - 2 * p
        val fh = height.toFloat() - 2 * p
        val track = RectF(p, p + fh * 0.06f, p + fw, p + fh * 0.94f)
        val tr = track.height() / 2f

        // track OFF (cekung) lalu track ON (fill aksen, alpha sesuai progres knob)
        canvas.drawRoundRect(track, tr, tr, pTrack)
        val dOff = mm(0.8f)
        clip.reset()
        clip.addRoundRect(track, tr, tr, Path.Direction.CW)
        canvas.save()
        canvas.clipPath(clip)
        canvas.drawRoundRect(RectF(track.left + dOff, track.top + dOff, track.right + dOff, track.bottom + dOff), tr, tr, pInsetDark)
        canvas.drawRoundRect(RectF(track.left - dOff, track.top - dOff, track.right - dOff, track.bottom - dOff), tr, tr, pInsetLight)
        canvas.restore()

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

    /** Daftarkan listener perubahan state (page sync). Dipanggil setelah tap maupun setSwitchState. */
    fun setOnSwitchListener(listener: ((Boolean) -> Unit)?) {
        switchListener = listener
    }

    /**
     * Set state switch secara programmatik (dipanggil saat halaman berganti via swipe).
     * Listener (sinkronisasi halaman) dipanggil SEKALIGUS, bukan menunggu animasi knob.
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
