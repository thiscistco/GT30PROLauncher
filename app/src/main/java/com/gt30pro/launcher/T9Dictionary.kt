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

    /** Signature digit untuk sebuah kata (hanya huruf a-z yang bermakna). */
    fun signatureOf(word: String): String =
        word.lowercase().map { LETTER_DIGIT[it] ?: it }.joinToString("")

    /** Tambah kata pengguna ke struktur indeks (idempoten lewat [userWordSet]). */
    private fun addUserWord(w: String) {
        if (w.length < 2) return
        if (!w.all { it in 'a'..'z' || it == '\'' || it == '-' }) return
        if (!userWordSet.add(w)) return
        val sig = signatureOf(w)
        wordsInOrder.add(sig to w)
        sigToWords[sig] = (sigToWords[sig] ?: emptyList()) + w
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
                // wordsInOrder TIDAK dikosongkan: dipakai prefixSuggestions() untuk prediksi/strip/hantu.
                for ((sig, words) in acc) sigToWords[sig] = words.toList()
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
        for ((_, w) in wordsInOrder) {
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
        var i = 0
        for ((_, w) in wordsInOrder) {
            i += 1
            if (w.length < minLen || w.length > maxLen) continue
            val d = editDistanceAtMost(t, w, maxDist)
            if (d <= maxDist) hits.add(Hit(w, d, i))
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
        var i = 0
        for ((sig, w) in wordsInOrder) {
            i += 1
            if (kotlin.math.abs(sig.length - digits.length) > maxDist) continue
            val d = editDistanceAtMost(digits, sig, maxDist)
            if (d <= maxDist) hits.add(Hit(w, d, i))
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
        for ((sig, w) in wordsInOrder) {
            if (sig.startsWith(digits)) {
                acc.add(w)
                if (acc.size >= cap) break
            }
        }
        return acc
    }
}
