package com.gt30pro.launcher

import android.content.Context
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.drawable.Drawable
import android.util.AttributeSet
import android.view.View

/**
 * Tile ikon raised ala pratinjau: #EBECF0, radius 2mm, dengan DUA bayangan
 * lembut (shadow gelap lurus ke bawah .45mm/.9mm blur + highlight putih
 * lurus ke atas .2mm/.5mm blur). Bounds view lebih besar dari wadah visual
 * (padding internal = ruang bayangan) sehingga bayangan tidak terpotong.
 * Ukuran wadah tetap 47.25 dp = 7.5 mm.
 */
class SoftTileView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
    private var iconRes: Int = 0,
) : View(context, attrs, defStyleAttr) {

    private var glyph: Drawable? = null
    private val pad get() = dp(7f)

    private val shadow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(128, 80, 86, 100)
        maskFilter = BlurMaskFilter(dp(3.4f), BlurMaskFilter.Blur.NORMAL)
    }
    private val highlight = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(242, 255, 255, 255)
        maskFilter = BlurMaskFilter(dp(1.9f), BlurMaskFilter.Blur.NORMAL)
    }
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#EBECF0")
    }

    init {
        setLayerType(LAYER_TYPE_SOFTWARE, null)
        if (iconRes != 0) glyph = context.resources.getDrawable(iconRes, context.theme)
    }

    private fun dp(v: Float): Float = v * resources.displayMetrics.density

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val s = (dp(47.25f) + 2 * pad).toInt()
        setMeasuredDimension(s, s)
    }

    override fun onDraw(canvas: Canvas) {
        val p = pad
        val size = width.toFloat() - 2 * p
        val r = dp(7.56f)
        val tile = RectF(p, p, p + size, p + size)
        // shadow gelap (lurus ke bawah .45mm ≈ 1.7dp, blur .9mm ≈ 3.4dp)
        canvas.drawRoundRect(
            RectF(tile.left, tile.top + dp(1.7f), tile.right, tile.bottom + dp(1.7f)),
            r, r, shadow,
        )
        // highlight putih (lurus ke atas .2mm ≈ 0.8dp, blur .5mm ≈ 1.9dp)
        canvas.drawRoundRect(
            RectF(tile.left, tile.top - dp(0.8f), tile.right, tile.bottom - dp(0.8f)),
            r, r, highlight,
        )
        // fill
        canvas.drawRoundRect(tile, r, r, fill)
        // glyph full-bleed di atas tile
        glyph?.let {
            it.setBounds(tile.left.toInt(), tile.top.toInt(), tile.right.toInt(), tile.bottom.toInt())
            it.draw(canvas)
        }
    }
}
