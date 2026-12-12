package com.gt30pro.icons

/** Katalog 2 ikon IkonGT — dipakai pratinjau di dalam aplikasi (bersama :app dan :iconpack). Dibangun ulang bertahap satu per satu (1.1.1.1, WhatsApp). */
object IconsCatalog {
    data class Entry(val res: Int, val label: String)

    val ALL: List<Entry> = listOf(
        Entry(R.drawable.gt_1111_art, "1.1.1.1"),
        Entry(R.drawable.gt_wa_art, "WhatsApp"),
    )
}
