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
 * Toggle dua varian:
 * - Varian PENUH (default, bar bawah Super App / App Drawer — v1.99, "dikembalikan"):
 *   desain toggle kit asli: ring RAISED #F7F8FC, channel CEKUNG #DBDEE8 (selalu abu),
 *   knob putih raised dengan titik oranye (25% diameter); glyph di sisi track yang kosong —
 *   OFF (knob kiri) menampilkan bintang Super App di kanan, ON (knob kanan) menampilkan
 *   grid titik App Drawer di kiri.
 * - Varian COMPACT (`compact = true`, halaman Pengaturan): tanpa ring, ukuran kecil,
 *   channel ON oranye copper lebih terang #E08A5A, tanpa glyph — dipertahankan seperti v1.98.
 * - Varian MINI (`mini = true`, baris daftar alarm): tanpa ring/glyph, channel ON sama,
 *   lebih kecil lagi agar tidak menabrak label waktu.
 * Frame varian penuh 81 x 47.25 dp = 12.86 x 7.5 mm; compact 54 x 26 dp; mini 40 x 19 dp.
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

    /** true = varian super-kecil untuk baris daftar alarm; menimpa tampilan compact. */
    var mini: Boolean = false
        set(value) {
            if (field != value) {
                field = value
                requestLayout()
                invalidate()
            }
        }

    private fun dp(v: Float): Float = v * resources.displayMetrics.density
    private fun mm(v: Float): Float = dp(v * 6.3f)
    private fun trackW() = when { mini -> dp(50f); compact -> dp(54f); else -> dp(81f) }
    private fun trackH() = when { mini -> dp(29f); compact -> dp(26f); else -> dp(47.25f) }
    private fun pad() = when { mini -> mm(1.0f); compact -> mm(2.0f); else -> mm(3.2f) }
    private fun ringInset() = mm(0.55f) // tebal ring varian penuh — disamakan dengan bingkai searchbar (v1.105)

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
    private val pTrackOn = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#E08A5A") }
    // ---- glyph (hanya varian penuh) ----
    private val pKnobGlyph = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#F97316") }
    private val pGlyph = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#8B94B4") }
    private val star = Path()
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
        if (!compact && !mini) {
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

        // ---- channel ON (fill aksen, alpha sesuai progres knob) — hanya varian COMPACT ----
        if ((compact || mini) && knobProg > 0f) {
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
        if (!compact && !mini) {
            // glyph di sisi track yang kosong (berlawanan arah knob) — seperti toggle kit asli
            if (isOn) {
                drawAppDrawerGlyph(canvas, cx0, knobY)
            } else {
                drawStarGlyph(canvas, cx0 + travel, knobY)
            }
            // glyph titik oranye (25% dari diameter knob), selalu di tengah knob
            canvas.drawCircle(cx, knobY, knobR * 0.25f, pKnobGlyph)
        }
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
