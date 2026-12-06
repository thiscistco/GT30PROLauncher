# Aturan ikon dan font launcher

- Seluruh antarmuka milik launcher memakai **Nunito** (OFL) dengan fallback sans-serif, termasuk dialog, modul lama, homescreen, dan transkrip suara. Font Doto tidak lagi menjadi bagian dari APK maupun preview.
- Seluruh ikon buatan launcher memakai **ikon garis membulat** (viewport 24 × 24, ujung dan sambungan `round`) dengan bentuk yang sama di Android dan preview. Ini mencakup modul, header, dialog, cuaca, alarm, catatan, jam, pengurutan, suara, notifikasi, serta lambang launcher. Ikon aplikasi pihak ketiga tidak digambar ulang dan tetap memakai gambar aslinya.
- Pengecualian: mata/ekspresi wajah pada panel review suara tetap berupa mata robot; ikon tombol suara memakai lima batang gelombang bergaris membulat (voice-wave) yang senada dengan roda gigi, dan ikon mikrofon notifikasi memakai kembali matriks titik lama sesuai permintaan eksplisit. Aset serta mekanika permainan tidak berubah. Ikon fungsional yang memakai lingkaran penuh (misalnya indikator baterai dan tombol ukuran) bukan dot-matrix.

## Dialog dan bingkai

- Dialog memakai `AppUi.dialog(activity)` atau `AppUi.picker(dialog)`: kartu terangkat netral, teks Nunito, tombol tindakan **cembung**, serta daftar/formulir di dalam **bingkai cekung** dengan rim membulat. Ikon tombol mengikuti makna tindakan dan tetap disertai label teks. Menu tekan-lama aplikasi adalah dialog khusus yang ringkas dan **tanpa bingkai luar**; tombol tutupnya hanya ikon, berada di kanan atas sejajar nama aplikasi, dan tetap memiliki nama aksesibel serta bayangan cembung kiri atas.
- Pemilih tanggal/waktu memakai tema dialog launcher yang sama. Dialog sistem atau aplikasi pihak ketiga tidak dimodifikasi.
- Jangan membuat dialog native baru dengan `AlertDialog.Builder` polos; gunakan helper bersama agar font, ikon, tema, dan perilaku suara tetap konsisten.

## Halaman bersama dan App Drawer

- App Drawer bersama tidak memakai bingkai switch di sekeliling grid. Tombol ikon memakai pelat squircle timbul dengan bahasa permukaan tombol setelan: pelat selalu **persegi dan di-fit** ke area grid (bukan ukuran tetap), glyph **75%** dari pelat, dan celah terlihat **5 mm** pada kedua sumbu, mengikuti skala ukuran bersama. Grid memakai kolom 5–8 (default 6) dan baris 7–12 (default 9), dapat diatur di Setelan dan berlaku untuk Super App serta App Drawer. Android mengonversi millimeter dengan `TypedValue.COMPLEX_UNIT_MM`/`xdpi`; preview memakai mm CSS. Searchbar memakai margin fisik **5 mm** di kiri dan kanan. Bidang yang terlihat tetap memakai ukuran penuh; bayangan menempati celah grid, bukan memakan pelat, dan ruang bayangan 10 dp di luar blok pelat menjaga bayangan pelat tepi tidak terpotong. Sumber cahaya tetap di kiri atas pada kedua tema—mode gelap menaikkan kontras, bukan membalik arah bayangan.
- Label visual aplikasi dihapus; nama aksesibel, pencarian, dan pengelolaan nama tetap berfungsi. Folder tersembunyi memakai ikon garis folder dengan pelat yang sama dan selalu menjadi item paling akhir di dalam grid, bukan tombol terpisah.
- Jarak nyata antarpelat App Drawer sama pada arah vertikal dan horizontal. Padding item 4 px model per sisi dan celah horizontal grid 6 px model pada ukuran Sedang menjadi dasar; spasi vertikal dihitung untuk mengompensasi peregangan kolom dan padding. Jangan hanya menyamakan angka `row-gap` dan `column-gap`, karena kolom `1fr` dapat meregang dan membuat jarak pelat horizontal lebih besar.
- Ikon aplikasi di dalam tombol aplikasi memakai bidang gambar persegi, sama lebar dan tinggi, serta terpusat di pelat. Ikon nonpersegi pihak ketiga disesuaikan tanpa memotong isi.
- Area sentuh minimal 48 dp, label aksesibilitas, tema, fokus, dan jarak antarkontrol tetap dijaga. Aturan ukuran ini tidak mengubah kalibrasi yang telah disetujui.

## Reproducibility

- `tools/line-icons.json` memetakan nama resource ke sumber Lucide lokal. `tools/generate_line_icons.py` menghasilkan SVG preview dan vector Android secara offline dari aset yang sudah disimpan; jangan mengunduh ikon saat build.
- Skrip lama `generate_*_icons.py` hanya menjadi wrapper kompatibilitas dan tidak boleh lagi menulis aset dot-matrix. `tools/gen_icons.py` membuat lambang launcher dan aset PNG lama dengan gaya garis yang sama.
- Setelah generator dijalankan, jalankan pemeriksaan reprodusibilitas dan parity Android/preview. Perubahan sumber Lucide harus disertai pembaruan aset yang dihasilkan dalam commit yang sama.

## Grid preview

Gunakan [grid preview](docs/grid-preview.md) sebagai acuan posisi pada preview dan Android. Grid tidak ditampilkan di Android; satuan preview bukan jaminan ukuran fisik pada perangkat.
