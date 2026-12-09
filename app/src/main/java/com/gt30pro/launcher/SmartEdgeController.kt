package com.gt30pro.launcher

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.graphics.PixelFormat
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.WindowManager
import android.widget.Toast
import android.widget.FrameLayout

/**
 * Smart Edge — panel tepi melayang di atas semua aplikasi (overlay sistem,
 * pola sama dengan tombol mata). Handle tipis di tepi kanan layar;
 * gesture di-map ke aksi (lihat GESTURES/ACTION_LABELS); panel berisi
 * slider volume/kecerahan (panel cepat) atau semua stream + DND
 * (panel audio lengkap).
 *
 * Tanggung jawab regulasi ijin:
 * - Kecerahan & auto-brightness: butuh "Ubah setelan sistem" (WRITE_SETTINGS);
 *   bila belum ada -> buka halaman ijin sistem.
 * - Jangan ganggu: butuh "Akses Jangan ganggu" (Notification Policy Access);
 *   bila belum ada -> buka halaman ijin sistem.
 * - Semua volume (media/dering/alarm/notifikasi): tanpa ijin.
 * - Overlay (handle/panel): butuh "Tampil di atas aplikasi lain".
 */
class SmartEdgeController(
    private val context: Context,
    private val prefs: SharedPreferences,
    private val onOpenLauncherSettings: () -> Unit,
    private val onOpenSuperApp: () -> Unit,
) {

    companion object {
        const val PREF_ENABLED = "smart_edge_enabled"
        const val PREF_Y = "smart_edge_y" // px dari atas; -1 = default tengah

        private const val SCREEN_BRIGHTNESS = "screen_brightness"
        private const val SCREEN_BRIGHTNESS_MODE = "screen_brightness_mode"
        private const val MODE_MANUAL = 0
        private const val MODE_AUTOMATIC = 1

        fun isEnabled(p: SharedPreferences): Boolean = p.getBoolean(PREF_ENABLED, true)

        /** key -> label tampilan; urutan dipakai di dialog Pengaturan. */
        val GESTURES: List<Pair<String, String>> = listOf(
            "tap" to "Ketuk",
            "double_tap" to "Ketuk 2×",
            "hold" to "Tekan lama",
            "swipe_left" to "Geser ke kiri",
            "swipe_right" to "Geser ke kanan",
            "swipe_up" to "Geser ke atas",
            "swipe_down" to "Geser ke bawah",
        )
        val DEFAULT_ACTIONS: Map<String, String> = mapOf(
            "tap" to "panel_toggle",
            "double_tap" to "mute_media",
            "hold" to "audio_panel",
            "swipe_left" to "bright_down",
            "swipe_right" to "bright_up",
            "swipe_up" to "vol_up",
            "swipe_down" to "vol_down",
        )
        val ACTION_KEYS: List<String> = listOf(
            "panel_toggle", "audio_panel", "vol_up", "vol_down", "mute_media",
            "bright_up", "bright_down", "auto_bright", "dnd",
            "open_settings", "open_superapp", "none",
        )
        val ACTION_LABELS: Map<String, String> = mapOf(
            "panel_toggle" to "Buka/tutup panel",
            "audio_panel" to "Panel audio lengkap",
            "vol_up" to "Volume naik",
            "vol_down" to "Volume turun",
            "mute_media" to "Bisu media (toggle)",
            "bright_up" to "Kecerahan naik",
            "bright_down" to "Kecerahan turun",
            "auto_bright" to "Kecerahan otomatis (toggle)",
            "dnd" to "Jangan ganggu (toggle)",
            "open_settings" to "Buka Pengaturan Launcher",
            "open_superapp" to "Buka Super App",
            "none" to "Tidak ada",
        )

        fun gestureAction(p: SharedPreferences, gestureKey: String): String =
            p.getString("smart_edge_gesture_$gestureKey", DEFAULT_ACTIONS[gestureKey])
                ?: DEFAULT_ACTIONS[gestureKey]
                ?: "none"

        fun resetGestures(p: SharedPreferences) {
            p.edit().apply { GESTURES.forEach { remove("smart_edge_gesture_${it.first}") } }.apply()
        }

        /** Instance berjalan (diisi MainActivity); aktivitas layar khusus mengambil alih lewat sini. */
        @Volatile
        var instance: SmartEdgeController? = null
            internal set
    }

    private val audioManager: AudioManager? by lazy {
        context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    }
    private val notificationManager: NotificationManager? by lazy {
        context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
    }

    private var wm: WindowManager? = null
    private var handle: EdgeHandleView? = null
    private var handleParams: WindowManager.LayoutParams? = null
    private var quickPanel: View? = null
    private var rockerPanel: View? = null
    private var repositionBase: Float? = null
    private var destroyed = false

    // ------------------------------------------------------------- lifecycle

    fun start() {
        if (destroyed) return
        if (isEnabled(prefs)) attachHandle() else detachHandle()
    }

    fun destroy() {
        destroyed = true
        closePanels()
        detachHandle()
    }

    /** Panggil dari mana pun untuk sinkron ulang handle (mis. setelah izin diberikan / master toggle diubah). */
    fun refresh() {
        if (destroyed) return
        if (!isEnabled(prefs)) {
            if (handle != null || quickPanel != null || rockerPanel != null) {
                closePanels()
                detachHandle()
            }
            return
        }
        if (handle == null) attachHandle()
    }

    fun setEnabled(on: Boolean) {
        if (destroyed) return
        if (on) {
            if (!canOverlay()) {
                toast("Aktifkan 'Tampil di atas aplikasi lain' dulu")
                return
            }
            attachHandle()
        } else {
            closePanels()
            detachHandle()
        }
    }

    /** Kembalikan handle ke posisi vertikal default (tengah). */
    fun resetPosition() {
        prefs.edit().remove(PREF_Y).apply()
        detachHandle()
        if (isEnabled(prefs)) attachHandle()
    }

    // ------------------------------------------------------------- handle

    private fun canOverlay(): Boolean = try {
        Settings.canDrawOverlays(context)
    } catch (_: Exception) {
        false
    }

    private fun handleWidthPx(): Int = (30 * context.resources.displayMetrics.density).toInt()

    private fun overlayType(): Int =
        if (Build.VERSION.SDK_INT >= 26) WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        else @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE

    private fun windowManager(): WindowManager? =
        wm ?: (context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager)?.also { wm = it }

    private fun handleHeightPx(): Int = (96 * context.resources.displayMetrics.density).toInt()

    private fun storedHandleY(): Int {
        val stored = prefs.getInt(PREF_Y, -1)
        val screenH = context.resources.displayMetrics.heightPixels
        val h = handleHeightPx()
        val defaultY = (screenH - h) / 2
        return (if (stored >= 0) stored else defaultY).coerceIn(0, (screenH - h).coerceAtLeast(0))
    }

    private fun attachHandle() {
        if (handle != null || destroyed) return
        if (!canOverlay()) return
        val manager = windowManager() ?: return
        val view = EdgeHandleView(context).apply {
            setPanelOpen(quickPanel != null || rockerPanel != null)
            onGesture = { gesture -> handleGesture(gesture) }
            onReposition = { dyTotal -> moveHandleBy(dyTotal) }
            onRepositionEnd = {
                repositionBase = null
                handleParams?.let { p -> prefs.edit().putInt(PREF_Y, p.y).apply() }
            }
        }
        val lp = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.END or Gravity.TOP
            // setengah handle tersembunyi di luar tepi kanan layar (sliver seperti Edge Samsung)
            x = -(handleWidthPx() / 2)
            y = storedHandleY()
        }
        try {
            manager.addView(view, lp)
            handle = view
            handleParams = lp
        } catch (_: Exception) {
            handle = null
            handleParams = null
        }
    }

    private fun detachHandle() {
        val view = handle ?: return
        try {
            windowManager()?.removeView(view)
        } catch (_: Exception) {
        }
        handle = null
        handleParams = null
    }

    private fun moveHandleBy(dyTotal: Float) {
        val view = handle ?: return
        val lp = handleParams ?: return
        val manager = windowManager() ?: return
        val base = repositionBase ?: (lp.y.toFloat() - dyTotal).also { repositionBase = it }
        val screenH = context.resources.displayMetrics.heightPixels
        val newY = (base + dyTotal).toInt().coerceIn(0, (screenH - handleHeightPx()).coerceAtLeast(0))
        if (newY != lp.y) {
            lp.y = newY
            try {
                manager.updateViewLayout(view, lp)
            } catch (_: Exception) {
            }
        }
    }

    // ------------------------------------------------------------- gestures

    private fun handleGesture(gesture: EdgeHandleView.Gesture) {
        when (gestureAction(prefs, gesture.name.lowercase())) {
            "panel_toggle" -> toggleQuickPanel()
            "audio_panel" -> toggleAudioPanel()
            "vol_up" -> adjustStream(AudioManager.STREAM_MUSIC, +1, "Volume media")
            "vol_down" -> adjustStream(AudioManager.STREAM_MUSIC, -1, "Volume media")
            "mute_media" -> toggleMuteMusic()
            "bright_up" -> adjustBrightness(+26)
            "bright_down" -> adjustBrightness(-26)
            "auto_bright" -> toggleAutoBrightness()
            "dnd" -> toggleDnd()
            "open_settings" -> {
                closePanels()
                onOpenLauncherSettings()
            }
            "open_superapp" -> {
                closePanels()
                onOpenSuperApp()
            }
            else -> Unit // none
        }
        refreshPanelStates()
    }

    // ------------------------------------------------------------- volume

    private fun streamMax(stream: Int): Int = try {
        audioManager?.getStreamMaxVolume(stream) ?: 15
    } catch (_: Exception) {
        15
    }

    private fun streamGet(stream: Int): Int = try {
        audioManager?.getStreamVolume(stream) ?: 0
    } catch (_: Exception) {
        0
    }

    private fun streamSet(stream: Int, value: Int) {
        try {
            audioManager?.setStreamVolume(stream, value.coerceIn(0, streamMax(stream)), 0)
        } catch (_: Exception) {
        }
    }

    private fun adjustStream(stream: Int, delta: Int, label: String) {
        val value = (streamGet(stream) + delta).coerceIn(0, streamMax(stream))
        streamSet(stream, value)
        toast("$label: $value")
    }

    fun toggleMuteMusic() = toggleMuteStream(AudioManager.STREAM_MUSIC, "Media")

    private fun toggleMuteStream(stream: Int, label: String) {
        val current = streamGet(stream)
        if (current > 0) {
            prefs.edit().putInt("smart_edge_last_$stream", current).apply()
            streamSet(stream, 0)
            toast("$label dibisukan")
        } else {
            val restore = prefs.getInt("smart_edge_last_$stream", streamMax(stream) / 2)
                .coerceIn(1, streamMax(stream))
            streamSet(stream, restore)
            toast("$label: $restore")
        }
    }

    /** Bisu/suarakan media + dering + notifikasi sekaligus. Alarm sengaja tidak disentuh. */
    fun toggleMuteAll() {
        val streams = intArrayOf(
            AudioManager.STREAM_MUSIC, AudioManager.STREAM_RING, AudioManager.STREAM_NOTIFICATION,
        )
        val allZero = streams.all { streamGet(it) == 0 }
        if (allZero) {
            streams.forEach { stream ->
                val restore = prefs.getInt("smart_edge_last_$stream", streamMax(stream) / 2)
                    .coerceIn(1, streamMax(stream))
                streamSet(stream, restore)
            }
            toast("Media, dering & notifikasi disuarakan")
        } else {
            streams.forEach { stream ->
                val current = streamGet(stream)
                if (current > 0) prefs.edit().putInt("smart_edge_last_$stream", current).apply()
                streamSet(stream, 0)
            }
            toast("Media, dering & notifikasi dibisukan (alarm tetap bunyi)")
        }
    }

    // ---------------------------------------------------------- brightness

    private fun canWriteSettings(): Boolean = try {
        Settings.System.canWrite(context)
    } catch (_: Exception) {
        false
    }

    private fun requestWriteSettings() {
        toast("Aktifkan izin 'Ubah setelan sistem' dulu")
        try {
            context.startActivity(
                Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:${context.packageName}"))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        } catch (_: Exception) {
        }
    }

    private fun currentBrightness(): Int = try {
        Settings.System.getInt(context.contentResolver, SCREEN_BRIGHTNESS, 128).coerceIn(1, 255)
    } catch (_: Exception) {
        128
    }

    private fun isAutoBrightness(): Boolean = try {
        Settings.System.getInt(context.contentResolver, SCREEN_BRIGHTNESS_MODE, MODE_MANUAL) == MODE_AUTOMATIC
    } catch (_: Exception) {
        false
    }

    /** Tulis kecerahan dalam mode manual; auto-brightness otomatis dimatikan. */
    fun setBrightnessManual(value: Int) {
        if (!canWriteSettings()) {
            requestWriteSettings()
            return
        }
        try {
            if (isAutoBrightness()) {
                Settings.System.putInt(context.contentResolver, SCREEN_BRIGHTNESS_MODE, MODE_MANUAL)
            }
            Settings.System.putInt(
                context.contentResolver, SCREEN_BRIGHTNESS, value.coerceIn(1, 255),
            )
        } catch (_: Exception) {
        }
    }

    fun adjustBrightness(delta: Int) {
        if (!canWriteSettings()) {
            requestWriteSettings()
            return
        }
        setBrightnessManual(currentBrightness() + delta)
        toast("Kecerahan ${(currentBrightness() * 100f / 255f).toInt()}%")
    }

    fun toggleAutoBrightness() {
        if (!canWriteSettings()) {
            requestWriteSettings()
            return
        }
        try {
            val target = if (isAutoBrightness()) MODE_MANUAL else MODE_AUTOMATIC
            Settings.System.putInt(context.contentResolver, SCREEN_BRIGHTNESS_MODE, target)
            toast(if (target == MODE_AUTOMATIC) "Kecerahan otomatis aktif" else "Kecerahan otomatis nonaktif")
        } catch (_: Exception) {
        }
    }

    // --------------------------------------------------------------- DND

    private fun dndGranted(): Boolean = try {
        notificationManager?.isNotificationPolicyAccessGranted == true
    } catch (_: Exception) {
        false
    }

    private fun isDndActive(): Boolean = try {
        (notificationManager?.currentInterruptionFilter ?: NotificationManager.INTERRUPTION_FILTER_ALL) !=
            NotificationManager.INTERRUPTION_FILTER_ALL
    } catch (_: Exception) {
        false
    }

    fun toggleDnd() {
        if (!dndGranted()) {
            toast("Aktifkan izin 'Akses Jangan ganggu' dulu")
            try {
                context.startActivity(
                    Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
            } catch (_: Exception) {
            }
            return
        }
        val active = isDndActive()
        try {
            notificationManager?.setInterruptionFilter(
                if (active) NotificationManager.INTERRUPTION_FILTER_ALL
                else NotificationManager.INTERRUPTION_FILTER_NONE,
            )
            toast(if (active) "Jangan ganggu dimatikan" else "Jangan ganggu aktif")
        } catch (_: Exception) {
            toast("Izin Jangan ganggu belum diberikan")
        }
    }

    // ------------------------------------------------------------- panels

    private var quickExpanded = false
    private var quickExpandAnim: android.animation.ValueAnimator? = null
    private val streamBlue = 0xFF5E8FD6.toInt()

    private val collapsedWidthPx: Int by lazy {
        (64 * context.resources.displayMetrics.density).toInt()
    }
    private val expandedWidthPx: Int by lazy {
        (232 * context.resources.displayMetrics.density).toInt()
    }

    fun toggleQuickPanel() {
        if (quickPanel != null || rockerPanel != null) closePanels() else {
            closePanels()
            showRockerPanel()
        }
    }

    /**
     * Aksi "Tekan lama": tukar panel pil (rocker) dengan panel volume lengkap
     * (semua stream + Jangan ganggu + Bisu semua) — dan sebaliknya.
     */
    fun toggleAudioPanel() {
        if (quickPanel != null) {
            closePanels()
            showRockerPanel()
            return
        }
        closePanels()
        showQuickPanel(expand = true)
    }

    fun closePanels() {
        quickExpandAnim?.cancel()
        quickPanel?.let { removeWindow(it) }
        rockerPanel?.let { removeWindow(it) }
        quickPanel = null
        rockerPanel = null
        quickExpanded = false
        quickExpandAnim = null
        handle?.setPanelOpen(false)
    }

    /** Volume stream langsung tanpa toast (dipanggil saat gesek rocker per langkah). */
    private fun adjustStreamLive(stream: Int, delta: Int) {
        val value = (streamGet(stream) + delta).coerceIn(0, streamMax(stream))
        streamSet(stream, value)
    }

    /** Kecerahan per langkah gesek rocker; mematikan auto-brightness seperti biasa. */
    private fun adjustBrightnessLive(deltaSteps: Int) {
        if (!canWriteSettings()) {
            requestWriteSettings()
            return
        }
        setBrightnessManual(currentBrightness() + deltaSteps * 14)
    }

    private fun showRockerPanel() {
        if (!canOverlay()) {
            toast("Aktifkan 'Tampil di atas aplikasi lain' dulu")
            return
        }
        val root = LayoutInflater.from(context).inflate(R.layout.view_edge_rocker, null)
        panelScrim(root)
        root.findViewById<EdgeRockerView>(R.id.rockerCard)?.apply {
            onStep = { zone, delta ->
                when (zone) {
                    EdgeRockerView.Zone.VOLUME -> adjustStreamLive(AudioManager.STREAM_MUSIC, delta)
                    EdgeRockerView.Zone.BRIGHTNESS -> adjustBrightnessLive(delta)
                }
            }
            onAdjustEnd = { zone ->
                when (zone) {
                    EdgeRockerView.Zone.VOLUME -> toast("Volume media: ${streamGet(AudioManager.STREAM_MUSIC)}")
                    EdgeRockerView.Zone.BRIGHTNESS ->
                        toast("Kecerahan ${(currentBrightness() * 100f / 255f).toInt()}%")
                }
            }
            onTap = { zone ->
                when (zone) {
                    EdgeRockerView.Zone.VOLUME -> toggleMuteMusic()
                    EdgeRockerView.Zone.BRIGHTNESS -> toggleAutoBrightness()
                }
            }
            onHold = { toggleAudioPanel() }
        }
        if (addPanelWindow(root)) {
            rockerPanel = root
            panelOpened()
        }
    }

    private fun removeWindow(view: View) {
        try {
            windowManager()?.removeView(view)
        } catch (_: Exception) {
        }
    }

    private fun addPanelWindow(root: View): Boolean {
        val manager = windowManager() ?: return false
        val lp = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            overlayType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.END
        }
        return try {
            manager.addView(root, lp)
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun panelScrim(root: View) {
        root.setOnClickListener { closePanels() }
        // kartu konsumsi ketukan agar tidak ikut menutup panel
        (root as? FrameLayout)?.getChildAt(0)?.setOnClickListener { }
    }

    private fun panelOpened() {
        handle?.setPanelOpen(true)
    }

    /** Id tampilan ekstra khusus mode melebar (volume lengkap + DND + Bisu semua). */
    private fun extraViews(): List<Int> = listOf(
        R.id.ringSlider, R.id.alarmSlider, R.id.notifSlider,
        R.id.bellIcon, R.id.alarmIcon, R.id.notifIcon, R.id.dndIcon, R.id.muteAllIcon,
    )

    /** Animasikan lebar kartu; tampilan ekstra slide/fade mengikuti (anchor kanan). */
    private fun setPanelExpanded(expand: Boolean) {
        val root = quickPanel ?: return
        val card = root.findViewById<View>(R.id.quickPanelCard) ?: return
        quickExpanded = expand
        val extras = extraViews().mapNotNull { root.findViewById<View>(it) }
        quickExpandAnim?.cancel()
        if (expand) {
            extras.forEach { it.visibility = View.VISIBLE; it.alpha = 0f }
        }
        val params = card.layoutParams
        val from = params.width
        val to = if (expand) expandedWidthPx else collapsedWidthPx
        quickExpandAnim = android.animation.ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 230L
            interpolator = android.view.animation.AccelerateDecelerateInterpolator()
            addUpdateListener { anim ->
                val f = anim.animatedFraction
                params.width = (from + (to - from) * f).toInt()
                card.requestLayout()
                extras.forEach { it.alpha = if (expand) f else 1f - f }
            }
            addListener(object : android.animation.AnimatorListenerAdapter() {
                override fun onAnimationEnd(a: android.animation.Animator) {
                    if (!expand) extras.forEach { it.visibility = View.GONE }
                    extras.forEach { it.alpha = 1f }
                }
            })
            start()
        }
    }

    private fun wireVolumeSlider(root: View, id: Int, stream: Int) {
        val slider = root.findViewById<VerticalSlider>(id) ?: return
        slider.max = streamMax(stream)
        slider.progress = streamGet(stream)
        slider.fillColor = streamBlue
        slider.onProgressChanged = { value -> streamSet(stream, value) }
    }

    private fun wireStreamIcon(root: View, id: Int, stream: Int, label: String) {
        root.findViewById<View>(id)?.setOnClickListener {
            toggleMuteStream(stream, label)
            refreshQuickPanelState()
        }
    }

    private fun showQuickPanel(expand: Boolean = false) {
        if (!canOverlay()) {
            toast("Aktifkan 'Tampil di atas aplikasi lain' dulu")
            return
        }
        val root = LayoutInflater.from(context).inflate(R.layout.view_smart_edge_panel, null)
        panelScrim(root)

        wireVolumeSlider(root, R.id.volSlider, AudioManager.STREAM_MUSIC)
        wireVolumeSlider(root, R.id.ringSlider, AudioManager.STREAM_RING)
        wireVolumeSlider(root, R.id.alarmSlider, AudioManager.STREAM_ALARM)
        wireVolumeSlider(root, R.id.notifSlider, AudioManager.STREAM_NOTIFICATION)

        val brightSlider = root.findViewById<VerticalSlider>(R.id.brightSlider)
        brightSlider.max = 255
        brightSlider.progress = currentBrightness()
        brightSlider.fillColor = 0xFFF97316.toInt() // oranye kit
        brightSlider.onProgressChanged = { value ->
            if (!canWriteSettings()) {
                requestWriteSettings()
            } else {
                setBrightnessManual(value)
            }
        }

        root.findViewById<View>(R.id.speakerIcon)?.apply {
            setOnClickListener {
                toggleMuteMusic()
                refreshQuickPanelState()
            }
            setOnLongClickListener {
                toggleAudioPanel()
                true
            }
        }
        wireStreamIcon(root, R.id.bellIcon, AudioManager.STREAM_RING, "Dering")
        wireStreamIcon(root, R.id.alarmIcon, AudioManager.STREAM_ALARM, "Alarm")
        wireStreamIcon(root, R.id.notifIcon, AudioManager.STREAM_NOTIFICATION, "Notifikasi")
        root.findViewById<View>(R.id.dndIcon)?.setOnClickListener {
            toggleDnd()
            refreshQuickPanelState()
        }
        root.findViewById<View>(R.id.muteAllIcon)?.setOnClickListener {
            toggleMuteAll()
            refreshQuickPanelState()
        }
        root.findViewById<View>(R.id.sunIcon)?.setOnClickListener {
            toggleAutoBrightness()
            refreshQuickPanelState()
        }

        if (addPanelWindow(root)) {
            quickPanel = root
            quickExpanded = expand
            if (expand) {
                root.findViewById<View>(R.id.quickPanelCard)?.layoutParams?.width = expandedWidthPx
                extraViews().forEach { id ->
                    root.findViewById<View>(id)?.visibility = View.VISIBLE
                }
            }
            panelOpened()
            refreshQuickPanelState()
        }
    }

    private fun refreshQuickPanelState() {
        val root = quickPanel ?: return
        try {
            root.findViewById<VerticalSlider>(R.id.volSlider)?.progress = streamGet(AudioManager.STREAM_MUSIC)
            root.findViewById<VerticalSlider>(R.id.ringSlider)?.progress = streamGet(AudioManager.STREAM_RING)
            root.findViewById<VerticalSlider>(R.id.alarmSlider)?.progress = streamGet(AudioManager.STREAM_ALARM)
            root.findViewById<VerticalSlider>(R.id.notifSlider)?.progress = streamGet(AudioManager.STREAM_NOTIFICATION)
            root.findViewById<VerticalSlider>(R.id.brightSlider)?.progress = currentBrightness()
            iconTint(root.findViewById(R.id.speakerIcon), streamGet(AudioManager.STREAM_MUSIC) == 0)
            iconTint(root.findViewById(R.id.bellIcon), streamGet(AudioManager.STREAM_RING) == 0)
            iconTint(root.findViewById(R.id.alarmIcon), streamGet(AudioManager.STREAM_ALARM) == 0)
            iconTint(root.findViewById(R.id.notifIcon), streamGet(AudioManager.STREAM_NOTIFICATION) == 0)
            iconTint(root.findViewById(R.id.dndIcon), isDndActive())
            iconTint(
                root.findViewById(R.id.muteAllIcon),
                intArrayOf(
                    AudioManager.STREAM_MUSIC, AudioManager.STREAM_RING, AudioManager.STREAM_NOTIFICATION,
                ).all { streamGet(it) == 0 },
            )
            iconTint(root.findViewById(R.id.sunIcon), isAutoBrightness())
        } catch (_: Exception) {
        }
    }

    /** Ikon aktif = oranye kit; nonaktif = #8B94B4 (glyph ikon Jam). */
    private fun iconTint(view: View?, active: Boolean) {
        if (view !is android.widget.ImageView) return
        view.setColorFilter(if (active) 0xFFF97316.toInt() else 0xFF8B94B4.toInt())
    }

    private fun refreshPanelStates() {
        refreshQuickPanelState()
    }

    private fun toast(message: String) {
        try {
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        } catch (_: Exception) {
        }
    }
}
