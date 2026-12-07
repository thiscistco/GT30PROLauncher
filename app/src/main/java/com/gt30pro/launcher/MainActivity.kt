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
import android.content.ComponentName
import android.content.Intent
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.widget.Toast
import android.text.TextWatcher
import android.provider.Settings
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.io.File
import kotlin.math.abs

/**
 * GT30 Pro home screen + Super App + App Drawer.
 *
 * Homescreen adalah solid #EBECF0 (referensi kit neumorphic). Swipe up membuka
 * Super App — built-in launcher apps shown as app icons. The first built-in
 * app is Jam: a full-screen neumorphic analog clock with digital time + date.
 * Tombol switch di bar bawah: knob KIRI = halaman Super App, knob KANAN = halaman
 * App Drawer (daftar aplikasi terpasang di perangkat, dipaginasi 5x5 per halaman).
 * Geser horizontal di area ikon mengganti halaman / posisi knob; loop sirkular —
 * swipe kiri dari halaman terakhir App Drawer kembali ke halaman Super App.
 * Swipe down / Back closes the Jam screen, then the Super App.
 */
class MainActivity : Activity() {

    private lateinit var superAppScreen: View
    private lateinit var jamScreen: View
    private lateinit var digitalTime: TextView
    private lateinit var dateText: TextView
    private var superAppOpen = false
    private var jamOpen = false
    private var settingsOpen = false
    private var pagerSyncing = false
    private data class SearchEntry(val view: View, val nameLower: String, val open: () -> Unit)
    private val searchEntries = mutableListOf<SearchEntry>()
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
    private val DRAWER_COLS = 5
    private val DRAWER_ROWS = 10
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
        // Tombol raised: background oval & animasi terpencet dipasang dari KODE
        // (bukan file resource) agar tetap tampil walau file drawable/animator di APK
        // tidak bisa dibaca pada sebagian perangkat.
        applyRaisedButtonStyle()
        superAppScreen = findViewById(R.id.superAppScreen)
        jamScreen = findViewById(R.id.jamScreen)
        digitalTime = findViewById(R.id.digitalTime)
        dateText = findViewById(R.id.dateText)

        findViewById<View>(R.id.jamBackButton).setOnClickListener { closeJam() }
        findViewById<View>(R.id.settingsBackButton).setOnClickListener { closeSettings() }
        // Gear: halaman Super App -> Pengaturan Launcher; halaman App Drawer -> Pengaturan perangkat
        findViewById<View>(R.id.superAppSettings).setOnClickListener {
            val pager = findViewById<HorizontalPagerView>(R.id.superAppPager)
            if (pager.pageIndex == 0) openSettings() else openDeviceSettings()
        }
        try {
            val pi = packageManager.getPackageInfo(packageName, 0)
            findViewById<android.widget.TextView>(R.id.settingsVersionText).text =
                "${pi.versionName} (${pi.longVersionCode})"
        } catch (_: Exception) {
        }
        // tombol cari kini di dalam searchbar (ikon magnifier, ketuk = cari aplikasi)
        buildPagerPages()
        wireSwitchAndPager()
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
     * Pencarian LANGSUNG saat mengetik (tanpa tombol cari): grid menyaring
     * aplikasi yang cocok di halaman yang sedang terbuka. Jika hanya satu
     * aplikasi cocok, aplikasi itu langsung dibuka. Jika input kosong,
     * semua aplikasi ditampilkan kembali sesuai halaman yang terbuka.
     * Tombol cari / tombol Search di keyboard tetap berfungsi sama.
     */
    private fun installSearchFilter() {
        val input = findViewById<EditText>(R.id.superAppSearch)
        val apply = {
            val q = input.text?.toString()?.trim()?.lowercase(Locale.getDefault()).orEmpty()
            var visible = 0
            var single: SearchEntry? = null
            for (entry in searchEntries) {
                val match = q.isEmpty() || entry.nameLower.contains(q)
                entry.view.visibility = if (match) View.VISIBLE else View.GONE
                if (match) {
                    visible++
                    if (single == null) single = entry
                }
            }
            if (q.isNotEmpty() && visible == 1) {
                input.text?.clear() // jangan buka otomatis lagi saat kembali ke launcher
                single?.open?.invoke()
            }
        }
        input.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, st: Int, c: Int, a: Int) {}
            override fun onTextChanged(s: CharSequence?, st: Int, b: Int, c: Int) {}
            override fun afterTextChanged(s: android.text.Editable?) { apply() }
        })
        input.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                apply()
                true
            } else {
                false
            }
        }
    }

    private data class DrawerApp(val label: String, val pkg: String, val act: String, val icon: Drawable)

    /** Halaman 0 = Super App (ikon bawaan); halaman 1..N = App Drawer (aplikasi terpasang). */
    private fun buildPagerPages() {
        val pager = findViewById<HorizontalPagerView>(R.id.superAppPager)
        pager.addView(buildSuperAppPage())
        for (page in buildDrawerPages()) {
            pager.addView(page)
        }
    }

    /** Halaman Super App: satu baris ikon bawaan, menempel di bawah (sama seperti sebelumnya). */
    private fun buildSuperAppPage(): View {
        val page = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.BOTTOM
            setBackgroundColor(Color.parseColor("#EBECF0"))
            clipChildren = false
            clipToPadding = false
            // ruang bayangan ikon di tepi bawah (atas-bawah) saja; horizontal flush (sejajar switch & voice)
            // clip di level halaman = batas akhir shadow (tidak tembus ke halaman lain)
            clipChildren = true
            clipToPadding = true
            setPadding(0, 0, 0, mm(2f))
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            )
        }
        page.addView(
            createAppIconCell(
                iconRes = R.drawable.ic_sa_jam,
                label = "Jam",
            ) { openJam() },
        )
        return page
    }

    /** Oval raised #F2F3F7 + animasi sink (scale) saat terpencet — semuanya lewat kode. */
    private fun applyRaisedButtonStyle() {
        val raisedIds = intArrayOf(
            R.id.superAppSettings,
            R.id.superAppVoice,
            R.id.jamBackButton,
            R.id.settingsBackButton,
        )
        for (id in raisedIds) {
            val v = findViewById<View>(id)
            v.background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#F2F3F7"))
            }
            v.setOnTouchListener { view, event ->
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        view.animate().scaleX(0.94f).scaleY(0.94f).setDuration(90).start()
                        false
                    }
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                        view.animate().scaleX(1f).scaleY(1f).setDuration(150).start()
                        false
                    }
                    else -> false
                }
            }
        }
    }

    /** Sinkron dua arah: tap switch <-> halaman pager (loop kedua arah). */
    private fun wireSwitchAndPager() {
        val pager = findViewById<HorizontalPagerView>(R.id.superAppPager)
        val toggle = findViewById<ToggleView>(R.id.superAppToggle)
        pager.setOnPageChangeListener { page ->
            if (pagerSyncing) return@setOnPageChangeListener
            pagerSyncing = true
            toggle.setSwitchState(page != 0, true)
            pagerSyncing = false
        }
        toggle.setOnSwitchListener { on ->
            if (pagerSyncing) return@setOnSwitchListener
            pagerSyncing = true
            pager.setPage(if (on) 1 else 0)
            pagerSyncing = false
        }
        // Area kosong pager: swipe bawah menutup Super App (sama seperti area lain)
        pager.setOnVerticalSwipeListener { dy, vy ->
            val threshold = dp(72).toFloat()
            if (dy > threshold || vy > 700f) closeSuperApp()
        }
    }

    /** Daftar aplikasi LAUNCHER terpasang (mengecualikan launcher ini sendiri), dipaginasi 5x5. */
    private fun buildDrawerPages(): List<View> {
        val apps = try {
            val pm = packageManager
            val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(intent, 0)
                .asSequence()
                .filter { it.activityInfo?.packageName != packageName }
                .mapNotNull { ri ->
                    val ai = ri.activityInfo ?: return@mapNotNull null
                    val label = ri.loadLabel(pm)?.toString()?.trim().orEmpty().ifEmpty { ai.name }
                    DrawerApp(label, ai.packageName, ai.name, ri.loadIcon(pm))
                }
                .sortedBy { it.label.lowercase(Locale.getDefault()) }
                .toList()
        } catch (_: Exception) {
            emptyList()
        }
        if (apps.isEmpty()) {
            val page = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setBackgroundColor(Color.parseColor("#EBECF0"))
                clipChildren = false
                clipToPadding = false
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT,
                )
            }
            page.addView(TextView(this).apply {
                text = "Tidak ada aplikasi terpasang"
                setTextColor(Color.parseColor("#8B909E"))
                textSize = 13f
                gravity = Gravity.CENTER
            })
            return listOf(page)
        }
        val perPage = DRAWER_COLS * DRAWER_ROWS
        return apps.chunked(perPage).map { chunk ->
            // Grid di-anchor ke bawah (sama seperti halaman Super App) agar posisi ikon
            // identik saat berpindah halaman; tinggi baris mengikuti ikon, bukan diregangkan.
            val page = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.BOTTOM
                setBackgroundColor(Color.parseColor("#EBECF0"))
                clipChildren = false
                clipToPadding = false
                setPadding(0, 0, 0, mm(2f))
                clipChildren = true
                clipToPadding = true
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT,
                )
            }
            val rows = (chunk.size + DRAWER_COLS - 1) / DRAWER_COLS
            for (r in 0 until rows) {
                val row = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    clipChildren = false
                    clipToPadding = false
                    layoutParams = LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                    )
                }
                val rowApps = chunk.drop(r * DRAWER_COLS).take(DRAWER_COLS)
                rowApps.forEachIndexed { i, app ->
                    if (i > 0) row.addView(createRowSpacer())
                    row.addView(createDrawerIconCell(app))
                }
                page.addView(row)
            }
            page
        }
    }

    private fun createRowSpacer(): View = View(this).apply {
        layoutParams = LinearLayout.LayoutParams(0, 1, 1f)
    }

    /** Sel App Drawer: tile raised (ikon asli aplikasi), tanpa label teks. */
    private fun createDrawerIconCell(app: DrawerApp): View {
        val cell = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            clipChildren = false
            clipToPadding = false
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            )
            tag = app.label.lowercase(Locale.getDefault())
            isClickable = true
            isFocusable = true
            contentDescription = "Buka ${app.label}"
            setOnClickListener { launchDrawerApp(app) }
        }
        cell.addView(SoftTileView(this).apply {
            glyphScale = 0.75f
            setGlyphDrawable(app.icon)
        })
        searchEntries.add(SearchEntry(cell, app.label.lowercase(Locale.getDefault())) { launchDrawerApp(app) })
        return cell
    }

    private fun launchDrawerApp(app: DrawerApp) {
        try {
            startActivity(
                Intent(Intent.ACTION_MAIN)
                    .addCategory(Intent.CATEGORY_LAUNCHER)
                    .setComponent(ComponentName(app.pkg, app.act))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED),
            )
        } catch (_: Exception) {
            Toast.makeText(this, "Tidak dapat membuka ${app.label}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun createAppIconCell(
        iconRes: Int,
        label: String,
        onClick: () -> Unit,
    ): View {
        val cell = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            clipChildren = false
            clipToPadding = false
            tag = label.lowercase(Locale.getDefault())
            // wrap_content agar sel membungkus ikon; pitch 10.5 mm (6 kolom pas 0.5..6.5 cm di area 60 mm)
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            ).apply {
                marginEnd = mm(3f) /* 3 mm, sama dengan pratinjau */
            }
            isClickable = true
            isFocusable = true
            contentDescription = "Buka $label"
            setOnClickListener { onClick() }
        }
        searchEntries.add(SearchEntry(cell, label.lowercase(Locale.getDefault())) { onClick() })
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
                        } else if (settingsOpen) {
                            if (dy > threshold || vy > 700f) closeSettings()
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

    /** Gear di halaman App Drawer: buka Pengaturan perangkat. */
    private fun openDeviceSettings() {
        try {
            startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: Exception) {
            Toast.makeText(this, "Tidak dapat membuka Pengaturan perangkat", Toast.LENGTH_SHORT).show()
        }
    }

    /** Gear di halaman Super App: buka Pengaturan Launcher. */
    private fun openSettings() {
        if (settingsOpen) return
        settingsOpen = true
        val settingsScreen = findViewById<View>(R.id.settingsScreen)
        settingsScreen.visibility = View.VISIBLE
        settingsScreen.post {
            settingsScreen.translationY = settingsScreen.height.toFloat()
            settingsScreen.alpha = 0.9f
            settingsScreen.animate()
                .translationY(0f)
                .alpha(1f)
                .setDuration(340)
                .setInterpolator(DecelerateInterpolator(1.4f))
                .start()
        }
    }

    private fun closeSettings() {
        if (!settingsOpen) return
        settingsOpen = false
        val settingsScreen = findViewById<View>(R.id.settingsScreen)
        settingsScreen.animate()
            .translationY(settingsScreen.height.toFloat())
            .alpha(0.9f)
            .setDuration(240)
            .setInterpolator(AccelerateInterpolator(1.3f))
            .withEndAction { settingsScreen.visibility = View.GONE }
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
        // Jika kursor di searchbar: back = lepaskan fokus (bukan menutup layar)
        val input = findViewById<EditText>(R.id.superAppSearch)
        if (input.hasFocus()) {
            input.clearFocus()
            try {
                val imm = getSystemService(INPUT_METHOD_SERVICE) as android.view.inputmethod.InputMethodManager
                imm.hideSoftInputFromWindow(input.windowToken, 0)
            } catch (_: Exception) {
            }
            return
        }
        when {
            jamOpen -> closeJam()
            settingsOpen -> closeSettings()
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
