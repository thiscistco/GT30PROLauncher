# Rencana chatbot lokal dan ekspresi robot

Status: **chatbot belum terintegrasi**. Setelan Android sudah menawarkan unduhan Qwen3 0.6B Q8 (639 MB) dengan verifikasi SHA-256, tetapi runtime AI belum tersedia sehingga model belum bisa digunakan. Pilihan beberapa model dan percakapan AI juga belum ada. Pengenalan suara dan perintah launcher tetap memakai alur yang sudah ada. Ekspresi sementara mengikuti kata pada transkrip melalui aturan sederhana, bukan pemahaman isi percakapan atau emosi pengguna; kata duka didahulukan, lalu kata kegembiraan, tanda tanya, dan netral. Gambar tidak membuat klaim psikologis dan tidak mengirim teks ke mana pun.

Infinix GT 30 Pro tersedia dengan RAM fisik 8/12 GB dan Dimensity 8350 Ultimate; extended RAM bukan pengganti memori fisik. Usulan model (perkiraan ukuran berkas, bukan kebutuhan RAM, kompatibilitas, atau kecepatan yang dijamin):

* Qwen2.5 1.5B Instruct Q4_K_M: 1,12 GB, titik awal seimbang: https://huggingface.co/Qwen/Qwen2.5-1.5B-Instruct-GGUF/blob/62a8d092b0a1047016f3edbd0fde387598727aa5/qwen2.5-1.5b-instruct-q4_k_m.gguf
* Qwen2.5 0.5B Instruct: lebih ringan, kualitas terbatas: https://huggingface.co/Qwen/Qwen2.5-0.5B-Instruct-GGUF
* Qwen3 4B Q4_K_M: 2,5 GB, alternatif lebih besar untuk diuji pada 12 GB; dapat lebih lambat dan membutuhkan RAM lebih banyak: https://huggingface.co/Qwen/Qwen3-4B-GGUF/blob/main/Qwen3-4B-Q4_K_M.gguf

Tahap lanjutan memerlukan runtime native Android kompatibel (misalnya llama.cpp untuk GGUF), UI chat dan pengelolaan percakapan, pemilihan model dan unduhan dengan persetujuan, verifikasi SHA-256/ukuran, penyimpanan privat, pembatalan dan penanganan RAM rendah. Perlu uji nyata untuk ABI, respons, kualitas bahasa Indonesia, konsumsi baterai/panas, privasi dan lisensi model. Model diunduh hanya setelah persetujuan; percakapan lokal tidak boleh dikirim ke server eksternal tanpa pilihan eksplisit. Layanan SpeechRecognizer Android yang sudah ada dapat menggunakan jaringan, jadi chatbot lokal tidak otomatis menjadikan input suara sepenuhnya offline. Ekspresi berbasis respons AI harus dibatasi ke kategori aman, dengan netral saat tidak jelas, tanpa menganggap inferensi emosi sebagai diagnosis.
