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

Bingkai tombol suara pada kedua halaman bersama memiliki pusat yang sama
dengan tombol, dengan diameter 2,5 mm model lebih besar (tambahan 1,25 mm
per sisi). Di Android diameter tambahan dihitung dari lebar viewport menggunakan
rasio `2.5 / 70.66972`, bukan ukuran fisik yang dijamin. Pada Android diameter
tombol dihitung dari bidang yang terlihat, setelah inset bayangan, bukan batas
area sentuh. Bingkai hanya dekoratif: tidak memperbesar area sentuh atau
menggeser tombol/dock. Pada layar terlalu sempit, tepi bingkai dapat terpotong.
