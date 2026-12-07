package com.gt30pro.launcher

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.accessibility.AccessibilityEvent
import android.view.View
import android.view.animation.DecelerateInterpolator

/**
 * Toggle switch ala referensi kit neumorphism (gambar 87769282):
 * ring pill putih raised (#F7F8FC) dengan bayangan periwinkle lembut di
 * kanan-bawah + glow putih di kiri-atas; track cekung di dalamnya
 * (#DBDEE8, inset gaussian gelap kiri-atas / terang kanan-bawah);
 * knob putih raised. OFF = knob kiri, ON = knob kanan — gaya identik,
 * hanya posisi knob.
 *
 * Frame visual 81 x 47.25 dp = 12.86 x 7.5 mm.
 */
class ToggleView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null, defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var isOn = false
    private var knobProg = 0f // 0 = OFF (kiri), 1 = ON (kanan)
    private var switchListener: ((Boolean) -> Unit)? = null

    private val ringCol = Color.parseColor("#F7F8FC")
    private val trackCol = Color.parseColor("#DBDEE8")
    private val knobCol = Color.parseColor("#FCFCFE")

    // ring raised (periwinkle)
    private val pRingShadow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb((255 * 0.6f).toInt(), 139, 148, 180)
        maskFilter = BlurMaskFilter(mm(1.3f), BlurMaskFilter.Blur.NORMAL)
    }
    private val pRingGlow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb((255 * 0.45f).toInt(), 255, 255, 255)
        maskFilter = BlurMaskFilter(mm(1.1f), BlurMaskFilter.Blur.NORMAL)
    }
    private val pRing = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ringCol }
    // track cekung: isi flat + inset gaussian (stroke ter-offset + blur, ala CSS inset)
    private val pTrack = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = trackCol }
    private val pInsetDark = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb((255 * 0.5f).toInt(), 139, 148, 180)
        style = Paint.Style.STROKE
        strokeWidth = mm(1.5f)
        maskFilter = BlurMaskFilter(mm(1.3f), BlurMaskFilter.Blur.NORMAL)
    }
    private val pInsetLight = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb((255 * 0.85f).toInt(), 255, 255, 255)
        style = Paint.Style.STROKE
        strokeWidth = mm(1.5f)
        maskFilter = BlurMaskFilter(mm(1.3f), BlurMaskFilter.Blur.NORMAL)
    }
    // knob putih raised
    private val pKnobDown = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb((255 * 0.5f).toInt(), 139, 148, 180)
        maskFilter = BlurMaskFilter(mm(0.7f), BlurMaskFilter.Blur.NORMAL)
    }
    private val pKnobUp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb((255 * 0.7f).toInt(), 255, 255, 255)
        maskFilter = BlurMaskFilter(mm(0.5f), BlurMaskFilter.Blur.NORMAL)
    }
    private val pKnob = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = knobCol }
    // glyph lingkaran orange di tengah knob (25% diameter knob)
    private val pKnobGlyph = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#F97316")
    }
    // glyph mode di sisi kosong track (app drawer saat OFF, bintang super app saat ON)
    private val pGlyph = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#8B94B4")
    }
    private val clip = Path()
    private val star = Path()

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

    private fun padDp() = mm(3.2f)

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

        // ---- ring raised: bayangan periwinkle kanan-bawah + glow putih kiri-atas ----
        canvas.drawRoundRect(
            RectF(frame.left + mm(0.9f), frame.top + mm(0.9f), frame.right + mm(0.9f), frame.bottom + mm(0.9f)),
            r, r, pRingShadow,
        )
        canvas.drawRoundRect(
            RectF(frame.left - mm(0.6f), frame.top - mm(0.6f), frame.right - mm(0.6f), frame.bottom - mm(0.6f)),
            r, r, pRingGlow,
        )
        canvas.drawRoundRect(frame, r, r, pRing)

        // ---- track cekung: flat + inset gaussian ----
        val ring = mm(0.9f)
        val track = RectF(frame.left + ring, frame.top + ring, frame.right - ring, frame.bottom - ring)
        val tr = track.height() / 2f
        canvas.drawRoundRect(track, tr, tr, pTrack)
        val dOff = mm(0.8f)
        clip.reset()
        clip.addRoundRect(track, tr, tr, Path.Direction.CW)
        canvas.save()
        canvas.clipPath(clip)
        canvas.drawRoundRect(RectF(track.left + dOff, track.top + dOff, track.right + dOff, track.bottom + dOff), tr, tr, pInsetDark)
        canvas.drawRoundRect(RectF(track.left - dOff, track.top - dOff, track.right - dOff, track.bottom - dOff), tr, tr, pInsetLight)
        canvas.restore()

        // ---- knob putih raised ----
        val clearance = mm(0.15f)
        val knobR = (track.height() / 2f) - clearance
        val knobY = frame.top + fh / 2f
        val cx0 = track.left + clearance + knobR
        val travel = track.width() - 2 * clearance - 2 * knobR
        val cx = cx0 + travel * knobProg
        canvas.drawCircle(cx + mm(0.35f), knobY + mm(0.35f), knobR, pKnobDown)
        canvas.drawCircle(cx - mm(0.2f), knobY - mm(0.2f), knobR, pKnobUp)
        canvas.drawCircle(cx, knobY, knobR, pKnob)
        // glyph mode di sisi track yang kosong (berlawanan arah knob):
        // OFF (knob kiri) -> bintang super app di kanan; ON (knob kanan) -> ikon app drawer di kiri
        if (isOn) {
            drawAppDrawerGlyph(canvas, cx0, knobY)
        } else {
            drawStarGlyph(canvas, cx0 + travel, knobY)
        }
        // glyph lingkaran orange (25% dari diameter knob), selalu di tengah knob
        canvas.drawCircle(cx, knobY, knobR * 0.25f, pKnobGlyph)
    }

    // Ikon app drawer: grid titik 3×3
    private fun drawAppDrawerGlyph(canvas: Canvas, cx: Float, cy: Float) {
        val gap = mm(0.85f)
        val dot = mm(0.32f)
        for (row in -1..1) for (col in -1..1) {
            canvas.drawCircle(cx + col * gap, cy + row * gap, dot, pGlyph)
        }
    }

    // Ikon super app: bintang 5 sudut
    private fun drawStarGlyph(canvas: Canvas, cx: Float, cy: Float) {
        val outer = mm(1.25f)
        val inner = mm(0.52f)
        star.reset()
        for (i in 0 until 10) {
            val radius = if (i % 2 == 0) outer else inner
            val angle = Math.toRadians((-90 + i * 36).toDouble())
            val x = cx + (radius * Math.cos(angle)).toFloat()
            val y = cy + (radius * Math.sin(angle)).toFloat()
            if (i == 0) star.moveTo(x, y) else star.lineTo(x, y)
        }
        star.close()
        canvas.drawPath(star, pGlyph)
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
