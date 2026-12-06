# App Drawer perangkat

App Drawer di launcher Android menampilkan aktivitas yang dapat dibuka dari
profil Android saat ini (ACTION_MAIN/CATEGORY_LAUNCHER), menggunakan nama dan
ikon yang disediakan perangkat. Aplikasi launcher sendiri tidak didaftarkan.
Aplikasi tanpa aktivitas launcher, aplikasi dinonaktifkan, dan aplikasi di profil
lain tidak dijamin muncul; batas visibilitas serta kebijakan perangkat berlaku.

Menu tekan-lama aplikasi memakai panel ringkas tanpa bingkai luar, label pendek,
dan tombol tutup ikon tanpa label di kanan atas sejajar nama aplikasi. Tombol
iniberbayang cembung dengan cahaya kiri atas dan tetap mempunyai deskripsi
aksesibel.

Pencarian lintas halaman berlaku di kedua halaman (Super App dan App Drawer),
ke dua arah. Saat bidang pencarian berisi teks, sebuah dropdown daftar sugesti
tampil tepat di bawah bidang: baris pertama modul Super App yang cocok (ketuk
membuka modul), lalu Setelan bila cocok (ketuk membuka setelan bersama), lalu
aplikasi yang cocok (ketuk meluncurkan aplikasi). Maksimal enam baris;
aplikasi yang labelnya sama dengan modul atau Setelan dilewati agar tidak
dobel. Grid Super App tetap menampilkan modul dan grid App Drawer tetap
menyaring aplikasi; dropdown tidak menggantikannya. Di Android, sugesti
digambar native di atas shell bersama (WebView tetap tanpa JavaScript). Di
preview browser, fixture contoh menggambar dropdown setara; aplikasi contoh
tidak dapat diluncurkan, sehingga dari halaman Super App ketukan berpindah ke
App Drawer dengan kueri terbawa, dan dari halaman App Drawer item cocok
disorot di grid — hanya untuk mode preview. Daftar modul yang digunakan
bersama didefinisikan sekali di SuperModules.java; preview browser memelihara
daftar contoh yang setara dan harus diperbarui bila modul berubah.

Daftar dimuat di background, diperbarui saat drawer dibuka atau kembali ke
foreground dan saat aplikasi ditambah, dihapus, diganti, atau berubah. Pencarian
menyaring nama; ketuk ikon untuk membuka. Tekan lama untuk mengganti ikon dari
pemilih gambar, mengembalikan ikon asli, mengganti nama, mengatur favorit,
menyembunyikan, atau meminta Android menghapus aplikasi. Penghapusan harus
dikonfirmasi melalui Android dan tidak selalu tersedia untuk aplikasi sistem.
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
yang sama dengan Super App, dengan margin samping fisik 5 mm. Di Android, input native transparan ditempatkan di
atas bidang bersama agar pencarian dan keyboard tetap benar-benar berfungsi;
input WebView duplikat disembunyikan khusus di mode drawer. Nama aplikasi tidak
lagi ditampilkan sebagai label visual; nama dan status favorit tetap menjadi
nama aksesibel serta tetap dipakai untuk pencarian dan pengelolaan. Penanda
favorit memakai ikon garis membulat, dan ukuran ikon mengikuti pengaturan
bersama; jumlah kolom dibatasi maksimal lima seperti preview dan berkurang bila
layar sempit agar ikon tidak terpotong. Sebelumnya AUTO_FIT bisa menghasilkan
tujuh kolom pada perangkat yang cukup lebar. Daftar tetap aplikasi perangkat,
bukan salinan isi Super App. Preview tetap memberi keterangan bahwa data adalah contoh.
Tampilan keyboard, skala font sistem dan penyelarasan WebView/native masih
perlu diverifikasi pada perangkat Android nyata.

Setiap halaman memuat paling banyak lima kolom dan tujuh baris, lebih sedikit
pada viewport sempit atau pendek; aplikasi sisanya berada di halaman berikutnya.
Geser kiri di area daftar menuju halaman berikutnya dan geser kanan ke halaman
sebelumnya. Geser kiri pada halaman terakhir melanjutkan ke **Super App**,
sementara geser kanan dari halaman pertama kembali ke Super App. Jika hanya ada
satu halaman, geser kiri juga membuka Super App karena halaman itu sekaligus
merupakan halaman terakhir. Switch halaman tetap menuju Super
App atau App Drawer, dan gestur kembali dari tepi kanan tetap dipertahankan.
Panah dan label halaman visual dihapus; aksesibilitas grid menyediakan aksi gulir
ke halaman sebelumnya atau berikutnya serta pengumuman halaman. Pencarian memulai halaman pertama; saat
jumlah aplikasi atau ukuran layar berubah, halaman disesuaikan agar tetap valid.
Preview memakai aplikasi contoh dan aturan halaman yang sama. Daftar asli,
tangkapan sentuh, keyboard, pembaca layar, rotasi dan penempatan pada ukuran
layar/faktor font berbeda masih memerlukan pengujian perangkat Android nyata.

Bingkai switch di sekeliling grid dihapus. Tombol ikon memakai pelat squircle
timbul seperti tombol setelan, dengan bayangan terang/gelap yang sama dan bentuk
yang mengikuti skala ukuran bersama. Pelat selalu persegi dan di-fit ke area
grid bersama (v0.1.405): celah terlihat selalu 5 mm pada kedua sumbu, margin
tepi layar 5 mm, baris pertama 5 mm di bawah searchbar dan 5 mm di atas frame
page switch; kolom 5–8 (default 6) dan baris 7–12 (default 9) diatur di
Setelan dan berlaku untuk Super App serta App Drawer. Glyph ikon memakai 75%
dari lebar/tinggi pelat; ruang bayangan 16 dp di luar blok pelat menjaga
bayangan tepi tidak terpotong.
Ikon modul Super App memakai glyph garis yang sama persis dengan resource Android (ic_module_*, ic_weather_sun), tinta tema, sekitar 56% dari pelat seperti padding 22% di Android; ikon aplikasi pihak ketiga tidak diganti warnanya dan memakai gambar aslinya, hanya glyph folder tersembunyi yang memakai tinta tema. Pelat Android memakai blur 10 dp dengan offset −5/−5 dp (cahaya) dan +5/+6 dp (bayangan), menyamai --raised di preview; ruang bayangan 16 dp di luar blok pelat menjaga bayangan tepi tidak terpotong.
Pada renderer perangkat keras, bayangan digambar ke celah grid sehingga pelat
yang terlihat tetap berukuran penuh, bukan menyusut karena ruang bayangan.
Arah cahaya tetap dari kiri atas pada tema terang dan gelap; mode gelap memakai
kontras yang lebih kuat agar tombol tetap terlihat cembung, bukan dibalik menjadi
kesan cekung. Renderer perangkat lunak memakai inset sebagai cadangan.
Android memakai `TypedValue.COMPLEX_UNIT_MM` dengan `xdpi` perangkat untuk
ukuran fisik; preview memakai satuan CSS mm. Searchbar memakai margin tepi
tetap 5 mm di kiri dan kanan di kedua halaman (v0.1.405), bukan lagi mengikuti
tepi page switch/tombol suara. Label visual dihapus, tetapi nama aksesibel dan fungsi
pencarian/penggantian nama tetap dipertahankan. Folder tersembunyi ditampilkan
sebagai ikon aplikasi di dalam grid pada urutan paling akhir, dengan pelat dan
glyph yang sama seperti entri aplikasi lain. Pencarian memfilternya berdasarkan
nama; ketuk atau tekan lama untuk membuka folder tanpa memunculkan menu kelola
aplikasi. Folder ini menyembunyikan entri dari App Drawer saja,
bukan enkripsi atau perlindungan privasi; aplikasi tetap terpasang dan dapat
terlihat di bagian lain Android. Di folder itu aplikasi dapat dibuka atau
dikembalikan. Nama dan gambar pilihan disimpan lokal hanya untuk launcher,
bukan mengubah paket aplikasi; gambar dibatasi 8 MB dan diperkecil ketika
impor, dan dapat dikembalikan ke ikon asli. Data kustomisasi dikecualikan dari
backup. Preview menggunakan data contoh dan tindakan uninstall simulasi.
