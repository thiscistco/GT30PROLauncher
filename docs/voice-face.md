# Panel wajah, input dan output suara

Panel teks adalah kepala; tombol silang merah dan centang hijau tetap mata dan
bingkai switch di bawahnya adalah mulut. Ketuk panel untuk mengetik atau
menyunting dalam switch hitam. Pengenalan dan salam dihentikan saat penyuntingan;
hasil pengenalan parsial yang terlihat menjadi teks yang bisa diperiksa. Input
dibatasi 1.500 karakter, dapat digulir dan tidak menjalankan tindakan hingga
centang. Jika kolom asal berubah/hilang atau tidak aman (misalnya kata sandi),
dikte tidak dialihkan ke kolom lain. Tombol merah membatalkan. Teks, sesi chat,
dan pertanyaan tidak disimpan atau dicetak ke log oleh fitur ini.

Mulut memanjang sesuai teks dikte, input, dan jawaban chat, dibatasi selebar
bingkai mata serta 5 mm model dari dasar panel teks. Pada layar kecil atau saat
keyboard terbuka, tinggi dan ruang baca mengikuti viewport; ukuran fisik bukan
jaminan. Gerak menguap idle dan bentuk A, O, E, L/N, W/R, T/S, U/Q, M/B/P,
F/V dihitung dari karakter dan callback rentang TTS bila tersedia; ini **bukan
lip-sync fonem sempurna**. Animasi mengikuti pengurangan gerakan Android/browser.

Output suara dapat dimatikan di Setelan; default aktif. Salam “pripun ndoro”
dimulai setelah panel terbuka, dan pengenalan baru dimulai setelah salam selesai
atau fallback/timeout. Suara yang dipilih harus dilaporkan sebagai Indonesia,
offline, dan terpasang oleh mesin TTS. Mesin TTS adalah komponen Android yang
harus dipercaya; perangkat yang tidak memiliki suara tersebut menampilkan teks
salam dan pesan informasi. Output dihentikan saat layar tak aktif/terkunci;
ringkasan kalender dan jawaban chat tetap berupa teks saat output dimatikan.

Jawaban chat lokal mengisi panel wajah yang sudah ada di halaman chat dan dapat
ditutup dengan salah satu mata; menutup saat generasi berjalan membatalkannya.
Ketuk panel jawaban untuk mengetik pertanyaan berikutnya dalam mulut. Ucapan
dihentikan dan generasi yang masih berjalan dibatalkan; centang mengirim
pertanyaan, sedangkan mata merah menutup tanpa mengirim.
Inferensi masih eksperimental, CPU arm64, model harus diunduh dan terverifikasi;
model tidak disertakan di APK. Pengenalan suara Android dapat memakai jaringan,
meskipun inferensi chat lokal dan pemilihan suara TTS dibatasi offline. Preview
menggunakan suara browser yang dilaporkan lokal bila tersedia dan hanya memberi
contoh jawaban, bukan menjalankan model. Perilaku visual, keyboard, TTS, performa,
RAM, dan Qwen terlatih masih perlu diuji di perangkat Android nyata.
