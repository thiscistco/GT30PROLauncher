package com.gt30pro.icons

/** Katalog 1 ikon IkonGT — dipakai pratinjau di dalam aplikasi (bersama :app dan :iconpack). Dibangun ulang bertahap satu per satu, mulai dari 1.1.1.1. */
object IconsCatalog {
    data class Entry(val res: Int, val label: String)

    val ALL: List<Entry> = listOf(
        Entry(R.drawable.gt_1111_art, "1.1.1.1"),
    )
}
