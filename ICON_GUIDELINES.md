# Aturan ikon launcher

- Ikon aplikasi di dalam tombol aplikasi harus menggunakan bidang gambar persegi: lebar dan tinggi sama, dan posisinya di tengah pelat.
- Pada halaman Super App dan App Drawer bersama, gunakan ikon garis lembut dengan ujung membulat dan bentuk yang sama di Android maupun preview. Ikon suara di panel terkait mengikuti gaya ini. Pengecualian panel review: tombol batal dan setuju memakai ikon lingkaran seperti mata robot di seluruh halaman; warna dan label aksesibilitas tetap membedakan fungsinya. Tinggi bingkai mata dipulihkan; mulut dekoratif berada di bagian bawah bingkai mata dengan sisi bawah 2,5 mm model di atas sisi bawah bingkai mata. Area teks di atas bingkai mata dihapus; transkrip tidak lagi dilukis di sekitar mata dan tetap tersedia untuk aksesibilitas. Mulut memakai bingkai switch dengan switch kecil hitam di dalamnya, mengikuti tema aplikasi dan bukan kontrol; jarak antarbingkai 2,5 mm model. Mata dapat berkedip saat diam tanpa mengubah area sentuh; hormati pengurangan gerakan.
- Pada App Drawer bersama, bingkai switch di sekeliling grid dihapus. Tombol ikon memakai pelat squircle timbul dengan bahasa permukaan tombol setelan; bidang tombol 10 × 10 mm model CSS pada ukuran Sedang dan glyph di dalamnya 7,5 × 7,5 mm model, mengikuti skala ukuran bersama. Label visual aplikasi dihapus; nama aksesibel, pencarian, dan pengelolaan nama tetap berfungsi. Folder tersembunyi memakai ikon garis folder dengan pelat yang sama dan selalu menjadi item paling akhir di dalam grid, bukan tombol terpisah.
- Di luar kedua halaman tersebut, ikon buatan launcher tetap memakai dot-matrix pada viewport persegi, termasuk shortcut game, ikon notifikasi, dan lambang aplikasi launcher.
- Ikon asli aplikasi pihak ketiga tetap dikenali dan tidak diubah menjadi dot-matrix; ikon aplikasi perangkat ditampilkan dalam bidang persegi yang sama; gambar nonpersegi disesuaikan ke bidang tersebut tanpa memotong isi. Ini dapat mengubah proporsi ikon pihak ketiga.
- Area sentuh, label aksesibilitas, tema, fokus dan jarak antarkontrol tetap dijaga. Aturan ini tidak mengubah aset atau mekanika permainan.

## Default pelat dan ikon

Untuk modul lama di luar halaman bersama yang sedang dibangun ulang, acuannya adalah tombol **Jadwal Mengajar**: pelat persegi 48 dp dengan bidang ikon persegi terpusat sekitar separuh sisi pelat (padding sekitar 12 dp), dot-matrix pada viewport 13 × 13, dan warna ikon mengikuti kontras tema. Grid memakai ukuran proporsional yang lebih kecil bila ruang sempit. Untuk ikon buatan launcher, normalisasikan batas gambar agar setara dengan glyph Jadwal dan tetap terpusat; `tools/normalize_ui_icons.py` menyinkronkan SVG preview dan vector Android setelah generator ikon dijalankan. Default boleh disesuaikan bila konteks membutuhkan (misalnya teks, informasi cuaca rinci, kontrol editor, indikator kecil, atau aksesibilitas); jangan memaksakan ukuran pada tata letak yang tak muat. Bidang ikon aplikasi pihak ketiga mengikuti pelat tetapi gambar aslinya tidak didesain ulang. Tombol dan panel suara dikecualikan dari penyeragaman ini.

Pada modul lama, ikon pada tombol di header memakai ukuran bidang dan posisi tengah yang sama dengan ikon panah kembali (24 dp dalam target 48 dp di Android; 3,81 mm di preview). Ikon di dalam kolom pencarian adalah bagian kolom, bukan tombol terpisah. Ikon urut abjad berupa satu huruf A dot-matrix.

## Font dan pencarian

Pada Super App dan App Drawer bersama, gunakan Nunito berlisensi OFL dengan fallback sans-serif; transkrip suara pada kedua halaman mengikuti font ini. Di luar kedua halaman tersebut, Doto tetap menjadi font default launcher, dengan fallback untuk karakter yang tidak tersedia. Pada modul lama, ikon kaca pembesar tetap di kiri dan terpusat vertikal dengan bidang 18 dp di Android. Pada kedua halaman bersama, gunakan ikon garis membulat dan ukuran yang telah disetujui pada stylesheet bersama.

## Grid preview

Gunakan [grid preview](docs/grid-preview.md) sebagai acuan posisi pada preview dan Android. Grid tidak ditampilkan di Android; satuan preview bukan jaminan ukuran fisik pada perangkat.
