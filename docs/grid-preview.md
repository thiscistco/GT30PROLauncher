# Acuan grid preview dan Android

Grid adalah alat bantu desain **hanya di preview**, bukan tampilan Android. Ukuran
bodi yang telah disetujui dan kalibrasi browser harus tetap dipertahankan.
Titik asalnya di kiri-bawah **layar**, bukan bodi: X bertambah ke kanan dan Y
bertambah ke atas. Garis utama berjarak 1 cm dalam satuan model preview, dan
keduanya mengikuti zoom yang sama dengan perangkat.

Untuk perubahan posisi berikutnya, ukur jarak dari tepi layar dalam jumlah
kotak atau pecahannya. Bandingkan preview dan Android menggunakan area konten
layar yang sesuai, bukan posisi absolut pada gambar atau piksel browser. Lebar
layar model yang dipakai sekitar 70,66972 satuan mm: satu kotak adalah kira-kira
`10 / 70.66972` kali lebar layar konten. Dalam Android, gunakan dimensi viewport
atau konten aktual dan konversi ke piksel/dp sesuai density; jika perlu, hitung
Y dari tepi bawah konten. Pertimbangkan insets, keyboard, orientasi, hit target,
dan perangkat berlayar sempit. Jangan menggambar grid pada layar Android.

Satuan grid adalah **acuan perbandingan**, bukan jaminan sentimeter fisik:
kalibrasi preview, WebView, density dan ukuran sistem masing-masing berbeda.
Periksa perangkat nyata sebelum menyatakan kedua tampilan identik. Jangan
mengubah ukuran, posisi atau kalibrasi yang sudah disetujui hanya untuk
menyelaraskan grid, kecuali ada permintaan baru.

Sisi atas search Super App dan App Drawer diletakkan pada jarak yang sama di
bawah pusat punch-hole dengan jarak pusat punch-hole dari sisi atas layar.
Model preview menempatkan pusat kamera pada 4,65 mm model dari atas layar;
sisi atas search karenanya 9,3 mm model dari atas. Ukuran bodi, layar dan
kamera tidak berubah. Ini menggantikan acuan titik tengah search pada 14 cm.

Pada Android, posisi kamera fisik dan insets sistem belum diketahui dari
preview. Sebagai perkiraan, search diberi jarak `9.3 / 70.66972` kali lebar
viewport dari atas konten WebView. Ini bukan jaminan jarak dari kamera atau
tepi layar fisik; verifikasi dan kalibrasi di perangkat nyata masih diperlukan.

Centang hijau menempati posisi dan ukuran tombol suara. Posisi tombol merah
diturunkan dari tombol hijau: jarak sisi kiri tombol merah ke sisi kiri layar
sama dengan jarak sisi kanan tombol hijau ke sisi kanan layar. Bingkai mata
mengikuti kedua tombol tersebut dan tidak lagi dipatok 5 mm model dari viewport.
Jarak bidang tombol ke sisi kiri/kanan bingkai sama dengan jarak bidang tombol
ke sisi atas dan bawah bingkai. Mulut hitam dan teks di dalamnya tetap memakai
jarak 2,5 mm model dari sisi kiri dan kanan. Garis tepi tipis tambahan di batas
bingkai mata dihapus. Jika tombol suara berada tepat di tengah horizontal,
posisi merah dan hijau berimpit; merah dipisahkan secara vertikal agar kedua
tombol tetap terlihat dengan jarak sisi layar yang sama. Di dialog, viewport
yang tersedia adalah area dialog, bukan seluruh layar. Keyboard, inset sistem
dan ukuran fisik yang sebenarnya masih memerlukan uji perangkat.
Tombol suara memakai bingkai bulat bergaya switch Super App / App Drawer sebagai hiasan,
sedikit lebih besar dari bidang tombol namun tetap di dalam area sentuh,
dengan ikon di tengah saat panel tertutup; ini bukan indikator status mikrofon.
Panel review hanya menampilkan dua tombol berbentuk mata bulat. Tombol kiri
merah gelap membatalkan, tombol kanan hijau gelap menyetujui; label aksesibilitas tetap
menjelaskan fungsi masing-masing. Kedua pelat tetap cembung. Tinggi bingkai mata
dipulihkan seperti semula. Mulut switch kecil berada di bagian bawah bingkai
mata dengan sisi bawah tepat 2,5 mm model di atas sisi bawah bingkai mata. Di
dalam mulut ada bingkai switch kecil hitam sebagai pengganti garis merah. Mata yang diperbesar berkedip saat diam tanpa mengubah area sentuh;
kedipan berhenti saat panel ditutup dan mengikuti pengaturan pengurangan animasi.
Bingkai mulut ikut muncul bersama teks dan mengikuti tema. Untuk sementara
tombol suara hanya menjalankan voice command; tidak ada editor manual, voice
typing, atau chatbot. Bingkai panel teks dihapus; teks perintah dan jawaban tampil di dalam bingkai
hitam mulut pada sisi dalam bingkai mata: di atasnya saat bingkai mata berada
di tepi bawah, dan di bawahnya saat bingkai mata berada di tepi atas. Bingkai
mata tidak diangkat ketika teks muncul. Bingkai hitam bertambah tinggi mengikuti
panjang teks, sedangkan mulut kecil tetap berada di dalam bingkai mata. Pada
ruang sangat sempit tinggi bingkai hitam dapat terbatas. Perintah suara tetap
netral.
Rendering perlu diuji pada perangkat; simulasi preview bukan aplikasi Android.

Mulut menguap saat diam dan bergerak berdasarkan perkiraan karakter dan callback
TTS, bukan pelacakan fonem. Animasi mengikuti pengurangan gerakan. Output suara
default aktif; saat panel dibuka salam “Halo bos, siap menjalankan perintah”
diucapkan dengan suara Indonesia yang dilaporkan offline, lalu pengenalan dimulai.
Jika dinonaktifkan atau suara offline tidak tersedia, salam dilewati. Detail
keamanan dan batas uji: [voice-face.md](voice-face.md).
Keduanya mula-mula bertumpuk di tombol suara. Centang tetap menempati posisi
tombol suara, sedangkan silang bergerak ke posisi cermin tanpa mengangkat
kedua tombol atau bingkai mata. Panel teks membuka ke sisi dalam bingkai. Pada
tepi kiri/kanan urutan kiri-kanan kedua tombol mengikuti posisi tombol suara;
pada posisi tengah tepat, silang dipisahkan secara vertikal.

Bingkai luar dan bibir hitam adalah satu grup dengan celah 2,5 mm model
(dibatasi jika ruang tidak cukup), dan menguap berjangkar di atas serta terbuka
ke bawah. Kontrol simulasi preview di dekat zoom menampilkan pose dan animasi
tanpa mikrofon atau suara; seluruh bentuk tetap dibatasi slot mulut di dalam
bingkai mata.

Saat panel suara aktif, ketukan di luar panel teks/mata sama dengan tombol
merah, termasuk pada dialog dan halaman lain. Area luar tidak mengaktifkan
kontrol di belakang panel; geseran bukan ketukan pembatalan.
