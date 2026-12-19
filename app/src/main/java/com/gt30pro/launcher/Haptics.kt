package com.gt30pro.launcher

import android.content.Context
import android.os.Build
import android.view.HapticFeedbackConstants

/**
 * Haptik terpusat (VIBRATE permission diperlukan, sudah dideklarasikan di manifest):
 *  - `tap`  = ketukan ringan one-shot 32ms / amplitudo 140 — SEMUA tombol.
 *  - `hold` = tahan one-shot 55ms / amplitudo 255 (maks) — long-press.
 *
 * Tidak bergantung setelan haptik keyboard (itu milik GTboard, key `haptic` di prefs keyboard);
 * di sini selalu aktif sesuai permintaan "tiap tombol yang disentuh bergetar".
 *
 * v1.328: Vibrator & VibrationEffect di-cache (dibuat sekali) — sebelumnya setiap ketukan
 * alokasi Vibrator lookup + VibrationEffect baru di main thread (terasa lag di GTboard).
 */
object Haptics {

    /** Vibrator default proses — dibuat sekali (aman untuk dipakai lintas pemanggilan). */
    @Volatile
    private var cachedVibrator: android.os.Vibrator? = null

    /** Effect konstan untuk tap/hold (satu alokasi, dipakai berulang). */
    private val tapEffect: android.os.VibrationEffect? by lazy(LazyThreadSafetyMode.PUBLICATION) {
        if (Build.VERSION.SDK_INT >= 26) runCatching {
            android.os.VibrationEffect.createOneShot(32L, 140)
        }.getOrNull() else null
    }
    private val holdEffect: android.os.VibrationEffect? by lazy(LazyThreadSafetyMode.PUBLICATION) {
        if (Build.VERSION.SDK_INT >= 26) runCatching {
            android.os.VibrationEffect.createOneShot(55L, 255)
        }.getOrNull() else null
    }

    private fun vibrator(context: Context): android.os.Vibrator? {
        cachedVibrator?.let { return it }
        return try {
            val v: android.os.Vibrator? = if (Build.VERSION.SDK_INT >= 31) {
                (context.applicationContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? android.os.VibratorManager)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.applicationContext.getSystemService(Context.VIBRATOR_SERVICE) as? android.os.Vibrator
            }
            if (v != null) cachedVibrator = v
            v
        } catch (_: Exception) {
            null
        }
    }

    private fun fallbackView(context: Context): android.view.View? =
        (context as? android.app.Activity)?.window?.decorView

    /**
     * Sumber boleh berupa Context ATAU View (receiver `apply {}` yang membungkus tombol) —
     * diselesaikan di sini agar ketukan bisa disisipkan di mana pun dengan satu nama.
     */
    private fun resolveContext(source: Any?): Context? = when (source) {
        is Context -> source
        is android.view.View -> source.context
        else -> null
    }

    /** Deliket lembut: ketukan biasa (tombol). */
    fun tap(source: Any?) {
        vibrate(resolveContext(source) ?: return, tapLevel = true)
    }

    /** Tahan (long-press): lebih kuat daripada ketukan. */
    fun hold(source: Any?) {
        vibrate(resolveContext(source) ?: return, tapLevel = false)
    }

    private fun vibrate(context: Context, tapLevel: Boolean) {
        try {
            val vib = vibrator(context)
            if (vib != null && vib.hasVibrator()) {
                if (Build.VERSION.SDK_INT >= 26) {
                    val effect = if (tapLevel) tapEffect else holdEffect
                    if (effect != null) {
                        vib.vibrate(effect)
                        return
                    }
                } else {
                    @Suppress("DEPRECATION")
                    vib.vibrate(if (tapLevel) 32L else 55L)
                    return
                }
            }
        } catch (_: Exception) {
        }
        try {
            fallbackView(context)?.performHapticFeedback(
                if (tapLevel) HapticFeedbackConstants.KEYBOARD_TAP
                else HapticFeedbackConstants.LONG_PRESS,
            )
        } catch (_: Exception) {
        }
    }
}
