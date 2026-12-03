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

Browser preview tidak mempunyai akses ke daftar aplikasi Android dan menampilkan
pemberitahuan, bukan daftar palsu. Pembacaan aplikasi, izin/visibilitas paket,
ikon, keyboard, profil kerja, rotasi, dan pembaruan saat instal/hapus masih perlu
diuji pada perangkat Android nyata.
