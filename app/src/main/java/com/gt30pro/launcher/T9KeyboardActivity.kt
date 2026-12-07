package com.gt30pro.launcher

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.widget.TextView
import android.view.inputmethod.InputMethodManager

/**
 * Layar aplikasi Keyboard T9 — ikon di grid/drawer launcher.
 * Menampilkan info keyboard, status terpasang/dipilih, tombol "Aktifkan" &
 * "Jadikan default", dan pengaturan tombol (voice, saran kata, kapital otomatis).
 *
 * Pemilihan default TIDAK bisa dipaksa aplikasi (butuh interaksi pengguna):
 * kita membuka pemilih IME sistem (InputMethodManager.showInputMethodPicker —
 * API publik, tanpa izin), lalu status disegarkan saat kembali (onResume).
 */
class T9KeyboardActivity : Activity() {

    companion object {
        const val PREFS = "t9_prefs"
        const val KEY_VOICE = "voice_button"
        const val KEY_SUGGEST = "suggestions"
        const val KEY_AUTOCAPS = "auto_caps"
    }

    private lateinit var statusText: TextView
    private lateinit var enableButton: TextView
    private lateinit var defaultButton: TextView
    private lateinit var voiceToggle: ToggleView
    private lateinit var suggestToggle: ToggleView
    private lateinit var autoCapsToggle: ToggleView

    private fun prefs() = getSharedPreferences(PREFS, Context.MODE_PRIVATE)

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

        voiceToggle = findViewById(R.id.t9VoiceToggle)
        suggestToggle = findViewById(R.id.t9SuggestToggle)
        autoCapsToggle = findViewById(R.id.t9AutoCapsToggle)
        listOf(voiceToggle, suggestToggle, autoCapsToggle).forEach { it.compact = true }

        voiceToggle.setOnSwitchListener { on -> prefs().edit().putBoolean(KEY_VOICE, on).apply() }
        suggestToggle.setOnSwitchListener { on -> prefs().edit().putBoolean(KEY_SUGGEST, on).apply() }
        autoCapsToggle.setOnSwitchListener { on -> prefs().edit().putBoolean(KEY_AUTOCAPS, on).apply() }
        voiceToggle.setSwitchState(prefs().getBoolean(KEY_VOICE, true), animate = false)
        suggestToggle.setSwitchState(prefs().getBoolean(KEY_SUGGEST, true), animate = false)
        autoCapsToggle.setSwitchState(prefs().getBoolean(KEY_AUTOCAPS, true), animate = false)

        try {
            val info = packageManager.getPackageInfo(packageName, 0)
            findViewById<TextView>(R.id.t9CreditText).text =
                "GT30 Pro Launcher v${info.versionName} (VC${info.longVersionCode}) — Modul Keyboard T9"
        } catch (_: Exception) {
        }
    }

    override fun onResume() {
        super.onResume()
        refreshStatus()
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
                statusText.text = "Status: Belum diaktifkan — ketuk Aktifkan lalu pilih GT30 Pro — Keyboard T9"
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
