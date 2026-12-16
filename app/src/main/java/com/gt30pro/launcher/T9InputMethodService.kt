package com.gt30pro.launcher

import android.content.Context
import android.content.Intent
import android.inputmethodservice.InputMethodService
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.KeyEvent
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.util.TypedValue
import android.widget.FrameLayout
import android.widget.GridLayout
import android.widget.LinearLayout
import android.widget.TextView
import kotlin.math.abs

/**
 * GTboard — keyboard GT-30PRO (v1.119).
 *
 * Tata letak 10-key retro mengikuti foto referensi: bodi aluminium perak,
 * baki hitam, layar hitam dengan 2–3 saran kata Bahasa Indonesia (maks 2 baris,
 * font kecil) dan status mic, tombol voice oranye (bingkai + pil), tuts putih
 * gading dengan lingkaran timbul. Font Montserrat (OFL).
 *
 * Gestur tuts (ambang gesek ~18dp, bisa dikalibrasi di Setelan):
 * - Tuts 2–9 (3 huruf, mis. 2=ABC): gesek KIRI = huruf 1, KETUK = huruf tengah,
 *   gesek KANAN = huruf terakhir, gesek ATAS / TAHAN = angka, gesek BAWAH = kapital huruf tengah.
 * - Tuts 7 & 9 (4 huruf): KIRI = 1 (P/W), KETUK = 3 (R/Y), KETUK 2x = 2 (Q/X),
 *   KANAN = 4 (S/Z), ATAS/TAHAN = angka.
 * - Tuts 1: kiri = '.', ketuk = ',', ketuk 2x = '?', kanan = '!', atas/tahan = '1'.
 * - Tuts 0: ketuk = spasi, ketuk 2x = Enter/baris baru, kiri/kanan = '+', atas/tahan = '0'.
 * - Tuts *: ketuk = panel Simbol, ketuk 2x / gesek atas = panel Emoji,
 *   gesek kiri/kanan = ganti kata saran (mode predik), ketuk saat panel terbuka = kembali,
 *   tahan = menu cepat (Setelan / Satu tangan / Bahasa dikte).
 * - Tuts #: ketuk = Shift 1 huruf, ketuk 2x = Caps Lock, gesek atas = kunci mode 123,
 *   tahan 1 detik = Setelan keyboard.
 * - ⌫: ketuk = hapus 1 karakter, gesek kiri = hapus kata, tahan = hapus berulang.
 * - Tombol oranye: ketuk = mulai/stop voice typing, tahan = push-to-talk (lepas = kirim).
 *   Selama mendengarkan layar menampilkan gelombang suara (amplitudo mikrofon);
 *   setelah selesai, kata yang tertangkap ditampilkan di layar ±6 detik.
 * - NAV: seret = trackpad kursor (tahan Shift otomatis saat mode pilih), ketuk = masuk/keluar
 *   mode pilih, ketuk 2x = pilih kata.
 * - Layar hitam: gesek bawah = laci aksi cepat (Setelan / Clipboard / Ganti keyboard).
 *
 * Kamus: Bahasa Indonesia saja (wordfreq, CC BY-SA) — lihat T9Dictionary.kt.
 */
class T9InputMethodService : InputMethodService() {

    companion object {
        const val T9_PREFS = "t9_prefs"
        const val KEY_VOICE_BUTTON = "voice_button"
        const val KEY_SUGGESTIONS = "suggestions"
        const val KEY_AUTO_CAPS = "auto_caps"
        const val KEY_HAPTIC = "haptic"
        const val KEY_KEYCLICK = "key_click"
        const val KEY_FLIP = "flip_layout"
        const val KEY_ONE_HAND = "one_hand" // 0 nonaktif, 1 kiri, 2 kanan
        const val KEY_SWIPE_SLOP_DP = "swipe_slop_dp"
        const val NAV_REPEAT_MS = 45L
        const val NAV_REPEAT_DELAY_MS = 400L
        const val KEY_DOUBLE_TAP_MS = "double_tap_ms"
        const val KEY_DICTATION_LANG = "dictation_lang"
        const val KEY_VOICE_AUTO_COMMIT = "voice_auto_commit"
        const val KEY_VOICE_AUTO_COMMIT_SEC = "voice_auto_commit_sec"
        const val KEY_VOICE_MODE = "voice_mode" // 0 huruf (ABC), 1 angka (123), 2 simbol (Sym)
        const val KEY_LAYOUT_MODE = "layout_mode" // 0 = T9 (10-key), 1 = QWERTY

/** Tuts huruf QWERTY (halaman huruf): huruf kecil -> id view. */
        private val QWERTY_LETTER_IDS: List<Pair<Char, Int>> = listOf(
            'q' to R.id.qwLQ, 'w' to R.id.qwLW, 'e' to R.id.qwLE, 'r' to R.id.qwLR, 't' to R.id.qwLT,
            'y' to R.id.qwLY, 'u' to R.id.qwLU, 'i' to R.id.qwLI, 'o' to R.id.qwLO, 'p' to R.id.qwLP,
            'a' to R.id.qwLA, 's' to R.id.qwLS, 'd' to R.id.qwLD, 'f' to R.id.qwLF, 'g' to R.id.qwLG,
            'h' to R.id.qwLH, 'j' to R.id.qwLJ, 'k' to R.id.qwLK, 'l' to R.id.qwLL,
            'z' to R.id.qwLZ, 'x' to R.id.qwLX, 'c' to R.id.qwLC, 'v' to R.id.qwLV, 'b' to R.id.qwLB,
            'n' to R.id.qwLN, 'm' to R.id.qwLM,
        )

        /**
         * Lapisan Fn ala 40% (Fn+huruf): tanpa baris angka & tanpa halaman terpisah.
         * Fn+Q..P = 1..0; Fn+A..L = ! @ # $ % & * ( ); Fn+Z..M = - + / ' " ? :
         */
        private val QWERTY_FN_MAP: Map<Char, String> = mapOf(
            'q' to "1", 'w' to "2", 'e' to "3", 'r' to "4", 't' to "5",
            'y' to "6", 'u' to "7", 'i' to "8", 'o' to "9", 'p' to "0",
            'a' to "!", 's' to "@", 'd' to "#", 'f' to "$", 'g' to "%",
            'h' to "&", 'j' to "*", 'k' to "(", 'l' to ")",
            'z' to "-", 'x' to "+", 'c' to "/", 'v' to "'", 'b' to "\"",
            'n' to "?", 'm' to ":",
        )

        private const val DEFAULT_SLOP_DP = 18
        private const val DEFAULT_DOUBLE_TAP_MS = 320
        private const val HOLD_MS = 450L
        private const val BACKSPACE_REPEAT_MS = 68L
        private const val VOICE_HOLD_MS = 320L
        private const val VOICE_TIMEOUT_MS = 6000L
        private const val CANDIDATE_COUNT = 6
        private const val NAV_STEP_DP = 20f

        private val LETTER_KEYS: Map<Char, String> = mapOf(
            '2' to "abc", '3' to "def", '4' to "ghi", '5' to "jkl", '6' to "mno",
            '7' to "pqrs", '8' to "tuv", '9' to "wxyz",
        )
        private val WORD_BREAKS = charArrayOf(' ', '\n', '.', '!', '?', ',', ';', ':', '(', ')', '"', '\'', '/', '-')
        private val SYMBOLS = listOf(
            "@", "$", "%", "&", "*", "(", ")", "-",
            "+", "=", "/", "\\", ":", ";", "\"", "'",
            "<", ">", "[", "]", "{", "}", "_", "^",
            "€", "£", "¥", "~", "`", "|", "§", "°",
            "±", "×", "÷", "…", "©", "®", "™", "•",
        )
        private val EMOJIS = listOf(
            "😀", "😂", "🙂", "😉", "😊", "😍", "😘", "😜",
            "🤪", "🤔", "🤨", "😐", "😴", "😎", "🤓", "🥳",
            "😢", "😭", "😤", "😡", "🤯", "😱", "🥺", "😮",
            "🤗", "😏", "😇", "🙄", "👍", "👎", "👏", "🙌",
            "🙏", "💪", "🤝", "✌️", "🤞", "👋", "✋", "🫶",
        )
    }

    private lateinit var contentRoot: View
    private lateinit var suggestViews: List<TextView>
    private lateinit var micStatusView: TextView
    private lateinit var popupView: TextView
    private lateinit var panel: FrameLayout
    private lateinit var panelTitle: TextView
    private lateinit var panelClose: TextView
    private lateinit var panelGrid: GridLayout
    private lateinit var quickBar: LinearLayout
    private var micKey: View? = null

    private val handler = Handler(Looper.getMainLooper())

    // state lapisan Fn (mode QWERTY — layout 40%)
    private var qwertyFnActive = false
    private var qwertyFnOneShot = false
    private var fnDownAt = 0L
    private var fnTapConsumed = false

    // state gestur-kata (swipe huruf, khusus mode QWERTY)
    private var gestureWordMatches: List<String>? = null
    private val swipeLetters = StringBuilder()
    private var swipeLastLetter: Char? = null
    private var swipeTyping = false
    private var swipeRects: List<IntArray> = emptyList()
    private var letterKeyViews: List<Pair<View, Char>> = emptyList()
    private var letterLabelViews: List<TextView> = emptyList()

    // state input
    private val digits = StringBuilder()
    private val literal = StringBuilder()
    private var capsState = 0 // 0 mati, 1 shift 1 huruf, 2 caps lock
    private var digitMode = false
    private var candidateIndex = 0
    private var candidateList: List<String> = emptyList()
    private var lastTypedDefault: Char? = null

    // state gesture (per tuts)
    private var gestureDir = 0 // 0 none, 1 kiri, 2 kanan, 3 atas, 4 bawah
    private var downX = 0f
    private var downY = 0f
    private var lastMoveX = 0f
    private var lastMoveY = 0f
    private var navAccX = 0f
    private var navAccY = 0f
    private var holdFired = false
    private var holdView: View? = null
    private var holdAction: (() -> Unit)? = null
    private var selectionMode = false
    private var panelMode = 0 // 0 tertutup, 1 simbol, 2 emoji, 3 menu

    // double-tap
    private var lastTapKey: String? = null
    private var lastTapTime = 0L

    private val holdRunnable = Runnable {
        holdFired = true
        holdView?.let { tick(it, strong = true) }
        holdAction?.invoke()
    }
    // NAV: swipe (gesek) lalu tahan = kursor/ seleksi bergerak terus menerus
    private var navRepeatDir = 0
    private val navRepeat = object : Runnable {
        override fun run() {
            val code = when (navRepeatDir) {
                1 -> KeyEvent.KEYCODE_DPAD_LEFT
                2 -> KeyEvent.KEYCODE_DPAD_RIGHT
                3 -> KeyEvent.KEYCODE_DPAD_UP
                4 -> KeyEvent.KEYCODE_DPAD_DOWN
                else -> return
            }
            sendDpad(code, selectionMode)
            handler.postDelayed(this, NAV_REPEAT_MS)
        }
    }
    private fun startNavRepeat() {
        stopNavRepeat()
        navRepeatDir = gestureDir
        handler.postDelayed(navRepeat, NAV_REPEAT_DELAY_MS)
    }
    private fun stopNavRepeat() {
        navRepeatDir = 0
        handler.removeCallbacks(navRepeat)
    }

    private val backspaceRepeat = object : Runnable {
        override fun run() {
            performBackspaceDelete()
            handler.postDelayed(this, BACKSPACE_REPEAT_MS)
        }
    }
    private val tempMessageRunnable = Runnable { hideMicStatus() }
    private val voiceTimeoutRunnable = Runnable {
        if (listening) {
            cancelDictation()
            showTempMessage("Voice timeout — coba lagi")
        }
    }

    private val voiceAutoCommitRunnable = Runnable {
        if (pendingVoiceText != null && !listening) {
            commitPendingVoiceText(auto = true)
        }
    }
    private val voiceCountdownTick = object : Runnable {
        override fun run() {
            if (pendingVoiceText == null || listening) return
            voiceAutoCommitLeft -= 1
            if (voiceAutoCommitLeft <= 0) return
            showVoiceCaption("${pendingVoiceText}\n(masuk otomatis $voiceAutoCommitLeft)")
            handler.postDelayed(this, 1000L)
        }
    }

    private val starSelectRunnable = Runnable {
        lastTapKey = null
        lastTapTime = 0L
        toggleSelectionMode()
    }

    // voice typing
    private var dictation: SpeechRecognizer? = null
    private var listening = false
    private var voiceWave: VoiceWaveView? = null
    private var voiceCaption: TextView? = null
    private var screenContent: View? = null
    private var voiceCaptionClearRunnable: Runnable? = null
    private var voiceDownTime = 0L
    private var voiceWasListening = false
    private var voiceWasPending = false
    private var pendingVoiceText: String? = null
    private var pendingVoiceRaw: String? = null
    private var voiceModeRail: View? = null
    private var voiceMode123: TextView? = null
    private var voiceModeAbc: TextView? = null
    private var voiceModeSym: TextView? = null
    private var voiceAutoCommitLeft = 0

    private var toneGen: ToneGenerator? = null

    private fun prefs() = applicationContext.getSharedPreferences(T9_PREFS, Context.MODE_PRIVATE)
    private fun suggestionsEnabled() = prefs().getBoolean(KEY_SUGGESTIONS, true)
    private fun freqKey(word: String) = "freq_" + word.lowercase()
    private fun learnedFreq(word: String): Int = prefs().getInt(freqKey(word), 0)
    private fun bumpLearnedFreq(word: String) {
        val k = freqKey(word)
        val cur = prefs().getInt(k, 0)
        prefs().edit().putInt(k, cur + 1).apply()
    }
    /** Urutkan kandidat kamus: frekuensi pilihan pengguna (desc) → urutan kamus (frekuensi global). */
    private fun rankCandidates(raw: List<String>): List<String> =
        raw.withIndex()
            .sortedWith(compareByDescending<IndexedValue<String>> { learnedFreq(it.value) }.thenBy { it.index })
            .take(CANDIDATE_COUNT)
            .map { it.value }
    private fun voiceButtonEnabled() = prefs().getBoolean(KEY_VOICE_BUTTON, true)
    private fun autoCapsEnabled() = prefs().getBoolean(KEY_AUTO_CAPS, true)
    private fun hapticEnabled() = prefs().getBoolean(KEY_HAPTIC, true)
    private fun keyClickEnabled() = prefs().getBoolean(KEY_KEYCLICK, false)
    private fun swipeSlopPx() =
        prefs().getInt(KEY_SWIPE_SLOP_DP, DEFAULT_SLOP_DP).coerceIn(12, 30) * resources.displayMetrics.density
    private fun doubleTapMs() =
        prefs().getInt(KEY_DOUBLE_TAP_MS, DEFAULT_DOUBLE_TAP_MS).toLong().coerceIn(180L, 500L)
    private fun dictationLang() = prefs().getString(KEY_DICTATION_LANG, "id-ID") ?: "id-ID"
    private fun oneHandMode() = prefs().getInt(KEY_ONE_HAND, 0).coerceIn(0, 2)
    private fun layoutMode() = prefs().getInt(KEY_LAYOUT_MODE, 0).coerceIn(0, 1)
    private fun isQwertyMode() = layoutMode() == 1

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    override fun onCreate() {
        super.onCreate()
        T9Dictionary.ensureLoaded(applicationContext ?: this)
    }

    override fun onCreateInputView(): View {
        val inflater = LayoutInflater.from(this)
        val isQwerty = isQwertyMode()
        val root = inflater.inflate(if (isQwerty) R.layout.ime_qwerty else R.layout.ime_t9, null)
        try {
            // jendela IME transparan: area di sekitar bodi melayang menampilkan aplikasi di belakang
            window?.window?.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT))
        } catch (_: Exception) {
        }
        contentRoot = root

        suggestViews = listOf(
            root.findViewById(R.id.kbdSug1),
            root.findViewById(R.id.kbdSug2),
            root.findViewById(R.id.kbdSug3),
            root.findViewById(R.id.kbdSug4),
            root.findViewById(R.id.kbdSug5),
            root.findViewById(R.id.kbdSug6),
        )
        root.viewTreeObserver.addOnGlobalLayoutListener { applyUniformSuggestionTextSize() }
        micStatusView = root.findViewById(R.id.kbdMicStatus)
        voiceWave = root.findViewById(R.id.kbdVoiceWave)
        voiceCaption = root.findViewById(R.id.kbdVoiceCaption)
        screenContent = root.findViewById(R.id.kbdScreenContent)
        popupView = root.findViewById(R.id.kbdPopup)
        panel = root.findViewById(R.id.kbdPanel)
        panelTitle = root.findViewById(R.id.kbdPanelTitle)
        panelClose = root.findViewById(R.id.kbdPanelClose)
        panelGrid = root.findViewById(R.id.kbdPanelGrid)
        quickBar = root.findViewById(R.id.kbdQuickBar)
        micKey = root.findViewById(R.id.kbdVoice)
        voiceModeRail = root.findViewById(R.id.kbdVoiceModeRail)
        voiceMode123 = root.findViewById(R.id.kbdVoiceMode123)
        voiceModeAbc = root.findViewById(R.id.kbdVoiceModeAbc)
        voiceModeSym = root.findViewById(R.id.kbdVoiceModeSym)
        voiceModeRail?.visibility = if (voiceButtonEnabled()) View.VISIBLE else View.GONE
        voiceMode123?.setOnClickListener { setVoiceMode(1) }
        voiceModeAbc?.setOnClickListener { setVoiceMode(0) }
        voiceModeSym?.setOnClickListener { setVoiceMode(2) }
        updateVoiceModeRail()

        suggestViews.forEach { sv ->
            sv.setOnClickListener {
                val word = sv.text?.toString().orEmpty()
                if (word.isNotEmpty()) commitWord(word, trailingSpace = true)
            }
        }

        if (isQwerty) {
            qwertyFnActive = false
            qwertyFnOneShot = false
            wireQwertyKeys(root)
        } else {
            setupKey(root, R.id.kbdKey1, "1")
            setupKey(root, R.id.kbdKey2, "2")
            setupKey(root, R.id.kbdKey3, "3")
            setupKey(root, R.id.kbdKey4, "4")
            setupKey(root, R.id.kbdKey5, "5")
            setupKey(root, R.id.kbdKey6, "6")
            setupKey(root, R.id.kbdKey7, "7")
            setupKey(root, R.id.kbdKey8, "8")
            setupKey(root, R.id.kbdKey9, "9")
            setupKey(root, R.id.kbdKey0, "0")
            setupKey(root, R.id.kbdKeyStar, "STAR")
            setupKey(root, R.id.kbdKeyHash, "HASH")
            setupKey(root, R.id.kbdKeyBackspace, "BACKSPACE")
            setupKey(root, R.id.kbdNav, "NAV")
            letterKeyViews = emptyList()
            letterLabelViews = emptyList()
        }
        root.findViewById<View>(R.id.kbdVoice).setOnTouchListener { v, ev -> handleVoiceTouch(v, ev) }
        // ketuk di luar keyboard (strip transparan 1 cm di bawah) = keluar dari keyboard
        root.findViewById<View>(R.id.kbdOutsideTap).setOnClickListener {
            try {
                requestHideSelf(0)
            } catch (_: Exception) {
                try { currentInputConnection?.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_BACK)) } catch (_: Exception) {
                }
            }
        }

        val screen = root.findViewById<SwipeDownFrameLayout>(R.id.kbdScreen)
        screen.onSwipeDown = { toggleQuickBar() }
        screen.onSwipeUp = { hideQuickBar() }

        panelClose.setOnClickListener { hidePanel() }
        root.findViewById<View>(R.id.kbdQuickSettings).setOnClickListener {
            hideQuickBar(); openKeyboardSettings()
        }
        root.findViewById<View>(R.id.kbdQuickClipboard).setOnClickListener {
            hideQuickBar(); pasteFromClipboard()
        }
        root.findViewById<View>(R.id.kbdQuickSwitch).setOnClickListener {
            hideQuickBar(); switchKeyboard()
        }

        applyLayoutOptions(root, isNewView = true)
        micKey?.visibility = if (voiceButtonEnabled()) View.VISIBLE else View.GONE
        voiceModeRail?.visibility = if (voiceButtonEnabled()) View.VISIBLE else View.GONE

        refreshSuggestions(resetIndex = true)
        return root
    }

    override fun onStartInputView(editorInfo: EditorInfo, restarting: Boolean) {
        super.onStartInputView(editorInfo, restarting)
        digits.clear()
        literal.clear()
        digitMode = false
        selectionMode = false
        pendingVoiceText = null
        pendingVoiceRaw = null
        cancelVoiceAutoCommit()
        updateStarSelectionStyle()
        hidePanel()
        hideQuickBar()
        lastTapKey = null
        if (isQwertyMode()) qwertySetFn(false)
        micKey?.visibility = if (voiceButtonEnabled()) View.VISIBLE else View.GONE
        voiceModeRail?.visibility = if (voiceButtonEnabled()) View.VISIBLE else View.GONE
        capsState = if (autoCapsEnabled()) {
            try {
                val before = currentInputConnection?.getTextBeforeCursor(2, 0)?.toString()
                if (before == null || before.isEmpty() ||
                    before.endsWith(". ") || before.endsWith("! ") || before.endsWith("? ") ||
                    before.endsWith("\n")
                ) 1 else 0
            } catch (_: Exception) { 0 }
        } else {
            0
        }
        updateQwertyFnLabels()
        refreshSuggestions(resetIndex = true)
        val dictionaryError = T9Dictionary.loadError
        if (dictionaryError != null) {
            showTempMessage("Kamus gagal dimuat — saran/prediksi tidak aktif (cek logcat: T9Dictionary)")
        } else if (!hapticEnabled()) {
            showTempMessage("GTboard · kamus ${T9Dictionary.loadedWords} kata · getar MATI — Setelan GTboard → Umpan balik haptik")
        } else {
            showTempMessage("GTboard · kamus ${T9Dictionary.loadedWords} kata")
        }
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        cancelDictation()
        hidePanel()
        hideQuickBar()
        digits.clear()
        literal.clear()
        digitMode = false
        selectionMode = false
        pendingVoiceText = null
        pendingVoiceRaw = null
        cancelVoiceAutoCommit()
        updateStarSelectionStyle()
        super.onFinishInputView(finishingInput)
    }

    override fun onDestroy() {
        cancelDictation()
        dictation?.destroy()
        dictation = null
        try { toneGen?.release() } catch (_: Exception) {}
        toneGen = null
        super.onDestroy()
    }

    // ================= gestur per tuts =================

    private fun setupKey(root: View, id: Int, key: String) {
        root.findViewById<View>(id).setOnTouchListener { v, ev ->
            when (ev.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downX = ev.rawX
                    downY = ev.rawY
                    lastMoveX = ev.rawX
                    lastMoveY = ev.rawY
                    gestureDir = 0
                    navAccX = 0f
                    navAccY = 0f
                    holdFired = false
                    cancelVoiceAutoCommit()
                    armHold(key, v)
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    if (holdFired) return@setOnTouchListener true
                    val slop = swipeSlopPx()
                    if (gestureDir == 0) {
                        val dx = ev.rawX - downX
                        val dy = ev.rawY - downY
                        if (abs(dx) > slop || abs(dy) > slop) {
                            gestureDir = when {
                                abs(dx) >= abs(dy) -> if (dx < 0) 1 else 2
                                else -> if (dy < 0) 3 else 4
                            }
                            tick(v)
                            playTone(swipe = true)
                            if (key == "NAV" && !selectionMode) {
                                sendDpad(when (gestureDir) {
                                    1 -> KeyEvent.KEYCODE_DPAD_LEFT
                                    2 -> KeyEvent.KEYCODE_DPAD_RIGHT
                                    3 -> KeyEvent.KEYCODE_DPAD_UP
                                    else -> KeyEvent.KEYCODE_DPAD_DOWN
                                }, selectionMode)
                                startNavRepeat()
                            }
                        }
                    }
                    if (key == "NAV" && !selectionMode && gestureDir == 0) {
                        val stepPx = NAV_STEP_DP * resources.displayMetrics.density
                        navAccX += ev.rawX - lastMoveX
                        navAccY += ev.rawY - lastMoveY
                        navStep(stepPx)
                    } else if (gestureDir != 0) {
                        updatePopup(v, key, gestureDir)
                    }
                    lastMoveX = ev.rawX
                    lastMoveY = ev.rawY
                    true
                }
                MotionEvent.ACTION_UP -> {
                    handler.removeCallbacks(holdRunnable)
                    if (key == "NAV") stopNavRepeat()
                    if (key == "BACKSPACE" && holdFired) {
                        stopBackspaceRepeat()
                        hidePopup()
                        return@setOnTouchListener true
                    }
                    if (holdFired) {
                        hidePopup()
                        return@setOnTouchListener true
                    }
                    playTone(swipe = false)
                    if (key != "NAV" && gestureDir != 0) {
                        performDirectional(key, gestureDir)
                    } else if (key == "NAV") {
                        val navSwiped = abs(ev.rawX - downX) > swipeSlopPx() || abs(ev.rawY - downY) > swipeSlopPx()
                        if (navSwiped && selectionMode && gestureDir != 0) {
                            navSelectionGesture(gestureDir)
                        }
                        // trackpad, bukan tap — gesture sudah ditangani di MOVE
                    } else {
                        tick(v)
                        performTap(key)
                    }
                    gestureDir = 0
                    hidePopup()
                    true
                }
                MotionEvent.ACTION_CANCEL -> {
                    handler.removeCallbacks(holdRunnable)
                    stopNavRepeat()
                    stopBackspaceRepeat()
                    gestureDir = 0
                    hidePopup()
                    true
                }
                else -> true
            }
        }
    }

    // ================= mode QWERTY: wiring tuts & gestur-kata =================

    /** Hubungkan semua tuts mode QWERTY (huruf = handler swipe-typing, sisanya handler bersama). */
    private fun wireQwertyKeys(root: View) {
        setupQwertyFnKey(root)
        setupKey(root, R.id.kbdKeyShift, "SHIFT")
        setupKey(root, R.id.kbdKeyBackspace, "BACKSPACE")
        setupKey(root, R.id.kbdKeyStar, "STAR")
        setupKey(root, R.id.kbdNav, "NAV")
        setupKey(root, R.id.qwDash, "-")
        setupKey(root, R.id.qwColon, ":")
        setupKey(root, R.id.qwSemicolon, ";")
        setupKey(root, R.id.qwQuote, "'")
        setupKey(root, R.id.qwComma, "COMMA")
        setupKey(root, R.id.qwSpace, "SPACE")
        setupKey(root, R.id.qwPeriod, "PERIOD")
        setupKey(root, R.id.qwEnter, "ENTER")
        for ((letter, id) in QWERTY_LETTER_IDS) {
            setupQwertyLetterKey(root, id, letter)
        }
        letterKeyViews = QWERTY_LETTER_IDS.mapNotNull { (letter, id) ->
            val view = root.findViewById<View>(id) ?: return@mapNotNull null
            view to letter
        }
        letterLabelViews = letterKeyViews.mapNotNull { (view, _) ->
            (view as? LinearLayout)?.getChildAt(0) as? TextView
        }
        updateQwertyFnLabels()
    }

    /**
     * Tombol Fn (40%): ketuk = lapisan Fn aktif untuk 1 tuts berikutnya;
     * tahan = lapisan aktif selama ditekan; ketuk lagi saat aktif = mati.
     * Lapisan: Q..P = 1..0 · A..L = !@#$%&*() · Z..M = -+/'\"?:
     */
    private fun setupQwertyFnKey(root: View) {
        root.findViewById<View>(R.id.kbdQwertyFn).setOnTouchListener { v, ev ->
            when (ev.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    cancelVoiceAutoCommit()
                    fnDownAt = System.currentTimeMillis()
                    if (qwertyFnOneShot) {
                        fnTapConsumed = true
                        qwertyFnOneShot = false
                        qwertyFnActive = false
                    } else {
                        fnTapConsumed = false
                        qwertyFnActive = true
                        tick(v)
                        playTone(swipe = false)
                    }
                    updateQwertyFnLabels()
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!fnTapConsumed) {
                        val held = System.currentTimeMillis() - fnDownAt
                        if (held < 250L) {
                            qwertyFnOneShot = true // ketuk: aktif untuk 1 tuts berikutnya
                        } else {
                            qwertyFnActive = false  // tahan: mati saat lepas
                            qwertyFnOneShot = false
                        }
                    }
                    updateQwertyFnLabels()
                    hidePopup()
                    true
                }
                MotionEvent.ACTION_CANCEL -> {
                    qwertyFnActive = false
                    qwertyFnOneShot = false
                    fnTapConsumed = false
                    updateQwertyFnLabels()
                    true
                }
                else -> true
            }
        }
    }

    /** Tukar label tuts huruf dengan karakter lapisan Fn (dan warna tombol Fn). */
    private fun updateQwertyFnLabels() {
        for ((index, pair) in letterKeyViews.withIndex()) {
            val tv = letterLabelViews.getOrNull(index) ?: continue
            val shiftOn = capsState > 0
            tv.text = if (qwertyFnActive) (QWERTY_FN_MAP[pair.second]
                ?: pair.second.uppercaseChar().toString()) else
                (if (shiftOn) pair.second.uppercaseChar() else pair.second).toString()
        }
        val root = try { contentRoot } catch (_: Exception) { return }
        root.findViewById<View>(R.id.kbdQwertyFn)?.setBackgroundResource(
            if (qwertyFnActive) R.drawable.gta_key_orange_bg else R.drawable.gta_key_func_bg)
        root.findViewById<TextView>(R.id.kbdQwertyFnLabel)?.setTextColor(
            if (qwertyFnActive) 0xFFFFFFFF.toInt() else 0xFF8B94B4.toInt())
    }

    /**
     * Tuts huruf QWERTY: ketuk = ketik huruf; gesek antar tuts = gestur-kata
     * (swipe) yang dicocokkan ke kamus Bahasa Indonesia.
     */
    private fun setupQwertyLetterKey(root: View, id: Int, letter: Char) {
        root.findViewById<View>(id).setOnTouchListener { v, ev ->
            when (ev.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downX = ev.rawX
                    downY = ev.rawY
                    lastMoveX = ev.rawX
                    lastMoveY = ev.rawY
                    gestureDir = 0
                    navAccX = 0f
                    navAccY = 0f
                    holdFired = false
                    cancelVoiceAutoCommit()
                    swipeLetters.setLength(0)
                    swipeLastLetter = letter
                    swipeTyping = false
                    swipeRects = computeLetterRects()
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val slop = swipeSlopPx()
                    if (!qwertyFnActive && !swipeTyping) {
                        val dx = ev.rawX - downX
                        val dy = ev.rawY - downY
                        if (abs(dx) > slop || abs(dy) > slop) {
                            swipeTyping = true
                            swipeLetters.setLength(0)
                            swipeLetters.append(letter)
                            swipeLastLetter = letter
                            tick(v)
                            playTone(swipe = true)
                        }
                    }
                    if (swipeTyping) {
                        val hit = nearestLetterAt(ev.rawX, ev.rawY)
                        if (hit != null && hit != swipeLastLetter) {
                            swipeLetters.append(hit)
                            swipeLastLetter = hit
                        }
                    }
                    lastMoveX = ev.rawX
                    lastMoveY = ev.rawY
                    true
                }
                MotionEvent.ACTION_UP -> {
                    handler.removeCallbacks(holdRunnable)
                    if (swipeTyping) {
                        finishSwipeWord()
                    } else {
                        playTone(swipe = false)
                        tick(v)
                        typeQwertyLetter(letter)
                    }
                    swipeTyping = false
                    gestureDir = 0
                    hidePopup()
                    true
                }
                MotionEvent.ACTION_CANCEL -> {
                    handler.removeCallbacks(holdRunnable)
                    swipeTyping = false
                    swipeLetters.setLength(0)
                    gestureDir = 0
                    hidePopup()
                    true
                }
                else -> true
            }
        }
    }

    private fun computeLetterRects(): List<IntArray> = letterKeyViews.map { (view, _) ->
        val loc = IntArray(2)
        view.getLocationOnScreen(loc)
        intArrayOf(loc[0], loc[1], loc[0] + view.width, loc[1] + view.height)
    }

    private fun nearestLetterAt(x: Float, y: Float): Char? {
        for ((index, rect) in swipeRects.withIndex()) {
            if (x >= rect[0] && x <= rect[2] && y >= rect[1] && y <= rect[3]) {
                return letterKeyViews.getOrNull(index)?.second
            }
        }
        return null
    }

    /** Gestur-kata selesai: cocokkan jalur ke kamus, tampilkan kandidat di strip. */
    private fun finishSwipeWord() {
        val raw = swipeLetters.toString()
        swipeLetters.setLength(0)
        swipeLastLetter = null
        val path = T9Dictionary.compressConsecutive(raw.lowercase())
        if (path.length < 2) {
            if (path.isNotEmpty()) typeQwertyLetter(path[0])
            return
        }
        val matches = T9Dictionary.gestureCandidates(path, CANDIDATE_COUNT)
        gestureWordMatches = matches.takeIf { it.isNotEmpty() }
        candidateIndex = 0
        literal.clear()
        if (matches.isNotEmpty()) literal.append(matches[0])
        refreshSuggestions(resetIndex = true)
        if (matches.isEmpty()) showTempMessage("Gestur tidak dikenali — coba lagi")
    }

    private fun typeQwertyLetter(letter: Char) {
        val fnChar = if (qwertyFnActive) QWERTY_FN_MAP[letter]?.firstOrNull() else null
        val out = fnChar ?: casedChar(letter)
        literal.append(out)
        gestureWordMatches = null
        if (!qwertyFnActive && capsState == 1) capsState = 0
        if (qwertyFnOneShot) {
            qwertyFnOneShot = false
            qwertyFnActive = false
        }
        updateQwertyFnLabels()
        refreshSuggestions(resetIndex = true)
    }

    /** Lapisan Fn (40%): nyalakan/matikan tanpa halaman terpisah. */
    private fun qwertySetFn(active: Boolean) {
        qwertyFnActive = active
        if (!active) qwertyFnOneShot = false
        updateQwertyFnLabels()
        updateVoiceModeRail()
    }

    private fun qwertyToggleFn() {
        qwertySetFn(!qwertyFnActive)
    }

    private fun qwertyTap(key: String) {
        if (key.length == 1 && key[0] in 'a'..'z') { typeQwertyLetter(key[0]); return }
        when (key) {
            "SHIFT" -> cycleShiftTap()
            "BACKSPACE" -> performBackspaceDelete()
            "SPACE" -> registerDoubleTap(
                "SPACE",
                single = { onSpaceKey() },
                double = { replaceLastWith(null); onEnterKey() },
            )
            "COMMA" -> insertPunctuation(",")
            "PERIOD" -> insertPunctuation(".")
            "ENTER" -> onEnterKey()
            "STAR" -> starTap()
            "NAV" -> registerDoubleTap(key,
                single = { toggleSelectionMode() },
                double = { selectCurrentWord() })
            else -> if (key.length == 1) commitDirect(key)
        }
    }

    private fun qwertyDirectional(key: String, dir: Int) {
        when (key) {
            "STAR" -> when (dir) {
                1 -> cutSelectedText()
                2 -> copySelectedText()
                3 -> pasteFromClipboard()
                4 -> cycleCandidate(1)
                else -> Unit
            }
            "BACKSPACE" -> when (dir) {
                1 -> deleteWord()
                2 -> deleteForwardChar()
                3 -> deleteAllTextInField()
                4 -> restoreDeletedAll()
                else -> Unit
            }
            "SHIFT" -> if (dir == 3) qwertyToggleFn()
            "SPACE" -> if (dir == 3) onEnterKey()
            "COMMA" -> when (dir) {
                3 -> insertPunctuation(":")
                4 -> insertPunctuation(";")
                else -> Unit
            }
            "PERIOD" -> when (dir) {
                3 -> insertPunctuation("?")
                4 -> insertPunctuation("!")
                else -> Unit
            }
            else -> Unit // NAV = trackpad (ditangani di ACTION_MOVE); gestur huruf = swipe-typing
        }
    }

    private fun qwertyPopupCandidate(key: String, dir: Int): String? {
        return when (key) {
            "STAR" -> when (dir) { 1 -> "Potong"; 2 -> "Salin"; 3 -> "Tempel"; 4 -> "Kandidat"; else -> null }
            "BACKSPACE" -> when (dir) { 1 -> "⌫ kata"; 2 -> "⌫ kanan"; 3 -> "⌫ semua"; 4 -> "↩ kembalikan"; else -> null }
            "SHIFT" -> if (dir == 3) (if (qwertyFnActive) "ABC" else "Fn") else null
            "SPACE" -> if (dir == 3) "↵ Enter" else null
            "COMMA" -> when (dir) { 3 -> ":"; 4 -> ";"; else -> null }
            "PERIOD" -> when (dir) { 3 -> "?"; 4 -> "!"; else -> null }
            else -> null
        }
    }

    private fun qwertyArmHold(key: String, view: View) {
        holdView = view
        holdAction = when (key) {
            "BACKSPACE" -> ({
                performBackspaceDelete()
                handler.postDelayed(backspaceRepeat, BACKSPACE_REPEAT_MS)
            })
            "STAR" -> ({ showPanel(2) })
            "NAV" -> ({ if (gestureDir == 0) openKeyboardSettings() })
            "SHIFT" -> ({ openKeyboardSettings() })
            "COMMA" -> ({ insertPunctuation("?") })
            "PERIOD" -> ({ insertPunctuation("!") })
            else -> null
        }
        val holdDelay = if (key == "SHIFT") 1000L else HOLD_MS
        if (holdAction != null) handler.postDelayed(holdRunnable, holdDelay)
    }

    /** Ketuk tuts * — dipakai T9 & QWERTY (ketuk = mode pilih, 2x = panel Simbol, tahan = panel Emoji). */
    private fun starTap() {
        val now = System.currentTimeMillis()
        if (lastTapKey == "STAR" && now - lastTapTime <= doubleTapMs()) {
            handler.removeCallbacks(starSelectRunnable)
            lastTapKey = null
            lastTapTime = 0L
            togglePanel(1) // 2x = panel Simbol
        } else {
            lastTapKey = "STAR"
            lastTapTime = now
            handler.removeCallbacks(starSelectRunnable)
            handler.postDelayed(starSelectRunnable, doubleTapMs().toLong() + 40)
        }
    }

    private fun armHold(key: String, view: View) {
        if (isQwertyMode()) {
            qwertyArmHold(key, view)
            return
        }
        holdView = view
        holdAction = when (key) {
            "1" -> ({ commitDirect("1") })
            "0" -> ({ commitDirect("0") })
            "2", "3", "4", "5", "6", "7", "8", "9" -> ({ commitDirect(key) })
            "BACKSPACE" -> ({
                performBackspaceDelete()
                handler.postDelayed(backspaceRepeat, BACKSPACE_REPEAT_MS)
            })
            "STAR" -> ({ showPanel(2) })
            "HASH" -> ({ openKeyboardSettings() })
            // tahan NAV (tanpa gesek) = buka pengaturan keyboard; saat gesek, NAV = kursor
            "NAV" -> ({ if (gestureDir == 0) openKeyboardSettings() })
            else -> null
        }
        val holdDelay = if (key == "HASH") 1000L else HOLD_MS
        if (holdAction != null) handler.postDelayed(holdRunnable, holdDelay)
    }

    private fun stopBackspaceRepeat() {
        handler.removeCallbacks(backspaceRepeat)
    }

    private fun navStep(stepPx: Float) {
        // kursor dipindah = komit teks komposing; tanpa ini backspace menghapus
        // karakter terakhir di buffer (bukan karakter di kiri kursor)
        if (literal.isNotEmpty() || digits.isNotEmpty()) flushComposing()
        while (navAccX >= stepPx) { sendDpad(KeyEvent.KEYCODE_DPAD_RIGHT, selectionMode); navAccX -= stepPx }
        while (navAccX <= -stepPx) { sendDpad(KeyEvent.KEYCODE_DPAD_LEFT, selectionMode); navAccX += stepPx }
        while (navAccY >= stepPx) { sendDpad(KeyEvent.KEYCODE_DPAD_DOWN, selectionMode); navAccY -= stepPx }
        while (navAccY <= -stepPx) { sendDpad(KeyEvent.KEYCODE_DPAD_UP, selectionMode); navAccY += stepPx }
    }

    private fun sendDpad(keyCode: Int, shift: Boolean) {
        val ic = currentInputConnection ?: return
        val meta = if (shift) KeyEvent.META_SHIFT_ON else 0
        try {
            val now = System.currentTimeMillis()
            ic.sendKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0, meta))
            ic.sendKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_UP, keyCode, 0, meta))
        } catch (_: Exception) {
        }
    }

    // ================= popup pratinjau =================

    private fun popupCandidate(key: String, dir: Int): String? {
        if (isQwertyMode()) return qwertyPopupCandidate(key, dir)
        return when (key) {
        "1" -> when (dir) { 1 -> "."; 2 -> "!"; 3 -> "1"; else -> null }
        "0" -> when (dir) { 1 -> "+"; 2 -> "+"; 3 -> "0"; else -> null }
        "STAR" -> when (dir) { 1 -> "Potong"; 2 -> "Salin"; 3 -> "Tempel"; 4 -> "Kandidat"; else -> null }
        "HASH" -> when (dir) { 3 -> if (digitMode) "abc" else "123"; else -> null }
        "BACKSPACE" -> when (dir) { 1 -> "⌫ kata"; 2 -> "⌫ kanan"; 3 -> "⌫ semua"; 4 -> "↩ kembalikan"; else -> null }
            "NAV" -> null
            else -> {
                val map = LETTER_KEYS[key[0]] ?: return null
                if (digitMode) return if (dir == 3) key else null
                when (dir) {
                    1 -> map.first().toString()
                    2 -> map.last().toString()
                    3 -> key
                    4 -> if (key == "7") "q" else if (key == "9") "x" else map[1].toString()
                    else -> null
                }
            }
        }
    }

    private fun updatePopup(view: View, key: String, dir: Int) {
        val text = popupCandidate(key, dir) ?: run { hidePopup(); return }
        val shown = if (capsState > 0 && text.length == 1 && text[0].isLetter()) text.uppercase() else text
        popupView.text = shown
        popupView.visibility = View.VISIBLE
        val rootLoc = IntArray(2)
        val viewLoc = IntArray(2)
        contentRoot.getLocationOnScreen(rootLoc)
        view.getLocationOnScreen(viewLoc)
        popupView.measure(
            View.MeasureSpec.makeMeasureSpec(dp(120), View.MeasureSpec.AT_MOST),
            View.MeasureSpec.makeMeasureSpec(dp(60), View.MeasureSpec.AT_MOST),
        )
        val lp = popupView.layoutParams as FrameLayout.LayoutParams
        val centered = viewLoc[0] - rootLoc[0] + (view.width - popupView.measuredWidth) / 2
        val maxStart = (contentRoot.width - popupView.measuredWidth).coerceAtLeast(0)
        lp.leftMargin = centered.coerceIn(0, maxStart)
        lp.topMargin = (viewLoc[1] - rootLoc[1] - popupView.measuredHeight - dp(8)).coerceAtLeast(0)
        popupView.layoutParams = lp
    }

    private fun hidePopup() {
        popupView.visibility = View.GONE
    }

    // ================= aksi tuts =================

    private fun performTap(key: String) {
        if (isQwertyMode()) {
            qwertyTap(key)
            return
        }
        if (digitMode && key.length == 1 && key[0].isDigit()) {
            commitDirect(key)
            return
        }
        when (key) {
            "1" -> registerDoubleTap(key,
                single = { insertPunctuation(",") },
                double = { replaceLastWith(".") })
            "0" -> registerDoubleTap(key,
                single = { onSpaceKey() },
                double = { replaceLastWith(null); onEnterKey() })
            "7" -> if (digitMode) commitDirect("7") else registerDoubleTap(key,
                single = { typeLetter('7', 'r') },
                double = { upgradeLiteralLast('q') })
            "9" -> if (digitMode) commitDirect("9") else registerDoubleTap(key,
                single = { typeLetter('9', 'y') },
                double = { upgradeLiteralLast('x') })
            "STAR" -> starTap()
            "HASH" -> registerDoubleTap(key,
                single = { cycleShiftTap() },
                double = { toggleCapsLock() })
            "NAV" -> registerDoubleTap(key,
                single = { toggleSelectionMode() },
                double = { selectCurrentWord() })
            "BACKSPACE" -> performBackspaceDelete()
            else -> {
                val d = key[0]
                if (digitMode) { commitDirect(key); return }
                val map = LETTER_KEYS[d] ?: return
                typeLetter(d, map[1])
            }
        }
    }

    private fun performDirectional(key: String, dir: Int) {
        if (isQwertyMode()) {
            qwertyDirectional(key, dir)
            return
        }
        when (key) {
            "1" -> when (dir) {
                1 -> insertPunctuation("?")
                2 -> insertPunctuation("!")
                3 -> commitDirect("1")
                else -> Unit
            }
            "0" -> when (dir) {
                1, 2 -> insertPunctuation("+")
                3 -> commitDirect("0")
                else -> Unit
            }
            "STAR" -> when (dir) {
                1 -> cutSelectedText()
                2 -> copySelectedText()
                3 -> pasteFromClipboard()
                4 -> cycleCandidate(1)
                else -> Unit
            }
            "HASH" -> if (dir == 3) toggleDigitMode()
            "BACKSPACE" -> when (dir) {
                1 -> deleteWord()
                2 -> deleteForwardChar()
                3 -> deleteAllTextInField()
                4 -> restoreDeletedAll()
                else -> Unit
            }
            "NAV" -> Unit // trackpad ditangani di ACTION_MOVE
            else -> {
                val d = key[0]
                if (digitMode) { if (dir == 3) commitDirect(key); return }
                val map = LETTER_KEYS[d] ?: return
                when (dir) {
                    1 -> typeLetter(d, map.first())
                    2 -> typeLetter(d, map.last())
                    3 -> commitDirect(key)
                    4 -> if (key == "7") typeLetter(d, 'q') else if (key == "9") typeLetter(d, 'x') else typeLetter(d, map[1])
                    else -> Unit
                }
            }
        }
    }

    private fun registerDoubleTap(key: String, single: () -> Unit, double: () -> Unit) {
        val now = System.currentTimeMillis()
        if (lastTapKey == key && now - lastTapTime <= doubleTapMs()) {
            lastTapKey = null
            lastTapTime = 0L
            double()
        } else {
            lastTapKey = key
            lastTapTime = now
            single()
        }
    }

    private fun casedChar(c: Char, forceUpper: Boolean = false): Char {
        return if (forceUpper || capsState > 0) c.uppercase()[0] else c
    }

    private fun typeLetter(d: Char, c: Char, forceUpper: Boolean = false) {
        val out = casedChar(c, forceUpper)
        digits.append(d)
        literal.append(out)
        lastTypedDefault = c
        if (capsState == 1) capsState = 0
        updateQwertyFnLabels()
        refreshSuggestions(resetIndex = true)
    }

    private fun upgradeLiteralLast(c: Char) {
        if (literal.isNotEmpty()) {
            val cur = literal[literal.length - 1]
            literal.setCharAt(literal.length - 1, if (cur.isUpperCase()) c.uppercase()[0] else c)
            refreshSuggestions(resetIndex = false)
        }
    }

    private fun replaceLastWith(replacement: String?) {
        flushComposing()
        try { currentInputConnection?.deleteSurroundingText(1, 0) } catch (_: Exception) {}
        if (replacement != null) commitDirect(replacement)
    }

    private fun insertPunctuation(p: String) {
        flushComposing()
        commitDirect(p)
        if (autoCapsEnabled() && (p == "." || p == "!" || p == "?")) {
            capsState = 1
        }
        updateQwertyFnLabels()
    }

    private fun commitDirect(text: String) {
        flushComposing()
        try { currentInputConnection?.commitText(text, 1) } catch (_: Exception) {}
        lastTypedDefault = null
        refreshSuggestions(resetIndex = true)
    }

    private fun flushComposing() {
        if (literal.isNotEmpty()) {
            val committed = literal.toString()
            val lw = committed.lowercase().trim()
            if (lw.length >= 2 && lw.all { it in 'a'..'z' || it == '\'' || it == '-' }) {
                bumpLearnedFreq(lw)
                T9Dictionary.learnWord(applicationContext ?: this, lw)
            }
            try { currentInputConnection?.commitText(committed, 1) } catch (_: Exception) {}
        }
        digits.clear()
        literal.clear()
        candidateIndex = 0
        candidateList = emptyList()
        gestureWordMatches = null
    }

    private fun clearComposing() {
        digits.clear()
        literal.clear()
        candidateIndex = 0
        candidateList = emptyList()
        gestureWordMatches = null
        try { currentInputConnection?.setComposingText("", 1) } catch (_: Exception) {}
        refreshSuggestions(resetIndex = true)
    }

    private fun wordForDisplay(word: String): String =
        if (capsState > 0) word.replaceFirstChar { it.uppercase()[0] } else word

    /** Glyph '#' / panah Shift oranye saat kapital (shift/caps lock) aktif. */
    private fun updateHashCapsStyle() {
        val root: View = try { contentRoot } catch (_: Exception) { return }
        try {
            val shiftIcon = root.findViewById<android.widget.ImageView>(R.id.kbdShiftIcon)
            if (shiftIcon != null) {
                shiftIcon.setColorFilter(if (capsState > 0) 0xFFC2410C.toInt() else 0xFF8B94B4.toInt())
            }
            val key = root.findViewById<View>(R.id.kbdKeyHash) ?: return
            val glyph = findFirstTextView(key) ?: return
            if (capsState > 0) {
                glyph.setTextColor(0xFFC2410C.toInt())
                glyph.setShadowLayer(0f, 0f, 0f, 0)
            } else {
                glyph.setTextColor(0xFF8B94B4.toInt())
                glyph.setShadowLayer(0.9f, 0f, 1.1f, 0xA6FFFFFF.toInt())
            }
        } catch (_: Exception) {
        }
    }

    private val sugMeasurePaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
    private var nunitoMediumTypeface: android.graphics.Typeface? = null
    private var inUniformSizing = false

    /** Ukuran font SERAGAM untuk semua slot saran & prediksi: dihitung dari kata terpanjang
     *  yang sedang tampil — semua slot memakai ukuran yang sama persis (tidak ada kata yang
     *  terpotong; autoSize per-sel dihapus karena membuat ukuran font antar slot berbeda). */
    private fun applyUniformSuggestionTextSize() {
        if (inUniformSizing) return
        inUniformSizing = true
        try {
        val words = (0 until CANDIDATE_COUNT).map { i ->
            candidateList.getOrNull(i)?.let { wordForDisplay(it) }.orEmpty()
        }
        val cellW = (suggestViews.firstOrNull()?.width ?: 0) - dp(6)
        var size = 12.5f
        if (cellW > 0) {
            if (nunitoMediumTypeface == null) {
                try { nunitoMediumTypeface = resources.getFont(R.font.nunito_medium) } catch (_: Exception) { }
            }
            sugMeasurePaint.typeface = nunitoMediumTypeface
            val density = resources.displayMetrics.scaledDensity
            while (size > 8f) {
                sugMeasurePaint.textSize = size * density
                if (words.all { it.isEmpty() || sugMeasurePaint.measureText(it) <= cellW }) break
                size -= 0.5f
            }
        }
        val density2 = resources.displayMetrics.scaledDensity
        for (sv in suggestViews) {
            if (kotlin.math.abs(sv.textSize - size * density2) > 1f) {
                sv.setTextSize(TypedValue.COMPLEX_UNIT_SP, size)
            }
        }
        } finally { inUniformSizing = false }
    }

    private fun refreshSuggestions(resetIndex: Boolean) {
        if (resetIndex) candidateIndex = 0
        candidateList = if (suggestionsEnabled() && !digitMode) {
            if (isQwertyMode()) {
                val gesture = gestureWordMatches
                val lit = literal.toString().lowercase()
                when {
                    gesture != null -> rankCandidates(gesture)
                    lit.isNotEmpty() -> rankCandidates(T9Dictionary.prefixWords(lit, CANDIDATE_COUNT * 6, scanCap = 400))
                    else -> emptyList()
                }
            } else if (digits.isNotEmpty()) {
                rankCandidates(T9Dictionary.prefixSuggestions(digits.toString(), CANDIDATE_COUNT * 6))
            } else {
                emptyList()
            }
        } else {
            emptyList()
        }
        for (i in 0 until CANDIDATE_COUNT) {
            suggestViews[i].text = candidateList.getOrNull(i)?.let { wordForDisplay(it) } ?: ""
            suggestViews[i].setTextColor(if (i == candidateIndex && i < candidateList.size) 0xFFFFA03C.toInt() else 0xFFE3E2DE.toInt())
        }
        applyUniformSuggestionTextSize()
        val topCandidate = candidateList.getOrNull(candidateIndex)
        val preview: CharSequence = when {
            literal.isNotEmpty() -> literal.toString()
            candidateList.isNotEmpty() -> wordForDisplay(topCandidate ?: "")
            digits.isNotEmpty() -> digits.toString()
            else -> ""
        }
        try { currentInputConnection?.setComposingText(preview, 1) } catch (_: Exception) {}
        updateHashCapsStyle()
    }

    private fun cycleCandidate(step: Int) {
        if (candidateList.isEmpty()) {
            showTempMessage("Tidak ada saran kata")
            return
        }
        candidateIndex = ((candidateIndex + step) % candidateList.size + candidateList.size) % candidateList.size
        for (i in 0 until CANDIDATE_COUNT) {
            suggestViews[i].setTextColor(if (i == candidateIndex) 0xFFFFA03C.toInt() else 0xFFE3E2DE.toInt())
        }
        val preview: CharSequence = if (literal.isNotEmpty()) literal.toString() else wordForDisplay(candidateList[candidateIndex])
        try { currentInputConnection?.setComposingText(preview, 1) } catch (_: Exception) {}
    }

    private fun commitWord(word: String, trailingSpace: Boolean) {
        bumpLearnedFreq(word)
        val out = wordForDisplay(word) + if (trailingSpace) " " else ""
        digits.clear()
        literal.clear()
        candidateIndex = 0
        candidateList = emptyList()
        lastTypedDefault = null
        gestureWordMatches = null
        try { currentInputConnection?.commitText(out, 1) } catch (_: Exception) {}
        if (capsState == 1) capsState = 0
        updateQwertyFnLabels()
        refreshSuggestions(resetIndex = true)
    }

    private fun onSpaceKey() {
        if (digitMode) { commitDirect(" ") ; return }
        // spasi TIDAK memilih saran — kata hanya masuk ke kolom bila diketuk di layar (grid 2×3)
        flushComposing()
        commitDirect(" ")
    }

    /** Enter selalu menyisipkan baris baru; tidak pernah menyerahkan ke editor action (mis. Done/Send) yang menutup keyboard. */
    private fun onEnterKey() {
        flushComposing()
        try { currentInputConnection?.commitText("\n", 1) } catch (_: Exception) {}
        refreshSuggestions(resetIndex = true)
    }

    /** KEYCODE_DEL: menghapus karakter di kiri kursor; lebih andal lintas editor. */
    private fun sendDeleteKey(): Boolean {
        val ic = currentInputConnection ?: return false
        return try {
            val now = System.currentTimeMillis()
            val down = KeyEvent(now, now, KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DEL, 0)
            val up = KeyEvent(now, now, KeyEvent.ACTION_UP, KeyEvent.KEYCODE_DEL, 0)
            ic.sendKeyEvent(down) && ic.sendKeyEvent(up)
        } catch (_: Exception) {
            false
        }
    }

    private fun performBackspaceDelete() {
        if (literal.isNotEmpty()) {
            gestureWordMatches = null // edit manual membatalkan "kandidat gestur" — kembali ke mode prefix
            literal.deleteCharAt(literal.length - 1)
            if (digits.isNotEmpty()) digits.deleteCharAt(digits.length - 1)
            lastTypedDefault = null
            refreshSuggestions(resetIndex = false)
            return
        }
        if (digits.isNotEmpty()) {
            digits.deleteCharAt(digits.length - 1)
            refreshSuggestions(resetIndex = false)
            return
        }
        if (!sendDeleteKey()) {
            try { currentInputConnection?.deleteSurroundingText(1, 0) } catch (_: Exception) {}
        }
    }

    /** KEYCODE_FORWARD_DEL: menghapus karakter di KANAN kursor. */
    private fun sendForwardDeleteKey(): Boolean {
        val ic = currentInputConnection ?: return false
        return try {
            val now = System.currentTimeMillis()
            val down = KeyEvent(now, now, KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_FORWARD_DEL, 0)
            val up = KeyEvent(now, now, KeyEvent.ACTION_UP, KeyEvent.KEYCODE_FORWARD_DEL, 0)
            ic.sendKeyEvent(down) && ic.sendKeyEvent(up)
        } catch (_: Exception) {
            false
        }
    }

    private fun deleteForwardChar() {
        flushComposing()
        if (!sendForwardDeleteKey()) {
            try { currentInputConnection?.deleteSurroundingText(0, 1) } catch (_: Exception) {}
        }
    }

    // stash untuk "hapus semua" -> "kembalikan" (swipe bawah)
    private var lastDeletedAll: String? = null

    private fun deleteAllTextInField() {
        flushComposing()
        try {
            val ic = currentInputConnection ?: return
            val before = ic.getTextBeforeCursor(100000, 0)?.toString() ?: ""
            val after = ic.getTextAfterCursor(100000, 0)?.toString() ?: ""
            val all = before + after
            if (all.isEmpty()) {
                showTempMessage("Tidak ada teks")
                return
            }
            lastDeletedAll = all
            ic.beginBatchEdit()
            ic.deleteSurroundingText(before.length, after.length)
            ic.endBatchEdit()
            showTempMessage("Semua teks dihapus — gesek bawah untuk mengembalikan")
        } catch (_: Exception) {
            lastDeletedAll = null
        }
    }

    private fun restoreDeletedAll() {
        val stash = lastDeletedAll ?: run { showTempMessage("Tidak ada teks yang dihapus"); return }
        try {
            val ic = currentInputConnection ?: return
            ic.beginBatchEdit()
            ic.commitText(stash, 1)
            try { ic.setSelection(stash.length, stash.length) } catch (_: Exception) {}
            ic.endBatchEdit()
            lastDeletedAll = null
            showTempMessage("Teks dikembalikan")
        } catch (_: Exception) {
        }
    }

    private fun deleteWord() {
        if (literal.isNotEmpty() || digits.isNotEmpty()) {
            clearComposing()
            showTempMessage("Kata dihapus")
            return
        }
        try {
            val before = currentInputConnection?.getTextBeforeCursor(80, 0)?.toString() ?: return
            val trimmed = before.trimEnd()
            val lastBreak = trimmed.lastIndexOfAny(WORD_BREAKS)
            val start = if (lastBreak < 0) 0 else lastBreak + 1
            val count = (trimmed.length - start).coerceAtLeast(1) + (before.length - trimmed.length)
            currentInputConnection?.deleteSurroundingText(count, 0)
        } catch (_: Exception) {
        }
    }

    // ================= shift / mode angka =================

    private fun cycleShiftTap() {
        capsState = when (capsState) {
            2 -> 0
            1 -> 0
            else -> 1
        }
        updateQwertyFnLabels()
        refreshSuggestions(resetIndex = false)
    }

    private fun toggleCapsLock() {
        capsState = if (capsState == 2) 0 else 2
        updateQwertyFnLabels()
        refreshSuggestions(resetIndex = false)
    }

    private fun toggleDigitMode() {
        if (isQwertyMode()) { qwertyToggleFn(); return }
        digitMode = !digitMode
        if (digitMode) {
            digits.clear()
            literal.clear()
        }
        showTempMessage(if (digitMode) "Mode angka 123" else "Mode huruf")
        refreshSuggestions(resetIndex = true)
        updateVoiceModeRail()
    }


    // ================= panel simbol / emoji / menu =================

    private fun togglePanel(mode: Int) {
        if (panel.visibility == View.VISIBLE && panelMode == mode) {
            hidePanel()
        } else {
            showPanel(mode)
        }
    }

    private fun showPanel(mode: Int) {
        panelMode = mode
        panelGrid.removeAllViews()
        hideQuickBar()
        when (mode) {
            1 -> buildSymbolGrid()
            2 -> buildEmojiGrid()
            else -> buildMenuGrid()
        }
        panel.visibility = View.VISIBLE
        updateVoiceModeRail()
    }

    private fun hidePanel() {
        if (!::panel.isInitialized) return
        panel.visibility = View.GONE
        panelMode = 0
        updateVoiceModeRail()
    }

    private fun gridCellParams(span: Int, weight: Float): GridLayout.LayoutParams {
        val colSpec = GridLayout.spec(GridLayout.UNDEFINED, span, weight)
        val rowSpec = GridLayout.spec(GridLayout.UNDEFINED, 1, 1f)
        return GridLayout.LayoutParams(colSpec, rowSpec)
    }

    private fun buildSymbolGrid() {
        panelTitle.text = "Simbol"
        panelGrid.columnCount = 8
        panelGrid.rowCount = (SYMBOLS.size + 7) / 8
        SYMBOLS.forEach { sym ->
            val tv = TextView(this)
            tv.text = sym
            tv.gravity = Gravity.CENTER
            tv.setTextColor(0xFF37342F.toInt())
            tv.setBackgroundResource(R.drawable.gta_panel_item_bg)
            tv.textSize = 17f
            tv.setPadding(0, dp(8), 0, dp(8))
            tv.isClickable = true
            tv.setOnClickListener {
                tick(it)
                flushComposing()
                commitDirect(sym)
            }
            tv.layoutParams = gridCellParams(1, 1f)
            panelGrid.addView(tv)
        }
    }

    private fun buildEmojiGrid() {
        panelTitle.text = "Emoji"
        panelGrid.columnCount = 8
        panelGrid.rowCount = (EMOJIS.size + 7) / 8
        EMOJIS.forEach { emoji ->
            val tv = TextView(this)
            tv.text = emoji
            tv.gravity = Gravity.CENTER
            tv.textSize = 22f
            tv.setPadding(0, dp(6), 0, dp(6))
            tv.isClickable = true
            tv.setOnClickListener {
                tick(it)
                flushComposing()
                commitDirect(emoji)
            }
            tv.layoutParams = gridCellParams(1, 1f)
            panelGrid.addView(tv)
        }
    }

    private fun buildMenuGrid() {
        panelTitle.text = "Menu cepat"
        panelGrid.columnCount = 1
        panelGrid.rowCount = 3
        val widthPx = if (contentRoot.width > 0) contentRoot.width - dp(24) else resources.displayMetrics.widthPixels - dp(24)
        val items = listOf(
            Triple("⚙  Setelan keyboard", {
                hidePanel()
                openKeyboardSettings()
            }, ""),
            Triple("🤏  Satu tangan: " + oneHandLabel(), {
                cycleOneHand()
                applyLayoutOptions(contentRoot)
                showPanel(3)
            }, ""),
            Triple("🌐  Bahasa dikte: " + dictationLangLabel(), {
                toggleDictationLang()
                showPanel(3)
            }, ""),
        )
        items.forEach { (label, action, _) ->
            val tv = TextView(this)
            tv.text = label
            tv.gravity = Gravity.CENTER_VERTICAL
            tv.setTextColor(0xFF37342F.toInt())
            tv.setBackgroundResource(R.drawable.gta_panel_item_bg)
            tv.textSize = 15f
            tv.setPadding(dp(14), dp(14), dp(14), dp(14))
            tv.isClickable = true
            tv.setOnClickListener {
                tick(it)
                action()
            }
            tv.layoutParams = GridLayout.LayoutParams(
                GridLayout.spec(GridLayout.UNDEFINED, 1, 1f),
                GridLayout.spec(GridLayout.UNDEFINED, 1, 1f),
            ).apply { width = widthPx }
            panelGrid.addView(tv)
        }
    }

    private fun oneHandLabel(): String = when (oneHandMode()) {
        1 -> "kiri"
        2 -> "kanan"
        else -> "nonaktif"
    }

    private fun dictationLangLabel(): String =
        if (dictationLang() == "id-ID") "Indonesia" else "English (US)"

    private fun cycleOneHand() {
        val next = (oneHandMode() + 1) % 3
        prefs().edit().putInt(KEY_ONE_HAND, next).apply()
        showTempMessage(
            when (next) {
                1 -> "Satu tangan: kiri"
                2 -> "Satu tangan: kanan"
                else -> "Satu tangan nonaktif"
            }
        )
    }

    private fun toggleDictationLang() {
        val next = if (dictationLang() == "id-ID") "en-US" else "id-ID"
        prefs().edit().putString(KEY_DICTATION_LANG, next).apply()
        showTempMessage("Bahasa dikte: " + dictationLangLabel())
    }

    // ================= laci aksi cepat =================

    private fun toggleQuickBar() {
        if (!::quickBar.isInitialized) return
        quickBar.visibility = if (quickBar.visibility == View.VISIBLE) View.GONE else View.VISIBLE
    }

    private fun hideQuickBar() {
        if (!::quickBar.isInitialized) return
        quickBar.visibility = View.GONE
    }

    /** Potong teks terpilih (memakai aksi konteks bawaan field). */
    private fun cutSelectedText() {
        val ic = currentInputConnection
        if (ic == null) { showTempMessage("Field tidak tersedia"); return }
        val sel = try { ic.getSelectedText(0) } catch (_: Exception) { null }
        if (sel.isNullOrEmpty()) { showTempMessage("Tidak ada teks dipilih"); return }
        val ok = try { ic.performContextMenuAction(android.R.id.cut) } catch (_: Exception) { false }
        selectionMode = false
        updateStarSelectionStyle()
        showTempMessage(if (ok) "Teks dipotong" else "Potong tidak didukung field ini")
    }

    /** Salin teks terpilih (memakai aksi konteks bawaan field). */
    private fun copySelectedText() {
        val ic = currentInputConnection
        if (ic == null) { showTempMessage("Field tidak tersedia"); return }
        val sel = try { ic.getSelectedText(0) } catch (_: Exception) { null }
        if (sel.isNullOrEmpty()) { showTempMessage("Tidak ada teks dipilih"); return }
        val ok = try { ic.performContextMenuAction(android.R.id.copy) } catch (_: Exception) { false }
        showTempMessage(if (ok) "Teks disalin" else "Salin tidak didukung field ini")
    }

    private fun pasteFromClipboard() {
        try {
            val cm = applicationContext.getSystemService(Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
            val text = cm?.primaryClip
                ?.takeIf { it.itemCount > 0 }
                ?.getItemAt(0)
                ?.coerceToText(applicationContext)
                ?.toString()
                ?.trim()
            if (text.isNullOrEmpty()) {
                showTempMessage("Clipboard kosong")
                return
            }
            flushComposing()
            currentInputConnection?.commitText(text, 1)
            showTempMessage("Clipboard disisipkan")
        } catch (_: Exception) {
            showTempMessage("Clipboard tidak tersedia")
        }
    }

    private fun switchKeyboard() {
        try {
            val imm = applicationContext.getSystemService(Context.INPUT_METHOD_SERVICE) as? android.view.inputmethod.InputMethodManager
            imm?.showInputMethodPicker()
        } catch (_: Exception) {
            try {
                startActivity(
                    Intent(android.provider.Settings.ACTION_INPUT_METHOD_SETTINGS)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            } catch (_: Exception) {
                showTempMessage("Tidak bisa membuka pemilih keyboard")
            }
        }
    }

    private fun openKeyboardSettings() {
        try {
            startActivity(
                Intent(this, T9KeyboardActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        } catch (_: Exception) {
            showTempMessage("Tidak bisa membuka Setelan")
        }
    }

    // ================= layout opsional (tangan kiri / satu tangan) =================

    private fun applyLayoutOptions(root: View, isNewView: Boolean = false) {
        val body = root.findViewById<LinearLayout>(R.id.kbdBody)
        val oneHand = oneHandMode()
        if (oneHand != 0) {
            val screenW = resources.displayMetrics.widthPixels
            val lp = FrameLayout.LayoutParams((screenW * 0.80f).toInt(), FrameLayout.LayoutParams.MATCH_PARENT)
            lp.gravity = if (oneHand == 1) Gravity.START else Gravity.END
            body.layoutParams = lp
        } else {
            body.layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT,
            )
        }
        if (isNewView && prefs().getBoolean(KEY_FLIP, false)) {
            flipHorizontalRows(root)
        }
        squarifyKeys(root)
    }

    /**
     * Persegi (v1.124): lebar tiap keypad = 1/6 lebar konten baki; layar & voice = 2 unit.
     * Tinggi tiap keypad = lebarnya (dihitung dari lebar nyata yang dipakai applyLayoutOptions),
     * sehingga Voice key = tinggi keypad lain, dan tinggi total keyboard = isi (bukan 292dp).
     */
    private fun squarifyKeys(root: View) {
        val tray = root.findViewById<LinearLayout>(R.id.kbdTray) ?: return
        val screenW = resources.displayMetrics.widthPixels
        // satu tangan: applyLayoutOptions mengganti lebar body jadi 80% & membuang margin asal
        if (isQwertyMode()) {
            // mode QWERTY: baris 0 (layar) = 54dp; baris tuts = (baki/12)+2dp (grid ortho 1u)
            val bodyW = if (oneHandMode() != 0) (screenW * 0.8f).toInt() else screenW - dp(12)
            val contentW = bodyW - dp(18) - dp(5)
            val unit = (contentW - dp(12)) / 12 + dp(2)
            for (i in 0 until tray.childCount) {
                val child = tray.getChildAt(i)
                val lp = child.layoutParams as? LinearLayout.LayoutParams ?: continue
                lp.height = when {
                    i == 0 -> dp(54)
                    i == tray.childCount - 1 -> unit + dp(2)
                    else -> LinearLayout.LayoutParams.WRAP_CONTENT
                }
                lp.weight = 0f
                child.layoutParams = lp
            }
            val pages = listOfNotNull(tray.findViewById<LinearLayout>(R.id.qwertyLetters))
            for (page in pages) {
                for (r in 0 until page.childCount) {
                    val row = page.getChildAt(r)
                    val lp = row.layoutParams as? LinearLayout.LayoutParams ?: continue
                    lp.height = unit
                    lp.weight = 0f
                    row.layoutParams = lp
                }
            }
            val trayLp = tray.layoutParams as LinearLayout.LayoutParams
            trayLp.height = LinearLayout.LayoutParams.WRAP_CONTENT
            trayLp.weight = 0f
            tray.layoutParams = trayLp
            val body = root.findViewById<View>(R.id.kbdBody)
            if (body != null) {
                val bodyLp = body.layoutParams as FrameLayout.LayoutParams
                bodyLp.height = FrameLayout.LayoutParams.WRAP_CONTENT
                body.layoutParams = bodyLp
            }
            root.post { positionBezelExtras(root) }
            return
        }
        val bodyW = if (oneHandMode() != 0) (screenW * 0.8f).toInt() else screenW - dp(12)
        val contentW = bodyW - dp(18) - dp(5) // padding body + padding baki
        val unit = (contentW - dp(12)) / 6 + dp(2) // +2dp, mengompensasi margin 1dp tiap sisi tuts
        for (i in 0 until tray.childCount) {
            val row = tray.getChildAt(i)
            val lp = row.layoutParams as? LinearLayout.LayoutParams ?: continue
            lp.height = unit
            lp.weight = 0f
            row.layoutParams = lp
        }
        val trayLp = tray.layoutParams as LinearLayout.LayoutParams
        trayLp.height = LinearLayout.LayoutParams.WRAP_CONTENT
        trayLp.weight = 0f
        tray.layoutParams = trayLp
        val body = root.findViewById<View>(R.id.kbdBody)
        if (body != null) {
            val bodyLp = body.layoutParams as FrameLayout.LayoutParams
            bodyLp.height = FrameLayout.LayoutParams.WRAP_CONTENT
            body.layoutParams = bodyLp
        }
        // Posisikan grille (di bawah tombol 8-9) & lubang mic (di bawah tombol #) setelah layout,
        // diukur dari lebar baki yang sebenarnya supaya akurat di semua lebar layar.
        root.post { positionBezelExtras(root) }
    }

    /** Grille di tengah tombol 8–9 (kolom 4–5, titik tengah = 4 unit); mic di tengah tombol # (kolom 6). */
    private fun positionBezelExtras(root: View) {
        val tray = root.findViewById<LinearLayout>(R.id.kbdTray) ?: return
        val bezel = root.findViewById<LinearLayout>(R.id.kbdBezel) ?: return
        if (tray.width <= 0) return
        val contentW = tray.width - tray.paddingLeft - tray.paddingRight
        val pitch = if (isQwertyMode()) contentW / 12f else contentW / 6f
        // origin area keypad relatif thd bezel (bezel paddingStart 4dp, tray padding 2.5dp)
        val origin = dp(2) - dp(4) // ≈ -0.25mm; cukup presisi untuk bezel
        val fieldBox = bezel.getChildAt(0) ?: return
        val wordmark = bezel.getChildAt(1) ?: return
        val spacerL = root.findViewById<View>(R.id.kbdBezelSpacer) ?: return
        val grille = root.findViewById<View>(R.id.kbdBezelGrille) ?: return
        val spacerM = root.findViewById<View>(R.id.kbdBezelGap) ?: return
        val hole = root.findViewById<View>(R.id.kbdBezelHole) ?: return
        val wordLp = wordmark.layoutParams as? LinearLayout.LayoutParams ?: return
        val before = fieldBox.width + wordLp.marginStart + wordmark.width
        val targetGrilleCenter = origin + (if (isQwertyMode()) 6.0f else 4f) * pitch          // QWERTY: tengah grid (kolom G–H)
        val spacerLpx = (targetGrilleCenter - before - grille.width / 2f).toInt().coerceAtLeast(dp(2))
        spacerL.layoutParams = spacerL.layoutParams.also { lp -> lp.width = spacerLpx }
        val grilleEnd = before + spacerLpx + grille.width
        val targetHoleCenter = origin + (if (isQwertyMode()) 10.5f else 5.5f) * pitch       // QWERTY: dekat sisi kanan baki
        val spacerMpx = (targetHoleCenter - grilleEnd - hole.width / 2f).toInt().coerceAtLeast(dp(2))
        spacerM.layoutParams = spacerM.layoutParams.also { lp -> lp.width = spacerMpx }
        bezel.requestLayout()
    }

    /** Balik tata letak horizontal (layar, voice, NAV) ke sisi kanan untuk tangan kiri.
     *  Baris bertanda tag "letters" (huruf/angka QWERTY) TIDAK dibalik — urutan QWERTY harus tetap. */
    private fun flipHorizontalRows(view: View) {
        if (view is LinearLayout && view.orientation == LinearLayout.HORIZONTAL && view.tag != "letters") {
            val count = view.childCount
            if (count > 1) {
                val children = (0 until count).map { view.getChildAt(it) }
                view.removeAllViews()
                for (i in children.indices.reversed()) {
                    view.addView(children[i])
                }
            }
            return
        }
        if (view is android.view.ViewGroup) {
            for (i in 0 until view.childCount) {
                flipHorizontalRows(view.getChildAt(i))
            }
        }
    }

    // ================= NAV: pilih kata & mode pilih =================

    private fun toggleSelectionMode() {
        selectionMode = !selectionMode
        updateStarSelectionStyle()
        showTempMessage(if (selectionMode) "Mode pilih — NAV: gesek kiri/kanan = pilih kata, atas = pilih semua, bawah = pilih kalimat" else "Mode pilih nonaktif")
    }

    /** Mode pilih: HANYA glyph '*' yang oranye; bodi, wajah lingkaran, dan ikon cut/copy/paste tetap normal. */
    private fun updateStarSelectionStyle() {
        val root: View = try { contentRoot } catch (_: Exception) { return }
        try {
            val key = root.findViewById<View>(R.id.kbdKeyStar) ?: return
            key.setBackgroundResource(R.drawable.gta_key_func_bg)
            val glyph = findFirstTextView(key) ?: return
            if (selectionMode) {
                glyph.setTextColor(0xFFC2410C.toInt())
                glyph.setShadowLayer(0f, 0f, 0f, 0)
            } else {
                glyph.setTextColor(0xFF8B94B4.toInt())
                glyph.setShadowLayer(0.9f, 0f, 1.1f, 0xA6FFFFFF.toInt())
            }
            root.findViewById<View>(R.id.kbdStarFace)?.setBackgroundResource(R.drawable.gta_circle)
            for (iconId in intArrayOf(R.id.kbdStarIconCut, R.id.kbdStarIconCopy, R.id.kbdStarIconPaste)) {
                val icon = root.findViewById<android.widget.ImageView>(iconId) ?: continue
                icon.clearColorFilter()
            }
        } catch (_: Exception) {
        }
    }

    private fun findFirstTextView(view: View): TextView? {
        if (view is TextView) return view
        if (view is android.view.ViewGroup) {
            for (i in 0 until view.childCount) {
                val found = findFirstTextView(view.getChildAt(i))
                if (found != null) return found
            }
        }
        return null
    }

    /** Gestur NAV saat mode pilih: kiri = kata kiri, kanan = kata kanan, atas = pilih semua, bawah = kalimat. */
    private fun navSelectionGesture(dir: Int) {
        when (dir) {
            1 -> selectWordLeftOfCursor()
            2 -> selectWordRightOfCursor()
            3 -> selectAllText()
            4 -> selectSentenceAtCursor()
        }
    }

    private fun selectAllText() {
        val ic = currentInputConnection ?: return
        try {
            val before = ic.getTextBeforeCursor(100_000, 0)?.toString() ?: ""
            val after = ic.getTextAfterCursor(100_000, 0)?.toString() ?: ""
            val total = before.length + after.length
            if (total <= 0) return
            ic.setSelection(0, total)
            selectionMode = true
            updateStarSelectionStyle()
            showTempMessage("Semua teks dipilih")
        } catch (_: Exception) {
            showTempMessage("Tidak bisa memilih semua")
        }
    }

    /** Batas kata terakhir sebelum endPos (end = akhir kata tanpa spasi belakang). */
    private fun wordLeftBoundary(text: String, endPos: Int): Pair<Int, Int>? {
        var e = endPos.coerceIn(0, text.length)
        while (e > 0 && text[e - 1] in WORD_BREAKS) e--
        if (e <= 0) return null
        var s = e
        while (s > 0 && text[s - 1] !in WORD_BREAKS) s--
        return Pair(s, e)
    }

    /** Batas kata pertama setelah awal string (melewati pemisah di depan). */
    private fun wordRightBoundary(after: String): Pair<Int, Int>? {
        var s = 0
        while (s < after.length && after[s] in WORD_BREAKS) s++
        if (s >= after.length) return null
        var e = s
        while (e < after.length && after[e] !in WORD_BREAKS) e++
        return Pair(s, e)
    }

    private fun selectWordLeftOfCursor() {
        val ic = currentInputConnection ?: return
        try {
            val before = ic.getTextBeforeCursor(100_000, 0)?.toString() ?: ""
            val sel = ic.getSelectedText(0)
            if (!sel.isNullOrEmpty()) {
                val wb = wordLeftBoundary(before, before.length)
                if (wb == null) { showTempMessage("Awal teks"); return }
                ic.setSelection(wb.first, before.length + sel.length)
                selectionMode = true
                updateStarSelectionStyle()
                showTempMessage("Kata kiri ikut dipilih")
                return
            }
            val wb = wordLeftBoundary(before, before.length)
            if (wb == null) { showTempMessage("Awal teks — tidak ada kata di kiri"); return }
            ic.setSelection(wb.first, wb.second)
            selectionMode = true
            updateStarSelectionStyle()
            showTempMessage("Kata kiri dipilih")
        } catch (_: Exception) {
            showTempMessage("Gagal memilih kata")
        }
    }

    private fun selectWordRightOfCursor() {
        val ic = currentInputConnection ?: return
        try {
            val before = ic.getTextBeforeCursor(100_000, 0)?.toString() ?: ""
            val after = ic.getTextAfterCursor(100_000, 0)?.toString() ?: ""
            val sel = ic.getSelectedText(0)
            if (!sel.isNullOrEmpty()) {
                val wb = wordRightBoundary(after)
                if (wb == null) { showTempMessage("Akhir teks"); return }
                ic.setSelection(before.length, before.length + sel.length + wb.second)
                selectionMode = true
                updateStarSelectionStyle()
                showTempMessage("Kata kanan ikut dipilih")
                return
            }
            val wb = wordRightBoundary(after)
            if (wb == null) { showTempMessage("Akhir teks — tidak ada kata di kanan"); return }
            ic.setSelection(before.length + wb.first, before.length + wb.second)
            selectionMode = true
            updateStarSelectionStyle()
            showTempMessage("Kata kanan dipilih")
        } catch (_: Exception) {
            showTempMessage("Gagal memilih kata")
        }
    }

    private fun selectSentenceAtCursor() {
        val ic = currentInputConnection ?: return
        val sentEnds = charArrayOf('.', '!', '?', '\n')
        try {
            val before = ic.getTextBeforeCursor(100_000, 0)?.toString() ?: ""
            val after = ic.getTextAfterCursor(100_000, 0)?.toString() ?: ""
            val full = before + after
            val cur = before.length
            if (full.isEmpty()) return
            var start = 0
            for (i in cur - 1 downTo 0) {
                if (full[i] in sentEnds) { start = i + 1; break }
            }
            var end = full.length
            for (i in cur until full.length) {
                if (full[i] in sentEnds) { end = i + 1; break }
            }
            while (start < end && full[start] == ' ') start++
            if (start >= end) { showTempMessage("Tidak ada kalimat di sini"); return }
            ic.setSelection(start, end)
            selectionMode = true
            updateStarSelectionStyle()
            showTempMessage("Kalimat dipilih")
        } catch (_: Exception) {
            showTempMessage("Gagal memilih kalimat")
        }
    }

    private fun selectCurrentWord() {
        val ic = currentInputConnection ?: return
        try {
            val before = ic.getTextBeforeCursor(100_000, 0)?.toString() ?: ""
            val after = ic.getTextAfterCursor(100_000, 0)?.toString() ?: ""
            val sel = ic.getSelectedText(0)
            if (!sel.isNullOrEmpty()) {
                val end = before.length + sel.length
                ic.setSelection(end, end)
                selectionMode = false
                updateStarSelectionStyle()
                showTempMessage("Pilihan dibatalkan")
                return
            }
            if (before.isEmpty() && after.isEmpty()) return
            val lastBreak = before.lastIndexOfAny(WORD_BREAKS)
            val wordStart = if (lastBreak < 0) 0 else lastBreak + 1
            val breakAfter = after.indexOfAny(WORD_BREAKS)
            val wordEndRel = if (breakAfter < 0) after.length else breakAfter
            val start = wordStart
            val end = before.length + wordEndRel
            if (start < end) {
                ic.setSelection(start, end)
                selectionMode = true
                updateStarSelectionStyle()
                showTempMessage("Kata dipilih — NAV: gesek kiri = kata kiri, kanan = kata kanan, atas = pilih semua, bawah = kalimat")
            }
        } catch (_: Exception) {
            showTempMessage("Tidak bisa memilih kata")
        }
    }

    // ================= haptik & suara klik =================

    private fun vibrator(): android.os.Vibrator? = try {
        if (android.os.Build.VERSION.SDK_INT >= 31) {
            (getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? android.os.VibratorManager)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Context.VIBRATOR_SERVICE) as? android.os.Vibrator
        }
    } catch (_: Exception) {
        null
    }

    /**
     * Getar langsung lewat Vibrator API (butuh izin VIBRATE) — tidak bergantung pada
     * setelan "touch feedback" sistem, berbeda dengan View.performHapticFeedback.
     */
    private fun tick(view: View, strong: Boolean = false) {
        if (!hapticEnabled()) return
        val vib = vibrator()
        if (vib != null && vib.hasVibrator()) {
            try {
                if (android.os.Build.VERSION.SDK_INT >= 26) {
                    vib.vibrate(android.os.VibrationEffect.createOneShot(250L, 255))
                } else {
                    @Suppress("DEPRECATION")
                    vib.vibrate(250L)
                }
                return
            } catch (_: Exception) {
            }
        }
        try {
            view.performHapticFeedback(if (strong) HapticFeedbackConstants.LONG_PRESS else HapticFeedbackConstants.KEYBOARD_TAP)
        } catch (_: Exception) {
        }
    }

    private fun playTone(swipe: Boolean) {
        if (!keyClickEnabled()) return
        try {
            val tg = toneGen ?: ToneGenerator(AudioManager.STREAM_MUSIC, 55).also { toneGen = it }
            tg.startTone(if (swipe) ToneGenerator.TONE_PROP_ACK else ToneGenerator.TONE_PROP_BEEP, 22)
        } catch (_: Exception) {
        }
    }

    // ================= status kecil di layar hitam =================

    private fun showTempMessage(message: String) {
        if (listening) return
        micStatusView.text = message
        micStatusView.setTextColor(0xFFFFA03C.toInt())
        micStatusView.visibility = View.VISIBLE
        handler.removeCallbacks(tempMessageRunnable)
        handler.postDelayed(tempMessageRunnable, 3800)
    }

    private fun hideMicStatus() {
        micStatusView.visibility = View.GONE
        micStatusView.text = ""
    }

    private fun setMicListening(listeningNow: Boolean) {
        listening = listeningNow
        if (listeningNow) {
            hideMicStatus()
            hideVoiceCaption(immediate = true)
            screenContent?.visibility = View.GONE
            voiceWave?.visibility = View.VISIBLE
            voiceWave?.setLevel(0.08f)
            voiceWave?.start()
        } else {
            voiceWave?.stop()
            voiceWave?.visibility = View.GONE
            screenContent?.visibility = View.VISIBLE
        }
    }

    private fun showVoiceCaption(text: String, clearDelayMs: Long = 0L) {
        val cap = voiceCaption ?: return
        cap.text = text
        cap.visibility = if (text.isBlank()) View.GONE else View.VISIBLE
        voiceCaptionClearRunnable?.let { handler.removeCallbacks(it) }
        voiceCaptionClearRunnable = null
        if (clearDelayMs > 0L && text.isNotBlank()) {
            val r = Runnable {
                voiceCaption?.visibility = View.GONE
                voiceCaption?.text = ""
            }
            voiceCaptionClearRunnable = r
            handler.postDelayed(r, clearDelayMs)
        }
    }

    private fun hideVoiceCaption(immediate: Boolean = false) {
        voiceCaptionClearRunnable?.let { handler.removeCallbacks(it) }
        voiceCaptionClearRunnable = null
        if (immediate) {
            voiceCaption?.visibility = View.GONE
            voiceCaption?.text = ""
        }
    }

    // ================= voice typing =================

    /**
     * Alur baru: suara TIDAK langsung mengetik. Hasil dikte hanya ditampilkan di layar
     * keyboard; ketuk tombol voice lagi untuk memasukkan teksnya ke field.
     * - idle → ketuk: mulai dikte
     * - mendengarkan → ketuk: berhenti & hasil tampil di layar (belum diketik)
     * - hasil tampil (pending) → ketuk: teks dimasukkan ke field
     * - hasil tampil (pending) → tahan: hapus hasil tanpa mengetik
     */
    private fun handleVoiceTouch(v: View, ev: MotionEvent): Boolean {
        return when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                voiceDownTime = System.currentTimeMillis()
                voiceWasListening = listening
                voiceWasPending = pendingVoiceText != null
                cancelVoiceAutoCommit()
                if (!listening && pendingVoiceText == null) startDictation()
                tick(v)
                true
            }
            MotionEvent.ACTION_UP -> {
                val held = System.currentTimeMillis() - voiceDownTime
                if (held >= VOICE_HOLD_MS) {
                    if (listening) {
                        stopDictationAndCommit()
                    } else if (voiceWasPending) {
                        cancelVoiceAutoCommit()
                        pendingVoiceText = null
                        pendingVoiceRaw = null
                        hideVoiceCaption(immediate = true)
                        showTempMessage("Teks suara dihapus")
                    }
                } else {
                    if (voiceWasPending) {
                        commitPendingVoiceText()
                    } else if (voiceWasListening) {
                        stopDictationAndCommit()
                    }
                    // jika baru mulai, biarkan mendengarkan sampai ketuk lagi / timeout
                }
                true
            }
            MotionEvent.ACTION_CANCEL -> {
                if (listening) stopDictationAndCommit()
                true
            }
            else -> true
        }
    }

    /** Masukkan teks suara yang sedang tampil di layar keyboard ke field. */
    private fun commitPendingVoiceText(auto: Boolean = false) {
        val text = pendingVoiceText?.trim() ?: return
        cancelVoiceAutoCommit()
        pendingVoiceText = null
        pendingVoiceRaw = null
        hideVoiceCaption(immediate = true)
        if (auto) {
            try { micKey?.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS) } catch (_: Exception) {
            }
        }
        flushComposing()
        val endsClean = text.endsWith('.') || text.endsWith('!') || text.endsWith('?') ||
            text.endsWith(':') || text.endsWith(';') || text.endsWith('\n')
        val out = if (endsClean) text else "$text "
        try { currentInputConnection?.commitText(out, 1) } catch (_: Exception) {}
        // kata-kata dari dikte ikut masuk kamus pengguna (tanpa menambah frekuensi pilihan)
        for (w in text.lowercase().split(*WORD_BREAKS)) {
            if (w.length >= 2 && w.all { it in 'a'..'z' || it == '\'' || it == '-' }) {
                T9Dictionary.learnWord(applicationContext ?: this, w)
            }
        }
        capsState = if (text.endsWith('.') || text.endsWith('!') || text.endsWith('?')) 1 else 0
        updateQwertyFnLabels()
        refreshSuggestions(resetIndex = true)
        showTempMessage(if (auto) "Dimasukkan otomatis" else "Teks suara dimasukkan")
    }

    private fun startDictation() {
        try {
            if (!SpeechRecognizer.isRecognitionAvailable(this)) {
                showTempMessage("Voice typing tidak tersedia di perangkat ini")
                return
            }
            flushComposing()
            dictation?.destroy()
            val recognizer = SpeechRecognizer.createSpeechRecognizer(this)
            dictation = recognizer
            recognizer.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    setMicListening(true)
                }
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {
                    voiceWave?.setLevel(rmsdB)
                }
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() {
                    voiceWave?.stop()
                    showVoiceCaption("Memproses…", 0L)
                }
                override fun onError(error: Int) {
                    val msg = when (error) {
                        SpeechRecognizer.ERROR_NO_MATCH -> "Tidak ada kata terdeteksi"
                        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Waktu habis — coba lagi"
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Izin mikrofon belum diberikan"
                        SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Jaringan bermasalah — coba lagi"
                        SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Recognizer sibuk — coba lagi"
                        else -> "Voice gagal (kode $error)"
                    }
                    finishDictation()
                    if (pendingVoiceText == null) hideVoiceCaption(immediate = true)
                    showTempMessage(msg)
                }
                override fun onResults(results: Bundle?) {
                    val raw = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()?.trim().orEmpty()
                    handler.removeCallbacks(voiceTimeoutRunnable)
                    finishDictation()
                    if (raw.isEmpty()) {
                        if (pendingVoiceText == null) hideVoiceCaption(immediate = true)
                        showTempMessage("Tidak ada kata terdeteksi")
                        return
                    }
                    var text = normalizeVoiceCommands(raw)
                    if (capsState > 0) {
                        text = text.replaceFirstChar { if (it.isLowerCase()) it.uppercaseChar() else it }
                    }
                    pendingVoiceRaw = raw
                    pendingVoiceText = text
                    capsState = if (text.endsWith('.') || text.endsWith('!') || text.endsWith('?')) 1 else 0
                    updateQwertyFnLabels()
                    // hanya tampilkan di layar keyboard — belum diketik; ketuk voice lagi untuk memasukkan
                    showVoiceCaption(text, 0L)
                    scheduleVoiceAutoCommit()
                }
                override fun onPartialResults(partialResults: Bundle?) {
                    partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()?.let { partial ->
                            showVoiceCaption(partial, 0L)
                        }
                }
                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, dictationLang())
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            }
            recognizer.startListening(intent)
            setMicListening(true)
            handler.removeCallbacks(voiceTimeoutRunnable)
            handler.postDelayed(voiceTimeoutRunnable, VOICE_TIMEOUT_MS)
        } catch (_: Exception) {
            finishDictation()
            showTempMessage("Voice typing tidak tersedia")
        }
    }

    private fun stopDictationAndCommit() {
        handler.removeCallbacks(voiceTimeoutRunnable)
        try { dictation?.stopListening() } catch (_: Exception) { finishDictation() }
        showVoiceCaption("Memproses…", 0L)
    }

    // ================= mode voice (ABC/123/Sym) =================

    private fun voiceMode() = prefs().getInt(KEY_VOICE_MODE, 0).coerceIn(0, 2)

    private fun voiceModeLabel() = when (voiceMode()) {
        1 -> "Angka"
        2 -> "Simbol"
        else -> "Huruf"
    }

    /** Rail 123/ABC/Sym: mode konversi voice DAN mode ketikan (123=angka, ABC=huruf, Sym=panel Simbol). */
    private fun setVoiceMode(mode: Int) {
        prefs().edit().putInt(KEY_VOICE_MODE, mode.coerceIn(0, 2)).apply()
        // efek ketikan biasa: selaras dengan rail
        if (isQwertyMode()) {
            when (mode) {
                1 -> qwertySetFn(true)
                0 -> qwertySetFn(false)
                else -> {
                    qwertySetFn(false)
                    val panelVisible = try { panel.visibility == View.VISIBLE } catch (_: Exception) { false }
                    if (panelVisible && panelMode == 1) hidePanel() else showPanel(1)
                }
            }
        } else {
            when (mode) {
                1 -> { if (!digitMode) toggleDigitMode() else hidePanel() }
                0 -> { if (digitMode) toggleDigitMode() else hidePanel() }
                else -> {
                    if (digitMode) toggleDigitMode()
                    val panelVisible = try { panel.visibility == View.VISIBLE } catch (_: Exception) { false }
                    if (panelVisible && panelMode == 1) hidePanel() else showPanel(1)
                }
            }
        }
        updateVoiceModeRail()
        val raw = pendingVoiceRaw
        if (raw != null && pendingVoiceText != null) {
            val text = normalizeVoiceCommands(raw, voiceMode())
            pendingVoiceText = text
            capsState = if (text.endsWith('.') || text.endsWith('!') || text.endsWith('?')) 1 else 0
            updateQwertyFnLabels()
            if (voiceAutoCommitLeft > 0) {
                showVoiceCaption("$text\n(masuk otomatis $voiceAutoCommitLeft)")
            } else {
                showVoiceCaption(text)
            }
        }
        try { micKey?.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP) } catch (_: Exception) {
        }
        showTempMessage("Mode voice: ${voiceModeLabel()}")
    }

    private fun updateVoiceModeRail() {
        val panelSym = try { panel.visibility == View.VISIBLE && panelMode == 1 } catch (_: Exception) { false }
        val display = when {
            isQwertyMode() -> if (qwertyFnActive) 1 else if (panelSym) 2 else 0
            panelSym -> 2
            digitMode -> 1
            else -> voiceMode()
        }
        fun style(tv: TextView?, active: Boolean) {
            if (tv == null) return
            if (active) {
                tv.setBackgroundResource(R.drawable.gta_voice_mode_active)
                tv.setTextColor(0xFFFFFFFF.toInt())
            } else {
                tv.setBackgroundResource(0)
                tv.setTextColor(0xFF8F8E8A.toInt())
            }
        }
        style(voiceMode123, display == 1)
        style(voiceModeAbc, display == 0)
        style(voiceModeSym, display == 2)
    }

    // ================= voice: masuk otomatis (hitung mundur) =================

    private fun voiceAutoCommitEnabled() = prefs().getBoolean(KEY_VOICE_AUTO_COMMIT, true)

    private fun voiceAutoCommitSec() = prefs().getInt(KEY_VOICE_AUTO_COMMIT_SEC, 1).coerceIn(1, 5)

    /** Mulai hitung mundur; hasil dikte masuk sendiri saat habis. Ketuk tuts apa pun membatalkan mundur. */
    private fun scheduleVoiceAutoCommit() {
        cancelVoiceAutoCommit()
        val t = pendingVoiceText ?: return
        if (!voiceAutoCommitEnabled()) return
        val sec = voiceAutoCommitSec()
        voiceAutoCommitLeft = sec
        if (voiceAutoCommitLeft > 0) {
            showVoiceCaption("$t\n(masuk otomatis $sec)")
            handler.postDelayed(voiceAutoCommitRunnable, sec * 1000L)
            handler.postDelayed(voiceCountdownTick, 1000L)
        }
    }

    private fun cancelVoiceAutoCommit() {
        handler.removeCallbacks(voiceAutoCommitRunnable)
        handler.removeCallbacks(voiceCountdownTick)
        val hadCountdown = voiceAutoCommitLeft > 0
        voiceAutoCommitLeft = 0
        // kembalikan caption ke teks polos (tanpa sufiks hitung mundur)
        if (hadCountdown) pendingVoiceText?.let { showVoiceCaption(it) }
    }

    /**
     * Perintah suara & angka: mengubah kata bilangan/simbol lisan menjadi karakter.
     * Catatan: SpeechRecognizer tidak menyediakan nada/intonasi — tanda baca tidak bisa
     * ditentukan dari intonasi; gunakan perintah lisan ("titik", "koma", dst.).
     * Contoh: "besok saya bayar seratus lima puluh ribu titik" -> "Besok saya bayar 150000."
     */
    private fun normalizeVoiceCommands(raw: String): String = normalizeVoiceCommands(raw, voiceMode())

    /**
     * Mode konversi voice (rail di kanan layar):
     * - ABC (0): huruf apa adanya; hanya perintah tanda baca lisan yang berlaku.
     * - 123 (1): + konversi kata bilangan (seratus lima puluh ribu -> 150000).
     * - Sym (2): + konversi kata simbol (plus -> +, kali -> x, dst.).
     */
    private fun normalizeVoiceCommands(raw: String, mode: Int): String {
        var s = raw.trim()
        if (s.isEmpty()) return s
        // tanda baca lisan: selalu berlaku di semua mode
        val multi = listOf(
            "tanda tanya" to "?", "tanda seru" to "!", "titik dua" to ":", "titik koma" to ";",
            "sama dengan" to "=", "kurung buka" to "(", "kurung tutup" to ")",
            "garis miring" to "/",
        )
        for ((k, v) in multi) {
            s = s.replace(Regex("(?i)\\b" + Regex.escape(k) + "\\b"), v)
        }
        val punctuation = listOf(
            "titik" to ".", "koma" to ",",
        )
        for ((k, v) in punctuation) {
            s = s.replace(Regex("(?i)\\b" + Regex.escape(k) + "\\b"), v)
        }
        // simbol kata: hanya mode Sym
        if (mode == 2) {
            val single = listOf(
                "plus" to "+", "minus" to "-", "tambah" to "+", "kurang" to "-",
                "kali" to "×", "bagi" to "÷", "persen" to "%",
                "bintang" to "*", "pagar" to "#",
            )
            for ((k, v) in single) {
                s = s.replace(Regex("(?i)\\b" + Regex.escape(k) + "\\b"), v)
            }
        }
        // kata bilangan: hanya mode 123
        if (mode == 1) {
            s = convertNumberWords(s)
        }
        s = s.replace(Regex("(?i)[ ]*baris baru[ ]*"), "\n")
        // rapikan spasi di sekitar tanda baca
        s = s.replace(Regex("[ \t]+([.,?!:;%])"), "\$1")
        s = s.replace(Regex("([(])\\s+"), "\$1")
        s = s.replace(Regex("\\s+([)])"), "\$1")
        s = s.replace(Regex(" {2,}"), " ")
        // kapital setelah akhir kalimat & di awal teks
        s = s.replace(Regex("([.!?])\\s+([a-zà-ÿ])")) { m ->
            m.groupValues[1] + " " + m.groupValues[2].uppercase()
        }
        s = s.trim()
        if (s.isNotEmpty()) s = s.replaceFirstChar { if (it.isLowerCase()) it.uppercaseChar() else it }
        return s
    }

    /**
     * Konversi kata bilangan Indonesia ("seratus lima puluh ribu" -> 150000).
     * Algoritma: unit berjalan; puluh/ratus hanya men-skala digit terakhir,
     * ribu/juta men-skala seluruh unit.
     */
    private val numberWords: Map<String, Long> = mapOf(
        "nol" to 0, "satu" to 1, "dua" to 2, "tiga" to 3, "empat" to 4, "lima" to 5,
        "enam" to 6, "tujuh" to 7, "delapan" to 8, "sembilan" to 9, "sepuluh" to 10,
        "sebelas" to 11, "seratus" to 100, "seribu" to 1000, "sejuta" to 1_000_000L,
        "belas" to -11, "puluh" to -10, "ratus" to -100, "ribu" to -1000, "juta" to -1_000_000L,
    )

    private fun convertNumberWords(s: String): String {
        val tokens = s.split(Regex("\\s+"))
        val out = StringBuilder()
        var i = 0
        fun isNum(t: String) = numberWords.containsKey(t.lowercase())
        while (i < tokens.size) {
            val tok = tokens[i]
            if (tok.isNotEmpty() && isNum(tok)) {
                var current = 0L
                var total = 0L
                var j = i
                while (j < tokens.size && isNum(tokens[j])) {
                    val t = tokens[j].lowercase()
                    val v = numberWords.getValue(t)
                    when {
                        v >= 0 -> current += v
                        t == "belas" -> current = 10L + if (current == 0L) 1L else current
                        t == "puluh" -> current = (current - current % 10) + ((if (current % 10 == 0L) 1L else current % 10) * 10L)
                        t == "ratus" -> current = (current - current % 10) + ((if (current % 10 == 0L) 1L else current % 10) * 100L)
                        t == "ribu" -> { total += (if (current == 0L) 1L else current) * 1000L; current = 0 }
                        t == "juta" -> { total += (if (current == 0L) 1L else current) * 1_000_000L; current = 0 }
                    }
                    j++
                }
                total += current
                if (out.isNotEmpty()) out.append(' ')
                out.append(total)
                i = j
            } else {
                if (out.isNotEmpty()) out.append(' ')
                out.append(tok)
                i++
            }
        }
        return out.toString()
    }

    private fun cancelDictation() {
        handler.removeCallbacks(voiceTimeoutRunnable)
        cancelVoiceAutoCommit()
        pendingVoiceText = null
        pendingVoiceRaw = null
        if (!listening && dictation == null) return
        try { dictation?.cancel() } catch (_: Exception) {}
        finishDictation()
    }

    private fun finishDictation() {
        listening = false
        voiceWave?.stop()
        voiceWave?.visibility = View.GONE
        screenContent?.visibility = View.VISIBLE
        handler.removeCallbacks(voiceTimeoutRunnable)
        try { dictation?.destroy() } catch (_: Exception) {}
        dictation = null
        hideMicStatus()
    }
}
