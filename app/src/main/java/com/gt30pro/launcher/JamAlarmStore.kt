package com.gt30pro.launcher

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * Model alarm GTclock: banyak alarm, masing-masing punya waktu, hari pengulangan,
 * dan sakelar sendiri. Disimpan sebagai JSON di "jam_prefs" (kunci "alarms_json");
 * tidak ada data yang keluar dari perangkat.
 *
 * [JamAlarmItem.repeatMask]: bit per hari sesuai [java.util.Calendar.DAY_OF_WEEK]
 * (Sunday = bit 0 ... Saturday = bit 6). 0 = alarm SEKALI (tidak diulang).
 */
data class JamAlarmItem(
    val id: Long,
    val hour: Int,
    val minute: Int,
    val enabled: Boolean,
    val repeatMask: Int,
) {
    fun repeatsOn(calDayOfWeek: Int): Boolean = repeatMask and (1 shl (calDayOfWeek - 1)) != 0

    fun repeatSummary(): String {
        if (repeatMask == 0) return "Sekali"
        if (repeatMask == 0b1111111) return "Setiap hari"
        if (repeatMask == 0b0111110) return "Hari kerja"   // Sen..Jum
        if (repeatMask == 0b1000001) return "Akhir pekan"  // Min & Sab
        val names = arrayOf("Min", "Sen", "Sel", "Rab", "Kam", "Jum", "Sab")
        val sb = StringBuilder()
        for (i in 0..6) {
            if (repeatMask and (1 shl i) != 0) {
                if (sb.isNotEmpty()) sb.append(", ")
                sb.append(names[i])
            }
        }
        return sb.toString()
    }

    fun timeLabel(): String = String.format(java.util.Locale.ROOT, "%02d:%02d", hour, minute)
}

/** Simpan & baca daftar alarm (JSON di SharedPreferences) + migrasi alarm tunggal lama. */
object JamAlarmStore {

    private const val KEY_ALARMS = "alarms_json"
    private const val KEY_SEQ = "alarm_id_seq"
    private const val KEY_MIGRATED = "alarms_migrated_from_single"

    private fun prefs(ctx: Context) = ctx.getSharedPreferences("jam_prefs", Context.MODE_PRIVATE)

    private fun parseList(raw: String?): List<JamAlarmItem> {
        if (raw == null) return emptyList()
        return try {
            val arr = JSONArray(raw)
            val out = ArrayList<JamAlarmItem>(arr.length())
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                out.add(
                    JamAlarmItem(
                        id = o.optLong("id", i.toLong() + 1),
                        hour = o.optInt("hour", 7).coerceIn(0, 23),
                        minute = o.optInt("minute", 0).coerceIn(0, 59),
                        enabled = o.optBoolean("enabled", false),
                        repeatMask = o.optInt("repeat", 0) and 0b1111111,
                    ),
                )
            }
            out
        } catch (_: Exception) {
            emptyList()
        }
    }

    /** Semua alarm, terurut berdasarkan waktu (terdekat di atas). */
    fun all(ctx: Context): List<JamAlarmItem> {
        migrateLegacyIfNeeded(ctx)
        return parseList(prefs(ctx).getString(KEY_ALARMS, null))
            .sortedWith(compareBy({ it.hour }, { it.minute }, { it.id }))
    }

    fun byId(ctx: Context, id: Long): JamAlarmItem? = all(ctx).firstOrNull { it.id == id }

    /** Id berikutnya dari penghitung yang naik terus (unik selamanya). */
    private fun nextId(ctx: Context): Long {
        val p = prefs(ctx)
        val n = p.getLong(KEY_SEQ, 1L)
        p.edit().putLong(KEY_SEQ, n + 1).apply()
        return n
    }

    /** Kode PendingIntent unik per alarm (id berikutnya 1,2,3... tidak pernah kembar). */
    fun requestCodeFor(item: JamAlarmItem): Int = (6300 + item.id).toInt()

    fun add(ctx: Context, hour: Int, minute: Int, repeatMask: Int, enabled: Boolean = true): JamAlarmItem {
        val item = JamAlarmItem(
            id = nextId(ctx),
            hour = hour.coerceIn(0, 23),
            minute = minute.coerceIn(0, 59),
            enabled = enabled,
            repeatMask = repeatMask and 0b1111111,
        )
        putAll(ctx, parseList(prefs(ctx).getString(KEY_ALARMS, null)) + item)
        return item
    }

    fun update(ctx: Context, item: JamAlarmItem) {
        val list = parseList(prefs(ctx).getString(KEY_ALARMS, null))
            .map { if (it.id == item.id) item else it }
        putAll(ctx, list)
    }

    fun setEnabled(ctx: Context, id: Long, on: Boolean) {
        val list = parseList(prefs(ctx).getString(KEY_ALARMS, null))
            .map { if (it.id == id) it.copy(enabled = on) else it }
        putAll(ctx, list)
    }

    fun remove(ctx: Context, id: Long) {
        val list = parseList(prefs(ctx).getString(KEY_ALARMS, null)).filterNot { it.id == id }
        putAll(ctx, list)
    }

    private fun putAll(ctx: Context, items: List<JamAlarmItem>) {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject()
                    .put("id", item.id)
                    .put("hour", item.hour)
                    .put("minute", item.minute)
                    .put("enabled", item.enabled)
                    .put("repeat", item.repeatMask),
            )
        }
        prefs(ctx).edit().putString(KEY_ALARMS, arr.toString()).apply()
    }

    /** Pindahkan alarm tunggal warisan v1.170 (alarm_hour/enabled) menjadi satu entri daftar. */
    private fun migrateLegacyIfNeeded(ctx: Context) {
        val p = prefs(ctx)
        if (p.getBoolean(KEY_MIGRATED, false)) return
        val legacyHour = p.getInt("alarm_hour", -1)
        if (legacyHour >= 0) {
            val existing = parseList(p.getString(KEY_ALARMS, null))
            val item = JamAlarmItem(
                id = nextId(ctx),
                hour = legacyHour.coerceIn(0, 23),
                minute = p.getInt("alarm_minute", 0).coerceIn(0, 59),
                enabled = p.getBoolean("alarm_enabled", false),
                repeatMask = 0b1111111, // alarm harian lama = setiap hari
            )
            putAll(ctx, listOf(item) + existing)
        }
        p.edit()
            .putBoolean(KEY_MIGRATED, true)
            .remove("alarm_hour")
            .remove("alarm_minute")
            .remove("alarm_enabled")
            .apply()
    }
}
