package com.gt30pro.launcher

import android.content.Context
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.drawable.Drawable
import android.util.AttributeSet

/**
 * Latar "timbul" modul bawaan — resep bayangan PERSIS ikon aplikasi (SoftTileView):
 * bayangan gelap ke kanan-bawah + highlight putih ke kiri-atas, keduanya dengan blur
 * Gaussian SEJATI (BlurMaskFilter NORMAL), bukan gradien alpha bertingkat.
 * Radius blur & offset mengikuti ruang (`raisedPad`): memakai resep ikon (blur .9mm /
 * offset .45mm; putih blur .5mm / offset .2mm) bila ruang cukup, diperkecil sebanding
 * bila lebih sempit, sehingga bayangan utuh di dalam view (canvas latar di-clip ke bounds).
 * Permukaan = gradasi linear 45° #FFFFFF → raisedFillEnd. Butuh software rendering →
 * view pemakai latar WAJIB `android:layerType="software"`.
 */
class RaisedHaloDrawable @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : Drawable() {

    private val radius: Float
    private val round: Boolean
    private val pad: Float
    private val fillStart: Int
    private val fillEnd: Int

    private val mm: Float = 6.3f * context.resources.displayMetrics.density // skala "mm" SoftTileView

    private val darkBlur: Float
    private val darkOff: Float
    private val lightBlur: Float
    private val lightOff: Float

    private val shadow: Paint
    private val highlight: Paint
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)

    init {
        if (attrs != null) {
            val a = context.obtainStyledAttributes(attrs, R.styleable.RaisedHaloDrawable)
            radius = a.getDimension(R.styleable.RaisedHaloDrawable_raisedRadius, 0f)
            round = a.getBoolean(R.styleable.RaisedHaloDrawable_raisedRound, false)
            pad = a.getDimension(R.styleable.RaisedHaloDrawable_raisedPad, 0f)
            fillStart = a.getColor(R.styleable.RaisedHaloDrawable_raisedFill, Color.WHITE)
            fillEnd = a.getColor(R.styleable.RaisedHaloDrawable_raisedFillEnd, 0xFFEDEEF3.toInt())
            a.recycle()
        } else {
            radius = 0f; round = false; pad = 0f; fillStart = Color.WHITE; fillEnd = 0xFFEDEEF3.toInt()
        }
        // resep ikon, dibatasi ruang yang tersedia (canvas latar di-clip ke bounds view)
        darkBlur = minOf(0.9f * mm, pad * 0.62f).coerceAtLeast(1f) // extent 1.5×blur ≤ pad (tidak terpotong)
        lightBlur = minOf(0.5f * mm, pad * 0.55f).coerceAtLeast(1f)
        darkOff = darkBlur * 0.5f  // ikon: offset .45mm = 0.5 × blur .9mm
        lightOff = lightBlur * 0.4f // ikon: offset .2mm  = 0.4 × blur .5mm
        shadow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(128, 80, 86, 100) // #505664 @50%
            maskFilter = BlurMaskFilter(darkBlur, BlurMaskFilter.Blur.NORMAL)
        }
        highlight = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(242, 255, 255, 255) // #FFFFFF @95%
            maskFilter = BlurMaskFilter(lightBlur, BlurMaskFilter.Blur.NORMAL)
        }
    }

    override fun setBounds(left: Int, top: Int, right: Int, bottom: Int) {
        super.setBounds(left, top, right, bottom)
        rebuildFillShader()
    }

    private fun rebuildFillShader() {
        val l = pad
        val t = pad
        val r = bounds.width() - pad
        val b = bounds.height() - pad
        if (r - l > 0f && b - t > 0f) {
            fill.shader = LinearGradient(l, t, r, b, fillStart, fillEnd, Shader.TileMode.CLAMP)
        }
    }

    override fun draw(canvas: Canvas) {
        val l = bounds.left + pad
        val t = bounds.top + pad
        val r = bounds.right - pad
        val b = bounds.bottom - pad
        if (r - l <= 0f || b - t <= 0f) return
        val rad = if (round) (r - l) / 2f else radius
        // bayangan gelap kanan-bawah
        canvas.drawRoundRect(RectF(l + darkOff, t + darkOff, r + darkOff, b + darkOff), rad, rad, shadow)
        // highlight putih kiri-atas
        canvas.drawRoundRect(RectF(l - lightOff, t - lightOff, r - lightOff, b - lightOff), rad, rad, highlight)
        // permukaan
        canvas.drawRoundRect(RectF(l, t, r, b), rad, rad, fill)
    }

    override fun setAlpha(alpha: Int) {
        shadow.alpha = alpha
        highlight.alpha = alpha
        fill.alpha = alpha
    }

    override fun setColorFilter(colorFilter: android.graphics.ColorFilter?) {
        shadow.colorFilter = colorFilter
        highlight.colorFilter = colorFilter
        fill.colorFilter = colorFilter
    }

    @Deprecated("Deprecated in Drawable")
    override fun getOpacity(): Int = android.graphics.PixelFormat.TRANSLUCENT
}
