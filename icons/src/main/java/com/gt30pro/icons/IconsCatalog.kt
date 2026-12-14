package com.gt30pro.icons

/** Katalog ikon GTcon — dipakai pratinjau di dalam aplikasi (bersama :app dan :iconpack). ALL terurut berdasarkan nama aplikasi (alfabet). Dibangun ulang bertahap. */
object IconsCatalog {
    data class Entry(val res: Int, val label: String)

    val ALL: List<Entry> = listOf(
        Entry(R.drawable.gt_1111_art, "1.1.1.1"),
        Entry(R.drawable.gt_alibaba_art, "Alibaba"),
        Entry(R.drawable.gt_androidtvremote_art, "Android TV Remote"),
        Entry(R.drawable.gt_apkextractor_art, "APK Extractor"),
        Entry(R.drawable.gt_bilibili_art, "BiliBili"),
        Entry(R.drawable.gt_brave_art, "Brave"),
        Entry(R.drawable.gt_chatgpt_art, "ChatGPT"),
        Entry(R.drawable.gt_chatterui_art, "ChatterUI"),
        Entry(R.drawable.gt_byond_art, "BYOND"),
        Entry(R.drawable.gt_chrome_art, "Chrome"),
        Entry(R.drawable.gt_clock_art, "Clock"),
        Entry(R.drawable.gt_compass_art, "Compass"),
        Entry(R.drawable.gt_contact_art, "Contact"),
        Entry(R.drawable.gt_ebay_art, "eBay"),
        Entry(R.drawable.gt_excel_art, "Excel"),
        Entry(R.drawable.gt_facebook_art, "Facebook"),
        Entry(R.drawable.gt_fdroid_art, "F-Droid"),
        Entry(R.drawable.gt_fmradio_art, "FM Radio"),
        Entry(R.drawable.gt_folax_art, "Folax"),
        Entry(R.drawable.gt_gallery_art, "Galeri"),
        Entry(R.drawable.gt_gboard_art, "GBoard"),
        Entry(R.drawable.gt_gemini_art, "Gemini"),
        Entry(R.drawable.gt_github_art, "GitHub"),
        Entry(R.drawable.gt_gmail_art, "Gmail"),
        Entry(R.drawable.gt_google_art, "Google"),
        Entry(R.drawable.gt_gauthenticator_art, "Google Authenticator"),
        Entry(R.drawable.gt_calendar_art, "Google Calendar"),
        Entry(R.drawable.gt_gdocs_art, "Google Docs"),
        Entry(R.drawable.gt_drive_art, "Google Drive"),
        Entry(R.drawable.gt_maps_art, "Google Maps"),
        Entry(R.drawable.gt_photos_art, "Google Photos"),
        Entry(R.drawable.gt_playstore_art, "Google Play Store"),
        Entry(R.drawable.gt_grab_art, "Grab"),
        Entry(R.drawable.gt_camera_art, "Kamera"),
        Entry(R.drawable.gt_wa_art, "WhatsApp"),
        Entry(R.drawable.gt_youtube_art, "YouTube"),
    ).sortedBy { it.label }
}
