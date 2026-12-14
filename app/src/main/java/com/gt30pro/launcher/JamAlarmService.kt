package com.gt30pro.launcher

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.media.RingtoneManager

/**
 * Deringan alarm/timer GTclock. Foreground service (mediaPlayback) agar bunyi
 * tetap jalan saat layar mati / launcher ditutup. Notifikasi: [Hentikan],
 * dan [Tunda 5 mnt] khusus alarm. Auto-mati setelah 5 menit.
 */
class JamAlarmService : Service() {

    enum class Ring { ALARM, TIMER }

    companion object {
        const val ACTION_RING = "com.gt30pro.launcher.action.JAM_RING"
        const val ACTION_STOP = "com.gt30pro.launcher.action.JAM_STOP"
        const val ACTION_SNOOZE = "com.gt30pro.launcher.action.JAM_SNOOZE"
        const val EXTRA_RING = "ring_type"
        const val EXTRA_ALARM_ID = "alarm_id"

        private const val CHANNEL_ID = "jam_gt_alarm"
        private const val NOTIF_ID = 6101
        private const val MAX_RING_MS = 5 * 60_000L

        fun startRinging(context: Context, ring: Ring, alarmId: Long? = null) {
            try {
                val intent = Intent(context, JamAlarmService::class.java).apply {
                    action = ACTION_RING
                    putExtra(EXTRA_RING, ring.name)
                    if (alarmId != null && alarmId > 0) putExtra(EXTRA_ALARM_ID, alarmId)
                }
                if (Build.VERSION.SDK_INT >= 26) context.startForegroundService(intent)
                else context.startService(intent)
            } catch (_: Exception) {
            }
        }

        fun stop(context: Context) {
            try {
                context.startService(Intent(context, JamAlarmService::class.java).setAction(ACTION_STOP))
            } catch (_: Exception) {
            }
        }
    }

    private var player: MediaPlayer? = null
    private var wakeLock: PowerManager.WakeLock? = null

    /** Id alarm yang sedang berbunyi (untuk tombol "Tunda"). -1 = timer/tidak diketahui. */
    private var lastAlarmId: Long = -1L
    private val autoStop = android.os.Handler(android.os.Looper.getMainLooper())
    private val autoStopRunnable = Runnable { stopRinging() }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> stopRinging()
            ACTION_SNOOZE -> {
                try {
                    if (lastAlarmId > 0) JamScheduler.snoozeAlarmById(this, lastAlarmId, 5)
                } catch (_: Exception) {}
                stopRinging()
            }
            else -> {
                val ring = try {
                    Ring.valueOf(intent?.getStringExtra(EXTRA_RING) ?: Ring.ALARM.name)
                } catch (_: Exception) {
                    Ring.ALARM
                }
                lastAlarmId = intent?.getLongExtra(EXTRA_ALARM_ID, -1L) ?: -1L
                startRinging(ring)
            }
        }
        return START_NOT_STICKY
    }

    private fun startRinging(ring: Ring) {
        ensureChannel()
        val notification = buildNotification(ring)
        try {
            if (Build.VERSION.SDK_INT >= 29) {
                startForeground(NOTIF_ID, notification, android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
            } else {
                @Suppress("DEPRECATION")
                startForeground(NOTIF_ID, notification)
            }
        } catch (_: Exception) {
        }
        acquireWakeLock()
        playAlarmSound()
        autoStop.removeCallbacks(autoStopRunnable)
        autoStop.postDelayed(autoStopRunnable, MAX_RING_MS)
    }

    private fun stopRinging() {
        autoStop.removeCallbacks(autoStopRunnable)
        try { player?.stop() } catch (_: Exception) {}
        try { player?.release() } catch (_: Exception) {}
        player = null
        releaseWakeLock()
        try { stopForeground(STOP_FOREGROUND_REMOVE) } catch (_: Exception) {}
        stopSelf()
    }

    override fun onDestroy() {
        autoStop.removeCallbacks(autoStopRunnable)
        try { player?.release() } catch (_: Exception) {}
        player = null
        releaseWakeLock()
        super.onDestroy()
    }

    private fun acquireWakeLock() {
        releaseWakeLock()
        try {
            val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager
            wakeLock = pm?.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "LauncherGT:JamAlarm")?.apply {
                setReferenceCounted(false)
                acquire(MAX_RING_MS)
            }
        } catch (_: Exception) {
        }
    }

    private fun releaseWakeLock() {
        try { wakeLock?.release() } catch (_: Exception) {}
        wakeLock = null
    }

    private fun playAlarmSound() {
        stopPlayerOnly()
        try {
            val uri: Uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            player = MediaPlayer().apply {
                setDataSource(this@JamAlarmService, uri)
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build(),
                )
                isLooping = true
                prepare()
                start()
            }
        } catch (_: Exception) {
        }
    }

    private fun stopPlayerOnly() {
        try { player?.stop() } catch (_: Exception) {}
        try { player?.release() } catch (_: Exception) {}
        player = null
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT < 26) return
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return
        try {
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "Alarm & timer GTclock", NotificationManager.IMPORTANCE_HIGH).apply {
                    description = "Deringan alarm dan timer aplikasi GTclock"
                    setSound(null, null)
                    enableVibration(true)
                },
            )
        } catch (_: Exception) {
        }
    }

    private fun buildNotification(ring: Ring): Notification {
        val content = if (ring == Ring.ALARM) "Alarm GTclock" else "Timer GTclock selesai"
        val detail = if (ring == Ring.ALARM) "Ketuk untuk membuka GTclock" else "Waktu timer habis"
        val openIntent = PendingIntent.getActivity(
            this,
            6102,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val stopIntent = PendingIntent.getService(
            this,
            6103,
            Intent(this, JamAlarmService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val builder = if (Build.VERSION.SDK_INT >= 26) {
            Notification.Builder(this, CHANNEL_ID)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
        }
        builder.setContentTitle(content)
            .setContentText(detail)
            .setSmallIcon(R.drawable.ic_alarm)
            .setContentIntent(openIntent)
            .setCategory(Notification.CATEGORY_ALARM)
            .setOngoing(true)
            .setAutoCancel(false)
            .setPriority(Notification.PRIORITY_MAX)
        if (ring == Ring.ALARM) {
            val snoozeIntent = PendingIntent.getService(
                this,
                6104,
                Intent(this, JamAlarmService::class.java).setAction(ACTION_SNOOZE),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            builder.addAction(Notification.Action.Builder(null, "Tunda 5 mnt", snoozeIntent).build())
        }
        builder.addAction(Notification.Action.Builder(null, "Hentikan", stopIntent).build())
        if (ring == Ring.ALARM && Build.VERSION.SDK_INT >= 21) {
            builder.setFullScreenIntent(openIntent, true)
        }
        return builder.build()
    }
}
