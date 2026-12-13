package com.gt30pro.icons

/** Katalog ikon IkonGT — dipakai pratinjau di dalam aplikasi (bersama :app dan :iconpack). ALL terurut berdasarkan nama aplikasi (alfabet). Dibangun ulang bertahap. */
object IconsCatalog {
    data class Entry(val res: Int, val label: String)

    val ALL: List<Entry> = listOf(
        Entry(R.drawable.gt_1111_art, "1.1.1.1"),
        Entry(R.drawable.gt_alibaba_art, "Alibaba"),
        Entry(R.drawable.gt_androidtvremote_art, "Android TV Remote"),
        Entry(R.drawable.gt_apkextractor_art, "APK Extractor"),
        Entry(R.drawable.gt_bilibili_art, "BiliBili"),
        Entry(R.drawable.gt_brave_art, "Brave"),
        Entry(R.drawable.gt_byond_art, "BYOND"),
        Entry(R.drawable.gt_gallery_art, "Galeri"),
        Entry(R.drawable.gt_gauthenticator_art, "Google Authenticator"),
        Entry(R.drawable.gt_wa_art, "WhatsApp"),
    ).sortedBy { it.label }
}
