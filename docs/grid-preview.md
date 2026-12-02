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

Titik tengah vertikal kolom pencarian Super App dan App Drawer ditempatkan pada
garis Y = 14 cm dari bawah layar, menggunakan rasio `140 / 70.66972` terhadap
lebar layar. Di Android acuannya bawah viewport WebView, yang dapat berbeda dari
tepi fisik layar karena system insets. Jika viewport terlalu pendek sehingga
garis tersebut tidak dapat dicapai tanpa memotong kolom, posisi dibatasi di
tepi atas viewport. Pastikan kembali pada perangkat nyata.
