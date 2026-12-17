package com.gt30pro.launcher

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Build
import android.util.Log
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sqrt

/**
 * Voice Match sederhana: verifikasi suara PEMBICARA di perangkat (murni offline).
 *
 * Cara kerja (jujur: ini penyaring, bukan keamanan setingkat Voice Match Google):
 *   1. Enrollment di Pengaturan — 6 rekaman kalimat latihan; disimpan sebagai
 *      vektor fitur MFCC (13 MFCC → rata-rata + std-dev = 26 dimensi) per sampel.
 *   2. Setiap perintah suara yang dikenali, potongan audio ikut direkam paralel
 *      (AudioRecord); MFCC-nya dibandingkan dengan sampel enrollment (cosine
 *      similarity TINGGI = suara mirip). Di bawah ambang → perintah diabaikan sunyi.
 *   3. Ambang kalibrasi dari enrollment: rata-rata kesamaan antar-sampel tersimpan
 *      minus margin (lihat [CALIBRATION_MARGIN]); dibatasi [THRESHOLD_MIN]..[THRESHOLD_MAX].
 *
 * Sinkronisasi mic: SpeechRecognizer menangkap audio di proses layanan pengenalan
 * milik sistem; [PcmCapture] menangkap paralel di proses kita (AudioSource.MIC).
 * Di sebagian perangkat yang menolak dua pembaca mic sekaligus, capture gagal —
 * panggiler memakai [verify] yang mengembalikan true (verifikasi dilewati) dan
 * menampilkan pemberitahuan sekali.
 */
object VoiceMatch {

    private const val TAG = "VoiceMatch"

    private const val SAMPLE_RATE = 16_000
    private const val FRAME_LEN = 400          // 25 ms @16 kHz
    private const val HOP = 160                // 10 ms
    private const val FFT_SIZE = 512
    private const val N_MELS = 26
    const val N_MFCC = 13
    const val FEATURE_DIM = N_MFCC * 2         // mean + stddev
    private const val N_SAMPLES = 6
    private const val MIN_UTTERANCE_MS = 550
    private const val MIN_RMS = 0.0045f        // gerbang hening (digital full-scale)

    private const val PREFS = "voice_match"
    private const val KEY_SAMPLES = "samples"
    private const val KEY_THRESHOLD = "threshold"
    private const val KEY_ENROLLED_AT = "enrolled_at"
    private const val TEMPLATE_FILE = "voice_match.bin"

    private const val THRESHOLD_MIN = 0.45f
    private const val THRESHOLD_MAX = 0.85f
    private const val CALIBRATION_MARGIN = 0.20f

    // ===== Penyimpanan template =====

    private fun prefs(ctx: Context) = ctx.getSharedPreferences(PREFS, 0)

    fun isEnrolled(ctx: Context): Boolean = prefs(ctx).getString(KEY_SAMPLES, null)?.isNotBlank() == true

    fun enrolledCount(ctx: Context): Int = loadSamples(ctx).size

    fun enrolledAt(ctx: Context): Long = prefs(ctx).getLong(KEY_ENROLLED_AT, 0L)

    fun threshold(ctx: Context): Float = prefs(ctx).getFloat(KEY_THRESHOLD, 0.62f).coerceIn(THRESHOLD_MIN, THRESHOLD_MAX)

    fun clear(ctx: Context) {
        prefs(ctx).edit().remove(KEY_SAMPLES).remove(KEY_THRESHOLD).remove(KEY_ENROLLED_AT).apply()
        try {
            File(ctx.filesDir, TEMPLATE_FILE).delete()
        } catch (_: Exception) {
        }
    }

    /** Tambah satu sampel (dari enrollment). [pcm] = float mono 16 kHz. */
    fun addSample(ctx: Context, pcm: FloatArray): Boolean {
        val feats = extractFeatures(trimSilence(pcm)) ?: return false
        val samples = loadSamples(ctx).toMutableList()
        samples += feats
        val trimmed = if (samples.size > N_SAMPLES) samples.drop(samples.size - N_SAMPLES) else samples
        saveSamples(ctx, trimmed)
        calibrate(ctx, trimmed)
        return true
    }

    /** Verifikasi utterance; true bila tidak bisa dinilai (dilewati) atau suara cocok. */
    fun verify(ctx: Context, pcm: FloatArray?): Boolean {
        if (pcm == null || pcm.size < (MIN_UTTERANCE_MS * SAMPLE_RATE / 1000)) return true
        val rms = rmsOf(pcm)
        if (rms < MIN_RMS) return true  // hening — biarkan pengenalan yang menolak
        val feats = extractFeatures(trimSilence(pcm)) ?: return true
        val samples = loadSamples(ctx)
        if (samples.isEmpty()) return true
        var best = -1f
        for (s in samples) {
            val c = cosine(feats, s)
            if (c > best) best = c
        }
        val gate = threshold(ctx)
        Log.d(TAG, "verify: bestSimilarity=$best gate=$gate")
        return best >= gate
    }

    /** Kesamaan terhadap sampel enrollment saat ini (untuk UI/diagnostik). */
    fun similarityOf(ctx: Context, pcm: FloatArray): Float? {
        val feats = extractFeatures(trimSilence(pcm)) ?: return null
        var best = -1f
        for (s in loadSamples(ctx)) best = max(best, cosine(feats, s))
        return best
    }

    // ===== Kalibrasi & persist =====

    private fun calibrate(ctx: Context, samples: List<FloatArray>) {
        if (samples.size < 2) {
            prefs(ctx).edit().putFloat(KEY_THRESHOLD, 0.62f).apply()
            return
        }
        var sum = 0f
        var n = 0
        for (i in samples.indices) {
            for (j in i + 1 until samples.size) {
                sum += cosine(samples[i], samples[j])
                n++
            }
        }
        val mean = if (n > 0) sum / n else 0.62f
        val gate = (mean - CALIBRATION_MARGIN).coerceIn(THRESHOLD_MIN, THRESHOLD_MAX)
        val count = samples.size
        prefs(ctx).edit()
            .putFloat(KEY_THRESHOLD, gate)
            .putLong(KEY_ENROLLED_AT, System.currentTimeMillis())
            .apply()
        Log.d(TAG, "calibrated: pairs=$n meanSimilarity=$mean gate=$gate samples=$count")
    }

    private fun loadSamples(ctx: Context): List<FloatArray> {
        val raw = prefs(ctx).getString(KEY_SAMPLES, "").orEmpty()
        if (raw.isBlank()) return emptyList()
        return try {
            raw.split("|").filter { it.isNotBlank() }.map { entry ->
                entry.split(",").map { it.toFloat() }.toFloatArray()
            }.filter { it.size == FEATURE_DIM }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun saveSamples(ctx: Context, samples: List<FloatArray>) {
        val packed = samples.joinToString("|") { v -> v.joinToString(",") }
        prefs(ctx).edit().putString(KEY_SAMPLES, packed).apply()
        // salinan biner (berjaga-jaga bila prefs rusak sebagian)
        try {
            DataOutputStream(FileOutputStream(File(ctx.filesDir, TEMPLATE_FILE))).use { out ->
                out.writeInt(samples.size)
                for (v in samples) {
                    out.writeInt(v.size)
                    for (f in v) out.writeFloat(f)
                }
            }
        } catch (_: Exception) {
        }
    }

    private fun readBinaryTemplate(ctx: Context): List<FloatArray> {
        return try {
            DataInputStream(FileInputStream(File(ctx.filesDir, TEMPLATE_FILE))).use { inp ->
                val count = inp.readInt()
                List(count) {
                    val dim = inp.readInt()
                    FloatArray(dim) { inp.readFloat() }
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    // ===== Ekstraksi fitur (MFCC) =====

    fun rmsOf(pcm: FloatArray): Float {
        if (pcm.isEmpty()) return 0f
        var sum = 0.0
        for (v in pcm) sum += v.toDouble() * v
        return sqrt(sum / pcm.size).toFloat()
    }

    /** Buang kepala/ekor hening (gerbang energi relatif + absolut). */
    fun trimSilence(pcm: FloatArray): FloatArray {
        if (pcm.isEmpty()) return pcm
        var maxE = 0f
        val frameE = FloatArray(pcm.size / HOP + 1)
        var idx = 0
        var i = 0
        while (i < pcm.size) {
            var e = 0f
            val end = minOf(i + FRAME_LEN, pcm.size)
            for (j in i until end) e += pcm[j] * pcm[j]
            frameE[idx] = e / (end - i)
            if (frameE[idx] > maxE) maxE = frameE[idx]
            idx++; i += HOP
        }
        if (maxE <= 0f) return pcm
        val gate = maxE * 0.12f
        var first = 0
        var last = idx - 1
        while (first < idx && frameE[first] < gate) first++
        while (last > first && frameE[last] < gate) last--
        val from = first * HOP
        val to = minOf(pcm.size, (last * HOP) + FRAME_LEN)
        return if (to > from + SAMPLE_RATE / 4) pcm.copyOfRange(from, to) else pcm
    }

    /** Vektor fitur 26-dim (rata-rata & std-dev 13 MFCC), atau null bila terlalu pendek. */
    fun extractFeatures(pcm: FloatArray): FloatArray? {
        if (pcm.size < SAMPLE_RATE / 4) return null
        val frameCount = (pcm.size - FRAME_LEN) / HOP + 1
        if (frameCount <= 0) return null
        val mfccs = Array(frameCount) { idx ->
            val off = idx * HOP
            val frame = FloatArray(FRAME_LEN) { HAMMING[it] * pcm[off + it] }
            mfcc13(frame)
        }
        val mean = FloatArray(N_MFCC)
        for (f in mfccs) for (k in 0 until N_MFCC) mean[k] += f[k]
        for (k in 0 until N_MFCC) mean[k] /= frameCount
        val std = FloatArray(N_MFCC)
        for (f in mfccs) for (k in 0 until N_MFCC) {
            val d = f[k] - mean[k]
            std[k] += d * d
        }
        for (k in 0 until N_MFCC) std[k] = sqrt(std[k] / frameCount)
        return FloatArray(FEATURE_DIM) { if (it < N_MFCC) mean[it] else std[it - N_MFCC] }
    }

    private val HAMMING = FloatArray(FRAME_LEN) { i -> (0.54f - 0.46f * cos(2.0 * PI * i / (FRAME_LEN - 1))).toFloat() }

    private fun mfcc13(frame: FloatArray): FloatArray {
        val re = FloatArray(FFT_SIZE)
        val im = FloatArray(FFT_SIZE)
        System.arraycopy(frame, 0, re, 0, FRAME_LEN)
        fft(re, im)
        // power spectrum
        val power = FloatArray(FFT_SIZE / 2)
        for (k in power.indices) power[k] = re[k] * re[k] + im[k] * im[k]
        // filterbank mel
        val melE = FloatArray(N_MELS)
        val filters = melFilters()
        for (m in 0 until N_MELS) {
            var acc = 0f
            val f = filters[m]
            for (k in power.indices) acc += f[k] * power[k]
            melE[m] = log10(max(acc, 1e-10f))
        }
        // DCT-II → 13 MFCC
        val out = FloatArray(N_MFCC)
        for (i in 0 until N_MFCC) {
            var acc = 0f
            for (j in 0 until N_MELS) {
                acc += melE[j] * cos(PI * i * (2 * j + 1) / (2.0 * N_MELS)).toFloat()
            }
            out[i] = acc
        }
        return out
    }

    private var cachedMelFilters: Array<FloatArray>? = null

    private fun melFilters(): Array<FloatArray> {
        cachedMelFilters?.let { return it }
        val melMin = hzToMel(300f)
        val melMax = hzToMel(3400f)
        val points = FloatArray(N_MELS + 2) { i ->
            melToHz(melMin + (melMax - melMin) * i / (N_MELS + 1))
        }
        val bins = IntArray(points.size) { i ->
            (points[i] * FFT_SIZE / SAMPLE_RATE).toInt().coerceIn(0, FFT_SIZE / 2 - 1)
        }
        val filters = Array(N_MELS) { m ->
            val f = FloatArray(FFT_SIZE / 2)
            val left = bins[m]
            val center = bins[m + 1]
            val right = bins[m + 2]
            for (k in left until center) {
                if (center > left) f[k] = (k - left).toFloat() / (center - left)
            }
            for (k in center until right) {
                if (right > center) f[k] = (right - k).toFloat() / (right - center)
            }
            f
        }
        cachedMelFilters = filters
        return filters
    }

    private fun hzToMel(f: Float) = 2595f * log10(1f + f / 700f)

    private fun melToHz(m: Float) = 700f * (10f.pow(m / 2595f) - 1f)

    private fun cosine(a: FloatArray, b: FloatArray): Float {
        var dot = 0f
        var na = 0f
        var nb = 0f
        for (i in a.indices) {
            dot += a[i] * b[i]
            na += a[i] * a[i]
            nb += b[i] * b[i]
        }
        val denom = sqrt(na) * sqrt(nb)
        return if (denom > 1e-9f) dot / denom else -1f
    }

    /** Radix-2 FFT in-place (re/im berukuran pangkat 2). */
    private fun fft(re: FloatArray, im: FloatArray) {
        val n = re.size
        // bit-reversal
        var j = 0
        for (i in 1 until n) {
            var bit = n shr 1
            while (j and bit != 0) {
                j = j xor bit
                bit = bit shr 1
            }
            j = j xor bit
            if (i < j) {
                var t = re[i]; re[i] = re[j]; re[j] = t
                t = im[i]; im[i] = im[j]; im[j] = t
            }
        }
        var len = 2
        while (len <= n) {
            val ang = (2.0 * PI / len)
            val wRe = cos(ang).toFloat()
            val wIm = -kotlin.math.sin(ang).toFloat()
            var i = 0
            while (i < n) {
                var curRe = 1f
                var curIm = 0f
                for (k in 0 until len / 2) {
                    val evenRe = re[i + k]
                    val evenIm = im[i + k]
                    val oddRe = re[i + k + len / 2] * curRe - im[i + k + len / 2] * curIm
                    val oddIm = re[i + k + len / 2] * curIm + im[i + k + len / 2] * curRe
                    re[i + k] = evenRe + oddRe
                    im[i + k] = evenIm + oddIm
                    re[i + k + len / 2] = evenRe - oddRe
                    im[i + k + len / 2] = evenIm - oddIm
                    val nextRe = curRe * wRe - curIm * wIm
                    curIm = curRe * wIm + curIm * wRe
                    curRe = nextRe
                }
                i += len
            }
            len = len shl 1
        }
    }

    /** Fitur dari PCM apa pun (untuk enrollment/diagnostik). */
    fun featuresOf(pcm: FloatArray): FloatArray? = extractFeatures(trimSilence(pcm))
}

/**
 * Perekam PCM paralel (float mono 16 kHz) selama sesi suara.
 * Bila perangkat menolak dua pembaca mic sekaligus (state gagal), [available]
 * false dan pemanggil melewati verifikasi.
 */
class PcmCapture {

    @Volatile
    var available: Boolean = false
        private set

    private var recorder: AudioRecord? = null
    private var worker: Thread? = null
    private val buffer = java.util.Collections.synchronizedList(ArrayList<Float>())

    fun start(): Boolean {
        return try {
            val minBuf = AudioRecord.getMinBufferSize(
                16_000,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
            )
            if (minBuf <= 0) return fail()
            val bufSize = maxOf(minBuf, 16_000 * 2 * 2)
            val rec = AudioRecord(
                MediaRecorder.AudioSource.MIC,
                16_000,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                bufSize,
            )
            if (rec.state != AudioRecord.STATE_INITIALIZED) {
                rec.release()
                return fail()
            }
            buffer.clear()
            recorder = rec
            rec.startRecording()
            val t = Thread {
                val shorts = ShortArray(2048)
                while (!Thread.currentThread().isInterrupted) {
                    val n = try {
                        rec.read(shorts, 0, shorts.size)
                    } catch (_: Exception) {
                        break
                    }
                    if (n > 0) {
                        for (i in 0 until n) buffer.add(shorts[i] / 32768f)
                    } else if (n < 0) {
                        break
                    }
                }
            }
            worker = t
            t.start()
            available = true
            true
        } catch (_: Exception) {
            fail()
        }
    }

    fun stop(): FloatArray {
        available = false
        try {
            worker?.interrupt()
            recorder?.let { rec ->
                try {
                    rec.stop()
                } catch (_: Exception) {
                }
                rec.release()
            }
        } catch (_: Exception) {
        }
        try {
            worker?.join(400)
        } catch (_: Exception) {
        }
        worker = null
        recorder = null
        synchronized(buffer) {
            val out = FloatArray(buffer.size)
            for (i in buffer.indices) out[i] = buffer[i]
            buffer.clear()
            return out
        }
    }

    private fun fail(): Boolean {
        available = false
        return false
    }
}
