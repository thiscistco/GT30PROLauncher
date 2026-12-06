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
 * Tile ikon raised ala pratinjau: #EBECF0, radius 1.33mm, dengan DUA bayangan
 * lembut (shadow gelap lurus ke bawah .3mm/.6mm blur + highlight putih
 * lurus ke atas .13mm/.33mm blur). Bounds view lebih besar dari wadah visual
 * (padding internal = ruang bayangan) sehingga bayangan tidak terpotong.
 * Ukuran wadah tetap 5 mm (31.5 dp); `round` membuatnya lingkaran penuh
 * (tombol cari) dan `glyphScale` mengatur porsi ikon di dalam tile.
 */
class SoftTileView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
    private var iconRes: Int = 0,
) : View(context, attrs, defStyleAttr) {

    private var glyph: Drawable? = null
    /** Lingkaran penuh (tombol cari). Default false = persegi membulat. */
    var round: Boolean = false
        set(value) { field = value; invalidate() }
    /** Porsi ikon terhadap tile (1.05 = bleed, 0.52 = ikon tombol cari). */
    var glyphScale: Float = 1.05f
        set(value) { field = value; invalidate() }
    private val pad get() = mm(1.33f)

    private val shadow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(128, 80, 86, 100)
        maskFilter = BlurMaskFilter(mm(0.6f), BlurMaskFilter.Blur.NORMAL)
    }
    private val highlight = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(242, 255, 255, 255)
        maskFilter = BlurMaskFilter(mm(0.33f), BlurMaskFilter.Blur.NORMAL)
    }
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#EBECF0")
    }

    init {
        setLayerType(LAYER_TYPE_SOFTWARE, null)
        if (iconRes != 0) glyph = context.resources.getDrawable(iconRes, context.theme)
    }

    private fun dp(v: Float): Float = v * resources.displayMetrics.density
    private fun mm(v: Float): Float = dp(v * 6.3f)

    fun setGlyph(resId: Int) {
        glyph = context.resources.getDrawable(resId, context.theme)
        invalidate()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val s = (mm(5f) + 2 * pad).toInt()
        setMeasuredDimension(s, s)
    }

    override fun onDraw(canvas: Canvas) {
        val p = pad
        val size = width.toFloat() - 2 * p
        val r = if (round) size / 2f else mm(1.33f)
        val tile = RectF(p, p, p + size, p + size)
        // shadow gelap lurus ke bawah .3mm (blur .6mm)
        canvas.drawRoundRect(
            RectF(tile.left, tile.top + mm(0.3f), tile.right, tile.bottom + mm(0.3f)),
            r, r, shadow,
        )
        // highlight putih lurus ke atas .13mm (blur .33mm)
        canvas.drawRoundRect(
            RectF(tile.left, tile.top - mm(0.13f), tile.right, tile.bottom - mm(0.13f)),
            r, r, highlight,
        )
        // fill
        canvas.drawRoundRect(tile, r, r, fill)
        // glyph di atas tile (porsi glyphScale)
        glyph?.let {
            val inset = size * (1f - glyphScale) / 2f
            it.setBounds(
                (tile.left + inset).toInt(), (tile.top + inset).toInt(),
                (tile.right - inset).toInt(), (tile.bottom - inset).toInt(),
            )
            it.draw(canvas)
        }
    }
}
