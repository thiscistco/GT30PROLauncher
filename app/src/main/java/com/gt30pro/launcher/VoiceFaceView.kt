package com.gt30pro.launcher

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.os.Handler
import android.os.Looper
import android.util.AttributeSet
import android.view.View
import android.view.animation.AccelerateDecelerateInterpolator
import android.view.animation.AccelerateInterpolator
import android.view.animation.DecelerateInterpolator
import android.view.animation.OvershootInterpolator

/**
 * Wajah suara ("voice face"): pill ala switch RAISED yang muncul saat
 * perintah suara aktif dan menutupi bar bawah.
 *
 * Urutan animasi (diminta pengguna):
 *   1. Saat tombol suara diketuk, muncul 2 "tombol mata" (lingkaran putih raised
 *      ala knob switch + pupil gelap) di dalam bingkai (frame) switch.
 *   2. Mata kiri bergeser ke kiri sampai sisi kirinya sejajar sisi kiri switch;
 *      bingkai MEMANJANG mengikuti posisi mata kiri (melebar dari kanan ke kiri).
 *   3. Mata kanan tetap di atas tombol suara (overlay, tidak bergerak).
 *   4. Kedua mata dibatasi (ter-clip) dan terletak DI DALAM bingkai switch.
 *   5. Garis agak tebal ala mulut muncul di tengah bingkai.
 *
 * Ketuk wajah kapan pun = hentikan sesi suara (animasi membalik lalu hilang).
 * View sengaja lebih besar dari area visual (margin negatif di XML) agar shadow
 * ring switch tidak ter-clip oleh software layer.
 *
 * Mata = ukuran tombol suara (47,25dp); bingkai MENYESUAIKAN (lebih tinggi dari
 * baris bar, ter-tengah pada garis tengah bar). Mulut digambar DI LUAR bingkai:
 * melayang di atas tepi bawah layar (y = 0,25 cm), siap untuk animasi lip-sync.
 */
class VoiceFaceView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null, defStyleAttr: Int = 0,
) : View(context, attrs, defStyleAttr) {

    var onFaceTap: (() -> Unit)? = null

    private var frameP = 0f      // 0 = pill kecil menempel di atas tombol suara; 1 = membentang penuh
    private var eyesP = 0f       // 0..1 muncul (scale pop)
    private var mouthP = 0f      // 0..1 muncul (memanjang dari tengah)
    private var blinkY = 1f      // 1 = mata terbuka; dianimasikan mengedip
    private var pupilPulse = 1f  // >1 = pupil membesar (mendengarkan)

    // ---- ring RAISED (identik varian penuh ToggleView / switch kit) ----
    private val pRingShadow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(153, 139, 148, 180)   // periwinkle, alpha .6
        maskFilter = BlurMaskFilter(mm(1.3f), BlurMaskFilter.Blur.NORMAL)
    }
    private val pRingGlow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(115, 255, 255, 255)   // glow putih, alpha .45
        maskFilter = BlurMaskFilter(mm(1.1f), BlurMaskFilter.Blur.NORMAL)
    }
    private val pRing = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#F7F8FC") }
    // ---- channel CEKUNG (identik track switch OFF) ----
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
    // ---- mata: knob putih raised (identik knob switch) ----
    private val pEyeShadow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb((255 * 0.45f).toInt(), 60, 50, 40)
        maskFilter = BlurMaskFilter(mm(0.7f), BlurMaskFilter.Blur.NORMAL)
    }
    private val pEyeGlow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb((255 * 0.7f).toInt(), 255, 255, 255)
        maskFilter = BlurMaskFilter(mm(0.5f), BlurMaskFilter.Blur.NORMAL)
    }
    private val pEye = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FCFCFE") }
    private val pPupil = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#2B2F36") }
    private val pGlint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(230, 255, 255, 255) }
    // ---- mulut: garis agak tebal, periwinkle seperti glyph ----
    private val pMouth = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#8B94B4")
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeWidth = mm(0.75f)
    }
    private val clip = Path()

    private var frameAnimator: ValueAnimator? = null
    private var eyesAnimator: ValueAnimator? = null
    private var mouthAnimator: ValueAnimator? = null
    private var pulseAnimator: ValueAnimator? = null
    private val blinkHandler = Handler(Looper.getMainLooper())
    private val blinkPulse = object : Runnable {
        override fun run() {
            if (visibility != VISIBLE) return
            blinkOnce()
            blinkHandler.postDelayed(this, 3200L + (Math.random() * 1800L).toLong())
        }
    }

    private fun dp(v: Float): Float = v * resources.displayMetrics.density
    private fun mm(v: Float): Float = dp(v * 6.3f)

    init {
        setLayerType(LAYER_TYPE_SOFTWARE, null) // BlurMaskFilter wajib software layer
        visibility = GONE
        isClickable = true
        isFocusable = true
        background = null
        stateListAnimator = null
        contentDescription = "Perintah suara aktif. Ketuk untuk berhenti."
        setOnClickListener { onFaceTap?.invoke() }
    }

    // ===== Animasi masuk =====

    /** Tampilkan wajah: pill kecil di atas tombol suara -> mata muncul -> frame memanjang -> mulut. */
    fun enter() {
        cancelAnimators()
        frameP = 0f
        eyesP = 0f
        mouthP = 0f
        blinkY = 1f
        pupilPulse = 1f
        visibility = VISIBLE
        invalidate()

        eyesAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 210
            interpolator = OvershootInterpolator(1.6f)
            addUpdateListener { eyesP = it.animatedValue as Float; invalidate() }
            start()
        }
        frameAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 430
            startDelay = 120
            interpolator = DecelerateInterpolator(1.5f)
            addUpdateListener { frameP = it.animatedValue as Float; invalidate() }
            start()
        }
        mouthAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 340
            startDelay = 470
            interpolator = OvershootInterpolator(1.5f)
            addUpdateListener { mouthP = it.animatedValue as Float; invalidate() }
            start()
        }
        startPulse()
        blinkHandler.removeCallbacks(blinkPulse)
        blinkHandler.postDelayed(blinkPulse, 2300L)
    }

    /** Sembunyikan wajah (animasi membalik) lalu GONE; [onDone] dipanggil setelah selesai. */
    fun exit(onDone: (() -> Unit)? = null) {
        cancelAnimators()
        blinkHandler.removeCallbacks(blinkPulse)
        blinkY = 1f

        mouthAnimator = ValueAnimator.ofFloat(mouthP, 0f).apply {
            duration = 120
            interpolator = AccelerateInterpolator(1.2f)
            addUpdateListener { mouthP = it.animatedValue as Float; invalidate() }
            start()
        }
        frameAnimator = ValueAnimator.ofFloat(frameP, 0f).apply {
            duration = 300
            startDelay = 90
            interpolator = AccelerateInterpolator(1.3f)
            addUpdateListener { frameP = it.animatedValue as Float; invalidate() }
            start()
        }
        eyesAnimator = ValueAnimator.ofFloat(eyesP, 0f).apply {
            duration = 160
            startDelay = 300
            interpolator = AccelerateInterpolator(1.2f)
            addUpdateListener {
                eyesP = it.animatedValue as Float
                invalidate()
                if (it.animatedFraction == 1f) {
                    visibility = GONE
                    onDone?.invoke()
                }
            }
            start()
        }
    }

    private fun startPulse() {
        pulseAnimator = ValueAnimator.ofFloat(1f, 1.16f, 1f).apply {
            duration = 1050
            repeatCount = ValueAnimator.INFINITE
            interpolator = AccelerateDecelerateInterpolator()
            addUpdateListener { pupilPulse = it.animatedValue as Float; invalidate() }
            start()
        }
    }

    private fun blinkOnce() {
        val anim = ValueAnimator.ofFloat(1f, 0.08f, 1f).apply {
            duration = 180
            interpolator = AccelerateDecelerateInterpolator()
            addUpdateListener { blinkY = it.animatedValue as Float; invalidate() }
        }
        anim.start()
    }

    private fun cancelAnimators() {
        frameAnimator?.cancel(); frameAnimator = null
        eyesAnimator?.cancel(); eyesAnimator = null
        mouthAnimator?.cancel(); mouthAnimator = null
        pulseAnimator?.cancel(); pulseAnimator = null
    }

    override fun onDetachedFromWindow() {
        cancelAnimators()
        blinkHandler.removeCallbacks(blinkPulse)
        super.onDetachedFromWindow()
    }

    // ===== Menggambar =====

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return
        val horPad = dp(14f)
        val marginTop = dp(23f)                  // == -marginTop XML: ruang shadow di atas bingkai besar
        val barRowH = dp(47.25f)
        val barCenter = marginTop + barRowH / 2f          // garis tengah baris bar
        val containerBottom = marginTop + barRowH         // tepi bawah baris bar
        val ringInset = mm(0.55f) // bingkai disamakan dengan switch/searchbar (v1.105)
        val clearance = mm(0.55f)
        val dOff = mm(0.7f)
        // mata = ukuran tombol suara; bingkai menyesuaikan (v1.107)
        val eyeD = dp(47.25f)
        val channelH = eyeD + 2 * clearance
        val frameH = channelH + 2 * ringInset
        val frameTop = barCenter - frameH / 2f            // bingkai ter-tengah pada baris bar
        val frameBottom = frameTop + frameH
        val rFull = frameH / 2f
        val ease = frameP.coerceIn(0f, 1f)

        // ---- bingkai (frame): start menutupi persis tombol suara, melebar ke kiri ----
        val finalLeft = horPad
        val collapsedLeft = w - horPad - frameH        // lebar pill == tinggi (lingkaran) di atas tombol suara
        val frameLeft = collapsedLeft + (finalLeft - collapsedLeft) * ease
        val frame = RectF(frameLeft, frameTop, w - horPad, frameBottom)

        // ring RAISED switch
        canvas.drawRoundRect(
            RectF(frame.left + mm(0.9f), frame.top + mm(0.9f), frame.right + mm(0.9f), frame.bottom + mm(0.9f)),
            rFull, rFull, pRingShadow,
        )
        canvas.drawRoundRect(
            RectF(frame.left - mm(0.6f), frame.top - mm(0.6f), frame.right - mm(0.6f), frame.bottom - mm(0.6f)),
            rFull, rFull, pRingGlow,
        )
        canvas.drawRoundRect(frame, rFull, rFull, pRing)

        // channel CEKUNG
        val channel = RectF(
            frame.left + ringInset, frame.top + ringInset,
            frame.right - ringInset, frame.bottom - ringInset,
        )
        val cr = channel.height() / 2f
        canvas.drawRoundRect(channel, cr, cr, pTrack)
        clip.reset()
        clip.addRoundRect(channel, cr, cr, Path.Direction.CW)
        canvas.save()
        canvas.clipPath(clip)
        canvas.drawRoundRect(
            RectF(channel.left, channel.top + dOff, channel.right, channel.bottom + dOff),
            cr, cr, pInsetDark,
        )
        canvas.drawRoundRect(
            RectF(channel.left, channel.top - dOff, channel.right, channel.bottom - dOff),
            cr, cr, pInsetLight,
        )
        canvas.restore()

        // ---- mata: DI DALAM bingkai (ter-clip ke channel); mata = ukuran tombol suara ----
        val eyeR = eyeD / 2f
        val cy = barCenter
        val rightCx = channel.right - eyeR              // overlay di atas tombol suara (menempel tepi kanan channel)
        val leftCx = rightCx + (channel.left + eyeR - rightCx) * ease

        canvas.save()
        clip.reset()
        clip.addRoundRect(channel, cr, cr, Path.Direction.CW)
        canvas.clipPath(clip)
        drawEye(canvas, leftCx, cy, eyeR)
        drawEye(canvas, rightCx, cy, eyeR)
        canvas.restore()

        // ---- mulut: DI LUAR bingkai — melayang y = 0,25 cm di atas tepi bawah layar ----
        if (mouthP > 0.01f) {
            val mouthY = containerBottom + dp(23.65f)                // 0,25 cm di atas tepi bawah layar (melayang di bawah bingkai)
            val mcx = w / 2f
            val halfLen = dp(13.5f) * mouthP.coerceIn(0f, 1f)
            pMouth.alpha = (255 * mouthP.coerceIn(0f, 1f)).toInt()
            canvas.drawLine(mcx - halfLen, mouthY, mcx + halfLen, mouthY, pMouth)
            pMouth.alpha = 255
        }
    }

    private fun drawEye(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        val pop = (0.35f + 0.65f * eyesP).coerceIn(0f, 1.25f)
        val re = r * pop
        canvas.save()
        canvas.translate(cx, cy)
        canvas.scale(1f, blinkY.coerceIn(0.05f, 1f))
        canvas.translate(-cx, -cy)
        // knob putih raised (identik knob switch)
        canvas.drawCircle(cx + mm(0.3f), cy + mm(0.35f), re, pEyeShadow)
        canvas.drawCircle(cx - mm(0.18f), cy - mm(0.2f), re, pEyeGlow)
        canvas.drawCircle(cx, cy, re, pEye)
        // pupil + glint
        val pr = re * 0.44f * pupilPulse.coerceIn(1f, 1.2f)
        if (pr > 0.5f) {
            canvas.drawCircle(cx, cy, pr, pPupil)
            canvas.drawCircle(cx - pr * 0.34f, cy - pr * 0.34f, pr * 0.30f, pGlint)
        }
        canvas.restore()
    }
}
