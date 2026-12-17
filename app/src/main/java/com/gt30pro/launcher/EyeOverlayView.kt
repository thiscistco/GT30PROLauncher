package com.gt30pro.launcher

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View
import android.view.animation.AccelerateDecelerateInterpolator

/**
 * Tombol mata melayang ("floating eye"): muncul di atas jendela aplikasi lain
 * selama sesi suara lintas aplikasi aktif. Ketuk = hentikan sesi suara.
 * Menggambar mini-wajah neumorphic (lingkaran putih raised + 2 mata gelap)
 * yang sama gaya dengan VoiceFaceView.
 */
class EyeOverlayView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null, defStyleAttr: Int = 0,
) : View(context, attrs, defStyleAttr) {

    var onTap: (() -> Unit)? = null

    private val pShadow = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(120, 139, 148, 180) }
    private val pGlow = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(150, 255, 255, 255) }
    private val pFace = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#F7F8FC") }
    private val pEye = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#2B2F36") }
    private val pGlint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(230, 255, 255, 255) }
    private var pulse = 1f
    private val pulseAnimator = android.animation.ValueAnimator.ofFloat(1f, 1.18f, 1f).apply {
        duration = 1100L
        repeatCount = android.animation.ValueAnimator.INFINITE
        interpolator = AccelerateDecelerateInterpolator()
        addUpdateListener { pulse = it.animatedValue as Float; invalidate() }
    }

    init {
        contentDescription = "Tombol mata — ketuk untuk menghentikan sesi suara"
        setOnClickListener { onTap?.invoke() }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        pulseAnimator.start()
    }

    override fun onDetachedFromWindow() {
        pulseAnimator.cancel()
        super.onDetachedFromWindow()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val size = dp(62f).toInt()
        setMeasuredDimension(size, size)
    }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        if (w <= 0f) return
        val cx = w / 2f
        val cy = h() / 2f
        val r = w * 0.34f
        // ring raised ala kit
        canvas.drawCircle(cx, cy + dp(1.1f), r, pShadow)
        canvas.drawCircle(cx, cy - dp(0.8f), r, pGlow)
        canvas.drawCircle(cx, cy, r, pFace)
        // dua mata gelap (pupil besar agar terbaca di ukuran kecil)
        val eyeR = r * 0.34f
        val eyeDx = r * 0.44f
        val pulseR = eyeR * pulse.coerceIn(1f, 1.2f)
        canvas.drawCircle(cx - eyeDx, cy, pulseR, pEye)
        canvas.drawCircle(cx + eyeDx, cy, pulseR, pEye)
        canvas.drawCircle(cx - eyeDx - pulseR * 0.34f, cy - pulseR * 0.34f, pulseR * 0.30f, pGlint)
        canvas.drawCircle(cx + eyeDx - pulseR * 0.34f, cy - pulseR * 0.34f, pulseR * 0.30f, pGlint)
    }

    private fun h(): Float = height.toFloat()

    private fun dp(v: Float): Float = v * resources.displayMetrics.density
}
