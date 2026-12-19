package com.gt30pro.launcher


import android.app.Activity
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.Typeface
import android.graphics.drawable.AdaptiveIconDrawable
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
import android.widget.HorizontalScrollView
import android.widget.ScrollView
import android.text.TextUtils
import android.view.inputmethod.InputMethodManager
import android.content.Context
import android.view.WindowManager
import android.view.animation.AccelerateInterpolator
import android.view.animation.DecelerateInterpolator
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.view.inputmethod.EditorInfo
import android.content.ComponentName
import android.content.pm.PackageManager
import android.content.Intent
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.widget.Toast
import android.text.TextWatcher
import android.provider.Settings
import android.net.Uri
import android.os.SystemClock
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.GregorianCalendar
import java.util.Locale
import java.util.TimeZone
import android.provider.CalendarContract
import android.content.ContentValues
import java.io.File
import kotlin.math.abs
import com.gt30pro.icons.IconsCatalog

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
    private lateinit var iconsScreen: View
    private lateinit var calScreen: View
    private lateinit var dateText: TextView

    private var smartEdge: SmartEdgeController? = null
    private var islandController: IslandController? = null
    private var superAppOpen = false
    private var jamOpen = false
    private var iconsOpen = false
    private var calOpen = false
    private var calShownYear = Calendar.getInstance().get(Calendar.YEAR)
    private var calShownMonth = Calendar.getInstance().get(Calendar.MONTH)
    private var calSelectedKey = ""
    private var pendingCalAddEvent = false
    private var pendingCalTeach = false
    private var calSwipeDownX = 0f
    private var calSwipeDownY = 0f
    private val calLiburNasional = HashMap<String, String>()
    private val calCutiBersama = HashMap<String, String>()
    private var calHolidaysLoaded = false
    private val calMonthEvents = HashMap<String, MutableList<CalEventItem>>()
    private var calHasCalendarPermission = false
    private val calTodos = mutableListOf<CalTodo>()
    private var calTodosLoaded = false
    private var calUpcomingDays = 7
    private var calTodoShowAll = false
    /** Mode "pilih ikon" (dipicu dari hold ikon aplikasi): GTcon page menerapkan ikon ke aplikasi ini. */
    private var pendingIconChangePkg: String? = null
    private var pendingIconChangeLabel: String? = null
    private var settingsOpen = false
    private var settingsTabNow = "launcher"
    private var settingsSwipeDownX = 0f
    private var settingsSwipeDownY = 0f
    private var settingsSwipeBlocked = false
    private var homeSwipeDownX = 0f
    private var homeSwipeDownY = 0f
    private var homeSwipeFromBottomEdge = false
    private var suppressHomeGestureAction = false
    private var pagerSyncing = false
    private var lastBlankTapTime = 0L
    private var lastBlankTapX = 0f
    private var lastBlankTapY = 0f
    // Perintah suara
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var speechRecognizer: SpeechRecognizer? = null
    private var voiceActive = false
    // --- lip-sync & ekspresi wajah suara ---
    private var currentUtterance: String? = null
    private var rangeStartSeen = false          // engine TTS mengirim onRangeStart?
    private var visemeFeed: Runnable? = null    // ticker viseme cadangan (tanpa onRangeStart)
    private var answerCardView: View? = null    // kartu jawaban teks (Keluaran suara = nonaktif)

    // --- sesi suara lintas aplikasi ---
    private var launcherVisible = true
    private var silenceStrikes = 0
    private var pendingStopAfterAnswer = false
    private var overlayHintShown = false
    private var eyeOverlayView: View? = null
    private val idleRunnable = Runnable {
        if (voiceActive) {
            Toast.makeText(this@MainActivity, "Sesi suara berakhir", Toast.LENGTH_SHORT).show()
            stopVoiceSession()
        }
    }

    // --- Voice Match (verifikasi suara pembicara, on-device) ---
    private var pcmCapture: PcmCapture? = null
    private var voiceMatchUnavailableNotified = false
    private var vmDim: View? = null
    private var vmCard: LinearLayout? = null
    private var vmStatusText: TextView? = null
    private var vmMicButton: View? = null
    private var vmSessionCount = 0
    private var vmBusy = false
    private var pendingVoicePermission = false
    private var pendingVoiceMatchTraining = false
    private var drawerPageLabels: List<List<String>> = emptyList()
    private var popupDim: View? = null
    private var popupCard: View? = null
    private data class SearchSuggestion(
        val key: String,
        val label: String,
        val nameLower: String,
        val icon: android.graphics.drawable.Drawable?,
        val iconRes: Int,
        val open: () -> Unit,
    )
    private val searchSuggestions = mutableListOf<SearchSuggestion>()
    private var touchDownY = 0f
    private var touchDownX = 0f
    private var velocityTracker: VelocityTracker? = null

    private val uiHandler = Handler(Looper.getMainLooper())
    private val clockTicker = object : Runnable {
        override fun run() {
            if (jamOpen) {
                updateDigitalTime()
                refreshJamTimerUi()
            }
            refreshTimerIsland()
            refreshStopwatchIsland()
            uiHandler.postDelayed(this, 500)
        }
    }

    private val gridPrefs by lazy { getSharedPreferences("launcher_settings", MODE_PRIVATE) }

    private fun appOpenFreq(key: String): Int = gridPrefs.getInt("app_open_freq_$key", 0)

    private fun recordAppOpen(key: String) {
        gridPrefs.edit().putInt("app_open_freq_$key", appOpenFreq(key) + 1).apply()
    }

    private fun gridCols(): Int = gridPrefs.getInt("drawer_cols", 5).coerceIn(3, 7)
    private fun gridRows(): Int = gridPrefs.getInt("drawer_rows", 10).coerceIn(2, 10)
    private fun setGridCols(v: Int) = gridPrefs.edit().putInt("drawer_cols", v.coerceIn(3, 7)).apply()
    private fun setGridRows(v: Int) = gridPrefs.edit().putInt("drawer_rows", v.coerceIn(2, 10)).apply()
    // ===== Paket ikon (icon pack, format appfilter) =====
    private fun iconPackPkg(): String? =
        gridPrefs.getString("icon_pack", null)?.takeIf { it.isNotBlank() }
            ?.takeIf { runCatching { IconPack.packInfo(packageManager, it) }.getOrNull() != null }

    private fun setIconPackPkg(pkg: String?) {
        gridPrefs.edit().apply {
            if (pkg.isNullOrBlank()) remove("icon_pack") else putString("icon_pack", pkg)
        }.apply()
        IconPack.invalidateCache()
    }

    private fun iconPackLabel(): String =
        if (iconPackPkg() == packageName) "GTcon (bawaan)"
        else iconPackPkg()?.let { IconPack.labelOf(packageManager, it) } ?: "Bawaan"

    private fun updateIconPackDisplay() {
        findViewById<TextView>(R.id.iconPackValue)?.text = iconPackLabel()
    }
    private fun doubleTapLockEnabled(): Boolean = gridPrefs.getBoolean("double_tap_lock", true)
    private fun voiceOutputEnabled(): Boolean = gridPrefs.getBoolean("voice_output", true)

    /** Ekspresi mata dari konteks teks jawaban — aturan kata kunci lokal (deterministik, offline). */
    private fun faceExpressionFor(text: String): Int {
        val t = text.lowercase(Locale("in", "ID"))
        return when {
            t.contains("?") -> VoiceFaceView.EXPR_CONFUSED
            listOf(
                "gagal (kode", "tidak tersedia", "izin mikrofon", "tidak diizinkan",
            ).any { t.contains(it) } -> VoiceFaceView.EXPR_ANGRY              // error serius / tegas
            listOf(
                "maaf", "tidak ditemukan", "tidak ada", "bermasalah", "tidak bisa",
                "tidak dikenali", "tidak mendengar", "tidak dapat", "tidak membaca", "tidak bisa",
            ).any { t.contains(it) } -> VoiceFaceView.EXPR_SAD                // menyesal / gagal ringan
            t.contains("!") ||
                listOf("wah", "wow", "hebat", "mantap", "keren").any { t.contains(it) } ->
                VoiceFaceView.EXPR_SURPRISED                                    // kaget
            listOf(
                "membuka", "berhasil", "selamat", "tentu", "siap", "baik", "mengklik",
            ).any { t.contains(it) } -> VoiceFaceView.EXPR_HAPPY              // senang
            else -> VoiceFaceView.EXPR_NEUTRAL
        }
    }

    /** Viseme untuk satu karakter (peta fonem Indonesia — bentuk mengikuti peta viseme wajah). */
    private fun visemeForChar(c: Char): Int = when (Character.toLowerCase(c)) {
        'a' -> VoiceFaceView.VISEME_A
        'e', 'i', 'é' -> VoiceFaceView.VISEME_E
        'o', 'u' -> VoiceFaceView.VISEME_O
        'b', 'c', 'd', 'p', 'm' -> VoiceFaceView.VISEME_BCD
        'g', 'k', 'n', 's', 'z', 'x' -> VoiceFaceView.VISEME_GKNI
        'f', 'v', 'y', 'j' -> VoiceFaceView.VISEME_FVY
        'q', 'w' -> VoiceFaceView.VISEME_QWY
        't', 'h' -> VoiceFaceView.VISEME_TH
        'r' -> VoiceFaceView.VISEME_R
        'l' -> VoiceFaceView.VISEME_L
        else -> VoiceFaceView.VISEME_SILENT
    }

    /** Bentuk mulut untuk rentang teks (tanpa viseme SILENT bila ada viseme suara). */
    private fun visemeForRange(text: String, from: Int, to: Int): Int {
        val s = from.coerceIn(0, text.length)
        val e = to.coerceIn(s, text.length)
        for (i in s until e) {
            val v = visemeForChar(text[i])
            if (v != VoiceFaceView.VISEME_SILENT) return v
        }
        return VoiceFaceView.VISEME_SILENT
    }

    /** Seluruh wajah suara (Super App + modul GTclock/Pengaturan) menerima event yang sama,
        sehingga animasi di halaman modul persis seperti di Super App. */
    private fun forEachFace(action: (VoiceFaceView) -> Unit) {
        action(findViewById(R.id.voiceFace))
        action(findViewById(R.id.moduleVoiceFace))
    }

    /** Render berputar: ucapkan viseme satu per satu bila engine tidak mengirim onRangeStart. */
    private fun startVisemeFallback(text: String) {
        stopVisemeFallback()
        val seq = text.map { visemeForChar(it) }.filter { it != VoiceFaceView.VISEME_SILENT }
        if (seq.isEmpty()) return
        var i = 0
        val tick = object : Runnable {
            override fun run() {
                if (i >= seq.size) {
                    forEachFace { it.setViseme(VoiceFaceView.VISEME_SILENT) }
                    return
                }
                val vis = seq[i]
                forEachFace { it.setViseme(vis) }
                i++
                uiHandler.postDelayed(this, 118L)
            }
        }
        visemeFeed = tick
        uiHandler.postDelayed(tick, 60L)
    }

    private fun stopVisemeFallback() {
        visemeFeed?.let { uiHandler.removeCallbacks(it) }
        visemeFeed = null
    }

    private val dateFormat = SimpleDateFormat("EEEE, d MMMM yyyy", Locale("id", "ID"))

    // ===== Jam dunia (daftar kota di bawah bingkai alat) =====
    private val worldTimeFormat = SimpleDateFormat("HH.mm", java.util.Locale.forLanguageTag("id-ID"))
    private val worldCities = listOf(
        Triple("Jakarta", "Asia/Jakarta", true),
        Triple("Tokyo", "Asia/Tokyo", false),
        Triple("Singapura", "Asia/Singapore", false),
        Triple("Sydney", "Australia/Sydney", false),
        Triple("London", "Europe/London", false),
        Triple("New York", "America/New_York", false),
    )
    private val worldRows = mutableListOf<Triple<TextView, TextView, TextView>>()
    private val worldClockHandler = Handler(Looper.getMainLooper())
    private val worldClockTick = object : Runnable {
        override fun run() {
            if (!jamOpen) return
            refreshWorldClock()
            worldClockHandler.postDelayed(this, 30_000L)
        }
    }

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
        iconsScreen = findViewById(R.id.iconsScreen)
        calScreen = findViewById(R.id.calScreen)
        if (calSelectedKey.isEmpty()) calSelectedKey = calKeyOf(System.currentTimeMillis())
        // Geser kartu kalender horizontal = pindah bulan (ketukan sel tetap berfungsi)
        val calCardSwipe = object : android.view.GestureDetector.SimpleOnGestureListener() {
            override fun onDown(e: android.view.MotionEvent): Boolean = true
            override fun onFling(
                e1: android.view.MotionEvent?,
                e2: android.view.MotionEvent,
                velocityX: Float,
                velocityY: Float,
            ): Boolean {
                val downX = e1?.x ?: return false
                val downY = e1?.y ?: return false
                val dx = e2.x - downX
                val dy = e2.y - downY
                if (kotlin.math.abs(dx) > 96 && kotlin.math.abs(dx) > 1.5f * kotlin.math.abs(dy) && kotlin.math.abs(velocityX) > 120f) {
                    Haptics.tap(this@MainActivity)
                    shiftCalMonth(if (dx < 0) 1 else -1)
                    return true
                }
                return false
            }
        }
        val calCardDetector = android.view.GestureDetector(this, calCardSwipe)
        findViewById<View>(R.id.calCard).setOnTouchListener { _, ev ->
            calCardDetector.onTouchEvent(ev)
            false // jangan konsumsi — ketukan tanggal & tombol tetap hidup
        }
        findViewById<View>(R.id.calTodayButton).setOnClickListener { Haptics.tap(this);  goCalToday() }
        findViewById<View>(R.id.calPrevMonth).setOnClickListener { Haptics.tap(this);  shiftCalMonth(-1) }
        findViewById<View>(R.id.calNextMonth).setOnClickListener { Haptics.tap(this);  shiftCalMonth(1) }
        findViewById<View>(R.id.calMonthPill).setOnClickListener { Haptics.tap(this);  showCalMonthPicker() }
        findViewById<View>(R.id.calYearPill).setOnClickListener { Haptics.tap(this);  showCalYearPicker() }
        findViewById<View>(R.id.calPermAction).setOnClickListener {
            Haptics.tap(this)
            requestPermissions(arrayOf(android.Manifest.permission.READ_CALENDAR), REQ_READ_CALENDAR)
        }
        findViewById<View>(R.id.calUpcomingFilter).setOnClickListener {
            Haptics.tap(this)
            calUpcomingDays = if (calUpcomingDays == 7) 30 else 7
            refreshCalUpcoming()
        }
        findViewById<View>(R.id.calTodoFilter).setOnClickListener {
            Haptics.tap(this)
            calTodoShowAll = !calTodoShowAll
            refreshCalTodo()
        }
        findViewById<View>(R.id.calUpcomingAdd).setOnClickListener { insertCalEvent() }
        findViewById<View>(R.id.calTeachAdd).setOnClickListener { insertCalTeaching() }
        findViewById<View>(R.id.calTodoAdd).setOnClickListener {
            Haptics.tap(this)
            showCalTodoAddDialog()
        }
        installCalSwipe()
        dateText = findViewById(R.id.dateText)
        // Toolbar alat jam: knob toggle bergeser & sesumbu dengan ikon alat aktif
        listOf(R.id.jamToolWorld, R.id.jamToolAlarm, R.id.jamToolTimer, R.id.jamToolStopwatch)
            .forEachIndexed { index, id ->
                findViewById<ImageView>(id).setOnClickListener { Haptics.tap(this);  setActiveJamTool(index) }
            }
        setupJamTimerPanel()
        setupAlarmPanel()
        setupJamStopwatchPanel()
        setActiveJamTool(0, animate = false)
        buildWorldClockRows()

        if (intent?.getBooleanExtra(EXTRA_START_VOICE, false) == true) {
            intent.removeExtra(EXTRA_START_VOICE)
            uiHandler.post { uiHandler.postDelayed({ if (!voiceActive) onVoiceButtonTapped() }, 350) }
        }
        // Tombol panah kembali dihapus (v1.171): tutup modul lewat swipe bawah / tombol Back sistem
        // Tab setelan: Launcher / GTboard / GTedge
        findViewById<View>(R.id.settingsTabBtnLauncher).setOnClickListener { Haptics.tap(this);  selectSettingsTab("launcher") }
        findViewById<View>(R.id.settingsTabBtnKeyboard).setOnClickListener { Haptics.tap(this);  selectSettingsTab("keyboard") }
        findViewById<View>(R.id.settingsTabBtnEdge).setOnClickListener { Haptics.tap(this);  selectSettingsTab("edge") }
        findViewById<View>(R.id.settingsTabBtnIsland).setOnClickListener { Haptics.tap(this);  selectSettingsTab("island") }
        wireKeyboardTab()
        wireEdgeTab()
        wireIslandTab()
        intent?.let { handleOpenSettingsTabExtra(it) }
        intent?.let { handleApplyIconPackIntent(it) }
        // Gear: halaman Super App -> Pengaturan Launcher; halaman App Drawer -> Pengaturan perangkat
        findViewById<View>(R.id.superAppSettings).setOnClickListener { Haptics.tap(this); 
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
        applyAllRaisedHalos()
        // tombol cari kini di dalam searchbar (ikon magnifier, ketuk = cari aplikasi)
        buildPagerPages()
        wireSwitchAndPager()
        installSearchFilter()
        installIconsSearchFilter()
        installSwipeGestures()
        findViewById<View>(R.id.superAppVoice).setOnClickListener { Haptics.tap(this);  onVoiceButtonTapped() }
        findViewById<View>(R.id.moduleVoiceJam).setOnClickListener { Haptics.tap(this);  onVoiceButtonTapped() }
        findViewById<View>(R.id.moduleVoiceSettings).setOnClickListener { Haptics.tap(this);  onVoiceButtonTapped() }
        findViewById<View>(R.id.moduleVoiceIcons).setOnClickListener { Haptics.tap(this);  onVoiceButtonTapped() }
        findViewById<View>(R.id.moduleVoiceCal).setOnClickListener { Haptics.tap(this);  onVoiceButtonTapped() }
        findViewById<View>(R.id.iconsApply).setOnClickListener { Haptics.tap(this);  applyIkongtPack() }
        smartEdge = SmartEdgeController(
            this, gridPrefs,
            onOpenLauncherSettings = {
                bringLauncherToFront()
                uiHandler.postDelayed({ openSettings() }, 180)
            },
            onOpenSuperApp = {
                bringLauncherToFront()
                uiHandler.postDelayed({ closeSettings(); closeJam(); closeCal(); if (!superAppOpen) openSuperApp() }, 180)
            },
        ).also { SmartEdgeController.instance = it; it.start() }
        islandController = IslandController(this, gridPrefs).also { controller ->
            IslandController.instance = controller
            controller.onStopVoice = { uiHandler.post { stopVoiceSession() } }
            // Timer GTclock di GTland: tombol play/pause = jeda/lanjut, kotak = hentikan
            controller.onToggleTimer = { uiHandler.post { jamTimerStartPressed() } }
            controller.onStopTimer = {
                uiHandler.post {
                    JamScheduler.cancelTimer(this@MainActivity)
                    jamTimerDoneBuzzed = false
                    jamTimerDoneResetPosted = false
                    refreshJamTimerUi()
                    refreshTimerIsland()
                }
            }
            controller.onOpenTimer = {
                uiHandler.post {
                    if (jamOpen) {
                        setActiveJamTool(2)
                    } else {
                        openJam()
                        uiHandler.postDelayed({ setActiveJamTool(2) }, 120)
                    }
                }
            }
            // Stopwatch GTclock di GTland: tombol play/jeda = jeda/lanjut, kotak = reset, ketuk teks = buka alat stopwatch
            controller.onToggleStopwatch = { uiHandler.post { stopwatchTogglePressed() } }
            controller.onStopStopwatch = {
                uiHandler.post {
                    JamScheduler.resetStopwatch(this@MainActivity)
                    refreshStopwatchUi()
                    refreshStopwatchIsland(force = true)
                }
            }
            controller.onOpenStopwatch = {
                uiHandler.post {
                    if (jamOpen) {
                        setActiveJamTool(3)
                    } else {
                        openJam()
                        uiHandler.postDelayed({ setActiveJamTool(3) }, 120)
                    }
                }
            }
            IslandController.sizeFromPrefs(this, gridPrefs).let { (w, h) -> controller.setSize(w, h) }
            controller.start()
        }
        uiHandler.postDelayed({ refreshTimerIsland(); refreshStopwatchIsland(force = true) }, 300)
        findViewById<VoiceFaceView>(R.id.voiceFace).onFaceTap = { stopVoiceSession() }
        ensureTts()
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
                    "LauncherGT v${info.versionName} (code ${info.longVersionCode})\n\n${error.stackTraceToString()}",
                )
            } catch (_: Exception) {
            }
            prev?.uncaughtException(thread, error)
        }
    }

    /** Tampilkan crash yang tercatat sebelumnya (bila ada), lalu hapus catatannya. */
    private fun showPreviousCrashDialog(text: String) {
        try {
            showNeoDialog(
                title = "Crash terakhir tercatat",
                message = text.take(4000),
                positiveText = "Salin & tutup",
                onPositive = {
                    try {
                        val clip = getSystemService(CLIPBOARD_SERVICE) as android.content.ClipboardManager
                        clip.setPrimaryClip(android.content.ClipData.newPlainText("crash", text))
                    } catch (_: Exception) {
                    }
                    true
                },
                negativeText = null,
                onDismiss = {
                    try {
                        File(filesDir, "crash.txt").delete()
                    } catch (_: Exception) {
                    }
                },
            )
        } catch (_: Exception) {
        }
    }

    /** Tampilkan kesalahan fatal di layar alih-alih menutup diam-diam. */
    private fun showFatalError(t: Throwable) {
        try {
            showNeoDialog(
                title = "Terjadi kesalahan",
                message = t.stackTraceToString().take(4000),
                positiveText = "Tutup",
                onPositive = { finish(); true },
                negativeText = null,
                onDismiss = { finish() },
            )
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
            if (!superAppOpen) hideSearchKeyboard()
            if (!iconsOpen) hideIconsKeyboard()
            if (settingsOpen) {
                refreshPermissionsSection()
                refreshIslandTab()
            }
        }
    }

    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        setIntent(intent)
        // Gestur navigasi sistem (swipe-up dari tepi bawah) = aksi Home:
        // Android mengirim intent MAIN+CATEGORY_HOME ke home default. Jam /
        // GTcon / Pengaturan / Super App dan App Drawer semuanya internal
        // ke MainActivity ini, jadi halaman tersebut tampak "diam" bila
        // intent-nya tidak ditangani di sini — runtuhkan semuanya.
        if (intent?.categories?.contains(Intent.CATEGORY_HOME) == true) {
            goHomeFromAnywhere()
        }
        intent?.let { handleOpenSettingsTabExtra(it) }
        intent?.let { handleApplyIconPackIntent(it) }
        smartEdge?.refresh()
        if (intent?.getBooleanExtra(EXTRA_START_VOICE, false) == true) {
            intent.removeExtra(EXTRA_START_VOICE)
            uiHandler.post { if (!voiceActive) onVoiceButtonTapped() }
        }
    }

    override fun onStart() {
        super.onStart()
        launcherVisible = true
        // App Drawer: segarkan bila daftar aplikasi terpasang berubah (mis. aplikasi
        // baru dihapus/dipasang saat launcher di latar) — tanpa ini ikon aplikasi
        // yang sudah di-uninstall tetap tampil sampai launcher dimuat ulang.
        val sig = installedLauncherComponents()
        if (sig != null) {
            if (launcherPkgSig != null && sig != launcherPkgSig) {
                pruneRemovedLauncherPackages()
                rebuildDrawer()
            } else {
                launcherPkgSig = sig
            }
        }
        updateEyeOverlay()
        smartEdge?.refresh()
        if (settingsOpen) refreshVoiceMatchSection()
        if (settingsOpen && settingsTabNow == "island") islandController?.setPreview(true)
    }

    override fun onStop() {
        super.onStop()
        launcherVisible = false
        islandController?.setPreview(false)
        updateEyeOverlay()
    }

    private fun eyeOverlayEnabled(): Boolean = gridPrefs.getBoolean("eye_overlay", true)
    private fun canDrawOverlaysCompat(): Boolean = try {
        Settings.canDrawOverlays(this)
    } catch (_: Exception) {
        false
    }

    private fun scheduleIdleTimer() {
        uiHandler.removeCallbacks(idleRunnable)
        if (voiceActive) uiHandler.postDelayed(idleRunnable, 45_000L)
    }

    /** Mulai mendengar lagi (sesi suara "menempel" sampai ditutup/diam). */
    private fun rearmSoon(delayMs: Long = 320L) {
        uiHandler.postDelayed({ if (voiceActive) startListening() }, delayMs)
    }

    private fun voiceMatchEnabled(): Boolean = gridPrefs.getBoolean("voice_match", true)

    /** Capture PCM paralel untuk verifikasi suara (dilewati bila mic tidak bisa dibuka ganda). */
    private fun startVoiceMatchCapture() {
        discardVoiceMatchCapture()
        if (!voiceMatchEnabled() || !VoiceMatch.isEnrolled(this)) return
        val cap = PcmCapture()
        if (cap.start()) {
            pcmCapture = cap
        } else if (!voiceMatchUnavailableNotified) {
            voiceMatchUnavailableNotified = true
            Toast.makeText(this, "Verifikasi suara nonaktif sesi ini (mic dipakai pengenalan)", Toast.LENGTH_LONG).show()
        }
    }

    /** Hentikan capture & kembalikan PCM (atau null). */
    private fun takeVoiceMatchCapture(): FloatArray? {
        val cap = pcmCapture ?: return null
        pcmCapture = null
        return cap.stop()
    }

    private fun discardVoiceMatchCapture() {
        pcmCapture?.stop()
        pcmCapture = null
    }

    /** Suara tidak cocok → tolak sunyi, tampilkan ekspresi marah sejenak, lalu dengar lagi. */
    private fun rejectByVoiceMatch() {
        forEachFace { it.setExpression(VoiceFaceView.EXPR_ANGRY) }
        uiHandler.postDelayed({ if (voiceActive) forEachFace { it.setExpression(VoiceFaceView.EXPR_LISTENING) } }, 1400L)
        rearmSoon(1500L)
    }

    private fun updateEyeOverlay() {
        val want = voiceActive && !launcherVisible && eyeOverlayEnabled()
        if (want && !canDrawOverlaysCompat()) {
            if (!overlayHintShown) {
                overlayHintShown = true
                uiHandler.post {
                    Toast.makeText(
                        this,
                        "Ucapkan \"berhenti\" untuk mengakhiri sesi, atau aktifkan 'Tampil di atas aplikasi lain' untuk tombol mata melayang",
                        Toast.LENGTH_LONG,
                    ).show()
                }
            }
        }
        if (want && canDrawOverlaysCompat()) showEyeOverlay() else removeEyeOverlay()
    }

    private fun showEyeOverlay() {
        if (eyeOverlayView != null) return
        val wm = getSystemService(WINDOW_SERVICE) as? WindowManager ?: return
        val view = EyeOverlayView(this).apply {
            onTap = {
                uiHandler.post {
                    Toast.makeText(this@MainActivity, "Sesi suara dihentikan", Toast.LENGTH_SHORT).show()
                    stopVoiceSession()
                }
            }
        }
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            android.graphics.PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.BOTTOM or Gravity.END
            x = mm(3.2f)
            y = mm(10.5f)
        }
        try {
            wm.addView(view, params)
            eyeOverlayView = view
        } catch (_: Exception) {
            eyeOverlayView = null
        }
    }

    private fun removeEyeOverlay() {
        val view = eyeOverlayView ?: return
        eyeOverlayView = null
        try {
            (getSystemService(WINDOW_SERVICE) as? WindowManager)?.removeView(view)
        } catch (_: Exception) {
        }
    }

    /**
     * Aplikasi SELALU tampil di halamannya — mengetik di search bar tidak lagi
     * menyembunyikan ikon di grid. Sebagai gantinya muncul baris saran aplikasi
     * di ATAS search bar (ikon + nama, scroll horizontal): ketuk = kosongkan
     * kolom cari lalu buka aplikasi. Bila tidak ada yang cocok tampil teks redup.
     * Tombol Search di keyboard membuka hasil teratas (bila ada).
     */
    private fun installSearchFilter() {
        val input = findViewById<EditText>(R.id.superAppSearch)
        input.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, st: Int, c: Int, a: Int) {}
            override fun onTextChanged(s: CharSequence?, st: Int, b: Int, c: Int) {}
            override fun afterTextChanged(s: android.text.Editable?) { updateSearchSuggestionRow(s?.toString().orEmpty()) }
        })
        input.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                val q = input.text?.toString()?.trim()?.lowercase(Locale.getDefault()).orEmpty()
                // frekuensi ikut menentukan saran teratas saat tombol Search ditekan;
                // aplikasi tersembunyi TETAP ikut (boleh dibuka dari kolom cari)
                val top = searchSuggestions
                    .filter { it.nameLower.contains(q) }
                    .sortedByDescending { appOpenFreq(it.key) }
                    .firstOrNull()
                if (q.isNotEmpty() && top != null) {
                    input.text?.clear()
                    openSearchSuggestion(top)
                }
                true
            } else {
                false
            }
        }
        // tombol × di search bar: kosongkan query (baris saran ikut hilang)
        findViewById<View>(R.id.superAppSearchClear).setOnClickListener { Haptics.tap(this); 
            input.text?.clear()
        }
        // gesek ke bawah pada baris saran = tutup baris + keyboard
        val suggestScroll = findViewById<HorizontalScrollView>(R.id.superAppSuggestScroll)
        var downX = 0f
        var downY = 0f
        suggestScroll.setOnTouchListener { _, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downX = event.rawX
                    downY = event.rawY
                    false
                }
                MotionEvent.ACTION_MOVE -> {
                    val dy = event.rawY - downY
                    val dx = event.rawX - downX
                    if (dy > dp(14).toFloat() && dy > kotlin.math.abs(dx)) {
                        hideSearchSuggestionRow()
                        hideSearchKeyboard()
                        true
                    } else {
                        false
                    }
                }
                else -> false
            }
        }
    }

    private fun updateSearchSuggestionRow(query: String) {
        val scroll = findViewById<HorizontalScrollView>(R.id.superAppSuggestScroll)
        val row = findViewById<LinearLayout>(R.id.superAppSuggestRow)
        row.removeAllViews()
        val q = query.trim().lowercase(Locale.getDefault())
        if (q.isEmpty()) {
            scroll.visibility = View.GONE
            try { findViewById<View>(R.id.superAppSearchClear).visibility = View.GONE } catch (_: Exception) {}
            return
        }
        findViewById<View>(R.id.superAppSearchClear).visibility = View.VISIBLE
        // saran diurutkan dari aplikasi yang paling sering dibuka;
        // aplikasi tersembunyi TETAP tampil & bisa dibuka dari kolom cari
        // (menyembunyikan hanya berlaku untuk grid App Drawer)
        val matches = searchSuggestions
            .filter { it.nameLower.contains(q) }
            .sortedByDescending { appOpenFreq(it.key) }
            .take(8)
        if (matches.isEmpty()) {
            row.addView(TextView(this).apply {
                text = "Tidak ada aplikasi cocok"
                setTextColor(Color.parseColor("#8B909E"))
                textSize = 12f
                setPadding(dp(10), dp(10), dp(6), dp(10))
                gravity = Gravity.CENTER_VERTICAL
            })
        } else {
            for (m in matches) row.addView(createSearchSuggestionChip(m))
        }
        // chip terakhir: cari query di Google
        row.addView(createGoogleSearchChip(query.trim()))
        scroll.visibility = View.VISIBLE
    }

    private fun hideSearchSuggestionRow() {
        try { findViewById<HorizontalScrollView>(R.id.superAppSuggestScroll).visibility = View.GONE } catch (_: Exception) {}
        try { findViewById<View>(R.id.superAppSearchClear).visibility = View.GONE } catch (_: Exception) {}
    }

    /** Lepas fokus dari kolom cari (kalau ada) dan sembunyikan keyboard.
     *  WAJIB dipanggil setiap layar ditutup / kembali ke homescreen — tanpa ini
     *  papan ketik bisa tetap muncul di atas homescreen. */
    private fun hideSearchKeyboard() {
        hideImeFor(R.id.superAppSearch)
    }

    /** Sama seperti hideSearchKeyboard, khusus kolom cari halaman GTcon. */
    private fun hideIconsKeyboard() {
        hideImeFor(R.id.iconsSearch)
    }

    private fun hideImeFor(id: Int) {
        val input = findViewById<EditText>(id) ?: return
        val token = try { input.windowToken } catch (_: Exception) { null }
        try { input.clearFocus() } catch (_: Exception) {}
        try {
            val imm = getSystemService(android.content.Context.INPUT_METHOD_SERVICE) as? InputMethodManager
            if (token != null) imm?.hideSoftInputFromWindow(token, 0)
        } catch (_: Exception) {
        }
    }

    private fun openGoogleSearch(q: String) {
        hideSearchSuggestionRow()
        hideSearchKeyboard()
        try {
            val intent = Intent(Intent.ACTION_WEB_SEARCH).apply {
                putExtra(android.app.SearchManager.QUERY, q)
            }
            startActivity(intent)
        } catch (_: Exception) {
            try {
                startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse(
                    "https://www.google.com/search?q=" + android.net.Uri.encode(q))))
            } catch (_: Exception) {
            }
        }
    }

    private fun createGoogleSearchChip(q: String): View {
        val iconBox = FrameLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(46), dp(46))
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(11).toFloat()
                setColor(Color.parseColor("#F2F3F7"))
            }
        }
        iconBox.addView(ImageView(this).apply {
            layoutParams = FrameLayout.LayoutParams(dp(22), dp(22)).apply { gravity = Gravity.CENTER }
            setImageDrawable(getDrawable(R.drawable.ic_search))
        })
        val chip = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            isClickable = true
            isFocusable = true
            setPadding(dp(6), dp(2), dp(6), dp(2))
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            )
            contentDescription = "Cari \"$q\" di Google"
            setOnClickListener { Haptics.tap(this);
                this@MainActivity.findViewById<EditText>(R.id.superAppSearch)?.text?.clear()
                openGoogleSearch(q)
            }
        }
        chip.addView(iconBox)
        chip.addView(TextView(this).apply {
            text = "Cari"
            textSize = 9.5f
            setTextColor(Color.parseColor("#37342F"))
            maxLines = 1
            gravity = Gravity.CENTER
            setPadding(0, dp(2), 0, 0)
        })
        return chip
    }

    private fun openSearchSuggestion(s: SearchSuggestion) {
        hideSearchSuggestionRow()
        hideSearchKeyboard()
        s.open()
    }

    private fun createSearchSuggestionChip(s: SearchSuggestion): View {
        val iconBox = FrameLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(46), dp(46))
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(11).toFloat()
                setColor(Color.parseColor("#F2F3F7"))
            }
        }
        val iconView = ImageView(this).apply {
            layoutParams = FrameLayout.LayoutParams(dp(30), dp(30)).apply { gravity = Gravity.CENTER }
            setImageDrawable(s.icon ?: runCatching { getDrawable(s.iconRes) }.getOrNull())
        }
        iconBox.addView(iconView)
        val chip = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            isClickable = true
            isFocusable = true
            setPadding(dp(6), dp(2), dp(6), dp(2))
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            )
            contentDescription = "Buka ${s.label}"
            setOnClickListener { Haptics.tap(this);
                val input = this@MainActivity.findViewById<EditText>(R.id.superAppSearch)
                input?.text?.clear() // kolom cari dikosongkan setelah saran dipilih
                openSearchSuggestion(s)
            }
        }
        chip.addView(iconBox)
        chip.addView(TextView(this).apply {
            text = s.label
            textSize = 9.5f
            setTextColor(Color.parseColor("#37342F"))
            maxLines = 1
            maxWidth = dp(66)
            ellipsize = TextUtils.TruncateAt.END
            gravity = Gravity.CENTER
            setPadding(0, dp(2), 0, 0)
        })
        return chip
    }

    private data class DrawerApp(val label: String, val pkg: String, val act: String, val icon: Drawable)

    /** Halaman 0 = Super App (ikon bawaan); halaman 1..N = App Drawer (aplikasi terpasang). */
    /** Daftar "pkg/act" komponen peluncur terpasang (ringan — tanpa label/ikon). */
    /** null bila query gagal atau kosong — sinyal "jangan percaya daftar terpasang":
     *  pemanggil WAJIB melewati pembersihan data tersembunyi (jangan sampai
     *  aplikasi tersembunyi ter-aktivasi kembali karena query sesaat gagal). */
    private fun installedLauncherComponents(): Set<String>? = try {
        @Suppress("DEPRECATION")
        packageManager.queryIntentActivities(
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0
        ).mapNotNull { ri -> ri.activityInfo?.let { "${it.packageName}/${it.name}" } }
            .toSet()
            .takeIf { it.isNotEmpty() }
    } catch (_: Exception) {
        null
    }

    /** Tanda tangan daftar komponen peluncur saat pager terakhir dibangun. */
    private var launcherPkgSig: Set<String>? = null

    /** Buang data tersimpan milik paket yang sudah tidak terpasang (mis. setelah uninstall). */
    private fun pruneRemovedLauncherPackages() {
        try {
            val components = installedLauncherComponents() ?: return
            val installed = components.map { it.substringBefore('/') }.toHashSet()
            val hidden = hiddenApps()
            val prunedHidden = hidden.filterTo(HashSet()) { it in installed }
            if (prunedHidden.size != hidden.size) setHiddenApps(prunedHidden)
            val staleLabels = labelPrefs.all.keys.filter { it !in installed }
            if (staleLabels.isNotEmpty()) {
                labelPrefs.edit().apply { staleLabels.forEach { remove(it) } }.apply()
            }
            val order = loadOrder("drawer_order")
            val prunedOrder = order.filter { it in installed }
            if (prunedOrder.size != order.size) saveOrder("drawer_order", prunedOrder)
        } catch (_: Exception) {
            // bersih-bersih gagal tidak boleh menggagalkan pembukaan launcher
        }
    }

    private fun buildPagerPages() {
        val pager = findViewById<HorizontalPagerView>(R.id.superAppPager)
        iconCells.clear()
        iconCells.clear()
        currentBuildPage = 0
        pager.addView(buildSuperAppPage())
        buildDrawerPages().forEachIndexed { idx, page ->
            pager.addView(page)
        }
        currentBuildPage = 0
        launcherPkgSig = installedLauncherComponents()
        registerHiddenAppSuggestions()
    }

    /** Aplikasi tersembunyi tidak dirender di grid App Drawer, tapi HARUS tetap muncul &
     *  bisa dibuka dari kolom cari Super App — daftarkan sebagai saran pencarian.
     *  Dipanggil di SETIAP pembentukan halaman (cold start lewat onCreate & rebuildDrawer). */
    private fun registerHiddenAppSuggestions() {
        val hiddenSet = hiddenApps()
        if (hiddenSet.isEmpty()) return
        try {
            for (app in computeDrawerApps(includeHidden = true)) {
                if (app.pkg !in hiddenSet) continue
                if (searchSuggestions.any { it.key == app.pkg }) continue
                searchSuggestions.add(
                    SearchSuggestion(app.pkg, app.label, app.label.lowercase(Locale.getDefault()), iconFor(app), 0) { launchDrawerApp(app) },
                )
            }
        } catch (_: Exception) {
        }
    }

    private data class SuperAppItem(val key: String, val iconRes: Int, val label: String)
    private data class CalEventItem(
        val title: String,
        val begin: Long,
        val end: Long,
        val allDay: Boolean,
        val calendarName: String,
        val color: Int,
    )
    private data class CalTodo(val id: Long, var title: String, var done: Boolean)

    private fun superAppItems(): List<SuperAppItem> {
        val items = listOf(
            SuperAppItem("jam", R.drawable.ic_sa_jam, "GTclock"),
            SuperAppItem("cal", R.drawable.ic_sa_cal, "GTCal"),
            // Tile “GTcon” disembunyikan dari halaman Super App (diminta pengguna):
            // paket ikon & halaman GTcon bawaan tetap ada — dibuka lewat tahan ikon
            // aplikasi di App Drawer → Edit → Ganti icon.
        )
        val saved = loadOrder("super_order")
        if (saved.isEmpty()) return items
        return items.sortedWith(compareBy({ orderIndex(saved, it.key) }, { it.label }))
    }

    /** Halaman Super App: ikon bawaan menempel di bawah; baris terbawah diisi kiri→kanan
     *  sampai penuh, aplikasi berikutnya membuat baris baru DI ATAS baris yang ada. */
    private fun buildSuperAppPage(): View {
        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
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
        val cols = gridCols()
        // Baris diisi dari bawah ke atas: chunk pertama menempel di tepi bawah,
        // chunk berikutnya (urutan item lebih jauh) menjadi baris baru di atasnya.
        for (chunk in superAppItems().chunked(cols).asReversed()) {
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
            // Kolom tetap: setiap slot selebar 1/cols layar dan ikon berada di tengahnya,
            // sehingga item pertama selalu mulai di kolom 1, item berikutnya di kolom 2, dst.
            for (i in 0 until cols) {
                val slot = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER
                    layoutParams = LinearLayout.LayoutParams(
                        0,
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        1f,
                    )
                }
                val item = chunk.getOrNull(i)
                if (item != null) {
                    slot.addView(createAppIconCell(item.iconRes, item.label, item.key) {
                        when (item.key) {
                            "jam" -> openJam()
                            "cal" -> openCal()
                            "icons" -> openIconsApp()
                        }
                    })
                }
                row.addView(slot)
            }
            page.addView(row)
        }
        return page
    }

    /** Oval raised #F2F3F7 + animasi sink (scale) saat terpencet — semuanya lewat kode. */
    private fun applyRaisedButtonStyle() {
        val raisedIds = intArrayOf(
            R.id.superAppSettings,
            R.id.superAppVoice,
            R.id.moduleVoiceJam,
            R.id.moduleVoiceSettings,
            R.id.moduleVoiceIcons,
            R.id.moduleVoiceCal,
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
            if (dy > threshold || vy > 700f) {
                closeSuperApp()
            } else if (dy < -threshold || vy < -700f) {
                goHomeFromAnywhere() // gesek ke atas di area pager = kembali ke homescreen (halaman pertama)
            }
        }
    }

    /** Daftar aplikasi LAUNCHER terpasang (mengecualikan launcher ini sendiri), dipaginasi 5x5. */
    /** Daftar aplikasi drawer (tersortir mengikuti urutan kustom drag & drop, lalu alfabet). */
    private fun computeDrawerApps(includeHidden: Boolean = false): List<DrawerApp> {
        return try {
            val pm = packageManager
            val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            val activeIconPack = iconPackPkg()
            val hiddenSet = if (includeHidden) emptySet() else hiddenApps()
            @Suppress("DEPRECATION")
            val list = pm.queryIntentActivities(intent, 0)
                .asSequence()
                .filter { it.activityInfo?.packageName != packageName || it.activityInfo?.name != MainActivity::class.java.name }
                .filter { it.activityInfo?.packageName !in hiddenSet }
                .mapNotNull { ri ->
                    val ai = ri.activityInfo ?: return@mapNotNull null
                    val sysLabel = ri.loadLabel(pm)?.toString()?.trim().orEmpty().ifEmpty { ai.name }
                    val label = customLabel(ai.packageName) ?: sysLabel
                    val packed = if (activeIconPack != null) {
                        try { IconPack.iconFor(this, pm, activeIconPack, ai.packageName, ai.name) } catch (_: Exception) { null }
                    } else {
                        null
                    }
                    DrawerApp(label, ai.packageName, ai.name, packed ?: ri.loadIcon(pm))
                }
                .toList()
            val saved = loadOrder("drawer_order")
            list.sortedWith(
                compareBy(
                    { orderIndex(saved, it.pkg) },
                    { it.label.lowercase(Locale.getDefault()) },
                )
            )
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun buildDrawerPages(): List<View> {
        val apps = computeDrawerApps()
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
            drawerPageLabels = emptyList()
            return listOf(page)
        }
        val cols = gridCols()
        val rowsPerPage = gridRows()
        val perPage = cols * rowsPerPage
        drawerPageLabels = apps.chunked(perPage).map { chunk -> chunk.map { it.label } }
        return apps.chunked(perPage).mapIndexed { pageIdx, chunk ->
            currentBuildPage = pageIdx + 1   // 1..N (0 = Super App)
            // Grid diisi dari BARIS ATAS ke bawah (sesuai permintaan: urutan mulai baris pertama/paling atas);
            // tinggi baris mengikuti ikon, bukan diregangkan.
            val page = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.TOP
                setBackgroundColor(Color.parseColor("#EBECF0"))
                clipChildren = false
                clipToPadding = false
                setPadding(0, mm(2f), 0, 0)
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
        }
        cell.addView(SoftTileView(this).apply {
            glyphScale = 0.75f
            setGlyphDrawable(iconFor(app))
        })
        searchSuggestions.add(SearchSuggestion(app.pkg, app.label, app.label.lowercase(Locale.getDefault()), iconFor(app), 0) { launchDrawerApp(app) })
        attachIconReorder(cell, "drawer", app.pkg, { launchDrawerApp(app) }, { showAppPopup(app) })
        return cell
    }

    private fun launchDrawerApp(app: DrawerApp) {
        // aplikasi tersembunyi BOLEH dibuka dari kolom cari Super App / chip saran;
        // menyembunyikan hanya berlaku untuk grid App Drawer
        try {
            recordAppOpen(app.pkg)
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

    // ===== Urutan ikon (drag & drop) =====

    private val orderPrefs by lazy { getSharedPreferences("app_order", MODE_PRIVATE) }

    private fun loadOrder(key: String): List<String> =
        orderPrefs.getString(key, "")?.split(',')?.map { it.trim() }?.filter { it.isNotEmpty() }.orEmpty()

    private fun saveOrder(key: String, order: List<String>) {
        orderPrefs.edit().putString(key, order.joinToString(",")).apply()
    }

    private fun orderIndex(order: List<String>, key: String): Int =
        order.indexOf(key).let { if (it < 0) Int.MAX_VALUE else it }

    private data class IconCellRef(val cell: View, val scope: String, val key: String, val page: Int)
    private val iconCells = mutableListOf<IconCellRef>()
    // halaman yang sedang dibangun (0 = Super App, 1..N = App Drawer) — dipakai tag page pada IconCellRef
    private var currentBuildPage = 0

    private fun findDropTarget(dragged: View, scope: String, key: String, rawX: Float, rawY: Float): IconCellRef? {
        var best: IconCellRef? = null
        var bestDist = Float.MAX_VALUE
        val loc = IntArray(2)
        val currentPage = findViewById<HorizontalPagerView>(R.id.superAppPager).pageIndex
        for (ref in iconCells) {
            if (ref.scope != scope || ref.key == key || ref.cell === dragged || ref.page != currentPage) continue
            ref.cell.getLocationOnScreen(loc)
            val cx = loc[0] + ref.cell.width / 2f
            val cy = loc[1] + ref.cell.height / 2f
            val d = kotlin.math.hypot((cx - rawX).toDouble(), (cy - rawY).toDouble()).toFloat()
            if (d < bestDist) { bestDist = d; best = ref }
        }
        return if (bestDist < dp(52).toFloat()) best else null
    }

    private fun reorderIcons(scope: String, draggedKey: String, targetKey: String) {
        val current = if (scope == "drawer") computeDrawerApps().map { it.pkg }
                      else superAppItems().map { it.key }
        val list = current.toMutableList()
        // simpan juga key yang belum tercantum (mis. app baru) agar urutan stabil
        if (draggedKey !in list) list.add(draggedKey)
        if (targetKey !in list) list.add(targetKey)
        val i = list.indexOf(draggedKey); val j = list.indexOf(targetKey)
        if (i < 0 || j < 0) return
        // INSERT: ikon yang dipindahkan mengambil posisi target; ikon di antaranya bergeser satu slot.
        // Bukan SWAP — posisi ikon lain tidak dipertukarkan.
        list.removeAt(i)
        list.add(j.coerceIn(0, list.size), draggedKey)
        saveOrder(if (scope == "drawer") "drawer_order" else "super_order", list)
        rebuildDrawer()
    }

    /** Pasang interaksi ikon: tap = buka, tahan+geser = drag & drop urutkan, tahan diam = long-press aksi. */
    private fun attachIconReorder(
        cell: View,
        scope: String,
        key: String,
        onClick: () -> Unit,
        onLongPress: (() -> Unit)?,
    ) {
        iconCells.add(IconCellRef(cell, scope, key, currentBuildPage))
        val pager = findViewById<HorizontalPagerView>(R.id.superAppPager)
        var downX = 0f
        var downY = 0f
        var armed = false
        var dragging = false
        var lp: Runnable? = null
        var highlight: View? = null
        var edgeDir = 0
        var edgeRunnable: Runnable? = null

        fun cancelLp() {
            lp?.let { uiHandler.removeCallbacks(it) }
            lp = null
        }
        fun cancelEdgeSwitch() {
            edgeRunnable?.let { uiHandler.removeCallbacks(it) }
            edgeRunnable = null
            edgeDir = 0
        }

        fun resetVisuals() {
            cancelEdgeSwitch()
            cell.animate().scaleX(1f).scaleY(1f).alpha(1f).setDuration(120).start()
            cell.translationX = 0f
            cell.translationY = 0f
            cell.translationZ = 0f
            highlight?.let { it.animate().scaleX(1f).scaleY(1f).alpha(1f).setDuration(120).start() }
            highlight = null
        }

        cell.isClickable = true
        cell.isFocusable = true
        cell.setOnTouchListener { v, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downX = event.rawX; downY = event.rawY
                    armed = false; dragging = false
                    Haptics.tap(this@MainActivity)
                    val r = Runnable {
                        armed = true
                        Haptics.hold(this@MainActivity)
                        v.animate().scaleX(1.12f).scaleY(1.12f).alpha(0.92f).setDuration(140).start()
                        v.translationZ = dp(8).toFloat()
                    }
                    lp = r
                    uiHandler.postDelayed(r, 420)
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = event.rawX - downX
                    val dy = event.rawY - downY
                    if (!dragging) {
                        if (armed) {
                            if (abs(dx) > dp(6) || abs(dy) > dp(6)) {
                                dragging = true
                                pager.lockTouch = true
                            }
                        } else if (abs(dx) > dp(10) || abs(dy) > dp(10)) {
                            cancelLp()
                        }
                    }
                    if (dragging) {
                        v.translationX = dx
                        v.translationY = dy
                        // Auto pindah halaman: tahan di tepi kiri/kanan pager ~750ms (hanya App Drawer)
                        if (scope == "drawer") {
                            val pagerW = (pager.width.takeIf { it > 0 }
                                ?: resources.displayMetrics.widthPixels).toFloat()
                            val edgeBand = dp(36).toFloat()
                            val dir = when {
                                event.rawX < edgeBand -> -1
                                event.rawX > pagerW - edgeBand -> 1
                                else -> 0
                            }
                            if (dir == 0) {
                                cancelEdgeSwitch()
                            } else if (edgeDir != dir || edgeRunnable == null) {
                                cancelEdgeSwitch()
                                edgeDir = dir
                                val r = Runnable {
                                    edgeRunnable = null
                                    edgeDir = 0
                                    val p = pager.pageIndex + dir
                                    if (p in 0 until pager.pageCount) pager.setPage(p)
                                }
                                edgeRunnable = r
                                uiHandler.postDelayed(r, 750)
                            }
                        }
                        val target = findDropTarget(v, scope, key, event.rawX, event.rawY)
                        if (target?.cell !== highlight) {
                            highlight?.let { it.animate().scaleX(1f).scaleY(1f).alpha(1f).setDuration(120).start() }
                            highlight = target?.cell
                            target?.cell?.let {
                                it.animate().scaleX(1.1f).scaleY(1.1f).alpha(0.7f).setDuration(120).start()
                            }
                        }
                    }
                    true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    cancelLp()
                    val wasDragging = dragging
                    val wasArmed = armed
                    dragging = false
                    armed = false
                    pager.lockTouch = false
                    val isUp = event.actionMasked == MotionEvent.ACTION_UP
                    if (isUp && wasDragging) {
                        val target = findDropTarget(v, scope, key, event.rawX, event.rawY)
                        resetVisuals()
                        if (target != null && target.key != key) reorderIcons(scope, key, target.key)
                    } else if (isUp && wasArmed) {
                        resetVisuals()
                        onLongPress?.invoke()
                    } else if (isUp && abs(event.rawX - downX) < dp(10) && abs(event.rawY - downY) < dp(10)) {
                        resetVisuals()
                        onClick()
                    } else {
                        resetVisuals()
                    }
                    true
                }
                else -> true
            }
        }
    }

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
        // commit() (bukan apply): penyembunyian dicatat sinkron — tidak hilang
        // bila proses dimatikan langsung setelah pengguna menyembunyikan aplikasi
        hiddenPrefs.edit().putStringSet("pkgs", value).commit()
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
        searchSuggestions.clear()
        buildPagerPages()   // (sekalian mendaftarkan aplikasi tersembunyi sebagai saran cari)
        val target = keep.coerceIn(0, pager.pageCount - 1)
        pager.setPage(target, animate = false)
        // baris saran di atas search bar mungkin masih menampilkan aplikasi yang baru disembunyikan —
        // bangun ulang dengan query aktif (atau sembunyikan bila query kosong)
        try {
            val q = findViewById<EditText>(R.id.superAppSearch)?.text?.toString().orEmpty()
            if (q.isNotBlank()) updateSearchSuggestionRow(q) else hideSearchSuggestionRow()
        } catch (_: Exception) {
            try { hideSearchSuggestionRow() } catch (_: Exception) {}
        }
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
                setOnClickListener { Haptics.tap(this); 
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
                typeface = nunitoBold()
                setPadding(mm(1.6f), mm(0.4f), 0, mm(0.4f))
            })
            container.addView(row)
        }
    }

    /** Nunito Sans Bold dari resources (canvas/typeface eksplisit). */
    private fun nunitoBold(): android.graphics.Typeface = resources.getFont(R.font.nunito_bold)
    private fun nunitoMedium(): android.graphics.Typeface = resources.getFont(R.font.nunito_medium)

    /** Teks engrave (cekung): teks gelap + shadow putih offset bawah — terkesan terukir di kartu. */
    private fun engrave(tv: TextView, base: Int, shadow: Int, radiusDp: Float, dyDp: Float) {
        tv.setTextColor(base)
        val d = resources.displayMetrics.density
        tv.setShadowLayer(d * radiusDp, 0f, d * dyDp, shadow)
    }

    // ===== Perintah suara (tombol suara di bar bawah) =====

    private fun onVoiceButtonTapped() {
        if (voiceActive) {
            stopVoiceSession()
            return
        }
        if (checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            pendingVoicePermission = true
            requestPermissions(arrayOf(android.Manifest.permission.RECORD_AUDIO), REQ_RECORD_AUDIO)
            return
        }
        beginVoiceSession()
    }

    /** Mulai sesi suara: tampilkan wajah suara (animasi) lalu mulai mendengar. */
    private fun beginVoiceSession() {
        voiceActive = true
        islandController?.setVoiceActive(true)
        val onModule = jamOpen || settingsOpen || iconsOpen || calOpen
        findViewById<View>(R.id.moduleVoiceJam).visibility = if (onModule) View.GONE else View.VISIBLE
        findViewById<View>(R.id.moduleVoiceSettings).visibility = if (onModule) View.GONE else View.VISIBLE
        findViewById<View>(R.id.moduleVoiceIcons).visibility = if (onModule) View.GONE else View.VISIBLE
        findViewById<View>(R.id.moduleVoiceCal).visibility = if (onModule) View.GONE else View.VISIBLE
        if (onModule) {
            findViewById<VoiceFaceView>(R.id.moduleVoiceFace).apply {
                onFaceTap = { stopVoiceSession() }
                enter()
            }
        } else {
            findViewById<VoiceFaceView>(R.id.moduleVoiceFace).exit()
        }
        silenceStrikes = 0
        pendingStopAfterAnswer = false
        overlayHintShown = false
        // keyboard tidak boleh tampil saat wajah suara aktif
        try {
            val imm = getSystemService(INPUT_METHOD_SERVICE) as android.view.inputmethod.InputMethodManager
            currentFocus?.let { imm.hideSoftInputFromWindow(it.windowToken, 0) }
        } catch (_: Exception) {
        }
        findViewById<VoiceFaceView>(R.id.voiceFace).enter()
        scheduleIdleTimer()
        updateEyeOverlay()
        startListening()
    }

    private fun startListening() {
        startVoiceMatchCapture()
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            say("Pengenalan suara tidak tersedia di perangkat ini")
            return
        }
        try {
            speechRecognizer?.cancel()
            speechRecognizer?.destroy()
        } catch (_: Exception) {
        }
        val recognizer = SpeechRecognizer.createSpeechRecognizer(this)
        speechRecognizer = recognizer
        recognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: android.os.Bundle?) {}
            override fun onBeginningOfSpeech() {
                silenceStrikes = 0
                scheduleIdleTimer()
            }
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {
                scheduleIdleTimer()
            }
            override fun onError(error: Int) {
                val message = when (error) {
                    SpeechRecognizer.ERROR_NO_MATCH -> "Maaf, perintah tidak dikenali"
                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Tidak ada suara yang terdengar"
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Izin mikrofon belum diberikan"
                    SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Koneksi bermasalah, coba lagi"
                    else -> "Pengenalan suara gagal (kode $error)"
                }
                discardVoiceMatchCapture()
                silenceStrikes += 1
                scheduleIdleTimer()
                if (silenceStrikes >= 3) {
                    if (!launcherVisible) {
                        Toast.makeText(this@MainActivity, "Sesi suara berakhir (3x gagal dengar)", Toast.LENGTH_SHORT).show()
                    }
                    stopVoiceSession()
                    return
                }
                if (error != SpeechRecognizer.ERROR_NO_MATCH && error != SpeechRecognizer.ERROR_SPEECH_TIMEOUT) {
                    say(message)          // jawaban dibacakan/kartu, lalu re-arm di onDone
                } else {
                    rearmSoon(380L)       // hening/tidak cocok: diam sebentar lalu dengar lagi
                }
            }
            override fun onResults(results: android.os.Bundle?) {
                silenceStrikes = 0
                scheduleIdleTimer()
                val pcm = takeVoiceMatchCapture()
                if (!VoiceMatch.verify(this@MainActivity, pcm)) {
                    rejectByVoiceMatch()
                    return
                }
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
                handleVoiceCommand(matches.firstOrNull().orEmpty())
            }
            override fun onPartialResults(partialResults: android.os.Bundle?) {}
            override fun onEvent(eventType: Int, params: android.os.Bundle?) {}
        })
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "id-ID")
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
            putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, packageName)
        }
        try {
            recognizer.startListening(intent)
        } catch (_: Exception) {
            say("Pengenalan suara tidak bisa dimulai")
        }
    }

    /** Hentikan sesi suara: batalkan pendengaran, kembalikan bar bawah. */
    private fun stopVoiceSession() {
        if (!voiceActive) return
        voiceActive = false
        islandController?.setVoiceActive(false)
        stopVisemeFallback()
        currentUtterance = null
        dismissAnswerCard()
        try {
            speechRecognizer?.cancel()
            speechRecognizer?.destroy()
        } catch (_: Exception) {
        }
        speechRecognizer = null
        try {
            tts?.stop()
        } catch (_: Exception) {
        }
        uiHandler.removeCallbacks(idleRunnable)
        silenceStrikes = 0
        pendingStopAfterAnswer = false
        discardVoiceMatchCapture()
        removeEyeOverlay()
        findViewById<VoiceFaceView>(R.id.voiceFace).exit()
        findViewById<VoiceFaceView>(R.id.moduleVoiceFace).exit()
        findViewById<View>(R.id.moduleVoiceJam).visibility = View.VISIBLE
        findViewById<View>(R.id.moduleVoiceSettings).visibility = View.VISIBLE
        findViewById<View>(R.id.moduleVoiceIcons).visibility = View.VISIBLE
        findViewById<View>(R.id.moduleVoiceCal).visibility = View.VISIBLE
    }

    private fun normalizeVoice(s: String): String =
        s.lowercase(Locale.getDefault())
            .replace(Regex("[\\p{Punct}]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()

    /** Jalankan perintah suara hasil pengenalan. */
    private fun handleVoiceCommand(raw: String) {
        val cmd = normalizeVoice(raw)
        if (cmd.isEmpty()) {
            say("Maaf, saya tidak mendengar apa pun")
            return
        }
        // Perintah: hentikan sesi
        if (cmd == "berhenti" || cmd == "selesai" || cmd == "keluar" || cmd == "matikan" ||
            cmd == "stop" || cmd == "matikan suara" || cmd == "tutup sesi"
        ) {
            pendingStopAfterAnswer = true
            say("Sesi suara dihentikan")
            return
        }
        // Perintah: baca layar
        if (cmd.contains("baca")) {
            readScreenAloud()
            return
        }
        // Perintah: klik/ketuk/tekan/pencet/sentuh [tombol] <label> — semua layar (di semua aplikasi)
        val clickMatch = Regex("^(klik|ketuk|tekan|pencet|sentuh)(\\s+tombol)?\\s+(.{2,})$").find(cmd)
        if (clickMatch != null) {
            voiceClick(clickMatch.groupValues[3].trim())
            return
        }
        // Perintah modul: tutup Jam / Pengaturan
        if (cmd == "tutup jam") {
            if (jamOpen) { closeJam(); say("Jam GT ditutup") } else say("Jam GT tidak sedang dibuka")
            return
        }
        if (cmd == "tutup pengaturan") {
            if (settingsOpen) { closeSettings(); say("Pengaturan ditutup") } else say("Pengaturan tidak sedang dibuka")
            return
        }
        // Navigasi global (butuh aksesibilitas untuk aplikasi lain)
        if (cmd == "kembali" || cmd == "back" || cmd == "tutup") {
            globalBackCommand()
            return
        }
        if (cmd == "beranda" || cmd == "home" || cmd == "homescreen" || cmd == "layar utama") {
            globalHomeCommand()
            return
        }
        // Waktu & tanggal (di mana pun)
        if (cmd.contains("jam berapa") || cmd.contains("pukul berapa")) {
            val now = Calendar.getInstance()
            val t = SimpleDateFormat("HH.mm", Locale("in", "ID")).format(now.time)
            say("Sekarang pukul $t")
            return
        }
        if (cmd.contains("tanggal berapa") || cmd.contains("hari apa") || cmd == "tanggal" || cmd == "hari ini") {
            say(dateFormat.format(Calendar.getInstance().time))
            return
        }
        // Perintah timer GTclock: setel / sisa / jeda / lanjut / batal (harus sebelum cabang "buka …")
        val timerMatch = Regex("^(?:setel|atur|pasang|mulai|jalankan|set)?\\s*timer\\s+(\\d{1,3})\\s*(menit|mnt|jam|detik|dtk)?$").find(cmd)
        if (timerMatch != null) {
            val n = timerMatch.groupValues[1].toIntOrNull() ?: 0
            val unit = timerMatch.groupValues[2].ifEmpty { "menit" }
            val ms = when (unit) {
                "jam" -> n * 3_600_000L
                "detik", "dtk" -> n * 1_000L
                else -> n * 60_000L
            }
            when {
                n <= 0 || ms < 1_000L -> say("Durasi timer tidak valid")
                ms > 120L * 60_000L -> say("Maksimal timer 120 menit")
                else -> {
                    JamScheduler.startTimerMs(this, ms)
                    if (!jamOpen) openJam()
                    setActiveJamTool(2)
                    refreshJamTimerUi()
                    val label = when (unit) {
                        "jam" -> "$n jam"
                        "detik", "dtk" -> "$n detik"
                        else -> "$n menit"
                    }
                    say("Timer $label dimulai")
                }
            }
            return
        }
        if (cmd == "sisa timer" || cmd == "sisa waktu timer" || cmd == "timer berapa" ||
            cmd == "timer berapa menit lagi" || cmd == "berapa sisa timer" || cmd == "berapa menit lagi"
        ) {
            val st = JamScheduler.timerState(this)
            if (st == "running" || st == "paused") {
                val totalSec = JamScheduler.timerRemainingMs(this) / 1000L
                val menit = totalSec / 60L
                val detik = totalSec % 60L
                say(if (menit > 0) "Sisa timer $menit menit $detik detik" else "Sisa timer $detik detik")
            } else {
                say("Tidak ada timer yang berjalan")
            }
            return
        }
        if (cmd == "jeda timer" || cmd == "pause timer" || cmd == "tahan timer") {
            if (JamScheduler.timerState(this) == "running") {
                JamScheduler.pauseTimer(this)
                refreshJamTimerUi()
                say("Timer dijeda")
            } else {
                say("Timer tidak sedang berjalan")
            }
            return
        }
        if (cmd == "lanjutkan timer" || cmd == "lanjut timer" || cmd == "resume timer" || cmd == "terusin timer") {
            if (JamScheduler.resumeTimer(this)) {
                refreshJamTimerUi()
                say("Timer dilanjutkan")
            } else {
                say("Tidak ada timer yang dijeda")
            }
            return
        }
        if (cmd == "batal timer" || cmd == "batalkan timer" || cmd == "hentikan timer" ||
            cmd == "matikan timer" || cmd == "stop timer"
        ) {
            JamScheduler.cancelTimer(this)
            refreshJamTimerUi()
            say("Timer dibatalkan")
            return
        }
        if (cmd == "buka timer" || cmd == "buka halaman timer" || cmd == "halaman timer" ||
            cmd == "buka jam timer"
        ) {
            if (!jamOpen) openJam()
            setActiveJamTool(2)
            say("Halaman timer dibuka")
            return
        }
        // Buka modul/halaman launcher
        if (cmd == "buka gtclock" || cmd == "buka gt clock" || cmd == "buka jam" || cmd == "buka aplikasi jam" || cmd == "buka modul jam") {
            say("Membuka GTclock"); openJam(); return
        }
        if (cmd == "buka gtcal" || cmd == "buka gt cal" || cmd == "buka kalender" || cmd == "buka aplikasi kalender" || cmd == "buka modul kalender" || cmd == "buka calendar") {
            say("Membuka GTCal"); openCal(); return
        }
        if (cmd == "buka gtboard" || cmd == "buka gt board" ||
            cmd == "buka keyboardgt" || cmd == "buka keyboard gt" || cmd == "buka keyboard" || cmd == "buka gtkeyboard"
        ) {
            say("Membuka GTboard"); openSettings("keyboard"); return
        }
        if (cmd == "buka gtedge" || cmd == "buka gt edge" || cmd == "buka edgegt" || cmd == "buka edge gt" || cmd == "buka edge" || cmd == "buka smart edge") {
            say("Membuka GTedge"); openSettings("edge"); return
        }
        if (cmd == "buka super app" || cmd == "buka halaman super app") {
            say("Membuka Super App"); openSuperApp(); return
        }
        if (cmd == "buka pengaturan" || cmd == "buka pengaturan launcher" || cmd == "buka setelan" || cmd == "buka setelan launcher" || cmd == "pengaturan") {
            say("Membuka Pengaturan Launcher"); openSettings(); return
        }
        if (cmd == "buka pengaturan perangkat" || cmd == "buka pengaturan android" || cmd == "buka pengaturan sistem" ||
            cmd == "buka setelan android" || cmd == "buka setelan sistem" || cmd == "buka setelan perangkat"
        ) {
            say("Membuka Pengaturan perangkat"); openDeviceSettings(); return
        }
        // Cari aplikasi
        if (cmd == "cari") {
            say("Cari aplikasi apa?")
            return
        }
        if (cmd.startsWith("cari ")) {
            voiceSearch(cmd.removePrefix("cari ").trim())
            return
        }
        // Perintah: buka aplikasi
        val cleaned = cmd
            .removePrefix("tolong ")
            .removePrefix("buka aplikasi ")
            .removePrefix("buka ")
            .removePrefix("bukakan ")
            .removePrefix("jalankan ")
            .removePrefix("tampilkan ")
            .removePrefix("aplikasi ")
            .trim()
        if (cleaned.isEmpty()) {
            say("Aplikasi apa yang ingin dibuka?")
            return
        }
        val match = matchAppForVoice(cleaned)
        if (match != null) {
            say("Membuka ${match.first}")
            match.second()
            return
        }
        say("Aplikasi $cleaned tidak ditemukan")
    }

    /** Cocokkan nama aplikasi (built-in Super App + semua aplikasi terpasang). */
    private fun matchAppForVoice(query: String): Pair<String, () -> Unit>? {
        fun scoreOf(label: String): Int {
            val n = normalizeVoice(label)
            if (n.isEmpty()) return 0
            return when {
                n == query -> 4
                n.startsWith(query) -> 3
                n.contains(query) -> 2
                query.length >= 3 && query.contains(n) -> 1
                else -> 0
            }
        }
        val candidates = mutableListOf<Triple<String, String, Int>>() // label, aksiKey, skor
        for (item in superAppItems()) {
            val sc = scoreOf(item.label)
            if (sc > 0) candidates += Triple(item.label, "builtin:${item.key}", sc)
        }
        // alias GTCal (bahasa Indonesia/Inggris)
        if (query.contains("kalender") || query.contains("calendar") || query.contains("gtcal")) {
            candidates += Triple("GTCal", "builtin:cal", 3)
        }
        val apps = computeDrawerApps()
        for (app in apps) {
            val sc = scoreOf(app.label)
            if (sc > 0) candidates += Triple(app.label, "pkg:${app.pkg}|${app.act}", sc)
        }
        if (candidates.isEmpty()) return null
        val bestScore = candidates.maxOf { it.third }
        val best = candidates.filter { it.third == bestScore }.minByOrNull { it.first.length }!!
        val label = best.first
        val action: () -> Unit =
            if (best.second.startsWith("builtin:")) {
                when (best.second.removePrefix("builtin:")) {
                    "jam" -> ({ openJam() })
                    "cal" -> ({ openCal() })
                    else -> ({})
                }
            } else {
                val raw = best.second.removePrefix("pkg:")
                val sep = raw.indexOf('|')
                val pkg = raw.substring(0, sep)
                val act = raw.substring(sep + 1)
                val app = apps.firstOrNull { it.pkg == pkg && it.act == act }
                ({ app?.let { launchDrawerApp(it) } })
            }
        return label to action
    }

    /** Jalankan aksi AccessibilityService lewat bridge; false bila layanan nonaktif. */
    private fun voiceClick(query: String) {
        if (!accessibilityEnabled()) {
            say("Untuk mengeklik lewat suara, aktifkan layanan aksesibilitas LauncherGT di Pengaturan")
            uiHandler.postDelayed({ openAccessibilitySettings() }, 1600)
            return
        }
        Thread {
            val clicked = ScreenActionBridge.click(query)
            uiHandler.post {
                if (clicked != null) say("Mengklik $clicked") else say("Tombol $query tidak ditemukan di layar")
            }
        }.start()
    }

    private fun globalBackCommand() {
        if (!accessibilityEnabled()) {
            when {
                jamOpen -> closeJam()
                iconsOpen -> closeIconsApp()
                calOpen -> closeCal()
                settingsOpen -> closeSettings()
                superAppOpen -> closeSuperApp()
                else -> say("Untuk perintah kembali di aplikasi lain, aktifkan layanan aksesibilitas LauncherGT")
            }
            return
        }
        if (!ScreenActionBridge.globalBack()) say("Tidak bisa kembali")
    }

    private fun globalHomeCommand() {
        if (!accessibilityEnabled()) {
            say("Untuk perintah ini di aplikasi lain, aktifkan layanan aksesibilitas LauncherGT")
            return
        }
        if (!ScreenActionBridge.globalHome()) say("Tidak bisa ke beranda")
    }

    private fun voiceSearch(query: String) {
        if (query.isBlank()) {
            say("Cari aplikasi apa?")
            return
        }
        if (!launcherVisible) {
            say("Pencarian tersedia saat halaman Super App terbuka")
            return
        }
        openSuperApp()
        val input = findViewById<EditText>(R.id.superAppSearch)
        input.setText(query)
        input.setSelection(query.length)
        say("Mencari $query")
    }

    /** Bacakan isi layar saat ini (Super App / Jam / Pengaturan / home; di aplikasi lain lewat aksesibilitas). */
    private fun readScreenAloud() {
        if (launcherVisible) {
            say(currentScreenText())
            return
        }
        // Lintas aplikasi: teks jendela aktif lewat aksesibilitas (fallback cache event)
        val fresh = if (accessibilityEnabled()) {
            ScreenActionBridge.dumpText() ?: ScreenTextBridge.freshText(15000L)
        } else {
            null
        }
        if (!fresh.isNullOrBlank()) {
            say(fresh)
            return
        }
        if (!accessibilityEnabled()) {
            say("Untuk membaca layar di aplikasi lain, aktifkan layanan aksesibilitas LauncherGT di Pengaturan")
            uiHandler.postDelayed({ openAccessibilitySettings() }, 1600)
            return
        }
        say("Tidak ada teks yang bisa dibaca di layar")
    }

    /** Ringkasan teks layar launcher saat ini (dibacakan TTS). */
    private fun currentScreenText(): String = when {
        jamOpen -> {
            val now = Calendar.getInstance()
            val time = SimpleDateFormat("HH mm", Locale("in", "ID")).format(now.time)
            "Sekarang pukul $time. ${dateFormat.format(now.time)}"
        }
        settingsOpen ->
            "Pengaturan Launcher. Di sini ada versi aplikasi, izin dan persetujuan, tampilan App Drawer, serta aplikasi tersembunyi."
        superAppOpen -> {
            val pager = findViewById<HorizontalPagerView>(R.id.superAppPager)
            if (pager.pageIndex == 0) {
                "Halaman Super App. Berisi aplikasi bawaan: Jam GT. Geser ke kiri untuk membuka App Drawer."
            } else {
                val labels = drawerPageLabels.getOrNull(pager.pageIndex - 1).orEmpty()
                if (labels.isEmpty()) {
                    "Halaman App Drawer ${pager.pageIndex}. Tidak ada aplikasi."
                } else {
                    "Halaman App Drawer ${pager.pageIndex}. Berisi: ${labels.joinToString(", ")}"
                }
            }
        }
        else -> "Layar utama. Geser ke atas untuk membuka Super App."
    }

    /** Ucapkan teks lewat TTS (bila Keluaran suara nonaktif/gagal: tampilkan kartu teks). */
    private fun say(text: String) {
        forEachFace { it.setExpression(faceExpressionFor(text)) }
        currentUtterance = text
        rangeStartSeen = false
        islandController?.setVoiceSpeaking(true)
        ensureTts()
        val engine = tts
        if (voiceOutputEnabled() && engine != null && ttsReady) {
            try {
                engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, "gt30_voice")
                return
            } catch (_: Exception) {
            }
        }
        // Mode teks: wajah tetap tampil dengan ekspresi konteks; jawaban tampil sebagai kartu/toast.
        forEachFace { it.setViseme(VoiceFaceView.VISEME_SILENT) }
        islandController?.setVoiceSpeaking(false)
        if (launcherVisible && !jamOpen && !settingsOpen) {
            showAnswerCard(text)
        } else {
            Toast.makeText(this, text.take(320), Toast.LENGTH_LONG).show()
        }
        if (pendingStopAfterAnswer) {
            pendingStopAfterAnswer = false
            stopVoiceSession()
            return
        }
        scheduleIdleTimer()
        rearmSoon(450L)
    }

    /** Kartu jawaban teks (dipakai saat Keluaran suara nonaktif / TTS tidak tersedia). */
    private fun showAnswerCard(text: String) {
        dismissAnswerCard()
        val root = findViewById<FrameLayout>(R.id.homeRoot)
        val dim = View(this).apply {
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
            setBackgroundColor(Color.argb(80, 18, 20, 28))
            setOnClickListener { Haptics.tap(this);  dismissAnswerCard() }
        }
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            val lp = FrameLayout.LayoutParams(
                (resources.displayMetrics.widthPixels * 0.84f).toInt(),
                FrameLayout.LayoutParams.WRAP_CONTENT)
            lp.gravity = Gravity.CENTER
            layoutParams = lp
            val pad = mm(5.2f)
            setPadding(pad, (pad * 0.8f).toInt(), pad, (pad * 0.7f).toInt())
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                setColor(Color.parseColor("#F2F3F7"))
                cornerRadius = mm(4.6f).toFloat()
            }
            elevation = dp(10).toFloat()
            setOnClickListener { Haptics.tap(this);  dismissAnswerCard() }
            contentDescription = "Jawaban. Ketuk untuk menutup."
        }
        val title = TextView(this).apply {
            this.text = "Jawaban"
            setTextColor(Color.parseColor("#FF8B94B4"))
            textSize = 11f
            typeface = nunitoBold()
            letterSpacing = 0.08f
        }
        val body = TextView(this).apply {
            this.text = text
            setTextColor(Color.parseColor("#FF333947"))
            textSize = 15f
            setLineSpacing(mm(1.1f).toFloat(), 1.0f)
            setPadding(0, mm(1.6f).toInt(), 0, 0)
        }
        val hint = TextView(this).apply {
            this.text = "Ketuk di mana pun untuk menutup"
            setTextColor(Color.parseColor("#FFA3A8B2"))
            textSize = 10.5f
            setPadding(0, mm(2.0f).toInt(), 0, 0)
        }
        card.addView(title); card.addView(body); card.addView(hint)
        root.addView(dim); root.addView(card)
        answerCardView = card
        card.tag = dim
        card.alpha = 0f
        card.scaleX = 0.92f; card.scaleY = 0.92f
        card.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(220L).start()
    }

    private fun dismissAnswerCard() {
        val card = answerCardView ?: return
        answerCardView = null
        val root = findViewById<FrameLayout>(R.id.homeRoot)
        val dim = card.tag as? View
        try {
            root.removeView(card)
            if (dim != null) root.removeView(dim)
        } catch (_: Exception) {
        }
    }

    private fun ensureTts() {
        if (tts != null) return
        tts = TextToSpeech(this) { status ->
            if (status == TextToSpeech.SUCCESS) {
                try {
                    tts?.language = Locale("in", "ID")
                } catch (_: Exception) {
                }
                ttsReady = true
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        if (utteranceId != "gt30_voice") return
                        // Bila 800 ms kemudian belum ada event onRangeStart, pakai ticker viseme estimasi.
                        uiHandler.postDelayed({
                            if (!rangeStartSeen && voiceActive) {
                                currentUtterance?.let { startVisemeFallback(it) }
                            }
                        }, 800L)
                    }
                    override fun onRangeStart(utteranceId: String?, start: Int, end: Int, frameRate: Int) {
                        if (utteranceId != "gt30_voice") return
                        rangeStartSeen = true
                        stopVisemeFallback()
                        val text = currentUtterance ?: return
                        val vis = visemeForRange(text, start, end)
                        uiHandler.post { forEachFace { f -> f.setViseme(vis) } }
                    }
                    override fun onDone(utteranceId: String?) {
                        stopVisemeFallback()
                        uiHandler.post {
                            islandController?.setVoiceSpeaking(false)
                            forEachFace { f -> f.setViseme(VoiceFaceView.VISEME_SILENT) }
                            if (pendingStopAfterAnswer) {
                                pendingStopAfterAnswer = false
                                stopVoiceSession()
                                return@post
                            }
                            scheduleIdleTimer()
                            if (voiceActive) rearmSoon(320L)
                        }
                    }
                    override fun onError(utteranceId: String?) {
                        stopVisemeFallback()
                        uiHandler.post {
                            islandController?.setVoiceSpeaking(false)
                            forEachFace { f -> f.setViseme(VoiceFaceView.VISEME_SILENT) }
                            if (pendingStopAfterAnswer) {
                                pendingStopAfterAnswer = false
                                stopVoiceSession()
                                return@post
                            }
                            scheduleIdleTimer()
                            if (voiceActive) rearmSoon(320L)
                        }
                    }
                })
            }
        }
    }

    /** Apakah layanan aksesibilitas baca-layar pengguna aktif? */
    private fun accessibilityEnabled(): Boolean {
        return try {
            val enabled = Settings.Secure.getString(
                contentResolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
            ) ?: return false
            val component = "$packageName/${VoiceAccessibilityService::class.java.name}"
            enabled.split(':').any { it.equals(component, ignoreCase = true) || it.equals("$packageName/.VoiceAccessibilityService", ignoreCase = true) }
        } catch (_: Exception) {
            false
        }
    }

    private fun openAccessibilitySettings() {
        try {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        } catch (_: Exception) {
            try {
                startActivity(Intent(Settings.ACTION_SETTINGS))
            } catch (_: Exception) {
            }
        }
    }

    // ===== Pengaturan: izin & persetujuan, grid, fitur =====

    // ===== Voice Match: latihan & status (Pengaturan → Suara saya) =====

    private fun openVoiceMatchTraining() {
        if (checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            pendingVoiceMatchTraining = true
            requestPermissions(arrayOf(android.Manifest.permission.RECORD_AUDIO), REQ_RECORD_AUDIO)
            return
        }
        dismissVoiceMatchTraining()
        vmSessionCount = 0
        vmBusy = false
        val root = findViewById<FrameLayout>(R.id.homeRoot)
        val dim = View(this).apply {
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
            setBackgroundColor(Color.argb(80, 18, 20, 28))
            setOnClickListener { Haptics.tap(this);  dismissVoiceMatchTraining() }
        }
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            val lp = FrameLayout.LayoutParams(
                (resources.displayMetrics.widthPixels * 0.86f).toInt(),
                FrameLayout.LayoutParams.WRAP_CONTENT)
            lp.gravity = Gravity.CENTER
            layoutParams = lp
            val pad = mm(5.2f)
            setPadding(pad, (pad * 0.85f).toInt(), pad, (pad * 0.75f).toInt())
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                setColor(Color.parseColor("#F2F3F7"))
                cornerRadius = mm(4.6f).toFloat()
            }
            elevation = dp(10).toFloat()
        }
        val title = TextView(this).apply {
            text = "Latih suara saya"
            setTextColor(Color.parseColor("#FF8B94B4"))
            textSize = 11f
            typeface = nunitoBold()
            letterSpacing = 0.08f
        }
        val instruction = TextView(this).apply {
            text = "Ucapkan dengan wajar: \"Hadir, ini suara saya.\" Ketuk mikrofon sebanyak 6 kali. Template tidak pernah meninggalkan perangkat."
            setTextColor(Color.parseColor("#FF333947"))
            textSize = 13.5f
            setPadding(0, mm(1.8f), 0, 0)
            setLineSpacing(mm(1.1f).toFloat(), 1.0f)
        }
        val status = TextView(this).apply {
            text = "Rekaman 0 dari 6"
            setTextColor(Color.parseColor("#FF8B94B4"))
            textSize = 12f
            setPadding(0, mm(2.0f), 0, 0)
        }
        val micSize = mm(15.5f)
        val mic = ImageView(this).apply {
            setImageResource(R.drawable.ic_voice)
            setColorFilter(Color.parseColor("#FF8B94B4"))
            layoutParams = LinearLayout.LayoutParams(micSize, micSize).apply {
                gravity = Gravity.CENTER_HORIZONTAL
                topMargin = mm(2.6f); bottomMargin = mm(2.2f)
            }
            val padBox = mm(2.6f)
            setPadding(padBox, padBox, padBox, padBox)
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#DBDEE8"))
            }
            elevation = dp(6).toFloat()
            contentDescription = "Rekam contoh suara"
            isClickable = true; isFocusable = true
            setOnClickListener { Haptics.tap(this);  vmRecordOnce() }
        }
        val cancel = TextView(this).apply {
            text = "Batal"
            setTextColor(Color.parseColor("#FFC0504D"))
            textSize = 13f
            typeface = nunitoBold()
            layoutParams = LinearLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT)
                    .apply { gravity = Gravity.END }
            setPadding(mm(3f), mm(1.5f), mm(1f), mm(1.5f))
            isClickable = true; isFocusable = true
            setOnClickListener { Haptics.tap(this);  dismissVoiceMatchTraining() }
        }
        card.addView(title); card.addView(instruction); card.addView(status); card.addView(mic); card.addView(cancel)
        root.addView(dim); root.addView(card)
        vmDim = dim; vmCard = card; vmStatusText = status; vmMicButton = mic
        card.alpha = 0f; card.scaleX = 0.92f; card.scaleY = 0.92f
        card.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(220L).start()
    }

    private fun vmRecordOnce() {
        if (vmBusy) return
        vmBusy = true
        val status = vmStatusText
        status?.text = "Merekam… bicara sekarang"
        val cap = PcmCapture()
        if (!cap.start()) {
            status?.text = "Mikrofon dipakai aplikasi lain — tutup aplikasi lain lalu coba lagi"
            vmBusy = false
            return
        }
        uiHandler.postDelayed({
            val pcm = cap.stop()
            val ok = VoiceMatch.addSample(this, pcm)
            if (!ok) {
                status?.text = "Kurang jelas — ketuk mikrofon untuk coba lagi"
                vmBusy = false
                return@postDelayed
            }
            vmSessionCount += 1
            if (vmSessionCount >= 6) {
                status?.text = "Tersimpan ✓ — verifikasi suara aktif"
                uiHandler.postDelayed({
                    dismissVoiceMatchTraining()
                    refreshVoiceMatchSection()
                }, 1200L)
            } else {
                status?.text = "Rekaman $vmSessionCount dari 6 — lanjutkan"
                vmBusy = false
            }
        }, VM_RECORD_MS)
    }

    private fun dismissVoiceMatchTraining() {
        val card = vmCard ?: return
        vmBusy = false
        val root = findViewById<FrameLayout>(R.id.homeRoot)
        try {
            root.removeView(card)
            vmDim?.let { root.removeView(it) }
        } catch (_: Exception) {
        }
        vmCard = null; vmDim = null; vmStatusText = null; vmMicButton = null
        refreshVoiceMatchSection()
    }

    private fun openT9KeyboardSettings() {
        try {
            startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
        } catch (_: Exception) {
            try { startActivity(Intent(Settings.ACTION_SETTINGS)) } catch (_: Exception) {}
        }
        Toast.makeText(this, "Aktifkan lalu pilih 'GTboard'", Toast.LENGTH_LONG).show()
        uiHandler.postDelayed({ if (settingsOpen) refreshKeyboardTabStatus() }, 2500L)
    }

    private fun openT9KeyboardDefault() {
        try {
            val imm = getSystemService(android.content.Context.INPUT_METHOD_SERVICE) as android.view.inputmethod.InputMethodManager
            imm.showInputMethodPicker()
        } catch (_: Exception) {
            try { startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS)) } catch (_: Exception) {}
            Toast.makeText(this, "Pilih 'GTboard' di daftar keyboard", Toast.LENGTH_LONG).show()
        }
        uiHandler.postDelayed({ if (settingsOpen) refreshKeyboardTabStatus() }, 2500L)
    }

    private fun refreshVoiceMatchSection() {
        val enrolled = VoiceMatch.isEnrolled(this)
        val statusView = findViewById<TextView>(R.id.voiceMatchStatus)
        val clearBtn = findViewById<TextView>(R.id.voiceMatchClear)
        if (statusView != null) {
            statusView.text = if (enrolled) {
                "Terdaftar (${VoiceMatch.enrolledCount(this)} rekaman) — suara lain akan diabaikan sunyi"
            } else {
                "Belum dilatih — ketuk Latih (6 rekaman)"
            }
        }
        if (clearBtn != null) clearBtn.visibility = if (enrolled) View.VISIBLE else View.GONE
        val vmToggle = findViewById<ToggleView>(R.id.voiceMatchToggle)
        vmToggle?.setSwitchState(voiceMatchEnabled(), animate = false)
        val aStatus = findViewById<TextView>(R.id.assistantStatus)
        val aAction = findViewById<TextView>(R.id.assistantAction)
        if (aStatus != null && aAction != null) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                try {
                    val rm = getSystemService(android.app.role.RoleManager::class.java)
                    val held = rm?.isRoleHeld(android.app.role.RoleManager.ROLE_ASSISTANT) == true
                    aStatus.text = if (held) "Status: Aktif (tahan Home / gesture asisten)" else "Status: Belum dipilih"
                    aStatus.setTextColor(Color.parseColor(if (held) "#FF4E8B5E" else "#8B909E"))
                    aAction.text = if (held) "Kelola" else "Jadikan"
                } catch (_: Exception) {
                    aStatus.text = "Status: —"
                }
            } else {
                aStatus.text = "Status: tidak tersedia (butuh Android 10+)"
            }
        }
    }

    private fun requestAssistantRole() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            try {
                val rm = getSystemService(android.app.role.RoleManager::class.java)
                if (rm != null && rm.isRoleAvailable(android.app.role.RoleManager.ROLE_ASSISTANT)) {
                    startActivity(rm.createRequestRoleIntent(android.app.role.RoleManager.ROLE_ASSISTANT))
                    uiHandler.postDelayed({ if (settingsOpen) refreshVoiceMatchSection() }, 2500L)
                    return
                }
            } catch (_: Exception) {
            }
        }
        try {
            startActivity(Intent(Settings.ACTION_VOICE_INPUT_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: Exception) {
            try {
                startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            } catch (_: Exception) {
            }
        }
        Toast.makeText(this, "Pilih 'Asisten digital' → LauncherGT", Toast.LENGTH_LONG).show()
    }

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
        val dStatus = findViewById<TextView>(R.id.defaultLauncherStatus)
        val dAction = findViewById<TextView>(R.id.defaultLauncherAction)
        if (isDefaultLauncher()) {
            dStatus.text = "Status: Default (layar utama perangkat)"
            dStatus.setTextColor(Color.parseColor("#FF4E8B5E"))
            dAction.text = "Kelola"
        } else {
            dStatus.text = "Status: Belum default"
            dStatus.setTextColor(Color.parseColor("#8B909E"))
            dAction.text = "Jadikan"
        }
        val aStatus = findViewById<TextView>(R.id.permAccStatus)
        val aAction = findViewById<TextView>(R.id.permAccAction)
        if (accessibilityEnabled()) {
            aStatus.text = "Status: Aktif"
            aStatus.setTextColor(Color.parseColor("#FF4E8B5E"))
            aAction.text = "Kelola"
        } else {
            aStatus.text = "Status: Belum aktif (opsional)"
            aStatus.setTextColor(Color.parseColor("#8B909E"))
            aAction.text = "Aktifkan"
        }
    }

    private fun isDefaultLauncher(): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            try {
                val rm = getSystemService(android.app.role.RoleManager::class.java)
                if (rm != null) return rm.isRoleHeld(android.app.role.RoleManager.ROLE_HOME)
            } catch (_: Exception) {
            }
        }
        return try {
            @Suppress("DEPRECATION")
            val res = packageManager.resolveActivity(
                Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME),
                android.content.pm.PackageManager.MATCH_DEFAULT_ONLY,
            )
            res?.activityInfo?.packageName == packageName
        } catch (_: Exception) {
            false
        }
    }

    private fun openDefaultLauncherSettings() {
        if (isDefaultLauncher()) {
            try {
                startActivity(Intent(Settings.ACTION_HOME_SETTINGS))
            } catch (_: Exception) {
                openDeviceSettings()
            }
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            try {
                val rm = getSystemService(android.app.role.RoleManager::class.java)
                if (rm != null) {
                    startActivityForResult(
                        rm.createRequestRoleIntent(android.app.role.RoleManager.ROLE_HOME),
                        REQ_DEFAULT_HOME,
                    )
                    return
                }
            } catch (_: Exception) {
            }
        }
        try {
            startActivity(Intent(Settings.ACTION_HOME_SETTINGS))
        } catch (_: Exception) {
            openDeviceSettings()
        }
    }

    private fun updateGridDisplay() {
        updateIconPackDisplay()
        findViewById<TextView>(R.id.colsValue).text = gridCols().toString()
        findViewById<TextView>(R.id.rowsValue).text = gridRows().toString()
    }

    private fun initSettingsControls() {
        // izin admin
        findViewById<TextView>(R.id.permAdminAction).setOnClickListener { Haptics.tap(this); 
            if (adminActive()) openDeviceSecurity() else requestAdmin()
        }
        findViewById<View>(R.id.securitySettingsAction)?.setOnClickListener { Haptics.tap(this);
            openDeviceSecurity()
        }
        findViewById<TextView>(R.id.defaultLauncherAction).setOnClickListener { Haptics.tap(this); 
            openDefaultLauncherSettings()
        }
        findViewById<TextView>(R.id.permAccAction).setOnClickListener { Haptics.tap(this); 
            openAccessibilitySettings()
        }
        findViewById<TextView>(R.id.permSystemButton).setOnClickListener { Haptics.tap(this); 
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
        findViewById<TextView>(R.id.colsMinus).setOnClickListener { Haptics.tap(this); 
            setGridCols(gridCols() - 1); updateGridDisplay(); rebuildDrawer()
        }
        findViewById<TextView>(R.id.colsPlus).setOnClickListener { Haptics.tap(this); 
            setGridCols(gridCols() + 1); updateGridDisplay(); rebuildDrawer()
        }
        findViewById<TextView>(R.id.rowsMinus).setOnClickListener { Haptics.tap(this); 
            setGridRows(gridRows() - 1); updateGridDisplay(); rebuildDrawer()
        }
        findViewById<TextView>(R.id.rowsPlus).setOnClickListener { Haptics.tap(this); 
            setGridRows(gridRows() + 1); updateGridDisplay(); rebuildDrawer()
        }
        // paket ikon
        findViewById<View>(R.id.iconPackRow).setOnClickListener { Haptics.tap(this);  showIconPackDialog() }
        updateGridDisplay()
        // toggle double tap kunci layar
        val lockToggle = findViewById<ToggleView>(R.id.lockToggle)
        lockToggle.compact = true
        lockToggle.setOnSwitchListener { on -> gridPrefs.edit().putBoolean("double_tap_lock", on).apply() }
        lockToggle.setSwitchState(doubleTapLockEnabled(), animate = false)
        // toggle keluaran suara: nonaktif = jawaban dijawab dengan kartu teks
        val voiceToggle = findViewById<ToggleView>(R.id.voiceOutputToggle)
        voiceToggle.compact = true
        voiceToggle.setOnSwitchListener { on -> gridPrefs.edit().putBoolean("voice_output", on).apply() }
        voiceToggle.setSwitchState(voiceOutputEnabled(), animate = false)
        // toggle tombol mata melayang + pintasan izin overlay
        val eyeToggle = findViewById<ToggleView>(R.id.eyeOverlayToggle)
        eyeToggle.compact = true
        eyeToggle.setOnSwitchListener { on -> gridPrefs.edit().putBoolean("eye_overlay", on).apply() }
        eyeToggle.setSwitchState(eyeOverlayEnabled(), animate = false)
        findViewById<TextView>(R.id.overlayPermissionAction).setOnClickListener { Haptics.tap(this); 
            try {
                startActivity(
                    Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")),
                )
            } catch (_: Exception) {
                Toast.makeText(this, "Tidak dapat membuka Setelan izin overlay", Toast.LENGTH_SHORT).show()
            }
        }
        // Voice Match: toggle, latihan, hapus
        val vmToggle = findViewById<ToggleView>(R.id.voiceMatchToggle)
        vmToggle.compact = true
        vmToggle.setOnSwitchListener { on -> gridPrefs.edit().putBoolean("voice_match", on).apply() }
        vmToggle.setSwitchState(voiceMatchEnabled(), animate = false)
        findViewById<TextView>(R.id.voiceMatchTrain).setOnClickListener { Haptics.tap(this);  openVoiceMatchTraining() }
        findViewById<TextView>(R.id.voiceMatchClear).setOnClickListener { Haptics.tap(this); 
            showNeoDialog(
                title = "Hapus template suara?",
                message = "Perintah suara tidak lagi memfilter suara Anda. Lanjutkan?",
                positiveText = "Hapus",
                destructive = true,
                onPositive = { VoiceMatch.clear(this); refreshVoiceMatchSection(); true },
            )
        }
        // Asisten digital
        findViewById<TextView>(R.id.assistantAction).setOnClickListener { Haptics.tap(this);  requestAssistantRole() }
        // GTboard kini tab tersendiri di Pengaturan — lihat wireKeyboardTab()
        refreshVoiceMatchSection()
        // reset ikon kustom
        findViewById<TextView>(R.id.resetIconsButton).setOnClickListener { Haptics.tap(this); 
            showNeoDialog(
                title = "Reset ikon kustom",
                message = "Semua ikon aplikasi yang diganti akan kembali ke ikon bawaan. Lanjutkan?",
                positiveText = "Reset",
                destructive = true,
                onPositive = {
                    try {
                        iconDir.listFiles()?.forEach { f -> runCatching { f.delete() } }
                        rebuildDrawer()
                        Toast.makeText(this, "Ikon kustom direset", Toast.LENGTH_SHORT).show()
                    } catch (_: Exception) {
                        Toast.makeText(this, "Gagal mereset ikon", Toast.LENGTH_SHORT).show()
                    }
                    true
                },
            )
        }
    }

    /**
     * Swipe-up dari tepi bawah layar = kembali ke halaman homescreen dari mana pun:
     * tutup Jam / GTcon / Pengaturan / Super App (semuanya) + App Drawer ke halaman 0.
     * Observe-only (deteksi di dispatchTouchEvent, tidak menelan event).
     */
    private fun goHomeFromAnywhere() {
        var handled = false
        hideSearchKeyboard()
        hideIconsKeyboard()
        if (jamOpen) { closeJam(); handled = true }
        if (iconsOpen) { closeIconsApp(); handled = true }
        if (calOpen) { closeCal(); handled = true }
        if (settingsOpen) { closeSettings(); handled = true }
        if (superAppOpen) { closeSuperApp(); handled = true }
        val pager = findViewById<HorizontalPagerView>(R.id.superAppPager)
        if (pager.pageIndex != 0) {
            pager.setPage(0, false)
            handled = true
        }
        if (handled) Haptics.tap(this)
    }

    /** Pager Super App hanya boleh menerima gestur bila TIDAK ada modul bawaan yang terbuka.
     *  Modul (Jam/GTCal/GTcon/Pengaturan) adalah overlay penuh di atas pager; aliran sentuh
     *  yang tidak dikonsumsi modul (area kosong) jatuh ke cabang paling bawah — pager —
     *  sehingga swipe di dalam modul dulu membalik halaman Super App. Nonaktifkan pager
     *  selama modul terbuka; swipe-bawah/tutup modul tetap ditangani listener root. */
    private fun syncPagerGestureEnabled() {
        findViewById<HorizontalPagerView>(R.id.superAppPager)?.gestureEnabled =
            !(jamOpen || iconsOpen || calOpen || settingsOpen)
    }

    /** Terapkan latar timbul gaya IKON (squircle SoftTileView) ke view — blur Gaussian sejati.
     *  Bila gagal di perangkat mana pun: latar bawaan (v1.319) dibiarkan. */
    private fun applyRaisedHalo(viewId: Int, radiusDp: Float, round: Boolean, padDp: Float, fillTop: Int = 0xFFFFFFFF.toInt(), fillBottom: Int = 0xFFEDEEF3.toInt()) {
        try {
            val v = findViewById<View>(viewId) ?: return
            v.setLayerType(View.LAYER_TYPE_SOFTWARE, null)
            v.background = RaisedHaloDrawable(this, radiusDp, round, padDp, fillTop, fillBottom)
        } catch (_: Throwable) {
            // latar bawaan tetap dipakai — tidak boleh mengganggu layout inti
        }
    }

    /** Ganti seluruh latar "timbul" modul bawaan sekaligus (dipanggil sekali di onCreate). */
    private fun applyAllRaisedHalos() {
        applyRaisedHalo(R.id.jamTimerReset, 21.6f, false, 6f, 0xFFFFFFFF.toInt(), 0xFFEDEEF3.toInt())
        applyRaisedHalo(R.id.jamAlarmAdd, 0f, true, 6f)
        applyRaisedHalo(R.id.jamAlarmBack, 0f, true, 6f)
        applyRaisedHalo(R.id.jamAlarmDelete, 0f, true, 6f)
        applyRaisedHalo(R.id.jamStopwatchReset, 0f, true, 6f)
        applyRaisedHalo(R.id.jamStopwatchLap, 0f, true, 6f)
        applyRaisedHalo(R.id.calTodayButton, 21.6f, false, 6f, 0xFFFFFFFF.toInt(), 0xFFEDEEF3.toInt())
        applyRaisedHalo(R.id.calPrevMonth, 0f, true, 6f)
        applyRaisedHalo(R.id.calNextMonth, 0f, true, 6f)
        applyRaisedHalo(R.id.calMonthPill, 21.6f, false, 6f, 0xFFFFFFFF.toInt(), 0xFFEDEEF3.toInt())
        applyRaisedHalo(R.id.calYearPill, 21.6f, false, 6f, 0xFFFFFFFF.toInt(), 0xFFEDEEF3.toInt())
        applyRaisedHalo(R.id.calCard, 27f, false, 9f, 0xFFFFFFFF.toInt(), 0xFFF6F6F9.toInt())
        applyRaisedHalo(R.id.calEventsCard, 17.6f, false, 6f, 0xFFFFFFFF.toInt(), 0xFFF6F6F9.toInt())
        applyRaisedHalo(R.id.calTodoCard, 17.6f, false, 6f, 0xFFFFFFFF.toInt(), 0xFFF6F6F9.toInt())
        // GTclock: bingkai panel besar (gaya squircle ikon)
        applyRaisedHalo(R.id.jamWorldList, 31.5f, false, 6f, 0xFFFFFFFF.toInt(), 0xFFEDEEF3.toInt())
        applyRaisedHalo(R.id.jamTimerPanel, 31.5f, false, 6f, 0xFFFFFFFF.toInt(), 0xFFEDEEF3.toInt())
        applyRaisedHalo(R.id.jamAlarmPanel, 31.5f, false, 6f, 0xFFFFFFFF.toInt(), 0xFFEDEEF3.toInt())
        applyRaisedHalo(R.id.jamStopwatchPanel, 31.5f, false, 6f, 0xFFFFFFFF.toInt(), 0xFFEDEEF3.toInt())
    }

    /** Latar timbul gaya IKON untuk view yang dibuat programatik (pil bulan/tahun, tombol alarm). */
    private fun raisedHaloOrFallback(radiusDp: Float, round: Boolean, padDp: Float, fallback: Int): android.graphics.drawable.Drawable {
        return try {
            RaisedHaloDrawable(this, radiusDp, round, padDp, 0xFFFFFFFF.toInt(), 0xFFEDEEF3.toInt())
        } catch (_: Throwable) {
            getDrawable(fallback)!!
        }
    }

    // ===== Dialog neumorphic launcher (v1.327) =====

    private fun nunitoRegular(): android.graphics.Typeface = resources.getFont(R.font.nunito_regular)

    /** Kartu dialog timbul Gaussian (resep ikon), fallback jw_card. Perlu software layer. */
    private fun neoCard(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        background = raisedHaloOrFallback(25f, false, 6f, R.drawable.jw_card)
        setLayerType(View.LAYER_TYPE_SOFTWARE, null)
        setPadding(mm(2.4f), mm(2.1f), mm(2.4f), mm(1.5f))
        clipChildren = false
        clipToPadding = false
    }

    /** Latar field cekung (inset) ala launcher: fill #E4E6EC, sudut membulat, tanpa garis bawah material. */
    private fun neoFieldBackground(radiusMm: Float = 2.2f): GradientDrawable = GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        setColor(Color.parseColor("#E4E6EC"))
        cornerRadius = mm(radiusMm).toFloat()
    }

    /** Field teks inset gaya launcher (Nunito Regular, warna teks & hint launcher). */
    private fun neoEditText(hintText: String, maxLines: Int = 1, prefill: String? = null): EditText = EditText(this).apply {
        hint = hintText
        prefill?.let { setText(it); setSelection(it.length) }
        inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
        setPadding(mm(1.7f), mm(1.15f), mm(1.7f), mm(1.15f))
        this.maxLines = maxLines
        background = neoFieldBackground()
        typeface = nunitoRegular()
        textSize = 15f
        setTextColor(Color.parseColor("#2B2F36"))
        setHintTextColor(Color.parseColor("#A3A8B2"))
    }

    /** Pesan panjang (crash/log) digulir di dalam dialog. */
    private fun neoLongMessage(text: String): View {
        val tv = TextView(this).apply {
            this.text = text
            setTextColor(Color.parseColor("#6F747E"))
            textSize = 11.5f
            typeface = nunitoRegular()
            setPadding(mm(0.6f), mm(0.8f), mm(0.6f), mm(0.8f))
            setTextIsSelectable(true)
        }
        return ScrollView(this).apply {
            isVerticalScrollBarEnabled = true
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(280))
            addView(tv)
        }
    }

    private fun setNeoBadge(tv: TextView, on: Boolean) {
        tv.background = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            if (on) {
                setColor(Color.parseColor("#B5765F"))
            } else {
                setColor(Color.TRANSPARENT)
                setStroke(dp(2), Color.parseColor("#C7C8D2"))
            }
        }
        tv.text = if (on) "✓" else ""
        tv.setTextColor(Color.WHITE)
    }

    private fun buildNeoChoiceRow(label: String, selected: Boolean): Pair<LinearLayout, TextView> {
        val badge = TextView(this).apply {
            gravity = Gravity.CENTER
            textSize = 12f
            typeface = nunitoBold()
            layoutParams = LinearLayout.LayoutParams(dp(22), dp(22))
        }
        setNeoBadge(badge, selected)
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            isClickable = true
            isFocusable = true
            background = rippleBackground()
            setPadding(mm(0.5f), mm(0.8f), mm(0.2f), mm(0.8f))
        }
        row.addView(TextView(this).apply {
            text = label
            setTextColor(Color.parseColor("#2B2F36"))
            textSize = 14f
            typeface = nunitoRegular()
            maxLines = 2
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        })
        row.addView(badge)
        return row to badge
    }

    /** Daftar pilihan tunggal bergaya launcher: label Nunito + lingkaran cek terracotta. */
    private fun neoSingleChoiceList(items: List<String>, selectedIndex: Int, onPick: (Int) -> Unit): View {
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(0, mm(0.8f), 0, 0) }
        items.forEachIndexed { i, label ->
            val (row, _) = buildNeoChoiceRow(label, i == selectedIndex)
            row.setOnClickListener { Haptics.tap(this); onPick(i) }
            col.addView(row)
        }
        return col
    }

    /** Daftar centang multi-pilihan (scroll, maks ±9 baris) — circle check terracotta/teroutline. */
    private fun neoMultiChoiceList(items: List<String>, checked: BooleanArray, onToggle: (Int, Boolean) -> Unit): View {
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(0, mm(0.8f), 0, 0) }
        items.forEachIndexed { i, label ->
            val (row, badge) = buildNeoChoiceRow(label, checked[i])
            row.setOnClickListener {
                Haptics.tap(this)
                checked[i] = !checked[i]
                setNeoBadge(badge, checked[i])
                onToggle(i, checked[i])
            }
            col.addView(row)
        }
        return ScrollView(this).apply {
            isVerticalScrollBarEnabled = false
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, minOf(items.size, 9) * dp(46))
            addView(col)
        }
    }

    /**
     * Dialog neumorphic launcher: kartu timbul Gaussian + Nunito + tombol teks (periwinkle #8B94B4 untuk
     * Batal/netral, terracotta #B5765F untuk aksi utama; destruktif = merah bata #B3402F).
     * onPositive mengembalikan Boolean: true = tutup dialog; false = tetap terbuka (validasi form).
     * positiveText/negativeText/neutralText null = tombol tidak ditampilkan.
     */
    private fun showNeoDialog(
        title: String?,
        message: String? = null,
        view: View? = null,
        positiveText: String? = null,
        destructive: Boolean = false,
        onPositive: (() -> Boolean)? = null,
        negativeText: String? = "Batal",
        onNegative: (() -> Unit)? = null,
        neutralText: String? = null,
        onNeutral: (() -> Unit)? = null,
        onDismiss: (() -> Unit)? = null,
    ): android.app.Dialog {
        val card = neoCard()
        val dialog = android.app.Dialog(this, android.R.style.Theme_Translucent_NoTitleBar)
        if (!title.isNullOrBlank()) {
            card.addView(TextView(this).apply {
                text = title
                setTextColor(Color.parseColor("#2B2F36"))
                textSize = 17f
                typeface = nunitoBold()
            })
        }
        if (!message.isNullOrBlank()) {
            if (message.length > 400) {
                val longMsg = neoLongMessage(message)
                (longMsg.layoutParams as? LinearLayout.LayoutParams)?.topMargin = mm(0.9f)
                card.addView(longMsg)
            } else {
                card.addView(TextView(this).apply {
                    text = message
                    setTextColor(Color.parseColor("#6F747E"))
                    textSize = 13.5f
                    typeface = nunitoRegular()
                    setLineSpacing(0f, 1.18f)
                    if (!title.isNullOrBlank()) setPadding(0, mm(0.9f), 0, 0)
                })
            }
        }
        if (view != null) {
            if (view.layoutParams is LinearLayout.LayoutParams) {
                card.addView(view)
            } else {
                card.addView(view, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
            }
            val lp = view.layoutParams as? LinearLayout.LayoutParams
            if (lp != null) lp.topMargin = mm(1.2f)
        }
        val hasButtons = !positiveText.isNullOrBlank() || !negativeText.isNullOrBlank() || !neutralText.isNullOrBlank()
        if (hasButtons) {
            card.addView(LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(0, mm(1.5f), 0, 0)
                if (!neutralText.isNullOrBlank()) {
                    addView(dialogButton(neutralText!!, "#8B94B4", bold = false) {
                        onNeutral?.invoke()
                        dialog.dismiss()
                    })
                }
                addView(View(this@MainActivity).apply {
                    layoutParams = LinearLayout.LayoutParams(0, 1, 1f)
                })
                if (!negativeText.isNullOrBlank()) {
                    addView(dialogButton(negativeText!!, "#8B94B4") {
                        onNegative?.invoke()
                        dialog.dismiss()
                    })
                }
                if (!positiveText.isNullOrBlank()) {
                    addView(dialogButton(positiveText!!, if (destructive) "#B3402F" else "#B5765F") {
                        val close = onPositive?.invoke() ?: true
                        if (close) dialog.dismiss()
                    })
                }
            })
        }
        try {
            dialog.setContentView(card)
            dialog.window?.apply {
                setBackgroundDrawable(android.graphics.drawable.ColorDrawable(Color.TRANSPARENT))
                setFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND, WindowManager.LayoutParams.FLAG_DIM_BEHIND)
                setDimAmount(0.45f)
                setGravity(Gravity.CENTER)
                setLayout(
                    resources.displayMetrics.widthPixels - 2 * mm(3.5f),
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                )
            }
            dialog.setOnDismissListener { onDismiss?.invoke() }
            dialog.setCancelable(true)
            dialog.show()
        } catch (_: Exception) {
        }
        return dialog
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
        dim.setOnClickListener { Haptics.tap(this);  hideAppPopup() }
        root.addView(dim)
        // kartu raised Gaussian (resep ikon) — latar popup aksi aplikasi
        val card = neoCard().apply {
            background = raisedHaloOrFallback(14f, false, 5f, R.drawable.jw_card)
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
                    beginIconPickFor(app.pkg, app.label)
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
                        typeface = nunitoBold()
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
                        setOnClickListener { Haptics.tap(this); 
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
        addPopupRow(card, R.drawable.ic_action_edit, "Edit") { hideAppPopup(); startEditApp(app) }
        addPopupRow(card, R.drawable.ic_action_hide, "Sembunyikan") { hideAppPopup(); hideApp(app.pkg) }
        addPopupRow(card, R.drawable.ic_action_info, "Info") { hideAppPopup(); openAppInfo(app.pkg) }
        addPopupRow(card, R.drawable.ic_action_delete, "Hapus") { hideAppPopup(); requestUninstall(app) }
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

    private fun addPopupRow(card: LinearLayout, iconRes: Int, label: String, onClick: () -> Unit) {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            isClickable = true
            isFocusable = true
            background = rippleBackground()
            setPadding(mm(0.6f), mm(0.75f), mm(0.6f), mm(0.75f))
            contentDescription = label
            setOnClickListener { Haptics.tap(this);  onClick() }
        }
        // tombol lingkaran periwinkle CEKUNG (inner shadow TL gelap / RB terang) dengan glif #EBECF0 — ala ikon GTclock
        row.addView(ImageView(this).apply {
            setImageResource(iconRes)
            layoutParams = LinearLayout.LayoutParams(mm(6.6f), mm(6.6f)).apply {
                marginEnd = mm(1.9f)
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
            if (bold) typeface = nunitoBold()
            isClickable = true
            isFocusable = true
            background = rippleBackground()
            setPadding(mm(1.7f), mm(1.1f), mm(1.7f), mm(1.1f))
            contentDescription = label
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            setOnClickListener { Haptics.tap(this);  onClick() }
        }

    /** Dialog Edit gabungan (baris pertama popup aksi aplikasi): ganti icon + ubah nama — bukan dialog material bawaan. */
    private fun startEditApp(app: DrawerApp) {
        val dialog = android.app.Dialog(this, android.R.style.Theme_Translucent_NoTitleBar)

        val input = EditText(this).apply {
            setText(app.label)
            setSelection(text.length)
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_CAP_WORDS
            maxLines = 1
            setTextColor(Color.parseColor("#2B2F36"))
            textSize = 16f
            typeface = nunitoRegular()
            // field cekung: fill gelap-lembut rounded, tanpa garis bawah material
            background = neoFieldBackground()
            setPadding(mm(1.7f), mm(1.2f), mm(1.7f), mm(1.2f))
            imeOptions = EditorInfo.IME_ACTION_DONE
        }

        val doSave: () -> Unit = {
            val t = input.text?.toString()?.trim().orEmpty()
            setCustomLabel(app.pkg, t.ifBlank { null })
            rebuildDrawer()
            Toast.makeText(
                this,
                if (t.isBlank()) "Nama dikembalikan ke bawaan" else "Tersimpan",
                Toast.LENGTH_SHORT,
            ).show()
            dialog.dismiss()
        }
        input.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE) { doSave(); true } else false
        }

        val card = neoCard()
        card.addView(TextView(this).apply {
            text = "Edit aplikasi"
            setTextColor(Color.parseColor("#2B2F36"))
            textSize = 17f
            typeface = nunitoBold()
        })
        // pratinjau ikon saat ini (ikon kustom bila ada, kalau tidak bawaan)
        card.addView(ImageView(this).apply {
            setImageDrawable(iconFor(app))
            contentDescription = "Ikon ${app.label}"
            scaleType = ImageView.ScaleType.FIT_CENTER
            layoutParams = LinearLayout.LayoutParams(mm(12.6f), mm(12.6f)).apply {
                gravity = Gravity.CENTER_HORIZONTAL
                topMargin = mm(1.6f)
            }
        })
        // aksi icon: ganti lewat galeri / kembalikan bawaan bila sedang kustom
        card.addView(LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(0, mm(0.8f), 0, 0)
            addView(dialogButton("Ganti icon", "#B5765F") {
                dialog.dismiss()
                beginIconPickFor(app.pkg, app.label)
            })
            if (customIconFile(app.pkg).exists()) {
                addView(View(this@MainActivity).apply {
                    layoutParams = LinearLayout.LayoutParams(mm(1.2f), 1)
                })
                addView(dialogButton("Kembalikan icon bawaan", "#8B94B4", bold = false) {
                    try { customIconFile(app.pkg).delete() } catch (_: Exception) { }
                    rebuildDrawer()
                    Toast.makeText(this@MainActivity, "Ikon dikembalikan ke bawaan", Toast.LENGTH_SHORT).show()
                    dialog.dismiss()
                })
            }
        })
        // pemisah
        card.addView(View(this).apply {
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 1).apply {
                topMargin = mm(1.6f); bottomMargin = mm(1.2f)
            }
            setBackgroundColor(Color.parseColor("#E2E3EA"))
        })
        card.addView(TextView(this).apply {
            text = "Nama aplikasi"
            setTextColor(Color.parseColor("#A3A8B2"))
            textSize = 10.5f
        })
        card.addView(input, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = mm(0.5f)
        })
        // baris tombol aksi (rona periwinkle + aksen terracotta launcher)
        card.addView(LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, mm(0.9f), 0, 0)
            if (customLabel(app.pkg) != null) {
                addView(dialogButton("Kembalikan nama bawaan", "#8B94B4", bold = false) {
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
            addView(dialogButton("Simpan", "#B5765F") { doSave() })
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
            typeface = nunitoRegular()
            // field cekung: fill gelap-lembut rounded, tanpa garis bawah material
            background = neoFieldBackground()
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

        val card = neoCard()
        card.addView(TextView(this).apply {
            text = "Ubah nama aplikasi"
            setTextColor(Color.parseColor("#2B2F36"))
            textSize = 17f
            typeface = nunitoBold()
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
        val uri = Uri.parse("package:${app.pkg}")
        val attempts = listOf(Intent.ACTION_UNINSTALL_PACKAGE, Intent.ACTION_DELETE)
        for (action in attempts) {
            try {
                @Suppress("DEPRECATION")
                startActivity(Intent(action, uri))
                return
            } catch (e: Exception) {
                android.util.Log.w("MainActivity", "uninstall $action gagal utk ${app.pkg}", e)
            }
        }
        // Tidak ada paket uninstaller yang merespons intent di perangkat ini →
        // arahkan ke halaman info aplikasi (di sana ada tombol Uninstall/Nonaktifkan).
        Toast.makeText(this, "Gunakan tombol Uninstall / Nonaktifkan di info aplikasi", Toast.LENGTH_LONG).show()
        openAppInfo(app.pkg)
    }

    /** Arahkan ke halaman GTcon untuk memilih ikon aplikasi (dipicu hold ikon / tombol Ganti icon). */
    private fun beginIconPickFor(pkg: String, label: String) {
        pendingIconChangePkg = pkg
        pendingIconChangeLabel = label
        try { findViewById<EditText>(R.id.iconsSearch)?.text?.clear() } catch (_: Exception) {}
        updateIconsPickHint()
        openIconsApp()
    }

    /** Tampilkan/sembunyikan petunjuk "Pilih ikon untuk …" di halaman GTcon (mode pilih). */
    private fun updateIconsPickHint() {
        val hint = try { findViewById<TextView>(R.id.iconsPickHint) } catch (_: Exception) { null } ?: return
        val pkg = pendingIconChangePkg
        if (pkg == null) {
            hint.visibility = View.GONE
            return
        }
        hint.text = "Pilih ikon untuk ${pendingIconChangeLabel ?: pkg}"
        hint.visibility = View.VISIBLE
        hint.setOnClickListener { Haptics.tap(this)
            cancelIconPick()
        }
    }

    /** Batalkan mode pilih ikon: kembali dari halaman GTcon. */
    private fun cancelIconPick() {
        pendingIconChangePkg = null
        pendingIconChangeLabel = null
        updateIconsPickHint()
        if (iconsOpen) closeIconsApp()
    }

    /** Ketuk ikon di halaman GTcon saat mode pilih aktif: terapkan ke aplikasi tujuan. */
    private fun onIconsIconTapped(entry: IconsCatalog.Entry) {
        val pkg = pendingIconChangePkg ?: return
        if (applyIkongtIcon(entry, pkg)) {
            rebuildDrawer()
            Toast.makeText(this, "Ikon diganti: ${entry.label}", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(this, "Gagal menyimpan ikon", Toast.LENGTH_SHORT).show()
        }
        // closeIconsApp() membersihkan state mode pilih + menyembunyikan petunjuk
        updateIconsPickHint()
        closeIconsApp()
    }

    /** Render ikon GTcon (artwork) ke PNG dan simpan sebagai ikon kustom aplikasi (ditampilkan di tile SoftTileView). */
    private fun applyIkongtIcon(entry: IconsCatalog.Entry, pkg: String): Boolean {
        return try {
            val size = 432
            val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            val d = resources.getDrawable(entry.res, theme) ?: return false
            d.setBounds(0, 0, size, size)
            d.draw(Canvas(bmp))
            java.io.FileOutputStream(customIconFile(pkg)).use { f ->
                bmp.compress(Bitmap.CompressFormat.PNG, 100, f)
            }
            true
        } catch (_: Exception) {
            false
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray,
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQ_POST_NOTIFICATIONS) return
        if (requestCode == REQ_READ_CALENDAR) {
            if (grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED) {
                if (calOpen) { buildCalGrid(); refreshCalUpcoming() }
            } else {
                Toast.makeText(this, "Izin kalender tidak diberikan — agenda & titik acara tidak tampil", Toast.LENGTH_LONG).show()
                if (calOpen) { calHasCalendarPermission = false; refreshCalAgenda(); refreshCalUpcoming() }
            }
            return
        }
        if (requestCode == REQ_WRITE_CALENDAR) {
            if (grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED) {
                if (pendingCalAddEvent) {
                    pendingCalAddEvent = false
                    if (calOpen) showCalAddEventDialog()
                }
                if (pendingCalTeach) {
                    pendingCalTeach = false
                    if (calOpen) showCalTeachDialog()
                }
                if (calOpen) { buildCalGrid(); refreshCalUpcoming() }
            } else {
                pendingCalAddEvent = false
                pendingCalTeach = false
                Toast.makeText(this, "Izin menulis kalender tidak diberikan — acara tidak bisa ditambahkan", Toast.LENGTH_LONG).show()
            }
            return
        }
        if (requestCode == REQ_T9_MIC) {
            refreshKeyboardTabStatus()
            return
        }
        if (requestCode != REQ_RECORD_AUDIO) return
        val granted = grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED
        if (granted && pendingVoicePermission) {
            pendingVoicePermission = false
            beginVoiceSession()
            return
        }
        if (granted && pendingVoiceMatchTraining) {
            pendingVoiceMatchTraining = false
            openVoiceMatchTraining()
            return
        }
        if (pendingVoicePermission || pendingVoiceMatchTraining) {
            pendingVoicePermission = false
            pendingVoiceMatchTraining = false
            Toast.makeText(this, "Izin mikrofon diperlukan", Toast.LENGTH_LONG).show()
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQ_DEFAULT_HOME) {
            // pengguna kembali dari pemilihan role HOME (atau halaman pengaturan)
            refreshPermissionsSection()
            return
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
                    "LauncherGT butuh akses admin untuk mengunci layar (double tap). Kebijakan yang diminta hanya: kunci layar. Tidak ada data yang dihapus.",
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
        key: String,
        onClick: () -> Unit,
    ): View {
        val cell = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            clipChildren = false
            clipToPadding = false
            tag = label.lowercase(Locale.getDefault())
            // wrap_content agar sel membungkus ikon; jarak kolom diatur spacer (flush dua tepi)
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            )
            contentDescription = "Buka $label"
        }
        searchSuggestions.add(SearchSuggestion(key, label, label.lowercase(Locale.getDefault()), null, iconRes) { onClick() })
        /* SoftTileView: bounds 47.25dp + ruang bayangan internal (artwork 0.75cm); glyph ikon aplikasi 75% */
        cell.addView(SoftTileView(this, iconRes = iconRes).apply { glyphScale = 0.75f })
        attachIconReorder(cell, "super", key, onClick, null)
        return cell
    }

    // Geser horizontal di modul GTclock (ala pratinjau): diamati di dispatchTouchEvent —
    // SEBELUM anak mana pun memproses — sehingga geseran yang mulai di atas tombol/chip/wajah
    // jam tetap dikenali. Observe-only: tap & gestur vertikal/picker tidak terganggu.
    private var jamSwipeDownX = 0f
    private var jamSwipeDownY = 0f

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        try {
            when (ev.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    homeSwipeDownX = ev.rawX
                    homeSwipeDownY = ev.rawY
                    homeSwipeFromBottomEdge = ev.rawY >= resources.displayMetrics.heightPixels - dp(30).toFloat()
                    suppressHomeGestureAction = false
                }
                MotionEvent.ACTION_UP -> {
                    if (homeSwipeFromBottomEdge) {
                        val dy = homeSwipeDownY - ev.rawY
                        val dx = kotlin.math.abs(ev.rawX - homeSwipeDownX)
                        if (dy > dp(40).toFloat() && dx < dy * 0.75f) {
                            goHomeFromAnywhere()
                            suppressHomeGestureAction = true // gesekan yang sama jangan membuka Super App lagi
                        }
                    }
                    homeSwipeFromBottomEdge = false
                }
                MotionEvent.ACTION_CANCEL -> {
                    homeSwipeFromBottomEdge = false
                    suppressHomeGestureAction = false
                }
            }
            if (settingsOpen && !homeSwipeFromBottomEdge) {
                when (ev.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        settingsSwipeDownX = ev.rawX
                        settingsSwipeDownY = ev.rawY
                        settingsSwipeBlocked = settingsSliderUnder(ev.rawX, ev.rawY)
                    }
                    MotionEvent.ACTION_UP -> {
                        if (!settingsSwipeBlocked) {
                            val dx = ev.rawX - settingsSwipeDownX
                            val dy = ev.rawY - settingsSwipeDownY
                            if (kotlin.math.abs(dx) > dp(48) &&
                                kotlin.math.abs(dx) > kotlin.math.abs(dy) * 1.6f
                            ) {
                                val order = listOf("launcher", "keyboard", "edge", "island")
                                val cur = order.indexOf(settingsTabNow).coerceAtLeast(0)
                                val next = if (dx < 0f) cur + 1 else cur - 1
                                if (next in order.indices) {
                                    Haptics.tap(this)
                                    selectSettingsTab(order[next])
                                }
                            }
                        }
                    }
                }
            }
            if (jamOpen) {
                when (ev.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        jamSwipeDownX = ev.rawX
                        jamSwipeDownY = ev.rawY
                    }
                    MotionEvent.ACTION_UP -> {
                        val dx = ev.rawX - jamSwipeDownX
                        val dy = ev.rawY - jamSwipeDownY
                        val delta = kotlin.math.max(
                            resources.displayMetrics.widthPixels * 0.10f,
                            dp(26).toFloat(),
                        )
                        if (kotlin.math.abs(dx) > delta &&
                            kotlin.math.abs(dx) > kotlin.math.abs(dy) * 1.4f
                        ) {
                            if (dx < 0f) {
                                if (activeJamTool < 3) setActiveJamTool(activeJamTool + 1)
                            } else {
                                if (activeJamTool > 0) setActiveJamTool(activeJamTool - 1)
                            }
                        }
                    }
                }
            }
        } catch (_: Exception) {
            // jangan pernah mengganggu aliran sentuh demi deteksi geser
        }
        return super.dispatchTouchEvent(ev)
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
                    if (suppressHomeGestureAction) {
                        // gesekan tepi bawah ini sudah "kembali ke homescreen" —
                        // jangan diteruskan ke openSuperApp()/double-tap di bawah ini
                        suppressHomeGestureAction = false
                        velocityTracker?.recycle()
                        velocityTracker = null
                        true
                    } else {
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
                        val upSwipe = dy < -threshold || vy < -700f
                        val downSwipe = dy > threshold || vy > 700f
                        when {
                            jamOpen -> if (downSwipe) closeJam() else if (upSwipe) goHomeFromAnywhere()
                            iconsOpen -> if (downSwipe) closeIconsApp() else if (upSwipe) goHomeFromAnywhere()
                            calOpen -> if (downSwipe) closeCal() else if (upSwipe) goHomeFromAnywhere()
                            settingsOpen -> if (downSwipe) closeSettings() else if (upSwipe) goHomeFromAnywhere()
                            !superAppOpen -> if (upSwipe) openSuperApp() // di homescreen: buka Super App
                            else -> if (downSwipe || upSwipe) goHomeFromAnywhere() // di Super App: kembali ke homescreen
                        }
                    }
                    velocityTracker?.recycle()
                    velocityTracker = null
                    true
                    }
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
        hideSearchKeyboard()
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

    /** Dialog pemilih paket ikon (format appfilter). */
    private fun showIconPackDialog() {
        val packs = try { IconPack.installedPacks(packageManager) } catch (_: Exception) { emptyList() }
        val current = iconPackPkg()
        val labels = mutableListOf("Bawaan (ikon aplikasi)", "GTcon (bawaan)")
        val values = mutableListOf<String?>(null, packageName)
        for (pack in packs) {
            if (pack.pkg == packageName) continue
            labels += pack.label
            values += pack.pkg
        }
        val checked = values.indexOfFirst { it == current }.takeIf { it >= 0 } ?: 0
        val holder = arrayOfNulls<android.app.Dialog>(1)
        holder[0] = showNeoDialog(
            title = "Paket ikon",
            view = neoSingleChoiceList(labels, checked) { which ->
                setIconPackPkg(values[which])
                updateIconPackDisplay()
                rebuildDrawer()
                holder[0]?.dismiss()
                Toast.makeText(this, if (values[which] == null) "Ikon bawaan dipakai" else "Paket ikon diterapkan: ${labels[which]}", Toast.LENGTH_SHORT).show()
            },
            negativeText = "Tutup",
        )
    }

    /** Tombol Apply di bar bawah halaman GTcon: terapkan GTcon (paket ikon bawaan) ke aplikasi di app drawer. */
    private fun applyIkongtPack() {
        setIconPackPkg(packageName)
        updateIconPackDisplay()
        rebuildDrawer()
        Toast.makeText(this, "Paket ikon diterapkan: GTcon", Toast.LENGTH_SHORT).show()
    }

    /** Tangani intent APPLY_ICON_PACK dari aplikasi paket ikon (mis. GTcon). */
    private fun handleApplyIconPackIntent(intent: Intent?) {
        if (intent?.action != "com.gt30pro.launcher.APPLY_ICON_PACK") return
        val pack = intent.getStringExtra("pack") ?: return
        val info = try { IconPack.packInfo(packageManager, pack) } catch (_: Exception) { null }
        if (info == null) {
            Toast.makeText(this, "Paket ikon tidak ditemukan: $pack", Toast.LENGTH_LONG).show()
            return
        }
        setIconPackPkg(info.pkg)
        updateIconPackDisplay()
        rebuildDrawer()
        Toast.makeText(this, "Paket ikon diterapkan: ${info.label}", Toast.LENGTH_LONG).show()
    }

    /** Gear di halaman Super App: buka Pengaturan Launcher (tab opsional). */
    private fun openSettings(tab: String = "launcher") {
        if (settingsOpen) { selectSettingsTab(tab); return }
        settingsOpen = true
        syncPagerGestureEnabled()
        refreshPermissionsSection()
        updateGridDisplay()
        val lockToggle = findViewById<ToggleView>(R.id.lockToggle)
        lockToggle.setSwitchState(doubleTapLockEnabled(), animate = false)
        val voiceToggle = findViewById<ToggleView>(R.id.voiceOutputToggle)
        voiceToggle.setSwitchState(voiceOutputEnabled(), animate = false)
        val eyeToggle = findViewById<ToggleView>(R.id.eyeOverlayToggle)
        eyeToggle.setSwitchState(eyeOverlayEnabled(), animate = false)
        smartEdge?.refresh()
        refreshVoiceMatchSection()
        selectSettingsTab(tab)
        if (tab == "keyboard") refreshKeyboardTabStatus()
        if (tab == "edge") refreshEdgeGestureLabels()
        if (tab == "island") refreshIslandTab()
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
        syncPagerGestureEnabled()
        islandController?.setPreview(false)
        dismissVoiceMatchTraining()
        val settingsScreen = findViewById<View>(R.id.settingsScreen)
        settingsScreen.animate()
            .translationY(settingsScreen.height.toFloat())
            .alpha(0.9f)
            .setDuration(240)
            .setInterpolator(AccelerateInterpolator(1.3f))
            .withEndAction { settingsScreen.visibility = View.GONE }
            .start()
    }

    /** Trampoline T9KeyboardActivity / voice: pastikan Pengaturan terbuka di tab yang diminta. */
    private fun handleOpenSettingsTabExtra(intent: Intent): Boolean {
        val tab = intent.getStringExtra(EXTRA_OPEN_SETTINGS_TAB) ?: return false
        if (tab !in setOf("launcher", "keyboard", "edge", "island")) return false
        openSettings(tab)
        return true
    }

    /**
     * True bila titik (x, y) berada di atas slider mana pun di layar Pengaturan
     * (gesekan di atas slider tidak boleh dianggap swipe pindah tab).
     * Dipanggil dari dispatchTouchEvent saat settingsOpen.
     */
    private fun settingsSliderUnder(x: Float, y: Float): Boolean {
        fun viewContainsPoint(v: View, px: Float, py: Float): Boolean {
            if (!v.isShown) return false
            val loc = IntArray(2)
            v.getLocationOnScreen(loc)
            return px >= loc[0] && px <= loc[0] + v.width && py >= loc[1] && py <= loc[1] + v.height
        }
        fun scan(v: View): Boolean {
            if ((v is NeumorphicSeekView || v is android.widget.SeekBar) && viewContainsPoint(v, x, y)) return true
            if (v is ViewGroup) {
                for (i in 0 until v.childCount) if (scan(v.getChildAt(i))) return true
            }
            return false
        }
        val screen = findViewById<View>(R.id.settingsScreen) ?: return false
        return scan(screen)
    }

    // ---------------- Tab setelan (Launcher / GTboard / GTedge) ----------------

    private fun selectSettingsTab(tab: String) {
        settingsTabNow = tab
        val launcherPanel = findViewById<View>(R.id.settingsPanelLauncher)
        val keyboardPanel = findViewById<View>(R.id.settingsPanelKeyboard)
        val edgePanel = findViewById<View>(R.id.settingsPanelEdge)
        val islandPanel = findViewById<View>(R.id.settingsPanelIsland)
        launcherPanel.visibility = if (tab == "launcher") View.VISIBLE else View.GONE
        keyboardPanel.visibility = if (tab == "keyboard") View.VISIBLE else View.GONE
        edgePanel.visibility = if (tab == "edge") View.VISIBLE else View.GONE
        islandPanel.visibility = if (tab == "island") View.VISIBLE else View.GONE
        val active = 0xFFB5765F.toInt()
        val idleText = 0xFF8B909E.toInt()
        val idleBar = 0x00B5765F
        val bars = listOf("launcher" to R.id.settingsTabBarLauncher, "keyboard" to R.id.settingsTabBarKeyboard, "edge" to R.id.settingsTabBarEdge, "island" to R.id.settingsTabBarIsland)
        for ((key, id) in bars) findViewById<View>(id).setBackgroundColor(if (key == tab) active else idleBar)
        val texts = listOf("launcher" to R.id.settingsTabBtnLauncher, "keyboard" to R.id.settingsTabBtnKeyboard, "edge" to R.id.settingsTabBtnEdge, "island" to R.id.settingsTabBtnIsland)
        for ((key, id) in texts) {
            val cell = findViewById<View>(id) as? android.widget.LinearLayout ?: continue
            val tv = cell.getChildAt(0) as? android.widget.TextView ?: continue
            tv.setTextColor(if (key == tab) active else idleText)
        }
        // segarkan status tab yang baru terlihat
        if (tab == "keyboard") refreshKeyboardTabStatus()
        if (tab == "edge") refreshEdgeGestureLabels()
        if (tab == "island") refreshIslandTab()
        islandController?.setPreview(tab == "island")
    }


    // ---- tab GTboard ----

    private fun t9Prefs() = getSharedPreferences("t9_prefs", android.content.Context.MODE_PRIVATE)

    private fun wireKeyboardTab() {
        findViewById<View>(R.id.t9MicAction)?.setOnClickListener { Haptics.tap(this); 
            try {
                requestPermissions(arrayOf(android.Manifest.permission.RECORD_AUDIO), REQ_T9_MIC)
            } catch (_: Exception) {
            }
        }
        findViewById<View>(R.id.t9EnableButton)?.setOnClickListener { Haptics.tap(this);  openT9KeyboardSettings() }
        findViewById<View>(R.id.t9DefaultButton)?.setOnClickListener { Haptics.tap(this);  openT9KeyboardDefault() }

        fun bindToggle(id: Int, key: String, default: Boolean, onEnable: (() -> Unit)? = null) {
            val t = findViewById<ToggleView>(id) ?: return
            t.compact = true
            t.setOnSwitchListener { on ->
                t9Prefs().edit().putBoolean(key, on).apply()
                if (on) onEnable?.invoke()
            }
            t.setSwitchState(t9Prefs().getBoolean(key, default), animate = false)
        }
        bindToggle(R.id.t9VoiceToggle, "voice_button", true)
        bindToggle(R.id.t9SuggestToggle, "suggestions", true)
        bindToggle(R.id.t9AutoCapsToggle, "auto_caps", true)
        bindToggle(R.id.t9VoiceAutoToggle, "voice_auto_commit", true)
        bindToggle(R.id.t9HapticToggle, "haptic", true) { testT9Haptic() }
        bindToggle(R.id.t9ClickToggle, "key_click", false)
        bindToggle(R.id.t9FlipToggle, "flip_layout", false)

        findViewById<View>(R.id.t9LayoutT9)?.setOnClickListener { Haptics.tap(this); setT9LayoutMode(0) }
        findViewById<View>(R.id.t9LayoutQwerty)?.setOnClickListener { Haptics.tap(this); setT9LayoutMode(1) }
        findViewById<View>(R.id.t9OneHandOff)?.setOnClickListener { Haptics.tap(this);  setT9OneHand(0) }
        findViewById<View>(R.id.t9OneHandLeft)?.setOnClickListener { Haptics.tap(this);  setT9OneHand(1) }
        findViewById<View>(R.id.t9OneHandRight)?.setOnClickListener { Haptics.tap(this);  setT9OneHand(2) }
        updateT9OneHandChips()
        updateT9LayoutChips()

        findViewById<View>(R.id.t9AutoSec1)?.setOnClickListener { Haptics.tap(this);  setT9AutoCommitSec(1) }
        findViewById<View>(R.id.t9AutoSec2)?.setOnClickListener { Haptics.tap(this);  setT9AutoCommitSec(2) }
        findViewById<View>(R.id.t9AutoSec5)?.setOnClickListener { Haptics.tap(this);  setT9AutoCommitSec(5) }
        updateT9AutoSecChips()

        val swipeSeek = findViewById<android.widget.SeekBar>(R.id.t9SwipeSeek)
        val swipeValue = findViewById<android.widget.TextView>(R.id.t9SwipeValue)
        if (swipeSeek != null && swipeValue != null) {
            val swipeDp = t9Prefs().getInt("swipe_slop_dp", 18).coerceIn(12, 30)
            swipeSeek.progress = swipeDp - 12
            swipeValue.text = "$swipeDp dp"
            swipeSeek.setOnSeekBarChangeListener(object : android.widget.SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: android.widget.SeekBar, progress: Int, fromUser: Boolean) {
                    val value = 12 + progress
                    swipeValue.text = "$value dp"
                    if (fromUser) t9Prefs().edit().putInt("swipe_slop_dp", value).apply()
                }
                override fun onStartTrackingTouch(seekBar: android.widget.SeekBar) {}
                override fun onStopTrackingTouch(seekBar: android.widget.SeekBar) {}
            })
        }

        val doubleTapSeek = findViewById<android.widget.SeekBar>(R.id.t9DoubleTapSeek)
        val doubleTapValue = findViewById<android.widget.TextView>(R.id.t9DoubleTapValue)
        if (doubleTapSeek != null && doubleTapValue != null) {
            val doubleTapMs = t9Prefs().getInt("double_tap_ms", 320).coerceIn(180, 500)
            doubleTapSeek.progress = doubleTapMs - 180
            doubleTapValue.text = "$doubleTapMs ms"
            doubleTapSeek.setOnSeekBarChangeListener(object : android.widget.SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: android.widget.SeekBar, progress: Int, fromUser: Boolean) {
                    val value = 180 + progress
                    doubleTapValue.text = "$value ms"
                    if (fromUser) t9Prefs().edit().putInt("double_tap_ms", value).apply()
                }
                override fun onStartTrackingTouch(seekBar: android.widget.SeekBar) {}
                override fun onStopTrackingTouch(seekBar: android.widget.SeekBar) {}
            })
        }

        try {
            val info = packageManager.getPackageInfo(packageName, 0)
            findViewById<android.widget.TextView>(R.id.t9CreditText)?.text =
                "LauncherGT v${info.versionName} (VC${info.longVersionCode}) — GTboard"
        } catch (_: Exception) {
        }
        refreshKeyboardTabStatus()
    }

    private fun imeKeyboardState(): Int {
        val imm = getSystemService(android.content.Context.INPUT_METHOD_SERVICE) as? android.view.inputmethod.InputMethodManager ?: return 0
        val enabled = try {
            imm.enabledInputMethodList.any { it.packageName == packageName }
        } catch (_: Exception) { false }
        val current = try {
            Settings.Secure.getString(contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD)
        } catch (_: Exception) { null }
        return when {
            current != null && current.contains(packageName) -> 2
            enabled -> 1
            else -> 0
        }
    }

    private fun refreshKeyboardTabStatus() {
        val statusText = findViewById<android.widget.TextView>(R.id.t9InfoStatus) ?: return
        val enableButton = findViewById<android.widget.TextView>(R.id.t9EnableButton)
        when (imeKeyboardState()) {
            2 -> {
                statusText.text = "Status: Aktif — dipakai sebagai keyboard perangkat"
                statusText.setTextColor(android.graphics.Color.parseColor("#FF4E8B5E"))
                enableButton?.text = "Kelola keyboard"
            }
            1 -> {
                statusText.text = "Status: Terpasang — belum dipilih sebagai keyboard default"
                statusText.setTextColor(android.graphics.Color.parseColor("#FF8B909E"))
                enableButton?.text = "Kelola keyboard"
            }
            else -> {
                statusText.text = "Status: Belum diaktifkan — ketuk Aktifkan lalu pilih GTboard"
                statusText.setTextColor(android.graphics.Color.parseColor("#FF8B909E"))
                enableButton?.text = "Aktifkan keyboard"
            }
        }
        // status mikrofon (voice typing)
        try {
            val micStatus = findViewById<android.widget.TextView>(R.id.t9MicStatus)
            val micAction = findViewById<android.widget.TextView>(R.id.t9MicAction)
            val granted = checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) == android.content.pm.PackageManager.PERMISSION_GRANTED
            micStatus?.text = if (granted) "Status: Diizinkan" else "Status: Belum diizinkan"
            micStatus?.setTextColor(android.graphics.Color.parseColor(if (granted) "#FF4E8B5E" else "#FF8B909E"))
            micAction?.text = if (granted) "✓" else "Izinkan"
        } catch (_: Exception) {
        }
    }

    /** Getar uji saat toggle haptic GTboard dihidupkan. */
    private fun testT9Haptic() {
        try {
            val vib = if (android.os.Build.VERSION.SDK_INT >= 31) {
                (getSystemService(android.content.Context.VIBRATOR_MANAGER_SERVICE) as? android.os.VibratorManager)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                getSystemService(android.content.Context.VIBRATOR_SERVICE) as? android.os.Vibrator
            }
            if (vib != null && vib.hasVibrator()) {
                if (android.os.Build.VERSION.SDK_INT >= 26) {
                    vib.vibrate(android.os.VibrationEffect.createOneShot(250L, 255))
                } else {
                    @Suppress("DEPRECATION")
                    vib.vibrate(250L)
                }
                return
            }
        } catch (_: Exception) {
        }
        try {
            window.decorView.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS)
        } catch (_: Exception) {
        }
    }

    private fun setT9OneHand(mode: Int) {
        t9Prefs().edit().putInt("one_hand", mode).apply()
        updateT9OneHandChips()
    }

    private fun setT9LayoutMode(mode: Int) {
        t9Prefs().edit().putInt("layout_mode", mode.coerceIn(0, 1)).apply()
        updateT9LayoutChips()
        Toast.makeText(this, if (mode == 1) "Tata letak QWERTY — berlaku saat keyboard dibuka ulang" else "Tata letak T9 — berlaku saat keyboard dibuka ulang", Toast.LENGTH_SHORT).show()
    }

    private fun updateT9LayoutChips() {
        val mode = t9Prefs().getInt("layout_mode", 0).coerceIn(0, 1)
        val t9 = findViewById<android.widget.TextView>(R.id.t9LayoutT9)
        val qwerty = findViewById<android.widget.TextView>(R.id.t9LayoutQwerty)
        t9?.setBackgroundResource(if (mode == 0) R.drawable.gta_chip_on else R.drawable.gta_chip_off)
        t9?.setTextColor(if (mode == 0) 0xFFFFFFFF.toInt() else 0xFF5B5B62.toInt())
        qwerty?.setBackgroundResource(if (mode == 1) R.drawable.gta_chip_on else R.drawable.gta_chip_off)
        qwerty?.setTextColor(if (mode == 1) 0xFFFFFFFF.toInt() else 0xFF5B5B62.toInt())
    }

    private fun updateT9OneHandChips() {
        val mode = t9Prefs().getInt("one_hand", 0)
        val chips = listOf(R.id.t9OneHandOff, R.id.t9OneHandLeft, R.id.t9OneHandRight).mapNotNull { findViewById<android.widget.TextView>(it) }
        chips.forEachIndexed { index, chip ->
            val sel = index == mode
            chip.setBackgroundResource(if (sel) R.drawable.gta_key_orange_bg else R.drawable.gta_chip_off)
            chip.setTextColor(if (sel) 0xFFFFFFFF.toInt() else 0xFF5B5B62.toInt())
        }
    }

    private fun setT9AutoCommitSec(sec: Int) {
        t9Prefs().edit().putInt("voice_auto_commit_sec", sec).apply()
        updateT9AutoSecChips()
    }

    private fun updateT9AutoSecChips() {
        val sec = t9Prefs().getInt("voice_auto_commit_sec", 1).coerceIn(1, 5)
        val chips = listOf(1 to R.id.t9AutoSec1, 2 to R.id.t9AutoSec2, 5 to R.id.t9AutoSec5)
        chips.forEach { (value, id) ->
            val chip = findViewById<android.widget.TextView>(id) ?: return@forEach
            val sel = value == sec
            chip.setBackgroundResource(if (sel) R.drawable.gta_chip_on else R.drawable.gta_chip_off)
            chip.setTextColor(if (sel) 0xFFFFFFFF.toInt() else 0xFF5B5B62.toInt())
        }
    }

    // ---- tab GTedge ----

    private val edgeGestureRows: List<Triple<String, Int, Int>> = listOf(
        Triple("tap", R.id.smartEdgeRowTap, R.id.smartEdgeActionTap),
        Triple("double_tap", R.id.smartEdgeRowDoubleTap, R.id.smartEdgeActionDoubleTap),
        Triple("hold", R.id.smartEdgeRowHold, R.id.smartEdgeActionHold),
        Triple("swipe_left", R.id.smartEdgeRowSwipeLeft, R.id.smartEdgeActionSwipeLeft),
        Triple("swipe_right", R.id.smartEdgeRowSwipeRight, R.id.smartEdgeActionSwipeRight),
        Triple("swipe_up", R.id.smartEdgeRowSwipeUp, R.id.smartEdgeActionSwipeUp),
        Triple("swipe_down", R.id.smartEdgeRowSwipeDown, R.id.smartEdgeActionSwipeDown),
    )

    private fun wireEdgeTab() {
        val toggle = findViewById<ToggleView>(R.id.smartEdgeToggle) ?: return
        toggle.compact = true
        toggle.setSwitchState(gridPrefs.getBoolean(SmartEdgeController.PREF_ENABLED, true), animate = false)
        toggle.setOnSwitchListener { on ->
            gridPrefs.edit().putBoolean(SmartEdgeController.PREF_ENABLED, on).apply()
            SmartEdgeController.instance?.setEnabled(on)
            Toast.makeText(this, if (on) "GTedge aktif" else "GTedge dimatikan", Toast.LENGTH_SHORT).show()
        }
        findViewById<View>(R.id.edgePermissionAction)?.setOnClickListener { Haptics.tap(this); 
            try {
                startActivity(
                    Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")),
                )
            } catch (_: Exception) {
                Toast.makeText(this, "Tidak dapat membuka Setelan izin overlay", Toast.LENGTH_SHORT).show()
            }
        }
        edgeGestureRows.forEach { (key, rowId, _) ->
            findViewById<View>(rowId)?.setOnClickListener { Haptics.tap(this);  showEdgeGestureDialog(key) }
        }
        refreshEdgeGestureLabels()
        findViewById<View>(R.id.smartEdgeResetPosition)?.setOnClickListener { Haptics.tap(this); 
            val controller = SmartEdgeController.instance
            if (controller != null) {
                controller.resetPosition()
            } else {
                gridPrefs.edit().remove(SmartEdgeController.PREF_Y).apply()
            }
            Toast.makeText(this, "Handle dikembalikan ke tengah", Toast.LENGTH_SHORT).show()
        }
        findViewById<View>(R.id.smartEdgeResetGestures)?.setOnClickListener { Haptics.tap(this); 
            showNeoDialog(
                title = "Reset gesture?",
                message = "Semua aksi gesture GTedge dikembalikan ke bawaan.",
                positiveText = "Reset",
                destructive = true,
                onPositive = {
                    SmartEdgeController.resetGestures(gridPrefs)
                    refreshEdgeGestureLabels()
                    Toast.makeText(this, "Gesture dikembalikan ke bawaan", Toast.LENGTH_SHORT).show()
                    true
                },
            )
        }
    }

    private fun refreshEdgeGestureLabels() {
        edgeGestureRows.forEach { (key, _, valueId) ->
            findViewById<android.widget.TextView>(valueId)?.text =
                SmartEdgeController.ACTION_LABELS[SmartEdgeController.gestureAction(gridPrefs, key)] ?: "—"
        }
    }

    // ---- tab GTland ----

    private fun wireIslandTab() {
        val master = findViewById<ToggleView>(R.id.islandMasterToggle) ?: return
        master.compact = true
        master.setSwitchState(gridPrefs.getBoolean(IslandController.PREF_ENABLED, true), animate = false)
        master.setOnSwitchListener { on ->
            gridPrefs.edit().putBoolean(IslandController.PREF_ENABLED, on).apply()
            IslandController.instance?.setEnabled(on)
            refreshIslandTab()
            Toast.makeText(this, if (on) "GTland aktif" else "GTland dimatikan", Toast.LENGTH_SHORT).show()
        }
        findViewById<ToggleView>(R.id.islandContentToggle)?.let { toggle ->
            toggle.compact = true
            toggle.setSwitchState(gridPrefs.getBoolean(IslandController.PREF_SHOW_CONTENT, false), animate = false)
            toggle.setOnSwitchListener { on ->
                gridPrefs.edit().putBoolean(IslandController.PREF_SHOW_CONTENT, on).apply()
                Toast.makeText(
                    this,
                    if (on) "Isi teks notifikasi tampil di GTland" else "Isi teks disembunyikan — hanya nama aplikasi",
                    Toast.LENGTH_LONG,
                ).show()
            }
        }
        findViewById<View>(R.id.islandPermissionAction)?.setOnClickListener { Haptics.tap(this); 
            try {
                startActivity(
                    Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")),
                )
            } catch (_: Exception) {
                Toast.makeText(this, "Tidak dapat membuka Setelan izin overlay", Toast.LENGTH_SHORT).show()
            }
        }
        findViewById<View>(R.id.islandNotifAction)?.setOnClickListener { Haptics.tap(this); 
            try {
                startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
            } catch (_: Exception) {
                try {
                    startActivity(Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS"))
                } catch (_: Exception) {
                    Toast.makeText(this, "Tidak dapat membuka Setelan akses notifikasi", Toast.LENGTH_SHORT).show()
                }
            }
        }
        findViewById<View>(R.id.islandAllowlistRow)?.setOnClickListener { Haptics.tap(this);  showIslandAllowlistDialog() }

        // --- ukuran pil (lebar maks selebar layar; tinggi maks 5 cm) — diterapkan LANGSUNG ---
        val widthSeek = findViewById<NeumorphicSeekView>(R.id.islandWidthSeek)
        val widthValue = findViewById<android.widget.TextView>(R.id.islandWidthValue)
        val heightSeek = findViewById<NeumorphicSeekView>(R.id.islandHeightSeek)
        val heightValue = findViewById<android.widget.TextView>(R.id.islandHeightValue)
        fun cmOf(dpValue: Float): String = String.format(Locale("id", "ID"), "%.1f", dpValue * 2.54f / 160f)
        fun refreshSizeSliders() {
            val (w, h) = IslandController.sizeFromPrefs(this, gridPrefs)
            val wMax = (IslandController.screenWidthDp(this) - IslandController.MIN_WIDTH_DP).toInt().coerceAtLeast(1)
            if (widthSeek != null && widthValue != null) {
                widthSeek.max = wMax
                widthSeek.setProgressSilently((w - IslandController.MIN_WIDTH_DP).toInt().coerceIn(0, wMax))
                widthValue.text = "${w.toInt()} dp (≈${cmOf(w)} cm)"
            }
            if (heightSeek != null && heightValue != null) {
                heightSeek.max = (IslandController.MAX_HEIGHT_DP - IslandController.MIN_HEIGHT_DP).toInt()
                heightSeek.setProgressSilently((h - IslandController.MIN_HEIGHT_DP).toInt().coerceIn(0, heightSeek.max))
                heightValue.text = "${h.toInt()} dp (≈${cmOf(h)} cm)"
            }
        }
        widthSeek?.onProgressChanged = { p, fromUser ->
            val w = IslandController.MIN_WIDTH_DP + p
            widthValue?.text = "${w.toInt()} dp (≈${cmOf(w)} cm)"
            if (fromUser) {
                gridPrefs.edit().putFloat(IslandController.PREF_WIDTH_DP, w).apply()
                islandController?.setSize(w, IslandController.sizeFromPrefs(this@MainActivity, gridPrefs).second)
            }
        }
        heightSeek?.onProgressChanged = { p, fromUser ->
            val h = IslandController.MIN_HEIGHT_DP + p
            heightValue?.text = "${h.toInt()} dp (≈${cmOf(h)} cm)"
            if (fromUser) {
                gridPrefs.edit().putFloat(IslandController.PREF_HEIGHT_DP, h).apply()
                islandController?.setSize(IslandController.sizeFromPrefs(this@MainActivity, gridPrefs).first, h)
            }
        }
        findViewById<View>(R.id.islandSizeReset)?.setOnClickListener { Haptics.tap(this); 
            gridPrefs.edit()
                .remove(IslandController.PREF_WIDTH_DP)
                .remove(IslandController.PREF_HEIGHT_DP)
                .apply()
            val (w, h) = IslandController.sizeFromPrefs(this, gridPrefs)
            islandController?.setSize(w, h)
            refreshSizeSliders()
            Toast.makeText(this, "Ukuran GTland dikembalikan ke bawaan (172 × 38 dp)", Toast.LENGTH_SHORT).show()
        }
        refreshSizeSliders()

        // --- posisi pil (offset horizontal dari tengah; vertikal dari punch-hole) — diterapkan LANGSUNG ---
        val offsetXSeek = findViewById<NeumorphicSeekView>(R.id.islandOffsetXSeek)
        val offsetXValue = findViewById<android.widget.TextView>(R.id.islandOffsetXValue)
        val offsetYSeek = findViewById<NeumorphicSeekView>(R.id.islandOffsetYSeek)
        val offsetYValue = findViewById<android.widget.TextView>(R.id.islandOffsetYValue)
        fun offsetText(v: Float): String = (if (v > 0f) "+" else "") + v.toInt() + " dp"
        fun refreshPositionSliders() {
            val (ox, oy) = IslandController.offsetsFromPrefs(gridPrefs)
            if (offsetXSeek != null && offsetXValue != null) {
                offsetXSeek.min = IslandController.OFFSET_X_MIN_DP.toInt()
                offsetXSeek.max = IslandController.OFFSET_X_MAX_DP.toInt()
                offsetXSeek.setProgressSilently(ox.toInt())
                offsetXValue.text = offsetText(ox)
            }
            if (offsetYSeek != null && offsetYValue != null) {
                offsetYSeek.min = IslandController.OFFSET_Y_MIN_DP.toInt()
                offsetYSeek.max = IslandController.OFFSET_Y_MAX_DP.toInt()
                offsetYSeek.setProgressSilently(oy.toInt())
                offsetYValue.text = offsetText(oy)
            }
        }
        offsetXSeek?.onProgressChanged = { p, fromUser ->
            val x = p.toFloat()
            offsetXValue?.text = offsetText(x)
            if (fromUser) {
                val oy = IslandController.offsetsFromPrefs(gridPrefs).second
                islandController?.setPosition(x, oy)
                    ?: gridPrefs.edit().putFloat(IslandController.PREF_OFFSET_X_DP, x).apply()
            }
        }
        offsetYSeek?.onProgressChanged = { p, fromUser ->
            val y = p.toFloat()
            offsetYValue?.text = offsetText(y)
            if (fromUser) {
                val ox = IslandController.offsetsFromPrefs(gridPrefs).first
                islandController?.setPosition(ox, y)
                    ?: gridPrefs.edit().putFloat(IslandController.PREF_OFFSET_Y_DP, y).apply()
            }
        }
        findViewById<View>(R.id.islandPositionReset)?.setOnClickListener { Haptics.tap(this);
            gridPrefs.edit()
                .remove(IslandController.PREF_OFFSET_X_DP)
                .remove(IslandController.PREF_OFFSET_Y_DP)
                .apply()
            islandController?.setPosition(0f, 0f)
            refreshPositionSliders()
            Toast.makeText(this, "Posisi GTland dikembalikan ke bawaan (tengah)", Toast.LENGTH_SHORT).show()
        }
        refreshPositionSliders()
    }

    private fun refreshIslandTab() {
        findViewById<ToggleView>(R.id.islandMasterToggle)?.setSwitchState(
            gridPrefs.getBoolean(IslandController.PREF_ENABLED, true),
            animate = false,
        )
        findViewById<ToggleView>(R.id.islandContentToggle)?.setSwitchState(
            gridPrefs.getBoolean(IslandController.PREF_SHOW_CONTENT, false),
            animate = false,
        )
        findViewById<android.widget.TextView>(R.id.islandNotifStatus)?.text =
            if (IslandController.isNotificationAccessGranted(this)) "Status: diizinkan" else "Status: belum diizinkan"
        refreshIslandAllowlistSummary()
    }

    private fun refreshIslandAllowlistSummary() {
        val count = gridPrefs.getStringSet(IslandController.PREF_ALLOW, emptySet())?.size ?: 0
        findViewById<android.widget.TextView>(R.id.islandAllowlistSummary)?.text =
            if (count == 0) "Tidak ada — hanya musik & notifikasi ongoing" else "$count aplikasi diizinkan"
    }

    private fun showIslandAllowlistDialog() {
        val pm = packageManager
        data class AllowApp(val pkg: String, val label: String)
        val apps: List<AllowApp> = try {
            val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(intent, 0)
                .mapNotNull { ri ->
                    val ai = ri.activityInfo ?: return@mapNotNull null
                    if (ai.packageName == packageName) return@mapNotNull null
                    val label = ri.loadLabel(pm)?.toString()?.trim().orEmpty().ifEmpty { ai.packageName }
                    AllowApp(ai.packageName, label)
                }
                .distinctBy { it.pkg }
                .sortedBy { it.label.lowercase(Locale.getDefault()) }
        } catch (_: Exception) {
            emptyList()
        }
        if (apps.isEmpty()) {
            Toast.makeText(this, "Tidak ada aplikasi terpasang", Toast.LENGTH_SHORT).show()
            return
        }
        val allowed = (gridPrefs.getStringSet(IslandController.PREF_ALLOW, emptySet()) ?: emptySet()).toMutableSet()
        val checked = BooleanArray(apps.size) { allowed.contains(apps[it].pkg) }
        showNeoDialog(
            title = "Aplikasi yang boleh tampil",
            view = neoMultiChoiceList(apps.map { it.label }, checked) { i, on ->
                if (on) allowed.add(apps[i].pkg) else allowed.remove(apps[i].pkg)
            },
            positiveText = "Simpan",
            onPositive = {
                gridPrefs.edit().putStringSet(IslandController.PREF_ALLOW, allowed).apply()
                refreshIslandAllowlistSummary()
                Toast.makeText(this, "Daftar aplikasi GTland disimpan", Toast.LENGTH_SHORT).show()
                true
            },
            neutralText = "Kosongkan",
            onNeutral = {
                gridPrefs.edit().putStringSet(IslandController.PREF_ALLOW, emptySet()).apply()
                refreshIslandAllowlistSummary()
                Toast.makeText(this, "Daftar aplikasi GTland dikosongkan", Toast.LENGTH_SHORT).show()
            },
        )
    }

    private fun showEdgeGestureDialog(gestureKey: String) {
        val label = SmartEdgeController.GESTURES.firstOrNull { it.first == gestureKey }?.second ?: gestureKey
        val keys = SmartEdgeController.ACTION_KEYS
        val current = SmartEdgeController.gestureAction(gridPrefs, gestureKey)
        val holder = arrayOfNulls<android.app.Dialog>(1)
        holder[0] = showNeoDialog(
            title = "Aksi — $label",
            view = neoSingleChoiceList(
                keys.map { SmartEdgeController.ACTION_LABELS[it] ?: it },
                keys.indexOf(current).coerceAtLeast(0),
            ) { which ->
                gridPrefs.edit().putString("smart_edge_gesture_$gestureKey", keys[which]).apply()
                refreshEdgeGestureLabels()
                holder[0]?.dismiss()
            },
            negativeText = "Batal",
        )
    }
    private fun openJam() {
        if (jamOpen) return
        recordAppOpen("jam")
        jamOpen = true
        syncPagerGestureEnabled()
        positionJamClock()
        updateDigitalTime()
        refreshWorldClock()
        worldClockHandler.removeCallbacks(worldClockTick)
        worldClockHandler.postDelayed(worldClockTick, 30_000L)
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
        syncPagerGestureEnabled()
        worldClockHandler.removeCallbacks(worldClockTick)
        jamScreen.animate()
            .translationY(jamScreen.height.toFloat())
            .alpha(0.9f)
            .setDuration(240)
            .setInterpolator(AccelerateInterpolator(1.3f))
            .withEndAction { jamScreen.visibility = View.GONE }
            .start()
    }

    // ===== GTCal (aplikasi bawaan) =====
    private val calMonthShort = listOf(
        "Jan", "Feb", "Mar", "Apr", "Mei", "Jun",
        "Jul", "Agu", "Sep", "Okt", "Nov", "Des",
    )

    /** Kunci tanggal lokal "yyyy-MM-dd". */
    private fun calKeyOf(millis: Long): String {
        val cal = GregorianCalendar().apply { timeInMillis = millis }
        return String.format(Locale.US, "%04d-%02d-%02d", cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1, cal.get(Calendar.DAY_OF_MONTH))
    }

    private fun calKeyUtc(cal: GregorianCalendar): String =
        String.format(Locale.US, "%04d-%02d-%02d", cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1, cal.get(Calendar.DAY_OF_MONTH))

    private fun calParseKey(key: String): GregorianCalendar {
        val p = key.split("-")
        return GregorianCalendar(p[0].toInt(), p[1].toInt() - 1, p[2].toInt())
    }

    /** Muat libur nasional & cuti bersama (aset holidays_id.json — SKB 3 Menteri). */
    private fun ensureCalHolidays() {
        if (calHolidaysLoaded) return
        calHolidaysLoaded = true
        try {
            val text = assets.open("holidays_id.json").bufferedReader().use { it.readText() }
            val root = org.json.JSONObject(text)
            fun putAll(target: HashMap<String, String>, key: String) {
                val obj = root.optJSONObject(key) ?: return
                for (k in obj.keys()) target[k] = obj.getString(k)
            }
            putAll(calLiburNasional, "nasional")
            putAll(calCutiBersama, "cuti")
        } catch (_: Exception) {
        }
    }

    /** Tambah acara ke peta tanggal (dipakai untuk titik di grid & agenda). */
    private fun addCalEventItem(key: String, item: CalEventItem) {
        calMonthEvents.getOrPut(key) { ArrayList() }.add(item)
    }

    /** Muat acara dari kalender perangkat untuk 42 sel yang terlihat (read-only). */
    private fun calLoadMonthEvents() {
        calMonthEvents.clear()
        if (checkSelfPermission(android.Manifest.permission.READ_CALENDAR) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            calHasCalendarPermission = false
            return
        }
        calHasCalendarPermission = true
        val first = GregorianCalendar(calShownYear, calShownMonth, 1)
        val offset = (first.get(Calendar.DAY_OF_WEEK) + 5) % 7 // Senin = 0
        val startCal = GregorianCalendar(calShownYear, calShownMonth, 1 - offset).apply {
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }
        val endCal = GregorianCalendar(calShownYear, calShownMonth, 1 - offset + 41).apply {
            set(Calendar.HOUR_OF_DAY, 23); set(Calendar.MINUTE, 59); set(Calendar.SECOND, 59); set(Calendar.MILLISECOND, 999)
        }
        val uri = CalendarContract.Instances.CONTENT_URI.buildUpon()
            .appendPath(startCal.timeInMillis.toString())
            .appendPath(endCal.timeInMillis.toString())
            .build()
        val fullProj = arrayOf(
            CalendarContract.Instances.TITLE,
            CalendarContract.Instances.BEGIN,
            CalendarContract.Instances.END,
            CalendarContract.Instances.ALL_DAY,
            CalendarContract.Instances.CALENDAR_DISPLAY_NAME,
            CalendarContract.Instances.CALENDAR_COLOR,
        )
        val minProj = arrayOf(
            CalendarContract.Instances.TITLE,
            CalendarContract.Instances.BEGIN,
            CalendarContract.Instances.END,
            CalendarContract.Instances.ALL_DAY,
        )
        // dedup: acara yang sama (judul+begin+end) bisa muncul dari beberapa kalender langganan
        val seenEventKeys = HashSet<String>()
        try {
            var cursor: android.database.Cursor? = try {
                contentResolver.query(uri, fullProj, null, null, CalendarContract.Instances.BEGIN + " ASC")
            } catch (_: Exception) {
                try {
                    contentResolver.query(uri, minProj, null, null, CalendarContract.Instances.BEGIN + " ASC")
                } catch (_: Exception) {
                    null
                }
            }
            cursor?.use { c ->
                val iTitle = c.getColumnIndex(CalendarContract.Instances.TITLE)
                val iBegin = c.getColumnIndex(CalendarContract.Instances.BEGIN)
                val iEnd = c.getColumnIndex(CalendarContract.Instances.END)
                val iAllDay = c.getColumnIndex(CalendarContract.Instances.ALL_DAY)
                val iCal = c.getColumnIndex(CalendarContract.Instances.CALENDAR_DISPLAY_NAME)
                val iColor = c.getColumnIndex(CalendarContract.Instances.CALENDAR_COLOR)
                val utc = TimeZone.getTimeZone("UTC")
                while (c.moveToNext()) {
                    val begin = c.getLong(iBegin)
                    val end = c.getLong(iEnd)
                    val allDay = iAllDay >= 0 && c.getInt(iAllDay) != 0
                    val title = (if (iTitle >= 0) c.getString(iTitle) else null)?.takeIf { it.isNotBlank() } ?: "(tanpa judul)"
                    if (!seenEventKeys.add("$title|$begin|$end")) continue
                    val calName = if (iCal >= 0) c.getString(iCal).orEmpty() else ""
                    val color = if (iColor >= 0) c.getInt(iColor) else 0xFFF97316.toInt()
                    val item = CalEventItem(title, begin, end, allDay, calName, color)
                    if (allDay) {
                        // Instances all-day memakai UTC tengah malam; iterasi per hari UTC
                        val d = GregorianCalendar().apply { timeZone = utc; timeInMillis = begin }
                        val dEnd = GregorianCalendar().apply { timeZone = utc; timeInMillis = end }
                        var guard = 0
                        while (d.before(dEnd) && guard < 62) {
                            addCalEventItem(calKeyUtc(d), item)
                            d.add(Calendar.DAY_OF_MONTH, 1); guard += 1
                        }
                    } else if (end - begin < 86_400_000L) {
                        addCalEventItem(calKeyOf(begin), item)
                    } else {
                        val d = GregorianCalendar().apply { timeInMillis = begin }
                        val dEnd = GregorianCalendar().apply { timeInMillis = end }
                        var guard = 0
                        while (d.before(dEnd) && guard < 62) {
                            addCalEventItem(calKeyOf(d.timeInMillis), item)
                            d.add(Calendar.DAY_OF_MONTH, 1); guard += 1
                        }
                    }
                }
            }
            cursor = null
        } catch (_: SecurityException) {
            calHasCalendarPermission = false
        } catch (_: Exception) {
        }
    }

    /** Bangun ulang kisi 6 x 7 (dipakai saat bulan/tahun berubah & saat tanggal dipilih). */
    private fun buildCalGrid() {
        ensureCalHolidays()
        calLoadMonthEvents()
        val grid = findViewById<LinearLayout>(R.id.calDayGrid)
        grid.removeAllViews()
        val first = GregorianCalendar(calShownYear, calShownMonth, 1)
        val offset = (first.get(Calendar.DAY_OF_WEEK) + 5) % 7 // Senin = kolom pertama
        val cursor = GregorianCalendar(calShownYear, calShownMonth, 1 - offset)
        val todayKey = calKeyOf(System.currentTimeMillis())
        for (week in 0 until 6) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    dp(46),
                )
            }
            for (col in 0 until 7) {
                val cellCal = GregorianCalendar(
                    cursor.get(Calendar.YEAR),
                    cursor.get(Calendar.MONTH),
                    cursor.get(Calendar.DAY_OF_MONTH),
                )
                val inMonth = cellCal.get(Calendar.MONTH) == calShownMonth && cellCal.get(Calendar.YEAR) == calShownYear
                val key = calKeyOf(cellCal.timeInMillis)
                val isSunday = col == 6
                val isHoliday = calLiburNasional.containsKey(key) || calCutiBersama.containsKey(key)
                val isToday = key == todayKey
                val isSelected = key == calSelectedKey
                row.addView(buildCalCell(cellCal, inMonth, isSunday, isHoliday, isToday, isSelected))
                cursor.add(Calendar.DAY_OF_MONTH, 1)
            }
            grid.addView(row)
        }
        findViewById<TextView>(R.id.calMonthLabel).text = calMonthShort[calShownMonth]
        findViewById<TextView>(R.id.calYearLabel).text = calShownYear.toString()
        refreshCalAgenda()
    }

    private fun buildCalCell(
        cellCal: GregorianCalendar,
        inMonth: Boolean,
        isSunday: Boolean,
        isHoliday: Boolean,
        isToday: Boolean,
        isSelected: Boolean,
    ): View {
        val day = cellCal.get(Calendar.DAY_OF_MONTH)
        val key = calKeyOf(cellCal.timeInMillis)
        val red = Color.parseColor("#D64545")
        val cell = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f)
            isClickable = true
            clipToPadding = false
            setOnClickListener {
                Haptics.tap(this@MainActivity)
                calSelectedKey = key
                buildCalGrid()
            }
        }
        val num = TextView(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(37), dp(37))
            gravity = Gravity.CENTER
            includeFontPadding = false
            text = day.toString()
            textSize = 13f
            setTypeface(nunitoMedium())
            background = when {
                isSelected || isToday -> getDrawable(R.drawable.cal_day_today)
                else -> null
            }
            val color = when {
                !inMonth && (isSunday || isHoliday) -> Color.parseColor("#E3B9B9")
                !inMonth -> Color.parseColor("#C9CAD4")
                isSunday || isHoliday -> red
                else -> Color.parseColor("#3A3F4A")
            }
            setTextColor(color)
        }
        val dotSize = dp(5)
        val dotColor = calMonthEvents[key]?.firstOrNull()?.color?.takeIf { it != 0 } ?: 0xFFF97316.toInt()
        val dot = View(this).apply {
            layoutParams = LinearLayout.LayoutParams(dotSize, dotSize).apply { topMargin = dp(2) }
            background = getDrawable(R.drawable.cal_dot)?.mutate()?.apply { setTint(dotColor) }
            visibility = if (calMonthEvents[key]?.isNotEmpty() == true) View.VISIBLE else View.INVISIBLE
        }
        cell.addView(num)
        cell.addView(dot)
        return cell
    }

    /** Kembali ke bulan berjalan & pilih hari ini. */
    private fun goCalToday() {
        val now = GregorianCalendar()
        calShownYear = now.get(Calendar.YEAR)
        calShownMonth = now.get(Calendar.MONTH)
        calSelectedKey = calKeyOf(now.timeInMillis)
        buildCalGrid()
    }

    private fun shiftCalMonth(delta: Int) {
        var m = calShownMonth + delta
        var y = calShownYear
        while (m < 0) { m += 12; y -= 1 }
        while (m > 11) { m -= 12; y += 1 }
        calShownMonth = m
        calShownYear = y
        // geser pilihan ke bulan baru (tanggal di-clamp) agar agenda tetap relevan
        val selDay = if (calSelectedKey.isBlank()) Calendar.getInstance().get(Calendar.DAY_OF_MONTH) else calParseKey(calSelectedKey).get(Calendar.DAY_OF_MONTH)
        val dim = GregorianCalendar(calShownYear, calShownMonth, 1).getActualMaximum(Calendar.DAY_OF_MONTH)
        calSelectedKey = String.format(Locale.US, "%04d-%02d-%02d", calShownYear, calShownMonth + 1, minOf(selDay, dim))
        buildCalGrid()
    }

    private fun calFormatRange(begin: Long, end: Long, allDay: Boolean): String {
        if (allDay) return "Sepanjang hari"
        val timeFmt = SimpleDateFormat("HH.mm", Locale("in", "ID"))
        val dayFmt = SimpleDateFormat("d MMM HH.mm", Locale("in", "ID"))
        val sameDay = calKeyOf(begin) == calKeyOf(maxOf(begin, end - 1))
        return if (sameDay) {
            timeFmt.format(Date(begin)) + "–" + timeFmt.format(Date(end))
        } else {
            dayFmt.format(Date(begin)) + " – " + dayFmt.format(Date(end))
        }
    }

    private fun buildCalAgendaRow(
        meta: String,
        metaColor: Int,
        title: String,
        sub: String?,
    ): View {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(13), dp(9), dp(13), dp(9))
            background = getDrawable(R.drawable.cal_row_bg)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            ).apply { bottomMargin = dp(8) }
        }
        row.addView(TextView(this).apply {
            text = meta
            textSize = 11f
            setTypeface(nunitoBold())
            setTextColor(metaColor)
            includeFontPadding = false
            letterSpacing = 0.04f
        })
        row.addView(TextView(this).apply {
            text = title
            textSize = 13f
            setTypeface(nunitoMedium())
            setTextColor(Color.parseColor("#2B2F36"))
            includeFontPadding = false
        })
        if (!sub.isNullOrBlank()) {
            row.addView(TextView(this).apply {
                text = sub
                textSize = 10.5f
                setTextColor(Color.parseColor("#8B909E"))
                includeFontPadding = false
            })
        }
        return row
    }

    private fun refreshCalAgenda() {
        val title = findViewById<TextView>(R.id.calAgendaTitle)
        val list = findViewById<LinearLayout>(R.id.calAgendaList)
        val empty = findViewById<TextView>(R.id.calAgendaEmpty)
        val perm = findViewById<LinearLayout>(R.id.calPermBlock)
        list.removeAllViews()
        val sel = calParseKey(calSelectedKey)
        title.text = SimpleDateFormat("EEEE, d MMMM yyyy", Locale("in", "ID")).format(sel.time)
        val red = Color.parseColor("#D64545")
        var rows = 0
        calLiburNasional[calSelectedKey]?.let { name ->
            list.addView(buildCalAgendaRow("LIBUR NASIONAL", red, name, null)); rows += 1
        }
        calCutiBersama[calSelectedKey]?.let { name ->
            list.addView(buildCalAgendaRow("CUTI BERSAMA", red, name, null)); rows += 1
        }
        if (calHasCalendarPermission) {
            for (ev in calMonthEvents[calSelectedKey].orEmpty()) {
                val metaColor = if (ev.color != 0) ev.color else 0xFFF97316.toInt()
                list.addView(
                    buildCalAgendaRow(
                        calFormatRange(ev.begin, ev.end, ev.allDay),
                        metaColor,
                        ev.title,
                        ev.calendarName.ifBlank { null },
                    ),
                )
                rows += 1
            }
        }
        perm.visibility = if (calHasCalendarPermission) View.GONE else View.VISIBLE
        empty.visibility = if (rows == 0 && calHasCalendarPermission) View.VISIBLE else View.GONE
    }

    // ===== GTCal: kartu mini "Acara Terdekat" & "ToDo" =====
    private fun calTodoFile() = java.io.File(filesDir, "todo.json")

    private fun loadCalTodos() {
        if (calTodosLoaded) return
        calTodosLoaded = true
        try {
            val f = calTodoFile()
            if (!f.exists()) return
            val arr = org.json.JSONObject(f.readText()).optJSONArray("items") ?: return
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val title = o.optString("title").trim()
                if (title.isEmpty()) continue
                calTodos.add(CalTodo(o.optLong("id", i.toLong()), title, o.optBoolean("done", false)))
            }
        } catch (_: Exception) {
        }
    }

    private fun saveCalTodos() {
        try {
            val arr = org.json.JSONArray()
            for (t in calTodos.take(200)) {
                arr.put(org.json.JSONObject().apply {
                    put("id", t.id); put("title", t.title); put("done", t.done)
                })
            }
            calTodoFile().writeText(org.json.JSONObject().put("items", arr).toString())
        } catch (_: Exception) {
        }
    }

    /** Label hari untuk baris acara terdekat ("Hari ini"/"Besok"/"Jum 19 Des"). */
    private fun calUpcomingDayLabel(beginMillis: Long): String {
        val todayKey = calKeyOf(System.currentTimeMillis())
        val beginKey = calKeyOf(beginMillis)
        if (beginKey == todayKey) return "Hari ini"
        val t = GregorianCalendar().apply { timeInMillis = System.currentTimeMillis() }
        t.add(Calendar.DAY_OF_MONTH, 1)
        if (beginKey == calKeyOf(t.timeInMillis)) return "Besok"
        return SimpleDateFormat("EEE d MMM", Locale("in", "ID")).format(Date(beginMillis))
    }

    private fun buildCalUpcomingRow(meta: String, title: String, color: Int): View {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(7), dp(6), dp(7), dp(6))
            background = getDrawable(R.drawable.cal_mini_row_bg)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            ).apply { bottomMargin = dp(5) }
        }
        val dot = View(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(7), dp(7))
            background = android.graphics.drawable.GradientDrawable().apply {
                shape = android.graphics.drawable.GradientDrawable.OVAL
                setColor(if (color != 0) color else 0xFFF97316.toInt())
            }
        }
        row.addView(dot)
        val texts = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            setPadding(dp(6), 0, 0, 0)
        }
        texts.addView(TextView(this).apply {
            text = meta
            textSize = 8f
            setTypeface(nunitoMedium())
            setTextColor(Color.parseColor("#FF8B909E"))
            includeFontPadding = false
            maxLines = 1
            ellipsize = android.text.TextUtils.TruncateAt.END
        })
        texts.addView(TextView(this).apply {
            text = title
            textSize = 9.5f
            setTypeface(nunitoMedium())
            setTextColor(Color.parseColor("#FF2B2F36"))
            includeFontPadding = false
            maxLines = 1
            ellipsize = android.text.TextUtils.TruncateAt.END
        })
        row.addView(texts)
        return row
    }

    private fun refreshCalUpcoming() {
        val list = findViewById<LinearLayout>(R.id.calUpcomingList) ?: return
        val empty = findViewById<TextView>(R.id.calUpcomingEmpty)
        val filterText = findViewById<TextView>(R.id.calUpcomingFilterText)
        filterText?.text = if (calUpcomingDays == 7) "Minggu Ini" else "Bulan Ini"
        list.removeAllViews()
        empty.visibility = View.GONE
        if (!calHasCalendarPermission) {
            val grant = TextView(this).apply {
                text = "Berikan izin Kalender untuk melihat acara terdekat"
                textSize = 9f
                setTypeface(nunitoMedium())
                setTextColor(Color.parseColor("#FF6F747E"))
                gravity = Gravity.CENTER
                setPadding(dp(6), dp(10), dp(6), dp(10))
                isClickable = true
                setOnClickListener {
                    Haptics.tap(this@MainActivity)
                    requestPermissions(arrayOf(android.Manifest.permission.READ_CALENDAR), REQ_READ_CALENDAR)
                }
            }
            list.addView(grant)
            return
        }
        val start = GregorianCalendar().apply {
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val end = start + (calUpcomingDays * 86_400_000L)
        val uri = CalendarContract.Instances.CONTENT_URI.buildUpon()
            .appendPath(start.toString())
            .appendPath(end.toString())
            .build()
        // dedup acara kembar dari kalender langganan yang berbeda
        val seenUpcomingKeys = HashSet<String>()
        val proj = arrayOf(
            CalendarContract.Instances.TITLE,
            CalendarContract.Instances.BEGIN,
            CalendarContract.Instances.END,
            CalendarContract.Instances.ALL_DAY,
            CalendarContract.Instances.CALENDAR_COLOR,
        )
        var rows = 0
        try {
            contentResolver.query(uri, proj, null, null, CalendarContract.Instances.BEGIN + " ASC")?.use { c ->
                val iTitle = c.getColumnIndex(CalendarContract.Instances.TITLE)
                val iBegin = c.getColumnIndex(CalendarContract.Instances.BEGIN)
                val iEnd = c.getColumnIndex(CalendarContract.Instances.END)
                val iAllDay = c.getColumnIndex(CalendarContract.Instances.ALL_DAY)
                val iColor = c.getColumnIndex(CalendarContract.Instances.CALENDAR_COLOR)
                while (c.moveToNext() && rows < 8) {
                    val begin = c.getLong(iBegin)
                    val endMs = c.getLong(iEnd)
                    val allDay = iAllDay >= 0 && c.getInt(iAllDay) != 0
                    val title = (if (iTitle >= 0) c.getString(iTitle) else null)?.takeIf { it.isNotBlank() } ?: "(tanpa judul)"
                    if (!seenUpcomingKeys.add("$title|$begin|$endMs")) continue
                    val color = if (iColor >= 0) c.getInt(iColor) else 0xFFF97316.toInt()
                    val meta = calUpcomingDayLabel(begin) + " · " + calFormatRange(begin, endMs, allDay)
                    list.addView(buildCalUpcomingRow(meta, title, color))
                    rows += 1
                }
            }
        } catch (_: SecurityException) {
            calHasCalendarPermission = false
        } catch (_: Exception) {
        }
        if (rows == 0 && calHasCalendarPermission) {
            empty.text = "Tidak ada acara terdekat"
            empty.visibility = View.VISIBLE
        }
    }

    private fun buildCalTodoRow(task: CalTodo): View {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(6), dp(5), dp(6), dp(5))
            background = getDrawable(R.drawable.cal_mini_row_bg)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            ).apply { bottomMargin = dp(5) }
            isClickable = true
            setOnClickListener {
                Haptics.tap(this@MainActivity)
                task.done = !task.done
                saveCalTodos()
                refreshCalTodo()
            }
            setOnLongClickListener {
                Haptics.hold(this@MainActivity)
                confirmDeleteCalTodo(task)
                true
            }
        }
        val box = TextView(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(16), dp(16))
            background = getDrawable(if (task.done) R.drawable.cal_check_on else R.drawable.cal_check_off)
            text = if (task.done) "✓" else ""
            textSize = 9f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            includeFontPadding = false
        }
        val titleView = TextView(this).apply {
            text = task.title
            textSize = 9.5f
            setTypeface(nunitoMedium())
            setTextColor(if (task.done) Color.parseColor("#FFB9BDC9") else Color.parseColor("#FF2B2F36"))
            includeFontPadding = false
            maxLines = 2
            setPadding(dp(6), 0, 0, 0)
            if (task.done) paintFlags = paintFlags or android.graphics.Paint.STRIKE_THRU_TEXT_FLAG
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        row.addView(box)
        row.addView(titleView)
        return row
    }

    private fun refreshCalTodo() {
        loadCalTodos()
        val list = findViewById<LinearLayout>(R.id.calTodoList) ?: return
        val empty = findViewById<TextView>(R.id.calTodoEmpty)
        val filterText = findViewById<TextView>(R.id.calTodoFilterText)
        filterText?.text = if (calTodoShowAll) "Semua" else "Aktif"
        list.removeAllViews()
        val visible = calTodos.filter { calTodoShowAll || !it.done }
        for (task in visible) list.addView(buildCalTodoRow(task))
        empty.text = when {
            calTodoShowAll && calTodos.isEmpty() -> "Belum ada tugas"
            calTodos.isEmpty() -> "Belum ada tugas"
            else -> "Semua tugas selesai"
        }
        empty.visibility = if (visible.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun showCalTodoAddDialog() {
        val input = neoEditText("Tulis tugas…", maxLines = 2)
        showNeoDialog(
            title = "Tugas baru",
            view = input,
            positiveText = "Tambah",
            onPositive = {
                val title = input.text?.toString()?.trim().orEmpty()
                if (title.isNotEmpty()) {
                    loadCalTodos()
                    calTodos.add(0, CalTodo(System.currentTimeMillis(), title.take(120), false))
                    saveCalTodos()
                    refreshCalTodo()
                }
                true
            },
        )
    }

    private fun confirmDeleteCalTodo(task: CalTodo) {
        showNeoDialog(
            title = "Hapus tugas?",
            message = task.title,
            positiveText = "Hapus",
            destructive = true,
            onPositive = {
                calTodos.remove(task)
                saveCalTodos()
                refreshCalTodo()
                true
            },
        )
    }

    /** "+ Tambah Acara": buat acara LANGSUNG di aplikasi (tanpa membuka kalender sistem). */
    private fun insertCalEvent() {
        Haptics.tap(this)
        if (checkSelfPermission(android.Manifest.permission.WRITE_CALENDAR) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            pendingCalAddEvent = true
            requestPermissions(arrayOf(android.Manifest.permission.WRITE_CALENDAR), REQ_WRITE_CALENDAR)
            return
        }
        showCalAddEventDialog()
    }

    /** Kalender yang bisa ditulisi: utamakan kalender utama (IS_PRIMARY), selain itu kalender terlihat pertama. */
    private fun calWritableCalendarId(): Long? {
        val proj = arrayOf(
            CalendarContract.Calendars._ID,
            CalendarContract.Calendars.IS_PRIMARY,
        )
        return try {
            contentResolver.query(
                CalendarContract.Calendars.CONTENT_URI,
                proj,
                "${CalendarContract.Calendars.VISIBLE}=?",
                arrayOf("1"),
                null,
            )?.use { c ->
                var first: Long? = null
                while (c.moveToNext()) {
                    val id = c.getLong(0)
                    if (first == null) first = id
                    if (c.getInt(1) == 1) return@use id
                }
                first
            }
        } catch (_: Exception) {
            null
        }
    }

    /** Dialog "Acara baru" — judul, tanggal, jam mulai/selesai atau sepanjang hari. Menyimpan langsung ke kalender perangkat. */
    private fun showCalAddEventDialog() {
        val base = if (calSelectedKey.isBlank()) calKeyOf(System.currentTimeMillis()) else calSelectedKey
        val sel = calParseKey(base)
        val now = GregorianCalendar()
        val startCal = GregorianCalendar().apply {
            set(Calendar.YEAR, sel.get(Calendar.YEAR)); set(Calendar.MONTH, sel.get(Calendar.MONTH)); set(Calendar.DAY_OF_MONTH, sel.get(Calendar.DAY_OF_MONTH))
            set(Calendar.HOUR_OF_DAY, now.get(Calendar.HOUR_OF_DAY) + 1); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }
        val endCal = GregorianCalendar().apply { timeInMillis = startCal.timeInMillis + 3_600_000L }

        val fmtDate = java.text.SimpleDateFormat("EEEE, d MMMM yyyy", java.util.Locale("id", "ID"))
        val fmtTime = java.text.SimpleDateFormat("HH.mm", java.util.Locale("id", "ID"))

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(14), dp(18), dp(10))
        }
        val titleInput = neoEditText("Judul acara…")
        container.addView(titleInput)

        fun timeRow(label: String): Pair<LinearLayout, TextView> {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(2), dp(2), dp(2), dp(2))
            }
            val value = TextView(this).apply {
                text = label
                textSize = 13f
                setTypeface(nunitoBold())
                setTextColor(Color.parseColor("#2B2F36"))
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                setPadding(0, dp(10), 0, dp(10))
            }
            val btn = TextView(this).apply {
                text = "Ubah"
                textSize = 12f
                setTypeface(nunitoBold())
                setTextColor(Color.parseColor("#FF8B94B4"))
                isClickable = true
                setPadding(dp(10), dp(10), dp(10), dp(10))
            }
            row.addView(value)
            row.addView(btn)
            container.addView(row)
            return row to value
        }

        val (_, dateValue) = timeRow("Tanggal: " + fmtDate.format(sel.time))
        val (startRow, startValue) = timeRow("Mulai: " + fmtTime.format(startCal.time))
        val (endRow, endValue) = timeRow("Selesai: " + fmtTime.format(endCal.time))

        val allDay = android.widget.CheckBox(this).apply {
            text = "Sepanjang hari"
            textSize = 13f
            setTextColor(Color.parseColor("#FF6F747E"))
            setPadding(dp(2), dp(6), dp(2), dp(2))
        }
        container.addView(allDay)

        fun refreshPickerLabels() {
            dateValue.text = "Tanggal: " + fmtDate.format(sel.time)
            startValue.text = "Mulai: " + fmtTime.format(startCal.time)
            endValue.text = "Selesai: " + fmtTime.format(endCal.time)
        }

        // tombol "Ubah" di baris tanggal/jam — dicari dari baris terakhir yang ditambahkan
        fun bindRow(row: LinearLayout, onPick: () -> Unit) {
            (row.getChildAt(1) as? TextView)?.setOnClickListener { Haptics.tap(this); onPick() }
        }
        bindRow(container.getChildAt(1) as LinearLayout) {
            android.app.DatePickerDialog(this, R.style.Theme_NeoDialogPicker, { _, y, m, d ->
                sel.set(Calendar.YEAR, y); sel.set(Calendar.MONTH, m); sel.set(Calendar.DAY_OF_MONTH, d)
                startCal.set(Calendar.YEAR, y); startCal.set(Calendar.MONTH, m); startCal.set(Calendar.DAY_OF_MONTH, d)
                endCal.set(Calendar.YEAR, y); endCal.set(Calendar.MONTH, m); endCal.set(Calendar.DAY_OF_MONTH, d)
                refreshPickerLabels()
            }, sel.get(Calendar.YEAR), sel.get(Calendar.MONTH), sel.get(Calendar.DAY_OF_MONTH)).show()
        }
        bindRow(container.getChildAt(2) as LinearLayout) {
            android.app.TimePickerDialog(this, R.style.Theme_NeoDialogPicker, { _, h, min ->
                startCal.set(Calendar.HOUR_OF_DAY, h); startCal.set(Calendar.MINUTE, min); startCal.set(Calendar.SECOND, 0); startCal.set(Calendar.MILLISECOND, 0)
                if (!endCal.after(startCal)) endCal.timeInMillis = startCal.timeInMillis + 3_600_000L
                refreshPickerLabels()
            }, startCal.get(Calendar.HOUR_OF_DAY), startCal.get(Calendar.MINUTE), true).show()
        }
        bindRow(container.getChildAt(3) as LinearLayout) {
            android.app.TimePickerDialog(this, R.style.Theme_NeoDialogPicker, { _, h, min ->
                endCal.set(Calendar.HOUR_OF_DAY, h); endCal.set(Calendar.MINUTE, min); endCal.set(Calendar.SECOND, 0); endCal.set(Calendar.MILLISECOND, 0)
                refreshPickerLabels()
            }, endCal.get(Calendar.HOUR_OF_DAY), endCal.get(Calendar.MINUTE), true).show()
        }

        allDay.setOnCheckedChangeListener { _, checked ->
            startRow.visibility = if (checked) View.GONE else View.VISIBLE
            endRow.visibility = if (checked) View.GONE else View.VISIBLE
        }

        showNeoDialog(
            title = "Acara baru",
            view = container,
            positiveText = "Simpan",
            onPositive = {
                val title = titleInput.text?.toString()?.trim().orEmpty()
                if (title.isEmpty()) {
                    Toast.makeText(this, "Judul acara tidak boleh kosong", Toast.LENGTH_SHORT).show()
                    return@showNeoDialog false
                }
                if (!allDay.isChecked && !endCal.after(startCal)) {
                    Toast.makeText(this, "Jam selesai harus setelah jam mulai", Toast.LENGTH_SHORT).show()
                    return@showNeoDialog false
                }
                calSaveEvent(title.take(120), sel, startCal, endCal, allDay.isChecked)
                true
            },
        )
    }

    /** Simpan acara ke kalender perangkat (langsung, tanpa membuka kalender sistem). */
    private fun calSaveEvent(title: String, sel: GregorianCalendar, startCal: GregorianCalendar, endCal: GregorianCalendar, allDay: Boolean) {
        val calId = calWritableCalendarId()
        if (calId == null) {
            Toast.makeText(this, "Tidak ada kalender yang bisa ditulisi di perangkat ini", Toast.LENGTH_LONG).show()
            return
        }
        val values = ContentValues().apply {
            put(CalendarContract.Events.CALENDAR_ID, calId)
            put(CalendarContract.Events.TITLE, title)
            if (allDay) {
                val utc = GregorianCalendar(TimeZone.getTimeZone("UTC")).apply {
                    clear()
                    set(sel.get(Calendar.YEAR), sel.get(Calendar.MONTH), sel.get(Calendar.DAY_OF_MONTH))
                }
                put(CalendarContract.Events.ALL_DAY, 1)
                put(CalendarContract.Events.DTSTART, utc.timeInMillis)
                put(CalendarContract.Events.DTEND, utc.timeInMillis + 86_400_000L)
                put(CalendarContract.Events.EVENT_TIMEZONE, "UTC")
            } else {
                put(CalendarContract.Events.DTSTART, startCal.timeInMillis)
                put(CalendarContract.Events.DTEND, endCal.timeInMillis)
                put(CalendarContract.Events.EVENT_TIMEZONE, TimeZone.getDefault().id)
            }
        }
        try {
            contentResolver.insert(CalendarContract.Events.CONTENT_URI, values)
            Toast.makeText(this, "Acara ditambahkan", Toast.LENGTH_SHORT).show()
            buildCalGrid()
            refreshCalAgenda()
            refreshCalUpcoming()
        } catch (_: SecurityException) {
            Toast.makeText(this, "Izin menulis kalender tidak diberikan", Toast.LENGTH_LONG).show()
        } catch (_: Exception) {
            Toast.makeText(this, "Gagal menambahkan acara", Toast.LENGTH_LONG).show()
        }
    }

    /** "+ Jadwal Mengajar": buat acara BERULANG mingguan langsung di aplikasi (RRULE ke kalender perangkat). */
    private fun insertCalTeaching() {
        Haptics.tap(this)
        if (checkSelfPermission(android.Manifest.permission.WRITE_CALENDAR) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            pendingCalTeach = true
            requestPermissions(arrayOf(android.Manifest.permission.WRITE_CALENDAR), REQ_WRITE_CALENDAR)
            return
        }
        showCalTeachDialog()
    }

    /** Dialog "Jadwal Mengajar" — mapel, ruang, hari, jam, rentang tanggal, reminder. Disimpan sebagai satu acara berulang (RRULE mingguan). */
    private fun showCalTeachDialog() {
        val base = if (calSelectedKey.isBlank()) calKeyOf(System.currentTimeMillis()) else calSelectedKey
        val sel = calParseKey(base)
        val endSel = GregorianCalendar().apply {
            timeInMillis = sel.timeInMillis
            add(Calendar.MONTH, 6) // default: satu semester
        }
        var startHour = 7; var startMinute = 0
        var endHour = 8; var endMinute = 30
        val selectedDays = mutableSetOf<Int>()

        val fmtDate = java.text.SimpleDateFormat("EEEE, d MMMM yyyy", java.util.Locale("id", "ID"))

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(14), dp(18), dp(10))
        }
        val subjectInput = neoEditText("Mata pelajaran…")
        container.addView(subjectInput)
        val roomInput = neoEditText("Ruang / kelas (opsional)…")
        container.addView(roomInput)

        // --- pemilih hari (SEN..MIN), bisa beberapa ---
        container.addView(TextView(this).apply {
            text = "Hari"
            textSize = 11f
            setTypeface(nunitoBold())
            setTextColor(Color.parseColor("#FF8B909E"))
            setPadding(dp(2), dp(10), dp(2), dp(4))
        })
        val dayRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }
        val dayDefs = listOf(
            Triple("SEN", Calendar.MONDAY, "MO"),
            Triple("SEL", Calendar.TUESDAY, "TU"),
            Triple("RAB", Calendar.WEDNESDAY, "WE"),
            Triple("KAM", Calendar.THURSDAY, "TH"),
            Triple("JUM", Calendar.FRIDAY, "FR"),
            Triple("SAB", Calendar.SATURDAY, "SA"),
            Triple("MIN", Calendar.SUNDAY, "SU"),
        )
        val dayChips = HashMap<Int, TextView>()
        dayDefs.forEachIndexed { idx, (label, dayOfWeek, _) ->
            val chip = TextView(this).apply {
                text = label
                gravity = Gravity.CENTER
                textSize = 11f
                setTypeface(nunitoBold())
                setTextColor(Color.parseColor("#FF8B909E"))
                background = raisedHaloOrFallback(14f, false, 4f, R.drawable.jw_pill_raised_selector)
                setLayerType(View.LAYER_TYPE_SOFTWARE, null)
                setPadding(0, dp(8), 0, dp(8))
                isClickable = true
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                    if (idx < dayDefs.lastIndex) marginEnd = dp(5)
                }
            }
            chip.setOnClickListener {
                Haptics.tap(this)
                if (!selectedDays.add(dayOfWeek)) selectedDays.remove(dayOfWeek)
                val on = selectedDays.contains(dayOfWeek)
                chip.setTextColor(if (on) 0xFFF97316.toInt() else 0xFF8B909E.toInt())
            }
            dayChips[dayOfWeek] = chip
            dayRow.addView(chip)
        }
        container.addView(dayRow)

        fun timeRow(label: String): Pair<LinearLayout, TextView> {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(2), dp(2), dp(2), dp(2))
            }
            val value = TextView(this).apply {
                text = label
                textSize = 13f
                setTypeface(nunitoBold())
                setTextColor(Color.parseColor("#2B2F36"))
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                setPadding(0, dp(9), 0, dp(9))
            }
            val btn = TextView(this).apply {
                text = "Ubah"
                textSize = 12f
                setTypeface(nunitoBold())
                setTextColor(Color.parseColor("#FF8B94B4"))
                isClickable = true
                setPadding(dp(10), dp(9), dp(10), dp(9))
            }
            row.addView(value)
            row.addView(btn)
            container.addView(row)
            return row to value
        }

        val (startRowT, startValue) = timeRow(String.format(java.util.Locale("id", "ID"), "Mulai: %02d.%02d", startHour, startMinute))
        val (endRowT, endValue) = timeRow(String.format(java.util.Locale("id", "ID"), "Selesai: %02d.%02d", endHour, endMinute))
        val (startRowD, startValueD) = timeRow("Mulai: " + fmtDate.format(sel.time))
        val (endRowD, endValueD) = timeRow("Sampai: " + fmtDate.format(endSel.time))

        val reminder = android.widget.CheckBox(this).apply {
            text = "Ingatkan 10 menit sebelum"
            textSize = 13f
            setTextColor(Color.parseColor("#FF6F747E"))
            setPadding(dp(2), dp(6), dp(2), dp(2))
            isChecked = true
        }
        container.addView(reminder)

        fun bindRow(row: LinearLayout, onPick: () -> Unit) {
            (row.getChildAt(1) as? TextView)?.setOnClickListener { Haptics.tap(this); onPick() }
        }
        bindRow(startRowT) {
            android.app.TimePickerDialog(this, R.style.Theme_NeoDialogPicker, { _, h, min ->
                startHour = h; startMinute = min
                startValue.text = String.format(java.util.Locale("id", "ID"), "Mulai: %02d.%02d", h, min)
            }, startHour, startMinute, true).show()
        }
        bindRow(endRowT) {
            android.app.TimePickerDialog(this, R.style.Theme_NeoDialogPicker, { _, h, min ->
                endHour = h; endMinute = min
                endValue.text = String.format(java.util.Locale("id", "ID"), "Selesai: %02d.%02d", h, min)
            }, endHour, endMinute, true).show()
        }
        bindRow(startRowD) {
            android.app.DatePickerDialog(this, R.style.Theme_NeoDialogPicker, { _, y, m, d ->
                sel.set(Calendar.YEAR, y); sel.set(Calendar.MONTH, m); sel.set(Calendar.DAY_OF_MONTH, d)
                if (endSel.before(sel)) { endSel.timeInMillis = sel.timeInMillis }
                startValueD.text = "Mulai: " + fmtDate.format(sel.time)
                endValueD.text = "Sampai: " + fmtDate.format(endSel.time)
            }, sel.get(Calendar.YEAR), sel.get(Calendar.MONTH), sel.get(Calendar.DAY_OF_MONTH)).show()
        }
        bindRow(endRowD) {
            android.app.DatePickerDialog(this, R.style.Theme_NeoDialogPicker, { _, y, m, d ->
                endSel.set(Calendar.YEAR, y); endSel.set(Calendar.MONTH, m); endSel.set(Calendar.DAY_OF_MONTH, d)
                endValueD.text = "Sampai: " + fmtDate.format(endSel.time)
            }, endSel.get(Calendar.YEAR), endSel.get(Calendar.MONTH), endSel.get(Calendar.DAY_OF_MONTH)).show()
        }

        showNeoDialog(
            title = "Jadwal Mengajar",
            view = container,
            positiveText = "Simpan",
            onPositive = {
                val subject = subjectInput.text?.toString()?.trim().orEmpty()
                val room = roomInput.text?.toString()?.trim().orEmpty()
                if (subject.isEmpty()) {
                    Toast.makeText(this, "Mata pelajaran tidak boleh kosong", Toast.LENGTH_SHORT).show()
                    return@showNeoDialog false
                }
                if (selectedDays.isEmpty()) {
                    Toast.makeText(this, "Pilih minimal satu hari", Toast.LENGTH_SHORT).show()
                    return@showNeoDialog false
                }
                if (endHour * 60 + endMinute <= startHour * 60 + startMinute) {
                    Toast.makeText(this, "Jam selesai harus setelah jam mulai", Toast.LENGTH_SHORT).show()
                    return@showNeoDialog false
                }
                if (endSel.before(sel)) {
                    Toast.makeText(this, "Tanggal akhir tidak boleh sebelum tanggal mulai", Toast.LENGTH_SHORT).show()
                    return@showNeoDialog false
                }
                calSaveTeachingSchedule(subject.take(120), room.take(60), selectedDays, sel, endSel, startHour, startMinute, endHour, endMinute, reminder.isChecked, dayDefs.associate { it.second to it.third })
                true
            },
        )
    }

    /** Simpan jadwal mengajar sebagai SATU acara berulang mingguan (RRULE) + reminder opsional. */
    private fun calSaveTeachingSchedule(
        subject: String,
        room: String,
        selectedDays: Set<Int>,
        startSel: GregorianCalendar,
        endSel: GregorianCalendar,
        startHour: Int,
        startMinute: Int,
        endHour: Int,
        endMinute: Int,
        withReminder: Boolean,
        rruleDayCodes: Map<Int, String>,
    ) {
        val calId = calWritableCalendarId()
        if (calId == null) {
            Toast.makeText(this, "Tidak ada kalender yang bisa ditulisi di perangkat ini", Toast.LENGTH_LONG).show()
            return
        }
        // DTSTART harus hari pertama yang cocok dengan hari terpilih (≥ tanggal mulai), dengan jam mengajar
        val first = startSel.clone() as GregorianCalendar
        first.set(Calendar.HOUR_OF_DAY, startHour); first.set(Calendar.MINUTE, startMinute)
        first.set(Calendar.SECOND, 0); first.set(Calendar.MILLISECOND, 0)
        var guard = 0
        while (!selectedDays.contains(first.get(Calendar.DAY_OF_WEEK)) && guard < 14) {
            first.add(Calendar.DAY_OF_MONTH, 1); guard++
        }
        if (first.after(GregorianCalendar().apply {
                set(endSel.get(Calendar.YEAR), endSel.get(Calendar.MONTH), endSel.get(Calendar.DAY_OF_MONTH), 23, 59, 59)
            })
        ) {
            Toast.makeText(this, "Tidak ada pertemuan pada rentang & hari yang dipilih", Toast.LENGTH_LONG).show()
            return
        }
        val startMs = first.timeInMillis
        val durationMs = ((endHour * 60 + endMinute) - (startHour * 60 + startMinute)) * 60_000L
        val untilCal = GregorianCalendar().apply {
            set(endSel.get(Calendar.YEAR), endSel.get(Calendar.MONTH), endSel.get(Calendar.DAY_OF_MONTH), 23, 59, 59)
            set(Calendar.MILLISECOND, 0)
        }
        val fmtUntil = java.text.SimpleDateFormat("yyyyMMdd'T'HHmmss'Z'", java.util.Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val byday = rruleDayCodes.filterKeys { selectedDays.contains(it) }.values.joinToString(",")
        val rrule = "FREQ=WEEKLY;BYDAY=$byday;UNTIL=${fmtUntil.format(untilCal.time)}"

        val firstDay = GregorianCalendar(first.get(Calendar.YEAR), first.get(Calendar.MONTH), first.get(Calendar.DAY_OF_MONTH))
        var count = 0
        val it = startSel.clone() as GregorianCalendar
        it.set(Calendar.HOUR_OF_DAY, 0); it.set(Calendar.MINUTE, 0); it.set(Calendar.SECOND, 0); it.set(Calendar.MILLISECOND, 0)
        val untilDay = GregorianCalendar().apply { timeInMillis = untilCal.timeInMillis }
        guard = 0
        while (!it.after(untilDay) && guard < 800) {
            if (selectedDays.contains(it.get(Calendar.DAY_OF_WEEK)) && !it.before(firstDay)) count++
            it.add(Calendar.DAY_OF_MONTH, 1); guard++
        }

        val values = ContentValues().apply {
            put(CalendarContract.Events.CALENDAR_ID, calId)
            put(CalendarContract.Events.TITLE, subject)
            if (room.isNotBlank()) put(CalendarContract.Events.EVENT_LOCATION, room)
            put(CalendarContract.Events.DESCRIPTION, "Jadwal mengajar")
            put(CalendarContract.Events.DTSTART, startMs)
            put(CalendarContract.Events.DTEND, startMs + durationMs)
            put(CalendarContract.Events.EVENT_TIMEZONE, TimeZone.getDefault().id)
            put(CalendarContract.Events.RRULE, rrule)
        }
        try {
            val inserted = contentResolver.insert(CalendarContract.Events.CONTENT_URI, values)
            val eventId = inserted?.lastPathSegment?.toLongOrNull()
            if (withReminder && eventId != null) {
                try {
                    val reminderValues = ContentValues().apply {
                        put(CalendarContract.Reminders.EVENT_ID, eventId)
                        put(CalendarContract.Reminders.METHOD, CalendarContract.Reminders.METHOD_ALERT)
                        put(CalendarContract.Reminders.MINUTES, 10)
                    }
                    contentResolver.insert(CalendarContract.Reminders.CONTENT_URI, reminderValues)
                } catch (_: Exception) {
                    // reminder gagal tidak menggagalkan penyimpanan acara
                }
            }
            Toast.makeText(this, "Jadwal mengajar tersimpan · $count pertemuan", Toast.LENGTH_LONG).show()
            buildCalGrid()
            refreshCalAgenda()
            refreshCalUpcoming()
        } catch (_: SecurityException) {
            Toast.makeText(this, "Izin menulis kalender tidak diberikan", Toast.LENGTH_LONG).show()
        } catch (_: Exception) {
            Toast.makeText(this, "Gagal menyimpan jadwal mengajar", Toast.LENGTH_LONG).show()
        }
    }

    private fun installCalSwipe() {
        val card = findViewById<View>(R.id.calCard)
        card.setOnTouchListener { _, ev ->
            when (ev.actionMasked) {
                MotionEvent.ACTION_DOWN -> { calSwipeDownX = ev.rawX; calSwipeDownY = ev.rawY }
                MotionEvent.ACTION_UP -> {
                    val dx = ev.rawX - calSwipeDownX
                    val dy = ev.rawY - calSwipeDownY
                    if (kotlin.math.abs(dx) > dp(48) && kotlin.math.abs(dx) > kotlin.math.abs(dy) * 1.6f) {
                        shiftCalMonth(if (dx < 0) 1 else -1) // gesek kiri = bulan berikutnya
                    }
                }
            }
            false // jangan telan event — ketukan ke sel tanggal tetap berfungsi
        }
    }

    private fun showCalMonthPicker() {
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(16), dp(18), dp(12))
        }
        container.addView(TextView(this).apply {
            text = "Pilih bulan"
            textSize = 16f
            setTypeface(nunitoBold())
            setTextColor(Color.parseColor("#2B2F36"))
            setPadding(dp(2), 0, 0, dp(10))
        })
        val dialogRef = arrayOfNulls<android.app.Dialog>(1)
        for (rowIdx in 0 until 3) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                ).apply { if (rowIdx > 0) topMargin = dp(10) }
            }
            for (col in 0 until 4) {
                val idx = rowIdx * 4 + col
                val btn = TextView(this).apply {
                    text = calMonthShort[idx]
                    gravity = Gravity.CENTER
                    setPadding(dp(6), dp(12), dp(6), dp(12))
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                        if (col < 3) marginEnd = dp(8)
                    }
                    background = raisedHaloOrFallback(21.6f, false, 6f, R.drawable.jw_pill_raised_selector)
                    setLayerType(View.LAYER_TYPE_SOFTWARE, null)
                    setTextColor(if (idx == calShownMonth) 0xFFF97316.toInt() else 0xFF3A3F4A.toInt())
                    textSize = 12.5f
                    setTypeface(nunitoBold())
                    isClickable = true
                    setOnClickListener {
                        calShownMonth = idx
                        buildCalGrid()
                        dialogRef[0]?.dismiss()
                    }
                }
                row.addView(btn)
            }
            container.addView(row)
        }
        dialogRef[0] = showNeoDialog(null, view = container, positiveText = null, negativeText = null)
    }

    private fun showCalYearPicker() {
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(16), dp(20), dp(12))
        }
        container.addView(TextView(this).apply {
            text = "Pilih tahun"
            textSize = 16f
            setTypeface(nunitoBold())
            setTextColor(Color.parseColor("#2B2F36"))
            setPadding(dp(2), 0, 0, dp(10))
        })
        val scroll = ScrollView(this).apply { isVerticalScrollBarEnabled = false }
        val listCol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val dialogRef = arrayOfNulls<android.app.Dialog>(1)
        val thisYear = Calendar.getInstance().get(Calendar.YEAR)
        for (year in (thisYear - 60)..(thisYear + 20)) {
            val rowYear = year
            val btn = TextView(this).apply {
                text = year.toString()
                gravity = Gravity.CENTER
                setPadding(dp(10), dp(13), dp(10), dp(13))
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                ).apply { if (year > thisYear - 60) topMargin = dp(6) }
                background = raisedHaloOrFallback(21.6f, false, 6f, R.drawable.jw_pill_raised_selector)
                setLayerType(View.LAYER_TYPE_SOFTWARE, null)
                setTextColor(if (year == calShownYear) 0xFFF97316.toInt() else 0xFF3A3F4A.toInt())
                textSize = 13.5f
                setTypeface(nunitoBold())
                isClickable = true
                setOnClickListener {
                    calShownYear = rowYear
                    buildCalGrid()
                    dialogRef[0]?.dismiss()
                }
            }
            listCol.addView(btn)
        }
        scroll.addView(listCol)
        container.addView(scroll)
        dialogRef[0] = showNeoDialog(null, view = container, positiveText = null, negativeText = null)
    }

    private fun openCal() {
        if (calOpen) return
        recordAppOpen("cal")
        calOpen = true
        syncPagerGestureEnabled()
        positionCalTop()
        refreshCalUpcoming()
        refreshCalTodo()
        if (calSelectedKey.isEmpty()) calSelectedKey = calKeyOf(System.currentTimeMillis())
        buildCalGrid()
        calScreen.visibility = View.VISIBLE
        calScreen.post {
            calScreen.translationY = calScreen.height.toFloat()
            calScreen.alpha = 0.9f
            calScreen.animate()
                .translationY(0f)
                .alpha(1f)
                .setDuration(340)
                .setInterpolator(DecelerateInterpolator(1.4f))
                .start()
        }
    }

    private fun closeCal() {
        if (!calOpen) return
        calOpen = false
        syncPagerGestureEnabled()
        calScreen.animate()
            .translationY(calScreen.height.toFloat())
            .alpha(0.9f)
            .setDuration(240)
            .setInterpolator(AccelerateInterpolator(1.3f))
            .withEndAction { calScreen.visibility = View.GONE }
            .start()
    }

    // ===== GTcon (aplikasi bawaan) =====
    private var iconsGridBuilt = false
    private var iconsQuery = ""
    private var iconsSuggestSuppressed = false

    /**
     * Kisi ikon GTcon — tata letak IDENTIK halaman App Drawer:
     * baris dari atas (paddingTop mm(2f)), sel + spacer bobot (flush tepi
     * kiri-kanan), kolom tetap 5 (kapasitas 5 x 10 = 50 ikon/baris seperti
     * drawer 5x10), tanpa label, tile = SoftTileView 47.25dp (radius 2mm,
     * dual-shadow cembung) + glif 75% — persis tombol Super App.
     * Sumber: IconsCatalog (modul :icons).
     */
    private fun buildIconsModuleGrid() {
        if (iconsGridBuilt) return
        iconsGridBuilt = true
        rebuildIconsGrid(iconsQuery)
    }

    /** Bangun ulang kisi dengan filter opsional (search bar GTcon — hanya mencari ikon di dalam GTcon). */
    private fun rebuildIconsGrid(query: String) {
        iconsQuery = query
        val grid = findViewById<LinearLayout>(R.id.iconsModuleGrid) ?: return
        val empty = findViewById<TextView>(R.id.iconsModuleEmpty)
        grid.removeAllViews()
        val q = query.trim().lowercase(Locale.getDefault())
        val cols = 5
        val cells = IconsCatalog.ALL.filter { q.isEmpty() || it.label.lowercase(Locale.getDefault()).contains(q) }
        empty?.visibility = if (cells.isEmpty()) View.VISIBLE else View.GONE
        // Kolom TETAP 1/cols dengan tile di tengah (seperti halaman Super App):
        // ikon selalu berurutan dari kolom 1 — baris parsial tidak terdorong ke kanan.
        var row: LinearLayout? = null
        cells.forEachIndexed { index, entry ->
            if (index % cols == 0) {
                row = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    clipChildren = false
                    clipToPadding = false
                    // pitch baris 9,72mm (202px @1dp=3.3px) — tile 47.25dp + gap vertikal ~13.95dp
                    layoutParams = LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        mm(9.72f),
                    )
                }
                grid.addView(row)
            }
            val col = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                clipChildren = false
                clipToPadding = false
                layoutParams = LinearLayout.LayoutParams(
                    0,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    1f,
                )
            }
            val cell = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                clipChildren = false
                clipToPadding = false
                isClickable = true
                isFocusable = true
                background = rippleBackground()
                setPadding(mm(0.4f), mm(0.35f), mm(0.4f), mm(0.35f))
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                )
                contentDescription = if (pendingIconChangePkg != null) "Pakai ikon ${entry.label}" else entry.label
                setOnClickListener { Haptics.tap(this)
                    onIconsIconTapped(entry)
                }
            }
            cell.addView(SoftTileView(this, iconRes = entry.res).apply {
                glyphScale = 0.75f
                contentDescription = entry.label
            })
            col.addView(cell)
            row?.addView(col)
        }
        // isi sisa kolom pada baris terakhir dengan slot kosong agar alignment kolom tetap
        val rem = cells.size % cols
        if (cells.isNotEmpty() && rem != 0) {
            for (i in rem until cols) {
                row?.addView(View(this).apply {
                    layoutParams = LinearLayout.LayoutParams(0, 1, 1f)
                })
            }
        }
    }

    /** Search bar GTcon: filter langsung kisi ikon di dalam GTcon (bukan pencarian aplikasi). */
    private fun installIconsSearchFilter() {
        val input = findViewById<EditText>(R.id.iconsSearch) ?: return
        input.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, st: Int, c: Int, a: Int) {}
            override fun onTextChanged(s: CharSequence?, st: Int, b: Int, c: Int) {}
            override fun afterTextChanged(s: android.text.Editable?) {
                val q = s?.toString().orEmpty()
                try {
                    findViewById<View>(R.id.iconsSearchClear).visibility =
                        if (q.isEmpty()) View.GONE else View.VISIBLE
                } catch (_: Exception) {
                }
                rebuildIconsGrid(q)
                updateIconsSuggest(q)
            }
        })
        input.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                try {
                    val imm = getSystemService(INPUT_METHOD_SERVICE) as android.view.inputmethod.InputMethodManager
                    imm.hideSoftInputFromWindow(input.windowToken, 0)
                } catch (_: Exception) {
                }
                true
            } else {
                false
            }
        }
        findViewById<View>(R.id.iconsSearchClear).setOnClickListener { Haptics.tap(this)
            input.text?.clear()
        }
    }

    /** Autocomplete vertikal GTcon: satu baris per hasil (ikon + nama); ketuk = terapkan teks (filter). */
    private fun updateIconsSuggest(query: String) {
        val scroll = try { findViewById<android.widget.ScrollView>(R.id.iconsSuggestScroll) } catch (_: Exception) { null } ?: return
        val list = findViewById<LinearLayout>(R.id.iconsSuggestList) ?: return
        list.removeAllViews()
        val q = query.trim().lowercase(Locale.getDefault())
        if (q.isEmpty() || iconsSuggestSuppressed) {
            scroll.visibility = View.GONE
            iconsSuggestSuppressed = false
            return
        }
        val matches = IconsCatalog.ALL.filter { it.label.lowercase(Locale.getDefault()).contains(q) }.take(8)
        if (matches.isEmpty()) {
            scroll.visibility = View.GONE
            return
        }
        if (list.background == null) {
            list.background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                setColor(Color.parseColor("#F2F3F7"))
                cornerRadius = mm(3.2f).toFloat()
            }
            list.elevation = dp(8).toFloat()
        }
        for (entry in matches) {
            val rowV = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                isClickable = true
                isFocusable = true
                background = rippleBackground()
                setPadding(mm(0.8f), mm(0.5f), mm(0.8f), mm(0.5f))
                clipChildren = false
                clipToPadding = false
                contentDescription = "Terapkan pencarian ${entry.label}"
                setOnClickListener { Haptics.tap(this)
                    iconsSuggestSuppressed = true
                    val input = findViewById<EditText>(R.id.iconsSearch)
                    input?.setText(entry.label)
                    input?.setSelection(entry.label.length)
                    try {
                        val imm = getSystemService(INPUT_METHOD_SERVICE) as android.view.inputmethod.InputMethodManager
                        input?.let { imm.hideSoftInputFromWindow(it.windowToken, 0) }
                    } catch (_: Exception) {
                    }
                    scroll.visibility = View.GONE
                }
            }
            rowV.addView(ImageView(this).apply {
                setImageResource(entry.res)
                layoutParams = LinearLayout.LayoutParams(mm(8.2f), mm(8.2f)).apply { marginEnd = mm(2.2f) }
            })
            rowV.addView(TextView(this).apply {
                text = entry.label
                setTextColor(Color.parseColor("#2B2F36"))
                textSize = 14.5f
            })
            list.addView(rowV)
        }
        scroll.visibility = View.VISIBLE
    }

    private fun openIconsApp() {
        if (iconsOpen) return
        recordAppOpen("icons")
        buildIconsModuleGrid()
        updateIconsPickHint()
        iconsOpen = true
        syncPagerGestureEnabled()
        iconsScreen.visibility = View.VISIBLE
        iconsScreen.post {
            iconsScreen.translationY = iconsScreen.height.toFloat()
            iconsScreen.alpha = 0.9f
            iconsScreen.animate()
                .translationY(0f)
                .alpha(1f)
                .setDuration(340)
                .setInterpolator(DecelerateInterpolator(1.4f))
                .start()
        }
    }

    private fun closeIconsApp() {
        if (!iconsOpen) return
        iconsOpen = false
        syncPagerGestureEnabled()
        pendingIconChangePkg = null
        pendingIconChangeLabel = null
        updateIconsPickHint()
        hideIconsKeyboard()
        try { findViewById<android.widget.ScrollView>(R.id.iconsSuggestScroll).visibility = View.GONE } catch (_: Exception) {}
        iconsScreen.animate()
            .translationY(iconsScreen.height.toFloat())
            .alpha(0.9f)
            .setDuration(240)
            .setInterpolator(AccelerateInterpolator(1.3f))
            .withEndAction { iconsScreen.visibility = View.GONE }
            .start()
    }

    /**
     * Posisikan wajah jam (AnalogClockView): sisi ATAS wajah tepat 14 cm dari
     * tepi bawah layar (dihitung runtime — 1 dp = 1/160 inci = 0,15875 mm).
     * Label hari & tanggal diletakkan TEPAT DI ATAS wajah — spacer dihitung
     * dari tinggi label itu sendiri supaya tanggal menempel ke wajah.
     */
    private fun positionJamClock() {
        jamScreen.post {
            try {
                val spacer = findViewById<View>(R.id.jamTopSpacer) ?: return@post
                // jamScreen sendiri bisa GONE & belum pernah diukur saat pertama dibuka —
                // pakai tinggi parent (homeRoot, selalu ter-layout) sebagai tinggi layar.
                val h = (jamScreen.parent as? View)?.height ?: jamScreen.height
                if (h <= 0) return@post
                val pxPerMm = resources.displayMetrics.density * (160f / 25.4f)
                val container = findViewById<LinearLayout>(R.id.jamClockColumn) ?: return@post
                val padTop = container.paddingTop
                val targetTop = (h - 140f * pxPerMm).toInt()
                // label berada di antara spacer dan wajah — ukur tingginya dulu
                val wSpec = View.MeasureSpec.makeMeasureSpec(container.width, View.MeasureSpec.EXACTLY)
                val hSpec = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
                dateText.measure(wSpec, hSpec)
                val labelH = dateText.measuredHeight
                val margin = (dateText.layoutParams as? LinearLayout.LayoutParams)?.bottomMargin ?: 0
                val lp = spacer.layoutParams
                // total jarak dari atas konten ke tepi atas wajah = padTop + spacer + label + margin
                lp.height = (targetTop - padTop - labelH - margin).coerceAtLeast(dp(18))
                spacer.layoutParams = lp
            } catch (_: Exception) {
            }
        }
    }

    /**
     * Samakan posisi elemen teratas GTCal (baris chevron + pil bulan/tahun) dengan
     * elemen teratas GTclock (label hari & tanggal): keduanya memakai rumus yang sama
     * dengan positionJamClock() — tepi atas wajah jam tepat 14 cm dari tepi bawah
     * layar, label berada TEPAT DI ATASNYA. Dihitung runtime (1 dp = 0,15875 mm).
     */
    private fun positionCalTop() {
        calScreen.post {
            try {
                val h = (calScreen.parent as? View)?.height ?: calScreen.height
                if (h <= 0) return@post
                val pxPerMm = resources.displayMetrics.density * (160f / 25.4f)
                val wPx = (calScreen.parent as? View)?.width ?: calScreen.width
                if (wPx <= 0) return@post
                val wSpec = View.MeasureSpec.makeMeasureSpec(wPx, View.MeasureSpec.EXACTLY)
                val hSpec = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
                dateText.measure(wSpec, hSpec)
                val labelH = dateText.measuredHeight
                val margin = (dateText.layoutParams as? LinearLayout.LayoutParams)?.bottomMargin ?: 0
                // jarak minimum dari punch-hole kamera: tepi bawah cutout + 24dp
                val cutoutBottom = try {
                    calScreen.rootWindowInsets?.displayCutout?.boundingRects?.firstOrNull { it.top == 0 }?.bottom ?: 0
                } catch (_: Exception) { 0 }
                val minFromCutout = if (cutoutBottom > 0) cutoutBottom + dp(24) else 0
                val target = maxOf(
                    ((h - 140f * pxPerMm).toInt() - labelH - margin),
                    minFromCutout,
                    dp(28),
                )
                val col = findViewById<LinearLayout>(R.id.calContentColumn) ?: return@post
                col.setPadding(col.paddingLeft, target, col.paddingRight, col.paddingBottom)
            } catch (_: Exception) {
            }
        }
    }

    /** Baris daftar kota jam dunia: nama kota BOLD (jelas sekilas pandang) + GMT di
     *  kiri; jam HH:mm + indikator besok/kemarin di kanan. Divider diukir (engraved). */
    private fun buildWorldClockRows() {
        val container = findViewById<LinearLayout>(R.id.jamWorldList) ?: return
        if (worldRows.isNotEmpty()) return
        worldCities.forEachIndexed { index, (name, _, local) ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                minimumHeight = dp(48)
            }
            val left = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }
            val city = TextView(this).apply {
                text = name
                setIncludeFontPadding(false)
                setTextColor(Color.parseColor("#2B2F36"))
                textSize = 13.5f
                typeface = nunitoBold()
                letterSpacing = 0.01f
            }
            val gmt = TextView(this).apply {
                setIncludeFontPadding(false)
                textSize = 9f
                typeface = nunitoMedium()
                letterSpacing = 0.04f
                setPadding(0, dp(1), 0, 0)
            }
            engrave(gmt, Color.parseColor("#5F636A"), Color.argb(230, 255, 255, 255), 0.8f, 1.05f)
            left.addView(city)
            left.addView(gmt)
            val right = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.END
            }
            val time = TextView(this).apply {
                setIncludeFontPadding(false)
                setTextColor(Color.parseColor("#2B2F36"))
                textSize = 15f
                typeface = nunitoBold()
                letterSpacing = 0.02f
            }
            val day = TextView(this).apply {
                setIncludeFontPadding(false)
                textSize = 9f
                typeface = nunitoMedium()
                letterSpacing = 0.04f
                gravity = Gravity.END
                minHeight = dp(13)
                setPadding(0, dp(1), 0, 0)
            }
            engrave(day, Color.parseColor("#5F636A"), Color.argb(230, 255, 255, 255), 0.8f, 1.05f)
            right.addView(time)
            right.addView(day)
            row.addView(left)
            row.addView(right)
            row.contentDescription = name
            container.addView(row)
            if (index < worldCities.size - 1) {
                // Divider terukir: garis gelap di atas garis putih
                container.addView(View(this).apply {
                    layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(1)).apply {
                        marginStart = dp(0)
                        marginEnd = dp(0)
                    }
                    setBackgroundColor(Color.argb(26, 43, 47, 54))
                })
                container.addView(View(this).apply {
                    layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(1)).apply {
                        marginStart = dp(0)
                        marginEnd = dp(0)
                    }
                    setBackgroundColor(Color.argb(140, 255, 255, 255))
                })
            }
            worldRows.add(Triple(gmt, time, day))
        }
        refreshWorldClock()
    }

    private fun refreshWorldClock() {
        if (worldRows.isEmpty()) return
        val nowMs = System.currentTimeMillis()
        val here = Calendar.getInstance()
        val dHere = here.get(Calendar.YEAR) * 10000 + here.get(Calendar.DAY_OF_YEAR)
        worldRows.forEachIndexed { i, (gmtView, timeView, dayView) ->
            val (_, tzId, local) = worldCities[i]
            val tz = TimeZone.getTimeZone(tzId)
            val there = Calendar.getInstance(tz)
            worldTimeFormat.timeZone = tz
            timeView.text = worldTimeFormat.format(there.time)
            val offMin = tz.getOffset(nowMs) / 60000
            val sign = if (offMin >= 0) "+" else "-"
            val absMin = kotlin.math.abs(offMin)
            val gmt = "GMT" + sign + (absMin / 60) + if (absMin % 60 == 0) "" else ":%02d".format(absMin % 60)
            gmtView.text = gmt + if (local) " · lokal" else ""
            val dThere = there.get(Calendar.YEAR) * 10000 + there.get(Calendar.DAY_OF_YEAR)
            dayView.text = when {
                dThere > dHere -> "besok"
                dThere < dHere -> "kemarin"
                else -> ""
            }
        }
    }

    /** Glyph datar monokrom (seperti referensi tab bar); warna via tint: aktif oranye #F97316, idle slate. */
    private val jamToolGlyphBase = intArrayOf(
        R.drawable.ic_world_clock, R.drawable.ic_alarm, R.drawable.ic_timer, R.drawable.ic_stopwatch,
    )
    private var activeJamTool = 0

    private val jamToolIds = listOf(R.id.jamToolWorld, R.id.jamToolAlarm, R.id.jamToolTimer, R.id.jamToolStopwatch)

    /** Pusat knob selalu sesumbu dengan glyph: kembalikan translationX knob (relatif posisinya
     *  sekarang) yang memindahkan pusatnya ke pusat glyph alat [index]. Diukur dari layout
     *  aktual — bukan aritmetika slot — sehingga selalu sejajar di kerapatan layar mana pun. */
    private fun knobTranslationFor(index: Int): Float {
        val base = findViewById<View>(jamToolIds[0]) ?: return 0f
        val target = findViewById<View>(jamToolIds[index]) ?: return 0f
        val baseCenter = base.left + base.width / 2f
        val targetCenter = target.left + target.width / 2f
        // translation diukur dari posisi dasar (marginStart = sesumbu glyph pertama), jadi absolut
        return targetCenter - baseCenter
    }

    /** Alat aktif toolbar GTclock: knob digeser sesumbu ikon (toggle), glyph aktif oranye #F97316,
     *  konten: jam dunia = daftar kota; Alarm = panel pengaturan alarm; Stopwatch = panel stopwatch. */
    private fun setActiveJamTool(index: Int, animate: Boolean = true) {
        activeJamTool = index
        val knob = findViewById<View>(R.id.jamToolKnob) ?: return
        // Ukur setelah layout agar posisi tengah glyph akurat (termasuk setelah rotasi/ubahan kerapatan)
        knob.post {
            val target = knobTranslationFor(index)
            if (animate) {
                knob.animate().translationX(target)
                    .setDuration(240L)
                    .setInterpolator(DecelerateInterpolator(1.6f))
                    .start()
            } else {
                knob.translationX = target
            }
        }
        jamToolIds.forEachIndexed { i, id ->
            val icon = findViewById<ImageView>(id) ?: return@forEachIndexed
            icon.setImageResource(jamToolGlyphBase[i])
            icon.setColorFilter(
                if (i == index) 0xFFF97316.toInt() else 0xFF6A7284.toInt(),
                PorterDuff.Mode.SRC_IN,
            )
        }
        val world = findViewById<View>(R.id.jamWorldList)
        val placeholder = findViewById<TextView>(R.id.jamToolPlaceholder)
        val timerPanel = findViewById<View>(R.id.jamTimerPanel)
        val alarmPanel = findViewById<View>(R.id.jamAlarmPanel)
        val stopwatchPanel = findViewById<View>(R.id.jamStopwatchPanel)
        world?.visibility = View.GONE
        placeholder?.visibility = View.GONE
        timerPanel?.visibility = View.GONE
        alarmPanel?.visibility = View.GONE
        stopwatchPanel?.visibility = View.GONE
        // Wajah jam: normal, HUD countdown (alat timer), atau HUD stopwatch (alat stopwatch)
        findViewById<AnalogClockView>(R.id.analogClock)?.let { clock ->
            when (index) {
                2 -> {
                    clock.setStopwatchHud(false, false, 0L)
                    applyJamTimerHud(clock)
                }
                3 -> {
                    clock.setTimerHud(false, 5L * 60_000L, 0L, 0L)
                    applyJamStopwatchHud(clock)
                }
                else -> {
                    clock.setTimerHud(false, 5L * 60_000L, 0L, 0L)
                    clock.setStopwatchHud(false, false, 0L)
                }
            }
        }
        when (index) {
            0 -> world?.visibility = View.VISIBLE
            1 -> {
                alarmPanel?.visibility = View.VISIBLE
                closeAlarmEditor()
                refreshAlarmList()
            }
            2 -> timerPanel?.visibility = View.VISIBLE
            else -> {
                stopwatchPanel?.visibility = View.VISIBLE
                refreshStopwatchUi()
                ensureStopwatchTicker()
            }
        }
        refreshJamTimerUi()
    }

    // ---------------- Alarm GTclock (daftar + pengaturan) ----------------

    /** Id alarm yang sedang dibuka di editor; null = belum ada editor (mode daftar). */
    private var alarmEditorId: Long? = null

    /** Baris/hari chip: id tampilan -> bit Calendar. */
    private val alarmDayChips = linkedMapOf(
        R.id.jamAlarmDayMon to Calendar.MONDAY,
        R.id.jamAlarmDayTue to Calendar.TUESDAY,
        R.id.jamAlarmDayWed to Calendar.WEDNESDAY,
        R.id.jamAlarmDayThu to Calendar.THURSDAY,
        R.id.jamAlarmDayFri to Calendar.FRIDAY,
        R.id.jamAlarmDaySat to Calendar.SATURDAY,
        R.id.jamAlarmDaySun to Calendar.SUNDAY,
    )

    private fun dayBit(calDay: Int): Int = 1 shl (calDay - 1)

    /** Ringkasan “Berbunyi hari ini/besok/...” untuk toast setelah simpan alarm. */
    private fun alarmNextLabel(hour: Int, minute: Int, repeatMask: Int): String {
        val at = JamScheduler.nextAlarmTriggerAt(hour, minute, repeatMask)
        if (at == 0L) return "Sekali — waktunya sudah lewat"
        val now = Calendar.getInstance()
        val target = Calendar.getInstance().apply { timeInMillis = at }
        val sameDay = now.get(Calendar.YEAR) == target.get(Calendar.YEAR) &&
            now.get(Calendar.DAY_OF_YEAR) == target.get(Calendar.DAY_OF_YEAR)
        val tomorrow = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, 1) }
        val isTomorrow = tomorrow.get(Calendar.YEAR) == target.get(Calendar.YEAR) &&
            tomorrow.get(Calendar.DAY_OF_YEAR) == target.get(Calendar.DAY_OF_YEAR)
        val day = when {
            sameDay -> "hari ini"
            isTomorrow -> "besok"
            else -> target.getDisplayName(Calendar.DAY_OF_WEEK, Calendar.LONG, java.util.Locale("id", "ID")) ?: ""
        }
        return String.format(java.util.Locale.ROOT, "Berbunyi %s pukul %02d.%02d", day, hour, minute)
    }

    /** Warna & teks chip hari sesuai bit mask. */
    private fun paintAlarmDayChips(repeatMask: Int) {
        for ((viewId, calDay) in alarmDayChips) {
            val on = repeatMask and dayBit(calDay) != 0
            findViewById<TextView>(viewId)?.apply {
                if (on) {
                    setBackgroundResource(R.drawable.jw_day_on) // aktif = cekung + teks oranye
                } else {
                    background = raisedHaloOrFallback(0f, true, 5f, R.drawable.jw_day_off)
                    setLayerType(View.LAYER_TYPE_SOFTWARE, null)
                }
                setTextColor(Color.parseColor(if (on) "#F97316" else "#6F747E"))
            }
        }
        findViewById<TextView>(R.id.jamAlarmRepeatHint)?.text =
            JamAlarmItem(0L, 0, 0, true, repeatMask).repeatSummary()
    }

    /** Editor: nilai jam/menit/mask/enabled dibaca dari working copy di prefs? Tidak —
     *  dari field lokal {@code alarmEditor...} agar belum tersimpan sampai "Simpan". */
    private var alarmEditorHour = 7
    private var alarmEditorMinute = 30
    private var alarmEditorMask = 0
    private var alarmEditorEnabled = true

    private fun refreshAlarmEditorViews() {
        findViewById<TextView>(R.id.jamAlarmHour)?.text =
            String.format(java.util.Locale.ROOT, "%02d", alarmEditorHour)
        findViewById<TextView>(R.id.jamAlarmMinute)?.text =
            String.format(java.util.Locale.ROOT, "%02d", alarmEditorMinute)
        paintAlarmDayChips(alarmEditorMask)
        findViewById<ToggleView>(R.id.jamAlarmToggle)?.let { t ->
            t.compact = true
            t.setSwitchState(alarmEditorEnabled, animate = false)
        }
    }

    private fun adjustAlarmEditor(dHour: Int = 0, dMinute: Int = 0) {
        alarmEditorHour = (alarmEditorHour + dHour).mod(24)
        alarmEditorMinute = (alarmEditorMinute + dMinute).mod(60)
        refreshAlarmEditorViews()
    }

    /** Geser VERTIKAL angka untuk menambah/mengurangi; ketuk = +1 (untuk TalkBack).
     *  Setiap 22 dp geser vertikal = 1 langkah (waktu berubah saat angka digeser). */
    private fun setDragStepListener(view: View, step: (Int) -> Unit) {
        val density = resources.displayMetrics.density
        val threshold = 22f * density
        var lastY = 0f
        var acc = 0f
        view.setOnTouchListener { v, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    lastY = event.rawY
                    acc = 0f
                    v.isPressed = true
                    // ScrollView induk tidak boleh merebut geseran vertikal pada angka
                    v.parent?.requestDisallowInterceptTouchEvent(true)
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dy = lastY - event.rawY
                    lastY = event.rawY
                    acc += dy
                    while (acc >= threshold) { step(+1); acc -= threshold }
                    while (acc <= -threshold) { step(-1); acc += threshold }
                    true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    v.isPressed = false
                    true
                }
                else -> false
            }
        }
        view.setOnClickListener { Haptics.tap(this);  step(+1) }
    }

    /** Buka layar pengaturan (daftar -> editor). null = alarm baru (default sejam dari sekarang). */
    private fun openAlarmEditor(id: Long?) {
        val existing = id?.let { JamAlarmStore.byId(this, it) }
        alarmEditorId = existing?.id
        if (existing != null) {
            alarmEditorHour = existing.hour
            alarmEditorMinute = existing.minute
            alarmEditorMask = existing.repeatMask
            alarmEditorEnabled = existing.enabled
        } else {
            val next = Calendar.getInstance().apply { add(Calendar.MINUTE, 60) }
            alarmEditorHour = next.get(Calendar.HOUR_OF_DAY)
            alarmEditorMinute = 0
            alarmEditorMask = 0 // default: tidak ada hari yang dipilih
            alarmEditorEnabled = true
        }
        findViewById<ImageView>(R.id.jamAlarmDelete)?.visibility =
            if (existing != null) View.VISIBLE else View.GONE
        findViewById<ImageView>(R.id.jamAlarmSave)?.contentDescription =
            if (existing != null) "Simpan alarm" else "Tambah alarm"
        findViewById<View>(R.id.jamAlarmListMode)?.visibility = View.GONE
        findViewById<View>(R.id.jamAlarmEditorMode)?.visibility = View.VISIBLE
        refreshAlarmEditorViews()
    }

    private fun closeAlarmEditor() {
        alarmEditorId = null
        findViewById<View>(R.id.jamAlarmEditorMode)?.visibility = View.GONE
        findViewById<View>(R.id.jamAlarmListMode)?.visibility = View.VISIBLE
        refreshAlarmList()
    }

    /** Baca daftar dari prefs, gambar ulang barisan baris. */
    private fun refreshAlarmList() {
        val list = findViewById<LinearLayout>(R.id.jamAlarmList) ?: return
        list.clipChildren = false
        list.clipToPadding = false
        val empty = findViewById<TextView>(R.id.jamAlarmEmpty)
        val scroll = findViewById<View>(R.id.jamAlarmListScroll)
        val alarms = JamAlarmStore.all(this)
        list.removeAllViews()
        for (item in alarms) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = android.view.Gravity.CENTER_VERTICAL
                clipChildren = false
                clipToPadding = false
                background = raisedHaloOrFallback(21.4f, false, 6f, R.drawable.jw_card)
                setLayerType(View.LAYER_TYPE_SOFTWARE, null)
                setPadding(dp(13), dp(10), dp(13), dp(10))
                val lp = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                )
                lp.bottomMargin = dp(10)
                layoutParams = lp
                isClickable = true
                isFocusable = true
                contentDescription = "Ubah alarm ${item.timeLabel()}"
                setOnClickListener { Haptics.tap(this);  openAlarmEditor(item.id) }
            }
            val texts = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }
            texts.addView(TextView(this).apply {
                text = item.timeLabel()
                setIncludeFontPadding(false)
                setTextColor(Color.parseColor("#2B2F36"))
                textSize = 31.5f
                typeface = nunitoBold()
                letterSpacing = 0.02f
            })
            val summary = TextView(this).apply {
                setIncludeFontPadding(false)
                text = item.repeatSummary() + if (item.enabled) "" else " · mati"
                setTextColor(Color.parseColor(if (item.enabled) "#8B909E" else "#B9BCC6"))
                textSize = 10f
                letterSpacing = 0.06f
            }
            texts.addView(summary)
            row.addView(texts)
            val toggle = ToggleView(this).apply {
                mini = true // lebih kecil: tidak menabrak label waktu di baris daftar
                setSwitchState(item.enabled, animate = false)
                contentDescription = if (item.enabled) "Matikan alarm" else "Aktifkan alarm"
                setOnSwitchListener { on ->
                    JamScheduler.setAlarmEnabled(this@MainActivity, item.id, on)
                    summary.text = item.repeatSummary() + if (on) "" else " · mati"
                    summary.setTextColor(Color.parseColor(if (on) "#8B909E" else "#B9BCC6"))
                    Toast.makeText(
                        this@MainActivity,
                        if (on) "Alarm aktif" else "Alarm dimatikan",
                        Toast.LENGTH_SHORT,
                    ).show()
                }
            }
            row.addView(toggle)
            val delete = ImageView(this).apply {
                setImageResource(R.drawable.ic_trash)
                setColorFilter(Color.parseColor("#FF9AA0AD"), android.graphics.PorterDuff.Mode.SRC_IN)
                background = raisedHaloOrFallback(0f, true, 6f, R.drawable.jw_circle_raised_selector)
                setLayerType(View.LAYER_TYPE_SOFTWARE, null)
                setPadding(dp(8), dp(8), dp(8), dp(8))
                layoutParams = LinearLayout.LayoutParams(dp(34), dp(34)).apply {
                    marginStart = dp(8)
                }
                isClickable = true
                isFocusable = true
                contentDescription = "Hapus alarm ${item.timeLabel()}"
                setOnClickListener { Haptics.tap(this); 
                    JamAlarmStore.remove(this@MainActivity, item.id)
                    JamScheduler.scheduleAllAlarms(this@MainActivity)
                    Toast.makeText(this@MainActivity, "Alarm ${item.timeLabel()} dihapus", Toast.LENGTH_SHORT).show()
                    refreshAlarmList()
                }
            }
            row.addView(delete)
            list.addView(row)
        }
        empty?.visibility = if (alarms.isEmpty()) View.VISIBLE else View.GONE
        scroll?.visibility = if (alarms.isEmpty()) View.GONE else View.VISIBLE
    }

    /** Wiring panel alarm (dipanggil sekali di onCreate). */
    private fun setupAlarmPanel() {
        findViewById<ImageView>(R.id.jamAlarmAdd)?.apply {
            background = raisedHaloOrFallback(0f, true, 6f, R.drawable.jw_circle_raised_selector)
            setLayerType(View.LAYER_TYPE_SOFTWARE, null)
            setOnClickListener { Haptics.tap(this);  openAlarmEditor(null) }
        }
        findViewById<ImageView>(R.id.jamAlarmBack)?.setOnClickListener { Haptics.tap(this);  closeAlarmEditor() }
        findViewById<ImageView>(R.id.jamAlarmDelete)?.apply {
            setOnClickListener { Haptics.tap(this); 
                alarmEditorId?.let { id ->
                    val target = JamAlarmStore.byId(this@MainActivity, id)
                    JamAlarmStore.remove(this@MainActivity, id)
                    JamScheduler.scheduleAllAlarms(this@MainActivity)
                    Toast.makeText(this@MainActivity, "Alarm ${target?.timeLabel() ?: ""} dihapus", Toast.LENGTH_SHORT).show()
                    closeAlarmEditor()
                }
            }
        }
        findViewById<ImageView>(R.id.jamAlarmSave)?.let { save ->
            installCtaPress(save)
            save.setOnClickListener { Haptics.tap(this); 
                val id = alarmEditorId
                if (id != null) {
                    val item = JamAlarmItem(id, alarmEditorHour, alarmEditorMinute, alarmEditorEnabled, alarmEditorMask)
                    JamAlarmStore.update(this, item)
                } else {
                    JamAlarmStore.add(this, alarmEditorHour, alarmEditorMinute, alarmEditorMask, alarmEditorEnabled)
                }
                JamScheduler.scheduleAllAlarms(this)
                Toast.makeText(
                    this,
                    if (alarmEditorEnabled) "Alarm tersimpan — " + alarmNextLabel(alarmEditorHour, alarmEditorMinute, alarmEditorMask) else "Alarm tersimpan — mati",
                    Toast.LENGTH_SHORT,
                ).show()
                closeAlarmEditor()
            }
        }
        findViewById<TextView>(R.id.jamAlarmHour)?.let { setDragStepListener(it) { d -> adjustAlarmEditor(dHour = d) } }
        findViewById<TextView>(R.id.jamAlarmMinute)?.let { setDragStepListener(it) { d -> adjustAlarmEditor(dMinute = d) } }
        for ((viewId, calDay) in alarmDayChips) {
            findViewById<TextView>(viewId)?.setOnClickListener { Haptics.tap(this); 
                val bit = dayBit(calDay)
                alarmEditorMask = alarmEditorMask xor bit
                refreshAlarmEditorViews()
            }
        }
        findViewById<ToggleView>(R.id.jamAlarmToggle)?.let { toggle ->
            toggle.compact = true
            toggle.setOnSwitchListener { on ->
                alarmEditorEnabled = on
                refreshAlarmEditorViews()
            }
        }
        refreshAlarmList()
    }

    // ---------------- Timer GTclock ----------------

    private val jamTimerPresetMin = intArrayOf(1, 5, 15, 30, 45, 60, 90, 120)
    private val jamTimerPresetIds = intArrayOf(
        R.id.jamTimerPreset1, R.id.jamTimerPreset5, R.id.jamTimerPreset15, R.id.jamTimerPreset30,
        R.id.jamTimerPreset45, R.id.jamTimerPreset60, R.id.jamTimerPreset90, R.id.jamTimerPreset120,
    )
    private var jamTimerDoneBuzzed = false
    private var jamTimerDoneResetPosted = false

    private fun jamTimerPrefs() = getSharedPreferences("jam_prefs", MODE_PRIVATE)

    private fun jamTimerPendingTotalMs(): Long =
        jamTimerPrefs().getLong("timer_total_ms", 5L * 60_000L).coerceIn(60_000L, 120L * 60_000L)

    /** Sinkron live activity Timer di GTland (dipanggil berkala; no-op bila island nonaktif). */
    private fun refreshTimerIsland() {
        val controller = islandController ?: return
        val state = JamScheduler.timerState(this)
        controller.setTimerState(state, JamScheduler.timerRemainingMs(this), JamScheduler.timerTotalMs(this))
    }

    /** Terapkan/perbarui HUD countdown pada wajah jam. */
    private fun applyJamTimerHud(clock: AnalogClockView) {
        val state = JamScheduler.timerState(this)
        val total = jamTimerPendingTotalMs()
        val endAt = if (state == "running") JamScheduler.timerEndAt(this) else 0L
        val paused = if (state == "running") 0L else JamScheduler.timerRemainingMs(this)
        clock.setTimerHud(true, total, endAt, paused)
    }

    /** Render angka pemilih durasi (jam:menit) dari durasi pending. */
    private fun refreshJamTimerPicker(totalMs: Long) {
        String.format(java.util.Locale.ROOT, "%02d", (totalMs / 3_600_000L).coerceIn(0, 99))
            .also { findViewById<TextView>(R.id.jamTimerHour)?.text = it }
        String.format(java.util.Locale.ROOT, "%02d", ((totalMs % 3_600_000L) / 60_000L))
            .also { findViewById<TextView>(R.id.jamTimerMinute)?.text = it }
    }

    private fun setJamTimerPending(totalMs: Long) {
        val clamped = totalMs.coerceIn(60_000L, 120L * 60_000L)
        jamTimerPrefs().edit()
            .putLong("timer_total_ms", clamped)
            .putLong("timer_paused_remaining_ms", clamped)
            .putString("timer_state", "idle")
            .putBoolean("timer_enabled", false)
            .apply()
        try { JamScheduler.cancelTimer(this) } catch (_: Exception) {}
        jamTimerDoneBuzzed = false
        jamTimerDoneResetPosted = false
        refreshJamTimerUi()
    }

    private fun jamTimerPresetPressed(minutes: Int) {
        if (JamScheduler.timerState(this) == "running") {
            Toast.makeText(this, "Jeda timer dulu untuk mengubah durasi", Toast.LENGTH_SHORT).show()
            return
        }
        setJamTimerPending(minutes * 60_000L)
    }

    /** Animasi sink scale saat CTA ditekan (identik tombol raised lain). Klik tetap menyala. */
    private fun installCtaPress(v: View) {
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

    private fun jamTimerBuzzOnce() {
        if (jamTimerDoneBuzzed) return
        jamTimerDoneBuzzed = true
        try {
            val vib = if (android.os.Build.VERSION.SDK_INT >= 31) {
                (getSystemService(android.content.Context.VIBRATOR_MANAGER_SERVICE) as? android.os.VibratorManager)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                getSystemService(android.content.Context.VIBRATOR_SERVICE) as? android.os.Vibrator
            }
            if (vib != null && vib.hasVibrator()) {
                if (android.os.Build.VERSION.SDK_INT >= 26) {
                    vib.vibrate(android.os.VibrationEffect.createWaveform(longArrayOf(0, 320, 160, 320, 160, 320), -1))
                } else {
                    @Suppress("DEPRECATION")
                    vib.vibrate(longArrayOf(0, 320, 160, 320, 160, 320), -1)
                }
            }
        } catch (_: Exception) {
        }
    }

    private fun maybeRequestTimerNotificationPermission() {
        if (android.os.Build.VERSION.SDK_INT >= 33) {
            if (checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), REQ_POST_NOTIFICATIONS)
            }
        }
    }

    private fun jamTimerStartPressed() {
        when (JamScheduler.timerState(this)) {
            "running" -> JamScheduler.pauseTimer(this)
            "paused" -> JamScheduler.resumeTimer(this)
            "done" -> { JamScheduler.resetTimer(this); jamTimerDoneBuzzed = false; jamTimerDoneResetPosted = false }
            else -> {
                maybeRequestTimerNotificationPermission()
                JamScheduler.startTimerMs(this, jamTimerPendingTotalMs())
                jamTimerDoneBuzzed = false
                jamTimerDoneResetPosted = false
            }
        }
        refreshJamTimerUi()
    }

    /** Gaya statis panel timer (sekali) + handler klik. */
    private fun setupJamTimerPanel() {
        jamTimerPresetIds.forEachIndexed { i, id ->
            findViewById<TextView>(id)?.apply {
                typeface = nunitoBold()
                paint.isFakeBoldText = true // label lebih tebal dari nunitoBold biasa
                letterSpacing = 0.02f
                background = raisedHaloOrFallback(0f, true, 5f, R.drawable.jw_circle)
                setLayerType(View.LAYER_TYPE_SOFTWARE, null)
                setOnClickListener { Haptics.tap(this);  jamTimerPresetPressed(jamTimerPresetMin[i]) }
            }
        }
        // Pemilih durasi jam:menit (pola unit waktu alarm): geser vertikal/ketuk;
        // saat timer berjalan penyesuaian diabaikan (selaras geser di HUD wajah jam)
        findViewById<TextView>(R.id.jamTimerHour)?.let { v ->
            setDragStepListener(v) { delta -> adjustJamTimerFromDrag(delta * 60, 0) }
        }
        findViewById<TextView>(R.id.jamTimerMinute)?.let { v ->
            setDragStepListener(v) { delta -> adjustJamTimerFromDrag(delta, 0) }
        }
        findViewById<ImageView>(R.id.jamTimerReset)?.apply {
            background = raisedHaloOrFallback(21.6f, false, 6f, R.drawable.jw_pill_raised_selector)
            setLayerType(View.LAYER_TYPE_SOFTWARE, null)
            installCtaPress(this)
            setOnClickListener { Haptics.tap(this);  JamScheduler.resetTimer(this@MainActivity); jamTimerDoneBuzzed = false; refreshJamTimerUi() }
        }
        findViewById<ImageView>(R.id.jamTimerStart)?.apply {
            setBackgroundResource(R.drawable.jw_start_selector)
            installCtaPress(this)
            setOnClickListener { Haptics.tap(this);  jamTimerStartPressed() }
        }
        // Geser vertikal di jendela waktu untuk mengatur durasi secara manual
        // (separuh kiri = menit, separuh kanan = detik; saat tidak berjalan)
        findViewById<AnalogClockView>(R.id.analogClock)?.onTimerAdjust = { dMinutes, dSeconds ->
            adjustJamTimerFromDrag(dMinutes, dSeconds)
        }
    }

    /** Sesuaikan durasi pending dari geser manual (menit/detik). */
    private fun adjustJamTimerFromDrag(dMinutes: Int, dSeconds: Int) {
        if (JamScheduler.timerState(this) == "running") return
        val total = jamTimerPendingTotalMs()
        val next = (total + dMinutes * 60_000L + dSeconds * 1_000L).coerceIn(60_000L, 120L * 60_000L)
        if (next == total) return
        setJamTimerPending(next)
    }

    /** Perbarui panel + indikator + HUD wajah jam dari state tersimpan (prefs). */
    private fun refreshJamTimerUi() {
        val state = JamScheduler.timerState(this)
        val total = jamTimerPendingTotalMs()

        if (activeJamTool == 2) {
            findViewById<AnalogClockView>(R.id.analogClock)?.let { applyJamTimerHud(it) }
        }

        // Status "done": getar sebentar, lalu otomatis kembali ke idle setelah 5 dtk
        if (state == "done") {
            jamTimerBuzzOnce()
            if (!jamTimerDoneResetPosted) {
                jamTimerDoneResetPosted = true
                uiHandler.postDelayed({
                    jamTimerDoneResetPosted = false
                    if (JamScheduler.timerState(this) == "done") {
                        JamScheduler.resetTimer(this)
                        jamTimerDoneBuzzed = false
                        refreshJamTimerUi()
                    }
                }, 5000L)
            }
        }

        val panel = findViewById<View>(R.id.jamTimerPanel)
        if (panel != null && panel.visibility == View.VISIBLE) {
            val editable = state != "running"
            jamTimerPresetIds.forEachIndexed { i, id ->
                val chip = findViewById<TextView>(id) ?: return@forEachIndexed
                val presetMs = jamTimerPresetMin[i] * 60_000L
                val selected = editable && total == presetMs
                if (selected) {
                    chip.setBackgroundResource(R.drawable.jw_circle_on) // terpilih = cekung + teks oranye
                } else {
                    chip.background = raisedHaloOrFallback(0f, true, 5f, R.drawable.jw_circle)
                    chip.setLayerType(View.LAYER_TYPE_SOFTWARE, null)
                }
                chip.typeface = nunitoBold()
                chip.setTextColor(if (selected) Color.parseColor("#F97316") else Color.parseColor("#2B2F36"))
                chip.alpha = if (editable) 1f else 0.55f
            }
            findViewById<View>(R.id.jamTimerPicker)?.alpha = if (editable) 1f else 0.55f
            refreshJamTimerPicker(total)
            refreshTimerIsland() // tombol play/jeda/reset menyinkronkan island seketika
            findViewById<ImageView>(R.id.jamTimerStart)?.apply {
                when (state) {
                    "running" -> {
                        setImageResource(R.drawable.ic_pause)
                        setColorFilter(0xFFF97316.toInt(), PorterDuff.Mode.SRC_IN)
                        setBackgroundResource(R.drawable.jw_pause_selector)
                        contentDescription = "Jeda timer"
                    }
                    "done" -> {
                        setImageResource(R.drawable.ic_check)
                        clearColorFilter()
                        setBackgroundResource(R.drawable.jw_start_selector)
                        contentDescription = "Timer selesai"
                    }
                    "paused" -> {
                        setImageResource(R.drawable.ic_play)
                        clearColorFilter()
                        setBackgroundResource(R.drawable.jw_start_selector)
                        contentDescription = "Lanjutkan timer"
                    }
                    else -> {
                        setImageResource(R.drawable.ic_play)
                        clearColorFilter()
                        setBackgroundResource(R.drawable.jw_start_selector)
                        contentDescription = "Mulai timer"
                    }
                }
            }
        }
    }

    // ---------------- Stopwatch GTclock ----------------

    /** Tick cepat (centidetik) — aktif hanya saat stopwatch berjalan; berhenti sendiri bila dijeda. */
    private val stopwatchTicker = object : Runnable {
        override fun run() {
            refreshStopwatchUi()
            if (JamScheduler.stopwatchRunning(this@MainActivity)) {
                uiHandler.postDelayed(this, 47L)
            }
        }
    }

    /** Pastikan tick cepat stopwatch hidup (aman dipanggil berulang). */
    private fun ensureStopwatchTicker() {
        uiHandler.removeCallbacks(stopwatchTicker)
        uiHandler.post(stopwatchTicker)
    }

    /** Format mm:ss.cc (atau h:mm:ss bila ≥ 1 jam). */
    private fun formatStopwatch(ms: Long): String {
        val clamped = ms.coerceAtLeast(0L)
        val centis = (clamped % 1000L) / 10L
        var totalSec = clamped / 1000L
        val hours = totalSec / 3600L
        totalSec %= 3600L
        val minutes = totalSec / 60L
        val seconds = totalSec % 60L
        return if (hours > 0) {
            String.format(java.util.Locale.ROOT, "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(java.util.Locale.ROOT, "%02d:%02d.%02d", minutes, seconds, centis)
        }
    }

    private var stopwatchIslandSyncMs = 0L
    private var stopwatchIslandLastState = ""

    /** Sinkron live activity Stopwatch di GTland (throttle 450 ms; paksa bila perlu). */
    private fun refreshStopwatchIsland(force: Boolean = false) {
        val controller = islandController ?: return
        val running = JamScheduler.stopwatchRunning(this)
        val elapsed = JamScheduler.stopwatchElapsedMs(this)
        val state = when {
            running -> "running"
            elapsed > 0L -> "paused"
            else -> "idle"
        }
        val now = System.currentTimeMillis()
        if (!force && now - stopwatchIslandSyncMs < 450L && state == stopwatchIslandLastState) return
        stopwatchIslandSyncMs = now
        stopwatchIslandLastState = state
        controller.setStopwatchState(state, elapsed)
    }

    /** Sidik jari daftar lap yang sedang digambar (hindari rebuild tiap tick 47 ms). */
    private var stopwatchLapsFingerprint = ""

    /** Perbarui panel + tombol + daftar putaran dari state prefs. */
    private fun refreshStopwatchUi() {
        val running = JamScheduler.stopwatchRunning(this)
        val elapsed = JamScheduler.stopwatchElapsedMs(this)
        if (findViewById<View>(R.id.jamStopwatchPanel)?.visibility == View.VISIBLE) {
            findViewById<TextView>(R.id.jamStopwatchTime)?.text = formatStopwatch(elapsed)
            findViewById<TextView>(R.id.jamStopwatchState)?.text = when {
                running -> "BERJALAN"
                elapsed > 0L -> "DIJEDA"
                else -> "SIAP"
            }
            findViewById<ImageView>(R.id.jamStopwatchToggle)?.apply {
                if (running) {
                    setImageResource(R.drawable.ic_pause)
                    // glif putih → tint oranye di atas latar inset abu (pola tombol jeda timer)
                    setColorFilter(0xFFF97316.toInt(), PorterDuff.Mode.SRC_IN)
                    setBackgroundResource(R.drawable.jw_pause_circle_selector)
                    contentDescription = "Jeda stopwatch"
                } else {
                    setImageResource(R.drawable.ic_play)
                    clearColorFilter() // glif putih di atas oranye — tanpa tint
                    setBackgroundResource(R.drawable.jw_cta_circle_selector)
                    contentDescription = if (elapsed > 0L) "Lanjutkan stopwatch" else "Mulai stopwatch"
                }
            }
            // Reset hanya muncul saat berhenti; Lap hanya aktif saat berjalan
            findViewById<View>(R.id.jamStopwatchReset)?.apply {
                val active = !running && elapsed > 0L
                alpha = if (active) 1f else 0.30f
                isEnabled = active
                isClickable = active
            }
            findViewById<View>(R.id.jamStopwatchLap)?.apply {
                alpha = if (running) 1f else 0.30f
                isEnabled = running
                isClickable = running
            }
            refreshStopwatchLaps()
        }
        if (activeJamTool == 3) {
            findViewById<AnalogClockView>(R.id.analogClock)?.let { applyJamStopwatchHud(it) }
        }
        refreshStopwatchIsland()
    }

    /** Terapkan/perbarui HUD stopwatch pada wajah jam (anchor dihitung ulang di view). */
    private fun applyJamStopwatchHud(clock: AnalogClockView) {
        clock.setStopwatchHud(true, JamScheduler.stopwatchRunning(this), JamScheduler.stopwatchElapsedMs(this))
    }

    /** Gambar ulang daftar putaran (lap terbaru di atas) — hanya saat isinya berubah.
     *  Lap tercepat = teks gelap; lap terlambat = terracotta (gaya TEN frames). */
    private fun refreshStopwatchLaps() {
        val laps = JamScheduler.stopwatchLaps(this)
        val fingerprint = laps.joinToString("|") { "${it.n}:${it.lapMs}:${it.totalMs}" }
        if (fingerprint == stopwatchLapsFingerprint) return
        stopwatchLapsFingerprint = fingerprint
        val label = findViewById<View>(R.id.jamStopwatchLapsLabel)
        val scroll = findViewById<View>(R.id.jamStopwatchLapsScroll)
        val container = findViewById<LinearLayout>(R.id.jamStopwatchLaps)
        label?.visibility = if (laps.isEmpty()) View.GONE else View.VISIBLE
        scroll?.visibility = if (laps.isEmpty()) View.GONE else View.VISIBLE
        container?.removeAllViews()
        if (container == null || laps.isEmpty()) return
        val markBest = laps.size >= 2
        val fastest = laps.minOf { it.lapMs }
        val slowest = laps.maxOf { it.lapMs }
        for (lap in laps.asReversed()) {
            val isFastest = markBest && lap.lapMs == fastest
            val isSlowest = markBest && lap.lapMs == slowest
            val lapColor = when {
                isFastest -> "#141519"  // tercepat = hitam
                isSlowest -> "#B5765F"  // terlambat = terracotta
                else -> "#2B2F36"
            }
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = android.view.Gravity.CENTER_VERTICAL
                background = raisedHaloOrFallback(21.4f, false, 6f, R.drawable.jw_card)
                setLayerType(View.LAYER_TYPE_SOFTWARE, null)
                setPadding(dp(13), dp(9), dp(13), dp(9))
                val lp = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                )
                lp.bottomMargin = dp(10)
                layoutParams = lp
                contentDescription = "Putaran ${lap.n}, ${formatStopwatch(lap.lapMs)}"
            }
            row.addView(TextView(this).apply {
                setIncludeFontPadding(false)
                text = "PUTARAN ${lap.n}"
                setTextColor(Color.parseColor("#8B909E"))
                textSize = 9f
                typeface = nunitoBold()
                letterSpacing = 0.1f
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            })
            row.addView(TextView(this).apply {
                setIncludeFontPadding(false)
                text = formatStopwatch(lap.lapMs)
                setTextColor(Color.parseColor(lapColor))
                textSize = 13.5f
                typeface = nunitoBold()
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.25f)
            })
            row.addView(TextView(this).apply {
                setIncludeFontPadding(false)
                text = formatStopwatch(lap.totalMs)
                setTextColor(Color.parseColor("#8B909E"))
                textSize = 10f
                gravity = android.view.Gravity.END
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.25f)
            })
            container.addView(row)
        }
    }

    private fun stopwatchBuzz(view: View?) {
        view?.performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP)
    }

    private fun stopwatchTogglePressed() {
        JamScheduler.toggleStopwatch(this)
        stopwatchBuzz(findViewById(R.id.jamStopwatchToggle))
        refreshStopwatchUi()
        refreshStopwatchIsland(force = true)
        ensureStopwatchTicker()
    }

    private fun stopwatchResetPressed() {
        if (JamScheduler.stopwatchRunning(this)) return // Reset hanya saat berhenti
        if (JamScheduler.stopwatchElapsedMs(this) <= 0L) return
        JamScheduler.resetStopwatch(this)
        stopwatchBuzz(findViewById(R.id.jamStopwatchReset))
        refreshStopwatchUi()
        refreshStopwatchIsland(force = true)
    }

    private fun stopwatchLapPressed() {
        if (!JamScheduler.stopwatchRunning(this)) return // Lap hanya saat berjalan
        val lap = JamScheduler.addStopwatchLap(this)
        if (lap != null) {
            stopwatchBuzz(findViewById(R.id.jamStopwatchLap))
            refreshStopwatchUi()
        }
    }

    /** Wiring panel stopwatch (dipanggil sekali di onCreate). */
    private fun setupJamStopwatchPanel() {
        // 3 tombol di atas HUD stopwatch (pusher kiri = Reset, mahkota = Mulai/Jeda, pusher kanan = Lap)
        findViewById<AnalogClockView>(R.id.analogClock)?.onStopwatchChromeButton = { which ->
            when (which) {
                0 -> stopwatchResetPressed()
                1 -> stopwatchTogglePressed()
                2 -> stopwatchLapPressed()
            }
        }
        findViewById<ImageView>(R.id.jamStopwatchToggle)?.apply {
            setBackgroundResource(R.drawable.jw_cta_circle_selector)
            installCtaPress(this)
            setOnClickListener { Haptics.tap(this);  stopwatchTogglePressed() }
        }
        findViewById<ImageView>(R.id.jamStopwatchReset)?.apply {
            background = raisedHaloOrFallback(0f, true, 6f, R.drawable.jw_circle_raised_selector)
            setLayerType(View.LAYER_TYPE_SOFTWARE, null)
            installCtaPress(this)
            setOnClickListener { Haptics.tap(this);  stopwatchResetPressed() }
        }
        findViewById<ImageView>(R.id.jamStopwatchLap)?.apply {
            background = raisedHaloOrFallback(0f, true, 6f, R.drawable.jw_circle_raised_selector)
            setLayerType(View.LAYER_TYPE_SOFTWARE, null)
            installCtaPress(this)
            setOnClickListener { Haptics.tap(this);  stopwatchLapPressed() }
        }
    }

    private fun updateDigitalTime() {
        val now = Calendar.getInstance().time
        dateText.text = dateFormat.format(now).replaceFirstChar { it.uppercase(Locale("id", "ID")) }
    }

    @Suppress("DEPRECATION")
    override fun onBackPressed() {
        // Daftar saran GTcon terbuka: back = tutup daftar saran (bukan menutup layar)
        val igSuggest = try { findViewById<android.widget.ScrollView>(R.id.iconsSuggestScroll) } catch (_: Exception) { null }
        if (igSuggest != null && igSuggest.visibility == View.VISIBLE) {
            igSuggest.visibility = View.GONE
            return
        }
        // Jika kursor di searchbar GTcon: back = lepaskan fokus (bukan menutup layar)
        val iconsInput = findViewById<EditText>(R.id.iconsSearch)
        if (iconsInput.hasFocus()) {
            iconsInput.clearFocus()
            try {
                val imm = getSystemService(INPUT_METHOD_SERVICE) as android.view.inputmethod.InputMethodManager
                imm.hideSoftInputFromWindow(iconsInput.windowToken, 0)
            } catch (_: Exception) {
            }
            return
        }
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
            voiceActive -> stopVoiceSession()
            jamOpen -> closeJam()
            iconsOpen -> closeIconsApp()
            calOpen -> closeCal()
            settingsOpen -> closeSettings()
            superAppOpen -> closeSuperApp()
            else -> super.onBackPressed()
        }
    }

    override fun onDestroy() {
        uiHandler.removeCallbacks(clockTicker)
        uiHandler.removeCallbacks(stopwatchTicker)
        discardVoiceMatchCapture()
        dismissVoiceMatchTraining()
        removeEyeOverlay()
        smartEdge?.destroy()
        SmartEdgeController.instance = null
        smartEdge = null
        islandController?.destroy()
        IslandController.instance = null
        islandController = null
        try {
            speechRecognizer?.cancel()
            speechRecognizer?.destroy()
        } catch (_: Exception) {
        }
        speechRecognizer = null
        try {
            tts?.stop()
            tts?.shutdown()
        } catch (_: Exception) {
        }
        tts = null
        ttsReady = false
        super.onDestroy()
    }

    companion object {
        const val REQ_DEFAULT_HOME = 7702
        const val REQ_RECORD_AUDIO = 7703
        const val EXTRA_START_VOICE = "extra_start_voice"
        const val EXTRA_OPEN_SETTINGS_TAB = "extra_open_settings_tab"
        const val REQ_T9_MIC = 7704
        const val REQ_POST_NOTIFICATIONS = 7705
        const val REQ_READ_CALENDAR = 7706
        const val REQ_WRITE_CALENDAR = 7707
        private const val VM_RECORD_MS = 2300L
    }

    private fun bringLauncherToFront() {
        try {
            startActivity(
                Intent(this, MainActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT),
            )
        } catch (_: Exception) {
        }
    }

    private fun mm(value: Float): Int =
        (value * 6.3f * resources.displayMetrics.density).toInt()

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

}
