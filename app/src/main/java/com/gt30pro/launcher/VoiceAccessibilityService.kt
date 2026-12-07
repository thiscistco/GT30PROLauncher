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
 * Jembatan aksi layar (baca & klik) untuk perintah suara — diisi oleh
 * [VoiceAccessibilityService] saat layanan terhubung; null bila nonaktif.
 * Klik memakai AccessibilityNodeInfo.ACTION_CLICK pada jendela aktif
 * (node label paling cocok dengan kueri; bila node sendiri tidak clickable,
 * dicari ancestor clickable maksimal 8 tingkat ke atas).
 */
object ScreenActionBridge {

    @Volatile
    internal var service: VoiceAccessibilityService? = null

    private fun normalize(s: String): String =
        s.lowercase(java.util.Locale.getDefault())
            .replace(Regex("[\\p{Punct}]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()

    private fun nodeLabel(node: AccessibilityNodeInfo): String =
        (node.text?.toString()?.trim().takeUnless { it.isNullOrEmpty() }
            ?: node.contentDescription?.toString()?.trim().takeUnless { it.isNullOrEmpty() }
            ?: node.hintText?.toString()?.trim().takeUnless { it.isNullOrEmpty() }
            ?: "").orEmpty()

    private fun scoreOf(n: String, q: String): Int = when {
        n == q -> 100
        n.startsWith(q) -> 80
        n.contains(q) -> 65
        q.startsWith(n) && n.length >= 3 -> 55
        q.length >= 3 && q.contains(n) -> 15
        else -> 0
    }

    /** Klik target paling cocok; kembalikan label yang diklik, atau null bila tidak ditemukan. */
    fun click(query: String): String? {
        val svc = service ?: return null
        val q = normalize(query)
        if (q.isBlank()) return null
        return try {
            val root = svc.rootInActiveWindow ?: return null
            var best: AccessibilityNodeInfo? = null
            var bestScore = 0
            var bestLabel = ""
            val queue = ArrayDeque<AccessibilityNodeInfo>()
            queue.addLast(root)
            var visited = 0
            try {
                while (queue.isNotEmpty() && visited < 800) {
                    val node = queue.removeFirst()
                    visited++
                    val label = nodeLabel(node)
                    if (label.isNotEmpty() && node.isVisibleToUser) {
                        val score = scoreOf(normalize(label), q)
                        if (score > 0) {
                            val target = resolveClickable(node)
                            if (target != null) {
                                val better = score > bestScore ||
                                    (score == bestScore && label.length < bestLabel.length)
                                if (better) {
                                    val old = best
                                    best = target
                                    bestScore = score
                                    bestLabel = label
                                    if (old != null && old !== root) old.recycle()
                                } else if (target !== root) {
                                    target.recycle()
                                }
                            }
                        }
                    }
                    for (i in 0 until node.childCount) {
                        node.getChild(i)?.let { queue.addLast(it) }
                    }
                    if (node !== root && node !== best) node.recycle()
                }
            } finally {
                // root di-recycle hanya bila bukan kandidat terpilih
                if (best == null || best !== root) root.recycle()
            }
            val target = best ?: return null
            val ok = try {
                target.performAction(AccessibilityNodeInfo.ACTION_CLICK)
            } catch (_: Exception) {
                false
            }
            if (target !== root) target.recycle()
            if (ok) bestLabel else null
        } catch (_: Exception) {
            null
        }
    }

    /** Teks layar saat ini (fresh; bukan cache event). */
    fun dumpText(): String? {
        val svc = service ?: return null
        return try {
            svc.collectActiveWindowText()
        } catch (_: Exception) {
            null
        }
    }

    /** GLOBAL_ACTION_BACK pada jendela aktif (butuh layanan aksesibilitas). */
    fun globalBack(): Boolean =
        service?.let {
            try {
                it.performGlobalAction(AccessibilityService.GLOBAL_ACTION_BACK)
            } catch (_: Exception) {
                false
            }
        } ?: false

    /** GLOBAL_ACTION_HOME (kembali ke homescreen perangkat). */
    fun globalHome(): Boolean =
        service?.let {
            try {
                it.performGlobalAction(AccessibilityService.GLOBAL_ACTION_HOME)
            } catch (_: Exception) {
                false
            }
        } ?: false

    private fun resolveClickable(node: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        var cur: AccessibilityNodeInfo? = node
        var depth = 0
        while (cur != null && depth < 8) {
            if (cur.isClickable && cur.isEnabled) return cur
            val parent = cur.parent
            if (cur !== node) cur.recycle()
            cur = parent
            depth++
        }
        return null
    }
}

/**
 * Layanan aksesibilitas baca & klik layar: mengumpulkan teks yang terlihat pada
 * jendela aktif (misalnya aplikasi lain) dan dapat mengeklik elemen yang
 * diminta lewat [ScreenActionBridge] (ACTION_CLICK pada node paling cocok).
 * Dipakai perintah suara "baca layar", "klik/ketuk/tekan <teks>" dan sejenisnya.
 *
 * Pengguna mengaktifkan layanan ini secara sadar di Pengaturan > Aksesibilitas
 * (atau lewat baris "Baca & klik layar" di Pengaturan Launcher).
 */
class VoiceAccessibilityService : AccessibilityService() {

    override fun onServiceConnected() {
        super.onServiceConnected()
        ScreenActionBridge.service = this
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        when (event?.eventType) {
            AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED,
            AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED -> {
                collectActiveWindowText()?.let { ScreenTextBridge.update(it) }
            }
        }
    }

    override fun onInterrupt() {}

    override fun onUnbind(intent: android.content.Intent?): Boolean {
        ScreenActionBridge.service = null
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        if (ScreenActionBridge.service === this) ScreenActionBridge.service = null
        super.onDestroy()
    }

    /** Kumpulkan teks jendela aktif; null bila kosong/tidak tersedia. */
    internal fun collectActiveWindowText(): String? {
        val root = rootInActiveWindow ?: return null
        return try {
            val sb = StringBuilder()
            collectText(root, sb, 0)
            val text = sb.toString().replace(Regex("\\s+"), " ").trim()
            if (text.isEmpty()) null else text.take(3500)
        } finally {
            root.recycle()
        }
    }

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
