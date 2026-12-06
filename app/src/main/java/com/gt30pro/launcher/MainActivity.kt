package com.gt30pro.launcher

import android.app.Activity
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.MotionEvent
import android.view.VelocityTracker
import android.view.View
import android.view.WindowManager
import android.view.animation.AccelerateInterpolator
import android.view.animation.DecelerateInterpolator
import kotlin.math.abs

/**
 * GT30 Pro home screen + Super App shell.
 *
 * Fase kerangka: homescreen masih kosong (latar #ebecf0 ala referensi
 * neumorfik). Swipe ke atas membuka halaman Super App — isinya belum ada,
 * akan dibangun dari awal. Swipe ke bawah atau tombol Back menutupnya.
 */
class MainActivity : Activity() {

    private lateinit var superAppScreen: View
    private var superAppOpen = false
    private var touchDownY = 0f
    private var touchDownX = 0f
    private var velocityTracker: VelocityTracker? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.apply {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                setDecorFitsSystemWindows(false)
            } else {
                @Suppress("DEPRECATION")
                addFlags(WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS)
            }
            statusBarColor = Color.TRANSPARENT
            navigationBarColor = Color.TRANSPARENT
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            window.insetsController?.setSystemBarsAppearance(
                android.view.WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS or
                    android.view.WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS,
                android.view.WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS or
                    android.view.WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS,
            )
        } else {
            @Suppress("DEPRECATION")
            window.decorView.systemUiVisibility =
                View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
        }

        setContentView(R.layout.activity_main)
        superAppScreen = findViewById(R.id.superAppScreen)
        installSwipeGestures()
    }

    /** Swipe atas di homescreen membuka Super App; swipe bawah menutupnya. */
    private fun installSwipeGestures() {
        val root = findViewById<View>(R.id.homeRoot)
        root.setOnTouchListener { _, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    touchDownY = event.rawY
                    touchDownX = event.rawX
                    velocityTracker?.recycle()
                    velocityTracker = VelocityTracker.obtain().apply { addMovement(event) }
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    velocityTracker?.addMovement(event)
                    true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    velocityTracker?.apply { addMovement(event); computeCurrentVelocity(1000) }
                    val dy = event.rawY - touchDownY
                    val vy = velocityTracker?.yVelocity ?: 0f
                    val threshold = dp(72).toFloat()
                    val isVertical = abs(dy) > dp(24) && abs(dy) > abs(event.rawX - touchDownX)
                    if (isVertical) {
                        if (!superAppOpen && (dy < -threshold || vy < -700f)) {
                            openSuperApp()
                        } else if (superAppOpen && (dy > threshold || vy > 700f)) {
                            closeSuperApp()
                        }
                    }
                    velocityTracker?.recycle()
                    velocityTracker = null
                    true
                }
                else -> false
            }
        }
        // Ketuk pill grabber juga membuka Super App.
        findViewById<View>(R.id.homeGrabber).setOnClickListener { openSuperApp() }
    }

    private fun openSuperApp() {
        if (superAppOpen) return
        superAppOpen = true
        superAppScreen.visibility = View.VISIBLE
        superAppScreen.post {
            superAppScreen.translationY = superAppScreen.height.toFloat()
            superAppScreen.alpha = 0.9f
            superAppScreen.animate()
                .translationY(0f)
                .alpha(1f)
                .setDuration(380)
                .setInterpolator(DecelerateInterpolator(1.5f))
                .start()
        }
    }

    private fun closeSuperApp() {
        if (!superAppOpen) return
        superAppOpen = false
        superAppScreen.animate()
            .translationY(superAppScreen.height.toFloat())
            .alpha(0.9f)
            .setDuration(260)
            .setInterpolator(AccelerateInterpolator(1.3f))
            .withEndAction { superAppScreen.visibility = View.GONE }
            .start()
    }

    @Suppress("DEPRECATION")
    override fun onBackPressed() {
        if (superAppOpen) closeSuperApp() else super.onBackPressed()
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()
}
