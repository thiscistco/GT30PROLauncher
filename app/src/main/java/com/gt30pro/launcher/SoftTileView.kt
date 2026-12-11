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
 * Tile ikon CEMBUNG ala kit neumorphism (gaya referensi ikon): ubin hampir putih
 * #F5F6FA, radius 3.6mm (lebih besar), dengan DUA bayangan lembut diagonal (cahaya
 * dari kiri-atas): shadow gelap ke kanan-bawah .5mm/1.15mm blur
 * + highlight putih ke kiri-atas .25mm/.75mm blur. Bounds view lebih besar dari wadah
 * visual (padding internal = ruang bayangan) sehingga bayangan tidak terpotong.
 * Ukuran wadah tetap 47.25 dp = 7.5 mm; `round` membuatnya lingkaran penuh
 * (tombol cari) dan `glyphScale` porsi ikon di dalam tile (default 0.5 = 50%).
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
    /** Porsi ikon terhadap tile (kit: glyph selalu 50%). */
    var glyphScale: Float = 0.5f
        set(value) { field = value; invalidate() }
    private val pad get() = mm(1.6f)

    private val shadow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(105, 85, 92, 112)
        maskFilter = BlurMaskFilter(mm(1.15f), BlurMaskFilter.Blur.NORMAL)
    }
    private val highlight = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(235, 255, 255, 255)
        maskFilter = BlurMaskFilter(mm(0.75f), BlurMaskFilter.Blur.NORMAL)
    }
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#F5F6FA")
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

    fun setGlyphDrawable(drawable: Drawable?) {
        glyph = drawable
        invalidate()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val s = (dp(47.25f) + 2 * pad).toInt()
        setMeasuredDimension(s, s)
    }

    override fun onDraw(canvas: Canvas) {
        val p = pad
        val size = width.toFloat() - 2 * p
        val r = if (round) size / 2f else mm(3.6f)
        val tile = RectF(p, p, p + size, p + size)
        // shadow gelap diagonal ke kanan-bawah .45mm (blur .9mm)
        canvas.drawRoundRect(
            RectF(tile.left + mm(0.5f), tile.top + mm(0.5f), tile.right + mm(0.5f), tile.bottom + mm(0.5f)),
            r, r, shadow,
        )
        // highlight putih diagonal ke kiri-atas .2mm (blur .5mm)
        canvas.drawRoundRect(
            RectF(tile.left - mm(0.25f), tile.top - mm(0.25f), tile.right - mm(0.25f), tile.bottom - mm(0.25f)),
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
