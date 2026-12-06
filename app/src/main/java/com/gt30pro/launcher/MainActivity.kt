package com.gt30pro.launcher

import android.app.Activity
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.MotionEvent
import android.view.VelocityTracker
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.view.animation.AccelerateInterpolator
import android.view.animation.DecelerateInterpolator
import android.widget.GridLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import kotlin.math.abs

/**
 * GT30 Pro home screen + Super App shell.
 *
 * Fase kerangka: homescreen masih kosong (latar #ebecf0 ala referensi
 * neumorfik). Swipe ke atas membuka halaman Super App berisi kartu-kartu
 * modul bawaan (Jam, Kalender, Catatan, Jadwal, Cuaca). Modulnya belum
 * berisi apa-apa — ketukan hanya menampilkan toast "segera hadir".
 * Integrasi lintas modul lewat satu storage internal menyusul.
 */
class MainActivity : Activity() {

    private lateinit var superAppScreen: View
    private lateinit var homeScreen: View
    private var superAppOpen = false
    private var touchDownY = 0f
    private var touchDownX = 0f
    private var velocityTracker: VelocityTracker? = null

    /** Kartu modul kerangka: nama, ikon, latar tile. */
    private val modules = listOf(
        Triple("Jam", R.drawable.ic_sa_clock, R.drawable.bg_sa_tile_blue),
        Triple("Kalender", R.drawable.ic_sa_calendar, R.drawable.bg_sa_tile_amber),
        Triple("Catatan", R.drawable.ic_sa_note, R.drawable.bg_sa_tile_green),
        Triple("Jadwal", R.drawable.ic_sa_timetable, R.drawable.bg_sa_tile_pink),
        Triple("Cuaca", R.drawable.ic_sa_weather, R.drawable.bg_sa_tile_sky),
    )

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
        homeScreen = findViewById(R.id.homeScreen)
        superAppScreen = findViewById(R.id.superAppScreen)

        buildModuleGrid()
        installSwipeGestures()
    }

    /** Buat kartu modul secara terprogram agar mudah ditambah/diubah. */
    private fun buildModuleGrid() {
        val grid = findViewById<GridLayout>(R.id.superAppGrid)
        for ((name, iconRes, tileRes) in modules) {
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setBackgroundResource(R.drawable.bg_sa_card)
                elevation = dp(6).toFloat()
                val lp = GridLayout.LayoutParams(
                    GridLayout.spec(GridLayout.UNDEFINED, 1f),
                    GridLayout.spec(GridLayout.UNDEFINED, 1f),
                ).apply {
                    width = 0
                    height = dp(104)
                    setMargins(dp(6), dp(6), dp(6), dp(6))
                }
                layoutParams = lp
                isClickable = true
                isFocusable = true
                contentDescription = "Modul $name (segera hadir)"
                setOnClickListener {
                    Toast.makeText(this@MainActivity, "Modul $name segera hadir", Toast.LENGTH_SHORT).show()
                }
            }

            val tile = ImageView(this).apply {
                setBackgroundResource(tileRes)
                setImageResource(iconRes)
                layoutParams = LinearLayout.LayoutParams(dp(56), dp(56))
            }
            val label = TextView(this).apply {
                text = name
                textSize = 13f
                setTextColor(getColor(R.color.sa_text))
                gravity = Gravity.CENTER
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                ).apply { topMargin = dp(8) }
            }
            card.addView(tile)
            card.addView(label)
            grid.addView(card)
        }
    }

    /** Swipe atas di homescreen membuka Super App; swipe bawah menutupnya. */
    private fun installSwipeGestures() {
        val root = findViewById<View>(R.id.homeRoot)
        root.setOnTouchListener { view, event ->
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
        // Ketuk pill grabber juga membuka Super App (membantu pengguna yang tidak tahu gestur).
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
