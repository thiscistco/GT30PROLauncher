# Chatbot lokal (percobaan)

APK Android **arm64-v8a** memuat runtime CPU llama.cpp b6500 commit
`a7a98e0fffed794396b3fbad4dcdbbc184963645` (MIT; lisensi dalam aset APK).
Dari Setelan → Model AI lokal, pilih dan unduh Qwen3 0.6B Q8 atau Qwen3 4B
Q4, lalu pilih **Buka chat lokal**. Model tidak dibundel dalam APK. Model yang
dipilih diverifikasi ulang ukuran dan SHA-256 di thread kerja sebelum setiap
inferensi; model yang salah atau memori yang tidak cukup ditolak. Tampilan,
riwayat maksimal tiga giliran sebelumnya dan jawaban berada di memori, bukan
disimpan atau dicadangkan; tutup layar untuk membuang riwayat. Pembatalan dan
meninggalkan layar menghentikan hasil dan meminta native membatalkan proses.
Inferensi tidak menggunakan GPU atau koneksi jaringan dan aplikasi tidak
sengaja mencatat prompt/jawaban ke log. Ini bukan audit privasi menyeluruh.

Opsional, pemicu chatbot yang dikonfigurasi di Setelan dapat membuka layar chat
setelah hasil suara final disetujui. Jika tidak ada model, layar menjelaskan
cara mengunduhnya. **SpeechRecognizer Android dapat menggunakan jaringan**;
memakai runtime lokal tidak menjamin input suara offline. Jawaban chatbot saat
ini ditampilkan sebagai teks di layar chat, belum dibacakan oleh TTS dan belum
menggerakkan mulut panel suara. Perintah suara dan dikte tetap pada jalurnya.
Selalu mendengarkan, dikte lintas aplikasi, dan personalisasi suara belum ada.
Preview hanya menyimulasikan pengaturan dan memberitahu bahwa model tidak dapat
dijalankan di browser; tidak ada jawaban AI palsu.

Keterbatasan penting: tidak ada emulator/perangkat Android atau model Qwen
asli di lingkungan build ini. Runtime, pemuatan, output, konsumsi RAM, panas,
kecepatan, perilaku pembatalan dan kompatibilitas kedua model **belum diuji di
GT 30 Pro**. Uji JNI di host hanya menggunakan model sintetis berbobot acak,
bukan model terlatih. Jangan menganggap kualitas jawaban atau kinerja telah
terbukti. 4B memerlukan lebih banyak memori dan dapat gagal pada memori rendah.
Model yang tersedia dan checksum tercantum di `ModelDownload.java`.

## Reproduksi runtime

Gunakan checkout llama.cpp yang bersih di commit di atas dan NDK Android r23.
Jalankan `ANDROID_NDK_HOME=... LLAMA_SOURCE_DIR=... bash tools/local-ai/runtime/build.sh`;
ini membuat `app/src/main/jniLibs/arm64-v8a/libgt30_local_chat.so`. Sertakan
lisensi `app/src/main/assets/licenses/llama-cpp-MIT.txt`. Build APK gagal jika
library tidak ada; tidak ada model dalam APK. Pengujian host membutuhkan build
llama.cpp host dan model sintetis acak dari `tools/local-ai/create-synthetic-qwen3.py`:

```sh
ANDROID_NDK_HOME=... LLAMA_SOURCE_DIR=... HOST_LLAMA_BIN=... SYNTHETIC_GGUF=... \
  bash tests/test-local-chat-host.sh
```

Pengujian tersebut membatasi keluaran menjadi delapan token, memeriksa jalur JNI,
penolakan checksum salah, pembatalan dan tidak mencatat penanda prompt. Ia tidak
menguji Qwen terlatih atau Android. Probe lama di `tools/local-ai/probe.cpp`
adalah eksperimen terpisah dan tidak dimasukkan ke APK.
