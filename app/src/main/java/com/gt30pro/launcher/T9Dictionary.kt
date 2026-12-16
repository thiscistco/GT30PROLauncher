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

    /**
     * Kandidat gestur-kata (swipe di mode QWERTY): kata yang diawali & diakhiri
     * huruf path; dipilih bila huruf path muncul SEBAGAI SUBSEQUENCE kata
     * (jalur memutari tuts yang dilewati) atau kata (setelah kompresi) sebagai
     * subsequence path (jari terpeleset). Skor = fraksi huruf cocok; seri →
     * frekuensi kamus. Path harus sudah dikompres (tanpa huruf ganda berurutan).
     */
    fun gestureCandidates(path: String, limit: Int = 6): List<String> {
        if (path.length < 2) return emptyList()
        val p = path.lowercase()
        val first = p.first()
        val last = p.last()
        fun isSubseq(needle: String, haystack: String): Int {
            // jumlah huruf needle yang berhasil dicocokkan berurutan di haystack (giery)
            var i = 0
            for (c in haystack) {
                if (i < needle.length && c == needle[i]) i++
            }
            return i
        }
        data class Scored(val word: String, val score: Int, val index: Int)
        val scored = ArrayList<Scored>()
        for ((index, pair) in wordsInOrder.withIndex()) {
            val w = pair.second
            if (w.length < 2) continue
            if (w.first() != first || w.last() != last) continue
            if (w.length > p.length + 6) continue // path terlalu jauh dari kata
            // (a) huruf path adalah subsequence kata (paling umum)
            val a = isSubseq(p, w)
            val ratioA = if (w.length == 0) 0f else a.toFloat() / maxOf(w.length, p.length)
            // (b) kata (dikompres) adalah subsequence path
            val wb = compressConsecutive(w)
            val b = isSubseq(wb, p)
            val ratioB = if (p.length == 0) 0f else b.toFloat() / maxOf(w.length, p.length)
            val best = maxOf(ratioA, ratioB)
            if (best >= 0.5f) {
                scored.add(Scored(w, (best * 1000).toInt(), index))
            }
        }
        return scored
            .sortedWith(compareByDescending<Scored> { it.score }.thenBy { it.index })
            .take(limit)
            .map { it.word }
    }

    /** Hapus huruf ganda berurutan (mengompres jalur/kata untuk pencocokan gestur). */
    fun compressConsecutive(s: String): String {
        val sb = StringBuilder(s.length)
        var prev = ' '
        for (c in s) {
            if (c != prev) sb.append(c)
            prev = c
        }
        return sb.toString()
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
