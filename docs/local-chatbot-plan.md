# Rencana chatbot lokal dan ekspresi robot

Status: **chatbot belum terintegrasi**. Setelan Android menawarkan unduhan Qwen3 0.6B Q8 (639 MB) dan Qwen3 4B Q4 (2,5 GB) dengan verifikasi SHA-256, tetapi runtime AI belum tersedia sehingga model belum bisa digunakan. Percakapan AI juga belum ada; performa kedua model belum diuji di GT 30 Pro. Pengenalan suara dan perintah launcher tetap memakai alur yang sudah ada. Ekspresi sementara mengikuti kata pada transkrip melalui aturan sederhana, bukan pemahaman isi percakapan atau emosi pengguna; kata duka didahulukan, lalu kata kegembiraan, tanda tanya, dan netral. Gambar tidak membuat klaim psikologis dan tidak mengirim teks ke mana pun.

Infinix GT 30 Pro tersedia dengan RAM fisik 8/12 GB dan Dimensity 8350 Ultimate; extended RAM bukan pengganti memori fisik. Usulan model (perkiraan ukuran berkas, bukan kebutuhan RAM, kompatibilitas, atau kecepatan yang dijamin):

* Qwen2.5 1.5B Instruct Q4_K_M: 1,12 GB, titik awal seimbang: https://huggingface.co/Qwen/Qwen2.5-1.5B-Instruct-GGUF/blob/62a8d092b0a1047016f3edbd0fde387598727aa5/qwen2.5-1.5b-instruct-q4_k_m.gguf
* Qwen2.5 0.5B Instruct: lebih ringan, kualitas terbatas: https://huggingface.co/Qwen/Qwen2.5-0.5B-Instruct-GGUF
* Qwen3 4B Q4_K_M: 2,5 GB, alternatif lebih besar untuk diuji pada 12 GB; dapat lebih lambat dan membutuhkan RAM lebih banyak: https://huggingface.co/Qwen/Qwen3-4B-GGUF/blob/main/Qwen3-4B-Q4_K_M.gguf

Tahap lanjutan memerlukan runtime native Android kompatibel (misalnya llama.cpp untuk GGUF), UI chat dan pengelolaan percakapan, integrasi model yang telah diunduh serta penanganan RAM rendah. Perlu uji nyata untuk ABI, respons, kualitas bahasa Indonesia, konsumsi baterai/panas, privasi dan lisensi model. Model diunduh hanya setelah persetujuan; percakapan lokal tidak boleh dikirim ke server eksternal tanpa pilihan eksplisit. Layanan SpeechRecognizer Android yang sudah ada dapat menggunakan jaringan, jadi chatbot lokal tidak otomatis menjadikan input suara sepenuhnya offline. Ekspresi berbasis respons AI harus dibatasi ke kategori aman, dengan netral saat tidak jelas, tanpa menganggap inferensi emosi sebagai diagnosis.

## Status pemicu dan runtime

Opsional di Setelan: pemicu perintah dan dikte dapat dipakai pada panel suara setelah tombol ditekan. Hasil pengenalan final dapat mengaktifkan mode, dan ucapan berikutnya menjadi isinya; teks setelah pemicu pada ucapan yang sama juga dipertahankan. Tidak ada tindakan sebelum centang dan pemeriksaan fokus. Mode kedaluwarsa setelah 30 detik tanpa ucapan final, ketika hasil berikutnya masuk. Pembatalan menghapus sesi. Dikte langsung ke kolom yang sudah fokus dan mode mulai langsung yang lama tidak memakai pengaturan ini. Pemicu chatbot tersimpan untuk persiapan tetapi belum melakukan chat. Preview memakai penyimpanan browser terpisah dan simulasi, bukan sinkronisasi ke Android. Ini bukan model deteksi kata lokal: pengenal Android mungkin mengirim audio ke layanan jaringan. Integrasi belum diuji pada perangkat.

Untuk pilihan selalu mendengarkan masih dibutuhkan aktivasi eksplisit dari layar terlihat, notifikasi foreground dengan tombol berhenti, penghentian yang aman, penanganan kebijakan mikrofon dan batas layanan Android. Tidak boleh memulai ulang mikrofon diam-diam setelah proses mati, reboot, izin dicabut, atau saat platform melarangnya. Voice typing lintas aplikasi belum tersedia. Kata pemicu chatbot tidak boleh mengaku aktif sebelum runtime dan alur chat tersedia.

Runtime GGUF tetap belum terpasang. Runtime native memerlukan build Android arm64 yang ditinjau dan dapat direproduksi, perizinan lisensi, integrasi chat, penanganan pembatalan/memori dan uji pada perangkat. Kandidat `llama-cpp-capacitor` 0.1.5 yang diperiksa tidak dipakai: kode JNI-nya menulis prompt dan respons ke log perangkat. Tidak ada klaim bahwa inferensi, kinerja, atau fitur trigger sudah berjalan pada APK saat ini.


## Eksperimen build native (belum masuk aplikasi)

Ada probe build CPU-only arm64 di `tools/local-ai/`, terpisah dari APK dan UI. Probe memuat model yang disediakan harness, membuat context kecil, lalu mencoba decode input uji tetap; belum ada harness Android atau pengujian decode di Android. Ini **bukan** API chat atau runtime siap pakai dan belum diaudit untuk privasi. Jangan memasukkan probe ini ke APK atau menggunakannya untuk percakapan pengguna.

Percobaan menggunakan llama.cpp tag b6500 commit `a7a98e0fffed794396b3fbad4dcdbbc184963645` (MIT), dan NDK r23 23.0.7243079, Android API 26, arm64-v8a, C++ statis, tanpa OpenMP/Vulkan/OpenCL. Build berhasil dan inspeksi ELF menunjukkan AArch64, simbol JNI probe dan dependensi `libc.so`, `libm.so`, `libdl.so` saja. Ini tidak membuktikan library dapat dimuat atau mengeksekusi model pada Android, kompatibilitas Qwen, keamanan, ataupun kinerja. Tidak ada model nyata yang diunduh atau diuji.

Dengan NDK dan checkout llama.cpp yang bersih pada commit tersebut, reproduksi eksperimen:

```sh
ANDROID_NDK_HOME=/path/to/android-ndk LLAMA_SOURCE_DIR=/path/to/llama.cpp \
  tools/local-ai/build-probe.sh
./tests/test-local-ai-probe.sh
```

CMake dan compiler NDK diperlukan; argumen CMake tambahan dapat diberikan setelah nama skrip, misalnya untuk memilih generator. Hasilnya disimpan di `build/local-ai-probe/` dan tidak dimasukkan ke APK. Tes tersebut hanya memeriksa ELF secara statis. Untuk integrasi yang layak masih diperlukan JNI chat yang aman, verifikasi ulang model sebelum pemakaian, pembatasan dan pembatalan kerja serta siklus hidupnya, UI/preview, audit lisensi dan logging, uji inferensi nyata Qwen termasuk perangkat Android dan kondisi RAM rendah. Pertahankan status belum tersedia sampai bagian-bagian itu dilaksanakan.


### Uji host dengan model acak sintetis

Probe JNI yang sama juga dikompilasi untuk Linux dan diuji dengan berkas GGUF sintetis berarsitektur Qwen3 (satu layer dan bobot acak), bukan model Qwen terlatih. Tes berhasil memuat model, membuat konteks dan melakukan satu decode input tetap; jalur nama file tidak ada dan path null juga ditolak. Contoh upstream `llama-simple` juga berhasil menghasilkan empat token dari model acak yang sama. Hasil ini memeriksa jalur kode dasar pada host saja, tidak menguji jawaban yang bermakna, model Qwen asli, Android, keamanan, kecepatan atau pembatalan. Probe mencatat informasi model ke stderr sehingga tidak layak digunakan untuk data percakapan.

`tools/local-ai/create-synthetic-qwen3.py` membutuhkan `gguf` dan `numpy`; gunakan file `models/ggml-vocab-qwen2.gguf` dari checkout pinned dan simpan hasil di luar repository. Setelah membangun llama.cpp untuk host (misalnya `LLAMA_CURL=OFF`, CPU), jalankan `tests/test-local-ai-host-probe.sh` dengan `ANDROID_NDK_HOME`, `LLAMA_SOURCE_DIR`, `HOST_LLAMA_BIN` (direktori `bin` build host) dan `SYNTHETIC_GGUF` diisi. Tes JNI host menggunakan toolchain Java lokal proyek; tidak memasukkan model atau library ke APK.
