package com.gt30pro.launcher

import android.content.Context
import android.os.Build
import android.view.HapticFeedbackConstants

/**
 * Haptik terpusat (VIBRATE permission diperlukan, sudah dideklarasikan di manifest):
 *  - `tap`  = ketukan ringan EFFECT_CLICK (fallback one-shot 28ms / 60 amplitude) — SEMUA tombol.
 *  - `hold` = tahan lebih kuat EFFECT_HEAVY_CLICK (fallback one-shot 42ms / 120) — long-press.
 *
 * Tidak bergantung setelan haptik keyboard (itu milik KeyboardGT, key `haptic` di prefs keyboard);
 * di sini selalu aktif sesuai permintaan "tiap tombol yang disentuh bergetar".
 */
object Haptics {
    private fun vibrator(context: Context): android.os.Vibrator? = try {
        if (Build.VERSION.SDK_INT >= 31) {
            (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? android.os.VibratorManager)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? android.os.Vibrator
        }
    } catch (_: Exception) {
        null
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
                if (Build.VERSION.SDK_INT >= 29) {
                    vib.vibrate(
                        android.os.VibrationEffect.createPredefined(
                            if (tapLevel) android.os.VibrationEffect.EFFECT_CLICK
                            else android.os.VibrationEffect.EFFECT_HEAVY_CLICK,
                        ),
                    )
                } else if (Build.VERSION.SDK_INT >= 26) {
                    vib.vibrate(
                        android.os.VibrationEffect.createOneShot(
                            if (tapLevel) 28L else 42L,
                            if (tapLevel) 60 else 120,
                        ),
                    )
                } else {
                    @Suppress("DEPRECATION")
                    vib.vibrate(if (tapLevel) 28L else 42L)
                }
                return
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
