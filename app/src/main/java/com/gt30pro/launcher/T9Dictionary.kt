package com.gt30pro.launcher

import android.content.Context

/**
 * Kamus T9 Bahasa Indonesia — dipakai untuk prediksi ketik 10-key dan slide-tap.
 *
 * Sumber data: wordfreq (id) © Robyn Speer & kontributor — lisensi CC BY-SA 4.0.
 * Format aset `assets/t9_id.txt`: satu kata per baris, terurut dari frekuensi tertinggi.
 * Signature T9: a..c=2, d..f=3, g..i=4, j..l=5, m..o=6, p..s=7, t..u=8, w..z=9.
 */
object T9Dictionary {
    private const val ASSET = "t9_id.txt"
    private const val USER_DICT = "user_dict.txt"

    private val LETTER_DIGIT: Map<Char, Char> = buildMap {
        "abc".forEach { put(it, '2') }; "def".forEach { put(it, '3') }; "ghi".forEach { put(it, '4') }
        "jkl".forEach { put(it, '5') }; "mno".forEach { put(it, '6') }; "pqrs".forEach { put(it, '7') }
        "tuv".forEach { put(it, '8') }; "wxyz".forEach { put(it, '9') }
    }

    @Volatile
    private var loaded = false

    /** Pesan bila kamus gagal dimuat (null bila berhasil) — ditampilkan di status keyboard. */
    @Volatile
    var loadError: String? = null
        private set

    /** Jumlah kata/signature yang berhasil dimuat (diagnostik). */
    val loadedWords: Int get() = wordsInOrder.size
    private val sigToWords = HashMap<String, List<String>>()
    private val userWordSet = HashSet<String>()

    /** (sig, kata) dalam urutan frekuensi kamus (urutan baris file). */
    private val wordsInOrder = ArrayList<Pair<String, String>>()

    /** Urutan frekuensi kamus (0 = paling sering) — dipakai tiebreak koreksi typo. */
    private val freqRank = HashMap<String, Int>()

    /** Index prefix & panjang (dibangun sekali pada load) — menghilangkan scan seluruh kamus
     *  untuk setiap ketukan tombol. Semua bucket mempertahankan urutan frekuensi kamus. */
    private val byWordFirst = HashMap<Char, List<Pair<String, String>>>()
    private val byWordFirst2 = HashMap<String, List<Pair<String, String>>>()
    private val byWordLen = HashMap<Int, List<Pair<String, String>>>()
    private val bySigFirst = HashMap<Char, List<Pair<String, String>>>()
    private val bySigFirst2 = HashMap<String, List<Pair<String, String>>>()
    private val bySigLen = HashMap<Int, List<Pair<String, String>>>()

    /** Signature digit untuk sebuah kata (hanya huruf a-z yang bermakna). */
    fun signatureOf(word: String): String =
        word.lowercase().map { LETTER_DIGIT[it] ?: it }.joinToString("")

    /** Tambah kata pengguna ke struktur indeks (idempoten lewat [userWordSet]). */
    private fun addUserWord(w: String) {
        if (w.length < 2) return
        if (!w.all { it in 'a'..'z' || it == '\'' || it == '-' }) return
        if (!userWordSet.add(w)) return
        val sig = signatureOf(w)
        val entry = sig to w
        wordsInOrder.add(entry)
        sigToWords[sig] = (sigToWords[sig] ?: emptyList()) + w
        // kata baru harus ikut terindeks (dipakai oleh prediksi & fuzzy typo)
        freqRank[w] = wordsInOrder.size - 1
        byWordFirst[w[0]] = (byWordFirst[w[0]] ?: emptyList()) + entry
        if (w.length >= 2) byWordFirst2[w.substring(0, 2)] = (byWordFirst2[w.substring(0, 2)] ?: emptyList()) + entry
        byWordLen[w.length] = (byWordLen[w.length] ?: emptyList()) + entry
        bySigFirst[sig[0]] = (bySigFirst[sig[0]] ?: emptyList()) + entry
        if (sig.length >= 2) bySigFirst2[sig.substring(0, 2)] = (bySigFirst2[sig.substring(0, 2)] ?: emptyList()) + entry
        bySigLen[sig.length] = (bySigLen[sig.length] ?: emptyList()) + entry
    }

    /**
     * Kamus belajar: kata yang diinput pengguna ditambahkan ke kamus (tersimpan
     * di filesDir/user_dict.txt) sehingga dipakai lagi oleh prediksi & strip.
     */
    fun learnWord(context: Context, raw: String) {
        if (!loaded) return
        val w = raw.trim().lowercase()
        if (w.length < 2) return
        if (!w.all { it in 'a'..'z' || it == '\'' || it == '-' }) return
        if (userWordSet.contains(w)) return
        addUserWord(w)
        try {
            java.io.File(context.filesDir, USER_DICT).appendText(w + "\n")
        } catch (e: Exception) {
            android.util.Log.w("T9Dictionary", "kamus pengguna tidak bisa ditulis", e)
        }
    }

    /** Muat kamus sekali; aman dipanggil dari main thread (±240 KB, <50 ms). */
    fun ensureLoaded(context: Context) {
        if (loaded) return
        synchronized(this) {
            if (loaded) return
            try {
                val acc = HashMap<String, MutableList<String>>()
                context.assets.open(ASSET).bufferedReader().useLines { lines ->
                    for (raw in lines) {
                        val w = raw.trim().lowercase()
                        if (w.isEmpty()) continue
                        val sig = signatureOf(w)
                        acc.getOrPut(sig) { ArrayList() }.add(w)
                        wordsInOrder.add(sig to w)
                    }
                }
                sigToWords.clear()
                for ((sig, words) in acc) sigToWords[sig] = words.toList()
                // bangun index sekali di sini (urutan frekuensi dipertahankan di setiap bucket)
                freqRank.clear()
                wordsInOrder.forEachIndexed { i, (_, w) -> if (!freqRank.containsKey(w)) freqRank[w] = i }
                byWordFirst.clear(); byWordFirst2.clear(); byWordLen.clear()
                bySigFirst.clear(); bySigFirst2.clear(); bySigLen.clear()
                run {
                    val w1 = HashMap<Char, MutableList<Pair<String, String>>>()
                    val w2 = HashMap<String, MutableList<Pair<String, String>>>()
                    val wl = HashMap<Int, MutableList<Pair<String, String>>>()
                    val s1 = HashMap<Char, MutableList<Pair<String, String>>>()
                    val s2 = HashMap<String, MutableList<Pair<String, String>>>()
                    val sl = HashMap<Int, MutableList<Pair<String, String>>>()
                    for (entry in wordsInOrder) {
                        val (sig, w) = entry
                        if (w.isNotEmpty()) {
                            w1.getOrPut(w[0]) { ArrayList() }.add(entry)
                            if (w.length >= 2) w2.getOrPut(w.substring(0, 2)) { ArrayList() }.add(entry)
                            wl.getOrPut(w.length) { ArrayList() }.add(entry)
                        }
                        if (sig.isNotEmpty()) {
                            s1.getOrPut(sig[0]) { ArrayList() }.add(entry)
                            if (sig.length >= 2) s2.getOrPut(sig.substring(0, 2)) { ArrayList() }.add(entry)
                            sl.getOrPut(sig.length) { ArrayList() }.add(entry)
                        }
                    }
                    for ((k, v) in w1) byWordFirst[k] = v
                    for ((k, v) in w2) byWordFirst2[k] = v
                    for ((k, v) in wl) byWordLen[k] = v
                    for ((k, v) in s1) bySigFirst[k] = v
                    for ((k, v) in s2) bySigFirst2[k] = v
                    for ((k, v) in sl) bySigLen[k] = v
                }
                // kamus pengguna (kata yang pernah diketik) ikut dimuat
                try {
                    val f = java.io.File(context.filesDir, USER_DICT)
                    if (f.exists()) {
                        for (line in f.readLines()) addUserWord(line.trim().lowercase())
                    }
                } catch (e: Exception) {
                    android.util.Log.w("T9Dictionary", "kamus pengguna gagal dimuat", e)
                }
            } catch (e: Exception) {
                loadError = e.message ?: e.toString()
                android.util.Log.w("T9Dictionary", "kamus T9 gagal dimuat — saran akan kosong", e)
                sigToWords.clear()
                wordsInOrder.clear()
            }
            loaded = true
            if (loadError == null) {
                android.util.Log.i("T9Dictionary", "kamus T9 dimuat: ${wordsInOrder.size} kata, ${sigToWords.size} signature")
            }
        }
    }

    val isLoaded: Boolean get() = loaded

    /** Maks [limit] kata untuk signature, terurut dari paling sering. */
    fun suggestions(digits: String, limit: Int = 3): List<String> =
        if (digits.isEmpty()) emptyList() else sigToWords[digits]?.take(limit) ?: emptyList()

    /**
     * Kandidat awalan huruf (mode QWERTY): kata yang DIAWALI [prefix]
     * (mis. "mak" → makan/makanan/maaf), urutan frekuensi kamus; pemanggil
     * memadukan dengan frekuensi belajar (learnedFreq) lewat rankCandidates.
     * [scanCap] membatasi banyaknya kata yang dipindai untuk prefix pendek.
     */
    fun prefixWords(prefix: String, limit: Int = 3, scanCap: Int = 400): List<String> {
        if (prefix.isEmpty()) return emptyList()
        val p = prefix.lowercase()
        val out = ArrayList<String>(minOf(limit, 64))
        val src: List<Pair<String, String>>? =
            if (p.length >= 2) byWordFirst2[p.substring(0, 2)] else byWordFirst[p[0]]
        if (src == null) return emptyList()
        for ((_, w) in src) {
            if (w.startsWith(p)) {
                out.add(w)
                if (out.size >= scanCap) break
            }
        }
        return out.take(limit)
    }

    /** true bila [word] (huruf kecil) ada di kamus (termasuk kamus pengguna). */
    fun containsWord(word: String): Boolean {
        if (word.isEmpty()) return false
        return sigToWords[signatureOf(word)]?.contains(word) == true
    }

    /** Jarak edit (Levenshtein) dengan batas [maxDist]; nilai besar bila melebihi batas. */
    private fun editDistanceAtMost(a: String, b: String, maxDist: Int): Int {
        val big = 1_000_000
        val la = a.length
        val lb = b.length
        if (kotlin.math.abs(la - lb) > maxDist) return big
        var prev = IntArray(lb + 1) { it }
        for (i in 1..la) {
            val cur = IntArray(lb + 1) { big }
            cur[0] = i
            var rowMin = cur[0]
            val lo = maxOf(1, i - maxDist)
            val hi = minOf(lb, i + maxDist)
            for (j in lo..hi) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                val v = minOf(cur[j - 1] + 1, prev[j] + 1, prev[j - 1] + cost)
                cur[j] = v
                if (v < rowMin) rowMin = v
            }
            if (rowMin > maxDist) return big
            prev = cur
        }
        return if (prev[lb] <= maxDist) prev[lb] else big
    }

    /** Kandidat koreksi ketikan literal (QWERTY): kata kamus dengan edit distance ≤ [maxDist]
     *  terhadap [target] (salah ketik/typo). Diurut jarak edit, lalu frekuensi kamus. */
    fun fuzzyWords(target: String, limit: Int = 6, maxDist: Int = 2): List<String> {
        val t = target.lowercase()
        if (t.length < 3) return emptyList()
        val minLen = maxOf(2, t.length - maxDist)
        val maxLen = t.length + maxDist
        data class Hit(val word: String, val dist: Int, val index: Int)
        val hits = ArrayList<Hit>()
        // hanya bucket panjang yang relevan — bukan seluruh kamus
        for (len in minLen..maxLen) {
            val bucket = byWordLen[len] ?: continue
            for ((_, w) in bucket) {
                val d = editDistanceAtMost(t, w, maxDist)
                if (d <= maxDist) hits.add(Hit(w, d, freqRank[w] ?: Int.MAX_VALUE))
            }
        }
        return hits
            .sortedWith(compareBy({ it.dist }, { it.index }))
            .map { it.word }
            .distinct()
            .take(limit)
    }

    /** Kandidat koreksi T9: kata kamus yang signature-nya berjarak edit ≤ [maxDist]
     *  dari [digits] (salah tekan / kurang / lebih tombol). Diurut jarak, lalu frekuensi kamus. */
    fun fuzzySignature(digits: String, limit: Int = 6, maxDist: Int = 1): List<String> {
        if (digits.length < 2) return emptyList()
        data class Hit(val word: String, val dist: Int, val index: Int)
        val hits = ArrayList<Hit>()
        val minLen = maxOf(1, digits.length - maxDist)
        val maxLen = digits.length + maxDist
        for (len in minLen..maxLen) {
            val bucket = bySigLen[len] ?: continue
            for ((sig, w) in bucket) {
                val d = editDistanceAtMost(digits, sig, maxDist)
                if (d <= maxDist) hits.add(Hit(w, d, freqRank[w] ?: Int.MAX_VALUE))
            }
        }
        return hits
            .sortedWith(compareBy({ it.dist }, { it.index }))
            .map { it.word }
            .distinct()
            .take(limit)
    }

    /**
     * Prediksi pelengkapi: kata paling sering yang signature-nya DIAWALI [digits]
     * (mis. "22" → baru/baju/banyak untuk "ba"). [limit] dipadukan di pemanggil
     * dengan frekuensi belajar; urutan file selalu frekuensi kamus.
     */
    fun prefixSuggestions(digits: String, limit: Int = 3): List<String> {
        if (digits.isEmpty()) return emptyList()
        val cap = maxOf(limit * 6, 48) // calon cukup untuk boost frekuensi belajar
        val acc = ArrayList<String>(minOf(cap, 64))
        val src: List<Pair<String, String>>? =
            if (digits.length >= 2) bySigFirst2[digits.substring(0, 2)] else bySigFirst[digits[0]]
        if (src != null) {
            for ((sig, w) in src) {
                if (sig.startsWith(digits)) {
                    acc.add(w)
                    if (acc.size >= cap) break
                }
            }
        }
        return acc
    }
}
