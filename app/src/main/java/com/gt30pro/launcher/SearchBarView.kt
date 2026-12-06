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
 * Searchbar CEKUNG ala kit neumorphism (baris 2, pil): isi flat #ECEDF0
 * + inset shadow diagonal kiri-atas (atas & kiri rgba(150,158,175,.6))
 * + inset highlight diagonal kanan-bawah (bawah & kanan rgba(255,255,255,.95)).
 * Tinggi 7.5 mm, ujung penuh membulat.
 */
class SearchBarView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null, defStyleAttr: Int = 0,
) : View(context, attrs, defStyleAttr) {

    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#ECEDF0") }
    private val topEdge = Paint(Paint.ANTI_ALIAS_FLAG)
    private val leftEdge = Paint(Paint.ANTI_ALIAS_FLAG)
    private val bottomEdge = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rightEdge = Paint(Paint.ANTI_ALIAS_FLAG)
    private val clip = Path()

    private fun dp(v: Float): Float = v * resources.displayMetrics.density
    private fun mm(v: Float): Float = dp(v * 6.3f)

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return
        val r = h / 2f /* pil */
        val rect = RectF(0f, 0f, w, h)
        val band = mm(2.1f)

        topEdge.shader = LinearGradient(
            0f, 0f, 0f, band,
            Color.argb(153, 150, 158, 175), Color.TRANSPARENT, Shader.TileMode.CLAMP,
        )
        leftEdge.shader = LinearGradient(
            0f, 0f, band, 0f,
            Color.argb(153, 150, 158, 175), Color.TRANSPARENT, Shader.TileMode.CLAMP,
        )
        bottomEdge.shader = LinearGradient(
            0f, h - band, 0f, h,
            Color.TRANSPARENT, Color.argb(242, 255, 255, 255), Shader.TileMode.CLAMP,
        )
        rightEdge.shader = LinearGradient(
            w - band, 0f, w, 0f,
            Color.TRANSPARENT, Color.argb(242, 255, 255, 255), Shader.TileMode.CLAMP,
        )

        canvas.drawRoundRect(rect, r, r, fill)
        clip.reset()
        clip.addRoundRect(rect, r, r, Path.Direction.CW)
        canvas.save()
        canvas.clipPath(clip)
        canvas.drawRect(0f, 0f, w, band, topEdge)
        canvas.drawRect(0f, 0f, band, h, leftEdge)
        canvas.drawRect(0f, h - band, w, h, bottomEdge)
        canvas.drawRect(w - band, 0f, w, h, rightEdge)
        canvas.restore()
    }
}
