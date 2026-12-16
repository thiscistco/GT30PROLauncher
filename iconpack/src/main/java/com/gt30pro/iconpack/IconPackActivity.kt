package com.gt30pro.iconpack

import android.app.Activity
import android.content.ComponentName
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import android.view.View
import com.gt30pro.icons.IconsCatalog
import com.gt30pro.icons.SoftTileView

/**
 * Halaman GTcon: menjelaskan cara menerapkan + tombol pintasan
 * ke pengaturan LauncherGT (ikon paket ini), plus pratinjau kisi ikon
 * bergaya tombol Super App (kolom tetap, SoftTileView, glif 75%).
 */
class IconPackActivity : Activity() {

    private val launcherPkg = "com.gt30pro.launcher"
    private val launcherActivity = "com.gt30pro.launcher.MainActivity"
    private val actionApplyPack = "com.gt30pro.launcher.APPLY_ICON_PACK"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val density = resources.displayMetrics.density
        fun dp(v: Int) = (v * density).toInt()

        val bg = 0xFFEBECF0.toInt()
        val bodyText = 0xFF3A3F4A.toInt()
        val sub = 0xFF8B909E.toInt()
        val accent = 0xFFF97316.toInt()

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(bg)
            setPadding(dp(28), dp(36), dp(28), dp(28))
        }

        root.addView(TextView(this).apply {
            setText(R.string.app_name)
            setTextColor(bodyText)
            textSize = 26f
            setTypeface(typeface, Typeface.BOLD)
        })
        root.addView(TextView(this).apply {
            text = "86 ikon — terurut berdasarkan nama aplikasi (1.1.1.1, APK Extractor, Alibaba, Android TV Remote, BYOND, BiliBili, Brave, ChatGPT, ChatterUI, Chrome, Clock, Compass, Contact, Excel, F-Droid, FM Radio, Facebook, Folax, GBoard, Galeri, Gemini, GitHub, Gmail, Google, Google Authenticator, Google Calendar, Google Docs, Google Drive, Google Maps, Google Photos, Google Play Store, Google Sheets, Grab, Instagram, Instapaper, KDE Connect, Kamera, Key Mapper, Link to Windows, LocalSend, MX Player, MacroDroid, Magic Chess, Microsoft 365 Admin, Miracast, Mobile JKN, Music Player, My Health, Netflix, Notion, Pinterest, Play Games, Pocket, Privary, Raindrop.io, SAI, SIM Toolkit, Safety, Settings, Shizuku, Shopee, Sinaga Jateng, Sound Recorder, System UI Tuner, Tarnhelm, Telegram, Termux, Theme, TikTok, Tips, Tokopedia, Traveloka, Vivaldi, WPS Office, WhatsApp, Wispr Flow, X, XAPK, XArena, XClub, YouTube, YouTube RVX, ZArchiver Pro, eBay, myIM3, spacedesk)."
            setTextColor(sub)
            textSize = 14f
        })

        root.addView(TextView(this).apply {
            text = "Cara menerapkan"
            setTextColor(bodyText)
            textSize = 17f
            setTypeface(typeface, Typeface.BOLD)
            setPadding(0, dp(22), 0, dp(6))
        })
        root.addView(TextView(this).apply {
            text = "1. Buka LauncherGT → Pengaturan Launcher → Tampilan App Drawer.\n" +
                "2. Ketuk “Paket ikon” dan pilih “GTcon”.\n\n" +
                "Atau ketuk tombol di bawah — LauncherGT akan langsung menerapkan paket ini.\n\n" +
                "Launcher lain yang mendukung paket ikon standar (appfilter) juga bisa memakai paket ini."
            setTextColor(bodyText)
            textSize = 14f
            setLineSpacing(4f, 1f)
        })

        root.addView(Button(this).apply {
            text = "Apply"
            setTextColor(Color.WHITE)
            textSize = 15f
            setTypeface(typeface, Typeface.BOLD)
            setBackgroundColor(accent)
            setPadding(dp(24), dp(6), dp(24), dp(6))
            setOnClickListener { applyToLauncher() }
        }, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT,
        ).apply { topMargin = dp(22); gravity = android.view.Gravity.START })

        root.addView(TextView(this).apply {
            text = "Ikon yang belum dipetakan tetap memakai ikon bawaan aplikasi."
            setTextColor(sub)
            textSize = 12f
            setPadding(0, dp(16), 0, 0)
        })

        root.addView(TextView(this).apply {
            text = "Pratinjau ikon (seperti tombol Super App)"
            setTextColor(bodyText)
            textSize = 17f
            setTypeface(typeface, Typeface.BOLD)
            setPadding(0, dp(26), 0, dp(10))
        })

        // Kisi 5 kolom x 10 baris — IDENTIK halaman App Drawer:
        // nol padding horizontal (flush tepi), sel + spacer bobot, tile Super App.
        val cols = 5
        val rowsPerPage = 10
        val cells = IconsCatalog.ALL.take(cols * rowsPerPage)
        // wrapper full-bleed (flush tepi meski root ber-padding)
        val grid = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        var row: LinearLayout? = null
        cells.forEachIndexed { index, entry ->
            if (index % cols == 0) {
                row = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = android.view.Gravity.CENTER_VERTICAL
                    setPadding(0, dp(4), 0, dp(4))
                }
                grid.addView(row, LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                ))
            }
            val i = index % cols
            if (i > 0) {
                row!!.addView(View(this).apply {
                    layoutParams = LinearLayout.LayoutParams(0, 1, 1f)
                })
            }
            val cell = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = android.view.Gravity.CENTER
            }
            cell.addView(SoftTileView(this, iconRes = entry.res).apply {
                glyphScale = 0.75f
                contentDescription = entry.label
            })
            row!!.addView(cell)
        }
        root.addView(grid, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT,
        ).apply {
            // kompensasi padding root 28dp → grid flush tepi (ala App Drawer)
            marginStart = -dp(28)
            marginEnd = -dp(28)
        })

        val scroll = ScrollView(this).apply { addView(root) }
        setContentView(scroll)
    }

    private fun applyToLauncher() {
        val intent = Intent(actionApplyPack).apply {
            component = ComponentName(launcherPkg, launcherActivity)
            putExtra("pack", packageName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(this, "LauncherGT tidak ditemukan. Terapkan dari pengaturan launcher Anda.", Toast.LENGTH_LONG).show()
        }
    }
}
