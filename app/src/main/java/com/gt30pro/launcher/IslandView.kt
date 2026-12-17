package com.gt30pro.launcher

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.drawable.Drawable
import android.util.AttributeSet
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.animation.AccelerateDecelerateInterpolator

/**
 * GTland — pil hitam mengambang di tengah atas layar (mengitari punch-hole),
 * pengganti "Dynamic Island". Event-driven: hilang sepenuhnya saat idle.
 *
 * - Ketuk pil = perbesar/perkecil (compact <-> expanded)
 * - Gesek ke atas = tutup (hilangkan dari island)
 * - Gesek kiri/kanan = pindah antar live activity (bila lebih dari satu)
 * - Mode expanded: tombol aksi langsung (media: mundur/play-pause/maju;
 *   sesi suara: stop; notifikasi: buka)
 */
class IslandView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null, defStyleAttr: Int = 0,
) : View(context, attrs, defStyleAttr) {

    enum class Action { PREV, PLAY_PAUSE, NEXT, OPEN, STOP_VOICE, STOP_TIMER, OPEN_TIMER, STOP_STOPWATCH, OPEN_STOPWATCH }

    var current: IslandController.IslandActivity? = null
        private set
    var onAction: ((IslandController.IslandActivity, Action) -> Unit)? = null
    var onToggleExpand: (() -> Unit)? = null
    var onDismiss: ((IslandController.IslandActivity) -> Unit)? = null
    var onCycle: ((Int) -> Unit)? = null

    private val dp = resources.displayMetrics.density
    private val slop = 10f * dp
    private val swipePx = 30f * dp
    private val tapMs = 280L

    private var compactWidth = 172f * dp
    private var expandedWidth = 292f * dp
    private var compactHeight = 38f * dp
    private var expandedHeight = 92f * dp

    private var animWidth = compactWidth
    private var animHeight = compactHeight
    private var expanded = false
    private var downX = 0f
    private var downY = 0f
    private var downTime = 0L
    private var phase = 0f

    /** Zona tombol aksi yang digambar pada frame terakhir (untuk hit-test). */
    private val actionZones = mutableListOf<Pair<RectF, Action>>()

    private val pCapsule = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FF0E0E12") }
    private val pStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#24FFFFFF")
        style = Paint.Style.STROKE
        strokeWidth = 1.1f * dp
    }
    private val pTitle = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#FFF5F5F7")
        textSize = 12.5f * dp
        typeface = resources.getFont(R.font.nunito_bold)
    }
    private val pSub = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#FFA6A6AD")
        textSize = 10f * dp
        typeface = resources.getFont(R.font.nunito_regular)
    }
    private val pGlyph = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#FFF5F5F7")
        style = Paint.Style.STROKE
        strokeWidth = 1.9f * dp
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val pGlyphFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FFF5F5F7") }
    private val pAccent = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FFF97316") }
    private val pTrack = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FF2C2C33") }
    private val pEq = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#FFF5F5F7")
        strokeWidth = 2.2f * dp
        strokeCap = Paint.Cap.ROUND
    }

    private val eqAnimator = ValueAnimator.ofFloat(0f, (2f * Math.PI).toFloat()).apply {
        duration = 1100L
        repeatCount = ValueAnimator.INFINITE
        interpolator = android.view.animation.LinearInterpolator()
        addUpdateListener { phase = it.animatedValue as Float; invalidate() }
    }

    private val resizeAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
        duration = 300L
        interpolator = AccelerateDecelerateInterpolator()
    }
    private var resizeFromW = compactWidth
    private var resizeFromH = compactHeight

    init {
        isClickable = true
        contentDescription = "GTland — aktivitas langsung"
        resizeAnimator.addUpdateListener { anim ->
            val f = anim.animatedFraction
            val toW = if (expanded) expandedWidth else compactWidth
            val toH = if (expanded) expandedHeight else compactHeight
            animWidth = resizeFromW + (toW - resizeFromW) * f
            animHeight = resizeFromH + (toH - resizeFromH) * f
            requestLayout()
            invalidate()
        }
    }

    fun update(activity: IslandController.IslandActivity?) {
        current = activity
        if (activity == null) {
            animWidth = compactWidth; animHeight = compactHeight
            resizeAnimator.cancel()
            stopEq()
        } else {
            applyAnimationState(activity)
        }
        invalidate()
    }

    fun setExpanded(value: Boolean) {
        if (expanded == value) return
        expanded = value
        resizeFromW = animWidth
        resizeFromH = animHeight
        try {
            if (resizeAnimator.isRunning) resizeAnimator.cancel()
            resizeAnimator.start()
        } catch (_: Exception) {
        }
        invalidate()
    }

    fun isExpanded(): Boolean = expanded

    /** Ukuran pil dari Pengaturan → GTland (lebar maks = selebar layar; tinggi maks 5 cm). */
    fun setIslandSize(widthDp: Float, heightDp: Float) {
        val screenW = resources.displayMetrics.widthPixels.toFloat()
        compactWidth = widthDp * dp
        compactHeight = heightDp * dp
        expandedWidth = minOf(screenW, compactWidth + 120f * dp)
        expandedHeight = minOf(315f * dp, compactHeight + 54f * dp) // 315dp = 5 cm
        if (expanded) {
            animWidth = expandedWidth
            animHeight = expandedHeight
        } else {
            animWidth = compactWidth
            animHeight = compactHeight
        }
        resizeFromW = animWidth
        resizeFromH = animHeight
        resizeAnimator.cancel()
        requestLayout()
        invalidate()
    }

    private fun applyAnimationState(activity: IslandController.IslandActivity) {
        val wantsEq = when (activity.kind) {
            IslandController.Kind.MEDIA -> activity.isPlaying
            IslandController.Kind.VOICE -> true
            else -> false
        }
        if (wantsEq && !eqAnimator.isRunning) {
            try { eqAnimator.start() } catch (_: Exception) {}
        } else if (!wantsEq && eqAnimator.isRunning) {
            eqAnimator.cancel()
        }
    }

    private fun stopEq() {
        try { eqAnimator.cancel() } catch (_: Exception) {}
    }

    override fun onDetachedFromWindow() {
        stopEq()
        super.onDetachedFromWindow()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        setMeasuredDimension(animWidth.toInt(), animHeight.toInt())
    }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        actionZones.clear()
        val radius = h / 2f
        canvas.drawRoundRect(RectF(0.6f * dp, 0.6f * dp, w - 0.6f * dp, h - 0.6f * dp), radius, radius, pCapsule)
        canvas.drawRoundRect(RectF(1.1f * dp, 1.1f * dp, w - 1.1f * dp, h - 1.1f * dp), radius - 0.5f * dp, radius - 0.5f * dp, pStroke)

        val activity = current ?: return
        if (expanded) drawExpanded(canvas, w, h, activity) else drawCompact(canvas, w, h, activity)
    }

    // ---------------- compact ----------------

    private fun drawCompact(canvas: Canvas, w: Float, h: Float, a: IslandController.IslandActivity) {
        val pad = 7f * dp
        val iconSize = 24f * dp
        val iconCx = pad + iconSize / 2f
        val iconCy = h / 2f
        drawIcon(canvas, a.icon, a.appName, iconCx, iconCy, iconSize)
        val textX = iconCx + iconSize / 2f + 9f * dp
        val rightEnd = w - pad
        val eqWidth = if (a.kind == IslandController.Kind.MEDIA || a.kind == IslandController.Kind.VOICE) 26f * dp else 0f
        val maxTextW = rightEnd - textX - eqWidth - 6f * dp
        val title = ellipsize(a.title, pTitle, maxTextW)
        pTitle.textAlign = Paint.Align.LEFT
        canvas.drawText(title, textX, h / 2f + pTitle.textSize / 3f, pTitle)
        when (a.kind) {
            IslandController.Kind.MEDIA -> drawEqualizer(canvas, rightEnd - eqWidth, h / 2f)
            IslandController.Kind.VOICE -> drawMic(canvas, rightEnd - eqWidth / 2f, h / 2f, 4.6f * dp * (1f + 0.18f * Math.sin((phase * 2f).toDouble()).toFloat()))
            else -> Unit
        }
    }

    // ---------------- expanded ----------------

    private fun drawExpanded(canvas: Canvas, w: Float, h: Float, a: IslandController.IslandActivity) {
        val pad = 13f * dp
        val iconSize = 40f * dp
        val iconCx = pad + iconSize / 2f
        val iconCy = h * 0.36f
        drawIcon(canvas, a.icon, a.appName, iconCx, iconCy, iconSize)
        val textX = iconCx + iconSize / 2f + 12f * dp
        val controlsW = when (a.kind) {
            IslandController.Kind.MEDIA -> 104f * dp
            IslandController.Kind.TIMER -> 80f * dp
            IslandController.Kind.STOPWATCH -> 80f * dp
            IslandController.Kind.PREVIEW -> 0f
            else -> 40f * dp
        }
        val textMaxW = w - pad - textX - controlsW - 4f * dp
        val titleY = h * 0.30f
        canvas.drawText(ellipsize(a.title, pTitle, textMaxW), textX, titleY, pTitle)
        if (a.subtitle != null) {
            canvas.drawText(ellipsize(a.subtitle, pSub, textMaxW), textX, titleY + 14f * dp, pSub)
        }
        if (a.progress01 >= 0f && (a.kind == IslandController.Kind.MEDIA || a.kind == IslandController.Kind.TIMER)) {
            val barTop = h * 0.62f
            val barW = textMaxW.coerceAtLeast(30f * dp)
            canvas.drawRoundRect(RectF(textX, barTop, textX + barW, barTop + 3f * dp), 1.5f * dp, 1.5f * dp, pTrack)
            canvas.drawRoundRect(RectF(textX, barTop, textX + barW * a.progress01.coerceIn(0f, 1f), barTop + 3f * dp), 1.5f * dp, 1.5f * dp, pAccent)
        }
        val cy = h * 0.5f
        when (a.kind) {
            IslandController.Kind.MEDIA -> {
                val zone = 34.6f * dp
                drawGlyphButton(canvas, w - pad - controlsW + zone * 0.5f, cy - 2f * dp, zone, Action.PREV) { cx, gy ->
                    // prev: dua segitiga kiri
                    drawPrevGlyph(canvas, cx, gy)
                }
                drawGlyphButton(canvas, w - pad - controlsW + zone * 1.5f, cy - 2f * dp, zone, Action.PLAY_PAUSE) { cx, gy ->
                    if (a.isPlaying) drawPauseGlyph(canvas, cx, gy) else drawPlayGlyph(canvas, cx, gy)
                }
                drawGlyphButton(canvas, w - pad - controlsW + zone * 2.5f, cy - 2f * dp, zone, Action.NEXT) { cx, gy ->
                    drawNextGlyph(canvas, cx, gy)
                }
            }
            IslandController.Kind.VOICE -> {
                val zone = 36f * dp
                drawGlyphButton(canvas, w - pad - zone / 2f, cy, zone, Action.STOP_VOICE) { cx, gy ->
                    canvas.drawRoundRect(RectF(cx - 5.5f * dp, gy - 5.5f * dp, cx + 5.5f * dp, gy + 5.5f * dp), 2f * dp, 2f * dp, pGlyphFill)
                }
            }
            IslandController.Kind.TIMER -> {
                val zone = 34.6f * dp
                // area teks juga jadi tombol "buka GTclock" (tap di luar glyph pun membuka Jam)
                actionZones += RectF(0f, 0f, w - pad - controlsW, h) to Action.OPEN_TIMER
                drawGlyphButton(canvas, w - pad - controlsW + zone * 0.5f, cy - 2f * dp, zone, Action.PLAY_PAUSE) { cx, gy ->
                    if (a.isPlaying) drawPauseGlyph(canvas, cx, gy) else drawPlayGlyph(canvas, cx, gy)
                }
                drawGlyphButton(canvas, w - pad - controlsW + zone * 1.5f, cy - 2f * dp, zone, Action.STOP_TIMER) { cx, gy ->
                    canvas.drawRoundRect(RectF(cx - 5.5f * dp, gy - 5.5f * dp, cx + 5.5f * dp, gy + 5.5f * dp), 2f * dp, 2f * dp, pGlyphFill)
                }
            }
            IslandController.Kind.STOPWATCH -> {
                val zone = 34.6f * dp
                // area teks juga jadi tombol "buka GTclock" (tap di luar glyph pun membuka Jam)
                actionZones += RectF(0f, 0f, w - pad - controlsW, h) to Action.OPEN_STOPWATCH
                drawGlyphButton(canvas, w - pad - controlsW + zone * 0.5f, cy - 2f * dp, zone, Action.PLAY_PAUSE) { cx, gy ->
                    if (a.isPlaying) drawPauseGlyph(canvas, cx, gy) else drawPlayGlyph(canvas, cx, gy)
                }
                drawGlyphButton(canvas, w - pad - controlsW + zone * 1.5f, cy - 2f * dp, zone, Action.STOP_STOPWATCH) { cx, gy ->
                    canvas.drawRoundRect(RectF(cx - 5.5f * dp, gy - 5.5f * dp, cx + 5.5f * dp, gy + 5.5f * dp), 2f * dp, 2f * dp, pGlyphFill)
                }
            }
            IslandController.Kind.PREVIEW -> Unit // murni pratinjau — tanpa tombol aksi
            else -> {
                val zone = 36f * dp
                drawGlyphButton(canvas, w - pad - zone / 2f, cy, zone, Action.OPEN) { cx, gy ->
                    drawOpenGlyph(canvas, cx, gy)
                }
            }
        }
    }

    private inline fun drawGlyphButton(canvas: Canvas, cx: Float, cy: Float, zone: Float, action: Action, drawIconGlyph: (Float, Float) -> Unit) {
        drawIconGlyph(cx, cy)
        actionZones += RectF(cx - zone / 2f, cy - zone / 2f, cx + zone / 2f, cy + zone / 2f) to action
    }

    // ---------------- pieces ----------------

    private fun drawIcon(canvas: Canvas, icon: Drawable?, appName: String, cx: Float, cy: Float, size: Float) {
        val r = size / 2f
        if (icon != null) {
            canvas.save()
            canvas.clipPath(Path().apply { addCircle(cx, cy, r, Path.Direction.CW) })
            icon.setBounds((cx - r).toInt(), (cy - r).toInt(), (cx + r).toInt(), (cy + r).toInt())
            icon.draw(canvas)
            canvas.restore()
            return
        }
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FF2C2C33") }
        canvas.drawCircle(cx, cy, r, p)
        val letter = appName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "?"
        val lp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FFF5F5F7")
            textSize = size * 0.46f
            textAlign = Paint.Align.CENTER
            typeface = resources.getFont(R.font.nunito_bold)
        }
        canvas.drawText(letter, cx, cy + lp.textSize / 3f, lp)
    }

    private fun drawEqualizer(canvas: Canvas, x: Float, cy: Float) {
        val t = phase
        for (i in 0..3) {
            val yOff = (Math.sin((t + i * 1.15f).toDouble()) * 4.4f * dp).toFloat()
            val half = 2.6f * dp + Math.abs(yOff) * 0.55f
            canvas.drawLine(x + i * 6.4f * dp, cy - half, x + i * 6.4f * dp, cy + half, pEq)
        }
    }

    private fun drawMic(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        canvas.drawCircle(cx, cy, r, pAccent)
    }

    private fun drawPlayGlyph(canvas: Canvas, cx: Float, cy: Float) {
        val path = Path().apply {
            moveTo(cx - 4f * dp, cy - 6.4f * dp)
            lineTo(cx + 7f * dp, cy)
            lineTo(cx - 4f * dp, cy + 6.4f * dp)
            close()
        }
        canvas.drawPath(path, pGlyphFill)
    }

    private fun drawPauseGlyph(canvas: Canvas, cx: Float, cy: Float) {
        val bw = 3.1f * dp
        val bh = 12.8f * dp
        canvas.drawRoundRect(RectF(cx - 5.6f * dp, cy - bh / 2f, cx - 5.6f * dp + bw, cy + bh / 2f), 1.1f * dp, 1.1f * dp, pGlyphFill)
        canvas.drawRoundRect(RectF(cx + 2.5f * dp, cy - bh / 2f, cx + 2.5f * dp + bw, cy + bh / 2f), 1.1f * dp, 1.1f * dp, pGlyphFill)
    }

    private fun drawPrevGlyph(canvas: Canvas, cx: Float, cy: Float) {
        for (offset in floatArrayOf(-5.2f, 2.2f)) {
            val path = Path().apply {
                moveTo(cx + offset * dp + 2.6f * dp, cy - 5.4f * dp)
                lineTo(cx + offset * dp - 4.4f * dp, cy)
                lineTo(cx + offset * dp + 2.6f * dp, cy + 5.4f * dp)
                close()
            }
            canvas.drawPath(path, pGlyphFill)
        }
    }

    private fun drawNextGlyph(canvas: Canvas, cx: Float, cy: Float) {
        for (offset in floatArrayOf(-3.2f, 4.2f)) {
            val path = Path().apply {
                moveTo(cx + offset * dp - 2.6f * dp, cy - 5.4f * dp)
                lineTo(cx + offset * dp + 4.4f * dp, cy)
                lineTo(cx + offset * dp - 2.6f * dp, cy + 5.4f * dp)
                close()
            }
            canvas.drawPath(path, pGlyphFill)
        }
    }

    private fun drawOpenGlyph(canvas: Canvas, cx: Float, cy: Float) {
        // panah "buka aplikasi": kotak dengan panah keluar ke kanan-atas
        canvas.drawRoundRect(RectF(cx - 7f * dp, cy - 7f * dp, cx + 3.4f * dp, cy + 7f * dp), 2.4f * dp, 2.4f * dp, pGlyph)
        canvas.drawLine(cx + 0.6f * dp, cy - 0.6f * dp, cx + 8f * dp, cy - 8f * dp, pGlyph)
        canvas.drawLine(cx + 3.4f * dp, cy - 8f * dp, cx + 8f * dp, cy - 8f * dp, pGlyph)
        canvas.drawLine(cx + 8f * dp, cy - 8f * dp, cx + 8f * dp, cy - 3.4f * dp, pGlyph)
    }

    private fun ellipsize(text: String, paint: Paint, maxWidth: Float): String {
        if (paint.measureText(text) <= maxWidth) return text
        val ellipsis = "…"
        var end = text.length
        while (end > 1 && paint.measureText(text.substring(0, end) + ellipsis) > maxWidth) end--
        return text.substring(0, end) + ellipsis
    }

    // ---------------- gestures ----------------

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = event.rawX
                downY = event.rawY
                downTime = event.eventTime
                parent?.requestDisallowInterceptTouchEvent(true)
                return true
            }
            MotionEvent.ACTION_UP -> {
                val dx = event.rawX - downX
                val dy = event.rawY - downY
                val a = current
                when {
                    dy <= -swipePx && kotlin.math.abs(dx) < swipePx * 1.4f -> {
                        a?.let { performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP); onDismiss?.invoke(it) }
                    }
                    dx <= -swipePx -> {
                        performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                        onCycle?.invoke(+1)
                    }
                    dx >= swipePx -> {
                        performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                        onCycle?.invoke(-1)
                    }
                    kotlin.math.hypot(dx.toDouble(), dy.toDouble()) <= slop.toDouble() &&
                        event.eventTime - downTime <= tapMs -> {
                        performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                        handleTap(event)
                    }
                    else -> Unit
                }
                return true
            }
            MotionEvent.ACTION_CANCEL -> return true
        }
        return super.onTouchEvent(event)
    }

    private fun handleTap(event: MotionEvent) {
        val a = current ?: return
        if (expanded) {
            val localX = event.x
            val localY = event.y
            actionZones.firstOrNull { (rect, _) -> rect.contains(localX, localY) }?.let { (_, action) ->
                onAction?.invoke(a, action)
                return
            }
        }
        onToggleExpand?.invoke()
    }
}
