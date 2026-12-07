package com.gt30pro.launcher

import android.app.Activity
import android.app.AlertDialog
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.MotionEvent
import android.view.VelocityTracker
import android.view.View
import android.view.ViewGroup
import android.view.WindowInsets
import android.view.WindowManager
import android.view.animation.AccelerateInterpolator
import android.view.animation.DecelerateInterpolator
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.view.inputmethod.EditorInfo
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.io.File
import kotlin.math.abs

/**
 * GT30 Pro home screen + Super App.
 *
 * Homescreen adalah solid #EBECF0 (referensi kit neumorphic). Swipe up membuka
 * Super App — built-in launcher apps shown as app icons. The first built-in
 * app is Jam: a full-screen neumorphic analog clock with digital time + date.
 * Swipe down / Back closes the Jam screen, then the Super App.
 */
class MainActivity : Activity() {

    private lateinit var superAppScreen: View
    private lateinit var jamScreen: View
    private lateinit var digitalTime: TextView
    private lateinit var dateText: TextView
    private var superAppOpen = false
    private var jamOpen = false
    private var touchDownY = 0f
    private var touchDownX = 0f
    private var velocityTracker: VelocityTracker? = null

    private val uiHandler = Handler(Looper.getMainLooper())
    private val clockTicker = object : Runnable {
        override fun run() {
            if (jamOpen) updateDigitalTime()
            uiHandler.postDelayed(this, 500)
        }
    }

    private val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())
    private val dateFormat = SimpleDateFormat("EEEE, d MMMM yyyy", Locale("id", "ID"))

    override fun onCreate(savedInstanceState: Bundle?) {
        installCrashCapture()
        val previousCrash = try {
            File(filesDir, "crash.txt").takeIf { it.exists() && it.length() > 0 }?.readText()
        } catch (_: Exception) {
            null
        }
        super.onCreate(savedInstanceState)

        try {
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

        setContentView(R.layout.activity_main)
        // Angkat konten ke atas keyboard (keyboard tidak menutupi searchbar/switch)
        findViewById<View>(R.id.homeRoot).setOnApplyWindowInsetsListener { v, insets ->
            // PENTING: hanya beri padding bila keyboard BENAR-BENAR terlihat.
            // ROM tertentu melaporkan ime() != 0 walaupun keyboard tertutup,
            // sehingga tinggi konten menjadi lebih pendek dari layar dan
            // semua bayangan di dalam jendela terpotong di garis tepi jendela.
            val imeVisible = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                insets.isVisible(WindowInsets.Type.ime())
            } else {
                @Suppress("DEPRECATION")
                insets.systemWindowInsetBottom > 0
            }
            val imeBottom = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                insets.getInsets(WindowInsets.Type.ime()).bottom
            } else {
                @Suppress("DEPRECATION")
                insets.systemWindowInsetBottom
            }
            v.setPadding(0, 0, 0, if (imeVisible) imeBottom else 0)
            insets
        }
        applySystemBars()
        superAppScreen = findViewById(R.id.superAppScreen)
        jamScreen = findViewById(R.id.jamScreen)
        digitalTime = findViewById(R.id.digitalTime)
        dateText = findViewById(R.id.dateText)

        findViewById<View>(R.id.jamBackButton).setOnClickListener { closeJam() }
        // tombol cari kini di dalam searchbar (ikon magnifier, ketuk = cari aplikasi)
        buildBuiltInApps()
        installSearchFilter()
        installSwipeGestures()
        uiHandler.post(clockTicker)
        } catch (t: Throwable) {
            try {
                File(filesDir, "crash.txt").writeText(t.stackTraceToString())
            } catch (_: Exception) {
            }
            showFatalError(t)
            return
        }
        if (previousCrash != null) showPreviousCrashDialog(previousCrash)
    }

    /**
     * Penangkap crash global: simpan stack trace ke file internal `crash.txt`
     * lalu teruskan ke handler bawaan agar sistem tetap menampilkan "berhenti".
     */
    private fun installCrashCapture() {
        val prev = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            try {
                val info = packageManager.getPackageInfo(packageName, 0)
                File(filesDir, "crash.txt").writeText(
                    "GT30 Pro Launcher v${info.versionName} (code ${info.longVersionCode})\n\n${error.stackTraceToString()}",
                )
            } catch (_: Exception) {
            }
            prev?.uncaughtException(thread, error)
        }
    }

    /** Tampilkan crash yang tercatat sebelumnya (bila ada), lalu hapus catatannya. */
    private fun showPreviousCrashDialog(text: String) {
        try {
            AlertDialog.Builder(this)
                .setTitle("Crash terakhir tercatat")
                .setMessage(text.take(4000))
                .setPositiveButton("Salin & tutup") { _, _ ->
                    try {
                        val clip = getSystemService(CLIPBOARD_SERVICE) as android.content.ClipboardManager
                        clip.setPrimaryClip(android.content.ClipData.newPlainText("crash", text))
                    } catch (_: Exception) {
                    }
                }
                .setOnDismissListener {
                    try {
                        File(filesDir, "crash.txt").delete()
                    } catch (_: Exception) {
                    }
                }
                .show()
        } catch (_: Exception) {
        }
    }

    /** Tampilkan kesalahan fatal di layar alih-alih menutup diam-diam. */
    private fun showFatalError(t: Throwable) {
        try {
            AlertDialog.Builder(this)
                .setTitle("Terjadi kesalahan")
                .setMessage(t.stackTraceToString().take(4000))
                .setPositiveButton("Tutup") { _, _ -> finish() }
                .setOnCancelListener { finish() }
                .show()
        } catch (_: Exception) {
            finish()
        }
    }

    /**
     * Atur tampilan bilah sistem (ikon gelap + layar penuh).
     * HARUS dipanggil SETELAH setContentView: DecorView belum ada sebelumnya,
     * sehingga window.insetsController melempar NullPointerException
     * di Android 16 (PhoneWindow.getInsetsController).
     */
    private fun applySystemBars() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                window.insetsController?.setSystemBarsAppearance(
                    android.view.WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS,
                    android.view.WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS,
                )
            } else {
                @Suppress("DEPRECATION")
                window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
            }
            hideStatusBar()
        } catch (_: Exception) {
        }
    }

    /** Sembunyikan status bar (layar penuh). Dipanggil lagi setiap window fokus. */
    private fun hideStatusBar() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                window.insetsController?.hide(WindowInsets.Type.statusBars())
            } else {
                @Suppress("DEPRECATION")
                window.decorView.systemUiVisibility =
                    View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
                        View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
                        View.SYSTEM_UI_FLAG_FULLSCREEN or
                        View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
            }
        } catch (_: Exception) {
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideStatusBar()
    }

    /**
     * Cari aplikasi berdasarkan teks di bar: ditekan tombol cari
     * (ikon kaca pembesar) atau tombol "Search" di keyboard.
     */
    private fun installSearchFilter() {
        val grid = findViewById<LinearLayout>(R.id.superAppGrid)
        val input = findViewById<EditText>(R.id.superAppSearch)
        val apply = {
            val q = input.text?.toString()?.trim()?.lowercase(Locale.getDefault()).orEmpty()
            for (i in 0 until grid.childCount) {
                val child = grid.getChildAt(i)
                val name = (child.tag as? String).orEmpty()
                child.visibility = if (q.isEmpty() || name.contains(q)) View.VISIBLE else View.GONE
            }
        }
        findViewById<View>(R.id.superAppSearchButton).setOnClickListener { apply() }
        input.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                apply()
                true
            } else {
                false
            }
        }
    }

    /** Super App menampilkan aplikasi bawaan launcher sebagai ikon aplikasi. */
    private fun buildBuiltInApps() {
        val grid = findViewById<LinearLayout>(R.id.superAppGrid)
        grid.addView(
            createAppIconCell(
                iconRes = R.drawable.ic_sa_jam,
                label = "Jam",
            ) { openJam() },
        )
    }

    private fun createAppIconCell(
        iconRes: Int,
        label: String,
        onClick: () -> Unit,
    ): View {
        val cell = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            tag = label.lowercase(Locale.getDefault())
            // wrap_content agar sel membungkus ikon; pitch 10.5 mm (6 kolom pas 0.5..6.5 cm di area 60 mm)
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            ).apply {
                marginEnd = mm(3f) /* 3 mm, sama dengan pratinjau */
                bottomMargin = -mm(1.6f) /* sisi bawah tile tepat di garis grid (y=2 cm) seperti pratinjau */
            }
            isClickable = true
            isFocusable = true
            contentDescription = "Buka $label"
            setOnClickListener { onClick() }
        }
        /* SoftTileView: bounds 47.25dp + ruang bayangan internal (artwork 0.75cm); glyph ikon aplikasi 75% */
        cell.addView(SoftTileView(this, iconRes = iconRes).apply { glyphScale = 0.75f })
        return cell
    }

    /** Swipe atas di homescreen membuka Super App; swipe bawah menutup Jam / Super App. */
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
                        if (jamOpen) {
                            if (dy > threshold || vy > 700f) closeJam()
                        } else if (!superAppOpen) {
                            if (dy < -threshold || vy < -700f) openSuperApp()
                        } else {
                            if (dy > threshold || vy > 700f) closeSuperApp()
                        }
                    }
                    velocityTracker?.recycle()
                    velocityTracker = null
                    true
                }
                else -> false
            }
        }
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

    private fun openJam() {
        if (jamOpen) return
        jamOpen = true
        updateDigitalTime()
        jamScreen.visibility = View.VISIBLE
        jamScreen.post {
            jamScreen.translationY = jamScreen.height.toFloat()
            jamScreen.alpha = 0.9f
            jamScreen.animate()
                .translationY(0f)
                .alpha(1f)
                .setDuration(340)
                .setInterpolator(DecelerateInterpolator(1.4f))
                .start()
        }
    }

    private fun closeJam() {
        if (!jamOpen) return
        jamOpen = false
        jamScreen.animate()
            .translationY(jamScreen.height.toFloat())
            .alpha(0.9f)
            .setDuration(240)
            .setInterpolator(AccelerateInterpolator(1.3f))
            .withEndAction { jamScreen.visibility = View.GONE }
            .start()
    }

    private fun updateDigitalTime() {
        val now = Calendar.getInstance().time
        digitalTime.text = timeFormat.format(now)
        dateText.text = dateFormat.format(now).replaceFirstChar { it.uppercase(Locale("id", "ID")) }
    }

    @Suppress("DEPRECATION")
    override fun onBackPressed() {
        when {
            jamOpen -> closeJam()
            superAppOpen -> closeSuperApp()
            else -> super.onBackPressed()
        }
    }

    override fun onDestroy() {
        uiHandler.removeCallbacks(clockTicker)
        super.onDestroy()
    }

    private fun mm(value: Float): Int =
        (value * 6.3f * resources.displayMetrics.density).toInt()

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

}
