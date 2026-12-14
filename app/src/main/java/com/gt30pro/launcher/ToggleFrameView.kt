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
 * Bingkai toggle RAISED + interior CEMBUNG (selaras referensi tab bar & halaman penuh:
 * ring stadium putih mengambang, isi #EEF0F5 nyaris putih, highlight di TEPI ATAS dan
 * bayangan lembut di TEPI BAWAH = kesan cembung). Dipakai sebagai lapisan bawah
 * toolbar "Alat jam" di halaman GTclock.
 */
class ToggleFrameView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null, defStyleAttr: Int = 0,
) : View(context, attrs, defStyleAttr) {

    private val pRingShadow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(115, 154, 165, 177)
        maskFilter = BlurMaskFilter(dp(3.2f), BlurMaskFilter.Blur.NORMAL)
    }
    private val pRingGlow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(230, 255, 255, 255)
        maskFilter = BlurMaskFilter(dp(2.6f), BlurMaskFilter.Blur.NORMAL)
    }
    private val pRing = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#F7F8FC") }
    private val pTrack = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#EEF0F5") }
    private val pInsetDark = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(77, 139, 148, 180)
        style = Paint.Style.STROKE
        strokeWidth = dp(1.6f)
        maskFilter = BlurMaskFilter(dp(1.5f), BlurMaskFilter.Blur.NORMAL)
    }
    private val pInsetLight = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(242, 255, 255, 255)
        style = Paint.Style.STROKE
        strokeWidth = dp(1.6f)
        maskFilter = BlurMaskFilter(dp(1.5f), BlurMaskFilter.Blur.NORMAL)
    }
    private val clip = Path()

    private fun dp(v: Float): Float = v * resources.displayMetrics.density

    init {
        setLayerType(LAYER_TYPE_SOFTWARE, null) // BlurMaskFilter wajib software layer
        background = null
        stateListAnimator = null
        isClickable = false
    }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return
        // kanvas lebih besar dari ring (inset 6dp) agar shadow/glow blur tidak terpotong
        val inset = dp(6f)
        val ring = RectF(inset, inset, w - inset, h - inset)
        val r = ring.height() / 2f
        // ring RAISED: shadow gelap (bawah-kanan) + glow putih (atas-kiri) + isian
        canvas.drawRoundRect(
            RectF(ring.left, ring.top + dp(1.6f), ring.right, ring.bottom + dp(1.6f)),
            r, r, pRingShadow,
        )
        canvas.drawRoundRect(
            RectF(ring.left, ring.top - dp(1.2f), ring.right, ring.bottom - dp(1.2f)),
            r, r, pRingGlow,
        )
        canvas.drawRoundRect(ring, r, r, pRing)
        // interior CEMBUNG: isian terang + highlight tepi atas + shadow lembut tepi bawah
        val ri = dp(3.0f)
        val channel = RectF(ring.left + ri, ring.top + ri, ring.right - ri, ring.bottom - ri)
        val cr = channel.height() / 2f
        canvas.drawRoundRect(channel, cr, cr, pTrack)
        clip.reset()
        clip.addRoundRect(channel, cr, cr, Path.Direction.CW)
        canvas.save()
        canvas.clipPath(clip)
        val dOff = dp(1.6f)
        canvas.drawRoundRect(
            RectF(channel.left, channel.top + dOff, channel.right, channel.bottom + dOff),
            cr, cr, pInsetLight,
        )
        canvas.drawRoundRect(
            RectF(channel.left, channel.top - dOff, channel.right, channel.bottom - dOff),
            cr, cr, pInsetDark,
        )
        canvas.restore()
    }
}
