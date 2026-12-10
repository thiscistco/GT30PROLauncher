package com.gt30pro.launcher

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.BroadcastReceiver
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.graphics.PixelFormat
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.service.notification.StatusBarNotification
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.app.Notification

/**
 * Island — pil event-driven di tengah atas layar (mengitari punch-hole),
 * pengganti "Dynamic Island". Hilang sepenuhnya saat tidak ada aktivitas.
 *
 * Sumber aktivitas:
 *  - Musik: MediaSession (butuh izin "Akses notifikasi") — selalu boleh.
 *  - Notifikasi ongoing (panggilan/navigasi/progres/layanan): selalu boleh.
 *  - Notifikasi aplikasi lain: hanya yang ada di daftar pilihan pengguna
 *    (Pengaturan → tab Island). Isi teks hanya tampil bila diizinkan.
 *  - Sesi suara asisten launcher & pengisian daya (internal).
 *
 * Privasi: tidak ada isi notifikasi yang disimpan ke disk atau dikirim keluar
 * perangkat; semuanya hidup di memori selama aktivitas berlangsung.
 */
class IslandController(
    private val context: Context,
    private val prefs: SharedPreferences,
) {
    companion object {
        const val PREF_ENABLED = "island_enabled"
        const val PREF_SHOW_CONTENT = "island_show_content"
        const val PREF_ALLOW = "island_allowlist" // Set<String> nama paket yang boleh tampil

        fun isEnabled(p: SharedPreferences): Boolean = p.getBoolean(PREF_ENABLED, true)

        /** Instance berjalan (diisi MainActivity); service notification listener meneruskan ke sini. */
        @Volatile
        var instance: IslandController? = null
            internal set

        /** true bila izin "Akses notifikasi" diberikan untuk listener kita. */
        fun isNotificationAccessGranted(context: Context): Boolean = try {
            val flat = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners") ?: ""
            flat.split(':').any { it.contains(context.packageName) }
        } catch (_: Exception) {
            false
        }
    }

    enum class Kind(val rank: Int) { VOICE(0), MEDIA(1), NOTIFICATION(2), CHARGING(3) }

    data class IslandActivity(
        val id: String,
        val kind: Kind,
        val pkg: String?,
        val appName: String,
        val title: String,
        val subtitle: String?,
        val icon: android.graphics.drawable.Drawable?,
        val ongoing: Boolean,
        val expiresAt: Long,
        val progress01: Float,
        val isPlaying: Boolean,
    )

    private val mainHandler = Handler(Looper.getMainLooper())
    private var wm: WindowManager? = null
    private var islandView: IslandView? = null
    private var islandParams: WindowManager.LayoutParams? = null
    private var topIndex = 0
    private val activities = LinkedHashMap<String, IslandActivity>()
    private var destroyed = false

    // media
    private var mediaManager: MediaSessionManager? = null
    private var activeSessionsListener: MediaSessionManager.OnActiveSessionsChangedListener? = null
    private var mediaController: MediaController? = null
    private var mediaCallback: MediaController.Callback? = null

    private val expirySweeper = object : Runnable {
        override fun run() {
            purgeExpired()
            if (!destroyed) mainHandler.postDelayed(this, 1000L)
        }
    }
    private val mediaProgressPoller = object : Runnable {
        override fun run() {
            refreshMediaProgress()
            if (!destroyed && activities.containsKey("media")) mainHandler.postDelayed(this, 1000L)
        }
    }

    /** Dipakai MainActivity: sesi suara akan dihentikan saat tombol stop di island diketuk. */
    var onStopVoice: (() -> Unit)? = null

    // ---------------------------------------------------------- lifecycle

    fun start() {
        if (destroyed) return
        registerBatteryReceiver()
        if (isEnabled(prefs)) {
            refreshMediaSessions()
            registerSessionsListener()
        }
        mainHandler.removeCallbacks(expirySweeper)
        mainHandler.postDelayed(expirySweeper, 1000L)
        reselect()
    }

    fun destroy() {
        destroyed = true
        mainHandler.removeCallbacks(expirySweeper)
        mainHandler.removeCallbacks(mediaProgressPoller)
        try { batteryReceiver?.let { context.unregisterReceiver(it) } } catch (_: Exception) {}
        batteryReceiver = null
        detachMediaController()
        try {
            mediaManager?.let { manager ->
                activeSessionsListener?.let { manager.removeOnActiveSessionsChangedListener(it) }
            }
        } catch (_: Exception) {
        }
        activeSessionsListener = null
        detachWindow()
        if (instance === this) instance = null
    }

    fun setEnabled(on: Boolean) {
        prefs.edit().putBoolean(PREF_ENABLED, on).apply()
        if (on) {
            registerBatteryReceiver()
            refreshMediaSessions()
            registerSessionsListener()
            reselect()
        } else {
            detachWindow()
        }
    }

    // ------------------------------------------------------ notifications

    fun onNotificationPosted(sbn: StatusBarNotification) {
        if (!isEnabled(prefs) || destroyed) return
        val pkg = sbn.packageName ?: return
        if (pkg == context.packageName) return
        val n = sbn.notification ?: return
        val cat = n.category ?: ""
        if (cat == Notification.CATEGORY_TRANSPORT) return // musik ditangani MediaSession
        val ongoing = sbn.isOngoing || (n.flags and Notification.FLAG_ONGOING_EVENT) != 0 ||
            cat in listOf(
                Notification.CATEGORY_CALL, Notification.CATEGORY_NAVIGATION,
                Notification.CATEGORY_PROGRESS, Notification.CATEGORY_SERVICE,
            )
        val allowlist = prefs.getStringSet(PREF_ALLOW, emptySet()) ?: emptySet()
        if (!ongoing && !allowlist.contains(pkg)) return // tidak diizinkan → diam

        val showContent = prefs.getBoolean(PREF_SHOW_CONTENT, false)
        val appName = appLabel(pkg)
        val extras = n.extras
        val title = (if (showContent) extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString() else null)
            ?.trim()?.take(48)?.ifBlank { null } ?: appName
        val text = if (showContent) {
            extras?.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim()?.take(72)?.ifBlank { null }
        } else null
        val progress01 = run {
            val max = extras?.getInt(Notification.EXTRA_PROGRESS_MAX, 0) ?: 0
            val cur = extras?.getInt(Notification.EXTRA_PROGRESS, 0) ?: 0
            if (max > 0) cur.toFloat() / max else -1f
        }
        putActivity(
            IslandActivity(
                id = "notif:" + sbn.key,
                kind = Kind.NOTIFICATION,
                pkg = pkg,
                appName = appName,
                title = title,
                subtitle = text ?: appName,
                icon = appIcon(pkg),
                ongoing = ongoing,
                expiresAt = if (ongoing) Long.MAX_VALUE else System.currentTimeMillis() + 7000L,
                progress01 = progress01.coerceIn(-1f, 1f),
                isPlaying = false,
            ),
        )
    }

    fun onNotificationRemoved(sbn: StatusBarNotification) {
        removeActivity("notif:" + sbn.key)
    }

    // -------------------------------------------------------------- media

    private fun listenerComponent(): ComponentName =
        ComponentName(context, IslandNotificationListener::class.java)

    fun refreshMediaSessions() {
        if (!isEnabled(prefs) || destroyed) return
        val manager = mediaManager ?: try {
            context.getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager
        } catch (_: Exception) { null }?.also { mediaManager = it }
        if (manager == null) return
        val controllers = try {
            manager.getActiveSessions(listenerComponent())
        } catch (_: SecurityException) {
            null // izin akses notifikasi belum diberikan
        } catch (_: Exception) {
            null
        } ?: return
        val target = controllers.firstOrNull { it.playbackState?.state != PlaybackState.STATE_NONE } ?: controllers.firstOrNull()
        if (target == null) {
            detachMediaController()
            removeActivity("media")
            return
        }
        if (mediaController?.sessionToken != target.sessionToken) {
            detachMediaController()
            mediaController = target
            val callback = object : MediaController.Callback() {
                override fun onMetadataChanged(metadata: MediaMetadata?) { refreshMedia() }
                override fun onPlaybackStateChanged(state: PlaybackState?) { refreshMedia() }
                override fun onSessionDestroyed() {
                    detachMediaController()
                    removeActivity("media")
                }
            }
            mediaCallback = callback
            try { target.registerCallback(callback, mainHandler) } catch (_: Exception) {}
        }
        refreshMedia()
    }

    private fun registerSessionsListener() {
        val manager = mediaManager ?: try {
            context.getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager
        } catch (_: Exception) { null }?.also { mediaManager = it }
        if (manager == null) return
        val listener = activeSessionsListener ?: object : MediaSessionManager.OnActiveSessionsChangedListener {
            override fun onActiveSessionsChanged(controllers: MutableList<MediaController>?) {
                refreshMediaSessions()
            }
        }.also { activeSessionsListener = it }
        try {
            manager.addOnActiveSessionsChangedListener(listener, listenerComponent(), mainHandler)
        } catch (_: SecurityException) {
        } catch (_: NoSuchMethodError) {
            try {
                @Suppress("DEPRECATION")
                manager.addOnActiveSessionsChangedListener(listener, listenerComponent())
            } catch (_: Throwable) {
            }
        } catch (_: Throwable) {
        }
    }

    private fun refreshMedia() {
        val controller = mediaController ?: return
        val state = try { controller.playbackState } catch (_: Exception) { null }
        val metadata = try { controller.metadata } catch (_: Exception) { null }
        if (state == null || state.state == PlaybackState.STATE_NONE) {
            removeActivity("media")
            return
        }
        val pkg = controller.packageName
        val appName = appLabel(pkg)
        val title = metadata?.getString(MediaMetadata.METADATA_KEY_TITLE)?.trim()?.take(64)?.ifBlank { null } ?: "Memutar media"
        val artist = metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST)?.trim()?.take(64)?.ifBlank { null }
        val duration = metadata?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: -1L
        val isPlaying = state.state == PlaybackState.STATE_PLAYING
        val progress01 = if (duration > 0) {
            val base = state.position
            val est = if (isPlaying) base + (System.currentTimeMillis() - state.lastPositionUpdateTime) else base
            (est.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
        } else -1f
        val icon = metadata?.let { md ->
            try { md.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)?.let { android.graphics.drawable.BitmapDrawable(context.resources, it) } } catch (_: Exception) { null }
        } ?: appIcon(pkg)
        val wasPlaying = activities["media"]?.isPlaying
        putActivity(
            IslandActivity(
                id = "media",
                kind = Kind.MEDIA,
                pkg = pkg,
                appName = appName,
                title = title,
                subtitle = artist ?: appName,
                icon = icon,
                ongoing = true,
                expiresAt = Long.MAX_VALUE,
                progress01 = progress01,
                isPlaying = isPlaying,
            ),
        )
        if (isPlaying && wasPlaying != true) {
            mainHandler.removeCallbacks(mediaProgressPoller)
            mainHandler.postDelayed(mediaProgressPoller, 1000L)
        } else if (!isPlaying) {
            mainHandler.removeCallbacks(mediaProgressPoller)
        }
    }

    private fun refreshMediaProgress() {
        val controller = mediaController ?: return
        val state = try { controller.playbackState } catch (_: Exception) { null } ?: return
        val duration = try { controller.metadata?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: -1L } catch (_: Exception) { -1L }
        val current = activities["media"] ?: return
        if (duration <= 0) return
        val base = state.position
        val est = if (state.state == PlaybackState.STATE_PLAYING) base + (System.currentTimeMillis() - state.lastPositionUpdateTime) else base
        putActivity(current.copy(progress01 = (est.toFloat() / duration.toFloat()).coerceIn(0f, 1f)), silent = true)
    }

    private fun detachMediaController() {
        try { mediaCallback?.let { mediaController?.unregisterCallback(it) } } catch (_: Exception) {}
        mediaController = null
        mediaCallback = null
        mainHandler.removeCallbacks(mediaProgressPoller)
    }

    // ------------------------------------------------------------- voice

    fun setVoiceActive(active: Boolean) {
        if (active) {
            putActivity(
                IslandActivity(
                    id = "voice",
                    kind = Kind.VOICE,
                    pkg = context.packageName,
                    appName = "LauncherGT",
                    title = "Sesi suara",
                    subtitle = "Mendengarkan…",
                    icon = drawable(R.drawable.ic_voice),
                    ongoing = true,
                    expiresAt = Long.MAX_VALUE,
                    progress01 = -1f,
                    isPlaying = true,
                ),
            )
        } else {
            removeActivity("voice")
        }
    }

    fun setVoiceSpeaking(speaking: Boolean) {
        val current = activities["voice"] ?: return
        putActivity(current.copy(subtitle = if (speaking) "Menjawab…" else "Mendengarkan…"), silent = true)
    }

    // --------------------------------------------------------- charging

    private var batteryReceiver: BroadcastReceiver? = null

    private fun registerBatteryReceiver() {
        if (batteryReceiver != null) return
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                intent ?: return
                val plugged = intent.getIntExtra(android.os.BatteryManager.EXTRA_PLUGGED, 0)
                if (plugged == 0) {
                    removeActivity("charging")
                    return
                }
                val level = intent.getIntExtra(android.os.BatteryManager.EXTRA_LEVEL, -1)
                val scale = intent.getIntExtra(android.os.BatteryManager.EXTRA_SCALE, 100)
                val pct = if (level >= 0 && scale > 0) (level * 100 / scale) else -1
                putActivity(
                    IslandActivity(
                        id = "charging",
                        kind = Kind.CHARGING,
                        pkg = null,
                        appName = "Baterai",
                        title = if (pct == 100) "Baterai penuh" else "Mengisi daya",
                        subtitle = if (pct >= 0) "$pct%" else null,
                        icon = drawable(R.drawable.ic_charge),
                        ongoing = true,
                        expiresAt = Long.MAX_VALUE,
                        progress01 = if (pct >= 0) pct / 100f else -1f,
                        isPlaying = false,
                    ),
                )
            }
        }
        val filter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        try {
            if (Build.VERSION.SDK_INT >= 33) {
                context.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
            } else {
                @Suppress("DEPRECATION")
                context.registerReceiver(receiver, filter)
            }
            batteryReceiver = receiver
        } catch (_: Exception) {
        }
    }

    // -------------------------------------------------------- activities

    private fun putActivity(a: IslandActivity, silent: Boolean = false) {
        activities[a.id] = a
        if (activities.size == 1) topIndex = 0
        if (!silent) reselect() else islandView?.update(currentOrNull())
    }

    private fun removeActivity(id: String) {
        if (activities.remove(id) != null) reselect()
    }

    private fun purgeExpired() {
        val now = System.currentTimeMillis()
        val expired = activities.values.filter { it.expiresAt != Long.MAX_VALUE && it.expiresAt <= now }.map { it.id }
        if (expired.isNotEmpty()) {
            expired.forEach { activities.remove(it) }
            reselect()
        }
    }

    private fun sortedList(): List<IslandActivity> = activities.values.sortedBy { it.kind.rank }

    private fun currentOrNull(): IslandActivity? {
        val list = sortedList()
        if (list.isEmpty()) return null
        if (topIndex >= list.size) topIndex = list.size - 1
        return list[topIndex]
    }

    private fun reselect() {
        if (!isEnabled(prefs) || destroyed) {
            detachWindow()
            return
        }
        val list = sortedList()
        if (list.isEmpty()) {
            islandView?.setExpanded(false)
            detachWindow()
            return
        }
        if (topIndex >= list.size) topIndex = list.size - 1
        val current = list[topIndex]
        if (!canOverlay()) {
            detachWindow()
            return
        }
        attachWindowIfNeeded()
        islandView?.update(current)
    }

    fun cycle(delta: Int) {
        val list = sortedList()
        if (list.size <= 1) return
        topIndex = ((topIndex + delta) % list.size + list.size) % list.size
        reselect()
    }

    fun dismissCurrent(activity: IslandActivity?) {
        val id = activity?.id ?: currentOrNull()?.id ?: return
        activities.remove(id)
        if (topIndex > 0 && topIndex >= activities.size) topIndex = activities.size - 1
        islandView?.setExpanded(false)
        reselect()
    }

    fun toggleExpand() {
        islandView?.setExpanded(!(islandView?.isExpanded() ?: false))
    }

    // ------------------------------------------------------------ window

    private fun canOverlay(): Boolean = try {
        Settings.canDrawOverlays(context)
    } catch (_: Exception) {
        false
    }

    private fun windowManager(): WindowManager? =
        wm ?: (context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager)?.also { wm = it }

    private fun attachWindowIfNeeded() {
        if (islandView != null) return
        val manager = windowManager() ?: return
        val view = IslandView(context).apply {
            onAction = { activity, action -> handleAction(activity, action) }
            onToggleExpand = { toggleExpand() }
            onDismiss = { a -> dismissCurrent(a) }
            onCycle = { delta -> cycle(delta) }
        }
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            if (Build.VERSION.SDK_INT >= 26) WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            y = 6.dpFallback()
            if (Build.VERSION.SDK_INT >= 28) {
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        try {
            manager.addView(view, params)
            islandView = view
            islandParams = params
            view.post { snapToCutout(view) }
        } catch (_: Exception) {
            islandView = null
            islandParams = null
        }
    }

    private fun detachWindow() {
        val view = islandView ?: return
        try { windowManager()?.removeView(view) } catch (_: Exception) {}
        islandView = null
        islandParams = null
    }

    /** Posisikan pil persis di tengah punch-hole (mengikuti DisplayCutout perangkat). */
    private fun snapToCutout(view: IslandView) {
        val rect = view.rootWindowInsets?.displayCutout?.boundingRects?.firstOrNull { it.top == 0 } ?: return
        val params = islandParams ?: return
        val target = (rect.centerY() - view.height / 2f).coerceAtLeast(0f).toInt()
        if (params.y != target) {
            params.y = target
            try { windowManager()?.updateViewLayout(view, params) } catch (_: Exception) {}
        }
    }

    private fun Int.dpFallback(): Int = (6f * context.resources.displayMetrics.density).toInt()

    // ---------------------------------------------------------- actions

    private fun handleAction(activity: IslandActivity, action: IslandView.Action) {
        when (action) {
            IslandView.Action.PLAY_PAUSE -> {
                val controller = mediaController ?: return
                val playing = activity.isPlaying
                try {
                    if (playing) controller.transportControls.pause() else controller.transportControls.play()
                } catch (_: Exception) {}
            }
            IslandView.Action.NEXT -> try { mediaController?.transportControls?.skipToNext() } catch (_: Exception) {}
            IslandView.Action.PREV -> try { mediaController?.transportControls?.skipToPrevious() } catch (_: Exception) {}
            IslandView.Action.STOP_VOICE -> onStopVoice?.invoke()
            IslandView.Action.OPEN -> {
                val pkg = activity.pkg
                if (pkg != null && pkg != context.packageName) {
                    launchApp(pkg)
                } else if (activity.kind == Kind.CHARGING) {
                    try {
                        context.startActivity(Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    } catch (_: Exception) {
                    }
                }
            }
        }
    }

    private fun launchApp(pkg: String) {
        try {
            val intent = context.packageManager.getLaunchIntentForPackage(pkg)
                ?: return
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        } catch (_: Exception) {
        }
    }

    // ------------------------------------------------------------- misc

    private fun appLabel(pkg: String): String = try {
        context.packageManager.getApplicationLabel(context.packageManager.getApplicationInfo(pkg, 0)).toString()
    } catch (_: Exception) {
        pkg
    }

    private fun appIcon(pkg: String): android.graphics.drawable.Drawable? = try {
        context.packageManager.getApplicationIcon(pkg)
    } catch (_: Exception) {
        null
    }

    private fun drawable(id: Int): android.graphics.drawable.Drawable? = try {
        context.resources.getDrawable(id, context.theme)
    } catch (_: Exception) {
        null
    }
}
