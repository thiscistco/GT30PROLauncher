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

    /** (sig, kata) dalam urutan frekuensi kamus (urutan baris file). */
    private val wordsInOrder = ArrayList<Pair<String, String>>()

    /** Signature digit untuk sebuah kata (hanya huruf a-z yang bermakna). */
    fun signatureOf(word: String): String =
        word.lowercase().map { LETTER_DIGIT[it] ?: it }.joinToString("")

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
