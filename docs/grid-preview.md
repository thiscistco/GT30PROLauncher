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

Panel teks suara berjarak 2,5 mm model grid dari sisi kiri dan kanan viewport.
Jika tombol suara berada dekat tepi bawah, jarak bingkai ke bawah viewport juga
2,5 mm model; pada tepi lain panel tetap mengikuti tombol. Centang sejajar
mendatar dengan tombol suara selama ruang tersedia; di tepi kiri, ia bergeser
masuk secukupnya agar silang dan centang tidak bertumpuk. Di dialog,
viewport yang tersedia adalah area dialog, bukan seluruh layar. Keyboard,
inset sistem dan ukuran fisik yang sebenarnya masih memerlukan uji perangkat.
Bidang tombol silang berjarak 5 mm model dari sisi kiri bingkai; kedua bidang
berjarak 5 mm dari tepi atas saat panel terbuka. Jarak centang ke sisi kanan
menyesuaikan posisi tombol suara.
Tombol suara memakai bingkai bulat bergaya switch Super App / App Drawer sebagai hiasan,
sedikit lebih besar dari bidang tombol namun tetap di dalam area sentuh,
dengan ikon di tengah saat panel tertutup; ini bukan indikator status mikrofon.
Panel review hanya menampilkan dua tombol berbentuk mata bulat. Tombol kiri
merah gelap membatalkan, tombol kanan hijau gelap menyetujui; label aksesibilitas tetap
menjelaskan fungsi masing-masing. Kedua pelat tetap cembung. Bingkai panel
teks menjadi kepala, dengan bingkai mulut switch yang lebih kecil di bawah
bingkai mata. Jarak antarbingkai 2,5 mm model; di dalam mulut ada bingkai
switch kecil hitam sebagai pengganti garis merah. Mata yang diperbesar berkedip saat diam tanpa mengubah area sentuh;
kedipan berhenti saat panel ditutup dan mengikuti pengaturan pengurangan animasi.
Bingkai mulut ikut muncul bersama panel teks dan mengikuti tema. Ketuk panel
untuk menyunting teks di switch hitam dalam mulut: mikrofon dihentikan saat
mengetik, kursor dan teks menggunakan bidang input yang sebenarnya, dan centang
tetap diperlukan untuk menyetujui. Pada dikte, penyuntingan, dan jawaban chat,
panjang teks memperbesar mulut hingga lebar bingkai mata; sisi atas tetap,
sisi bawah bertambah ke bawah dan maksimal 5 mm model di atas sisi bawah bingkai
panel. Saat teks berada di bawah mulut, satu baris disisakan; saat menyunting,
teks dapat digulir dalam switch. Pada ruang sangat sempit tinggi dapat terbatas.
Perintah suara tetap netral. Keyboard/inset serta rendering perlu diuji pada
perangkat; simulasi preview bukan aplikasi Android.

Mulut menguap saat diam dan bergerak berdasarkan perkiraan karakter dan callback
TTS, bukan pelacakan fonem. Animasi mengikuti pengurangan gerakan. Output suara
default aktif; saat panel dibuka salam “Halo bos, siap menjalankan perintah”, “Halo hos, siap mengetik”, atau “Halo bos, ada siap mengobrol” sesuai mode diucapkan dengan suara
Indonesia yang dilaporkan offline, lalu pengenalan dimulai. Jika dinonaktifkan
atau suara offline tidak tersedia, salam muncul di switch. Jawaban chat pada
halaman chat menggunakan panel wajah yang sama dan tetap terlihat bila output
suara mati. Detail keamanan dan batas uji: [voice-face.md](voice-face.md).
Keduanya mula-mula bertumpuk di tombol suara; silang bergerak mendatar ke kiri
tanpa naik sambil bingkai melebar. Setelah sampai di kiri, panel teks dan
kedua tombol naik bersama. Pada tepi kiri
atau atas baris bergeser masuk atau isi diletakkan di bawah agar tetap terlihat.

Input mulut memakai padding 1 mm model pada keempat sisi switch hitam, dihitung
dari lebar viewport / 70,66972; ukuran fisik tidak dijamin. Bingkai luar dan
bibir hitam adalah satu grup dengan celah 2,5 mm model (dibatasi jika ruang tidak
cukup), dan menguap berjangkar di
atas serta terbuka ke bawah. Kontrol simulasi preview di dekat zoom menampilkan
pose dan animasi tanpa mikrofon atau suara; tetap gunakan batas lebar bingkai
mata dan 5 mm model dari tepi bawah panel teks.

Ketukan dalam panel teks di bawah batas bawah bingkai luar membatalkan input
manual maupun teks dikte yang sedang ditinjau; geseran tidak membatalkan.
Mata sebagai tombol dan area editor tidak menjadi bagian area pembatalan.

Saat panel suara aktif, ketukan di luar panel teks/mata sama dengan tombol
merah, termasuk pada dialog dan halaman lain. Area luar tidak mengaktifkan
kontrol di belakang panel; geseran bukan ketukan pembatalan.
