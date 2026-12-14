package com.gt30pro.launcher

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Resources
import android.graphics.drawable.Drawable
import android.util.Log
import org.xmlpull.v1.XmlPullParser

/** Paket ikon yang terpasang (mendeklarasikan meta-data appfilter standar). */
data class IconPackInfo(
    val pkg: String,
    val label: String,
    val apkPath: String,
    val lastUpdateTime: Long,
)

/**
 * Pembaca paket ikon standar (format appfilter, `com.fede.launcher.appfilter`).
 *
 * - Mendeteksi paket ikon lewat intent-filter `com.fede.launcher.appfilter`
 *   (aktivitas atau layanan) + meta-data `com.fede.launcher.appfilter`.
 * - Membaca appfilter.xml dari resources milik paket ikon
 *   (`createPackageContext`), jadi tidak bergantung pada reflection.
 * - Memetakan `ComponentInfo{pkg/activity}` → nama drawable, plus fallback
 *   per-paket (component pertama yang ditemukan untuk paket yang sama).
 * - Drawable (termasuk vektor) di-inflate lewat Resources paket ikon itu sendiri.
 */
object IconPack {

    private const val ACTION = "com.fede.launcher.appfilter"
    private const val META = "com.fede.launcher.appfilter"
    private const val TAG = "IconPack"

    @Volatile private var cacheKey: String? = null
    @Volatile private var cacheResources: Resources? = null
    @Volatile private var cacheTheme: Resources.Theme? = null
    @Volatile private var cacheComponent: Map<String, String> = emptyMap()
    @Volatile private var cachePackage: Map<String, String> = emptyMap()
    @Volatile private var cacheDrawables: MutableMap<String, Drawable?> = mutableMapOf()

    /** Daftar paket ikon terpasang (diurut alfabetis menurut label). */
    fun installedPacks(pm: PackageManager): List<IconPackInfo> {
        val map = LinkedHashMap<String, IconPackInfo>()
        val action = Intent(ACTION)
        val candidates = mutableListOf<android.content.pm.ResolveInfo>()
        try {
            @Suppress("DEPRECATION")
            candidates += pm.queryIntentActivities(action, PackageManager.GET_META_DATA)
            @Suppress("DEPRECATION")
            candidates += pm.queryIntentServices(action, PackageManager.GET_META_DATA)
        } catch (_: Exception) {
        }
        for (ri in candidates) {
            val pkg = ri.activityInfo?.packageName ?: ri.serviceInfo?.packageName ?: continue
            if (map.containsKey(pkg)) continue
            val info = packInfo(pm, pkg) ?: continue
            map[pkg] = info
        }
        return map.values.sortedBy { it.label.lowercase(java.util.Locale.getDefault()) }
    }

    fun packInfo(pm: PackageManager, pkg: String): IconPackInfo? {
        return try {
            val ai = pm.getApplicationInfo(pkg, PackageManager.GET_META_DATA)
            if (ai.metaData?.getInt(META) == null) return null
            val label = pm.getApplicationLabel(ai)?.toString()?.trim().orEmpty().ifEmpty { pkg }
            val apk = ai.sourceDir ?: return null
            IconPackInfo(pkg, label, apk, pm.getPackageInfo(pkg, 0).lastUpdateTime)
        } catch (_: Exception) {
            null
        }
    }

    private fun loadMaps(context: Context, info: IconPackInfo) {
        val key = "${info.pkg}@${info.lastUpdateTime}"
        if (cacheKey == key) return
        synchronized(this) {
            if (cacheKey == key) return
            try {
                val packContext = context.createPackageContext(info.pkg, Context.CONTEXT_IGNORE_SECURITY)
                val res = packContext.resources
                // JANGAN pakai packContext.applicationInfo.metaData: ApplicationInfo dari
                // createPackageContext dimuat TANPA PackageManager.GET_META_DATA (hanya
                // GET_SHARED_LIBRARY_FILES | MATCH_DEBUG_TRIAGED_MISSING), sehingga
                // metaData selalu null → NPE → appfilter tidak pernah terbaca → Apply
                // tidak berdampak (semua ikon tetap bawaan aplikasi). Meta-data harus
                // diambil lewat packageManager dengan flag GET_META_DATA.
                val meta = try {
                    context.packageManager
                        .getApplicationInfo(info.pkg, PackageManager.GET_META_DATA)
                        .metaData
                } catch (_: Exception) {
                    null
                }
                val resId = meta?.getInt(META)
                    ?: throw IllegalStateException("meta-data $META tidak ada di paket ${info.pkg}")
                val parser: XmlPullParser = res.getXml(resId)
                val component = HashMap<String, String>()
                val pkgOnly = HashMap<String, String>()
                var event = parser.eventType
                while (event != XmlPullParser.END_DOCUMENT) {
                    if (event == XmlPullParser.START_TAG && parser.name == "item") {
                        var comp: String? = null
                        var drawable: String? = null
                        for (i in 0 until parser.attributeCount) {
                            when (parser.getAttributeName(i)) {
                                "component" -> comp = parser.getAttributeValue(i)
                                "drawable" -> drawable = parser.getAttributeValue(i)
                            }
                        }
                        if (!comp.isNullOrBlank() && !drawable.isNullOrBlank()) {
                            component[comp] = drawable
                            val m = Regex("^ComponentInfo\\{([^/}]+)/").find(comp)
                            if (m != null) pkgOnly.putIfAbsent(m.groupValues[1], drawable)
                        }
                    }
                    event = parser.next()
                }
                cacheKey = key
                cacheResources = res
                cacheTheme = packContext.theme
                cacheComponent = component
                cachePackage = pkgOnly
                cacheDrawables = mutableMapOf()
                Log.i(TAG, "Paket ikon ${info.pkg}: ${component.size} pemetaan")
            } catch (t: Throwable) {
                Log.w(TAG, "Gagal membaca appfilter dari ${info.pkg}", t)
                cacheKey = key
                cacheResources = null
                cacheTheme = null
                cacheComponent = emptyMap()
                cachePackage = emptyMap()
                cacheDrawables = mutableMapOf()
            }
        }
    }

    /** Terapkan cache ikon dari paket ikon (dipanggil ulang bila paket berganti). */
    fun invalidateCache() {
        synchronized(this) {
            cacheKey = null
            cacheResources = null
            cacheTheme = null
            cacheComponent = emptyMap()
            cachePackage = emptyMap()
            cacheDrawables = mutableMapOf()
        }
    }

    /** Ikon dari paket ikon untuk komponen tertentu, atau null bila tidak ada. */
    fun iconFor(context: Context, pm: PackageManager, packPkg: String, pkg: String, activity: String): Drawable? {
        val info = packInfo(pm, packPkg) ?: return null
        loadMaps(context, info)
        val componentKey = "ComponentInfo{$pkg/$activity}"
        val drawableName = cacheComponent[componentKey] ?: cachePackage[pkg] ?: return null
        val cache = cacheDrawables
        cache[drawableName]?.let { return it }
        if (cache.containsKey(drawableName)) return null
        val res = cacheResources ?: return null
        return try {
            val id = res.getIdentifier(drawableName, "drawable", packPkg)
            if (id == 0) {
                cache[drawableName] = null
                return null
            }
            val d = res.getDrawable(id, cacheTheme)
            cache[drawableName] = d
            d
        } catch (t: Throwable) {
            Log.w(TAG, "Gagal memuat drawable $drawableName dari $packPkg", t)
            cache[drawableName] = null
            null
        }
    }

    /** Label paket ikon (atau null bila tidak terpasang). */
    fun labelOf(pm: PackageManager, packPkg: String): String? = packInfo(pm, packPkg)?.label
}
