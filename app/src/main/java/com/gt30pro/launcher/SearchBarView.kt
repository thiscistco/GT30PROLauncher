package com.gt30pro.launcher

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.BlurMaskFilter
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.util.AttributeSet
import android.view.View

/**
 * Searchbar CEKUNG ala kit neumorphism (pil): isi flat #ECEDF0
 * + inset shadow gaussian kiri-atas (stroke tebal ter-offset + blur,
 *   sama seperti CSS inset box-shadow) + inset highlight kanan-bawah.
 * Tinggi 7.5 mm, ujung penuh membulat.
 */
class SearchBarView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null, defStyleAttr: Int = 0,
) : View(context, attrs, defStyleAttr) {

    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#ECEDF0") }
    private val darkInset = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(140, 150, 158, 175)
        style = Paint.Style.STROKE
        strokeWidth = mm(1.8f)
        maskFilter = BlurMaskFilter(mm(1.5f), BlurMaskFilter.Blur.NORMAL)
    }
    private val lightInset = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(242, 255, 255, 255)
        style = Paint.Style.STROKE
        strokeWidth = mm(1.8f)
        maskFilter = BlurMaskFilter(mm(1.5f), BlurMaskFilter.Blur.NORMAL)
    }
    private val clip = Path()

    private fun dp(v: Float): Float = v * resources.displayMetrics.density
    private fun mm(v: Float): Float = dp(v * 6.3f)

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return
        val r = h / 2f /* pil */
        val rect = RectF(0f, 0f, w, h)
        val d = mm(0.9f)   // offset inset (arah cahaya kiri-atas)

        canvas.drawRoundRect(rect, r, r, fill)
        clip.reset()
        clip.addRoundRect(rect, r, r, Path.Direction.CW)
        canvas.save()
        canvas.clipPath(clip)
        // inset gelap kiri-atas (stroke ter-offset ke kanan-bawah, dipotong clip)
        canvas.drawRoundRect(RectF(d, d, w + d, h + d), r, r, darkInset)
        // inset terang kanan-bawah (stroke ter-offset ke kiri-atas)
        canvas.drawRoundRect(RectF(-d, -d, w - d, h - d), r, r, lightInset)
        canvas.restore()
    }
}
