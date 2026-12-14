package com.gt30pro.launcher

import android.app.Activity
import android.content.Intent
import android.os.Bundle

/**
 * Trampoline GTboard — BUKAN aplikasi.
 *
 * GTboard kini menjadi tab di Pengaturan Launcher; activity ini hanya
 * dipertahankan sebagai target roda-gigi IME (Pengaturan → Keyboard → gear) —
 * android.view.im method.xml menunjuk ke sini. Langsung meneruskan ke
 * MainActivity tab GTboard lalu selesai. Tidak tampil di laci aplikasi.
 */
class T9KeyboardActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        try {
            startActivity(
                Intent(this, MainActivity::class.java).apply {
                    putExtra(MainActivity.EXTRA_OPEN_SETTINGS_TAB, "keyboard")
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                },
            )
        } catch (_: Exception) {
        }
        finish()
    }
}
