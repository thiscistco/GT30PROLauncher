package com.gt30pro.launcher

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.util.AttributeSet
import android.view.View

/**
 * Searchbar cekung ala pratinjau: gradien vertikal
 * #d8d9e0 → #e7e8ec (45%) → #f0f1f4 + inset shadow atas
 * rgba(120,126,140,.8) memudar ke bawah + inset highlight bawah
 * rgba(255,255,255,.95) memudar ke atas.
 */
class SearchBarView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null, defStyleAttr: Int = 0,
) : View(context, attrs, defStyleAttr) {

    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val topShade = Paint(Paint.ANTI_ALIAS_FLAG)
    private val bottomHi = Paint(Paint.ANTI_ALIAS_FLAG)
    private val clip = Path()

    private fun dp(v: Float): Float = v * resources.displayMetrics.density
    private fun mm(v: Float): Float = dp(v * 6.3f)

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return
        val r = mm(1.65f)
        val rect = RectF(0f, 0f, w, h)
        val band = mm(2.1f)

        fill.shader = LinearGradient(
            0f, 0f, 0f, h,
            intArrayOf(
                Color.parseColor("#D8D9E0"),
                Color.parseColor("#E7E8EC"),
                Color.parseColor("#F0F1F4"),
            ),
            floatArrayOf(0f, 0.45f, 1f),
            Shader.TileMode.CLAMP,
        )
        topShade.shader = LinearGradient(
            0f, 0f, 0f, band,
            Color.argb(204, 120, 126, 140), Color.TRANSPARENT, Shader.TileMode.CLAMP,
        )
        bottomHi.shader = LinearGradient(
            0f, h - band, 0f, h,
            Color.TRANSPARENT, Color.argb(242, 255, 255, 255), Shader.TileMode.CLAMP,
        )

        canvas.drawRoundRect(rect, r, r, fill)
        clip.reset()
        clip.addRoundRect(rect, r, r, Path.Direction.CW)
        canvas.save()
        canvas.clipPath(clip)
        canvas.drawRect(0f, 0f, w, band, topShade)
        canvas.drawRect(0f, h - band, w, h, bottomHi)
        canvas.restore()
    }
}
