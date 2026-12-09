package com.gt30pro.launcher

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.provider.Settings
import android.Manifest
import android.content.pm.PackageManager
import android.view.View
import android.widget.TextView
import android.view.inputmethod.InputMethodManager
import android.widget.SeekBar

/**
 * Layar aplikasi GTKeyboard — ikon di grid/drawer launcher.
 * Menampilkan info keyboard, status terpasang/dipilih, tombol "Aktifkan" &
 * "Jadikan default", dan pengaturan tombol (voice, saran kata, kapital otomatis).
 *
 * Pemilihan default TIDAK bisa dipaksa aplikasi (butuh interaksi pengguna):
 * kita membuka pemilih IME sistem (InputMethodManager.showInputMethodPicker —
 * API publik, tanpa izin), lalu status disegarkan saat kembali (onResume).
 */
class T9KeyboardActivity : Activity() {

    companion object {
        const val REQUEST_MIC = 101
        const val PREFS = "t9_prefs"
        const val KEY_VOICE = "voice_button"
        const val KEY_SUGGEST = "suggestions"
        const val KEY_AUTOCAPS = "auto_caps"
        const val KEY_HAPTIC = "haptic"
        const val KEY_KEYCLICK = "key_click"
        const val KEY_FLIP = "flip_layout"
        const val KEY_ONE_HAND = "one_hand"
        const val KEY_SWIPE_SLOP_DP = "swipe_slop_dp"
        const val KEY_DOUBLE_TAP_MS = "double_tap_ms"
        const val KEY_VOICE_AUTO_COMMIT = "voice_auto_commit"
        const val KEY_VOICE_AUTO_COMMIT_SEC = "voice_auto_commit_sec"
    }

    private lateinit var statusText: TextView
    private lateinit var micStatus: TextView
    private lateinit var micAction: TextView
    private lateinit var enableButton: TextView
    private lateinit var defaultButton: TextView
    private lateinit var voiceToggle: ToggleView
    private lateinit var suggestToggle: ToggleView
    private lateinit var autoCapsToggle: ToggleView
    private lateinit var hapticToggle: ToggleView
    private lateinit var clickToggle: ToggleView
    private lateinit var flipToggle: ToggleView
    private lateinit var oneHandOff: TextView
    private lateinit var oneHandLeft: TextView
    private lateinit var oneHandRight: TextView
    private lateinit var swipeSeek: SeekBar
    private lateinit var swipeValue: TextView
    private lateinit var doubleTapSeek: SeekBar
    private lateinit var doubleTapValue: TextView
    private lateinit var voiceAutoToggle: ToggleView
    private lateinit var autoSec2: TextView
    private lateinit var autoSec5: TextView
    private lateinit var autoSec10: TextView

    private fun prefs() = getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    /** Getar uji langsung saat toggle haptic dihidupkan — bila tidak terasa, masalahnya di sistem/perangkat. */
    private fun testHaptic() {
        try {
            val vib = if (android.os.Build.VERSION.SDK_INT >= 31) {
                (getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? android.os.VibratorManager)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                getSystemService(Context.VIBRATOR_SERVICE) as? android.os.Vibrator
            }
            if (vib != null && vib.hasVibrator()) {
                if (android.os.Build.VERSION.SDK_INT >= 26) {
                    vib.vibrate(android.os.VibrationEffect.createOneShot(45L, 255))
                } else {
                    @Suppress("DEPRECATION")
                    vib.vibrate(45L)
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

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_t9_keyboard)

        statusText = findViewById(R.id.t9InfoStatus)
        enableButton = findViewById(R.id.t9EnableButton)
        defaultButton = findViewById(R.id.t9DefaultButton)

        findViewById<View>(R.id.t9BackAction).setOnClickListener { finish() }

        enableButton.setOnClickListener {
            try {
                startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
            } catch (_: Exception) {
                try { startActivity(Intent(Settings.ACTION_SETTINGS)) } catch (_: Exception) {}
            }
        }
        defaultButton.setOnClickListener { openImePicker() }

        micStatus = findViewById(R.id.t9MicStatus)
        micAction = findViewById(R.id.t9MicAction)
        micAction.setOnClickListener {
            try {
                requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), REQUEST_MIC)
            } catch (_: Exception) {
            }
        }

        voiceToggle = findViewById(R.id.t9VoiceToggle)
        suggestToggle = findViewById(R.id.t9SuggestToggle)
        autoCapsToggle = findViewById(R.id.t9AutoCapsToggle)
        listOf(voiceToggle, suggestToggle, autoCapsToggle).forEach { it.compact = true }
        voiceAutoToggle = findViewById(R.id.t9VoiceAutoToggle)
        voiceAutoToggle.compact = true
        voiceAutoToggle.setOnSwitchListener { on -> prefs().edit().putBoolean(KEY_VOICE_AUTO_COMMIT, on).apply() }
        voiceAutoToggle.setSwitchState(prefs().getBoolean(KEY_VOICE_AUTO_COMMIT, true), animate = false)
        autoSec2 = findViewById(R.id.t9AutoSec2)
        autoSec5 = findViewById(R.id.t9AutoSec5)
        autoSec10 = findViewById(R.id.t9AutoSec10)
        autoSec2.setOnClickListener { setAutoCommitSec(2) }
        autoSec5.setOnClickListener { setAutoCommitSec(5) }
        autoSec10.setOnClickListener { setAutoCommitSec(10) }
        updateAutoSecChips()

        voiceToggle.setOnSwitchListener { on -> prefs().edit().putBoolean(KEY_VOICE, on).apply() }
        suggestToggle.setOnSwitchListener { on -> prefs().edit().putBoolean(KEY_SUGGEST, on).apply() }
        autoCapsToggle.setOnSwitchListener { on -> prefs().edit().putBoolean(KEY_AUTOCAPS, on).apply() }
        voiceToggle.setSwitchState(prefs().getBoolean(KEY_VOICE, true), animate = false)
        suggestToggle.setSwitchState(prefs().getBoolean(KEY_SUGGEST, true), animate = false)
        autoCapsToggle.setSwitchState(prefs().getBoolean(KEY_AUTOCAPS, true), animate = false)

        hapticToggle = findViewById(R.id.t9HapticToggle)
        clickToggle = findViewById(R.id.t9ClickToggle)
        flipToggle = findViewById(R.id.t9FlipToggle)
        listOf(hapticToggle, clickToggle, flipToggle).forEach { it.compact = true }
        hapticToggle.setOnSwitchListener { on ->
            prefs().edit().putBoolean(KEY_HAPTIC, on).apply()
            if (on) testHaptic()
        }
        clickToggle.setOnSwitchListener { on -> prefs().edit().putBoolean(KEY_KEYCLICK, on).apply() }
        flipToggle.setOnSwitchListener { on -> prefs().edit().putBoolean(KEY_FLIP, on).apply() }
        hapticToggle.setSwitchState(prefs().getBoolean(KEY_HAPTIC, true), animate = false)
        clickToggle.setSwitchState(prefs().getBoolean(KEY_KEYCLICK, false), animate = false)
        flipToggle.setSwitchState(prefs().getBoolean(KEY_FLIP, false), animate = false)

        oneHandOff = findViewById(R.id.t9OneHandOff)
        oneHandLeft = findViewById(R.id.t9OneHandLeft)
        oneHandRight = findViewById(R.id.t9OneHandRight)
        oneHandOff.setOnClickListener { setOneHand(0) }
        oneHandLeft.setOnClickListener { setOneHand(1) }
        oneHandRight.setOnClickListener { setOneHand(2) }
        updateOneHandChips()

        swipeSeek = findViewById(R.id.t9SwipeSeek)
        swipeValue = findViewById(R.id.t9SwipeValue)
        val swipeDp = prefs().getInt(KEY_SWIPE_SLOP_DP, 18).coerceIn(12, 30)
        swipeSeek.progress = swipeDp - 12
        swipeValue.text = "$swipeDp dp"
        swipeSeek.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar, progress: Int, fromUser: Boolean) {
                val value = 12 + progress
                swipeValue.text = "$value dp"
                if (fromUser) prefs().edit().putInt(KEY_SWIPE_SLOP_DP, value).apply()
            }
            override fun onStartTrackingTouch(seekBar: SeekBar) {}
            override fun onStopTrackingTouch(seekBar: SeekBar) {}
        })

        doubleTapSeek = findViewById(R.id.t9DoubleTapSeek)
        doubleTapValue = findViewById(R.id.t9DoubleTapValue)
        val doubleTapMs = prefs().getInt(KEY_DOUBLE_TAP_MS, 320).coerceIn(180, 500)
        doubleTapSeek.progress = doubleTapMs - 180
        doubleTapValue.text = "$doubleTapMs ms"
        doubleTapSeek.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar, progress: Int, fromUser: Boolean) {
                val value = 180 + progress
                doubleTapValue.text = "$value ms"
                if (fromUser) prefs().edit().putInt(KEY_DOUBLE_TAP_MS, value).apply()
            }
            override fun onStartTrackingTouch(seekBar: SeekBar) {}
            override fun onStopTrackingTouch(seekBar: SeekBar) {}
        })

        try {
            val info = packageManager.getPackageInfo(packageName, 0)
            findViewById<TextView>(R.id.t9CreditText).text =
                "GT30 Pro Launcher v${info.versionName} (VC${info.longVersionCode}) — GTKeyboard"
        } catch (_: Exception) {
        }
    }

    override fun onResume() {
        super.onResume()
        refreshStatus()
        refreshMicPermission()
    }

    private fun refreshMicPermission() {
        val granted = checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        micStatus.text = if (granted) "Status: Diizinkan" else "Status: Belum diizinkan"
        micStatus.setTextColor(if (granted) Color.parseColor("#FF4E8B5E") else Color.parseColor("#FF8B909E"))
        micAction.text = if (granted) "✓" else "Izinkan"
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQUEST_MIC) refreshMicPermission()
    }

    private fun setAutoCommitSec(sec: Int) {
        prefs().edit().putInt(KEY_VOICE_AUTO_COMMIT_SEC, sec).apply()
        updateAutoSecChips()
    }

    private fun updateAutoSecChips() {
        val sec = prefs().getInt(KEY_VOICE_AUTO_COMMIT_SEC, 5).coerceIn(2, 10)
        val chips = listOf(2 to autoSec2, 5 to autoSec5, 10 to autoSec10)
        chips.forEach { (value, chip) ->
            val selected = value == sec
            chip.setBackgroundResource(if (selected) R.drawable.gta_chip_on else R.drawable.gta_chip_off)
            chip.setTextColor(if (selected) 0xFFFFFFFF.toInt() else 0xFF5B5B62.toInt())
        }
    }

    private fun setOneHand(mode: Int) {
        prefs().edit().putInt(KEY_ONE_HAND, mode).apply()
        updateOneHandChips()
    }

    private fun updateOneHandChips() {
        val mode = prefs().getInt(KEY_ONE_HAND, 0)
        val chips = listOf(oneHandOff, oneHandLeft, oneHandRight)
        chips.forEachIndexed { index, chip ->
            val selected = index == mode
            chip.setBackgroundResource(if (selected) R.drawable.gta_key_orange_bg else R.drawable.gta_chip_off)
            chip.setTextColor(if (selected) 0xFFFFFFFF.toInt() else 0xFF5B5B62.toInt())
        }
    }

    private fun imeState(): Int {
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager ?: return 0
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

    private fun refreshStatus() {
        when (imeState()) {
            2 -> {
                statusText.text = "Status: Aktif — dipakai sebagai keyboard perangkat"
                statusText.setTextColor(Color.parseColor("#FF4E8B5E"))
                enableButton.text = "Kelola keyboard"
            }
            1 -> {
                statusText.text = "Status: Terpasang — belum dipilih sebagai keyboard default"
                statusText.setTextColor(Color.parseColor("#FF8B909E"))
                enableButton.text = "Kelola keyboard"
            }
            else -> {
                statusText.text = "Status: Belum diaktifkan — ketuk Aktifkan lalu pilih GTKeyboard"
                statusText.setTextColor(Color.parseColor("#FF8B909E"))
                enableButton.text = "Aktifkan keyboard"
            }
        }
    }

    private fun openImePicker() {
        try {
            val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
            imm.showInputMethodPicker()
        } catch (_: Exception) {
            try { startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS)) } catch (_: Exception) {}
        }
    }
}
