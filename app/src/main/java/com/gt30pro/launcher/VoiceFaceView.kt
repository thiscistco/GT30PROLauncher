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
 *   5. Mulut muncul di BAWAH bingkai (melayang di atas tepi bawah layar).
 *
 * Ekspresi mata mengikuti konteks jawaban (aturan kata kunci lokal, tanpa
 * internet/LLM) — lihat EXPR_*. Mulut digerakkan per-kata yang diucapkan
 * (viseme ala peta fonem Indonesia) — lihat VISEME_*; MainActivity memberi tahu
 * viseme lewat [setViseme] (disuapi UtteranceProgressListener.onRangeStart saat
 * TTS aktif, atau ticker estimasi bila engine tidak mengirim event tersebut).
 *
 * Ketuk wajah kapan pun = hentikan sesi suara (animasi membalik lalu hilang).
 * View sengaja lebih besar dari area visual (margin/height di XML) agar shadow
 * ring switch & mulut viseme tidak ter-clip oleh software layer.
 *
 * Mata = ukuran tombol suara (47,25dp); bingkai MENYESUAIKAN (lebih tinggi dari
 * baris bar, ter-tengah pada garis tengah bar). Mulut digambar DI LUAR bingkai:
 * melayang y = 0,25 cm di atas tepi bawah layar.
 */
class VoiceFaceView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null, defStyleAttr: Int = 0,
) : View(context, attrs, defStyleAttr) {

    var onFaceTap: (() -> Unit)? = null

    companion object {
        // --- ekspresi mata (dipilih MainActivity dari teks jawaban) ---
        const val EXPR_LISTENING = 0   // mendengarkan (default sesi): pupil berdenyut
        const val EXPR_NEUTRAL = 1     // jawaban datar
        const val EXPR_HAPPY = 2       // senang ("membuka…", "berhasil", "selamat")
        const val EXPR_SAD = 3         // sedih/menyesal ("maaf…", "tidak ditemukan")
        const val EXPR_ANGRY = 4       // tegas/marah (error serius: "gagal (kode…", izin)
        const val EXPR_SURPRISED = 5   // kaget (teks mengandung "!", "wah", "wow")
        const val EXPR_CONFUSED = 6    // bingung/bertanya balik (teks mengandung "?")

        // --- viseme mulut (bentuk mengikuti peta fonem Indonesia; palet launcher) ---
        const val VISEME_SILENT = 0    // garis tipis (diam)
        const val VISEME_A = 1         // mulut besar membulat (a)
        const val VISEME_E = 2         // mulut lebar gigi atas+bawah (e/i)
        const val VISEME_O = 3         // bulat kecil (o/u)
        const val VISEME_BCD = 4       // bibir tertutup (p b m c d)
        const val VISEME_GKNI = 5      // celah gigi tipis (g k n s z x)
        const val VISEME_FVY = 6       // lebar agak terbuka (f v y j)
        const val VISEME_QWY = 7       // bulat besar (q w)
        const val VISEME_TH = 8        // lebar, bukaan besar (t h)
        const val VISEME_R = 9         // persegi panjang terbuka (r)
        const val VISEME_L = 10        // terbuka lebar + lidah (l)
    }

    private var frameP = 0f      // 0 = pill kecil menempel di atas tombol suara; 1 = membentang penuh
    private var eyesP = 0f       // 0..1 muncul (scale pop)
    private var mouthP = 0f      // 0..1 muncul (memanjang dari tengah)
    private var blinkY = 1f      // 1 = mata terbuka; dianimasikan mengedip
    private var pupilPulse = 1f  // >1 = pupil membesar (mendengarkan)
    private var expression: Int = EXPR_LISTENING
    private var viseme: Int = VISEME_SILENT
    private var mouthPop = 1f    // pop elastis tiap viseme berubah (bicara "menggigit")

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
    private val pHappyEye = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#2B2F36")
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val pBrow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(235, 43, 47, 54)
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeWidth = mm(0.72f)
    }
    // ---- mulut: garis agak tebal (diam) + viseme (bicara), palet launcher ----
    private val pMouth = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#8B94B4")
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeWidth = mm(0.75f)
    }
    private val pMouthFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#332B31") }
    private val pMouthStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#8B94B4")
        style = Paint.Style.STROKE
        strokeWidth = mm(0.8f)
    }
    private val pTeeth = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#EFEBDF") }
    private val pTongue = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#A96A5E") }
    private val clip = Path()

    private var frameAnimator: ValueAnimator? = null
    private var eyesAnimator: ValueAnimator? = null
    private var mouthAnimator: ValueAnimator? = null
    private var pulseAnimator: ValueAnimator? = null
    private var visemePopAnimator: ValueAnimator? = null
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
        setOnClickListener { Haptics.tap(context); onFaceTap?.invoke() }
    }

    /** Ekspresi mata mengikuti konteks jawaban (EXPR_*). */
    fun setExpression(expr: Int) {
        val e = expr.coerceIn(EXPR_LISTENING, EXPR_CONFUSED)
        if (e == expression) return
        expression = e
        invalidate()
    }

    /** Bentuk mulut untuk kata yang sedang diucapkan (VISEME_*). */
    fun setViseme(v: Int) {
        val nv = v.coerceIn(VISEME_SILENT, VISEME_L)
        if (nv == viseme) return
        viseme = nv
        visemePopAnimator?.cancel()
        visemePopAnimator = ValueAnimator.ofFloat(0.62f, 1.16f, 1f).apply {
            duration = 175
            interpolator = AccelerateDecelerateInterpolator()
            addUpdateListener { mouthPop = it.animatedValue as Float; invalidate() }
            start()
        }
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
        expression = EXPR_LISTENING
        viseme = VISEME_SILENT
        mouthPop = 1f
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
        expression = EXPR_LISTENING
        viseme = VISEME_SILENT
        mouthPop = 1f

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
        visemePopAnimator?.cancel(); visemePopAnimator = null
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

        // ---- mulut: DI LUAR bingkai — melayang ~0,25 cm di atas tepi bawah layar ----
        if (mouthP > 0.01f) {
            // Tepi bawah view terletak 14,35 dp DI BAWAH tepi bawah layar, jadi
            // y mulut (24 dp di atas tepi bawah view) = ~9 dp = 0,24 cm di atas tepi bawah layar.
            val mouthY = h - dp(23.4f)
            val mcx = w / 2f
            val appear = mouthP.coerceIn(0f, 1f)
            when (viseme) {
                VISEME_SILENT -> {
                    val halfLen = dp(13.5f) * appear
                    pMouth.alpha = (255 * appear).toInt()
                    canvas.drawLine(mcx - halfLen, mouthY, mcx + halfLen, mouthY, pMouth)
                    pMouth.alpha = 255
                }
                else -> drawVisemeMouth(canvas, viseme, mcx, mouthY, appear * mouthPop.coerceIn(0.5f, 1.2f))
            }
        }
    }

    private fun drawEye(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        val pop = (0.35f + 0.65f * eyesP).coerceIn(0f, 1.25f)
        var re = r * pop
        if (expression == EXPR_SURPRISED) re *= 1.15f
        val isLeft = cx < width / 2f
        canvas.save()
        canvas.translate(cx, cy)
        canvas.scale(1f, blinkY.coerceIn(0.05f, 1f))
        canvas.translate(-cx, -cy)

        if (expression == EXPR_HAPPY) {
            // mata tertutup bahagia: busur "^^"
            pHappyEye.strokeWidth = re * 0.30f
            val arc = RectF(cx - re * 0.72f, cy - re * 0.44f, cx + re * 0.72f, cy + re * 0.82f)
            canvas.drawArc(arc, 205f, 130f, false, pHappyEye)
        } else {
            // knob putih raised (identik knob switch)
            canvas.drawCircle(cx + mm(0.3f), cy + mm(0.35f), re, pEyeShadow)
            canvas.drawCircle(cx - mm(0.18f), cy - mm(0.2f), re, pEyeGlow)
            canvas.drawCircle(cx, cy, re, pEye)
            // pupil: ukuran & arah mengikuti ekspresi
            var dx = 0f
            var dy = 0f
            var sizeFactor = 0.44f
            when (expression) {
                EXPR_SAD -> dy = re * 0.20f
                EXPR_ANGRY -> sizeFactor = 0.35f
                EXPR_SURPRISED -> sizeFactor = 0.52f
                EXPR_CONFUSED -> dy = if (isLeft) -re * 0.22f else re * 0.22f
            }
            val pr = re * sizeFactor * pupilPulse.coerceIn(1f, 1.2f)
            if (pr > 0.5f) {
                canvas.drawCircle(cx + dx, cy + dy, pr, pPupil)
                canvas.drawCircle(cx + dx - pr * 0.34f, cy + dy - pr * 0.34f, pr * 0.30f, pGlint)
            }
        }

        // alis mengikuti ekspresi (sedih = ujung dalam terangkat; marah = ujung dalam turun)
        when (expression) {
            EXPR_SAD -> {
                if (isLeft) canvas.drawLine(cx - re * 0.55f, cy - re * 0.60f, cx + re * 0.45f, cy - re * 0.82f, pBrow)
                else canvas.drawLine(cx + re * 0.55f, cy - re * 0.60f, cx - re * 0.45f, cy - re * 0.82f, pBrow)
            }
            EXPR_ANGRY -> {
                if (isLeft) canvas.drawLine(cx - re * 0.55f, cy - re * 0.82f, cx + re * 0.45f, cy - re * 0.58f, pBrow)
                else canvas.drawLine(cx + re * 0.55f, cy - re * 0.82f, cx - re * 0.45f, cy - re * 0.58f, pBrow)
            }
            EXPR_CONFUSED -> {
                if (!isLeft) canvas.drawLine(cx - re * 0.48f, cy - re * 0.94f, cx + re * 0.48f, cy - re * 0.94f, pBrow)
            }
        }
        canvas.restore()
    }

    private fun drawVisemeMouth(canvas: Canvas, v: Int, cx: Float, cy: Float, s: Float) {
        fun open(wdDp: Float, htDp: Float, radDp: Float, teethTop: Float, teethBottom: Float, tongue: Float) {
            val wd = dp(wdDp) * s
            val ht = dp(htDp) * s
            val rad = dp(radDp) * s
            val rect = RectF(cx - wd / 2f, cy - ht / 2f, cx + wd / 2f, cy + ht / 2f)
            canvas.drawRoundRect(rect, rad, rad, pMouthFill)
            canvas.drawRoundRect(rect, rad, rad, pMouthStroke)
            val insetX = wd * 0.10f
            val insetY = ht * 0.16f
            if (teethTop > 0f) {
                val th = ht * teethTop
                val tr = RectF(rect.left + insetX, rect.top + insetY, rect.right - insetX, rect.top + insetY + th)
                canvas.drawRoundRect(tr, th * 0.45f, th * 0.45f, pTeeth)
            }
            if (teethBottom > 0f) {
                val th = ht * teethBottom
                val tr = RectF(rect.left + insetX, rect.bottom - insetY - th, rect.right - insetX, rect.bottom - insetY)
                canvas.drawRoundRect(tr, th * 0.45f, th * 0.45f, pTeeth)
            }
            if (tongue > 0f) {
                val tg = ht * tongue
                val tr = RectF(rect.left + wd * 0.17f, rect.bottom - insetY - tg, rect.right - wd * 0.17f, rect.bottom - insetY + dp(1.5f) * s)
                canvas.drawRoundRect(tr, tg * 0.65f, tg * 0.65f, pTongue)
            }
        }
        when (v) {
            VISEME_A -> open(30f, 33f, 15f, 0.30f, 0f, 0.40f)
            VISEME_E -> open(44f, 16.5f, 8.25f, 0.30f, 0.30f, 0f)
            VISEME_O -> open(21f, 21.5f, 10.75f, 0f, 0f, 0f)
            VISEME_BCD -> {   // bibir tertutup
                val wd = dp(34f) * s; val ht = dp(10.5f) * s; val rad = ht / 2f
                val rect = RectF(cx - wd / 2f, cy - ht / 2f, cx + wd / 2f, cy + ht / 2f)
                canvas.drawRoundRect(rect, rad, rad, pMouthFill)
                canvas.drawRoundRect(rect, rad, rad, pMouthStroke)
                canvas.drawLine(rect.left + dp(3f) * s, cy, rect.right - dp(3f) * s, cy, pMouthStroke)
            }
            VISEME_GKNI -> {  // celah gigi tipis (garis gigi krem di tengah)
                val wd = dp(39.5f) * s; val ht = dp(8f) * s; val rad = ht / 2f
                val rect = RectF(cx - wd / 2f, cy - ht / 2f, cx + wd / 2f, cy + ht / 2f)
                canvas.drawRoundRect(rect, rad, rad, pMouthFill)
                canvas.drawRoundRect(rect, rad, rad, pMouthStroke)
                val th = ht * 0.38f
                val tr = RectF(rect.left + wd * 0.09f, cy - th / 2f, rect.right - wd * 0.09f, cy + th / 2f)
                canvas.drawRoundRect(tr, th / 2f, th / 2f, pTeeth)
            }
            VISEME_FVY -> open(43f, 12.5f, 6.25f, 0.36f, 0f, 0f)
            VISEME_QWY -> open(29f, 29.5f, 14.75f, 0.17f, 0f, 0f)
            VISEME_TH -> open(48f, 24f, 10f, 0.33f, 0.33f, 0f)
            VISEME_R -> open(40.5f, 19f, 9f, 0.28f, 0f, 0.24f)
            VISEME_L -> open(34.5f, 27.5f, 11f, 0.26f, 0f, 0.52f)
        }
    }
}
