package com.gt30pro.launcher

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View

/**
 * Slider kit neumorphism (Pengaturan → Island → TAMPILAN): kanal CEKUNG
 * (tepi atas gelap, bawah terang) + isi oranye sampai posisi knob +
 * knob putih RAISED dengan bayangan lembut. Digambar langsung di Canvas
 * (menggantikan SeekBar layer-list, yang tidak merender isian di perangkat).
 *
 * Pemakaian: set `max` & `progress` dari kode, pasang `onProgressChanged`.
 */
class NeumorphicSeekView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : View(context, attrs, defStyleAttr) {

    /** Skala minimum bar (dipakai mis. slider posisi horizontal). */
    var min: Int = 0
        set(value) {
            field = value
            if (max < field + 1) max = field + 1
            progress = progress.coerceIn(field, max)
            invalidate()
        }

    /** Skala maksimum bar (> min). */
    var max: Int = 100
        set(value) {
            field = value.coerceAtLeast(min + 1)
            progress = progress.coerceIn(min, field)
            invalidate()
        }

    /** Nilai saat ini (min..max). */
    var progress: Int = 0
        set(value) {
            val v = value.coerceIn(min, max)
            if (v == field) return
            field = v
            invalidate()
            onProgressChanged?.invoke(v, dragging)
        }

    /** Dipanggil pada tiap perubahan nilai; `fromUser` = true saat jari menggeser. */
    var onProgressChanged: ((progress: Int, fromUser: Boolean) -> Unit)? = null

    /** Set nilai tanpa callback (mis. saat memuat preferensi). */
    fun setProgressSilently(value: Int) {
        val keep = onProgressChanged
        onProgressChanged = null
        progress = value
        onProgressChanged = keep
    }

    private var dragging = false

    private fun dp(v: Float): Float = v * resources.displayMetrics.density

    private val trackTopColor = Color.parseColor("#D2D3DA")
    private val trackBottomColor = Color.parseColor("#F5F6FA")
    private val fillTopColor = Color.parseColor("#EC9A5A")
    private val fillBottomColor = Color.parseColor("#DC834E")

    private val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(77, 0x2E, 0x2A, 0x33)
        maskFilter = BlurMaskFilter(dp(3.2f), BlurMaskFilter.Blur.NORMAL)
    }
    private val knobPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val knobStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        color = Color.parseColor("#DFDFE6")
        strokeWidth = dp(1f)
    }
    private val lineDarkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(150, 0xA9, 0xAA, 0xB4)
        strokeWidth = dp(1.1f)
    }
    private val lineLitePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(230, 0xFF, 0xFF, 0xFF)
        strokeWidth = dp(1.1f)
    }
    private val clipPath = Path()

    init {
        isClickable = true
        isFocusable = true
        setLayerType(LAYER_TYPE_SOFTWARE, null)
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val h = (dp(30f) + 0.5f).toInt()
        val w = when (MeasureSpec.getMode(widthMeasureSpec)) {
            MeasureSpec.EXACTLY -> MeasureSpec.getSize(widthMeasureSpec)
            MeasureSpec.AT_MOST -> MeasureSpec.getSize(widthMeasureSpec)
            else -> dp(240f).toInt()
        }
        setMeasuredDimension(w, h)
    }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f) return
        val cy = h / 2f
        val trackH = dp(12f)
        val r = trackH / 2f
        val track = RectF(0f, cy - r, w, cy + r)
        val range = (max - min).toFloat()
        val frac = if (range > 0f) (progress - min) / range else 0f

        // kanal cekung (gradient vertikal: gelap atas → terang bawah)
        trackPaint.shader = LinearGradient(
            0f, track.top, 0f, track.bottom,
            trackTopColor, trackBottomColor, Shader.TileMode.CLAMP,
        )
        canvas.drawRoundRect(track, r, r, trackPaint)

        // garis dalam atas (gelap) & bawah (terang) + isi oranye — semua di-clip ke kanal
        canvas.save()
        clipPath.reset()
        clipPath.addRoundRect(track, r, r, Path.Direction.CW)
        canvas.clipPath(clipPath)
        canvas.drawLine(track.left, track.top + dp(0.55f), track.right, track.top + dp(0.55f), lineDarkPaint)
        canvas.drawLine(track.left, track.bottom - dp(0.55f), track.right, track.bottom - dp(0.55f), lineLitePaint)
        if (frac > 0f) {
            fillPaint.shader = LinearGradient(
                0f, track.top, 0f, track.bottom,
                fillTopColor, fillBottomColor, Shader.TileMode.CLAMP,
            )
            val fillInset = dp(1.4f)
            canvas.drawRect(
                RectF(track.left, track.top + fillInset, track.left + frac * w, track.bottom - fillInset),
                fillPaint,
            )
        }
        canvas.restore()

        // knob putih raised + bayangan offset
        val knobR = dp(12f)
        val kx = (frac * w).coerceIn(knobR * 0.6f, w - knobR * 0.6f)
        canvas.drawCircle(kx + dp(1.1f), cy + dp(2.3f), knobR, shadowPaint)
        knobPaint.shader = LinearGradient(
            0f, cy - knobR, 0f, cy + knobR,
            Color.WHITE, Color.parseColor("#ECECF1"), Shader.TileMode.CLAMP,
        )
        canvas.drawCircle(kx, cy, knobR, knobPaint)
        canvas.drawCircle(kx, cy, knobR - knobStrokePaint.strokeWidth / 2f, knobStrokePaint)
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                dragging = true
                parent?.requestDisallowInterceptTouchEvent(true)
                updateFromX(event.x)
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                updateFromX(event.x)
                return true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                dragging = false
                parent?.requestDisallowInterceptTouchEvent(false)
                onProgressChanged?.invoke(progress, true)
                performClick()
                return true
            }
        }
        return true
    }

    override fun performClick(): Boolean = super.performClick()

    private fun updateFromX(x: Float) {
        val w = width.toFloat()
        if (w <= 0f) return
        progress = (min + (x / w) * (max - min)).toInt().coerceIn(min, max)
    }
}
