package com.gt30pro.launcher

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import java.util.Calendar

/**
 * Mesin alarm/timer/stopwatch untuk aplikasi bawaan GTclock.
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

    private const val REQ_TIMER = 5102
    private const val REQ_SHOW = 5103
    const val EXTRA_ALARM_ID = "alarm_id"
    private const val REQ_SNOOZE_BASE = 6800

    fun prefs(ctx: Context) = ctx.getSharedPreferences("jam_prefs", Context.MODE_PRIVATE)

    // ---------------- alarm (banyak; model di JamAlarmStore) ----------------

    /** Waktu dering berikutnya (ms) untuk pola jam/menit/hari ini.
     *  0 = alarm SEKALI yang waktunya sudah lewat (pemanggil mematikannya). */
    fun nextAlarmTriggerAt(hour: Int, minute: Int, repeatMask: Int): Long {
        for (dayOffset in 0..7) {
            val cal = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, hour)
                set(Calendar.MINUTE, minute)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                add(Calendar.DAY_OF_YEAR, dayOffset)
            }
            if (cal.timeInMillis <= System.currentTimeMillis()) continue
            if (repeatMask == 0) {
                // alarm sekali: hari ini kalau belum lewat, kalau tidak — tidak ada lagi
                return if (dayOffset == 0) cal.timeInMillis else 0L
            }
            val bit = 1 shl (cal.get(Calendar.DAY_OF_WEEK) - 1)
            if (repeatMask and bit != 0) return cal.timeInMillis
        }
        return 0L
    }

    /** Pasang ulang SEMUA alarm sesuai sakelar masing-masing (dipakai boot & setelah simpan). */
    fun scheduleAllAlarms(ctx: Context) {
        for (item in JamAlarmStore.all(ctx)) {
            if (item.enabled) scheduleAlarmItem(ctx, item) else cancelAlarmItem(ctx, item)
        }
    }

    /** (Re)jadwal satu alarm. Alarm "Sekali" yang waktunya sudah lewat dimatikan otomatis. */
    fun scheduleAlarmItem(ctx: Context, item: JamAlarmItem) {
        if (!item.enabled) { cancelAlarmItem(ctx, item); return }
        val at = nextAlarmTriggerAt(item.hour, item.minute, item.repeatMask)
        if (at == 0L) {
            JamAlarmStore.setEnabled(ctx, item.id, false)
            cancelAlarmItem(ctx, item)
            return
        }
        setAlarmClock(ctx, ACTION_JAM_ALARM, JamAlarmStore.requestCodeFor(item), at, item.id)
    }

    fun cancelAlarmItem(ctx: Context, item: JamAlarmItem) {
        cancelPending(ctx, ACTION_JAM_ALARM, JamAlarmStore.requestCodeFor(item))
    }

    fun setAlarmEnabled(ctx: Context, id: Long, on: Boolean) {
        JamAlarmStore.setEnabled(ctx, id, on)
        val item = JamAlarmStore.byId(ctx, id) ?: return
        if (on) scheduleAlarmItem(ctx, item) else cancelAlarmItem(ctx, item)
    }

    /** Dipanggil receiver saat alarm berbunyi:
     *  alarm "Sekali" dimatikan; alarm berulang dijadwalkan untuk periode berikutnya. */
    fun onAlarmFired(ctx: Context, id: Long) {
        val item = JamAlarmStore.byId(ctx, id) ?: return
        if (item.repeatMask == 0) {
            JamAlarmStore.setEnabled(ctx, id, false)
        } else {
            scheduleAlarmItem(ctx, item)
        }
    }

    /** Tunda beberapa menit untuk alarm yang sedang berbunyi. */
    fun snoozeAlarmById(ctx: Context, id: Long, minutes: Int) {
        setAlarmClock(
            ctx,
            ACTION_JAM_ALARM,
            (REQ_SNOOZE_BASE + id).toInt(),
            System.currentTimeMillis() + minutes * 60_000L,
            id,
        )
    }

    // ---------------- timer ----------------

    fun timerEnabled(ctx: Context): Boolean = prefs(ctx).getBoolean("timer_enabled", false)
    fun timerEndAt(ctx: Context): Long = prefs(ctx).getLong("timer_end_at", 0L)
    fun timerDurationMin(ctx: Context): Int = prefs(ctx).getInt("timer_duration_min", 5)
    fun timerState(ctx: Context): String =
        if (timerEnabled(ctx)) "running" else prefs(ctx).getString("timer_state", "idle") ?: "idle"
    fun timerTotalMs(ctx: Context): Long = prefs(ctx).getLong("timer_total_ms", 5L * 60_000L)
    fun timerPausedRemainingMs(ctx: Context): Long = prefs(ctx).getLong("timer_paused_remaining_ms", 0L)

    /** Sisa waktu (ms) — akurat dari end_at saat jalan, atau paused_remaining saat dijeda. */
    fun timerRemainingMs(ctx: Context): Long {
        if (timerEnabled(ctx)) return (timerEndAt(ctx) - System.currentTimeMillis()).coerceAtLeast(0L)
        return prefs(ctx).getLong("timer_paused_remaining_ms", 0L)
    }

    /** Mulai timer baru (akurasi ms; durasi bebas, dipakai chip preset di GTclock). */
    fun startTimerMs(ctx: Context, totalMs: Long) {
        val total = totalMs.coerceIn(1_000L, 120L * 60_000L)
        val endAt = System.currentTimeMillis() + total
        prefs(ctx).edit()
            .putBoolean("timer_enabled", true)
            .putLong("timer_end_at", endAt)
            .putInt("timer_duration_min", (total / 60_000L).toInt().coerceAtLeast(1))
            .putLong("timer_total_ms", total)
            .putLong("timer_paused_remaining_ms", 0L)
            .putString("timer_state", "running")
            .apply()
        setAlarmClock(ctx, ACTION_JAM_TIMER, REQ_TIMER, endAt)
    }

    /** Jeda timer berjalan — sisa disimpan, alarm dibatalkan. */
    fun pauseTimer(ctx: Context) {
        if (!timerEnabled(ctx)) return
        val remaining = timerRemainingMs(ctx)
        prefs(ctx).edit()
            .putBoolean("timer_enabled", false)
            .putLong("timer_paused_remaining_ms", remaining)
            .putString("timer_state", "paused")
            .apply()
        cancelPending(ctx, ACTION_JAM_TIMER, REQ_TIMER)
    }

    /** Lanjutkan timer yang dijeda. False bila tidak ada sisa waktu. */
    fun resumeTimer(ctx: Context): Boolean {
        val remaining = prefs(ctx).getLong("timer_paused_remaining_ms", 0L)
        if (remaining <= 0L) return false
        val endAt = System.currentTimeMillis() + remaining
        prefs(ctx).edit()
            .putBoolean("timer_enabled", true)
            .putLong("timer_end_at", endAt)
            .putString("timer_state", "running")
            .apply()
        setAlarmClock(ctx, ACTION_JAM_TIMER, REQ_TIMER, endAt)
        return true
    }

    /** Kembalikan ke state idle dengan sisa = total (dipakai tombol Reset). */
    fun resetTimer(ctx: Context) {
        cancelTimer(ctx)
        prefs(ctx).edit()
            .putLong("timer_paused_remaining_ms", prefs(ctx).getLong("timer_total_ms", 5L * 60_000L))
            .putString("timer_state", "idle")
            .apply()
    }

    fun startTimer(ctx: Context, durationMin: Int) {
        startTimerMs(ctx, durationMin * 60_000L)
    }

    fun cancelTimer(ctx: Context) {
        prefs(ctx).edit()
            .putBoolean("timer_enabled", false)
            .putString("timer_state", "idle")
            .putLong(
                "timer_paused_remaining_ms",
                prefs(ctx).getLong("timer_total_ms", 5L * 60_000L),
            )
            .apply()
        cancelPending(ctx, ACTION_JAM_TIMER, REQ_TIMER)
    }

    /** Timer selesai (dipanggil receiver) — kembalikan state switch ke mati. */
    fun markTimerDone(ctx: Context) {
        prefs(ctx).edit()
            .putBoolean("timer_enabled", false)
            .putLong("timer_paused_remaining_ms", 0L)
            .putString("timer_state", "done")
            .apply()
    }

    // ---------------- stopwatch ----------------

    /** Akumulasi (ms) sebelum segmen berjalan sekarang. Stopwatch = timestamp absolut,
     *  jadi tahan proses dimatikan / reboot; panel tinggal menghitung ulang. */
    fun stopwatchRunning(ctx: Context): Boolean = prefs(ctx).getBoolean("sw_running", false)
    fun stopwatchStartedAt(ctx: Context): Long = prefs(ctx).getLong("sw_started_at", 0L)
    fun stopwatchBaseMs(ctx: Context): Long = prefs(ctx).getLong("sw_base_ms", 0L)

    /** Total waktu berjalan (ms) — akurat walau layar mati/reboot. */
    fun stopwatchElapsedMs(ctx: Context): Long {
        val base = stopwatchBaseMs(ctx)
        return if (stopwatchRunning(ctx)) {
            base + (System.currentTimeMillis() - stopwatchStartedAt(ctx)).coerceAtLeast(0L)
        } else {
            base
        }
    }

    fun startStopwatch(ctx: Context) {
        prefs(ctx).edit()
            .putBoolean("sw_running", true)
            .putLong("sw_started_at", System.currentTimeMillis())
            .apply()
    }

    fun pauseStopwatch(ctx: Context) {
        if (!stopwatchRunning(ctx)) return
        val elapsed = stopwatchElapsedMs(ctx)
        prefs(ctx).edit()
            .putBoolean("sw_running", false)
            .putLong("sw_base_ms", elapsed)
            .putLong("sw_started_at", 0L)
            .apply()
    }

    /** true = kini berjalan; false = kini dijeda. */
    fun toggleStopwatch(ctx: Context): Boolean {
        if (stopwatchRunning(ctx)) {
            pauseStopwatch(ctx)
            return false
        }
        startStopwatch(ctx)
        return true
    }

    /** Kembali ke nol (juga menghapus semua putaran). */
    fun resetStopwatch(ctx: Context) {
        prefs(ctx).edit()
            .putBoolean("sw_running", false)
            .putLong("sw_base_ms", 0L)
            .putLong("sw_started_at", 0L)
            .remove("sw_laps_json")
            .apply()
    }

    data class JamStopwatchLap(val n: Int, val lapMs: Long, val totalMs: Long)

    /** Semua putaran tercatat (urut lap 1..n). */
    fun stopwatchLaps(ctx: Context): List<JamStopwatchLap> {
        val raw = prefs(ctx).getString("sw_laps_json", null) ?: return emptyList()
        return try {
            val arr = org.json.JSONArray(raw)
            val out = ArrayList<JamStopwatchLap>(arr.length())
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                out.add(
                    JamStopwatchLap(
                        n = o.optInt("n", i + 1),
                        lapMs = o.optLong("lap", 0L),
                        totalMs = o.optLong("total", 0L),
                    ),
                )
            }
            out
        } catch (_: Exception) {
            emptyList()
        }
    }

    /** Catat putaran baru; null bila stopwatch tidak berjalan. */
    fun addStopwatchLap(ctx: Context): JamStopwatchLap? {
        if (!stopwatchRunning(ctx)) return null
        val elapsed = stopwatchElapsedMs(ctx)
        val laps = stopwatchLaps(ctx)
        val lap = JamStopwatchLap(
            n = laps.size + 1,
            lapMs = (elapsed - (laps.lastOrNull()?.totalMs ?: 0L)).coerceAtLeast(0L),
            totalMs = elapsed,
        )
        val arr = org.json.JSONArray()
        (laps + lap).forEach { l ->
            arr.put(
                org.json.JSONObject()
                    .put("n", l.n)
                    .put("lap", l.lapMs)
                    .put("total", l.totalMs),
            )
        }
        prefs(ctx).edit().putString("sw_laps_json", arr.toString()).apply()
        return lap
    }

    // ---------------- boot ----------------

    /** Pasang ulang alarm/timer setelah boot dari prefs. */
    fun rearmAfterBoot(ctx: Context) {
        scheduleAllAlarms(ctx)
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

    private fun operation(ctx: Context, action: String, reqCode: Int, alarmId: Long? = null): PendingIntent {
        val intent = Intent(ctx, JamAlarmReceiver::class.java).apply {
            this.action = action
            if (alarmId != null) putExtra(EXTRA_ALARM_ID, alarmId)
        }
        return PendingIntent.getBroadcast(
            ctx,
            reqCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun setAlarmClock(ctx: Context, action: String, reqCode: Int, triggerAt: Long, alarmId: Long? = null) {
        val manager = alarmManager(ctx) ?: return
        try {
            manager.setAlarmClock(
                AlarmManager.AlarmClockInfo(triggerAt, showIntent(ctx)),
                operation(ctx, action, reqCode, alarmId),
            )
        } catch (_: Exception) {
        }
    }

    private fun cancelPending(ctx: Context, action: String, reqCode: Int, alarmId: Long? = null) {
        try {
            alarmManager(ctx)?.cancel(operation(ctx, action, reqCode, alarmId))
        } catch (_: Exception) {
        }
    }
}
