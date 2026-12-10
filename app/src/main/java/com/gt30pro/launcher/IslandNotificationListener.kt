package com.gt30pro.launcher

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

/**
 * Jembatan izin "Akses notifikasi" → Island.
 * JANGAN proses isi notifikasi di sini — semua penyaringan & privasi ada di
 * [IslandController]. Service ini sengaja setipis mungkin.
 */
class IslandNotificationListener : NotificationListenerService() {

    override fun onListenerConnected() {
        super.onListenerConnected()
        IslandController.instance?.refreshMediaSessions()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        sbn ?: return
        try {
            IslandController.instance?.onNotificationPosted(sbn)
        } catch (_: Exception) {
        }
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        sbn ?: return
        try {
            IslandController.instance?.onNotificationRemoved(sbn)
        } catch (_: Exception) {
        }
    }
}
