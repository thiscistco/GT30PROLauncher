package com.gt30pro.launcher

import android.content.Context
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View

/**
 * Searchbar ala kit neumorphism (Opsi 2, v1.98 — diminta pengguna):
 * pil RAISED tipis — ring luar #F7F8FC dengan bayangan periwinkle tipis kanan-bawah
 * + glow putih kiri-atas (bingkai lebih tipis dari ring switch), di dalamnya channel
 * CEKUNG (#DBDEE8, identik track switch) dengan inset gaussian seperti biasa:
 * gelap sepanjang tepi ATAS + highlight tepi BAWAH, ter-offset vertikal saja.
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

    // ring RAISED (#F7F8FC) — shadow & glow identik dengan ring switch (v1.99); tebal ring tetap 0.55mm
    private val pRingShadow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(153, 139, 148, 180)   // periwinkle, alpha .6 — sama dengan switch pRingShadow
        maskFilter = BlurMaskFilter(mm(1.3f), BlurMaskFilter.Blur.NORMAL)
    }
    private val pRingGlow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(115, 255, 255, 255)   // glow putih, alpha .45 — sama dengan switch pRingGlow
        maskFilter = BlurMaskFilter(mm(1.1f), BlurMaskFilter.Blur.NORMAL)
    }
    private val pRing = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#F7F8FC") }
    // channel CEKUNG: isi #DBDEE8 (identik track switch OFF)
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#DBDEE8") }
    private val darkInset = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(102, 139, 148, 180)   // identik ToggleView pInsetDark (alpha .4)
        style = Paint.Style.STROKE
        strokeWidth = mm(1.3f)                   // identik switch (stroke 1.3mm)
        maskFilter = BlurMaskFilter(mm(1.2f), BlurMaskFilter.Blur.NORMAL)
    }
    private val lightInset = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(178, 255, 255, 255)   // identik ToggleView pInsetLight (alpha .7)
        style = Paint.Style.STROKE
        strokeWidth = mm(1.3f)                   // identik switch (stroke 1.3mm)
        maskFilter = BlurMaskFilter(mm(1.2f), BlurMaskFilter.Blur.NORMAL)
    }
    private val clip = Path()

    private fun dp(v: Float): Float = v * resources.displayMetrics.density
    private fun mm(v: Float): Float = dp(v * 6.3f)

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return
        // View SENGAJA lebih besar dari area visual (margin negatif di XML): software layer
        // meng-clip drawing ke bounds view — shadow harus muat DI DALAMNYA.
        val horPad = mm(2.3f)    // muat shadow ring .9mm + blur 1.3mm (13.9dp)
        val trackH = dp(47.25f).toFloat()   // area visual ring tetap 7.5mm
        val ringPad = mm(0.55f)  // tebal ring RAISED — lebih tipis dari ring switch (0.85mm)
        val d = mm(0.7f)         // offset inset channel — identik dOff switch (0.7mm)
        val top = (h - trackH) / 2f
        val rFull = trackH / 2f

        // ---- ring RAISED tipis (shadow kanan-bawah + glow kiri-atas + ring fill) ----
        val ringRect = RectF(horPad, top, w - horPad, top + trackH)
        canvas.drawRoundRect(
            RectF(ringRect.left + mm(0.9f), ringRect.top + mm(0.9f), ringRect.right + mm(0.9f), ringRect.bottom + mm(0.9f)),
            rFull, rFull, pRingShadow,
        )
        canvas.drawRoundRect(
            RectF(ringRect.left - mm(0.6f), ringRect.top - mm(0.6f), ringRect.right - mm(0.6f), ringRect.bottom - mm(0.6f)),
            rFull, rFull, pRingGlow,
        )
        canvas.drawRoundRect(ringRect, rFull, rFull, pRing)

        // ---- channel CEKUNG (mengikuti ringRect, bukan seluruh bounds view!) ----
        val rect = RectF(ringRect.left + ringPad, ringRect.top + ringPad,
                         ringRect.right - ringPad, ringRect.bottom - ringPad)
        val r = rect.height() / 2f
        canvas.drawRoundRect(rect, r, r, fill)
        clip.reset()
        clip.addRoundRect(rect, r, r, Path.Direction.CW)
        canvas.save()
        canvas.clipPath(clip)
        // inset gelap sepanjang tepi atas (stroke ter-offset ke bawah, dipotong clip)
        canvas.drawRoundRect(RectF(rect.left, rect.top + d, rect.right, rect.bottom + d), r, r, darkInset)
        // inset terang sepanjang tepi bawah (stroke ter-offset ke atas)
        canvas.drawRoundRect(RectF(rect.left, rect.top - d, rect.right, rect.bottom - d), r, r, lightInset)
        // inset penuh DIAGONAL (saran v1.106, khusus searchbar): sisi kiri gelap, sisi kanan cerah —
        // sudut kiri-atas gelap menyambung, sudut kanan-bawah cerah menyambung (cahaya dari kiri-atas)
        canvas.drawRoundRect(RectF(rect.left + d, rect.top, rect.right + d, rect.bottom), r, r, darkInset)
        canvas.drawRoundRect(RectF(rect.left - d, rect.top, rect.right - d, rect.bottom), r, r, lightInset)
        canvas.restore()
    }
}
