package com.gt30pro.launcher

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

/**
 * Penyimpan teks layar terakhir (dipakai perintah suara "baca layar" untuk
 * aplikasi LAIN selain launcher ini).
 */
object ScreenTextBridge {
    @Volatile var lastText: String = ""
        private set

    @Volatile var lastTimestamp: Long = 0L
        private set

    fun update(text: String) {
        lastText = text
        lastTimestamp = System.currentTimeMillis()
    }

    /** Teks layar terakhir bila berusia < [maxAgeMs] ms. */
    fun freshText(maxAgeMs: Long): String? =
        if (lastText.isNotBlank() && System.currentTimeMillis() - lastTimestamp <= maxAgeMs) lastText else null
}

/**
 * Layanan aksesibilitas baca-layar: mengumpulkan teks yang terlihat pada jendela
 * aktif (misalnya aplikasi lain) sehingga perintah suara "baca layar" bisa
 * membacakannya. Tidak melakukan aksi apa pun, hanya membaca.
 *
 * Pengguna mengaktifkan layanan ini secara sadar di Pengaturan > Aksesibilitas
 * (atau lewat baris "Baca layar" di Pengaturan Launcher).
 */
class VoiceAccessibilityService : AccessibilityService() {

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        when (event?.eventType) {
            AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED,
            AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED -> {
                val root = rootInActiveWindow ?: return
                try {
                    val sb = StringBuilder()
                    collectText(root, sb, 0)
                    val text = sb.toString().replace(Regex("\\s+"), " ").trim()
                    if (text.isNotEmpty()) ScreenTextBridge.update(text.take(3500))
                } finally {
                    root.recycle()
                }
            }
        }
    }

    override fun onInterrupt() {}

    private fun collectText(node: AccessibilityNodeInfo, sb: StringBuilder, depth: Int) {
        if (depth > 40 || sb.length >= 3500) return
        val own = node.text?.toString()?.trim().takeUnless { it.isNullOrEmpty() }
            ?: node.contentDescription?.toString()?.trim().takeUnless { it.isNullOrEmpty() }
        if (own != null) {
            sb.append(own).append(". ")
        }
        for (i in 0 until node.childCount) {
            if (sb.length >= 3500) return
            val child = node.getChild(i) ?: continue
            collectText(child, sb, depth + 1)
            child.recycle()
        }
    }
}
