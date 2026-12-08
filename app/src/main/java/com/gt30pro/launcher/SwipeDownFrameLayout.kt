package com.gt30pro.launcher

import android.content.Context
import android.util.AttributeSet
import android.view.MotionEvent
import android.widget.FrameLayout
import kotlin.math.abs

/**
 * Layar hitam GTKeyboard: anak-anaknya (tombol saran) tetap menerima tap,
 * sementara gesekan vertikal (naik/turun) diintersep untuk laci aksi cepat.
 */
class SwipeDownFrameLayout @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : FrameLayout(context, attrs) {

    var onSwipeDown: (() -> Unit)? = null
    var onSwipeUp: (() -> Unit)? = null

    private var startX = 0f
    private var startY = 0f
    private var swiping = false
    private val slop = 18f * resources.displayMetrics.density * 0.75f

    override fun onInterceptTouchEvent(ev: MotionEvent): Boolean {
        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                startX = ev.rawX
                startY = ev.rawY
                swiping = false
                return false
            }
            MotionEvent.ACTION_MOVE -> {
                val dy = ev.rawY - startY
                val dx = ev.rawX - startX
                if (!swiping && abs(dy) > slop && abs(dy) > abs(dx) * 1.2f) {
                    swiping = true
                    return true
                }
                return false
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> swiping = false
        }
        return false
    }

    override fun onTouchEvent(ev: MotionEvent): Boolean {
        if (!swiping) return super.onTouchEvent(ev)
        when (ev.actionMasked) {
            MotionEvent.ACTION_UP -> {
                val dy = ev.rawY - startY
                if (dy > 0) onSwipeDown?.invoke() else onSwipeUp?.invoke()
                swiping = false
            }
            MotionEvent.ACTION_CANCEL -> swiping = false
        }
        return true
    }
}
