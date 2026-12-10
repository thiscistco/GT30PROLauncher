package com.gt30pro.launcher

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import java.util.Calendar

/**
 * Mesin alarm/timer/stopwatch untuk aplikasi bawaan JamGT.
 *
 * Alarm & timer dijadwalkan lewat [AlarmManager.setAlarmClock] — tepat waktu,
 * tetap berbunyi walau launcher ditutup / HP restart (dengan boot receiver),
 * dan TIDAK butuh izin SCHEDULE_EXACT_ALARM (pengecualian resmi API).
 * Stopwatch berbasis prefs (berjalan = { running, startedAt }) sehingga tahan
 * proses mati / reboot. Semua status disimpan di "jam_prefs" — tidak ada data
 * yang keluar dari perangkat.
 */
object JamScheduler {

    const val ACTION_JAM_ALARM = "com.gt30pro.launcher.action.JAM_ALARM"
    const val ACTION_JAM_TIMER = "com.gt30pro.launcher.action.JAM_TIMER"

    private const val REQ_ALARM = 5101
    private const val REQ_TIMER = 5102
    private const val REQ_SHOW = 5103

    fun prefs(ctx: Context) = ctx.getSharedPreferences("jam_prefs", Context.MODE_PRIVATE)

    // ---------------- alarm ----------------

    fun alarmEnabled(ctx: Context): Boolean = prefs(ctx).getBoolean("alarm_enabled", false)
    fun alarmHour(ctx: Context): Int = prefs(ctx).getInt("alarm_hour", 7)
    fun alarmMinute(ctx: Context): Int = prefs(ctx).getInt("alarm_minute", 0)

    /** Simpan jam & aktifkan alarm harian (dijadwalkan ulang otomatis setiap dering). */
    fun setAlarm(ctx: Context, hour: Int, minute: Int) {
        prefs(ctx).edit()
            .putInt("alarm_hour", hour)
            .putInt("alarm_minute", minute)
            .putBoolean("alarm_enabled", true)
            .apply()
        scheduleAlarm(ctx)
    }

    fun disableAlarm(ctx: Context) {
        prefs(ctx).edit().putBoolean("alarm_enabled", false).apply()
        cancelPending(ctx, ACTION_JAM_ALARM, REQ_ALARM)
    }

    /** (Re)jadwal dering berikutnya — hari ini bila belum lewat, besok bila sudah. */
    fun scheduleAlarm(ctx: Context) {
        val p = prefs(ctx)
        if (!p.getBoolean("alarm_enabled", false)) return
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, p.getInt("alarm_hour", 7))
            set(Calendar.MINUTE, p.getInt("alarm_minute", 0))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (cal.timeInMillis <= System.currentTimeMillis()) {
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        setAlarmClock(ctx, ACTION_JAM_ALARM, REQ_ALARM, cal.timeInMillis)
    }

    /** Tunda 5 menit (dipakai tombol "Tunda" di notifikasi dering). */
    fun snoozeAlarm(ctx: Context, minutes: Int) {
        setAlarmClock(ctx, ACTION_JAM_ALARM, REQ_ALARM, System.currentTimeMillis() + minutes * 60_000L)
    }

    // ---------------- timer ----------------

    fun timerEnabled(ctx: Context): Boolean = prefs(ctx).getBoolean("timer_enabled", false)
    fun timerEndAt(ctx: Context): Long = prefs(ctx).getLong("timer_end_at", 0L)
    fun timerDurationMin(ctx: Context): Int = prefs(ctx).getInt("timer_duration_min", 5)

    fun startTimer(ctx: Context, durationMin: Int) {
        val endAt = System.currentTimeMillis() + durationMin * 60_000L
        prefs(ctx).edit()
            .putBoolean("timer_enabled", true)
            .putLong("timer_end_at", endAt)
            .putInt("timer_duration_min", durationMin)
            .apply()
        setAlarmClock(ctx, ACTION_JAM_TIMER, REQ_TIMER, endAt)
    }

    fun cancelTimer(ctx: Context) {
        prefs(ctx).edit().putBoolean("timer_enabled", false).apply()
        cancelPending(ctx, ACTION_JAM_TIMER, REQ_TIMER)
    }

    /** Timer selesai (dipanggil receiver) — kembalikan state switch ke mati. */
    fun markTimerDone(ctx: Context) {
        prefs(ctx).edit().putBoolean("timer_enabled", false).apply()
    }

    // ---------------- stopwatch ----------------

    fun stopwatchRunning(ctx: Context): Boolean = prefs(ctx).getBoolean("stopwatch_running", false)
    fun stopwatchStartedAt(ctx: Context): Long = prefs(ctx).getLong("stopwatch_started_at", 0L)

    fun startStopwatch(ctx: Context) {
        prefs(ctx).edit()
            .putBoolean("stopwatch_running", true)
            .putLong("stopwatch_started_at", System.currentTimeMillis())
            .apply()
    }

    fun stopStopwatch(ctx: Context) {
        prefs(ctx).edit().putBoolean("stopwatch_running", false).apply()
    }

    fun stopwatchElapsedMs(ctx: Context): Long =
        if (stopwatchRunning(ctx)) System.currentTimeMillis() - stopwatchStartedAt(ctx) else 0L

    // ---------------- boot ----------------

    /** Pasang ulang alarm/timer setelah boot dari prefs. */
    fun rearmAfterBoot(ctx: Context) {
        scheduleAlarm(ctx)
        val p = prefs(ctx)
        if (p.getBoolean("timer_enabled", false)) {
            val endAt = p.getLong("timer_end_at", 0L)
            if (endAt > System.currentTimeMillis()) {
                setAlarmClock(ctx, ACTION_JAM_TIMER, REQ_TIMER, endAt)
            } else {
                markTimerDone(ctx)
            }
        }
    }

    // ---------------- internal ----------------

    private fun alarmManager(ctx: Context): AlarmManager? =
        ctx.getSystemService(Context.ALARM_SERVICE) as? AlarmManager

    private fun showIntent(ctx: Context): PendingIntent {
        val intent = Intent(ctx, MainActivity::class.java)
        return PendingIntent.getActivity(
            ctx,
            REQ_SHOW,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun operation(ctx: Context, action: String, reqCode: Int): PendingIntent {
        val intent = Intent(ctx, JamAlarmReceiver::class.java).apply { this.action = action }
        return PendingIntent.getBroadcast(
            ctx,
            reqCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun setAlarmClock(ctx: Context, action: String, reqCode: Int, triggerAt: Long) {
        val manager = alarmManager(ctx) ?: return
        try {
            manager.setAlarmClock(
                AlarmManager.AlarmClockInfo(triggerAt, showIntent(ctx)),
                operation(ctx, action, reqCode),
            )
        } catch (_: Exception) {
        }
    }

    private fun cancelPending(ctx: Context, action: String, reqCode: Int) {
        try {
            alarmManager(ctx)?.cancel(operation(ctx, action, reqCode))
        } catch (_: Exception) {
        }
    }
}
