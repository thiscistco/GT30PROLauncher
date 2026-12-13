package com.gt30pro.icons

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
 * Tile ikon CEMBUNG ala kit neumorphism (dipakai bersama :app & :iconpack): #EBECF0, radius 2mm, dengan DUA bayangan
 * lembut diagonal (cahaya dari kiri-atas): shadow gelap ke kanan-bawah .45mm/.9mm blur
 * + highlight putih ke kiri-atas .2mm/.5mm blur. Bounds view lebih besar dari wadah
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
        color = Color.argb(128, 80, 86, 100)
        maskFilter = BlurMaskFilter(mm(0.9f), BlurMaskFilter.Blur.NORMAL)
    }
    private val highlight = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(242, 255, 255, 255)
        maskFilter = BlurMaskFilter(mm(0.5f), BlurMaskFilter.Blur.NORMAL)
    }
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#EBECF0")
    }
    /** Garis pemisah tipis: membuat tile #EBECF0 terbaca di atas latar #EBECF0 (App Drawer / halaman IkonGT). */
    private val separator = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        color = Color.argb(153, 133, 140, 157) // ~60% #858C9D
        strokeWidth = dp(1.1f)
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
        val r = if (round) size / 2f else mm(2f)
        val tile = RectF(p, p, p + size, p + size)
        // shadow gelap diagonal ke kanan-bawah .45mm (blur .9mm)
        canvas.drawRoundRect(
            RectF(tile.left + mm(0.45f), tile.top + mm(0.45f), tile.right + mm(0.45f), tile.bottom + mm(0.45f)),
            r, r, shadow,
        )
        // highlight putih diagonal ke kiri-atas .2mm (blur .5mm)
        canvas.drawRoundRect(
            RectF(tile.left - mm(0.2f), tile.top - mm(0.2f), tile.right - mm(0.2f), tile.bottom - mm(0.2f)),
            r, r, highlight,
        )
        // fill
        canvas.drawRoundRect(tile, r, r, fill)
        // garis pemisah tipis di atas fill (glyph tetap digambar di atas garis)
        canvas.drawRoundRect(tile, r, r, separator)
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
