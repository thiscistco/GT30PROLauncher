package com.gt30pro.launcher

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import android.util.AttributeSet
import android.view.View
import java.util.Calendar
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sign
import kotlin.math.pow

/**
 * Neumorphic analog clock: raised dual-shadow SQUIRCLE dial (super-ellipse),
 * inset face, dotted minute ring and a copper sweep second hand.
 */
class AnalogClockView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : View(context, attrs, defStyleAttr) {

    private val facePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val tickPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val handPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG)

    private val faceColor = Color.parseColor("#F2F3F7")
    private val dialInner = Color.parseColor("#F5F6F9")
    private val dialEdge = Color.parseColor("#E6E7ED")
    private val dark = Color.parseColor("#2B2F36")
    private val accent = Color.parseColor("#B5765F")

    init {
        // Blurred neumorphic shadows require a software layer.
        setLayerType(LAYER_TYPE_SOFTWARE, null)
        contentDescription = "Jam analog"
    }

    override fun onDraw(canvas: Canvas) {
        val size = min(width, height).toFloat()
        if (size <= 0f) return
        val cx = width / 2f
        val cy = height / 2f
        val radius = size * 0.44f

        // 1) Raised squircle face: dark shadow low, light highlight high (soft UI).
        facePaint.style = Paint.Style.FILL
        facePaint.color = faceColor
        facePaint.setShadowLayer(radius * 0.15f, 0f, radius * 0.075f, 0x739AA5B1.toInt())
        canvas.drawPath(superellipsePath(cx, cy, radius, radius), facePaint)
        facePaint.setShadowLayer(radius * 0.15f, 0f, -radius * 0.060f, 0xE6FFFFFF.toInt())
        canvas.drawPath(superellipsePath(cx, cy, radius, radius), facePaint)
        facePaint.clearShadowLayer()

        // 2) Inset inner dial (slightly concave) — squircle too.
        facePaint.shader = RadialGradient(
            cx, cy, radius,
            intArrayOf(dialInner, dialEdge),
            floatArrayOf(0.55f, 1f),
            Shader.TileMode.CLAMP,
        )
        canvas.drawPath(superellipsePath(cx, cy, radius * 0.88f, radius * 0.88f), facePaint)
        facePaint.shader = null

        // Subtle inset rim light along the top edge of the well.
        ringPaint.style = Paint.Style.STROKE
        ringPaint.strokeWidth = size * 0.006f
        ringPaint.strokeCap = Paint.Cap.ROUND
        ringPaint.color = 0xB3FFFFFF.toInt()
        canvas.drawPath(
            superellipsePath(cx, cy, radius * 0.83f, radius * 0.83f, tStart = rad(200.0), tEnd = rad(340.0)),
            ringPaint,
        )

        // 3) Dotted minute ring + bolder hour ticks.
        val tickOuter = radius * 0.80f
        for (i in 0 until 60) {
            val major = i % 5 == 0
            val tickInner = tickOuter - if (major) radius * 0.090f else radius * 0.040f
            val angle = Math.toRadians(i * 6.0 - 90.0)
            val cosA = cos(angle).toFloat()
            val sinA = sin(angle).toFloat()
            tickPaint.style = Paint.Style.STROKE
            tickPaint.strokeCap = Paint.Cap.ROUND
            tickPaint.strokeWidth = if (major) size * 0.016f else size * 0.0072f
            tickPaint.color = if (major) 0xD92B2F36.toInt() else 0x592B2F36.toInt()
            canvas.drawLine(
                cx + cosA * tickInner, cy + sinA * tickInner,
                cx + cosA * tickOuter, cy + sinA * tickOuter,
                tickPaint,
            )
        }
        // Copper dot at 12 o'clock.
        dotPaint.style = Paint.Style.FILL
        dotPaint.color = accent
        canvas.drawCircle(cx, cy - radius * 0.685f, size * 0.014f, dotPaint)

        // 4) Hands with a smooth sweeping second hand.
        val now = Calendar.getInstance()
        val millis = now.get(Calendar.MILLISECOND)
        val second = now.get(Calendar.SECOND) + millis / 1000f
        val minute = now.get(Calendar.MINUTE) + second / 60f
        val hour = (now.get(Calendar.HOUR) % 12) + minute / 60f

        drawHand(canvas, cx, cy, Math.toRadians(hour * 30.0 - 90.0), radius * 0.42f, dark, size * 0.038f)
        drawHand(canvas, cx, cy, Math.toRadians(minute * 6.0 - 90.0), radius * 0.65f, dark, size * 0.024f)

        val sAngle = Math.toRadians(second * 6.0 - 90.0)
        val sCos = cos(sAngle).toFloat()
        val sSin = sin(sAngle).toFloat()
        handPaint.style = Paint.Style.STROKE
        handPaint.strokeCap = Paint.Cap.ROUND
        handPaint.color = accent
        handPaint.strokeWidth = size * 0.011f
        canvas.drawLine(
            cx - sCos * radius * 0.17f, cy - sSin * radius * 0.17f,
            cx + sCos * radius * 0.72f, cy + sSin * radius * 0.72f,
            handPaint,
        )
        // Copper counterweight dot on the second hand tail.
        dotPaint.color = accent
        canvas.drawCircle(cx - sCos * radius * 0.17f, cy - sSin * radius * 0.17f, size * 0.012f, dotPaint)

        // 5) Center cap: dark base + copper pin.
        dotPaint.color = dark
        canvas.drawCircle(cx, cy, size * 0.030f, dotPaint)
        dotPaint.color = accent
        canvas.drawCircle(cx, cy, size * 0.014f, dotPaint)

        if (!isInEditMode) postOnAnimation { invalidate() }
    }

    private fun rad(deg: Double): Float = (deg * PI / 180.0).toFloat()

    /**
     * Super-ellipse (squircle) path: |x/a|^n + |y/b|^n = 1. Sudut t diukur
     * searah jarum jam dari sumbu +X (y ke bawah), kompatibel dengan sudut
     * Android Canvas. n=4.5 = squircle khas.
     */
    private fun superellipsePath(
        cx: Float, cy: Float, a: Float, b: Float,
        n: Float = 4.5f,
        tStart: Float = 0f,
        tEnd: Float = (2f * PI).toFloat(),
    ): Path {
        val path = Path()
        val exp = 2f / n
        val fullLoop = tEnd - tStart >= (2f * PI).toFloat() - 1e-4f
        val steps = 96
        for (i in 0..steps) {
            val t = tStart + (tEnd - tStart) * i / steps
            val c = cos(t)
            val s = sin(t)
            val x = cx + a * sign(c) * kotlin.math.abs(c).pow(exp)
            val y = cy + b * sign(s) * kotlin.math.abs(s).pow(exp)
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        if (fullLoop) path.close()
        return path
    }

    private fun drawHand(
        canvas: Canvas, cx: Float, cy: Float, angleRad: Double,
        length: Float, color: Int, width: Float,
    ) {
        val cosA = cos(angleRad).toFloat()
        val sinA = sin(angleRad).toFloat()
        handPaint.style = Paint.Style.STROKE
        handPaint.strokeCap = Paint.Cap.ROUND
        handPaint.color = color
        handPaint.strokeWidth = width
        // Short tail behind center for a balanced hand.
        canvas.drawLine(
            cx - cosA * length * 0.16f, cy - sinA * length * 0.16f,
            cx + cosA * length, cy + sinA * length,
            handPaint,
        )
    }
}
