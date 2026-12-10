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
 * Bingkai toggle RAISED + channel CEKUNG (identik bingkai switch Super App dan
 * bingkai jendela jam digital di dial): ring stadium #F7F8FC dengan dual shadow
 * (gelap bawah-kanan, glow putih atas-kiri) + channel #DBDEE8 dengan shadow
 * dalam (tepi atas gelap, tepi bawah terang). Dipakai sebagai lapisan bawah
 * toolbar "Alat jam" di halaman JamGT.
 */
class ToggleFrameView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null, defStyleAttr: Int = 0,
) : View(context, attrs, defStyleAttr) {

    private val pRingShadow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(153, 139, 148, 180)
        maskFilter = BlurMaskFilter(dp(1.3f), BlurMaskFilter.Blur.NORMAL)
    }
    private val pRingGlow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(115, 255, 255, 255)
        maskFilter = BlurMaskFilter(dp(1.1f), BlurMaskFilter.Blur.NORMAL)
    }
    private val pRing = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#F7F8FC") }
    private val pTrack = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#DBDEE8") }
    private val pInsetDark = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(96, 139, 148, 180)
        style = Paint.Style.STROKE
        strokeWidth = dp(0.72f)
        maskFilter = BlurMaskFilter(dp(0.7f), BlurMaskFilter.Blur.NORMAL)
    }
    private val pInsetLight = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(180, 255, 255, 255)
        style = Paint.Style.STROKE
        strokeWidth = dp(0.72f)
        maskFilter = BlurMaskFilter(dp(0.7f), BlurMaskFilter.Blur.NORMAL)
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
        val r = h / 2f
        val ring = RectF(0f, 0f, w, h)
        // ring RAISED: shadow gelap (bawah-kanan) + glow putih (atas-kiri) + isian
        canvas.drawRoundRect(
            RectF(ring.left + dp(0.9f), ring.top + dp(1.0f), ring.right + dp(0.9f), ring.bottom + dp(1.0f)),
            r, r, pRingShadow,
        )
        canvas.drawRoundRect(
            RectF(ring.left - dp(0.6f), ring.top - dp(0.65f), ring.right - dp(0.6f), ring.bottom - dp(0.65f)),
            r, r, pRingGlow,
        )
        canvas.drawRoundRect(ring, r, r, pRing)
        // channel CEKUNG: isian + shadow dalam (tepi atas gelap / tepi bawah terang)
        val ri = dp(0.55f)
        val channel = RectF(ring.left + ri, ring.top + ri, ring.right - ri, ring.bottom - ri)
        val cr = channel.height() / 2f
        canvas.drawRoundRect(channel, cr, cr, pTrack)
        clip.reset()
        clip.addRoundRect(channel, cr, cr, Path.Direction.CW)
        canvas.save()
        canvas.clipPath(clip)
        val dOff = dp(0.45f)
        canvas.drawRoundRect(
            RectF(channel.left, channel.top + dOff, channel.right, channel.bottom + dOff),
            cr, cr, pInsetDark,
        )
        canvas.drawRoundRect(
            RectF(channel.left, channel.top - dOff, channel.right, channel.bottom - dOff),
            cr, cr, pInsetLight,
        )
        canvas.restore()
    }
}
