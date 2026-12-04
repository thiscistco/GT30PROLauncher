# App Drawer perangkat

App Drawer di launcher Android menampilkan aktivitas yang dapat dibuka dari
profil Android saat ini (ACTION_MAIN/CATEGORY_LAUNCHER), menggunakan nama dan
ikon yang disediakan perangkat. Aplikasi launcher sendiri tidak didaftarkan.
Aplikasi tanpa aktivitas launcher, aplikasi dinonaktifkan, dan aplikasi di profil
lain tidak dijamin muncul; batas visibilitas serta kebijakan perangkat berlaku.

Daftar dimuat di background, diperbarui saat drawer dibuka atau kembali ke
foreground dan saat aplikasi ditambah, dihapus, diganti, atau berubah. Pencarian
menyaring nama; ketuk ikon untuk membuka, dan tekan lama untuk mengubah favorit.
Jika aplikasi hilang ketika diketuk, launcher menampilkan pesan dan memuat ulang.
Penggunaan launcher dan favorit tetap lokal; daftar ini tidak dikirim ke jaringan.
Halaman bersama tetap di WebView offline tanpa JavaScript atau jembatan native.

Browser preview tidak mempunyai akses ke daftar aplikasi Android. Untuk mengedit
tata letak, preview menampilkan daftar aplikasi contoh dengan ikon generik dan
label khusus yang menyatakan bahwa aplikasi tersebut bukan aplikasi perangkat.
Pencarian menyaring contoh; item contoh tidak membuka aplikasi. Data contoh hanya
dimasukkan oleh skrip preview browser, tidak disertakan dalam aset Android dan
tidak menggantikan pencarian maupun katalog perangkat. Pembacaan aplikasi, izin/visibilitas paket,
ikon, keyboard, profil kerja, rotasi, dan pembaruan saat instal/hapus masih perlu
diuji pada perangkat Android nyata.

Tampilan pencarian menggunakan bidang, bayangan, ikon garis, warna, dan ukuran
yang sama dengan Super App. Di Android, input native transparan ditempatkan di
atas bidang bersama agar pencarian dan keyboard tetap benar-benar berfungsi;
input WebView duplikat disembunyikan khusus di mode drawer. Label daftar memakai
Nunito, penanda favorit memakai ikon garis membulat, dan ukuran ikon/teks mengikuti pengaturan bersama; jumlah kolom
dibatasi maksimal lima seperti preview dan berkurang bila layar sempit agar ikon tidak terpotong. Sebelumnya AUTO_FIT bisa menghasilkan tujuh kolom pada perangkat yang cukup lebar. Daftar tetap aplikasi perangkat,
bukan salinan isi Super App. Preview tetap memberi keterangan bahwa data adalah contoh.
Tampilan keyboard, skala font sistem dan penyelarasan WebView/native masih
perlu diverifikasi pada perangkat Android nyata.

Setiap halaman memuat paling banyak lima kolom dan lima baris, lebih sedikit
pada viewport sempit atau pendek; aplikasi sisanya berada di halaman berikutnya.
Geser kiri di area daftar menuju halaman berikutnya, geser kanan ke halaman
sebelumnya, dan geser kanan dari halaman pertama menuju Super App. Pada halaman
terakhir geser kiri kembali ke halaman pertama; tombol berikutnya juga berputar
ke awal sebagai alternatif yang dapat diakses. Jika hanya satu halaman, geser
kiri tetap di halaman yang sama. Switch halaman tetap menuju Super
App atau App Drawer, dan gestur kembali dari tepi kanan tetap dipertahankan.
Tombol halaman sebelumnya/berikutnya dan informasi halaman tersedia sebagai
alternatif gestur yang dapat diakses. Pencarian memulai halaman pertama; saat
jumlah aplikasi atau ukuran layar berubah, halaman disesuaikan agar tetap valid.
Preview memakai aplikasi contoh dan aturan halaman yang sama. Daftar asli,
tangkapan sentuh, keyboard, pembaca layar, rotasi dan penempatan pada ukuran
layar/faktor font berbeda masih memerlukan pengujian perangkat Android nyata.
