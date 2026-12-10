package com.gt30pro.launcher

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** Penerima dering alarm & timer JamGT → teruskan ke layanan dering. */
class JamAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            JamScheduler.ACTION_JAM_ALARM -> {
                // alarm harian: pasang ulang untuk besok/beranda berikutnya
                JamScheduler.scheduleAlarm(context)
                JamAlarmService.startRinging(context, JamAlarmService.Ring.ALARM)
            }
            JamScheduler.ACTION_JAM_TIMER -> {
                JamScheduler.markTimerDone(context)
                JamAlarmService.startRinging(context, JamAlarmService.Ring.TIMER)
            }
        }
    }
}

/** Pasang ulang alarm/timer setelah boot. */
class JamBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            try {
                JamScheduler.rearmAfterBoot(context)
            } catch (_: Exception) {
            }
        }
    }
}
