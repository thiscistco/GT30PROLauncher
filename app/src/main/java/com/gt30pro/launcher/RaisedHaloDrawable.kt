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

/**
 * Latar "timbul" modul bawaan — resep bayangan PERSIS ikon aplikasi (SoftTileView, squircle
 * ikon Super App): bayangan gelap ke kanan-bawah + highlight putih ke kiri-atas, keduanya
 * dengan blur Gaussian SEJATI (BlurMaskFilter NORMAL; gelap #505664 @50%, putih #F2FFFFFF @95%).
 *
 * Dibangun lewat KODE (bukan XML drawable) agar tidak melalui DrawableInflater —
 * v1.320 membuktikan referensi kelas kustom dari XML bisa gagal di perangkat meski kompilasi OK.
 * Semua pemanggil WAJIB membungkus pembuatan dalam try/catch (lihat `applyRaisedHalo`) — bila
 * gagal, latar bawaan (v1.319, 3-langkah alpha) tetap dipakai.
 *
 * Shadow membutuhkan ruang di dalam bounds view; radius blur diperkecil sebanding `padDp`
 * sehingga bayangan tidak terpotong (extent 1,5×blur ≤ pad). Butuh software layer
 * (diatur oleh pemanggil).
 */
class RaisedHaloDrawable(
    context: Context,
    private val radiusDp: Float,
    private val round: Boolean,
    padDp: Float,
    private val fillTop: Int = Color.WHITE,
    private val fillBottom: Int = 0xFFEDEEF3.toInt(),
) : Drawable() {

    private val density = context.resources.displayMetrics.density
    private val mm = 6.3f * density
    private val pad = padDp * density

    private val darkBlur = minOf(0.9f * mm, pad * 0.62f).coerceAtLeast(1f)
    private val darkOff = darkBlur * 0.5f   // ikon: offset .45mm = 0.5 × blur .9mm
    private val lightBlur = minOf(0.5f * mm, pad * 0.55f).coerceAtLeast(1f)
    private val lightOff = lightBlur * 0.4f // ikon: offset .2mm  = 0.4 × blur .5mm

    private val radiusPx = radiusDp * density

    private val shadow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(128, 80, 86, 100) // #505664 @50%
        maskFilter = BlurMaskFilter(darkBlur, BlurMaskFilter.Blur.NORMAL)
    }
    private val highlight = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(242, 255, 255, 255) // #FFFFFF @95%
        maskFilter = BlurMaskFilter(lightBlur, BlurMaskFilter.Blur.NORMAL)
    }
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)

    private var pressed = false

    override fun isStateful(): Boolean = true

    override fun onStateChange(stateSet: IntArray): Boolean {
        val p = stateSet.contains(android.R.attr.state_pressed)
        if (p != pressed) {
            pressed = p
            rebuildFillShader()
            invalidateSelf()
            return true
        }
        return super.onStateChange(stateSet)
    }

    override fun setBounds(left: Int, top: Int, right: Int, bottom: Int) {
        super.setBounds(left, top, right, bottom)
        rebuildFillShader()
    }

    private fun rebuildFillShader() {
        val w = bounds.width().toFloat()
        val h = bounds.height().toFloat()
        val l = pad; val t = pad; val r = w - pad; val b = h - pad
        if (r - l <= 0f || b - t <= 0f) return
        fill.shader = if (pressed) {
            // ditekan = cekung: gelap di atas, terang di bawah
            LinearGradient(l, t, l, b, 0xFFD8DAE1.toInt(), 0xFFF5F6FA.toInt(), Shader.TileMode.CLAMP)
        } else {
            LinearGradient(l, t, r, b, fillTop, fillBottom, Shader.TileMode.CLAMP)
        }
    }

    override fun draw(canvas: Canvas) {
        val l = bounds.left + pad
        val t = bounds.top + pad
        val r = bounds.right - pad
        val b = bounds.bottom - pad
        if (r - l <= 0f || b - t <= 0f) return
        val rad = if (round) (r - l) / 2f else radiusPx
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
