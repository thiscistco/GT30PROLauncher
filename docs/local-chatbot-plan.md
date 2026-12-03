# Rencana chatbot lokal dan ekspresi robot

Status: **chatbot belum terintegrasi**. Setelan Android menawarkan unduhan Qwen3 0.6B Q8 (639 MB) dan Qwen3 4B Q4 (2,5 GB) dengan verifikasi SHA-256, tetapi runtime AI belum tersedia sehingga model belum bisa digunakan. Percakapan AI juga belum ada; performa kedua model belum diuji di GT 30 Pro. Pengenalan suara dan perintah launcher tetap memakai alur yang sudah ada. Ekspresi sementara mengikuti kata pada transkrip melalui aturan sederhana, bukan pemahaman isi percakapan atau emosi pengguna; kata duka didahulukan, lalu kata kegembiraan, tanda tanya, dan netral. Gambar tidak membuat klaim psikologis dan tidak mengirim teks ke mana pun.

Infinix GT 30 Pro tersedia dengan RAM fisik 8/12 GB dan Dimensity 8350 Ultimate; extended RAM bukan pengganti memori fisik. Usulan model (perkiraan ukuran berkas, bukan kebutuhan RAM, kompatibilitas, atau kecepatan yang dijamin):

* Qwen2.5 1.5B Instruct Q4_K_M: 1,12 GB, titik awal seimbang: https://huggingface.co/Qwen/Qwen2.5-1.5B-Instruct-GGUF/blob/62a8d092b0a1047016f3edbd0fde387598727aa5/qwen2.5-1.5b-instruct-q4_k_m.gguf
* Qwen2.5 0.5B Instruct: lebih ringan, kualitas terbatas: https://huggingface.co/Qwen/Qwen2.5-0.5B-Instruct-GGUF
* Qwen3 4B Q4_K_M: 2,5 GB, alternatif lebih besar untuk diuji pada 12 GB; dapat lebih lambat dan membutuhkan RAM lebih banyak: https://huggingface.co/Qwen/Qwen3-4B-GGUF/blob/main/Qwen3-4B-Q4_K_M.gguf

Tahap lanjutan memerlukan runtime native Android kompatibel (misalnya llama.cpp untuk GGUF), UI chat dan pengelolaan percakapan, integrasi model yang telah diunduh serta penanganan RAM rendah. Perlu uji nyata untuk ABI, respons, kualitas bahasa Indonesia, konsumsi baterai/panas, privasi dan lisensi model. Model diunduh hanya setelah persetujuan; percakapan lokal tidak boleh dikirim ke server eksternal tanpa pilihan eksplisit. Layanan SpeechRecognizer Android yang sudah ada dapat menggunakan jaringan, jadi chatbot lokal tidak otomatis menjadikan input suara sepenuhnya offline. Ekspresi berbasis respons AI harus dibatasi ke kategori aman, dengan netral saat tidak jelas, tanpa menganggap inferensi emosi sebagai diagnosis.

## Status pemicu dan runtime

Belum aktif: `VoiceTriggerSession` baru menguji logika pemilihan tiga mode secara terpisah; belum dihubungkan ke pengenal Android, pengaturan, atau preview. Satu ucapan dapat mengaktifkan mode dan ucapan berikutnya menjadi isinya; teks setelah kata pemicu pada ucapan yang sama juga dipertahankan. Pembatalan dan kedaluwarsa menghapus mode. Ini bukan model deteksi kata lokal: pada integrasi mendatang, pengenal Android mungkin mengirim audio ke layanan jaringan. Hanya hasil final boleh digunakan, dan tindakan harus tetap melewati pemeriksaan izin, layar terbuka, sasaran, dan persetujuan.

Untuk pilihan selalu mendengarkan masih dibutuhkan aktivasi eksplisit dari layar terlihat, notifikasi foreground dengan tombol berhenti, penghentian yang aman, penanganan kebijakan mikrofon dan batas layanan Android. Tidak boleh memulai ulang mikrofon diam-diam setelah proses mati, reboot, izin dicabut, atau saat platform melarangnya. Voice typing lintas aplikasi belum tersedia. Kata pemicu chatbot tidak boleh mengaku aktif sebelum runtime dan alur chat tersedia.

Runtime GGUF tetap belum terpasang. Runtime native memerlukan build Android arm64 yang ditinjau dan dapat direproduksi, perizinan lisensi, integrasi chat, penanganan pembatalan/memori dan uji pada perangkat. Kandidat `llama-cpp-capacitor` 0.1.5 yang diperiksa tidak dipakai: kode JNI-nya menulis prompt dan respons ke log perangkat. Tidak ada klaim bahwa inferensi, kinerja, atau fitur trigger sudah berjalan pada APK saat ini.
