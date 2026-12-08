package com.gt30pro.launcher

import android.content.Context
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.os.Handler
import android.os.Looper
import android.util.AttributeSet
import android.view.View
import kotlin.math.sin
import kotlin.random.Random

/**
 * Tampilan gelombang suara voice typing: deretan batang vertikal yang berdenyut
 * mengikuti amplitudo input mikrofon (via SpeechRecognizer.onRmsChanged) dengan
 * fase per-batang acak — mengekspresikan nada/intonasi tuturan.
 *
 * Catatan: onRmsChanged hanya menyediakan volume (dB), bukan frekuensi fundamental
 * sejati; pola antar-batang dibuat menyerupai siluet gelombang bicara.
 */
class VoiceWaveView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : View(context, attrs) {

    private val barCount = 26
    private val heights = FloatArray(barCount) { 0.08f }
    private val phase = FloatArray(barCount) { Random.nextFloat() * 6.283f }
    private val speed = FloatArray(barCount) { 0.55f + Random.nextFloat() * 0.8f }
    private val anchor = FloatArray(barCount) { 0.5f + Random.nextFloat() * 0.5f }
    private var level = 0.08f
    private var tick = 0f
    private var animating = false

    private val barPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rect = RectF()
    private var shader: LinearGradient? = null
    private val loopHandler = Handler(Looper.getMainLooper())

    private val loop = object : Runnable {
        override fun run() {
            if (!animating) return
            tick += 0.11f + level * 0.22f
            for (i in 0 until barCount) {
                val wobble = 0.32f + 0.68f * (0.5f + 0.5f * sin(tick * speed[i] + phase[i]))
                val targetH = (level * anchor[i] * wobble + 0.07f).coerceIn(0.07f, 1f)
                heights[i] += (targetH - heights[i]) * 0.22f
            }
            invalidate()
            loopHandler.postDelayed(this, 46)
        }
    }

    /** rmsdB dari RecognitionListener.onRmsChanged (rentang umum -2..12). */
    fun setLevel(rmsdB: Float) {
        level = ((rmsdB + 2f) / 14f).coerceIn(0.06f, 1f)
    }

    fun start() {
        if (animating) return
        animating = true
        loopHandler.post(loop)
    }

    fun stop() {
        animating = false
        loopHandler.removeCallbacks(loop)
    }

    override fun onDetachedFromWindow() {
        stop()
        super.onDetachedFromWindow()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        if (w > 0 && h > 0) {
            shader = LinearGradient(
                0f, 0f, 0f, h.toFloat(),
                intArrayOf(0xFFFFAE58.toInt(), 0xFFF97316.toInt(), 0xFFD1540A.toInt()),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP,
            )
            barPaint.shader = shader
            glowPaint.shader = shader
            glowPaint.alpha = 70
        }
    }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return
        val slot = w / barCount
        val barW = slot * 0.52f
        val maxBar = h * 0.86f
        val cy = h / 2f
        val radius = barW / 2f
        for (i in 0 until barCount) {
            val bh = (maxBar * heights[i]).coerceAtLeast(h * 0.06f)
            val cx = slot * i + slot / 2f
            rect.set(cx - barW / 2f, cy - bh / 2f, cx + barW / 2f, cy + bh / 2f)
            canvas.drawRoundRect(rect, radius, radius, barPaint)
        }
    }
}
