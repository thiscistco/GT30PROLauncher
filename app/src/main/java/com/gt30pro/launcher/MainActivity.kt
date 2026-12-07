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
import android.widget.FrameLayout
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
import android.net.Uri
import android.os.SystemClock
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
    private var lastBlankTapTime = 0L
    private var lastBlankTapX = 0f
    private var lastBlankTapY = 0f
    private var editingIconPkg: String? = null
    private var popupDim: View? = null
    private var popupCard: View? = null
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
    private val gridPrefs by lazy { getSharedPreferences("launcher_settings", MODE_PRIVATE) }

    private fun gridCols(): Int = gridPrefs.getInt("drawer_cols", 5).coerceIn(3, 7)
    private fun gridRows(): Int = gridPrefs.getInt("drawer_rows", 10).coerceIn(2, 10)
    private fun setGridCols(v: Int) = gridPrefs.edit().putInt("drawer_cols", v.coerceIn(3, 7)).apply()
    private fun setGridRows(v: Int) = gridPrefs.edit().putInt("drawer_rows", v.coerceIn(2, 10)).apply()
    private fun doubleTapLockEnabled(): Boolean = gridPrefs.getBoolean("double_tap_lock", true)
    private fun autoOpenSingleEnabled(): Boolean = gridPrefs.getBoolean("auto_open_single", true)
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
        refreshHiddenAppsSection()
        initSettingsControls()
        findViewById<HorizontalPagerView>(R.id.superAppPager).setOnDoubleTapListener {
            if (superAppOpen) lockScreen()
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
        if (hasFocus) {
            hideStatusBar()
            if (settingsOpen) refreshPermissionsSection()
        }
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
            if (q.isNotEmpty() && visible == 1 && autoOpenSingleEnabled()) {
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
                .filter { it.activityInfo?.packageName !in hiddenApps() }
                .mapNotNull { ri ->
                    val ai = ri.activityInfo ?: return@mapNotNull null
                    val sysLabel = ri.loadLabel(pm)?.toString()?.trim().orEmpty().ifEmpty { ai.name }
                    val label = customLabel(ai.packageName) ?: sysLabel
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
        val cols = gridCols()
        val rowsPerPage = gridRows()
        val perPage = cols * rowsPerPage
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
            val rows = (chunk.size + cols - 1) / cols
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
                val rowApps = chunk.drop(r * cols).take(cols)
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
            setGlyphDrawable(iconFor(app))
        })
        cell.isLongClickable = true
        cell.setOnLongClickListener {
            showAppPopup(app)
            true
        }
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

    // ===== Persistensi ikon kustom, nama kustom & aplikasi tersembunyi =====

    private val labelPrefs by lazy { getSharedPreferences("custom_labels", MODE_PRIVATE) }

    private fun customLabel(pkg: String): String? =
        labelPrefs.getString(pkg, null)?.takeIf { it.isNotBlank() }

    private fun setCustomLabel(pkg: String, label: String?) {
        labelPrefs.edit().apply {
            if (label.isNullOrBlank()) remove(pkg) else putString(pkg, label.take(48))
        }.apply()
    }

    private val hiddenPrefs by lazy { getSharedPreferences("hidden_apps", MODE_PRIVATE) }

    private fun hiddenApps(): Set<String> =
        hiddenPrefs.getStringSet("pkgs", emptySet()) ?: emptySet()

    private fun setHiddenApps(value: Set<String>) {
        hiddenPrefs.edit().putStringSet("pkgs", value).apply()
    }

    private val iconDir by lazy { java.io.File(filesDir, "icons").apply { mkdirs() } }

    private fun customIconFile(pkg: String) =
        java.io.File(iconDir, pkg.replace(Regex("[^A-Za-z0-9_.-]"), "_") + ".png")

    /** Ikon aplikasi: pakai ikon kustom bila ada, kalau tidak pakai ikon bawaan. */
    private fun iconFor(app: DrawerApp): Drawable {
        val f = customIconFile(app.pkg)
        if (f.exists()) {
            try {
                val bmp = android.graphics.BitmapFactory.decodeFile(f.absolutePath)
                if (bmp != null) return android.graphics.drawable.BitmapDrawable(resources, bmp)
            } catch (_: Exception) {
            }
        }
        return app.icon
    }

    /** Bangun ulang seluruh isi pager (Super App + App Drawer), mempertahankan halaman aktif. */
    private fun rebuildDrawer() {
        val pager = findViewById<HorizontalPagerView>(R.id.superAppPager)
        val keep = pager.pageIndex
        pager.removeAllViews()
        searchEntries.clear()
        buildPagerPages()
        val target = keep.coerceIn(0, pager.pageCount - 1)
        pager.setPage(target, animate = false)
        refreshHiddenAppsSection()
    }

    /** Daftar aplikasi tersembunyi di Pengaturan Launcher (untuk menampilkan kembali). */
    private fun refreshHiddenAppsSection() {
        val container = findViewById<LinearLayout>(R.id.hiddenAppsList)
        container.removeAllViews()
        val hidden = hiddenApps().toList().sorted()
        if (hidden.isEmpty()) {
            container.addView(TextView(this).apply {
                text = "Tidak ada aplikasi tersembunyi"
                setTextColor(Color.parseColor("#8B909E"))
                textSize = 13f
            })
            return
        }
        val pm = packageManager
        for (pkg in hidden) {
            val label: String = try {
                val ai = pm.getApplicationInfo(pkg, 0)
                pm.getApplicationLabel(ai)?.toString()?.trim().orEmpty().ifEmpty { pkg }
            } catch (_: Exception) {
                pkg
            }
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                isClickable = true
                isFocusable = true
                setPadding(0, mm(0.7f), 0, mm(0.7f))
                setOnClickListener {
                    setHiddenApps(hiddenApps() - pkg)
                    rebuildDrawer()
                }
            }
            row.addView(TextView(this).apply {
                text = label
                setTextColor(Color.parseColor("#2B2F36"))
                textSize = 14f
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            })
            row.addView(TextView(this).apply {
                text = "Tampilkan"
                setTextColor(Color.parseColor("#FFB5765F"))
                textSize = 13f
                setTypeface(typeface, android.graphics.Typeface.BOLD)
                setPadding(mm(1.6f), mm(0.4f), 0, mm(0.4f))
            })
            container.addView(row)
        }
    }

    // ===== Pengaturan: izin & persetujuan, grid, fitur =====

    private fun refreshPermissionsSection() {
        val status = findViewById<TextView>(R.id.permAdminStatus)
        val action = findViewById<TextView>(R.id.permAdminAction)
        if (adminActive()) {
            status.text = "Status: Aktif"
            status.setTextColor(Color.parseColor("#FF4E8B5E"))
            action.text = "Kelola"
        } else {
            status.text = "Status: Belum aktif (double tap meminta aktivasi)"
            status.setTextColor(Color.parseColor("#8B909E"))
            action.text = "Aktifkan"
        }
    }

    private fun updateGridDisplay() {
        findViewById<TextView>(R.id.colsValue).text = gridCols().toString()
        findViewById<TextView>(R.id.rowsValue).text = gridRows().toString()
    }

    private fun initSettingsControls() {
        // izin admin
        findViewById<TextView>(R.id.permAdminAction).setOnClickListener {
            if (adminActive()) openDeviceSecurity() else requestAdmin()
        }
        findViewById<TextView>(R.id.permSystemButton).setOnClickListener {
            try {
                startActivity(
                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null)),
                )
            } catch (_: Exception) {
                openDeviceSettings()
            }
        }
        refreshPermissionsSection()
        // grid kolom/baris
        findViewById<TextView>(R.id.colsMinus).setOnClickListener {
            setGridCols(gridCols() - 1); updateGridDisplay(); rebuildDrawer()
        }
        findViewById<TextView>(R.id.colsPlus).setOnClickListener {
            setGridCols(gridCols() + 1); updateGridDisplay(); rebuildDrawer()
        }
        findViewById<TextView>(R.id.rowsMinus).setOnClickListener {
            setGridRows(gridRows() - 1); updateGridDisplay(); rebuildDrawer()
        }
        findViewById<TextView>(R.id.rowsPlus).setOnClickListener {
            setGridRows(gridRows() + 1); updateGridDisplay(); rebuildDrawer()
        }
        updateGridDisplay()
        // toggle double tap kunci layar
        val lockToggle = findViewById<ToggleView>(R.id.lockToggle)
        lockToggle.setOnSwitchListener { on -> gridPrefs.edit().putBoolean("double_tap_lock", on).apply() }
        lockToggle.setSwitchState(doubleTapLockEnabled(), animate = false)
        // toggle auto-buka hasil tunggal
        val autoToggle = findViewById<ToggleView>(R.id.autoOpenToggle)
        autoToggle.setOnSwitchListener { on -> gridPrefs.edit().putBoolean("auto_open_single", on).apply() }
        autoToggle.setSwitchState(autoOpenSingleEnabled(), animate = false)
        // reset ikon kustom
        findViewById<TextView>(R.id.resetIconsButton).setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle("Reset ikon kustom")
                .setMessage("Semua ikon aplikasi yang diganti akan kembali ke ikon bawaan. Lanjutkan?")
                .setPositiveButton("Reset") { _, _ ->
                    try {
                        iconDir.listFiles()?.forEach { f -> runCatching { f.delete() } }
                        rebuildDrawer()
                        Toast.makeText(this, "Ikon kustom direset", Toast.LENGTH_SHORT).show()
                    } catch (_: Exception) {
                        Toast.makeText(this, "Gagal mereset ikon", Toast.LENGTH_SHORT).show()
                    }
                }
                .setNegativeButton("Batal", null)
                .show()
        }
    }

    // ===== Popup aksi aplikasi (neumorphism) =====

    private fun showAppPopup(app: DrawerApp) {
        hideAppPopup()
        val root = findViewById<FrameLayout>(R.id.homeRoot)
        // latar redup
        val dim = View(this)
        dim.layoutParams = FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
        dim.setBackgroundColor(Color.argb(70, 20, 22, 30))
        dim.setOnClickListener { hideAppPopup() }
        root.addView(dim)
        // kartu raised (rounded, #F2F3F7, elevation) — lebar tetap ringkas, tengah
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = android.graphics.drawable.GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                setColor(Color.parseColor("#F2F3F7"))
                cornerRadius = mm(3.2f).toFloat()
            }
            elevation = dp(16).toFloat()
            layoutParams = FrameLayout.LayoutParams(
                mm(54f),
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER,
            )
            setPadding(mm(1.4f), mm(1.4f), mm(1.4f), mm(1.2f))
        }
        // header: ikon (TAP TAHAN = ubah ikon) + nama aplikasi + glyph pensil (ubah nama)
        card.addView(LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(mm(0.6f), 0, mm(0.6f), mm(0.8f))
            val iconCell = LinearLayout(this@MainActivity).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                clipChildren = false
                isLongClickable = true
                contentDescription = "Tahan untuk ubah ikon ${app.label}"
                setOnLongClickListener {
                    hideAppPopup()
                    startEditIcon(app.pkg)
                    true
                }
            }
            iconCell.addView(SoftTileView(this@MainActivity).apply {
                glyphScale = 0.75f
                setGlyphDrawable(iconFor(app))
            })
            addView(iconCell)
            // kolom nama + petunjuk aksi
            addView(LinearLayout(this@MainActivity).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                    marginStart = mm(1.6f)
                }
                addView(LinearLayout(this@MainActivity).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    addView(TextView(this@MainActivity).apply {
                        text = app.label
                        setTextColor(Color.parseColor("#2B2F36"))
                        textSize = 16.5f
                        setTypeface(typeface, android.graphics.Typeface.BOLD)
                        maxLines = 1
                        ellipsize = android.text.TextUtils.TruncateAt.END
                        gravity = Gravity.CENTER_VERTICAL
                        layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
                    })
                    addView(ImageView(this@MainActivity).apply {
                        setImageResource(R.drawable.ic_pencil)
                        contentDescription = "Ubah nama aplikasi"
                        isClickable = true
                        isFocusable = true
                        background = rippleBackground()
                        setPadding(mm(0.7f), mm(0.7f), mm(0.7f), mm(0.7f))
                        layoutParams = LinearLayout.LayoutParams(mm(4.4f), mm(4.4f)).apply {
                            marginStart = mm(0.8f)
                        }
                        setOnClickListener {
                            hideAppPopup()
                            startRenameApp(app)
                        }
                    })
                })
                addView(TextView(this@MainActivity).apply {
                    text = "Tahan ikon: ubah icon"
                    setTextColor(Color.parseColor("#A3A8B2"))
                    textSize = 10.5f
                    layoutParams = LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                        topMargin = mm(0.3f)
                    }
                })
            })
        })
        card.addView(View(this).apply {
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 1).apply {
                topMargin = mm(0.4f); bottomMargin = mm(0.4f)
            }
            setBackgroundColor(Color.parseColor("#E2E3EA"))
        })
        addPopupRow(card, R.drawable.ic_hide, "Hide app") { hideAppPopup(); hideApp(app.pkg) }
        addPopupRow(card, R.drawable.ic_info, "App info") { hideAppPopup(); openAppInfo(app.pkg) }
        addPopupRow(card, R.drawable.ic_trash, "Uninstall") { hideAppPopup(); requestUninstall(app) }
        root.addView(card)
        popupDim = dim
        popupCard = card
        card.translationY = mm(2.2f).toFloat()
        card.alpha = 0f
        card.animate().translationY(0f).alpha(1f).setDuration(160).start()
    }

    private fun rippleBackground(): android.graphics.drawable.Drawable? {
        val attrs = intArrayOf(android.R.attr.selectableItemBackgroundBorderless)
        val ta = obtainStyledAttributes(attrs)
        val ripple = ta.getDrawable(0)
        ta.recycle()
        return ripple
    }

    private fun addPopupRow(card: LinearLayout, glyphRes: Int, label: String, onClick: () -> Unit) {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            isClickable = true
            isFocusable = true
            background = rippleBackground()
            setPadding(mm(0.6f), mm(1.05f), mm(0.6f), mm(1.05f))
            contentDescription = label
            setOnClickListener { onClick() }
        }
        row.addView(ImageView(this).apply {
            setImageResource(glyphRes)
            layoutParams = LinearLayout.LayoutParams(mm(4.6f), mm(4.6f)).apply {
                marginEnd = mm(1.8f)
            }
        })
        row.addView(TextView(this).apply {
            text = label
            setTextColor(Color.parseColor("#2B2F36"))
            textSize = 14.5f
        })
        card.addView(row)
    }

    /** Tombol teks bergaya launcher (ripple, aksi warna, tanpa border). */
    private fun dialogButton(label: String, colorHex: String, bold: Boolean = true, onClick: () -> Unit): TextView =
        TextView(this).apply {
            text = label
            setTextColor(Color.parseColor(colorHex))
            textSize = 13.5f
            if (bold) setTypeface(typeface, android.graphics.Typeface.BOLD)
            isClickable = true
            isFocusable = true
            background = rippleBackground()
            setPadding(mm(1.7f), mm(1.1f), mm(1.7f), mm(1.1f))
            contentDescription = label
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            setOnClickListener { onClick() }
        }

    /** Dialog ubah nama aplikasi bergaya neumorphism launcher (bukan dialog material bawaan). */
    private fun startRenameApp(app: DrawerApp) {
        val dialog = android.app.Dialog(this, android.R.style.Theme_Translucent_NoTitleBar)

        val input = EditText(this).apply {
            setText(app.label)
            setSelection(text.length)
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_CAP_WORDS
            maxLines = 1
            setTextColor(Color.parseColor("#2B2F36"))
            textSize = 16f
            // field cekung: fill gelap-lembut rounded, tanpa garis bawah material
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                setColor(Color.parseColor("#E4E6EC"))
                cornerRadius = mm(2.2f).toFloat()
            }
            setPadding(mm(1.7f), mm(1.2f), mm(1.7f), mm(1.2f))
            imeOptions = EditorInfo.IME_ACTION_DONE
        }

        val doSave: (String?) -> Unit = { override ->
            val t = (override ?: input.text?.toString())?.trim().orEmpty()
            setCustomLabel(app.pkg, t.ifBlank { null })
            rebuildDrawer()
            Toast.makeText(
                this,
                if (t.isBlank()) "Nama dikembalikan ke bawaan" else "Nama aplikasi diubah",
                Toast.LENGTH_SHORT,
            ).show()
            dialog.dismiss()
        }
        input.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE) { doSave(null); true } else false
        }

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                setColor(Color.parseColor("#F2F3F7"))
                cornerRadius = mm(4f).toFloat()
            }
            setPadding(mm(2.4f), mm(2.3f), mm(2.4f), mm(1.5f))
        }
        card.addView(TextView(this).apply {
            text = "Ubah nama aplikasi"
            setTextColor(Color.parseColor("#2B2F36"))
            textSize = 17f
            setTypeface(typeface, android.graphics.Typeface.BOLD)
        })
        card.addView(input, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = mm(1.7f)
        })
        // baris tombol aksi (rona periwinkle + aksen terracotta launcher)
        card.addView(LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, mm(0.9f), 0, 0)
            if (customLabel(app.pkg) != null) {
                addView(dialogButton("Kembalikan ke bawaan", "#8B94B4", bold = false) {
                    setCustomLabel(app.pkg, null)
                    rebuildDrawer()
                    Toast.makeText(this@MainActivity, "Nama dikembalikan ke bawaan", Toast.LENGTH_SHORT).show()
                    dialog.dismiss()
                })
            }
            addView(View(this@MainActivity).apply {
                layoutParams = LinearLayout.LayoutParams(0, 1, 1f)
            })
            addView(dialogButton("Batal", "#8B94B4") { dialog.dismiss() })
            addView(dialogButton("Simpan", "#B5765F") { doSave(null) })
        })

        try {
            dialog.setContentView(card)
            dialog.window?.apply {
                setBackgroundDrawable(android.graphics.drawable.ColorDrawable(Color.TRANSPARENT))
                setFlags(
                    WindowManager.LayoutParams.FLAG_DIM_BEHIND,
                    WindowManager.LayoutParams.FLAG_DIM_BEHIND,
                )
                setDimAmount(0.45f)
                setGravity(Gravity.CENTER)
                setLayout(
                    resources.displayMetrics.widthPixels - 2 * mm(3.5f),
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                )
            }
            dialog.setCancelable(true)
            dialog.show()
        } catch (_: Exception) {
        }
    }

    private fun hideAppPopup() {
        popupDim?.let { (it.parent as? ViewGroup)?.removeView(it) }
        popupCard?.let { (it.parent as? ViewGroup)?.removeView(it) }
        popupDim = null
        popupCard = null
    }

    private fun hideApp(pkg: String) {
        setHiddenApps(hiddenApps() + pkg)
        rebuildDrawer()
    }

    private fun openAppInfo(pkg: String) {
        try {
            startActivity(
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", pkg, null)),
            )
        } catch (_: Exception) {
            Toast.makeText(this, "Tidak dapat membuka info aplikasi", Toast.LENGTH_SHORT).show()
        }
    }

    private fun requestUninstall(app: DrawerApp) {
        try {
            startActivity(Intent(Intent.ACTION_DELETE, Uri.parse("package:${app.pkg}")))
        } catch (_: Exception) {
            Toast.makeText(this, "Tidak dapat menghapus ${app.label}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun startEditIcon(pkg: String) {
        editingIconPkg = pkg
        try {
            @Suppress("DEPRECATION")
            startActivityForResult(Intent(Intent.ACTION_GET_CONTENT).setType("image/*"), REQ_PICK_ICON)
        } catch (_: Exception) {
            editingIconPkg = null
            Toast.makeText(this, "Tidak ada aplikasi galeri", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != REQ_PICK_ICON) return
        val pkg = editingIconPkg
        editingIconPkg = null
        if (resultCode != RESULT_OK || pkg.isNullOrBlank()) return
        val uri = data?.data ?: return
        try {
            contentResolver.openInputStream(uri)?.use { input ->
                val bmp = android.graphics.BitmapFactory.decodeStream(input) ?: return
                val tmp = java.io.File(iconDir, "tmp_upload.png")
                java.io.FileOutputStream(tmp).use { f ->
                    bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, f)
                }
                tmp.renameTo(customIconFile(pkg))
            }
            rebuildDrawer()
        } catch (_: Exception) {
            Toast.makeText(this, "Gagal menyimpan ikon", Toast.LENGTH_SHORT).show()
        }
    }

    // ===== Double tap = kunci layar =====

    private fun adminComponent() = ComponentName(this, AdminReceiver::class.java)

    private fun adminActive(): Boolean = try {
        (getSystemService(DEVICE_POLICY_SERVICE) as android.app.admin.DevicePolicyManager)
            .isAdminActive(adminComponent())
    } catch (_: Exception) {
        false
    }

    private fun requestAdmin() {
        try {
            val intent = Intent(android.app.admin.DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN)
                .putExtra(android.app.admin.DevicePolicyManager.EXTRA_DEVICE_ADMIN, adminComponent())
                .putExtra(
                    android.app.admin.DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                    "GT30 Pro Launcher butuh akses admin untuk mengunci layar (double tap). Kebijakan yang diminta hanya: kunci layar. Tidak ada data yang dihapus.",
                )
            startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(this, "Tidak dapat mengaktifkan admin", Toast.LENGTH_SHORT).show()
        }
    }

    private fun openDeviceSecurity() {
        try {
            startActivity(Intent(Settings.ACTION_SECURITY_SETTINGS))
        } catch (_: Exception) {
            openDeviceSettings()
        }
    }

    private fun lockScreen() {
        if (!doubleTapLockEnabled()) return
        if (adminActive()) {
            try {
                (getSystemService(DEVICE_POLICY_SERVICE) as android.app.admin.DevicePolicyManager).lockNow()
            } catch (_: Exception) {
            }
            return
        }
        requestAdmin()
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
                    if (!isVertical && event.actionMasked == MotionEvent.ACTION_UP) {
                        // double-tap di area kosong homescreen = kunci layar
                        if (!jamOpen && !settingsOpen && !superAppOpen) {
                            val now = SystemClock.uptimeMillis()
                            val dxT = event.rawX - lastBlankTapX
                            val dyT = event.rawY - lastBlankTapY
                            if (now - lastBlankTapTime < 320 && abs(dxT) < dp(24) && abs(dyT) < dp(24)) {
                                lastBlankTapTime = 0L
                                lockScreen()
                            } else {
                                lastBlankTapTime = now
                                lastBlankTapX = event.rawX
                                lastBlankTapY = event.rawY
                            }
                        }
                    }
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
        refreshPermissionsSection()
        updateGridDisplay()
        val lockToggle = findViewById<ToggleView>(R.id.lockToggle)
        lockToggle.setSwitchState(doubleTapLockEnabled(), animate = false)
        val autoToggle = findViewById<ToggleView>(R.id.autoOpenToggle)
        autoToggle.setSwitchState(autoOpenSingleEnabled(), animate = false)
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

    private companion object {
        const val REQ_PICK_ICON = 7701
    }

    private fun mm(value: Float): Int =
        (value * 6.3f * resources.displayMetrics.density).toInt()

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

}
