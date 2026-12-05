# Desain aplikasi bawaan launcher

Kalender adalah acuan tata letak, sedangkan `AppUi` adalah sumber palet dan komponen Android bersama: **Nunito**, latar dan kartu netral, teks kontras, kontrol squircle, header panah kembali + judul + pilihan tema, serta warna status/navigation bar. Panah kembali memakai `AppUi.backButton` yang sama dengan Kalender (ikon garis 24 dp, target sentuh 48 dp, padding halaman 20 dp kiri dan 16 dp atas ditambah inset sistem).

Gunakan `new AppUi(activity)`, `ui.window(activity)`, `ui.header(activity, AppUi.nunito(activity), title)`, `ui.surface(activity, ui.card/control)`, dan `ui.dialog(activity)` saat membuat halaman baru. Berikan target sentuh minimal 48 dp dan label aksesibilitas pada setiap ikon; pertahankan `SwipeBackActivity` dan gesture yang sesuai.

## App Drawer

- Grid aplikasi memakai pelat squircle 10 × 10 mm model dan glyph 7,5 × 7,5 mm. Jarak vertikal dan horizontal yang dibandingkan adalah jarak nyata antarpelat. Gunakan `DrawerGridGeometry.ITEM_GAP_DP` untuk celah horizontal dan `ITEM_PADDING_DP` untuk padding item, lalu `matchingVerticalGap(...)` untuk mengompensasi peregangan kolom; sertakan spasi vertikal hasil hitungan dalam kapasitas halaman. Preview memakai aturan yang sama dengan nilai model 6 px dan 4 px pada ukuran Sedang.
- Folder tersembunyi adalah item terakhir di dalam grid, bukan tombol terpisah.

## Dialog dan pemilih

- Bangun dialog dengan `ui.dialog(activity)`, bukan `AlertDialog.Builder` polos. Helper menerapkan font Nunito, tombol cembung, daftar dan formulir dengan bingkai cekung, serta ikon garis sesuai label tindakan. Jangan menimpa kembali latar atau font dialog dengan gaya lama.
- Pemilih tanggal/waktu memakai `ui.picker(dialog)` setelah `show()` agar memakai tema, tombol, dan font yang sama. Dialog milik sistem/aplikasi pihak ketiga tidak dimodifikasi.
- Tombol ikon wajib memiliki deskripsi aksesibel; ikon tidak menggantikan label teks tindakan.

## Tema

Semua halaman berbagi pilihan `calendar_appearance/theme`: `system` (default), `light`, atau `dark`. Nama preferensi yang lama dipertahankan agar pilihan Kalender yang tersimpan tidak hilang. Halaman baru harus memperbarui tampilannya saat kembali jika pilihan berubah; perubahan tema tidak boleh menghapus data atau input yang belum disimpan. Tema ini tidak mengendalikan kaca homescreen, yang mengikuti mode sistem sendiri, dan tidak mengubah aplikasi pihak ketiga.

Di preview, token `--app-*` di `preview/index.html` mencerminkan palet Android; kontrol bersama menggunakan `.app-top`, `.app-back`, `.app-theme-*`. Untuk halaman baru, tambahkan ID halaman dan kontrol tema dengan pola `clockPage`, `clockTheme`, `clockThemeIcon`, `clockThemeMenu`, `clockThemeSystem`, `clockThemeLight`, `clockThemeDark`; daftarkan prefix dalam `preview/calendar.js` dan selector palet di CSS. Gunakan warna token untuk isi dan pastikan kontras terhadap latar di kedua mode. Biarkan data dan logika halaman terpisah dari tampilan. Perbarui tes tema, status input, dan aksesibilitas jika menambah halaman.
