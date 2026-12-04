# Panel wajah, input dan output suara

Panel teks adalah kepala; tombol silang merah dan centang hijau tetap mata dan
bingkai switch di bawahnya adalah mulut. Ketuk panel untuk mengetik atau
menyunting dalam switch hitam. Teks dikte tampil di switch hitam yang sama; ketuk panel untuk mengeditnya. Pengenalan dan salam dihentikan saat penyuntingan;
hasil pengenalan parsial yang terlihat menjadi teks yang bisa diperiksa. Input
dibatasi 1.500 karakter dan dapat digulir. Hasil pengenalan final diproses
otomatis setelah 5 detik hening; centang atau ucapan terpisah “setuju” mempercepat,
“batal” atau tombol merah membatalkan. Saat menyunting manual, centang tetap
diperlukan. Jika pengenalan masih parsial atau fokus tidak valid, tidak diproses. Jika kolom asal berubah/hilang atau tidak aman (misalnya kata sandi),
dikte tidak dialihkan ke kolom lain. Tombol merah membatalkan. Teks, sesi chat,
dan pertanyaan tidak disimpan atau dicetak ke log oleh fitur ini. Ketukan di
luar panel teks dan kedua tombol mata membatalkan seluruh sesi seperti mata
merah: input tidak dikirim, pengenalan/TTS berhenti, dan jawaban chat ditutup
serta generasi yang berjalan dibatalkan. Ketukan tidak diteruskan ke kontrol
di belakang panel. Geser di luar tidak dianggap ketukan; selama panel aktif,
gestur di area luar tidak diteruskan ke halaman di belakangnya.

Saat menyunting atau menerima teks dikte, ketuk area panel teks di bawah
bingkai luar mulut untuk membatalkan input dan mengembalikan mulut ke idle;
geser tidak membatalkan. Panel tetap terbuka, mikrofon tetap berhenti, teks
dibuang tanpa dikirim, termasuk hasil pengenalan yang terlambat. Untuk memasukkan
teks lagi ketuk panel; untuk memilih ulang kolom asal, tutup dan buka sesi baru.
Aksi aksesibilitas “Batalkan input teks” dan tombol Escape juga tersedia saat
menyunting. Jawaban yang hanya sedang ditampilkan tidak dibatalkan oleh gestur
ini.

Semua teks pengenalan, input, dan jawaban berada di dalam bingkai hitam mulut.
Panel bertambah tinggi ke atas saat teks bertambah; teks yang melampaui viewport
dapat digulir. Mulut memanjang sesuai teks dikte, input, dan jawaban chat, dibatasi selebar
bingkai mata serta 5 mm model dari dasar panel teks. Pada layar kecil atau saat
keyboard terbuka, tinggi dan ruang baca mengikuti viewport; ukuran fisik bukan
jaminan. Teks masukan dan kursor berwarna putih tebal; jawaban berwarna merah tebal sesuai tema. Warna merah mengikuti mata dan dapat berkontras rendah pada sebagian latar. Padding teks dan kursor editor adalah 1 mm model di setiap sisi dari
tepi switch hitam, dengan ukuran dan gaya huruf mengikuti teks jawaban. Teks
yang diketik diratakan kiri-kanan (justify); baris terakhir paragraf tetap rata
awal. Perataan ini tidak mengubah isi maupun perataan teks jawaban. Editor Android dan bingkai hitam memakai geometri gambar yang sama dan teks dipotong pada sudut bingkai; penyelarasan keyboard dan ukuran font sistem perlu diuji pada perangkat nyata. Bila teks melebihi ruang, area input dapat digulir. Bidang di antara bingkai luar dan bingkai dalam adalah bibir, sedangkan bagian dalam bingkai hitam adalah lubang mulut; saat idle kembali ke bentuk sebelum v0.1.373, dan ketika mulut terbuka daerah hitam membesar ke bawah;
bingkai luar mengikuti bentuknya sebagai satu grup, berjarak 2,5 mm model dari
bingkai dalam pada setiap sisi (bila ruang tidak cukup, jarak dibatasi agar tetap
di panel). Keduanya berjangkar di atas
saat menguap mengikuti U–O–A–O–U, dengan A dibuka penuh dan ditahan sebentar,
lalu kembali ke idle; tetap dalam batas panel. Setelahnya kedua mata berkedip
tiga kali; lengkungan ekspresi sementara kembali setelahnya. Saat panel aktif tanpa interaksi, awal menguap berulang setiap 10
detik. Sentuhan, tombol, suara yang terdeteksi, input, atau output suara
membatalkan animasi dan mengulang jeda; saat penyuntingan aktif animasi idle
ditunda. Pengurangan gerakan menonaktifkan animasi menguap dan kedipan. Gerak bicara memakai perkiraan suku kata dari ejaan: setiap kelompok vokal menghasilkan satu gerakan dan jeda menutup mulut.
Pemisahan ini heuristik, tidak selalu sesuai pelafalan bahasa Indonesia atau
bahasa lain; angka, singkatan dan istilah asing dapat berbeda dari suara TTS.
Saat berbicara bentuk suku kata menggantikan lengkung ekspresi, lalu ekspresi
kembali setelah suara selesai. Rentang callback TTS digunakan jika tersedia,
dengan tempo perkiraan sebagai fallback; ini **bukan lip-sync fonem sempurna**. Animasi mengikuti pengurangan gerakan Android/browser.

Output suara dapat dimatikan di Setelan; default aktif. Salam “Halo bos, siap menjalankan perintah” untuk mode perintah, “Halo hos, siap mengetik” untuk mode dikte atau kolom terfokus, dan “Halo bos, ada siap mengobrol” untuk chat/campuran tanpa kolom terfokus dimulai setelah panel terbuka, dan pengenalan baru dimulai setelah salam selesai
atau fallback/timeout. Suara yang dipilih harus dilaporkan sebagai Indonesia,
offline, dan terpasang oleh mesin TTS. Mesin TTS adalah komponen Android yang
harus dipercaya; jika suara tidak tersedia, salam dilewati. Label salam tidak ditampilkan di panel, tetapi suara salam tetap ada jika tersedia. Output dihentikan saat layar tak aktif/terkunci;
ringkasan kalender dan jawaban chat tetap berupa teks saat output dimatikan.

Di halaman Chat lokal pilih “Tulis di panel” atau “Input suara”. Untuk mengetik, ketuk panel lalu tekan centang; untuk suara, ucapkan pertanyaan lalu tekan centang, ucapkan setuju, atau tunggu 5 detik; ucapkan batal untuk membatalkan. Pengenalan berhenti sebelum pertanyaan dikirim ke model. Jawaban chat lokal mengisi panel wajah yang sudah ada di halaman chat dan dapat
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

Di preview, buka **Simulasi gerakan mulut** di dekat zoom untuk melihat menguap,
bicara dengan contoh kata yang dapat diubah, contoh bentuk suku kata, atau tombol bentuk acuan A/O/E/L-N/W-R/T-S/U-Q/M-B-P/F-V
tanpa mikrofon, TTS, maupun model AI.
Tombol Tutup menghentikan simulasi; perpindahan halaman dan penutupan panel juga
membersihkannya. Jika pengurangan gerakan aktif, bentuk ditampilkan diam.
Simulasi menggantikan panel suara yang sedang terbuka, bukan sesi model sungguhan.

Ekspresi lengkung dibuat dari bentuk kedua bingkai mulut, tanpa garis atau
elemen pink di dalam switch hitam; senang/sayang melengkung naik di ujung,
sedih/kesal/takut/merasa bersalah melengkung turun di ujung; tertawa bahagia melengkung naik, dan bingung membentuk zigzag atas-bawah pada kedua bingkai. Pada ekspresi diam ukuran kedua bingkai mengikuti idle, termasuk terkejut/heran; mata membedakan ekspresinya. Bingkai hitam tetap bidang switch yang lebar dan membulat, bukan garis tipis atau elemen bebas; bingkai luar mengikuti bentuknya. Bentuk M memakai ukuran idle semula; bentuk lain merupakan penyederhanaan referensi tanpa gigi/lidah pink.

Ekspresi mata dan mulut terinspirasi gambar referensi, bukan salinan persis:
netral, senang, tertawa bahagia, sedih, merasa bersalah, terkejut, sayang, kesal, bingung, heran dan takut. Mata bingung berupa spiral, mata tertawa menyipit, dan mata merasa bersalah bergambar air mata. Kata tertawa dan bahagia bersamaan diperlakukan sebagai tertawa; emosi lain yang bercampur tetap netral. Ketiga ekspresi baru memberi gerakan mata singkat saat berubah, dihentikan saat panel ditutup atau pengurangan gerakan aktif. Warna mata merah dan hijau,
area sentuh, fungsi serta label tombol tetap sama. Jawaban chat/suara memakai
pencocokan kata sederhana lokal pada teks jawaban; tanpa petunjuk, atau bila
terdapat negasi/emosi campuran, tampil netral. Ini bukan pemahaman suasana atau
deteksi emosi pengguna dan bisa salah; teks input pengguna tidak dipakai untuk
menyimpulkan emosi. Tidak ada pemanggilan jaringan tambahan atau penyimpanan
untuk fitur ini. Di simulasi preview pilih ekspresi atau masukkan contoh jawaban
untuk melihat kecocokan tanpa menjalankan model, mikrofon, atau audio.

Saat pengguna berbicara, jika penyedia SpeechRecognizer mengirim buffer PCM,
pitch diperkirakan secara lokal dari periode sinyal. Tinggi-rendahnya relatif
terhadap nada bersuara pertama dalam satu ucapan (laju sampel tidak diberikan
oleh API), sehingga **bukan pengukuran frekuensi Hz absolut**. Nada lebih tinggi
menambah kerapatan dan kecepatan gelombang; RMS tetap hanya untuk ikon mikrofon,
bukan untuk mengukur nada. Tidak semua penyedia mengirim buffer: jika tidak ada
buffer atau suara tidak bernada, mulut tidak mengarang gerakan berdasarkan RMS.
Perhitungan berjalan di worker dengan buffer terbatas, dihapus saat sesi berhenti;
tidak ada mikrofon kedua, penyimpanan audio atau jaringan tambahan. Saat teks ditampilkan, bibir luar tetap bergelombang sementara area hitam dan teks tetap stabil. Pengurangan gerakan menonaktifkan gelombang.
Browser SpeechRecognition tidak menyediakan buffer audio; preview tidak menebak
nada saat mendengar. Gunakan **Simulasi gerakan mulut → Nada masuk** dan penggeser
nada untuk melihat simulasi tanpa mikrofon. Dukungan buffer, pitch, privasi dan
performa harus diverifikasi pada penyedia suara dan perangkat Android nyata.

Ucapan tanpa kata pemicu dialihkan ke chat lokal bila tidak ada kolom dikte
yang terfokus; kata pemicu dikte tidak dimasukkan ke teks. Periksa hasil sebelum
5 detik: kesalahan pengenalan dapat menyebabkan perintah yang tidak dimaksud
dijalankan. Preview hanya menyimulasikan chat, sedangkan pengenalan browser atau
Android dapat menggunakan layanan jaringan; audio tidak otomatis offline.
