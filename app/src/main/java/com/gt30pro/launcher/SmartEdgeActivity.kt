package com.gt30pro.launcher

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.widget.TextView
import android.widget.Toast

/**
 * Layar khusus aplikasi "Smart Edge" (satu-satunya tempat mengatur panel tepi,
 * gesture, dan posisi handle) — terpisah dari Pengaturan Launcher.
 * Ketuk ikon "Smart Edge" di Super App untuk membukanya.
 *
 * Perubahan diterapkan langsung lewat [SmartEdgeController.instance] (proses yang sama);
 * bila launcher belum berjalan, perubahan prefs terbaca saat ia hidup kembali.
 */
class SmartEdgeActivity : Activity() {

    private val prefs by lazy { getSharedPreferences("launcher_settings", MODE_PRIVATE) }

    private val gestureRows: List<Triple<String, Int, Int>> = listOf(
        Triple("tap", R.id.smartEdgeRowTap, R.id.smartEdgeActionTap),
        Triple("double_tap", R.id.smartEdgeRowDoubleTap, R.id.smartEdgeActionDoubleTap),
        Triple("hold", R.id.smartEdgeRowHold, R.id.smartEdgeActionHold),
        Triple("swipe_left", R.id.smartEdgeRowSwipeLeft, R.id.smartEdgeActionSwipeLeft),
        Triple("swipe_right", R.id.smartEdgeRowSwipeRight, R.id.smartEdgeActionSwipeRight),
        Triple("swipe_up", R.id.smartEdgeRowSwipeUp, R.id.smartEdgeActionSwipeUp),
        Triple("swipe_down", R.id.smartEdgeRowSwipeDown, R.id.smartEdgeActionSwipeDown),
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_smart_edge)
        applyLightSystemBars()

        findViewById<View>(R.id.smartEdgeBackButton).setOnClickListener { finish() }

        // master toggle
        val toggle = findViewById<ToggleView>(R.id.smartEdgeToggle)
        toggle.compact = true
        toggle.setSwitchState(isEnabled(), animate = false)
        toggle.setOnSwitchListener { on ->
            prefs.edit().putBoolean(SmartEdgeController.PREF_ENABLED, on).apply()
            SmartEdgeController.instance?.setEnabled(on)
            toast(if (on) "Smart Edge aktif" else "Smart Edge dimatikan")
        }

        // ijin overlay (halaman sistem)
        findViewById<TextView>(R.id.edgePermissionAction).setOnClickListener {
            try {
                startActivity(
                    Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")),
                )
            } catch (_: Exception) {
                toast("Tidak dapat membuka Setelan izin overlay")
            }
        }

        // baris gesture -> dialog pilih aksi
        gestureRows.forEach { (key, rowId, _) ->
            findViewById<View>(rowId).setOnClickListener { showGestureDialog(key) }
        }
        refreshGestureLabels()

        // posisi handle
        findViewById<TextView>(R.id.smartEdgeResetPosition).setOnClickListener {
            val controller = SmartEdgeController.instance
            if (controller != null) {
                controller.resetPosition()
            } else {
                prefs.edit().remove(SmartEdgeController.PREF_Y).apply()
            }
            toast("Handle dikembalikan ke tengah")
        }

        // reset gesture
        findViewById<TextView>(R.id.smartEdgeResetGestures).setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle("Reset gesture?")
                .setMessage("Semua aksi gesture Smart Edge dikembalikan ke bawaan.")
                .setPositiveButton("Reset") { _, _ ->
                    SmartEdgeController.resetGestures(prefs)
                    refreshGestureLabels()
                    toast("Gesture dikembalikan ke bawaan")
                }
                .setNegativeButton("Batal", null)
                .show()
        }
    }

    private fun isEnabled(): Boolean = prefs.getBoolean(SmartEdgeController.PREF_ENABLED, true)

    private fun applyLightSystemBars() {
        try {
            window.statusBarColor = android.graphics.Color.parseColor("#EBECF0")
            window.navigationBarColor = android.graphics.Color.parseColor("#EBECF0")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                @Suppress("DEPRECATION")
                window.decorView.systemUiVisibility =
                    View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR or View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR
            }
        } catch (_: Exception) {
        }
    }

    private fun refreshGestureLabels() {
        gestureRows.forEach { (key, _, valueId) ->
            findViewById<TextView>(valueId).text =
                SmartEdgeController.ACTION_LABELS[SmartEdgeController.gestureAction(prefs, key)] ?: "—"
        }
    }

    private fun showGestureDialog(gestureKey: String) {
        val label = SmartEdgeController.GESTURES.firstOrNull { it.first == gestureKey }?.second ?: gestureKey
        val keys = SmartEdgeController.ACTION_KEYS
        val current = SmartEdgeController.gestureAction(prefs, gestureKey)
        AlertDialog.Builder(this)
            .setTitle("Aksi — $label")
            .setSingleChoiceItems(
                keys.map { SmartEdgeController.ACTION_LABELS[it] ?: it }.toTypedArray(),
                keys.indexOf(current).coerceAtLeast(0),
            ) { dialog, which ->
                prefs.edit().putString("smart_edge_gesture_$gestureKey", keys[which]).apply()
                refreshGestureLabels()
                dialog.dismiss()
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun toast(msg: String) {
        try {
            Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
        } catch (_: Exception) {
        }
    }
}
