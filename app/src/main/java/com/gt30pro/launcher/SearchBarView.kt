package com.gt30pro.launcher

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.BlurMaskFilter
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View

/**
 * Searchbar CEKUNG ala kit referensi (gambar bbca9a4f): alur (groove)
 * menyatu dengan latar — isi sama persis dengan bodi, kedalaman hanya
 * dari inset gaussian: gelap sepanjang tepi ATAS (cahaya dari atas) +
 * highlight sepanjang tepi BAWAH, ter-offset vertikal saja.
 * Tinggi 7.5 mm, ujung penuh membulat.
 */
class SearchBarView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null, defStyleAttr: Int = 0,
) : View(context, attrs, defStyleAttr) {

    init {
        // BlurMaskFilter hanya bekerja di software layer — tanpanya inset gaussian
        // tercetak sebagai band keras (inilah penyebab tampilan groove terlihat "hard")
        setLayerType(LAYER_TYPE_SOFTWARE, null)
    }

    // isi sama dengan latar layar — alur hanya didefinisikan inner shadow
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#EBECF0") }
    private val darkInset = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(120, 150, 158, 178)   // puncak bayangan ~#969EB2
        style = Paint.Style.STROKE
        strokeWidth = mm(1.5f)
        maskFilter = BlurMaskFilter(mm(1.6f), BlurMaskFilter.Blur.NORMAL)
    }
    private val lightInset = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(242, 255, 255, 255)
        style = Paint.Style.STROKE
        strokeWidth = mm(1.7f)
        maskFilter = BlurMaskFilter(mm(1.6f), BlurMaskFilter.Blur.NORMAL)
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
        val d = mm(0.85f)  // offset inset (vertikal saja, cahaya dari atas)

        canvas.drawRoundRect(rect, r, r, fill)
        clip.reset()
        clip.addRoundRect(rect, r, r, Path.Direction.CW)
        canvas.save()
        canvas.clipPath(clip)
        // inset gelap sepanjang tepi atas (stroke ter-offset ke bawah, dipotong clip)
        canvas.drawRoundRect(RectF(0f, d, w, h + d), r, r, darkInset)
        // inset terang sepanjang tepi bawah (stroke ter-offset ke atas)
        canvas.drawRoundRect(RectF(0f, -d, w, h - d), r, r, lightInset)
        canvas.restore()
    }
}
