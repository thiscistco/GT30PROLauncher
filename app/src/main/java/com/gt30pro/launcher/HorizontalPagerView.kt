package com.gt30pro.launcher

import android.animation.ValueAnimator
import android.content.Context
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.VelocityTracker
import android.view.ViewConfiguration
import android.view.ViewGroup
import android.view.animation.AccelerateDecelerateInterpolator
import android.os.SystemClock
import kotlin.math.abs

/**
 * Pager FADE sirkular tanpa library (v1.97; sebelumnya geser horizontal).
 *
 * Anak-anak = halaman logis (0 = Super App, 1..N = halaman App Drawer).
 * Semua halaman dilayout di posisi yang sama; yang ditampilkan dihitung dari
 * `offset` (kontinu, TIDAK dibatasi) dengan rumus wrap sebagai crossfade alpha,
 * sehingga dari halaman terakhir bisa langsung kembali ke halaman pertama
 * (loop) dan geser ke arah sebaliknya juga melingkar — tanpa ikon setengah
 * terlihat di tepi layar.
 *
 * Model sentuhan (satu aliran per gestur):
 * - DOWN pada IKON (anak clickable): anak yang menerima; pager mencuri aliran
 *   lewat onInterceptTouchEvent bila drag horizontal melewati slop (anak dapat CANCEL).
 * - DOWN pada area KOSONG (tidak ada anak yang mengambil): pager sendiri yang
 *   menerima aliran; arah ditentukan di MOVE —
 *     horizontal -> ganti halaman (follow finger), snap + wrap;
 *     vertical   -> diteruskan sebagai callback `onVerticalSwipe` (mis. swipe bawah tutup Super App).
 * - Tap pada area kosong: tidak melakukan apa-apa.
 */
class HorizontalPagerView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : ViewGroup(context, attrs, defStyleAttr) {

    /** Index halaman logis 0-based. */
    var pageIndex: Int = 0
        private set

    val pageCount: Int
        get() = childCount

    private var offset = 0f
    private val slop = ViewConfiguration.get(context).scaledTouchSlop
    private var lastWidth = 0

    /** Activity di-launcher ini TIDAK dibuat ulang saat config berubah (configChanges).
     *  Bila lebar berubah, offset (dalam px lama) tidak lagi kelipatan lebar halaman dan
     *  halaman tetangga bisa terlihat dari kedua tepi — renormalisasi ke halaman logis aktif. */
    private fun renormalizeForWidth(w: Int) {
        if (w > 0 && w != lastWidth) {
            lastWidth = w
            if (childCount > 0) {
                offset = pageIndex.toFloat() * w
                animator?.cancel()
            }
        }
    }

    private fun settleOnTouchDown() {
        if (animator?.isRunning == true) {
            animator?.cancel()
            if (width > 0 && childCount > 0) settleNormalized(Math.round(offset / width.toFloat()) * width.toFloat())
        }
    }

    /** Saat true, pager TIDAK mencuri gestur (dipakai drag & drop ikon). */
    var lockTouch: Boolean = false

    /** Saat false, pager tidak menerima gestur sama sekali (dipakai saat modul bawaan
     *  — Jam/GTCal/GTcon/Pengaturan — sedang terbuka di atas pager: swipe di dalam modul
     *  tidak boleh menggeser halaman Super App). Aliran sentuh tidak dikonsumsi,
     *  sehingga jatuh ke listener root (mis. swipe-bawah tutup modul). */
    var gestureEnabled: Boolean = true

    private var downX = 0f
    private var downY = 0f
    private var startOffset = 0f
    private var mode = MODE_IDLE
    private var tracker: VelocityTracker? = null
    private var animator: ValueAnimator? = null
    private var pageListener: ((Int) -> Unit)? = null
    private var verticalSwipeListener: ((dy: Float, velocityY: Float) -> Unit)? = null
    private var doubleTapListener: (() -> Unit)? = null
    private var lastTapTime = 0L
    private var lastTapX = 0f
    private var lastTapY = 0f

    fun setOnPageChangeListener(l: ((Int) -> Unit)?) {
        pageListener = l
    }

    /** Callback swipe VERTIKAL yang berawal di area kosong pager (mis. tutup Super App). */
    fun setOnVerticalSwipeListener(l: ((dy: Float, velocityY: Float) -> Unit)?) {
        verticalSwipeListener = l
    }

    /** Callback DOUBLE-TAP pada area kosong pager (mis. kunci layar). */
    fun setOnDoubleTapListener(l: (() -> Unit)?) {
        doubleTapListener = l
    }

    /** Ke halaman logis (0..pageCount-1); arah putaran dipilih yang terdekat (loop). */
    fun setPage(logicalIndex: Int, animate: Boolean = true) {
        if (pageCount == 0) return
        val w = width
        if (w <= 0) {
            pageIndex = ((logicalIndex % pageCount) + pageCount) % pageCount
            return
        }
        val n = pageCount.toFloat()
        val base = (offset - logicalIndex * w) / (n * w)
        val nearest = Math.round(base).toFloat()
        animateOffsetTo(logicalIndex * w + nearest * n * w, animate)
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val w = MeasureSpec.getSize(widthMeasureSpec)
        val h = MeasureSpec.getSize(heightMeasureSpec)
        renormalizeForWidth(w)
        setMeasuredDimension(w, h)
        val exactW = MeasureSpec.makeMeasureSpec(w, MeasureSpec.EXACTLY)
        val exactH = MeasureSpec.makeMeasureSpec(h, MeasureSpec.EXACTLY)
        for (i in 0 until childCount) {
            getChildAt(i).measure(exactW, exactH)
        }
        positionChildren()
    }

    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
        positionChildren()
        updatePageVisibility()
    }

    /**
     * Transisi FADE, bukan geser: semua halaman dilayout di posisi yang sama;
     * alpha tiap halaman dihitung dari jarak wrap-nya terhadap `offset` (dalam halaman).
     * Halaman induk (Super App / App Drawer) memudar — ikon TIDAK PERNAH terlihat setengah
     * di tepi layar saat berganti halaman (keluhan: ikon di sisi kiri/kanan saat slide).
     * Loop sirkular, snap, & deteksi double-tap/swipe vertikal tidak berubah.
     */
    private fun positionChildren() {
        val w = width
        if (w <= 0 || childCount == 0) return
        // Penyembuh mandiri: pada posisi DIAM (tidak ada drag, tidak ada animasi),
        // offset harus selalu kelipatan lebar halaman. Tap di searchbar/knob tidak
        // melewati pager, jadi potongan animasi bisa tertinggal selamanya — tutup di sini.
        if (mode == MODE_IDLE && animator?.isRunning != true && childCount > 0) {
            val snapped = Math.round(offset / w.toFloat()) * w.toFloat()
            if (abs(offset - snapped) > 0.5f) {
                settleNormalized(snapped)
            }
        }
        val idle = mode == MODE_IDLE && animator?.isRunning != true
        val total = childCount * w.toFloat()
        for (i in 0 until childCount) {
            val child = getChildAt(i)
            child.layout(0, 0, w, height)
            var raw = offset - i * w.toFloat()
            raw %= total
            if (raw > total / 2f) raw -= total
            if (raw < -total / 2f) raw += total
            val distPages = abs(raw) / w.toFloat()
            val alpha = (1f - distPages).coerceIn(0f, 1f)
            if (idle) {
                val show = i == pageIndex
                child.visibility = if (show) VISIBLE else GONE
                child.alpha = if (show) 1f else 0f
            } else {
                child.visibility = if (alpha <= 0.01f) GONE else VISIBLE
                child.alpha = alpha
            }
        }
    }

    private fun setOffset(value: Float) {
        offset = value
        positionChildren()
    }

    private fun beginGesture(ev: MotionEvent) {
        downX = ev.x
        downY = ev.y
        startOffset = offset
        mode = MODE_PENDING
        tracker?.recycle()
        tracker = VelocityTracker.obtain().apply { addMovement(ev) }
    }

    private fun recycleTracker() {
        tracker?.recycle()
        tracker = null
    }

    override fun onInterceptTouchEvent(ev: MotionEvent): Boolean {
        if (lockTouch || !gestureEnabled) return false
        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                settleOnTouchDown()
                beginGesture(ev)
                return false // beri kesempatan anak menerima; area kosong akan kembali ke onTouchEvent
            }
            MotionEvent.ACTION_MOVE -> {
                tracker?.addMovement(ev)
                val dx = ev.x - downX
                val dy = ev.y - downY
                if (mode == MODE_PENDING && abs(dx) > slop && abs(dx) > abs(dy) * 1.2f) {
                    mode = MODE_HORIZONTAL
                    animator?.cancel()
                    updatePageVisibility() // lampirkan tetangga untuk geser
                    return true // anak menerima ACTION_CANCEL; pager mengambil alih
                }
                return mode == MODE_HORIZONTAL
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                mode = MODE_IDLE
                recycleTracker()
                return false
            }
            else -> return mode == MODE_HORIZONTAL
        }
    }

    override fun onTouchEvent(ev: MotionEvent): Boolean {
        if (lockTouch || !gestureEnabled) return false
        val w = width
        if (w <= 0 || childCount == 0) return false
        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                // Tidak ada anak yang menerima: area kosong — pager memegang aliran.
                settleOnTouchDown()
                if (mode == MODE_IDLE || mode == MODE_PENDING) beginGesture(ev)
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                tracker?.addMovement(ev)
                if (mode == MODE_PENDING) {
                    val dx = ev.x - downX
                    val dy = ev.y - downY
                    if (abs(dx) > slop && abs(dx) > abs(dy) * 1.2f) {
                        mode = MODE_HORIZONTAL
                        animator?.cancel()
                        updatePageVisibility() // lampirkan tetangga untuk geser
                    } else if (abs(dy) > slop && abs(dy) > abs(dx) * 1.2f) {
                        mode = MODE_VERTICAL
                    }
                }
                if (mode == MODE_HORIZONTAL) {
                    setOffset(startOffset - (ev.x - downX))
                }
                return true
            }
            MotionEvent.ACTION_UP -> {
                tracker?.apply { addMovement(ev); computeCurrentVelocity(1000) }
                val vx = tracker?.xVelocity ?: 0f
                val vy = tracker?.yVelocity ?: 0f
                recycleTracker()
                val dx = ev.x - downX
                val dy = ev.y - downY
                when (mode) {
                    MODE_HORIZONTAL -> {
                        val startPage = Math.round(startOffset / w)
                        val swipeLeft = (abs(vx) > 800f && vx < 0) || (abs(vx) <= 800f && dx < -w * 0.22f)
                        val swipeRight = (abs(vx) > 800f && vx > 0) || (abs(vx) <= 800f && dx > w * 0.22f)
                        val target = when {
                            swipeLeft -> startPage + 1
                            swipeRight -> startPage - 1
                            else -> Math.round(offset / w)
                        }
                        updatePageVisibility() // animasi snap: tetangga tetap digambar selama transisi
        animateOffsetTo(target * w.toFloat(), true)
                    }
                    MODE_VERTICAL -> verticalSwipeListener?.invoke(dy, vy)
                    else -> { // tap di area kosong: deteksi double-tap
                        val now = SystemClock.uptimeMillis()
                        val dxT = ev.x - lastTapX
                        val dyT = ev.y - lastTapY
                        if (now - lastTapTime < 320 && kotlin.math.abs(dxT) < slop * 2 && kotlin.math.abs(dyT) < slop * 2) {
                            lastTapTime = 0L
                            doubleTapListener?.invoke()
                        } else {
                            lastTapTime = now
                            lastTapX = ev.x
                            lastTapY = ev.y
                        }
                    }
                }
                mode = MODE_IDLE
                return true
            }
            MotionEvent.ACTION_CANCEL -> {
                recycleTracker()
                if (mode == MODE_HORIZONTAL) {
                    settleNormalized(Math.round(offset / w) * w.toFloat())
                }
                mode = MODE_IDLE
                return true
            }
            else -> return true
        }
    }

    private fun animateOffsetTo(target: Float, animate: Boolean) {
        animator?.cancel()
        updatePageVisibility() // pastikan tetangga digambar selama animasi
        if (!animate) {
            settleNormalized(target)
            return
        }
        val from = offset
        val pages = abs(target - from) / width.coerceAtLeast(1).toFloat()
        animator = ValueAnimator.ofFloat(from, target).apply {
            duration = (200f + 120f * pages).coerceAtMost(400f).toLong()
            interpolator = AccelerateDecelerateInterpolator()
            addUpdateListener { setOffset(it.animatedValue as Float) }
            addListener(object : android.animation.AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: android.animation.Animator) {
                    settleNormalized(target)
                }
            })
            start()
        }
    }

    private fun settleNormalized(target: Float) {
        val n = pageCount
        if (n == 0) return
        val total = n * width.toFloat()
        var normalized = target % total
        if (normalized < 0) normalized += total
        setOffset(normalized)
        val logical = (Math.round(normalized / width) % n).toInt()
        pageIndex = logical
        updatePageVisibility()
        pageListener?.invoke(logical) // idempotent di pemanggil
    }

    /**
     * Hanya halaman AKTIF yang digambar saat posisi diam. Halaman tetangga di-GONE,
     * sehingga mustahil tampak dari tepi layar — apa pun kondisi window/perangkat.
     * Saat drag atau animasi berjalan, semua halaman dilampirkan agar geser terasa utuh,
     * lalu dilepas lagi saat diam.
     */
    private fun updatePageVisibility() {
        val idle = mode == MODE_IDLE && animator?.isRunning != true
        for (i in 0 until childCount) {
            val shouldShow = !idle || i == pageIndex
            getChildAt(i).visibility = if (shouldShow) VISIBLE else GONE
        }
    }

    private companion object {
        const val MODE_IDLE = 0
        const val MODE_PENDING = 1
        const val MODE_HORIZONTAL = 2
        const val MODE_VERTICAL = 3
    }
}
