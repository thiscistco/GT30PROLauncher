package com.gt30pro.iconpack

import android.app.Activity
import android.content.ComponentName
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import com.gt30pro.icons.IconsCatalog

/**
 * Halaman IkonGT: menjelaskan cara menerapkan + tombol pintasan
 * ke pengaturan LauncherGT (ikon paket ini), plus pratinjau kisi ikon
 * bergaya launcher Android (lingkaran + label).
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
            text = "1 ikon gaya JamGT — dibangun ulang bertahap satu per satu, mulai dari 1.1.1.1."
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
                "2. Ketuk “Paket ikon” dan pilih “IkonGT”.\n\n" +
                "Atau ketuk tombol di bawah — LauncherGT akan langsung menerapkan paket ini.\n\n" +
                "Launcher lain yang mendukung paket ikon standar (appfilter) juga bisa memakai paket ini."
            setTextColor(bodyText)
            textSize = 14f
            setLineSpacing(4f, 1f)
        })

        root.addView(Button(this).apply {
            text = "Terapkan ke LauncherGT"
            setTextColor(Color.WHITE)
            textSize = 15f
            setTypeface(typeface, Typeface.BOLD)
            setBackgroundColor(accent)
            setPadding(0, dp(6), 0, dp(6))
            setOnClickListener { applyToLauncher() }
        }, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT,
        ).apply { topMargin = dp(22) })

        root.addView(TextView(this).apply {
            text = "Ikon yang belum dipetakan tetap memakai ikon bawaan aplikasi."
            setTextColor(sub)
            textSize = 12f
            setPadding(0, dp(16), 0, 0)
        })

        root.addView(TextView(this).apply {
            text = "Pratinjau ikon (seperti di Android)"
            setTextColor(bodyText)
            textSize = 17f
            setTypeface(typeface, Typeface.BOLD)
            setPadding(0, dp(26), 0, dp(10))
        })

        // Kisi 4 kolom — ikon lingkaran penuh + label di bawah, seperti launcher Android.
        val iconSize = dp(56)
        var row: LinearLayout? = null
        IconsCatalog.ALL.forEachIndexed { index, entry ->
            if (index % 4 == 0) {
                row = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    setPadding(0, dp(6), 0, dp(6))
                }
                root.addView(row, LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                ))
            }
            val cell = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = android.view.Gravity.CENTER_HORIZONTAL
                setPadding(dp(2), 0, dp(2), 0)
            }
            cell.addView(ImageView(this).apply {
                setImageResource(entry.res)
                layoutParams = LinearLayout.LayoutParams(iconSize, iconSize)
            })
            cell.addView(TextView(this).apply {
                text = entry.label
                setTextColor(bodyText)
                textSize = 11f
                gravity = android.view.Gravity.CENTER
                maxLines = 1
                ellipsize = android.text.TextUtils.TruncateAt.END
                setPadding(0, dp(6), 0, 0)
            })
            row!!.addView(cell, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        }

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
