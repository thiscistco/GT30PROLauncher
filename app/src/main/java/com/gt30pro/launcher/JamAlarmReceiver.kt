package com.gt30pro.launcher

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** Penerima dering alarm & timer GTclock → teruskan ke layanan dering. */
class JamAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            JamScheduler.ACTION_JAM_ALARM -> {
                val alarmId = intent.getLongExtra(JamScheduler.EXTRA_ALARM_ID, -1L)
                if (alarmId > 0) {
                    // Sekali -> dimatikan; berulang -> dijadwalkan periode berikutnya
                    JamScheduler.onAlarmFired(context, alarmId)
                    JamAlarmService.startRinging(context, JamAlarmService.Ring.ALARM, alarmId)
                } else {
                    JamScheduler.scheduleAllAlarms(context)
                    JamAlarmService.startRinging(context, JamAlarmService.Ring.ALARM)
                }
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
