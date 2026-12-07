package com.gt30pro.launcher

import android.content.Intent
import android.inputmethodservice.InputMethodService
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.TextView
import kotlin.math.abs

/**
 * Keyboard T9 — 10-key ala Nokia untuk GT30 Pro Launcher (super app).
 *
 * - Ketuk: multi-tap (tekan berulang utk a→b→c…; 1 = ".,?!:;1"; tahan tuts angka = angka)
 * - Geser (slide-tap): dekode urutan tuts -> kamus Bahasa Indonesia (wordfreq, CC BY-SA)
 * - Bar saran: 3 kandidat kata tercocok (spasi = komit saran teratas)
 * - 🎤: voice typing (SpeechRecognizer id-ID) — BUKAN perintah, tidak digerbangi Voice Match
 *
 * Catatan: decoder slide memakai URUTAN tuts yang disentuh (bukan geometri piksel) —
 * lazim untuk 10-key, cukup akurat, dan tidak membutuhkan model STT tambahan.
 */
class T9InputMethodService : InputMethodService() {

    companion object {
        private const val MULTI_TAP_TIMEOUT_MS = 650L
        private const val LONG_PRESS_DIGIT_MS = 450L
        private const val SWIPE_SLOP_DP = 22f

        private fun isLetterToken(token: String): Boolean =
            token.length == 1 && token[0] in '1'..'9'

        private val CYCLES: Map<Char, String> = mapOf(
            '1' to ".,?!:;1",
            '2' to "abc2", '3' to "def3", '4' to "ghi4",
            '5' to "jkl5", '6' to "mno6", '7' to "pqrs7",
            '8' to "tuv8", '9' to "wxyz9",
        )

        const val T9_PREFS = "t9_prefs"
        const val KEY_VOICE_BUTTON = "voice_button"
        const val KEY_SUGGESTIONS = "suggestions"
        const val KEY_AUTO_CAPS = "auto_caps"

        private const val KEY_SHIFT = "SHIFT"
        private const val KEY_BACKSPACE = "BACKSPACE"
        private const val KEY_ENTER = "ENTER"
        private const val KEY_MIC = "MIC"
        private const val KEY_ZERO = "0"
        private const val KEY_DOT = "DOT"

        // token tuts -> id view di ime_t9.xml
        private val KEY_VIEW_IDS = mapOf(
            "1" to R.id.t9Key1, "2" to R.id.t9Key2, "3" to R.id.t9Key3,
            "4" to R.id.t9Key4, "5" to R.id.t9Key5, "6" to R.id.t9Key6,
            "7" to R.id.t9Key7, "8" to R.id.t9Key8, "9" to R.id.t9Key9,
            "0" to R.id.t9Key0, "DOT" to R.id.t9KeyDot,
            KEY_SHIFT to R.id.t9KeyShift, KEY_BACKSPACE to R.id.t9KeyBackspace,
            KEY_ENTER to R.id.t9KeyEnter, KEY_MIC to R.id.t9KeyMic,
        )
    }

    private lateinit var suggestViews: List<TextView>
    private lateinit var statusView: TextView
    private lateinit var shiftLabel: TextView
    private lateinit var micKey: View
    private lateinit var padView: View
    private lateinit var contentRoot: View

    // status kata yang sedang diketik
    private val digits = StringBuilder()
    private val literal = StringBuilder()
    private var pendingKey: Char = '0'
    private var pendingCycle = 0
    private var pendingActive = false
    private var lastTapMs = 0L
    private var capsState = 0 // 0 mati, 1 sekali kapital, 2 caps lock

    // state geser/slide
    private var swipeMode = false
    private var downTimeMs = 0L
    private var downRawX = 0f
    private var downRawY = 0f
    private var downKey: String? = null
    private val swipeSeq = StringBuilder()

    // voice typing
    private var dictation: SpeechRecognizer? = null
    private var listening = false

    private val handler = Handler(Looper.getMainLooper())
    private val pendingTimeout = Runnable { pendingActive = false }

    private fun keyboardPrefs() = applicationContext.getSharedPreferences(T9_PREFS, android.content.Context.MODE_PRIVATE)
    private fun suggestionsEnabled(): Boolean = keyboardPrefs().getBoolean(KEY_SUGGESTIONS, true)
    private fun voiceButtonEnabled(): Boolean = keyboardPrefs().getBoolean(KEY_VOICE_BUTTON, true)
    private fun autoCapsEnabled(): Boolean = keyboardPrefs().getBoolean(KEY_AUTO_CAPS, true)

    private fun applyVoiceButtonVisibility() {
        try {
            micKey.visibility = if (voiceButtonEnabled()) View.VISIBLE else View.GONE
        } catch (_: Exception) {
        }
    }

    override fun onCreate() {
        super.onCreate()
        T9Dictionary.ensureLoaded(applicationContext ?: this)
    }

    override fun onCreateInputView(): View {
        val inflater = LayoutInflater.from(this)
        val root = inflater.inflate(R.layout.ime_t9, null)
        contentRoot = root
        suggestViews = listOf(
            root.findViewById(R.id.t9Suggest1),
            root.findViewById(R.id.t9Suggest2),
            root.findViewById(R.id.t9Suggest3),
        )
        statusView = root.findViewById(R.id.t9Status)
        shiftLabel = root.findViewById(R.id.t9KeyShiftLabel)
        micKey = root.findViewById(R.id.t9KeyMic)
        padView = root.findViewById(R.id.t9TouchOverlay)

        suggestViews.forEach { sv ->
            sv.setOnClickListener {
                val word = sv.text?.toString().orEmpty()
                if (word.isNotEmpty()) commitWord(word)
            }
        }
        padView.setOnTouchListener { _, event -> handlePadTouch(event) }
        applyVoiceButtonVisibility()
        return root
    }

    override fun onStartInputView(editorInfo: EditorInfo, restarting: Boolean) {
        super.onStartInputView(editorInfo, restarting)
        cancelPending()
        digits.clear(); literal.clear()
        applyVoiceButtonVisibility()
        refreshSuggestions()
        capsState = if (autoCapsEnabled()) {
            try {
                val before = currentInputConnection?.getTextBeforeCursor(2, 0)?.toString()
                if (before == null || before.isEmpty() || before.endsWith(". ") || before.endsWith("! ") || before.endsWith("? ")) 1 else 0
            } catch (_: Exception) { 0 }
        } else {
            0
        }
        updateShiftLabel()
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        cancelDictation()
        cancelPending()
        digits.clear(); literal.clear()
        super.onFinishInputView(finishingInput)
    }

    override fun onDestroy() {
        cancelDictation()
        dictation?.destroy()
        dictation = null
        super.onDestroy()
    }

    // ---------- sentuhan pad: tap / long-press angka / slide ----------

    private fun handlePadTouch(event: MotionEvent): Boolean {
        val slopPx = SWIPE_SLOP_DP * resources.displayMetrics.density
        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                swipeMode = false
                downTimeMs = System.currentTimeMillis()
                downRawX = event.rawX; downRawY = event.rawY
                downKey = hitTest(event.rawX, event.rawY)
                swipeSeq.clear()
                downKey?.let { if (isLetterToken(it)) swipeSeq.append(it) }
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                val dx = abs(event.rawX - downRawX); val dy = abs(event.rawY - downRawY)
                if (!swipeMode && (dx > slopPx || dy > slopPx)) swipeMode = true
                if (swipeMode) {
                    val k = hitTest(event.rawX, event.rawY)
                    if (k != null && isLetterToken(k)) {
                        if (swipeSeq.isEmpty() || swipeSeq.last() != k[0]) swipeSeq.append(k)
                    }
                }
                return true
            }
            MotionEvent.ACTION_UP -> {
                if (swipeMode) {
                    val seq = swipeSeq.toString()
                    if (seq.length >= 2) decodeSwipe(seq)
                    swipeMode = false
                    swipeSeq.clear()
                    return true
                }
                val k = hitTest(event.rawX, event.rawY)
                if (k != null && k == downKey) {
                    val held = System.currentTimeMillis() - downTimeMs
                    if (held >= LONG_PRESS_DIGIT_MS && isLetterToken(k)) {
                        // tahan tuts = angka
                        literal.append(k)
                        refreshSuggestions()
                    } else {
                        onKeyToken(k)
                    }
                }
                return true
            }
            MotionEvent.ACTION_CANCEL -> {
                swipeMode = false; swipeSeq.clear(); return true
            }
        }
        return true
    }

    private fun hitTest(rawX: Float, rawY: Float): String? {
        val location = IntArray(2)
        for ((token, viewId) in KEY_VIEW_IDS) {
            val view = contentRoot.findViewById<View>(viewId) ?: continue
            view.getLocationOnScreen(location)
            if (rawX >= location[0] && rawX < location[0] + view.width &&
                rawY >= location[1] && rawY < location[1] + view.height) {
                return token
            }
        }
        return null
    }

    // ---------- logika tuts ----------

    private fun onKeyToken(token: String) {
        when (token) {
            KEY_SHIFT -> { capsState = (capsState + 1) % 3; updateShiftLabel(); refreshSuggestions() }
            KEY_BACKSPACE -> onBackspace()
            KEY_ENTER -> onEnter()
            KEY_MIC -> toggleDictation()
            KEY_ZERO -> onSpace()
            KEY_DOT -> onDot()
            else -> if (isLetterToken(token)) onLetterKey(token[0])
        }
    }

    private fun onLetterKey(key: Char) {
        val now = System.currentTimeMillis()
        if (pendingActive && pendingKey == key && now - lastTapMs <= MULTI_TAP_TIMEOUT_MS) {
            val cycle = CYCLES.getValue(key)
            pendingCycle = (pendingCycle + 1) % cycle.length
            literal.setCharAt(literal.length - 1, cased(cycle[pendingCycle]))
        } else {
            digits.append(key)
            pendingKey = key; pendingCycle = 0; pendingActive = true
            literal.append(cased(CYCLES.getValue(key)[0]))
            if (capsState == 1) { capsState = 0; updateShiftLabel() }
        }
        lastTapMs = now
        schedulePendingTimeout()
        refreshSuggestions()
    }

    private fun cased(c: Char): Char = if (capsState > 0) c.uppercaseChar() else c

    private fun updateShiftLabel() {
        shiftLabel.text = if (capsState == 2) "⇪" else "⇧"
        shiftLabel.setTextColor(if (capsState > 0) 0xFFB5765F.toInt() else 0xFF2B2F36.toInt())
    }

    private fun schedulePendingTimeout() {
        handler.removeCallbacks(pendingTimeout)
        handler.postDelayed(pendingTimeout, MULTI_TAP_TIMEOUT_MS)
    }

    private fun cancelPending() {
        pendingActive = false
        handler.removeCallbacks(pendingTimeout)
    }

    private fun wordForDisplay(word: String): String =
        if (capsState > 0) word.replaceFirstChar { it.uppercaseChar() } else word

    private fun refreshSuggestions() {
        val candidates = if (suggestionsEnabled() && digits.isNotEmpty()) T9Dictionary.suggestions(digits.toString(), 3) else emptyList()
        for (i in 0 until 3) {
            suggestViews[i].text = candidates.getOrNull(i)?.let { wordForDisplay(it) } ?: ""
        }
        val preview = when {
            literal.isNotEmpty() -> literal.toString()
            candidates.isNotEmpty() -> candidates.first()
            digits.isNotEmpty() -> digits.toString()
            else -> ""
        }
        try { currentInputConnection?.setComposingText(preview, 1) } catch (_: Exception) {}
    }

    private fun capsAfter(text: String) {
        val t = text.trimEnd()
        capsState = if (autoCapsEnabled() && (t.endsWith('.') || t.endsWith('!') || t.endsWith('?'))) 1 else 0
        updateShiftLabel()
    }

    private fun commitWord(word: String, trailingSpace: Boolean = true) {
        cancelPending()
        val out = wordForDisplay(word) + if (trailingSpace) " " else ""
        currentInputConnection?.commitText(out, 1)
        digits.clear(); literal.clear()
        if (capsState == 1) capsState = 0
        updateShiftLabel()
        refreshSuggestions()
    }

    private fun onSpace() {
        cancelPending()
        val candidates = if (suggestionsEnabled() && digits.isNotEmpty()) T9Dictionary.suggestions(digits.toString(), 3) else emptyList()
        when {
            candidates.isNotEmpty() -> commitWord(candidates.first(), trailingSpace = true)
            literal.isNotEmpty() -> {
                val text = literal.toString()
                currentInputConnection?.commitText("$text ", 1)
                digits.clear(); literal.clear()
                capsAfter("$text ")
                refreshSuggestions()
            }
            else -> currentInputConnection?.commitText(" ", 1)
        }
    }

    private fun onDot() {
        cancelPending()
        val candidates = if (suggestionsEnabled() && digits.isNotEmpty()) T9Dictionary.suggestions(digits.toString(), 3) else emptyList()
        if (candidates.isNotEmpty()) {
            val word = wordForDisplay(candidates.first())
            currentInputConnection?.commitText("$word. ", 1)
            digits.clear(); literal.clear()
            capsState = 1; updateShiftLabel()
            refreshSuggestions()
        } else {
            literal.append('.')
            refreshSuggestions()
        }
    }

    private fun onBackspace() {
        cancelDictation()
        if (digits.isNotEmpty() || literal.isNotEmpty()) {
            if (digits.isNotEmpty()) digits.deleteCharAt(digits.length - 1)
            if (literal.isNotEmpty()) literal.deleteCharAt(literal.length - 1)
            pendingActive = false
            refreshSuggestions()
        } else {
            currentInputConnection?.deleteSurroundingText(1, 0)
        }
    }

    private fun onEnter() {
        cancelPending()
        val action = currentInputEditorInfo?.imeOptions ?: 0
        val editorAction = action and EditorInfo.IME_MASK_ACTION
        if (editorAction != EditorInfo.IME_ACTION_NONE && editorAction != EditorInfo.IME_ACTION_UNSPECIFIED) {
            if (currentInputConnection?.performEditorAction(editorAction) != true) {
                currentInputConnection?.commitText("\n", 1)
            }
        } else {
            currentInputConnection?.commitText("\n", 1)
        }
    }

    private fun decodeSwipe(seq: String) {
        // finalisasi literal yang sedang diketik dulu
        if (literal.isNotEmpty()) {
            val text = literal.toString()
            currentInputConnection?.commitText("$text ", 1)
            literal.clear(); digits.clear()
        }
        digits.clear(); literal.clear()
        digits.append(seq)
        val candidates = if (suggestionsEnabled()) T9Dictionary.suggestions(seq, 3) else emptyList()
        for (i in 0 until 3) {
            suggestViews[i].text = candidates.getOrNull(i)?.let { wordForDisplay(it) } ?: ""
        }
        val preview = candidates.firstOrNull() ?: seq
        try { currentInputConnection?.setComposingText(preview, 1) } catch (_: Exception) {}
        if (candidates.isEmpty()) statusView.text = "Tidak ada kata cocok" else statusView.text = ""
    }

    // ---------- voice typing ----------

    private fun toggleDictation() {
        if (listening) { cancelDictation(); return }
        try {
            if (!SpeechRecognizer.isRecognitionAvailable(this)) {
                statusView.text = "Voice typing tidak tersedia di perangkat ini"
                return
            }
            dictation?.destroy()
            val recognizer = SpeechRecognizer.createSpeechRecognizer(this)
            dictation = recognizer
            recognizer.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    statusView.text = "Mendengarkan… (ketuk 🎤 lagi utk batal)"
                }
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() { statusView.text = "Memproses…" }
                override fun onError(error: Int) {
                    statusView.text = when (error) {
                        SpeechRecognizer.ERROR_NO_MATCH -> "Tidak ada kata terdeteksi"
                        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Waktu habis — coba lagi"
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Izin mikrofon belum diberikan"
                        SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Jaringan bermasalah — coba lagi"
                        SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Recognizer sibuk — coba lagi"
                        else -> "Voice gagal (kode $error)"
                    }
                    finishDictation()
                }
                override fun onResults(results: Bundle?) {
                    val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()?.trim().orEmpty()
                    if (text.isNotEmpty()) {
                        val out = if (capsState > 0) text.replaceFirstChar { it.uppercaseChar() } else text
                        currentInputConnection?.commitText(out, 1)
                        if (capsState == 1) { capsState = 0; updateShiftLabel() }
                    }
                    statusView.text = ""
                    finishDictation()
                }
                override fun onPartialResults(partialResults: Bundle?) {
                    partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()?.let {
                        try { currentInputConnection?.setComposingText(it, 1) } catch (_: Exception) {}
                    }
                }
                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "id-ID")
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            }
            recognizer.startListening(intent)
            listening = true
            micKey.setBackgroundColor(0xFF8F5B49.toInt())
        } catch (e: Exception) {
            statusView.text = "Voice typing tidak tersedia"
            finishDictation()
        }
    }

    private fun cancelDictation() {
        if (!listening && dictation == null) return
        try { dictation?.cancel() } catch (_: Exception) {}
        statusView.text = ""
        finishDictation()
    }

    private fun finishDictation() {
        listening = false
        try { dictation?.destroy() } catch (_: Exception) {}
        dictation = null
        try { micKey.setBackgroundResource(R.drawable.t9_key_accent_bg) } catch (_: Exception) {}
    }
}
