package com.gt30pro.launcher

import android.content.Context
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import java.util.Calendar
import java.text.SimpleDateFormat
import java.util.Locale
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
    private val digitalPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val winFill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val winShadowDark = Paint(Paint.ANTI_ALIAS_FLAG)
    private val winGlow = Paint(Paint.ANTI_ALIAS_FLAG)
    private val winTrack = Paint(Paint.ANTI_ALIAS_FLAG)
    private val winChanDark = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(96, 139, 148, 180)
        style = Paint.Style.STROKE
    }
    private val winChanLight = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(180, 255, 255, 255)
        style = Paint.Style.STROKE
    }
    private val winClip = Path()
    private var winPaintsReady = false
    // ===== Chrome stopwatch (mahkota + pusher) — neumorphism cembung launcher, outline tegas agar terbaca =====
    private val chromeFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL; color = Color.parseColor("#EEF0F5") }
    private val chromeInset = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL; color = Color.parseColor("#DBDEE8") }
    private val chromeEdge = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeJoin = Paint.Join.ROUND
        color = Color.parseColor("#6E7590")
    }
    private val chromeShadow = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL; color = Color.parseColor("#A69AA5B1") }
    private val chromeRidge = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        color = Color.parseColor("#5F6680")
    }
    private val ringShadow = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; color = Color.parseColor("#A69AA5B1") }
    private val ringGlow = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; color = Color.parseColor("#E6FFFFFF") }
    private val ringBody = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; color = Color.parseColor("#EEF0F5") }
    private val ringEdge = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeJoin = Paint.Join.ROUND
        color = Color.parseColor("#6E7590")
    }
    private val digitalFormat = SimpleDateFormat("HH:mm", Locale("id", "ID"))
    private var digitalTypeface: Typeface? = null

    // ===== Mode HUD Timer: dial yang sama dipakai sebagai ring countdown =====
    /** Callback geser vertikal di jendela waktu (menit, detik). Hanya saat tidak berjalan. */
    var onTimerAdjust: ((dMinutes: Int, dSeconds: Int) -> Unit)? = null
    private val windowHit = RectF()
    private var dragActive = false
    private var dragSegment = 0   // 0 = menit, 1 = detik
    private var dragLastY = 0f
    private var dragAccum = 0f

    // ===== Tombol chrome stopwatch (pusher kiri/mahkota/pusher kanan) — di atas HUD =====
    /** Dipanggil saat pusher kiri (0 = Reset), mahkota (1 = Mulai/Jeda), atau pusher kanan (2 = Lap)
     *  ditekan di wajah jam (hanya mode stopwatch). */
    var onStopwatchChromeButton: ((Int) -> Unit)? = null
    private val hitCrown = RectF()
    private var hitPusherL: ChromeHit? = null
    private var hitPusherR: ChromeHit? = null
    private var hitCx = 0f
    private var hitCy = 0f
    private var hitDelta = 0f   // geser turun (view coords) sebelum scale
    private var hitScale = 1f   // scale seluruh wajah pada mode stopwatch

    private class ChromeHit(
        val cx: Float, val cy: Float, val angleDeg: Float,
        val left: Float, val top: Float, val right: Float, val bottom: Float,
    ) {
        fun contains(x: Float, y: Float): Boolean {
            val rad = Math.toRadians(angleDeg.toDouble())
            val c = kotlin.math.cos(rad).toFloat()
            val s = kotlin.math.sin(rad).toFloat()
            // titik relatif pivot, diputar balik R(-θ) = [[c, s], [-s, c]]
            val dx = x - cx
            val dy = y - cy
            val lx = c * dx + s * dy
            val ly = -s * dx + c * dy
            return lx in left..right && ly in top..bottom
        }
    }

    var timerMode = false
        private set
    var timerTotalMs = 5L * 60_000L
        private set
    var timerEndAtMs = 0L
        private set
    var timerPausedRemainingMs = 0L
        private set

    /** Aktifkan/mati mode timer + sumber waktu (dipakai GTclock). */
    fun setTimerHud(mode: Boolean, totalMs: Long, endAtMs: Long, pausedRemainingMs: Long) {
        timerMode = mode
        if (mode) stopwatchMode = false // saling eksklusif: satu HUD per halaman alat
        timerTotalMs = totalMs.coerceAtLeast(1_000L)
        timerEndAtMs = endAtMs
        timerPausedRemainingMs = pausedRemainingMs.coerceAtLeast(0L)
        contentDescription = if (mode) "Hud timer" else "Jam analog dengan jam digital di dalamnya"
        invalidate()
    }

    // ===== Mode HUD Stopwatch: sapuan detik halus + jendela mm:ss.cc =====
    var stopwatchMode = false
        private set
    private var stopwatchRunning = false
    private var stopwatchElapsedAtSyncMs = 0L
    private var stopwatchSyncAtMs = 0L

    /** Aktifkan/mati mode stopwatch + anchor waktu (dipakai GTclock alat stopwatch).
     *  Elapsed dihitung ulang saat draw: anchor + (now − syncAt) bila berjalan. */
    fun setStopwatchHud(mode: Boolean, running: Boolean, elapsedMs: Long) {
        stopwatchMode = mode
        if (mode) timerMode = false // saling eksklusif: satu HUD per halaman alat
        stopwatchRunning = running
        stopwatchElapsedAtSyncMs = elapsedMs.coerceAtLeast(0L)
        stopwatchSyncAtMs = System.currentTimeMillis()
        contentDescription = when {
            !mode -> "Jam analog dengan jam digital di dalamnya"
            running -> "Hud stopwatch berjalan — pusher kiri reset, mahkota jeda, pusher kanan catat putaran"
            else -> "Hud stopwatch dijeda — pusher kiri reset, mahkota mulai, pusher kanan catat putaran"
        }
        invalidate()
    }

    private fun stopwatchElapsedNow(): Long =
        stopwatchElapsedAtSyncMs + if (stopwatchRunning) (System.currentTimeMillis() - stopwatchSyncAtMs).coerceAtLeast(0L) else 0L

    private val faceColor = Color.parseColor("#F2F3F7")
    private val dialInner = Color.parseColor("#F5F6F9")
    private val dialEdge = Color.parseColor("#E6E7ED")
    private val dark = Color.parseColor("#2B2F36")
    private val accent = Color.parseColor("#B5765F")

    init {
        // Blurred neumorphic shadows require a software layer.
        setLayerType(LAYER_TYPE_SOFTWARE, null)
        contentDescription = "Jam analog dengan jam digital di dalamnya"
    }

    private fun ensureWindowPaints(size: Float) {
        if (winPaintsReady) return
        winPaintsReady = true
        // raised ring identik bingkai switch Super App: isian #F7F8FC,
        // bayangan gelap di bawah-kanan + glow putih di atas-kiri (dual shadow kit).
        winFill.style = Paint.Style.FILL
        winFill.color = Color.parseColor("#F7F8FC")
        winShadowDark.style = Paint.Style.FILL
        winShadowDark.color = 0x739AA5B1.toInt()
        winShadowDark.maskFilter = BlurMaskFilter(size * 0.022f, BlurMaskFilter.Blur.NORMAL)
        winGlow.style = Paint.Style.FILL
        winGlow.color = 0xE6FFFFFF.toInt()
        winGlow.maskFilter = BlurMaskFilter(size * 0.021f, BlurMaskFilter.Blur.NORMAL)
        // channel cekung di dalam bingkai (identik track switch OFF)
        winTrack.style = Paint.Style.FILL
        winTrack.color = Color.parseColor("#DBDEE8")
        winChanDark.strokeWidth = size * 0.009f
        winChanDark.maskFilter = BlurMaskFilter(size * 0.009f, BlurMaskFilter.Blur.NORMAL)
        winChanLight.strokeWidth = size * 0.009f
        winChanLight.maskFilter = BlurMaskFilter(size * 0.009f, BlurMaskFilter.Blur.NORMAL)
    }

    private fun applyDigitalTypeface() {
        if (digitalTypeface == null) {
            digitalTypeface = try {
                resources.getFont(R.font.nunito_bold)
            } catch (_: Exception) {
                null
            }
        }
        digitalTypeface?.let { digitalPaint.setTypeface(it) }
    }

    override fun onDraw(canvas: Canvas) {
        val size = min(width, height).toFloat()
        if (size <= 0f) return
        val cx = width / 2f
        val cy = height / 2f
        val radius = size * 0.44f

        // Mode stopwatch: seluruh wajah dikecilkan (0.86) & diturunkan sedikit agar
        // mahkota + pusher muat di dalam view (canvas tidak bisa overflow).
        val chrome = stopwatchMode
        if (chrome) {
            canvas.save()
            canvas.translate(cx, cy + size * 0.017f)
            canvas.scale(0.86f, 0.86f)
            canvas.translate(-cx, -cy)
            drawStopwatchChrome(canvas, cx, cy, size, radius)
        }

        // 1) Raised squircle face: dark shadow low, light highlight high (soft UI).
        facePaint.style = Paint.Style.FILL
        facePaint.color = faceColor
        facePaint.setShadowLayer(radius * 0.066f, 0f, radius * 0.033f, 0x739AA5B1.toInt())
        canvas.drawPath(superellipsePath(cx, cy, radius, radius), facePaint)
        facePaint.setShadowLayer(radius * 0.066f, 0f, -radius * 0.028f, 0xE6FFFFFF.toInt())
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

        // 3b-wedge) Mode STOPWATCH: wedge oranye terisi dari posisi 12 mengikuti detik berjalan
        //           (di bawah jendela & jarum — ala gambar 2, dalam warna launcher).
        if (stopwatchMode) {
            val wedgeElapsed = stopwatchElapsedNow()
            val wedgeFrac = ((wedgeElapsed % 60_000L).toFloat() / 60_000f).coerceIn(0f, 1f)
            if (wedgeFrac > 0.002f) {
                ringPaint.style = Paint.Style.FILL
                ringPaint.color = Color.parseColor("#F97316")
                val wr = radius * 0.64f
                canvas.drawArc(RectF(cx - wr, cy - wr, cx + wr, cy + wr), -90f, 360f * wedgeFrac, true, ringPaint)
            }
        }

        // 3b) Jendela digital di dalam dial — dipakai mode jam, timer & stopwatch.
        val wCy = cy + radius * 0.40f
        val winText = when {
            timerMode -> {
                val ms = if (timerEndAtMs > 0L) (timerEndAtMs - System.currentTimeMillis()).coerceAtLeast(0L) else timerPausedRemainingMs
                val totalSec = ms / 1000L
                if (totalSec >= 3600L) {
                    String.format(Locale("id", "ID"), "%d:%02d:%02d", totalSec / 3600L, (totalSec % 3600L) / 60L, totalSec % 60L)
                } else {
                    String.format(Locale("id", "ID"), "%02d:%02d", totalSec / 60L, totalSec % 60L)
                }
            }
            stopwatchMode -> {
                val ms = stopwatchElapsedNow()
                val cs = (ms % 1000L) / 10L
                val totalSec = ms / 1000L
                val h = totalSec / 3600L
                if (h > 0) {
                    String.format(Locale("id", "ID"), "%d:%02d:%02d", h, (totalSec % 3600L) / 60L, totalSec % 60L)
                } else {
                    String.format(Locale("id", "ID"), "%02d:%02d.%02d", totalSec / 60L, totalSec % 60L, cs)
                }
            }
            else -> digitalFormat.format(Calendar.getInstance().time)
        }
        when {
            // HUD timer: lingkaran digital TERBESAR di tengah dial, nyaris selebar ring track (r = 0.68R)
            timerMode -> drawDigitalBadge(canvas, cx, cy, size, radius, winText, badgeScale = 2.1f)
            // HUD stopwatch: lingkaran digital di tengah dial (ala timer, 1.4x)
            stopwatchMode -> drawDigitalBadge(canvas, cx, cy, size, radius, winText, badgeScale = 1.4f)
            else -> drawDigitalWindow(canvas, cx, wCy, size, radius, winText)
        }

        // 4) Mode STOPWATCH: TANPA jarum (permintaan) — wedge oranye + jendela digital besar di tengah.
        if (stopwatchMode) {
            if (chrome) canvas.restore()
            if (!isInEditMode) postOnAnimation { invalidate() }
            return
        }

        // 4) Mode TIMER: ring countdown (menggantikan jarum); jendela digital besar di tengah, tanpa pin.
        if (timerMode) {
            val total = timerTotalMs.coerceAtLeast(1_000L)
            val remaining: Long = if (timerEndAtMs > 0L) {
                (timerEndAtMs - System.currentTimeMillis()).coerceAtLeast(0L)
            } else {
                timerPausedRemainingMs.coerceAtLeast(0L)
            }
            val frac = (remaining.toFloat() / total.toFloat()).coerceIn(0f, 1f)
            val arcR = radius * 0.68f
            val arcW = size * 0.028f
            // lintasan (track) terukir
            ringPaint.style = Paint.Style.STROKE
            ringPaint.strokeCap = Paint.Cap.ROUND
            ringPaint.strokeWidth = arcW
            ringPaint.color = Color.parseColor("#DBDEE8")
            canvas.drawCircle(cx, cy, arcR, ringPaint)
            // sisa waktu — oranye, menyusut searah jarum jam dari atas
            if (frac > 0.002f) {
                ringPaint.color = Color.parseColor("#F97316")
                val arcRect = RectF(cx - arcR, cy - arcR, cx + arcR, cy + arcR)
                canvas.drawArc(arcRect, -90f, 360f * frac, false, ringPaint)
                // titik ujung (copper) mengiring ujung busur
                val tipA = Math.toRadians(-90.0 + 360.0 * frac)
                val tx = cx + cos(tipA).toFloat() * arcR
                val ty = cy + sin(tipA).toFloat() * arcR
                dotPaint.style = Paint.Style.FILL
                dotPaint.color = Color.parseColor("#F97316")
                canvas.drawCircle(tx, ty, size * 0.021f, dotPaint)
                dotPaint.color = 0xE6FFFFFF.toInt()
                canvas.drawCircle(tx, ty, size * 0.009f, dotPaint)
            }

            if (chrome) canvas.restore()
            if (!isInEditMode && isShown) postDelayed({ invalidate() }, 250)
            return
        }

        // 4) Jarum dengan gerakan STEP-BY-STEP (detik melompat tiap detik).
        val now = Calendar.getInstance()
        val second = now.get(Calendar.SECOND).toFloat()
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

        if (chrome) canvas.restore()
        if (!isInEditMode) postOnAnimation { invalidate() }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (stopwatchMode) {
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    val which = hitStopwatchChrome(event.x, event.y)
                    if (which >= 0) {
                        onStopwatchChromeButton?.invoke(which)
                        return true
                    }
                    return false
                }
                MotionEvent.ACTION_MOVE -> return false
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> return false
                else -> return false
            }
        }
        if (!timerMode) return super.onTouchEvent(event)
        val density = resources.displayMetrics.density
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                // Pengaturan manual hanya boleh saat timer tidak berjalan
                if (timerEndAtMs > 0L) return false
                if (windowHit.isEmpty || !windowHit.contains(event.x, event.y)) return false
                dragActive = true
                dragLastY = event.y
                dragAccum = 0f
                dragSegment = if (event.x < windowHit.centerX()) 0 else 1
                parent?.requestDisallowInterceptTouchEvent(true)
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                if (!dragActive) return false
                dragAccum += event.y - dragLastY
                dragLastY = event.y
                val stepPx = (if (dragSegment == 0) 26f else 13f) * density
                var guard = 0
                while ((dragAccum <= -stepPx || dragAccum >= stepPx) && guard < 120) {
                    if (dragAccum <= -stepPx) {
                        dragAccum += stepPx
                        if (dragSegment == 0) onTimerAdjust?.invoke(+1, 0) else onTimerAdjust?.invoke(0, +1)
                    } else {
                        dragAccum -= stepPx
                        if (dragSegment == 0) onTimerAdjust?.invoke(-1, 0) else onTimerAdjust?.invoke(0, -1)
                    }
                    performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK)
                    guard++
                }
                return true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                if (!dragActive) return false
                dragActive = false
                parent?.requestDisallowInterceptTouchEvent(false)
                return true
            }
            else -> return false
        }
    }

    /** Area tekan tombol chrome stopwatch: 0 = pusher kiri (Reset), 1 = mahkota (Mulai/Jeda), 2 = pusher kanan (Lap); -1 = bukan keduanya. */
    private fun hitStopwatchChrome(x: Float, y: Float): Int {
        if (!stopwatchMode || hitScale <= 0f) return -1
        // view → canvas lokal: local = (view − (cx, cy + δ)) / s + (cx, cy)
        val lx = (x - hitCx) / hitScale + hitCx
        val ly = (y - hitCy - hitDelta) / hitScale + hitCy
        if (!hitCrown.isEmpty && hitCrown.contains(lx, ly)) return 1
        hitPusherL?.takeIf { it.contains(lx, ly) }?.let { return 0 }
        hitPusherR?.takeIf { it.contains(lx, ly) }?.let { return 2 }
        return -1
    }

    /** Jendela digital (ring raised + channel cekung) — teks bervariasi (jam / sisa timer). */
    private fun drawDigitalWindow(canvas: Canvas, cx: Float, wCy: Float, size: Float, radius: Float, text: String, scale: Float = 1f) {
        ensureWindowPaints(size)
        applyDigitalTypeface()
        digitalPaint.style = Paint.Style.FILL
        digitalPaint.textAlign = Paint.Align.CENTER
        digitalPaint.textSize = radius * 0.15f * scale
        digitalPaint.letterSpacing = 0.02f
        digitalPaint.color = 0xE63B4048.toInt()
        // auto-fit: kecilkan teks bila lebih lebar dari jendela (mm:ss.cc / h:mm:ss)
        val fitBound = radius * 0.58f * scale * 0.90f
        if (digitalPaint.measureText(text) > fitBound) {
            digitalPaint.textSize = digitalPaint.textSize * fitBound / digitalPaint.measureText(text)
        }

        val wh = radius * 0.26f * scale
        val ww = radius * 0.58f * scale
        val wr = wh / 2f
        val win = RectF(cx - ww / 2f, wCy - wh / 2f, cx + ww / 2f, wCy + wh / 2f)
        val sDx = size * 0.011f
        val sDy = size * 0.013f
        val gDx = size * 0.008f
        val gDy = size * 0.009f
        canvas.drawRoundRect(RectF(win.left + sDx, win.top + sDy, win.right + sDx, win.bottom + sDy), wr, wr, winShadowDark)
        canvas.drawRoundRect(RectF(win.left - gDx, win.top - gDy, win.right - gDx, win.bottom - gDy), wr, wr, winGlow)
        canvas.drawRoundRect(win, wr, wr, winFill)
        val ri = size * 0.011f
        val chan = RectF(win.left + ri, win.top + ri, win.right - ri, win.bottom - ri)
        windowHit.set(chan.left - ri, chan.top - ri * 1.4f, chan.right + ri, chan.bottom + ri * 1.4f)
        val chr = chan.height() / 2f
        canvas.drawRoundRect(chan, chr, chr, winTrack)
        val dOff = size * 0.006f
        winClip.reset()
        winClip.addRoundRect(chan, chr, chr, Path.Direction.CW)
        canvas.save()
        canvas.clipPath(winClip)
        canvas.drawRoundRect(RectF(chan.left, chan.top + dOff, chan.right, chan.bottom + dOff), chr, chr, winChanDark)
        canvas.drawRoundRect(RectF(chan.left, chan.top - dOff, chan.right, chan.bottom - dOff), chr, chr, winChanLight)
        canvas.restore()
        val fm = digitalPaint.fontMetrics
        canvas.drawText(text, cx, wCy - (fm.ascent + fm.descent) / 2f, digitalPaint)
    }

    /** Lingkaran digital (raised + channel cekung) — dipakai mode jam & timer (permintaan user).
     *  badgeScale = 1 (mode jam, posisi bawah) / 2.1 (mode timer, nyaris selebar ring track). */
    private fun drawDigitalBadge(canvas: Canvas, cx: Float, wCy: Float, size: Float, radius: Float, text: String, badgeScale: Float = 1f) {
        ensureWindowPaints(size)
        applyDigitalTypeface()
        digitalPaint.style = Paint.Style.FILL
        digitalPaint.textAlign = Paint.Align.CENTER
        digitalPaint.textSize = radius * 0.15f * badgeScale
        digitalPaint.letterSpacing = 0.02f
        digitalPaint.color = 0xE63B4048.toInt()
        val r = radius * 0.29f * badgeScale
        // auto-fit: kecilkan teks bila lebih lebar dari lingkaran
        val bound = r * 1.79f
        if (digitalPaint.measureText(text) > bound) {
            digitalPaint.textSize = digitalPaint.textSize * bound / digitalPaint.measureText(text)
        }

        val sDx = size * 0.011f
        val sDy = size * 0.013f
        val gDx = size * 0.008f
        val gDy = size * 0.009f
        canvas.drawCircle(cx + sDx, wCy + sDy, r, winShadowDark)
        canvas.drawCircle(cx - gDx, wCy - gDy, r, winGlow)
        canvas.drawCircle(cx, wCy, r, winFill)
        val ri = size * 0.011f
        val chr = r - ri
        // channel cekung (lingkaran) + clip inset stroke
        canvas.drawCircle(cx, wCy, chr, winTrack)
        windowHit.set(cx - chr - ri, wCy - chr - ri, cx + chr + ri, wCy + chr + ri)
        val dOff = size * 0.006f
        winClip.reset()
        winClip.addCircle(cx, wCy, chr, Path.Direction.CW)
        canvas.save()
        canvas.clipPath(winClip)
        canvas.drawCircle(cx, wCy + dOff, chr, winChanDark)
        canvas.drawCircle(cx, wCy - dOff, chr, winChanLight)
        canvas.restore()
        val fm = digitalPaint.fontMetrics
        canvas.drawText(text, cx, wCy - (fm.ascent + fm.descent) / 2f, digitalPaint)
    }

    /** Mahkota di atas + 2 pusher miring di sudut atas-kiri/atas-kanan ala stopwatch
     *  (gambar 2) — cembung neumorphic launcher, digambar SEBELUM dial (basisnya
     *  tersembunyi di balik bingkai wajah). Semua koordinat seisi transform 0.86. */
    /** Chrome stopwatch ala gambar referensi: ring tali (loop) di puncak +
     *  mahkota knob lebar + 2 pusher silindris miring ±38°, dirender SEBELUM
     *  dial (basisnya tersembunyi di balik bingkai wajah). Semua koordinat dalam unit u = radius/132
     *  supaya identik dengan pratinjau SVG (viewBox 300, pusat 150,150);
     *  wrapper translate(0, 4u) menjaga ujung ring tetap di dalam kanvas.
     *  Tetap neumorphism & warna launcher (bukan navy referensi). */
    private fun drawStopwatchChrome(canvas: Canvas, cx: Float, cy: Float, size: Float, radius: Float) {
        ensureWindowPaints(size)
        val u = radius / 132f
        fun X(svg: Float) = cx + (svg - 150f) * u
        fun Y(svg: Float) = cy + (svg - 150f) * u

        canvas.save()
        canvas.translate(0f, 4f * u)

        fun raisedRound(rect: RectF, rx: Float) {
            val dx = size * 0.008f
            val dy = size * 0.011f
            chromeShadow.maskFilter = BlurMaskFilter(size * 0.022f, BlurMaskFilter.Blur.NORMAL)
            chromeEdge.strokeWidth = size * 0.0075f
            canvas.drawRoundRect(RectF(rect.left + dx, rect.top + dy, rect.right + dx, rect.bottom + dy), rx, rx, chromeShadow)
            canvas.drawRoundRect(RectF(rect.left - dx * 0.8f, rect.top - dy * 0.75f, rect.right - dx * 0.8f, rect.bottom - dy * 0.75f), rx, rx, winGlow)
            canvas.drawRoundRect(rect, rx, rx, chromeFill)
            canvas.drawRoundRect(rect, rx, rx, chromeEdge)
        }

        fun strokedRound(rect: RectF, rx: Float, width: Float, paint: Paint) {
            paint.strokeWidth = width
            canvas.drawRoundRect(rect, rx, rx, paint)
        }

        // ---- ring tali (lanyard loop) ----
        val ring = RectF(X(125.7f), Y(-30f), X(172.2f), Y(-9f))
        ringShadow.maskFilter = BlurMaskFilter(size * 0.018f, BlurMaskFilter.Blur.NORMAL)
        strokedRound(RectF(ring.left + 1.6f * u, ring.top + 2.4f * u, ring.right + 1.6f * u, ring.bottom + 2.4f * u), 8.5f * u, 8.5f * u, ringShadow)
        strokedRound(RectF(ring.left - 1.1f * u, ring.top - 1.4f * u, ring.right - 1.1f * u, ring.bottom - 1.4f * u), 8.5f * u, 8.5f * u, ringGlow)
        strokedRound(ring, 8.5f * u, 8f * u, ringBody)
        strokedRound(RectF(X(120.7f), Y(-33.9f), X(178.3f), Y(-5.3f)), 12.6f * u, 2f * u, ringEdge)
        strokedRound(RectF(X(129.7f), Y(-26f), X(168.3f), Y(-13f)), 4.2f * u, 2f * u, ringEdge)
        // ---- batang ring ke mahkota ----
        canvas.drawRoundRect(RectF(X(138.5f), Y(-13f), X(161.5f), Y(3.5f)), 4.5f * u, 4.5f * u, chromeInset)
        // ---- mahkota: knob lebar (T) + 5 alur grip vertikal ----
        val crown = RectF(X(120.6f), Y(-1.9f), X(173.6f), Y(25.1f))
        raisedRound(crown, 7.5f * u)
        chromeRidge.strokeWidth = 2.7f * u
        for (svgX in floatArrayOf(131.7f, 141f, 150f, 159f, 168.3f)) {
            canvas.drawLine(X(svgX), Y(3.1f), X(svgX), Y(19.9f), chromeRidge)
        }
        // ---- pusher kiri & kanan (silinder miring ±38°, tutup lebar) ----
        for (side in intArrayOf(-1, 1)) {
            canvas.save()
            val px = X(150f + side * 77f)
            val py = Y(44.5f)
            canvas.rotate(side * 38f, px, py)
            fun localX(v: Float) = px + v * u
            fun localY(v: Float) = py + v * u
            // bodi silinder
            raisedRound(RectF(localX(-14.2f), localY(-37.1f), localX(13.8f), localY(1.1f)), 9.5f * u)
            // tutup pusher (lebih lebar)
            raisedRound(RectF(localX(-18.3f), localY(-47.8f), localX(17.7f), localY(-32.6f)), 7f * u)
            // 2 alur di tutup
            chromeRidge.strokeWidth = 2.5f * u
            canvas.drawLine(localX(-6.6f), localY(-43.8f), localX(-6.6f), localY(-36.9f), chromeRidge)
            canvas.drawLine(localX(6.6f), localY(-43.8f), localX(6.6f), localY(-36.9f), chromeRidge)
            canvas.restore()
        }
        // rekam area hit (koordinat canvas SEBELUM transform 0.86; hitStopwatchChrome mengonversi)
        val shiftY = 4f * u
        hitCrown.set(X(120.6f), Y(-1.9f) + shiftY, X(173.6f), Y(25.1f) + shiftY)
        hitPusherL = ChromeHit(X(73f), Y(44.5f) + shiftY, -38f, -18.3f * u, -47.8f * u, 17.7f * u, 1.1f * u)
        hitPusherR = ChromeHit(X(227f), Y(44.5f) + shiftY, 38f, -18.3f * u, -47.8f * u, 17.7f * u, 1.1f * u)
        hitCx = cx
        hitCy = cy
        hitDelta = size * 0.017f
        hitScale = 0.86f
        canvas.restore()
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
