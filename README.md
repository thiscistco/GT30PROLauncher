# GT30 PRO Launcher

Launcher Android native yang dirancang **khusus untuk Infinix GT 30 Pro** (model X6873) —
homescreen dengan wallpaper kustom, laci aplikasi, dan pusat **Super App**.

## Perangkat target

| Spesifikasi | Nilai |
|---|---|
| Layar | 6,78" AMOLED, 1224 × 2720 px (≈ 445 × 989 dp), 144 Hz, rasio 20:9 |
| Kamera depan | 13 MP, punch-hole tengah atas |
| Sistem | Android 15 (XOS 15), API 35 |
| Bodi | 163,7 × 75,8 × 8,0 mm |

Saat membuka **Jam**, HUD waktu lokal HH:mm:ss tampil di tengah dalam lingkaran
jam analog di bagian atas bingkai squircle. Angka jam putih berlatar gelap,
dan ikon Alarm, Jam Dunia, Timer, dan Stopwatch rata tengah di bawah lingkaran.
Fitur terbuka sebagai panel pada halaman yang sama; daftar alarm menampilkan
hitung mundur menuju alarm berikutnya. Editor alarm menyediakan pilihan hari
Senin–Minggu dalam satu baris, pemilih waktu roda 24 jam, serta ikon nada dan
getar. Editor menyesuaikan ruang yang tersedia agar lebih ringkas; pada layar
kecil kontennya tetap dapat digulir. Ketuk waktu pada daftar untuk mengubah
alarm; slider dan ikon tempat
sampah berada di kanan.
Jam Dunia menampilkan maksimal lima kota; pilihan sebelumnya yang melebihi batas
ditampilkan lima kota pertama menurut urutan pilihan, tanpa mengubah data tersimpan
sampai pilihan baru disimpan. Tombol tambah Alarm/Timer, pilihan kota, dan reset Stopwatch berada di kanan header. Kontrol play dan stop Timer sejajar dengan play dan lap Stopwatch di bawah HUD, tetap terlihat saat daftar digulir; lap diurutkan dari pertama ke terakhir. Geser kiri atau kanan pada HUD untuk berpindah berurutan antara Jam Dunia, Alarm, Timer, dan Stopwatch tanpa melingkar. Gesture tidak menutup editor yang sedang terbuka. Pemilihan kota memakai slider, kota Indonesia lebih dahulu lalu kota lain
berdasarkan perkiraan jarak dari Jakarta; timer memakai roda jam–menit–detik.
Ketuk lagi ikon aktif atau gunakan kembali untuk menuju HUD.

Area di luar ponsel pada preview Homescreen dan Super App memakai panel yang sama seperti preview Game. Ini hanya tampilan halaman preview; wallpaper Homescreen dan warna aplikasi Android tidak diubah.

## Desain dialog dan ikon seragam

Seluruh dialog dan elemen buatan launcher menggunakan Nunito, ikon garis membulat, tombol cembung, dan bingkai cekung. Pengecualiannya adalah mata robot pada panel review suara; lambang launcher kini berupa roda gigi putih di atas bidang gelap dan ikon tombol suara memakai lima batang gelombang bergaris membulat yang senada. Super App dan App Drawer memakai **grid sel bersama**: pelat squircle timbul (glyph 75%), celah 5 mm pada kedua sumbu, margin tepi layar 5 mm, baris pertama persis 5 mm di bawah searchbar dan 5 mm di atas frame page switch. Kolom 5–8 (default 6) dan baris 7–12 (default 9) dapat diatur di Setelan dan berlaku untuk keduanya. Searchbar memakai margin tepi 5 mm di kiri dan kanan di kedua halaman. “Folder tersembunyi” tetap menjadi ikon terakhir di grid App Drawer.

### v0.1.405

Super App (grid modul native) dan App Drawer kini menatap area yang sama lewat satu geometri bersama, `GridGeometry`: pelat selalu persegi dan **di-fit** ke ruang yang tersedia—bukan angka tetap 12,5 atau 15 mm—sehingga celah terlihat selalu 5 mm, baris pertama persis 5 mm di bawah searchbar, dan 5 mm tetap dipertahankan di atas frame page switch. Bayangan terangkat pelat tepi diberi ruang 10 dp (`SHADOW_PAD`) di luar blok pelat agar tidak terpotong viewport, dan kedua permukaan mematikan `clipChildren`.

Ukuran grid dapat dipilih di **Setelan → Grid Super App & App Drawer**: kolom 5–8 (default 6) dan baris 7–12 (default 9), disimpan di `shared_appearance` (`grid_columns`/`grid_rows`) dan dihormati modul grid native serta adaptor App Drawer; preview menyimpannya di `gt30-shared-grid-columns`/`gt30-shared-grid-rows`. Searchbar kembali memakai margin tepi tetap 5 mm (menggantikan tepi yang mengikuti page switch dan tombol suara pada v0.1.404).

Modul Super App kini dirender native oleh `ModuleGridSurface`; ikon bawaan dapat dipindah ke sel mana pun dengan tekan lama lalu seret, dan posisinya tersimpan di preferensi (`module_cells_v1`). Layout XML `activity_super_app.xml` dan `activity_app_drawer.xml` dihapus: keduanya satu shell WebView bersama yang sama dengan preview (search, page switch segmen Super/Drawer, tombol setelan roda gigi), dengan area grid native digambar di area kosong shell tersebut.

Ikon tombol suara digantikan gelombang lima batang bergaris membulat (`voice-wave.svg` di preview, `VoiceWaveDrawable` bergaris di Android) yang senada dengan roda gigi; ikon launcher juga menjadi roda gigi (adaptive icon v26+ dengan `ic_launcher_gear`, mipmap lama dibangkitkan ulang). Permukaan kontrol menaikkan bayangan terangkat ke bahasa bersama upper-left light / lower-right dark pada kedua tema. Builds v0.1.405 (versionCode 406).

### v0.1.404

Tombol ikon aplikasi di **Super App dan App Drawer** kini berukuran **12,5 ×
12,5 mm** pada ukuran Sedang (glyph tetap 75% dari pelat, sekitar 9,4 × 9,4
mm). Super App memakai target tombol fisik yang sama untuk sel grid native,
sehingga kedua halaman menampilkan tombol dengan ukuran yang identik.

Searchbar tidak lagi memakai margin tepi layar tetap 5 mm. Tepi kirinya kini
sejajar dengan sisi kiri visual page switch (mengikuti skala ukuran Bersama,
termasuk penggeseran titik tengah saat diperkecil/diperbesar) dan tepi
kanannya sejajar dengan sisi kanan visual tombol suara (76 px, juga berpusat
pada jangkar yang sama). Perubahan berlaku di shell WebView bersama (preview
dan Android) dan di overlay input native App Drawer, yang menghitung tepi
yang sama lewat `PageSwitchGeometry`/`SharedSearchGeometry`.

### v0.1.403

Tombol aplikasi App Drawer kini berukuran **15 × 15 mm** pada ukuran Sedang
(glyph tetap 75% dari pelat) dan searchbar berjarak **5 mm dari tepi kiri dan
kanan layar**. Android memakai konversi unit fisik `COMPLEX_UNIT_MM` dengan
`xdpi` perangkat, bukan sekadar angka piksel atau dp; skala ukuran Bersama tetap
dihormati. Preview memakai padanan CSS mm dan menyuntikkan margin hasil
konversi Android ke shell bersama agar bidang native dan WebView selaras.

Dialog tekan-lama aplikasi dibuat lebih ringkas dan tanpa bingkai luar: label
diperpendek, tombol Batal berlabel dihapus, dan tombol tutup berupa ikon tanpa
label diletakkan di kanan atas sejajar nama aplikasi. Tombol tutup memakai
permukaan cembung yang lebih terlihat dengan sumber cahaya kiri atas serta
status pressed/fokus yang sama dengan kontrol lain.

Ikon tombol suara dikembalikan ke waveform titik sebelumnya, termasuk pada
Super App/App Drawer dan ikon mikrofon notifikasi. Geser kiri dari halaman
terakhir App Drawer kini melanjutkan ke **Super App**, bukan kembali melingkar
ke halaman pertama; gestur kanan dari halaman pertama dan tombol Back tetap
memiliki perilaku sebelumnya. Paging, perbaikan crash `VoiceController`,
pencatat crash, dan bayangan cembung kiri atas tetap dipertahankan.

### v0.1.402

Bayangan tombol ikon App Drawer dipertegas tanpa mengubah ukuran grid maupun
geometri 10 × 10 mm yang sudah disetujui. Pelat memakai permukaan kontrol dan
gradien netral seperti tombol setelan; pada renderer perangkat keras, bayangan
digambar ke celah grid sehingga pelat tidak lagi menyusut dan glyph kembali
proporsional terhadap bidang tombol.

Arah cahaya **tidak dibalik** pada mode gelap: sisi kiri atas tetap terang dan
kanan bawah tetap gelap. Mode gelap kini memakai kontras setara tombol setelan
(`#AAFFFFFF` / `#F0000000`) agar terlihat timbul, bukan seperti cekungan.
Renderer perangkat lunak memakai pelat dengan inset sebagai cadangan. Perubahan
ini disertai pemeriksaan arah bayangan, kontras, gradien, fallback, dan geometri
state pressed. Perbaikan `VoiceController` v0.1.401, pencatat crash, serta jarak
App Drawer tetap dipertahankan. Verifikasi tampilan akhir tetap memerlukan
perangkat Android nyata.

### v0.1.401

Log v0.1.400 menemukan penyebab pasti crash saat kembali dari Setelan:
`LauncherSettingsActivity.onResume()` memanggil `refreshFloatingPalette()`,
lalu panel suara `voice_review_panel` yang sebenarnya `FrameLayout` di-cast ke
`LinearLayout`. Ini menghasilkan `ClassCastException` di thread utama.

Kedua jalur refresh panel (`updateFloatingSize` dan `refreshFloatingPalette`)
kini memakai `FrameLayout`/`FrameLayout.LayoutParams`, sesuai struktur panel
saat ini. Pencatat crash v0.1.400 tetap disertakan untuk verifikasi dan
diagnosis lanjutan; perilaku suara, tema, ukuran tombol, dan overlay tidak
diubah.

### v0.1.400

APK diagnostik untuk kasus “has stopped” yang masih terjadi setelah v0.1.399.
Launcher kini menyimpan stack trace crash Java di penyimpanan privat aplikasi
dan menampilkan dialog **“Launcher berhenti”** pada start berikutnya. Pilih
**Bagikan log** agar log dapat dikirim melalui aplikasi pilihan pengguna; tidak
memerlukan izin penyimpanan atau `adb`. Handler crash bawaan Android tetap
dijalankan. Setelah stack trace diterima, perbaikan akan diarahkan ke penyebab
sebenarnya; verifikasi akhir tetap memerlukan pengujian GT 30 Pro.

### v0.1.399

Jarak nyata antarpelat ikon App Drawer kini benar-benar sama pada arah vertikal
dan horizontal, termasuk saat pembulatan piksel dan peregangan kolom membuat
sisa lebar tidak habis dibagi. Perbaikan ini mempertahankan pelat 10 × 10 mm,
glyph 7,5 × 7,5 mm, batas lima kolom/tujuh baris, dan posisi “Folder
tersembunyi” sebagai ikon terakhir.

Kembali dari Setelan Android ditangani untuk skenario proses renderer WebView
dihentikan sistem: ketiga WebView launcher membersihkan view yang terdampak
dan membuat ulang halaman secara aman setelah renderer hilang. Ini adalah
perbaikan preventif berdasarkan siklus hidup renderer Android; pemicu pasti
“has stopped” pada perangkat dan hasil akhir tetap perlu dikonfirmasi melalui
uji GT 30 Pro/logcat.

### v0.1.398

Seluruh dialog buatan launcher, termasuk pemilih tanggal dan waktu, memakai satu
helper dengan font Nunito, ikon garis membulat, tombol cembung, serta daftar dan
bingkai input cekung. Jarak antartombol App Drawer kini sama pada arah vertikal
dan horizontal, dengan skala ukuran bersama dan tanpa mengubah pelat squircle
atau posisi “Folder tersembunyi” di urutan terakhir.

## Proporsi perangkat pada preview

Ukuran bodi GT 30 Pro (X6873) adalah 75,8 × 163,7 × 7,99 mm dan diagonal layar 6,78 inci menurut [Infinix](https://www.infinixmobility.com/specs/gt-30-pro). Resolusi layar 1224 × 2720 piksel tercantum pada [spesifikasi 91mobiles](https://www.91mobiles.com/infinix-gt-30-pro-price-in-india). Dengan menganggap ukuran diagonal adalah persegi panjang ideal, area layar dihitung sekitar **70,670 × 157,044 mm**; sudut membulat mengurangi area aktual. Ini adalah dasar estimasi; tinggi visual preview kini mengikuti kalibrasi posisi kamera dan search bar yang disetujui pengguna.

Sisi kanan memiliki satu rocker volume di atas tombol daya dan dua area GT Trigger yang rata dengan bodi, sesuai [foto dan uraian FoneArena](https://www.fonearena.com/blog/457383/infinix-gt-30-pro-review.html). Bezel bawah digambarkan sedikit lebih tebal. **Ketebalan bezel per sisi, radius sudut, diameter dan posisi punch-hole, serta dimensi/posisi tombol dan trigger belum dipublikasikan secara presisi di sumber tersebut**: nilai di preview hanyalah perkiraan, bukan pengukuran perangkat. Bezel samping didapat dari asumsi layar di tengah; bezel atas/bawah dibagi secara perkiraan.

Pengguna mengukur bodi preview sebelumnya selebar **50 mm** dan tinggi **108,5 mm**. Kalibrasi awal mengonversi ukuran dari lebar yang diukur tersebut agar lebar target bodi 75,8 mm; tinggi memakai ukuran spesifikasi 163,7 mm dan bukan pengukuran terpisah. Hasil hanya merupakan perkiraan sampai diukur ulang (tinggi dari pengukuran awal tersebut diproyeksikan sekitar 164,5 mm). Bodi tidak dikecilkan agar muat: area dapat digeser mendatar pada layar sempit.

Browser tidak dapat mengetahui ukuran fisik layar. Kalibrasi preview yang telah disetujui dipertahankan; tinggi visual perangkat telah disesuaikan agar pusat kamera sejajar tepi atas search bar, dengan bagian bawah tetap. Penggaris dan grid hanya ada di preview. Posisi dapat dibandingkan dengan Android menggunakan [acuan grid](docs/grid-preview.md), tetapi hasilnya bukan jaminan ukuran fisik sama pada perangkat.

## Zoom preview ponsel

Preview dimulai pada **50%**. Kontrol zoom di atas ponsel memperbesar atau memperkecil perangkat, penggaris dan grid pada rentang **25–200%**, langkah 25%. Zoom tidak mengubah kalibrasi yang tersimpan atau tampilan Android. Bila tidak muat, area perangkat dapat digeser mendatar.

## Gaya Super App dan App Drawer

Pada kedua halaman bersama, ikon menggunakan garis membulat dan teks memakai Nunito. Kontrol suara di kedua halaman memakai gaya yang sama. Seluruh aplikasi bawaan dan dialog milik launcher kini memakai bahasa visual yang sama. Nunito disertakan secara offline dengan lisensi SIL Open Font License.

## Bingkai ikon App Drawer v0.1.396

Bingkai switch di sekeliling grid App Drawer dihapus pada Android dan preview.
Pelat ikon dikembalikan sebagai squircle timbul dengan bahasa permukaan tombol
setelan: bidang tetap 10 × 10 mm model CSS pada ukuran Sedang, glyph 7,5 × 7,5 mm
model, dan skala mengikuti pengaturan ukuran bersama. Label visual tetap tidak
tampil; nama aksesibel, pencarian, favorit, dan pengelolaan aplikasi tidak
berubah. Batas lima kolom dan tujuh baris juga tetap.

## Jarak tombol App Drawer

Jarak antartombol aplikasi App Drawer kini sama pada arah vertikal dan horizontal.
Yang disamakan adalah jarak nyata antarpelat, bukan sekadar angka `gap` grid.
Kolom diregangkan untuk mengisi lebar grid sehingga celah horizontal pelat dapat
lebih besar daripada celah grid. Padding item 4 px model per sisi dan celah grid
6 px model pada ukuran Sedang tetap menjadi dasar; spasi baris lalu dihitung
untuk mengompensasi peregangan kolom dan padding tersebut. Hasilnya, jarak pelat
vertikal sama dengan horizontal pada Android dan preview. Pelat tetap 10 × 10 mm
model, glyph 7,5 × 7,5 mm, dan batas lima kolom serta tujuh baris tidak berubah.

## Ikon Folder tersembunyi v0.1.397

Entri **Folder tersembunyi** pada App Drawer kini menjadi ikon aplikasi dengan
pelat squircle timbul yang sama, bukan tombol terpisah di atas grid. Posisinya
selalu paling akhir setelah aplikasi; pencarian dapat memfilternya seperti
entri lain berdasarkan nama. Ketuk atau tekan lama ikon untuk membuka folder
dan mengelola aplikasi yang disembunyikan. Menu kelola aplikasi tidak muncul
untuk ikon folder ini. Aturan dan tampilan yang sama diterapkan pada Android
maupun preview.

## Area suara dan App Drawer v0.1.395

Area teks di atas bingkai mata dihapus pada Android dan preview. Perintah dan
jawaban tidak lagi dilukis sebagai panel atau bingkai hitam di sekitar mata;
transkrip read-only tetap tersedia untuk aksesibilitas. Bingkai mata, kedua
tombol, dan mulut kecil beserta animasinya tetap.

Pada App Drawer, bingkai di belakang ikon aplikasi dihapus. Tombol ikon menjadi
10 × 10 mm model CSS (1 cm) pada ukuran Sedang dan glyph di dalamnya 7,5 × 7,5 mm
model, mengikuti skala ukuran bersama. Label nama aplikasi tidak lagi terlihat,
tetapi nama aksesibel, pencarian, dan pengelolaan tetap berfungsi. Setiap halaman
memuat maksimal lima kolom dan tujuh baris, lebih sedikit pada viewport sempit
atau pendek; aplikasi lainnya tetap berada di halaman berikutnya. Satuan mm model
bukan jaminan ukuran fisik yang sama pada setiap perangkat.

## Posisi tombol review suara v0.1.394

Pada Android dan preview, centang hijau menempati posisi dan ukuran tombol suara, lalu menjadi acuan silang merah: jarak sisi kiri silang ke sisi kiri layar selalu sama dengan jarak sisi kanan centang ke sisi kanan layar. Bingkai mata mengikuti kedua tombol; jarak bidang tombol ke sisi bingkai dan posisi mulut 2,5 mm model di atas sisi bawah bingkai tetap. Jika tombol suara berada tepat di tengah horizontal, silang dipisahkan secara vertikal agar tidak bertumpuk dan jarak sisi layar tetap sama. Perilaku perintah suara, persetujuan, dan pembatalan tidak berubah.

## Posisi awal switch v0.1.328

Pada Super App, lingkaran switch berada di kiri dan ikon tujuan App Drawer muncul di kanan. Pada App Drawer, lingkaran berada di kanan dan ikon tujuan Super App muncul di kiri. Dock, ukuran, shadow, kalibrasi, animasi, dan posisi tombol suara tetap.

## Dock dan bayangan v0.1.327

Switch dan setting pada Super App/App Drawer diposisikan sebagai satu dock. Jarak kiri switch sama dengan jarak bawah dock, dan titik tengah tetap sejajar tombol suara. Pada layar sempit posisi dasar dock dan tombol suara disesuaikan agar jarak dan ukuran tetap proporsional tanpa bertabrakan. Bayangan dock, tombol suara, dan tombol review suara diperjelas dengan gaya timbul/cekung yang terinspirasi referensi, pada tema terang maupun gelap. Kalibrasi dan ukuran kontrol tetap; hasil Android perlu diperiksa di perangkat fisik.

## Penyelarasan dock v0.1.326

Titik tengah switch dan tombol setting diselaraskan dengan tombol suara di Super App dan App Drawer. Tombol suara serta ukuran dan kalibrasi preview tidak digeser. Preview memakai posisi tombol suara preview; Android menambahkan aturan CSS offline berdasarkan tinggi dan margin tombol suara native. Pembulatan piksel Android bisa menghasilkan selisih kecil; pengujian pada perangkat fisik tetap diperlukan.

## Kontrol 15 mm v0.1.325

Tinggi search bar, diameter tombol setting, dan tinggi switch pada Super App/App Drawer menjadi 15 mm CSS. Switch selebar 30 mm CSS, sementara ikon, font, lingkaran dan titik jingga diperbesar sebanding. Tombol suara dan kalibrasi tidak diubah. Nilai CSS mm bukan jaminan ukuran fisik yang sama di setiap browser atau perangkat Android.

## Kontrol 5 mm dan ikon tujuan v0.1.324

Di Super App dan App Drawer, tinggi search bar, diameter setting dan tinggi switch adalah 5 mm dalam unit CSS; switch lebarnya 10 mm. Ikon dan font ikut diperkecil. Tombol switch di kiri menunjukkan App Drawer aktif dan sisi kanan menampilkan ikon Super App sebagai tujuan; saat Super App aktif, lingkaran di kanan dan ikon App Drawer di kiri. Titik pada lingkaran memakai warna jingga `#e4936a` yang disampel dari aset ilustrasi internals GT30 Pro. Area sentuh switch diperluas secara vertikal tanpa tumpang tindih; setiap separuh switch tetap sempit. Ukuran CSS mm tidak menjamin ukuran fisik Android atau browser yang sama tanpa pengukuran di perangkat. Kalibrasi preview dan tombol suara tidak diubah.

## Ikon switch aktif v0.1.323

Hanya ikon halaman yang aktif ditampilkan di lingkaran switch, dan ikon bergerak bersama lingkaran saat berpindah. Sisi lain tetap dapat diketuk dan memiliki label aksesibilitas. Posisi kontrol tidak diubah; selisih titik tengah switch dan tombol suara bergantung pada layout preview atau Android.

## Switch bergaya kapsul v0.1.322

Switch Super App/App Drawer memiliki jalur kapsul dengan tepi lembut dan indikator lingkaran yang bergeser di dalamnya, mengikuti referensi. Ikon dan area sentuh tetap 48 × 48 CSS px; ukuran, animasi, aksesibilitas, pengaturan suara, dan kalibrasi dipertahankan. Tampilan tersedia pada tema terang dan gelap, baik di preview maupun Android.

## Bentuk kontrol v0.1.321

Aturan radius berbasis proporsi layar pada v0.1.320 dibatalkan: search bar kembali ke radius 12 CSS px dan panel/teks review suara kembali ke aturan sebelumnya. Switch memiliki dua ujung setengah lingkaran; tombol setting dan suara berbentuk lingkaran. Ukuran kontrol dan kalibrasi tidak diubah. Perubahan berlaku di Super App dan App Drawer pada preview dan Android.

## Ukuran dan sudut kontrol v0.1.320

Di Super App dan App Drawer, search bar dan tombol ikon switch/setelan memakai tinggi 48 CSS px; setiap tombol ikon berukuran 48 × 48 CSS px. Tombol suara dibuat lebih besar, 76 × 76 CSS px/dp. Sudut kontrol memakai proporsi radius layar pada preview (8,4 mm dibagi lebar layar ideal sekitar 70,67 mm) terhadap sisi pendek masing-masing kontrol, sehingga bentuknya konsisten tanpa mengubah ukuran atau kalibrasi perangkat. Radius layar sendiri masih merupakan estimasi, bukan ukuran resmi pabrikan. Halaman lain tidak diubah. Android fisik belum diuji.

## Penyesuaian dock v0.1.319

Tombol suara Super App dan App Drawer diperbesar sekitar 20%; halaman lain tidak diubah. Tombol setelan memiliki radius sudut yang sama dengan switch dan bergeser 1 mm CSS ke kanan. Posisi panel suara di preview juga mengikuti zoom, tanpa mengubah kalibrasi perangkat. Ukuran/rendering Android belum diuji pada perangkat fisik.

## Dock ringkas dan search bar stabil v0.1.318

Switch disesuaikan dengan ikon, dengan tombol setelan launcher di sebelah kanannya dan tombol suara di kanan bawah. Preview memakai panel suara simulasinya; Android memakai kontrol suara launcher, yang dapat meminta izin mikrofon. Kedua mode sekarang berbagi satu tampilan dan satu search bar sehingga saat berpindah tidak mengganti/memuat ulang elemen tersebut. Teks pencarian tetap ada, tetapi pencarian dan daftar belum diimplementasikan. Geser dan animasi indikator switch tetap tersedia; halaman tidak beranimasi. Preview tidak mengubah data launcher. Hasil Android masih perlu diuji di perangkat fisik.

## Search bar, swipe dan switch ikon v0.1.317

Super App dan App Drawer pada versi tersebut menampilkan kembali search bar dan dock dengan ikon dot-matrix. Geser ke kiri dari area isi Super App untuk membuka App Drawer, dan ke kanan dari App Drawer untuk kembali. Gerakan dari tepi kanan tetap untuk Back. Halaman berpindah tanpa animasi; hanya indikator switch yang bergerak, dan animasinya mengikuti pengaturan pengurangan gerakan. Daftar masih belum ditampilkan: teks search bar dapat diketik dan dihapus, tetapi pencarian dan hasil belum terhubung. Data lama tetap disimpan. Android fisik belum diuji. Font dan ikon dot-matrix pada catatan riwayat ini kemudian diganti Nunito dan ikon garis.

## Tampilan switch saja v0.1.316

Preview menggunakan tema terang secara default, termasuk jika tema sistem browser gelap. Pilihan tema yang telah disimpan tetap dihormati (termasuk pilihan Sistem); ini tidak mengubah pengaturan tema Android.

Super App dan App Drawer kini hanya menampilkan switch untuk berpindah halaman di preview maupun Android. Pencarian, daftar aplikasi, setelan dan tombol suara pada kedua halaman disembunyikan untuk sementara; App Drawer belum bisa dipakai untuk membuka aplikasi pada tahap ini. Kode dan data lama tidak dihapus. Back/Escape tetap tersedia. Kedua layar memakai HTML/CSS lokal bersama; belum diuji pada perangkat Android fisik.

## Switch Super App / App Drawer v0.1.315

Dock di bagian bawah Super App dan App Drawer memiliki dua pilihan; ketuk pilihan lain untuk berpindah, dan pilihan aktif ditandai. Pengaturan perangkat tetap tersedia terpisah di App Drawer. Preview tidak dapat membaca daftar aplikasi perangkat; daftar asli tersedia di Android. Super App masih dalam pembangunan ulang dan pencariannya belum terhubung ke hasil.

## Search bar Super App v0.1.313

Tahap pertama pembangunan ulang menambahkan satu search bar cekung di header dengan font Doto dan tema terang/gelap. Ikon pencarian diperbarui menjadi dot-matrix pada v0.1.314. Keduanya adalah bagian dari versi lama; desain kini memakai Nunito dan ikon garis. Preview dan Android memuat HTML, CSS, font dan token yang sama; ukuran ikon 18 CSS px, dan kontrol 48 CSS px sebelum zoom preview. Daftar masih kosong: teks dapat diketik atau dihapus, tetapi belum mencari aplikasi atau menampilkan hasil. Modul dan data tersimpan tetap ada. Di preview tombol Escape dan tab Homescreen dapat digunakan untuk kembali; di Android gunakan Back sistem. Tampilan dan keyboard Android pada perangkat fisik belum diverifikasi.

## Reset daftar Super App v0.1.312

Pada v0.1.312 daftar Super App dikosongkan sebagai titik awal pembangunan ulang: header, daftar, pencarian, dock dan tombol suara saat itu tidak ditampilkan. Search bar ditambahkan kembali pada v0.1.313 dan switch Super App / App Drawer pada v0.1.315; daftar modul masih belum ditampilkan. Modul, urutan, favorit, pintasan, serta data yang tersimpan tidak dihapus. Modul lain dan Home tidak direset. Gunakan tombol Back Android atau geser dari tepi kanan untuk kembali; di preview gunakan Escape atau tab Homescreen. Gunakan switch untuk membuka App Drawer dari daftar kosong.

Tampilan daftar yang dibangun ulang menggunakan `preview/super-app.html` dan `preview/super-app.css` yang sama di preview dan WebView Android; `tools/prepare_super_assets.py` menyalin aset langsung saat build. Warna terang/gelap mengikuti token tema. Aset WebView lokal dibatasi pada daftar file tersebut, tanpa JavaScript atau akses jaringan. Ini baru berlaku untuk **daftar kosong**, bukan seluruh modul; ukuran dan rendering di perangkat belum diverifikasi. Pengujian lama yang mensyaratkan tombol atau dock daftar Super App tidak berlaku selama reset; pengujian layar kosong ada di `tests/test-super-rebuild.py` dan `tests/preview-super-rebuild-browser.mjs`.

## Sumber bersama tema preview dan Android v0.1.311

Warna netral, gradasi, dan warna bayangan tema terang/gelap kini bersumber dari `design/theme.json`. Server preview dan build Android menjalankan `python3 tools/generate_theme.py`, yang menghasilkan `preview/theme-tokens.css` dan `SharedThemeTokens.java`; `python3 tools/generate_theme.py --check` memeriksa apakah hasilnya mutakhir. Ubah nilai di JSON, bukan file hasil generasi. Preview diperbarui ketika halaman dimuat ulang; Android mengikuti setelah APK dibangun dan dipasang ulang.

**Batas saat ini:** ini baru menyatukan nilai warna tersebut. Di luar daftar Super App kosong, HUD, ukuran, font, tata letak, animasi, serta fungsi preview dan Android masih menggunakan implementasi yang berbeda dan belum otomatis tersinkronisasi. Preview web bukan emulator Android, sehingga hasil di perangkat belum dapat dijamin identik. Pengujian tampilan Android sebenarnya memerlukan emulator/perangkat Android yang terhubung; lingkungan build saat ini belum menyediakannya. Editor tetap khusus preview; Game Android tetap terpisah.

## Penyelarasan permukaan Android dan preview v0.1.310

Warna gradasi dan pasangan bayangan terang/gelap permukaan netral Android diselaraskan dengan preview. Pada Android 9 ke atas, bayangan tombol dapat meluas melewati batas view tanpa terpotong pada kontainer biasa; konten gulir tetap dibatasi viewport. Android 8 memakai jalur software yang menjaga bayangan di dalam batas view sehingga bisa terlihat lebih pendek. Ukuran area sentuh, ikon, serta bentuk dan warna khusus (misalnya label kalender dan catatan) tetap dipertahankan. Perbandingan visual aktual di GT 30 Pro masih diperlukan karena perbedaan renderer, kerapatan layar, dan profil warna perangkat.

## Efek cekung Android v0.1.309

Permukaan cekung Android diperjelas dengan bayangan dalam di sisi atas dan kiri serta sorotan dalam di sisi bawah dan kanan. Efek ini mengikuti tema terang/gelap dan tetap berada di dalam tombol; ukuran, ikon, bagian tengah, warna penanda kalender, dan tata letak tidak berubah. Tombol suara dan tampilan Homescreen tetap terpisah. Pada v0.1.310 efek ini diselaraskan kembali dengan warna dan bayangan inset preview. Tampilan pada perangkat fisik masih perlu diperiksa.

## Neumorphism seluruh modul v0.1.308

Palet dan permukaan neumorphism yang diperkenalkan di Super App dan Cuaca juga dipakai oleh Jam, Kalender, Catatan, Jadwal Mengajar, App Drawer, serta Setelan launcher dalam tema terang dan gelap. Tata letak dan fungsi kedua tema tetap sama; warna, bayangan dan kontras menyesuaikan tema. Tanggal terpilih tetap cekung, hari ini lebih gelap, dan warna penanda acara/catatan/jadwal tetap memiliki arti. Homescreen mempertahankan wallpaper dan tampilannya, tombol suara mempertahankan bentuknya, dan Editor Game di preview tetap terpisah. Dialog dan pengaturan milik sistem atau aplikasi pihak ketiga tetap menggunakan tampilan masing-masing. Tampilan perangkat fisik masih perlu diuji.

## Uji gaya Super App dan Cuaca v0.1.307

Super App dan Cuaca pada versi tersebut mencoba neumorphism yang lebih mudah dibaca: permukaan lebih jelas, bayangan terang dan gelap yang lebih kuat, serta tombol cekung saat ditekan atau aktif. Tema gelap memakai abu-abu arang, sedangkan tema terang tetap netral; font dan ikon dot-matrix ketika itu tidak diganti, tetapi kemudian sudah seluruhnya dimigrasikan ke Nunito dan ikon garis. Data cuaca contoh di preview tetap hanya simulasi. Pada v0.1.307 halaman lain belum dialihkan; perluasannya dijelaskan pada bagian v0.1.308 di atas.

## Pengurutan dan pintasan Super App v0.1.299

Tombol daftar di header memilih **Abjad** atau **Favorit · paling sering dibuka**; nilai yang sama diurutkan abjad. Hitungan bersifat lokal, hanya berdasarkan pembukaan melalui launcher ini (termasuk modul bawaan dan aplikasi yang dibuka lewat laci atau pintasan), bukan riwayat penggunaan perangkat. Pilihan urutan dan hitungan bertahan setelah aplikasi ditutup. Mengatur ulang hitungan di App Drawer juga mengatur ulang frekuensi Super App.

Tekan dan tahan area kosong di bawah atau di dalam grid Super App untuk membuka menu **Tambah aplikasi**, **Edit nama pintasan**, dan **Hapus pintasan**. Edit mengubah nama pintasan saja; kosongkan nama untuk memakai nama asli. Hapus hanya menghapus pintasan, bukan aplikasi atau datanya. Pintasan modul bawaan tetap ada. Ikon roda gigi dock Super App membuka setelan launcher; roda gigi di dock App Drawer tetap membuka pengaturan perangkat. Preview hanya menyimulasikan aplikasi contoh dan menyimpan data secara terpisah di browser.

## App Drawer dan transisi v0.1.298

Header App Drawer mengikuti Super App: tombol kembali, tombol ikon aplikasi, pencarian, favorit, dan pengurutan. Dock yang sama menyediakan Super App, App Drawer, dan pengaturan perangkat. Perpindahan dua arah memakai geser dan fade singkat; gerakan dinonaktifkan saat animasi sistem dimatikan. Editor preview memiliki simulasi kontrol suara; perintah tetap terbatas pada navigasi preview. Shortcut Android bernama Game kini menyediakan tombol suara; konten Android yang tersedia saat ini masih berupa layar kosong, belum ada game yang dapat dimainkan.

## Ikon, panel suara, dan Jam Dunia v0.1.296

Textbox suara kembali sejajar dengan tombol suara dan boleh menutupi dock, tanpa menyembunyikan dock. Shortcut game dan ikon bawaan launcher, termasuk notifikasi serta lambang aplikasi, pada versi itu memakai tema dot-matrix; kini semuanya memakai ikon garis membulat. Ikon aplikasi pihak ketiga tetap menggunakan gambar aslinya. Jam Dunia kembali memakai tanggal singkat sesuai zona waktu kota; nama kota berada di tengah vertikal dan tetap dapat membungkus jika panjang.

## Dock, ikon, dan animasi v0.1.295

Grid tetap enam kolom; shortcut Editor Kebun yang sudah ada di Android kini juga terlihat di preview. Bingkai luar dock dihapus, tombolnya diberi jarak, dan ikon ditengah serta diskalakan terhadap pelat. Dock tetap aktif saat panel suara terbuka; teks ditempatkan di atasnya dan tumbuh ke atas. Gerak roda waktu, navigasi dan ekspansi kalender, serta respons gelombang suara diperhalus dan tetap menghormati pengurangan gerakan.

## Super App, Jam Dunia, dan suara v0.1.294

Grid Super App menggunakan enam kolom, dengan tepi dan jarak pelat disejajarkan dengan header. Ikon centang dan silang suara pada versi itu menggunakan dot-matrix hijau/merah di atas tombol berwarna normal; kini keduanya merupakan ikon garis berwarna. Animasi panel dan teks dibuat lebih halus, termasuk penutupan terbalik dan pengurangan gerakan. Nama kota diperbesar dan tanggal menggunakan hari serta bulan lengkap dalam zona waktu kota; baris dapat bertambah tinggi jika teks memanjang.

## Dock, ikon, dan suara v0.1.293

Dock Super App membuka Super App, daftar aplikasi perangkat, dan pengaturan sistem Android. Di preview, pengaturan perangkat hanya disimulasikan. Ikon aplikasi menggunakan bidang persegi; ketentuan untuk ikon berikutnya dijelaskan di `ICON_GUIDELINES.md`. Pada panel suara, centang dan silang berwarna hijau dan merah lembut, sedangkan gelombang bergerak mengikuti tingkat audio yang tersedia dan diam tanpa suara. Preview memerlukan dukungan mikrofon dan pengenalan suara browser untuk animasi tingkat audio; saat tidak tersedia atau izin ditolak, gelombang tetap diam. Preview hanya menganalisis tingkat audio secara lokal dan tidak merekamnya; layanan pengenalan browser mungkin mengirim audio ke penyedia.

## Tata letak v0.1.292

Super App menampilkan tujuh kolom; ukuran pelat dapat mengecil pada layar sempit agar kolom tetap muat. Kotak transkrip menyamakan jarak tepi kiri layar dengan jarak tepi kanan tombol suara, selama tersedia ruang; pada tombol beranda yang berada di tengah atau layar sangat sempit, lebar minimum kotak dipertahankan. Pada Jam, tombol fitur pertama sejajar dengan bingkai HUD dan dipisahkan oleh jarak yang seragam; tombol suara memakai gaya yang sama dengan halaman aplikasi lain.

## Tata letak dan suara v0.1.291

Pelat Super App disamakan dengan tombol kembali sambil mempertahankan enam kolom dan area sentuh. Bingkai HUD dan tombol judul Jam Dunia disejajarkan. Panel suara menutup dengan animasi kebalikan dari pembukaannya, dan mengikuti pengaturan pengurangan animasi.

Preview dapat menggunakan pengenalan suara browser pada HTTPS dan browser yang mendukung. Browser meminta izin mikrofon dan dapat mengirim audio ke penyedia pengenalan. Hanya perintah navigasi yang didukung pada preview dan hanya dijalankan setelah centang. Voice typing dan chatbot tidak tersedia; tidak ada editor manual di mulut.

## Tata letak dan suara v0.1.290

Kotak transkrip terbuka dari kanan ke kiri dan menutup ke arah sebaliknya, mengikuti pengaturan pengurangan animasi. Pelat aplikasi pertama di Super App sejajar dengan pelat tombol kembali, tanpa mengubah ukuran grid.

## Panel suara v0.1.289

Panel suara menyediakan centang untuk menyetujui dan silang untuk membatalkan ucapan, dengan gelombang dan kotak teks yang bertambah tinggi. Mode tahan menghentikan perekaman saat dilepas tetapi menunggu keputusan pengguna.

## Suara v0.1.288

Tombol suara mendukung ketuk untuk tetap aktif dan tahan untuk berbicara; untuk sementara hanya voice command yang diproses. Kotak di sebelah kiri menampilkan hasil pengenalan sementara/akhir tanpa menyimpannya.

## Kalender v0.1.287

Ukuran tombol info sama dengan tombol kembali. Tampilan minggu terbuka menjadi bulan dengan kemunculan baris minggu bertahap; minggu sebelumnya ditata di atas setelah minggu berikutnya, agar urutan akhir tetap kronologis. Animasi dinonaktifkan saat pengurangan animasi sistem aktif.

## Super App v0.1.286

Garis bingkai dekoratif di tombol Super App dan aplikasi bawaannya dihilangkan, sementara bayangan, keadaan terpilih, indikator fokus keyboard, dan penanda kalender tetap tersedia. Editor Kebun tidak diubah.

## Kalender v0.1.285

Tombol info dan tombol tampilan bulan memakai permukaan cembung tanpa garis bingkai seperti tanggal, dengan area sentuh Android tetap 48 dp. Penanda libur dan acara tetap ada.

## Kalender v0.1.284

Ukuran visual tanggal hari ini diselaraskan dengan tombol tanggal lain. Tombol info berada di kanan header dan menampilkan keterangan di atas kalender; daftar di dalam panel dapat digulir dan pembaruan data libur tetap tersedia.

## Kalender v0.1.283

Tanggal hari ini memakai permukaan cekung dan warna netral, termasuk saat dipilih. Warna akhir pekan dan penanda libur tetap berlaku.

## Kalender v0.1.282

Tanggal pada kalender memiliki jarak horizontal dan vertikal serta permukaan cembung, termasuk tanggal lain yang dipilih; tanggal hari ini sekarang cekung. Penanda libur dan acara tetap terlihat; kalender enam baris tetap muat pada preview tanpa menggulir untuk melihat tanggal. Perilaku pada perangkat fisik masih perlu diperiksa.

## Editor Kebun v0.1.281

Editor dikosongkan untuk dibuat ulang: hanya bingkai HP, layar kosong, dan lubang kamera yang tersisa. Rancangan lama di penyimpanan lokal dihapus saat preview dimuat atau Editor Kebun Android dibuka; keduanya memiliki penyimpanan terpisah. Jika gagal, peringatan ditampilkan. Berkas JSON yang sudah diekspor, cadangan, dan data di perangkat lain tidak terhapus otomatis. Belum ada fitur isometrik baru. Lihat `preview/FARM_EDITOR.md`.

Bagian berikut menjelaskan versi lama dan tidak berlaku untuk editor saat ini.

## Editor Kebun v0.1.280 (sebelumnya)

Tile rumput, batu, tanah dan pasir tersedia; satu tingkat elevasi adalah setengah lebar petak (128 world px). Pohon, rumah dan tanaman sementara dihapus dari palet dan rancangan tersimpan saat rancangan lama dibuka. Impor JSON lama juga menghapus objek tersebut; berkas JSON asal tidak diubah. Aturan tanaman tetap tersimpan untuk penggunaan mendatang, tetapi tanam/siram/panen sementara tidak tersedia. Mode uji berjalan tetap tersedia.

## Editor Kebun v0.1.279

Editor Kebun tersedia sebagai modul keenam di Super App. Editor 2.5D lokal ini memiliki peta 100 × 100, palet warna e-paper, objek yang dapat digeser dan diubah ukurannya, elevasi, tangga, aturan tanaman, serta simulasi bermain terpisah. Geser peta dengan dua jari; ikon geser pada toolbar khusus untuk memindahkan objek. Simpan rancangan di perangkat atau gunakan pemilih dokumen Android untuk impor/ekspor JSON. Rancangan yang tersimpan di browser preview tidak otomatis berpindah ke aplikasi: ekspor JSON dari preview lalu impor di perangkat. Tidak memerlukan koneksi jaringan; pengujian fisik pada GT 30 Pro masih diperlukan.

## Desain aplikasi bawaan

Jam, Kalender, Cuaca, Super App, dan laci aplikasi memakai palet dan kontrol
yang sama. Pilihan tema pada halaman-halaman tersebut berlaku bersama; default
mengikuti perangkat. Palet indikator homescreen mengikuti mode sistem secara terpisah.
Aplikasi pihak ketiga tetap menggunakan desainnya sendiri. Panduan untuk
aplikasi bawaan baru tersedia di `docs/app-ui.md`.

## Fitur v0.1

- **Homescreen minimalis** — wallpaper render GT 30 Pro dengan jam, tanggal,
  baterai, animasi jalur dan ikon cuaca dengan suhu (sesuai preview), tanpa lapisan kaca atau efek pantulan.
  Warna indikator mengikuti mode terang/gelap; ikon non-gunmetal memakai amber (#FFCD6A).
  Jam digeser naik 2.182 piksel dan ke kanan 750 piksel gambar, serta diperbesar 14% dari ukuran awal. Menit digeser 1 px ke kiri dan atas; garis gunmetal dengan pulsa cahaya yang bergerak.
  Angka indikator baterai lama di sebelah kanan disembunyikan; ikon pengisian tetap di bawah dan informasi baterai tersedia pada label dua kolom.
- **Info baterai homescreen** — label dua kolom tanpa judul atau latar memakai font Nunito tebal dan nama item berwarna amber seperti ikon, digeser naik 97 piksel CSS dan ke kiri 5 piksel CSS, dengan kolom kedua 25 piksel CSS ke kiri dari posisi semula, dan menampilkan level, status, sumber daya, kondisi yang dilaporkan Android, suhu, tegangan, arus saat ini/rata-rata, muatan dan energi tersisa, siklus, teknologi, keberadaan baterai, status baterai rendah, dan perkiraan waktu hingga penuh. Data diperbarui selama homescreen terbuka; arus/energi diperiksa kembali setiap 15 detik. Angka muatan adalah **sisa**, bukan kapasitas desain atau kapasitas maksimum; kondisi “Baik” bukan persentase kesehatan baterai. Estimasi penuh berasal dari Android, bukan hasil perhitungan launcher. Tidak semua perangkat/versi Android melaporkan semua nilai; yang tidak tersedia ditampilkan sebagai “Tidak tersedia”. Arus bertanda mengikuti laporan perangkat dan dapat bervariasi. Preview memakai data **simulasi** dan tidak membaca baterai perangkat.
- **Akses via gesture** — swipe ke atas dari mana saja di homescreen = Super App; swipe ke atas dengan dua jari bersamaan membuka daftar aplikasi; swipe ke bawah di kiri = panel notifikasi, di kanan = panel kontrol Android; double-tap pada area kosong homescreen mengunci layar;
  long-press = menu pintasan (Super App / Semua Aplikasi / Setelan). Panel sistem menggunakan API Android non-publik: versi Android atau produsen tertentu dapat memblokirnya; jika gagal, geser dari tepi atas layar. Preview hanya menyimulasikan panel dan kunci layar. Kunci layar memerlukan persetujuan admin perangkat Android; izin dapat dicabut di Setelan. Pada beberapa perangkat, penguncian administratif dapat mewajibkan PIN saat membuka kembali.
- **App Drawer** — daftar semua aplikasi terpasang + pencarian real-time.
- **Super App** — grid enam kolom untuk aplikasi bawaan dan pintasan pilihan, diurutkan abjad dari kiri ke kanan pada setiap baris. Pengaturan urutan manual lama tidak lagi digunakan.
  Tanggal di homescreen dapat diketuk untuk langsung membuka Kalender; tombol
  kembali mengembalikan ke homescreen. Kalender memakai font Nunito; tema dapat
  dipilih lewat ikon titik: Sistem (layar berhuruf A, default mengikuti perangkat),
  Terang (matahari), atau Gelap (lingkaran). Ketuk tanggal untuk melihat detail
  libur dan memilih tanggal acara baru; tombol tambah di kanan bulan membuat acara.
  Agenda mingguan menampilkan seluruh acara dan libur/peringatan Senin–Minggu
  yang terlihat, termasuk yang sudah lewat. Libur/peringatan berada di atas acara;
  acara pribadi diurutkan menurut tanggal dan waktu. Nama yang terpotong bergerak
  otomatis, kecuali animasi dikurangi/dimatikan; ketuk acara untuk rincian lengkap. Agenda bulanan hanya menampilkan acara serta libur/peringatan hari ini,
  walaupun bulan lain dipilih; detail libur tanggal terpilih tetap terlihat. Kalender
  terbuka satu minggu, panah bawah membuka tampilan bulan; swipe pada kisi
  berpindah minggu atau bulan sesuai tampilan. Ketuk label bulan atau ikon kalender
  di dalamnya untuk kembali ke hari ini; tekan lama label untuk navigasi tanpa swipe
  (di preview juga bisa memakai Shift+F10 atau menu konteks).
  Tanggal berbentuk squircle: angka merah menandai libur nasional dan akhir pekan,
  kuning menandai peringatan, dan garis jingga menandai acara. Jika libur dan
  peringatan bertepatan, angka merah dan rincian keduanya tetap tersedia. Tahun berada di sebelah tombol kembali;
  informasi tambahan tersedia lewat ikon **Info kalender**.
  Data libur terkurasi dari GitHub diperiksa setiap kali kalender dibuka (permintaan
  bersamaan digabung); jika offline atau terbatas, data terakhir/bawaan dipakai.
  Sumber diperbarui manual, bukan verifikasi otomatis pemerintah. Acara disimpan
  secara lokal tanpa sinkronisasi atau cadangan; form mencakup jenis, tanggal dan
  waktu mulai/selesai (maksimum 366 hari), pengulangan dan pengingat perangkat.
  Pengulangan khusus adalah setiap 1–999 hari, minggu, bulan atau tahun; tanggal
  yang tidak ada pada bulan/tahun berikutnya memakai hari terakhir bulan tersebut,
  dan kembali ke tanggal semula jika ada. Penghapusan menghapus seluruh rangkaian.
  Pengingat Android mendukung saat mulai, 10 menit, 1 jam, 1 hari sebelumnya,
  atau 1–999 menit, jam, atau hari sesuai pilihan;
  memerlukan izin notifikasi, dan dapat terlambat tanpa izin alarm tepat waktu.
  Pengingat dilewatkan jika waktunya sudah lewat dan dijadwalkan kembali setelah
  restart atau perubahan waktu/zona. Android dapat membatasi pengingat, misalnya
  setelah aplikasi dihentikan paksa. Preview browser tidak mengirim notifikasi;
  email tidak didukung. Acara lama tetap dapat ditampilkan dan dihapus.
- **Launcher penuh** — muncul di pemilih Home (tombol Home membuka launcher ini).

## Struktur proyek

```
app/src/main/          sumber aplikasi (Java + resource XML, tanpa dependensi eksternal)
app/src/main/assets/   wallpaper default
tools/                 skrip build lokal (tanpa Gradle) + generator ikon
preview/               mockup web proporsional Infinix GT 30 Pro (diskusi desain)
.github/workflows/     CI build APK di GitHub Actions
```

## Unduh APK

APK siap pakai tersedia di folder [`apk/`](apk/) di repo ini
(mis. `apk/v0.1.0/GT30PROLauncher-v0.1.0-release.apk`) — unduh langsung dari
HP lewat GitHub. Rilis GitHub (`Releases`) otomatis berisi APK saat build CI
dijalankan dengan tag `v*`.

## Build

### Di GitHub (CI)
Push tag `v*` (mis. `v0.1.0`) atau jalankan workflow **Build APK** manual
(*Actions → Build APK → Run workflow*). Artifact `gt30pro-launcher-apks`
berisi APK debug & release. Tag `v*` otomatis membuat GitHub Release.

### Lokal (tanpa Android SDK/Gradle)
```bash
bash tools/bootstrap_toolchain.sh   # sekali jalan: aapt2, d8, JDK, android.jar
python3 tools/gen_icons.py          # opsional: regenerate ikon
bash tools/build_local.sh           # hasil: dist/*.apk
```
Pipeline: `aapt2 compile/link → javac → d8 → signing v1+v2+v3 → verifikasi`.

## Signing

- **Debug** — keystore debug standar (`~/.android/debug.keystore`).
- **Release** — `~/.android/gt30pro-release.keystore` (otomatis dibuat untuk
  build). ⚠️ **Ganti dengan keystore milik Anda sendiri** sebelum rilis ke
  Play Store — keystore saat ini hanya untuk sideloading.

## Stack

Java (source/target 8) + framework Android (tanpa androidx) — dipilih agar bisa
dibuild mandiri tanpa dependensi eksternal (aapt2 + javac + d8 + signing v1/v2/v3
semuanya dari toolchain ringan). Arsitektur disiapkan untuk dimigrasi ke
Kotlin + Jetpack Compose saat pengembangan penuh.

## Desain

Mengikuti mockup `preview/index.html` (proporsi perkiraan perangkat; ukuran fisik belum dikalibrasi):
tema gelap `#0A0C0F` dengan aksen oranye `#F7A23B` (nuansa Dark Flare).

## Cuaca berbasis lokasi

Ketuk ikon cuaca di homescreen atau di grid Super App untuk membuka halaman
prakiraan: cuaca dan suhu saat ini, prakiraan 24 jam
dan 7 hari, peluang hujan, suhu terasa, kelembapan, angin, tekanan udara, serta
matahari terbit dan terbenam. Halaman berlatar langit; ketuk ikon perbarui di kanan
judul CUACA untuk meminta izin atau menyegarkan data. Radar, kualitas udara dan notifikasi
cuaca belum tersedia.
Jika ikon homescreen sulit terlihat, tekan lama area kosong homescreen lalu
pilih **Aktifkan / perbarui cuaca**.
Aplikasi meminta izin **lokasi perkiraan** dan memakai penyedia lokasi jaringan;
koordinat dibulatkan ke dua desimal dan dikirim via HTTPS ke Open-Meteo untuk
suhu, kondisi dan prakiraan cuaca. Setelah persetujuan, Android juga memakai
layanan geocoding perangkat untuk mencari nama kota/daerah dari koordinat yang
sama; penyedia layanan tersebut bergantung pada perangkat. Jika tidak disetujui
atau tidak tersedia, koordinat dua desimal ditampilkan. Browser preview menampilkan
koordinat perkiraan tanpa mencari nama kota. Nama dan koordinat lokasi tidak
disimpan, dan tidak ada pelacakan latar belakang. Selama halaman aktif, data diperiksa paling sering setiap 30 menit;
ketuk ikon untuk memperbarui manual. Cache suhu/kondisi terakhir disimpan lokal,
tidak dibackup, dan hanya ditampilkan hingga dua jam. Tanpa izin, lokasi, atau
koneksi, tampilan menunjukkan `--°` (atau data terakhir yang masih berlaku,
yang dapat berasal dari lokasi sebelumnya).
Izin dapat dicabut melalui setelan Android. Preview browser juga meminta izin
setelah ikon diketuk, dan memerlukan HTTPS, geolocation dan akses Open-Meteo;
nilai awal `--°` bukan simulasi suhu nyata. Sebelum data diterima, gambar awan dan matahari adalah ikon umum, bukan kondisi cuaca aktual.

## Jadwal Mengajar

Buka Jadwal Mengajar dari ikon di grid Super App. Tabel memiliki kolom Senin–Jumat;
dua belas baris jam tersedia sebagai awal, termasuk Istirahat 09.45–10.30 dan
ISHOMA 11.50–12.50. Ketuk jam untuk mengubahnya atau menambahkan jam lain (format 24 jam).
Ketuk jam untuk mengubah atau menghapus baris; menghapus baris juga menghapus
semua jadwal di dalamnya. Jam harus berakhir pada hari yang sama dan tidak boleh
bertumpang tindih; urutan otomatis menurut jam mulai. Ketuk sel untuk memasukkan
kelas/catatan dan pelajaran/kegiatan; gunakan ikon tempat sampah untuk menghapus isi.
Warna background dapat dipilih per jadwal. Warna otomatis sama untuk pasangan kelas dan
pelajaran yang sama; warna manual pertama untuk pasangan tersebut dalam urutan
tabel menjadi acuannya. Warna manual lain tetap dapat berbeda.
Tabel menyesuaikan layar agar 12 baris dan lima hari terlihat bersamaan; layar
kecil atau baris tambahan dapat memerlukan gulir vertikal. Nama baris seperti
Istirahat dapat diubah lewat jam; kosongkan namanya untuk mengisi tiap hari.
Baris yang sudah tersimpan dipertahankan: baris bawaan yang bertabrakan tidak
ditambahkan. Jadwal berulang setiap minggu,
disimpan lokal pada perangkat, tidak tersinkron ke kalender dan tidak mengirim
pengingat. Preview menggunakan penyimpanan browser yang terpisah.

### Perintah suara (Android)

Pada beranda dan aplikasi bawaan, termasuk Editor Kebun, tombol suara membuka panel **voice command**. Ucapan ditampilkan dalam kotak di kiri; tombol centang menghentikan perekaman lalu menyetujui perintah, sedangkan silang membatalkan dan menghapusnya. Perintah tidak dijalankan sebelum disetujui. Voice typing akan dibuat sebagai aplikasi keyboard terpisah di Super App. Untuk berbicara sementara, tahan tombol hingga aktif lalu lepaskan: mikrofon berhenti dan panel tetap terbuka untuk persetujuan atau pembatalan.

Bidang teks cekung sedikit lebih tinggi dan lebih lebar daripada panel suara sehingga tombol berada di dalamnya; tombol suara dan silang cembung tanpa underlay cekung. Jarak sisi luar panel teks ke tombol sama dengan jarak tepi atas panel ke centang; pada tombol di tepi kiri atau panel yang membuka ke bawah, susunannya dicerminkan. Bila dekat tepi layar, jaraknya mengecil agar tetap muat. Tombol suara, centang, dan silang memiliki ukuran bidang yang sama. Setelah panel suara selesai membuka, bidang teks melebar ke kiri; bila tombol berada di sisi kiri layar, bidang membuka ke kanan agar tetap terlihat. Saat silang ditekan, mikrofon berhenti, bidang teks menyempit, lalu panel suara menyempit kembali ke tombol. Kepala robot melayang di luar, tepat di atas panel teks setelah animasi pembukaan selesai, lalu menghilang saat panel ditutup. Perspektif, bayangan, gerak melayang/goyangan kepala dan kedipan bergantian memberi ilusi tiga dimensi pada gambar 2D; animasi idle dinonaktifkan oleh pengaturan reduced motion sistem. Jika ruang di atas tidak cukup, robot berpindah ke bawah panel; jika ruang di kedua sisi terbatas, ukurannya menyesuaikan. Teks panjang tetap dapat digulir. Animasi mengikuti pengaturan pengurangan animasi sistem.

Untuk memindahkan tombol di halaman launcher, ketuk sekali, ketuk lagi dan tahan, lalu seret ke salah satu dari empat tepi. Ketukan pertama ditunda agar tidak menyalakan mikrofon saat memindahkan; posisi disimpan setelah seret selesai. Pada Android, tindakan aksesibilitas tombol menyediakan pemindahan ke setiap tepi; pada preview gunakan Alt dan tombol panah. Panel membuka ke arah dalam ketika tombol berada dekat tepi. Fitur pada Android belum diverifikasi di perangkat fisik.

Di Setelan, aktifkan **Tombol suara di atas aplikasi lain** untuk menampilkan tombol saat launcher tidak terlihat. Android meminta izin tampil di atas aplikasi lain dan notifikasi; setelah memberi izin, kembali dan aktifkan sakelar lagi. Notifikasi overlay memiliki tindakan **Sembunyikan tombol**. Overlay tidak menyalakan mikrofon: ketuk membuka panel suara di activity sementara yang terlihat; tahan setelah izin suara diberikan untuk berbicara, lalu lepaskan dan setujui atau batalkan. Panel menutupi aplikasi sebelumnya, dan tidak membaca layar maupun menjalankan perintah tanpa persetujuan. Tombol disembunyikan di launcher dan saat layar terkunci, serta tidak otomatis dimulai ulang setelah proses berhenti; hidupkan lagi di Setelan. Pencabutan izin atau penonaktifan notifikasi menghentikan overlay saat terdeteksi. Android atau aplikasi lain dapat membatasi tampilnya overlay, dan perilaku bergantung perangkat; izin, gestur, notifikasi, dan layar kunci belum diuji pada perangkat/emulator.

Untuk penggunaan pertama, ketuk untuk menyetujui dan memberikan izin mikrofon dan notifikasi; aktifkan notifikasi launcher agar tombol **Hentikan** tersedia. Setelah izin diberikan, mode tahan dapat digunakan. Tombol dan kotak transkrip juga tersedia di formulir acara Kalender. Hasil sementara bergantung pada penyedia pengenalan. Hasil final yang belum tersedia tidak dijalankan; ucapan lebih dari 1.500 karakter harus dibagi. Transkrip tidak disimpan dan dibuang ketika meninggalkan halaman atau formulir. Pengenalan dapat memerlukan jaringan dan suara dapat dikirim ke penyedia perangkat.

Tombol volume naik dua kali dan tombol Setelan **Mulai voice command** menjalankan mode perintah secara langsung, tanpa panel persetujuan. Tekanan volume pertama tetap dapat mengubah volume.

Preview browser menampilkan simulasi panel perintah. Browser yang mendukung dapat meminta izin mikrofon dan mengirim suara ke layanan pengenalannya; navigasi yang disetujui hanya berjalan di preview, bukan di APK Android.

- Mode perintah: perintah langsung diucapkan **tanpa kata pemicu**, misalnya “buka kalender”, “buka jadwal mengajar”, “buka timer”, “buka alarm”, “buka jam dunia”, “buka stopwatch”, “buka cuaca”, “buka super app”, “buka semua aplikasi”, atau “buka beranda”. Awalan “yo” masih diterima untuk kompatibilitas, misalnya “yo buka kalender”, tetapi tidak wajib. Di Kalender: “tambah acara”, “hari ini”, “minggu berikutnya/sebelumnya” atau “bulan berikutnya/sebelumnya” mengikuti tampilan. Di Jam: “tambah alarm”, “mulai stopwatch”, “jeda stopwatch”, “catat lap”. “Selesai” atau “berhenti mendengarkan” menghentikan mode perintah. “Set alarm” membuka editor alarm dan “set timer” membuka pengaturan timer; isi waktu/durasi dan tekan simpan/mulai sendiri. Perintah dengan waktu atau durasi yang disebutkan belum dipahami. Perintah yang tidak dikenal ditolak setelah pemeriksaan; tidak ada perintah hapus/simpan otomatis.
- Jawaban suara Kalender membaca acara lokal minggu ini (Senin–Minggu, termasuk acara yang sudah lewat dan pengulangan); maksimal lima acara dibacakan, sisanya ditunjukkan jumlahnya. Jawaban hanya dibacakan saat launcher di depan dan perangkat tidak terkunci; saat di latar belakang ketuk notifikasi, lalu tanyakan lagi. Pasang suara **Bahasa Indonesia offline** pada mesin text-to-speech Android. Launcher memilih suara yang ditandai offline oleh mesin; gunakan mesin yang dipercaya. Pengenalan suara ditunda saat jawaban dibacakan dan dilanjutkan sesudahnya. Jika suara offline tidak tersedia, tampil pesan kesalahan, bukan jawaban palsu.

Menu **Setelan** di Super App menyediakan pilihan launcher, lampu jalur, tautan izin aplikasi dan text-to-speech Android, serta tombol mulai/hentikan voice command. Perintah diucapkan langsung tanpa kata pemicu; pengaturan kata pemicu telah dihapus. Pengenalan khusus suara pemilik belum tersedia; suara orang lain dapat memicu perintah. Chatbot, runtime AI lokal, dan unduhan model telah dihapus.

Fitur di atas menggunakan aturan perintah dan data Kalender lokal, **bukan AI generatif**. Tidak ada pemahaman pertanyaan bebas atau pembacaan layar umum. Meskipun jawaban memilih suara TTS yang ditandai offline, pengenalan suara Android dapat menggunakan jaringan dan mengirim audio ke penyedianya.

Layanan mikrofon mencoba melanjutkan pengenalan di latar belakang dan menampilkan notifikasi dengan tombol berhenti. Ini **bukan jaminan mendengar terus-menerus**: penyedia suara Android tidak dirancang untuk pengenalan tanpa batas, dapat memerlukan internet, berbunyi, gagal, dibatasi sistem, atau dihentikan saat mikrofon tidak tersedia; kesalahan berulang menghentikan layanan. Suara dapat dikirim ke penyedia pengenalan perangkat. Tidak ada restart otomatis setelah layanan dihentikan sistem/reboot. Perintah membuka halaman saat di latar belakang memerlukan ketukan notifikasi, bukan membuka halaman diam-diam. Tombol volume tidak dapat dijamin ditangkap di aplikasi lain atau layar terkunci. Perubahan data seperti penyimpanan dan penghapusan tetap memerlukan tindakan pengguna.

### Tampilan v0.1.211
Informasi baterai dan perangkat tampil langsung di homescreen; properti yang tidak dilaporkan Android ditulis `-`. CPU memakai nama SoC jika tersedia, atau ABI yang diberi label sebagai fallback. Angka di preview hanyalah simulasi. Di aplikasi bawaan, kontrol suara berada pada tombol mengambang kanan bawah; tombol homescreen tetap di tempatnya. Kalender mingguan dapat ditarik ke bawah untuk membuka bulan. Transisi kalender dan indikator fitur Jam mengikuti pengaturan animasi sistem; gaya kaca Android menggunakan transparansi dan gradien, bukan blur konten layar.

### Penyesuaian v0.1.212
Menit homescreen bergeser 1 px ke kanan, panel informasi turun 50 px, dan tombol suara mengambang di aplikasi bergeser 10 px ke kiri dan ke atas (berdasarkan skala preview). Ikon daftar modul Super App kembali tanpa latar kaca; kontrol di dalam aplikasi tetap bergaya kaca.

### Penyesuaian v0.1.213
Suhu homescreen diturunkan 8 px dan label informasi dinaikkan 25 px (berdasarkan skala preview). Titik pemisah dipusatkan di antara jam dan menit dan memudar hilang-muncul berurutan; animasi berhenti jika animasi sistem dinonaktifkan. Tombol kembali dan tema tidak lagi bergaya kaca.

### Penyesuaian v0.1.214
Titik pembatas dinaikkan 0,5 px (berdasarkan skala preview). Titik muncul satu per satu dan tetap terlihat; setelah titik kelima memudar, semuanya menghilang dan siklus berulang. Nama perangkat di preview adalah contoh GT30Pro; pada Android nama tetap berasal dari perangkat.

### Penyesuaian v0.1.215
Label informasi homescreen diturunkan 10 px berdasarkan skala preview; posisi dan ukuran elemen lainnya tetap.

### Penyesuaian v0.1.216
Angka jam dan menit digeser 0,5 px ke kanan tanpa memindahkan titik. Setelah titik terakhir memudar, titik pertama langsung memulai siklus berikutnya. Informasi perangkat disusun: perangkat, Android, RAM, penyimpanan di kiri; CPU dan CPU core di kanan.

### Penyesuaian v0.1.217
Label informasi homescreen diturunkan 20 px berdasarkan skala preview; posisi elemen lainnya tetap.

### Catatan v0.1.218
Super App memiliki aplikasi **Catatan**; lihat fitur dan batasan terkini pada bagian v0.1.221. Di Android catatan disimpan di basis data privat perangkat tanpa sinkronisasi dan dikecualikan dari backup Android; menghapus aplikasi menghapus catatan. Preview menyimpan data terpisah di penyimpanan browser, bukan di perangkat Android; menghapus data browser juga menghapus catatan preview.

### Penyesuaian v0.1.219
Hanya angka suhu di homescreen digeser 5 px ke kanan dan 5 px ke bawah berdasarkan skala preview; ikon cuaca tidak dipindahkan.

### Penyesuaian v0.1.220
Angka suhu di homescreen digeser 2 px ke kiri dan 2 px ke atas berdasarkan skala preview. Ikon cuaca homescreen diperkecil 15% dari pusatnya; ikon cuaca di Super App tidak berubah.

### Catatan v0.1.221 (tahap pertama)
Catatan tersimpan otomatis setelah mengetik dan saat halaman meninggalkan fokus. Tambah pencarian judul/isi/label, sematan, arsip, sampah dan pemulihan, label tunggal, warna, daftar/kotak dan checklist. Gunakan menu catatan untuk mengubah properti; pada Sampah tersedia hapus permanen. Catatan lama dimigrasikan tanpa dihapus. Di Android, bagikan teks atau ekspor TXT/PDF melalui pemilih dokumen (penyedia Google Drive dapat dipilih jika tersedia). Ini **bukan sinkronisasi Google Drive**. Preview menggunakan penyimpanan browser terpisah dan tidak menyediakan ekspor atau berbagi.

Editor visual kaya format, lampiran gambar/kamera/audio/sketsa, pengingat catatan, kunci perangkat/biometrik, serta sinkronisasi Google Drive dan backup/impor keseluruhan belum tersedia. Ekspor tidak otomatis mencadangkan semua catatan. Catatan tetap disimpan tanpa enkripsi tambahan di database privat aplikasi; jangan menganggapnya terkunci. Cadangan Android otomatis masih mengecualikan database catatan. Menghapus aplikasi menghapus data lokal.

### Catatan v0.1.222
Android menambahkan pengingat satu kali per catatan, dengan notifikasi privat (teks catatan tidak tampil dalam notifikasi). Notifikasi harus diizinkan; tanpa izin alarm tepat waktu pengingat bisa terlambat. Pengingat dipulihkan setelah perangkat dimulai ulang, tetapi tetap bergantung pada pengaturan baterai/perangkat. Mengirim catatan ke sampah membatalkan pengingatnya. Pengingat tidak termasuk dalam cadangan dan harus diatur lagi setelah impor.

Menu **Cadangkan / pulihkan** menyimpan semua catatan, termasuk arsip dan sampah, ke berkas JSON melalui pemilih dokumen; pilih Google Drive jika penyedia tersedia. Cadangan **tidak terenkripsi** dan tidak otomatis tersinkronisasi; pastikan unggahan Drive selesai. Pulihkan menambahkan salinan tanpa menimpa data yang sudah ada; mengimpor berulang membuat duplikat. Batas satu berkas 16 MB dan 5.000 catatan. Preview tidak mendukung cadangan atau pengingat dan menyimpan data browser secara terpisah. Tampilan staggered ditambahkan pada Android dan preview.

Belum tersedia: folder/kategori, editor visual kaya format, lampiran gambar/kamera/audio/sketsa, kunci dengan kredensial/biometrik, dan sinkronisasi otomatis Google Drive. Catatan lokal tidak mendapat enkripsi tambahan; penguncian tidak boleh diasumsikan aktif.

### Catatan v0.1.223
Saat membuat atau mengedit catatan, ikon tag membuka pilihan tag yang sudah dipakai atau membuat tag baru. Satu catatan masih memiliki satu tag; tag baru tersimpan bersama catatan ketika judul atau isi diisi. Ikon dengan nama aksesibilitas menggantikan tombol lokasi, tampilan, catatan baru, tag, checklist dan selesai. Preview memakai data browser terpisah. Glassmorphism dibatasi pada kontrol ikon Jam; Kalender, Jadwal Mengajar, Cuaca dan Catatan menggunakan kontrol tanpa efek kaca.

### Catatan v0.1.224
Satu catatan dapat menyimpan sampai 20 tag, masing-masing hingga 60 karakter. Catatan lama dan cadangan versi sebelumnya tetap dapat dibuka; tag lama menjadi satu tag. Pemilihan tag dan format tersimpan bersama isi. Di Android toolbar editor menyediakan tebal, miring dan garis bawah untuk teks yang dipilih, serta awalan daftar dan tabel teks sederhana (bukan tabel dengan sel atau lebar otomatis). Ekspor TXT/PDF dan berbagi tetap berupa teks biasa tanpa format. Cadangan JSON baru menyertakan tag dan format; versi lama aplikasi tidak dapat membuka format cadangan baru.

Preview mendukung beberapa tag tetapi belum memiliki editor format visual. Pengambilan foto kamera dan penyisipan gambar atau file belum tersedia. Catatan tetap lokal dan tidak terkunci atau tersinkronisasi otomatis.

### Super App v0.1.225
Tekan dan tahan area kosong di Super App, pilih **Tambah aplikasi**, cari dan centang aplikasi yang ingin ditampilkan, lalu pilih Simpan. Hapus centang untuk menghapus pintasan saja; aplikasi dan datanya tidak dihapus. Pintasan dan modul bawaan diurutkan bersama sesuai pilihan Abjad atau Favorit. Ikon menggunakan sumber yang sama dengan laci aplikasi launcher ini tanpa pewarnaan ulang. Daftar berasal dari aplikasi launcher pada profil Android saat ini; ikon khusus dari launcher lain atau icon pack-nya tidak otomatis diterapkan.

Pintasan yang aplikasinya tidak lagi tersedia tetap terlihat sebagai placeholder dan bisa dihapus melalui pemilih; jika aplikasi tersedia lagi ikon dapat kembali. Browser preview tidak dapat membaca aplikasi perangkat dan tombol + hanya menjelaskan batasannya.

### Super App dan laci aplikasi v0.1.226
Ikon Setelan berada di header Super App tepat di sebelah kiri pemilih tema; modul dan pintasan lainnya diurutkan abjad. Di daftar aplikasi, ikon urutan menawarkan **Abjad** atau **Sering dibuka lewat launcher ini**. Hitungan disimpan lokal, dapat direset dari menu yang sama, dan hanya bertambah setelah aplikasi dibuka melalui laci atau pintasan Super App launcher ini; pembukaan dari tempat lain tidak dihitung. Tanpa akses riwayat penggunaan Android, urutan sering dibuka bukan statistik seluruh perangkat.

Swipe satu jari ke atas pada homescreen membuka Super App; swipe dua jari bersamaan ke atas membuka daftar aplikasi. Gerakan dua kali satu jari tidak lagi membuka daftar. Preview menyimulasikan gestur tetapi tidak dapat membaca atau mengurutkan aplikasi perangkat.

### Super App dan favorit v0.1.227
Header Super App memakai bintang dan pencarian dengan saran untuk modul, Setelan, serta pintasan yang dipilih di Super App. Ketuk saran untuk membukanya. Pencarian tidak mencakup aplikasi lain yang belum ditambahkan. Preview hanya memiliki modul simulasi dan tidak dapat mengakses aplikasi perangkat.

Laci aplikasi default **Abjad** (pilihan urutan lama tetap dihormati). Tekan lama aplikasi untuk menambah/menghapus favorit, lalu ketuk ikon hati untuk menampilkan favorit lebih dahulu; kedua kelompok diurutkan abjad. Ketuk lagi untuk kembali ke urutan sebelumnya. Urutan frekuensi tetap tersedia melalui ikon daftar. Favorit disimpan lokal dan dikecualikan dari backup Android.

Tema **Ikuti perangkat / Terang / Gelap** hanya dipilih di Setelan Super App dan diterapkan ke aplikasi bawaan launcher; pengaturan tema aplikasi pihak ketiga tetap dikendalikan masing-masing aplikasi. Homescreen mempertahankan tampilannya.

### Super App v0.1.228
Kolom pencarian di samping bintang menampilkan ikon kaca pembesar dan petunjuk “Cari...”.

### Tampilan v0.1.229
Navigasi preview menggunakan ikon rumah. Di Setelan, tiga ikon berturut-turut memilih tema mengikuti perangkat, terang, dan gelap; ikon aktif memiliki latar aksen dan tetap memiliki label aksesibilitas. Aplikasi bawaan memakai permukaan e-paper hangat pada tema terang dan latar hitam AMOLED pada tema gelap, dengan aksen merah, kuning dan jingga. Tampilan homescreen tidak berubah. Warna khusus yang sudah dipilih untuk catatan atau jadwal tetap dipertahankan.

### Jam v0.1.230
Jam dibuka pada tampilan Jam Dunia bersama jam lokal. Ikon roda gigi di kanan header membuka pengaturan kota Jam Dunia (maksimal lima kota). Tombol Alarm, Timer dan Stopwatch berada di bottom bar rata kiri; tab aktif menampilkan nama di samping ikon. Ketuk kembali tab aktif atau gunakan kembali untuk kembali ke Jam Dunia. Pada layar sempit bottom bar dapat digeser mendatar.

### Jam v0.1.231
Ikon pengaturan Jam diperkecil tanpa mengurangi area sentuh. Bottom bar disejajarkan vertikal dengan FAB suara, dimulai di tepi bingkai dan memiliki jarak dari bingkai. Kontrol Timer dan Stopwatch berada di sebelah kanan waktu; pada layar sempit baris waktu dapat digeser mendatar.

### Jam v0.1.232

- Tab Jam Dunia ditambahkan; judul dan ikon header mengikuti tab, navigasi memiliki satu latar, dan ikon kontrol waktu tanpa latar.
- Timer dapat dijeda dan dilanjutkan; status jeda tersimpan dan alarm dibatalkan selama jeda. Outline Jam putih di mode gelap dan ikon tanpa efek kaca di kedua tema.

### Jam v0.1.233

- Tab Jam menggunakan ikon jam; ikon setelan dihapus dan pemilihan kota tersedia melalui tombol pada area Jam.
- Konten sejajar bingkai HUD, FAB sejajar sisi kanan bingkai, jarak dirapikan, ikon kontrol lebih rapat dan tampilan waktu lebih besar.

### Jam v0.1.234

- Navigasi dipusatkan dalam background, tab aktif diberi outline, dan FAB Jam menggunakan permukaan timbul neumorphism pada tema terang dan gelap.
- Area konten mengikuti diameter lingkaran HUD; pada viewport sangat pendek tersedia batas minimum dan scroll horizontal untuk menjaga kontrol tetap terjangkau.

### Jam v0.1.235

- Tab aktif tanpa outline; pilih kota menggunakan ikon globe yang berlabel aksesibilitas.
- Background navigasi disejajarkan dengan sisi kiri daftar kota dan diberi jarak dari FAB; permukaan navigasi dan FAB memakai neumorphism halus.

### Jam v0.1.236

- Permukaan Jam memakai soft neumorphism: timbul untuk kartu dan tombol, cekung untuk tab aktif dan tampilan waktu, dengan warna e-paper/AMOLED tetap terjaga.
- Background navigasi melebar ke kiri sejajar bingkai HUD dan tetap berjarak dari FAB; ikon kontrol waktu tetap tanpa kotak latar.

### Jam v0.1.237

- FAB Jam berbentuk squircle; empat tab memakai slot ikon, label, ukuran dan jarak yang konsisten.
- Daftar kota, bingkai HUD dan bingkai navigasi cekung; lingkaran luar HUD cembung pada kedua tema.

### Jam v0.1.238

- Bingkai navigasi cembung; tab aktif tetap cekung sebagai penanda. Tema terang Jam memakai abu-abu netral seperti referensi untuk menonjolkan bayangan.
- Kontrol waktu Timer dan Stopwatch memakai tombol cembung, dengan umpan balik cekung saat ditekan. Tema gelap dan warna homescreen dipertahankan.

### Tampilan v0.1.239

- Palet terang abu-abu netral Jam diterapkan ke aplikasi bawaan dan daftar aplikasi; homescreen dan tema gelap tidak berubah.
- HUD Jam berbentuk cincin donat dengan pusat terbuka; tab ikon tanpa label memakai target sentuh 48 dp dan nama aksesibilitas.
- Baris kota diberi ruang dalam lebih lega dan teks dapat terpotong dengan aman pada layar sempit.

### Jam v0.1.240

- Empat tab ikon berjarak merata dengan target sentuh 48 dp; layar sempit tetap dapat menggulir navigasi.
- Ikon dan judul header diperbesar, label kota diperkecil, dan judul JAM disejajarkan di kanan tombol pilih kota dengan ikon terpusat.

### Jam v0.1.241

- HUD memakai lingkaran tengah cembung dan cincin luar cekung; tombol pilih kota kembali di kanan.
- Permukaan tab diperkecil dengan target sentuh 48 dp dan jarak seragam, termasuk tepi bingkai; judul header lebih besar dan kapital.

### Jam v0.1.242

- Bingkai luar navigasi fitur dihapus; tombol tetap dapat digulir pada layar sempit.
- Pemilih kota berada di dalam HUD dengan tombol tutup tetap di atas daftar, label berjarak, dan waktu setempat di kiri slider. Di Android pilihan disimpan dengan Simpan; X/Batal membuang perubahan.

Tombol suara hanya memproses voice command. Voice typing ditunda sampai aplikasi keyboard Super App dibuat; editor manual di mulut dan chatbot telah dihapus.

### Ikon, swipe dan urutan aplikasi
Semua modul bawaan mengikuti bahasa visual bersama: ikon garis membulat dan pelat squircle; dialog memakai tombol cembung serta bingkai cekung. Pengecualian dan cara membuat aset ada di `ICON_GUIDELINES.md`. Di area konten Super App, geser ke kiri menuju App Drawer; geser ke kanan pada konten App Drawer untuk kembali ke Super App. Header dan dock bukan area swipe ini. Gulir vertikal dan tekan lama tetap tersedia.

Tombol urutan pada masing-masing halaman berganti langsung antara abjad dan favorit berdasarkan frekuensi pembukaan lewat launcher (seri diurutkan abjad); pengaturan keduanya tersimpan terpisah. Ikon A menandakan abjad dan hati garis menandakan urutan frekuensi. Di App Drawer, tombol hati terpisah telah dihapus; penanda favorit tetap tersimpan tetapi urutan mengikuti pilihan abjad/frekuensi tanpa kelompok favorit. Tekan lama tombol urutan untuk mereset hitungan pembukaan. Preview menyimulasikan pilihan drawer, bukan membaca daftar aplikasi perangkat.

Font default antarmuka launcher adalah Nunito dan seluruh ikon buatan launcher memakai garis membulat, termasuk dialog, modul lama, homescreen, dan lambang launcher. Pada pencarian Super App dan App Drawer, ikon kaca pembesar garis di kiri memakai ukuran 18 dp di Android dan proporsi yang sama di preview; teks kedua kolom memakai Nunito. Ikon dan teks memiliki ruang dari bayangan di tepi kolom pencarian, termasuk saat teks panjang; jarak mengikuti arah tulisan. Font sistem dapat menjadi fallback untuk karakter yang tidak tersedia atau antarmuka milik sistem.

Kalender mengisi seluruh sel minggu dan bulan dengan tanggal berurutan, termasuk bulan tetangga yang ditampilkan lebih transparan. Tanggal di luar rentang 1900–2100 ditampilkan tetapi tidak dapat dipilih. Tanggal terpilih cekung; hari ini berlatar lebih gelap dan hanya cekung saat terpilih. Angka tanggal merah untuk libur nasional dan akhir pekan, kuning untuk peringatan, serta outline jingga untuk acara; libur nasional diutamakan jika bertepatan dengan peringatan. Keterangan tanggal berada di bawah header, di atas bingkai kalender. Animasi penutupan bulan membalik urutan pembukaan dan menghormati reduced motion.

Di Setelan launcher, **Ukuran tombol** pada Super App dan App Drawer memiliki
pilihan Kecil (80%), Sedang (100%, bawaan), dan Besar (110%). Ukuran tombol,
ikon dan font berubah bersama. Tombol suara mengikuti pilihan ukuran yang sama di semua halaman launcher dan overlay. Switch dan tombol setelan adalah satu grup:
jarak antarbidang mengikuti skala ukuran Sedang, dan pusat grup tetap; pusat
masing-masing anggota dapat bergeser. Kontrol lain mempertahankan pusatnya.
Pada viewport sempit, posisi dasar grup dan tombol suara disesuaikan agar
ukuran Besar tetap memiliki ruang; pusatnya tetap saat ukuran berubah.
Pilihan disimpan terpisah di preview dan Android; pilihan ikon lama digunakan
sebagai nilai awal ketika memperbarui aplikasi. Android memuat ulang halaman
saat kembali dari setelan, sehingga teks pencarian yang belum disimpan dapat
terhapus. Keterbacaan dan posisi masih perlu diperiksa pada perangkat fisik.
