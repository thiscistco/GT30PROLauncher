# Aturan Desain GT30 Pro Launcher

## Arah kebenaran visual (mulai v1.42)
**Pratinjau (`index.html`, http://localhost:4173) diturunkan dari tampilan
Android (`app/src/main/res/...` + `ToggleView.kt`), bukan sebaliknya.**

- Setiap perubahan visual di **Android** HARUS tercermin di **pratinjau**.
- Setiap perubahan visual di **pratinjau** HARUS tercermin di **Android**.
- Ukuran identik di keduanya (wadah ikon 0,75 cm = 47.25 dp; tinggi
  searchbar & switch 0,75 cm).

## Catatan teknik
- Bayangan Android: `elevation` (bayangan luar hitam, tidak bisa diatur
  arah/offset), atau `LAYER_TYPE_SOFTWARE` + `BlurMaskFilter` di custom
  View untuk dual box-shadow ala neumorphism.
- Shadow digambar manual di dalam view selalu terpotong di batas view.
- Gradient & pita inset dishape drawable = CSS `linear-gradient` /
  inset box-shadow pada pratinjau — samakan nilainya.
- Grid/ruler hanya untuk pratinjau (tidak ada di APK).
- ON switch = OFF hanya knob geser (gaya identik); tidak ada fungsi bisnis.
- Glyph orange di knob = 25% diameter knob. Glyph mode di sisi kosong track:
  OFF (knob kiri) = bintang super app di kanan;
  ON (knob kanan) = ikon app drawer (grid 3×3) di kiri. Keduanya #8B94B4.
- Tombol pengaturan (gear) tepat di kanan switch (sebelum search bar): lingkaran raised #F2F3F7, glyph #8B94B4; baru tampilan (belum ada fungsi).
- Urutan bar bawah: switch → gear → search bar (flex) → voice 1x1 cm.
- Jarak visual semua elemen = 2,25 mm di Android & pratinjau; di Android: gear marginStart −6dp (kompensasi pad kanan ToggleView 20,16dp), search bar & voice marginStart 2,25mm, ToggleView marginStart −20,16dp agar ring flush tepi kiri area bar.
- Tombol raised (bg_round_button): pressed = inset (@drawable/bg_round_button_pressed) + ripple borderless + animator @animator/btn_press (sink scale 0.94). Berlaku utk tombol gear, back Jam, tombol cari (search bar) & tombol voice.
- Font search bar = 16sp (~2,6mm).
- ON switch / knob + halaman (v1.79): knob KIRI = halaman Super App (ikon bawaan, satu baris menempel bawah), knob KANAN = App Drawer (aplikasi terpasang perangkat, grid 5×5 per halaman, tile raised + label nama, ikon asli aplikasi, urut A–Z, launcher ini sendiri tidak ditampilkan). Ketuk switch = pindah ke halaman terkait; geser horizontal di area ikon = ganti halaman (loop sirkular kedua arah — swipe kiri dari halaman terakhir App Drawer kembali ke Super App); knob selalu sinkron dengan halaman. Pencarian memfilter semua ikon di semua halaman. App Drawer tidak menampilkan page indicator.
- Tombol voice command 1x1 cm (63dp) di kanan tombol setting; glyph waveform 5 pill bars #8B94B4 (sesuai gambar referensi).
- Ikon Jam tanpa garis knockout 12/3/6/9 (siluet penuh + jarum saja). Glyph Jam = #8B94B4 (sama dengan glyph gear).
- Tombol cari = lingkaran raised, ukuran disamakan dengan knob switch: 5,4 mm = 34 dp (padding 8,5dp, glyph 50%).
- Ketebalan glyph ic_search & ic_voice = 3,6 unit (viewBox 24) — sama dengan tebal dinding glyph gear (diukur dari geometri Material settings: lubang r=3,6; sisi luar valley r=7,2 → wall 3,6).
- Background tombol raised & homescreen/super app tidak lagi memakai file drawable/animator (oval raised dibuat dari GradientDrawable di kode, background layar = literal hex #EBECF0). Efek terpencet (sink scale) dipasang dari kode. Alasan: file drawable/selector di APK ini gagal dimuat di perangkat pengguna (Resources$NotFoundException walau file ada di rilis) — semakin sedikit file resource, semakin kecil kemungkinan gagal.
- Halaman pager (Super App & App Drawer) OPAQUE #EBECF0; sel & baris grid tidak meng-clip (clipChildren=false) agar shadow tile tidak terpotong di tepi sel/baris; pager sendiri tetap meng-clip (true) supaya ikon tidak tembus ke halaman lain.
- Grid App Drawer di-anchor ke BAWAH (Gravity.BOTTOM + tinggi baris WRAP_CONTENT sesuai ikon), identik dengan halaman Super App; padding bawah halaman 1.6mm = ruang shadow. Margin bawah negatif sel Jam dihapus (penyebab shadow terpotong lurus di tepi pager).
- Ikon App Drawer TANPA label teks (hanya tile glyph, seperti ikon Super App). Halaman pager diberi padding horizontal 1.2mm + clipChildren=true di level halaman sebagai batas akhir shadow (bayangan kolom tepi tidak menyentuh garis potong; tidak tembus ke halaman lain).
- Grid App Drawer 5 kolom x 10 baris per halaman (50 aplikasi/halaman). Placeholder searchbar = "cari".
- Pager: Activity memakai configChanges tanpa recreate, sehingga lebar bisa berubah tanpa onCreate. HorizontalPagerView menyembuhkan offset pada setiap posisi diam. Selain itu, hanya HALAMAN AKTIF yang digambar pada posisi diam (tetangga di-GONE; dilampirkan kembali hanya selama drag/animasi) — tepi kiri/kanan dijamin bersih apa pun kondisi window/perangkat.
- Preview (index.html) disejajarkan: grid drawer bottom-anchored 5 kolom tanpa label, placeholder "cari"; ikon voice dikembalikan ke stroke 2.3; halaman Pengaturan Launcher + pencarian langsung (live) ditambahkan.
- Pencarian LANGSUNG saat mengetik (tanpa tombol cari): grid memfilter aplikasi cocok pada halaman terbuka; jika hanya satu cocok, aplikasi itu langsung dibuka; jika kosong, semua aplikasi tampil sesuai halaman. Tombol cari/Search tetap ada.
- Gear: halaman Super App -> Pengaturan Launcher (halaman penuh baru: versi + tentang); halaman App Drawer -> android.provider.Settings.ACTION_SETTINGS.
- Tombol cari di searchbar dihapus (pencarian sudah live); padding input simetris 19dp. Back saat fokus di searchbar = lepas fokus + sembunyikan keyboard (bukan menutup layar).
- Grid ikon aplikasi FLUSH ke tepi kiri/kanan area ikon (sejajar sisi kiri switch & sisi kanan voice command) — halaman pager tanpa padding horizontal; jarak antar kolom dibagi rata lewat spacer berbobot sama (tepi rata, gap sama besar).
- Double tap di area kosong homescreen maupun Super App = kunci layar (Device Admin force-lock; admin diaktifkan pengguna sekali via prompt sistem; tidak ada data yang diakses/dihapus).
- Long-press ikon aplikasi di App Drawer membuka popup neumorphism (#F2F3F7 rounded, elevation): nama aplikasi, Edit icon (pilih gambar dari galeri — tersimpan lokal, menimpa ikon bawaan), Hide app (persisten; kembali lewat Pengaturan Launcher > Aplikasi tersembunyi), App info (ACTION_APPLICATION_DETAILS_SETTINGS), Uninstall (ACTION_DELETE).
- Pengaturan Launcher (v1.92): seksi "Tentang" DIHAPUS; konten dibungkus ScrollView. Seksi baru — "Izin & persetujuan": status Device Admin (Aktif/Belum aktif) + tombol Aktifkan/Kelola, dan tautan "Izin aplikasi launcher" ke Pengaturan Android (permission details app). "Tampilan App Drawer": stepper Jumlah kolom (3–7, default 5) dan Jumlah baris (2–10, default 10), tersimpan di SharedPreferences `launcher_settings` dan langsung diterapkan (drawer dibangun ulang). "Fitur": toggle Double tap = kunci layar (default on; off = double tap dinonaktifkan sepenuhnya), toggle Auto-buka hasil pencarian tunggal (default on), dan Reset ikon kustom (konfirmasi dialog; menghapus semua ikon kustom di filesDir/icons).
- Status izin admin di Pengaturan dimuat ulang setiap halaman dibuka dan setiap window kembali fokus (mis. setelah mengaktifkan lewat Pengaturan sistem) — tidak menampilkan status basi.
- Voice command (v1.97): ukuran = tombol settings (47.25dp, glyph 55% sama seperti gear).
- Searchbar (v1.97, pilihan pengguna Opsi 1): isi pil = track switch OFF #DBDEE8 dengan inset gaussian identik dengan ToggleView (gelap atas alpha .4 / terang bawah alpha .7, stroke 1.4mm, blur 1.2mm) — bingkai searchbar identik dengan bingkai switch. (Opsi 2 = ring raised #F7F8FC ditolak pengguna.)
- Switch bar bawah (v1.98, "dikembalikan"): ring RAISED #F7F8FC (bayangan periwinkle kanan-bawah alpha .6 + glow putih kiri-atas alpha .45, seperti toggle kit) menyelubungi channel cekung #DBDEE8 (OFF) / #B5765F (ON) + knob putih raised; tanpa glyph. Halaman Pengaturan memakai varian COMPACT (`compact=true`): tanpa ring, 54x26 dp track — terlihat kecil pas di baris. ToggleView kini satu kelas dengan dua varian; compact diatur dari kode (initSettingsControls).
- Searchbar (v1.103): FIX BUG "searchbar lebih tinggi" — channel CEKUNG (#DBDEE8) sejak v1.101 masih digambar selebar/setinggi SELURUH bounds view (RectF(ringPad..w-ringPad, ringPad..h-ringPad)), bukan mengikuti ringRect — sehingga menggelembung jauh di atas/bawah ring (dan melebar melewati ring). Channel kini dihitung dari ringRect+ringPad. Selain itu bleed vertikal dikembalikan ke 14dp (shadow .9mm+blur 1.3mm = ~14dp harus muat; v1.102 10dp akan memotong shadow lagi). Semua elemen visual searchbar (ring, channel, inset) kini persis 47.25dp == tinggi tombol lain.
- Searchbar (v1.102): tinggi VISUAL ring = 47.25dp, sama persis dengan tombol lain (switch/gear/voice) — dan ruang shadow vertikal diperkecil (75.25dp/−14dp → 67.25dp/−10dp; bleed 10dp/sisi) agar searchbar tidak terasa lebih tinggi dari tombol lain (keluhan pengguna). Horizontal bleed tetap 14dp (shadow menyamping penuh).
- Wajah suara (v1.107): mata kini SAMA BESAR dengan tombol suara (47.25dp); bingkai MENYESUAIKAN —
  tinggi channel = 47.25 + 2×0.55mm, tinggi frame = channel + 2×ring 0.55mm (±61dp), ter-tengah pada garis
  tengah baris bar (shadow di atas/bawah frame utuh; marginTop XML -23dp, view 100dp). Mata menempel tepi
  channel kiri/kanan saat mendengarkan; mulut tetap di luar bingkai melayang y=0.25cm dari tepi bawah layar.
- Searchbar inset (v1.106): sisi kiri channel kini gelap & sisi kanan cerah (stroke horizontal offset
  Arah kit: cahaya dari kiri-atas) — sudut kiri-atas gelap menyambung, sudut kanan-bawah cerah menyambung,
  sesuai saran pengguna untuk searchbar saja (switch tetap inset vertikal). Mudah dikembalikan bila tidak cocok.
- Area grid (v1.106): area ikon Super App & App Drawer kini y=1.75..14.75 (skala cm kit, dari bawah):
  topi atas 75.9dp->60.15dp, spacer bawah 39.4dp->23.65dp. Alur tetap (keputusan pengguna): App Drawer
  top-fill seperti v1.96, Super App menempel bawah; hanya areanya yang diperluas.
- Reorder ikon (v1.106): pemindahan ikon kini INSERT (dragged mengambil posisi target, ikon di antaranya
  geser satu slot) — bukan SWAP. Lintas halaman: tahan di tepi kiri/kanan pager ~750ms saat drag -> pindah
  halaman (hanya lingkup drawer); target drop hanya sel di halaman yang sedang terlihat (page ter-tag di
  IconCellRef); scope super<->drawer tetap terkunci (tidak bisa saling pindah).
- Wajah suara (v1.106): mulut dipindah ke LUAR bingkai — melayang di atas tepi bawah layar (y=0.25cm),
  disiapkan untuk animasi gerakan mulut saat membalas perintah (belum ada lip-sync). Face view diperbesar ke
  100.25dp (anchor top=14dp tetap -> bingkai sejajar bar); mulut digambar setelah clip selesai.
- Switch & searchbar (v1.105): bingkai switch (ring RAISED varian penuh) kini 0.55mm — sama persis dengan
  bingkai searchbar (sebelumnya 0.85mm; dikonfirmasi lewat screenshot pengguna: band putih ring switch ~1.5x searchbar).
  Channel membesar mengikuti ring lebih tipis (knob formula clearance 0.55mm tetap -> knob ~33.4dp); shadow/inset/warna
  switch & searchbar memang sudah identik, jadi keduanya kini seragam penuh. VoiceFaceView ikut 0.55mm.
- Perintah suara + Wajah Suara (v1.104): tombol suara di bar bawah kini fungsional. Ketuk tombol =
  muncul WAJAH SUARA yang menutupi seluruh bar: pill switch RAISED melebar dari atas tombol suara sampai
  tepi kiri switch (lebar animasi 430ms, Decelerate), 2 mata = knob putih raised + pupil #2B2F36 (scale pop-in
  Overshoot), mata kiri bergeser ke kiri sampai sisi kirinya nyaris sejajar tepi kiri switch, mata kanan diam
  menutupi tombol suara; keduanya TER-CLIP di dalam channel bingkai; garis "mulut" #8B94B4 tebal (0.75mm,
  round cap) membentang di tengah bingkai (Overshoot). Ketuk wajah = sesi berhenti (animasi membalik).
  Implementasi: VoiceFaceView.kt (software layer, margin negatif 14dp; ring/channel identik switch kit),
  bar bawah dibungkus FrameLayout barContainer.
- Perintah suara (isi): SpeechRecognizer (id-ID) + TextToSpeech (id-ID). "Buka <aplikasi>" membuka aplikasi
  terpasang (pencocokan label: exact > startsWith > contains; built-in Super App "Jam" diutamakan).
  "Baca layar" membacakan isi layar saat ini: Jam (waktu+tanggal), Super App (daftar aplikasi bawaan),
  App Drawer (label aplikasi per halaman; dipetakan lewat drawerPageLabels saat build), Pengaturan Launcher,
  atau homescreen. Untuk aplikasi LAIN: VoiceAccessibilityService (opsional, di Pengaturan > Izin & persetujuan >
  "Baca layar (Aksesibilitas)") menyimpan teks jendela aktif; tanpa izin ini baca layar hanya untuk launcher.
  RECORD_AUDIO diminta saat pertama ketuk; tanpa izin, sesi tidak dimulai.
- Keterbatasan jujur: SpeechRecognizer biasanya butuh koneksi (tergantung engine di perangkat); hasil pengenalan
  bisa salah; aplikasi lain hanya bisa dibaca bila layanan aksesibilitas diaktifkan pengguna secara sadar.
- Searchbar (v1.101): shadow ring tidak lagi terpotong — software layer (BlurMaskFilter) ter-clip ke bounds view, jadi SearchBarView dibuat LEBIH BESAR dari area visual via layout margin negatif di XML (+14dp horizontal masing-masing sisi; tinggi 75.25dp dengan marginTop −14dp), ring visual tetap 7.5mm di tengah, horPad 2.3mm memuat shadow .9mm+blur 1.3mm sepenuhnya. Stack clip false sudah ada di semua induk (FrameLayout searchbar, bar bawah, superAppScreen, homeRoot).
- Searchbar (v1.100): shadow ring & channel disamakan persis dengan switch kit v1.99 (ring shadow offset .9mm/blur 1.3mm alpha .6 periwinkle; glow .6mm/1.1mm alpha .45; inset stroke .7mm offset, stroke 1.3mm) — tebal ring tetap 0.55mm (permintaan: hanya shadow yang disesuaikan).
- Switch bar bawah (v1.99): dikembalikan ke desain toggle kit ASLI (referensi Screenshot_20261207-102230/110031): ring RAISED #F7F8FC, channel CEKUNG selalu #DBDEE8 (tanpa warna ON), knob putih raised + titik oranye 25%, glyph sisi track kosong — OFF = bintang Super App di kanan, ON = grid titik App Drawer di kiri. Varian COMPACT (Pengaturan) TIDAK berubah (terracotta ON, tanpa ring/glyph) — sesuai instruksi pengguna.
- Searchbar (v1.98, Opsi 2 + ring TIPIS): ring RAISED #F7F8FC dengan bayangan/glow lebih tipis (pad ring 0.55mm, offset/blur lebih kecil dari ring switch) mengelilingi channel cekung #DBDEE8 (inset gaussian identik switch). Ganti dari Opsi 1 (flat fill) ke Opsi 2 sesuai pilihan pengguna.
- Pager halaman (v1.97): transisi GESER diganti FADE — semua halaman dilayout di posisi yang sama; alpha tiap halaman = 1 − jarak wrap terhadap offset (dalam halaman). Keluhan "ikon tetangga setengah terlihat di tepi saat berganti halaman" teratasi by-design; loop sirkular, snap, drag-threshold & deteksi double-tap/swipe vertikal tidak berubah. Preview index.html ikut fade.
- Urutan ikon drawer (v1.96): grid App Drawer diisi dari BARIS ATAS ke bawah (halaman gravity TOP, padding atas mm(2)) — urutan A→Z/drag-drop dimulai dari baris paling atas, bukan menempel bawah.
- Jumlah kolom/baris (v1.96): stepper Pengaturan sudah langsung membangun ulang drawer saat diubah — kini jumlah kolom JUGA berlaku di halaman Super App (ikon built-in dibungkus per baris sebanyak kolom, jarak via spacer flush dua tepi; sel Super App tidak lagi marginEnd tetap).
- Launcher default (v1.95): Pengaturan Launcher > Izin & persetujuan > baris "Launcher default" — status via RoleManager.isRoleHeld(ROLE_HOME) (fallback resolveActivity MATCH_DEFAULT_ONLY); tombol "Jadikan" = createRequestRoleIntent(ROLE_HOME) (API 29+) atau Settings.ACTION_HOME_SETTINGS di bawah API 29; "Kelola" = ACTION_HOME_SETTINGS. Status dimuat ulang saat halaman dibuka/window fokus/onActivityResult.
- Toggle switch (v1.95): glyph ikon DIHAPUS (grid dots/bintang/dot oranye). Switch = toggle ON/OFF standar: track OFF #DBDEE8 (cekung lembut), ON #B5765F (aksen), knob putih raised bergeser; tinggi 47.25dp dipertahankan; API ToggleView tidak berubah.
- Drag & drop ikon (v1.95): tahan (420ms) lalu geser = pindahkan ikon — Super App (halaman Super App) dan App Drawer. Drop pada ikon lain = tukar posisi. Urutan disimpan di SharedPreferences `app_order` (`super_order` / `drawer_order`, CSV package name) via swap; app baru tampil alfabet di belakang. Selama drag: pager lockTouch=true (pager tidak mencuri gestur), ikon terangkat (scale 1.12/alpha .92, translationZ), target = ikon terdekat <52dp (scale 1.1/alpha .7). Tap = buka (logika dipindah dari setOnClickListener ke attachIconReorder karena onTouchListener menelan event); tahan diam = long-press (popup di drawer). Setelah drop: drawer dibangun ulang.
- Dialog ubah nama aplikasi (v1.94): bukan AlertDialog material, melainkan Dialog translucent: kartu #F2F3F7 rounded 4mm (tanpa chrome material), judul 17sp bold #2B2F36, field EditText cekung (#E4E6EC rounded 2.2mm, tanpa garis bawah) dengan IME "Done" = simpan, dim 45% (FLAG_DIM_BEHIND), lebar = layar − 7mm. Baris aksi: "Batal" (#8B94B4), "Simpan" (#B5765F bold), dan "Kembalikan ke bawaan" (hanya tampil bila nama kustom aktif). Keyboard tidak dipaksa muncul; aksi hanya lewat ketukan.
- Popup aksi aplikasi (v1.93): kartu lebar tetap 54 mm di tengah (bukan match_parent). Header: ikon (TAP TAHAN = ubah ikon via pemilih galeri — ganti menggantikan baris "Edit icon"), kolom nama + glyph pensil (#B5765F) = ubah nama aplikasi (dialog EditText; tersimpan di SharedPreferences `custom_labels`, maks 48 karakter; kosong = kembali ke nama bawaan; nama kustom dipakai drawer & pencarian) dan petunjuk kecil abu-abu "Tahan ikon: ubah icon". Baris aksi kini diawali glyph di kiri label: Hide app (eye-off), App info (i), Uninstall (trash). Ripple dipusatkan lewat helper rippleBackground().
- Popup aksi aplikasi (v1.192): baris aksi diganti — glif flat digantikan tombol lingkaran periwinkle CEKUNG (ala ikon JamGT: inner shadow tepi kiri-atas gelap / kanan-bawah terang, glif #EBECF0), digambar sebagai PNG `drawable-nodpi/ic_action_edit.png` (pensil), `ic_action_hide.png` (eye-off), `ic_action_info.png` (i, knockout evenodd), `ic_action_delete.png` (trash). Urutan baris: Edit (BARIS PERTAMA) → Sembunyikan → Info → Hapus; label Indonesia menggantikan Hide app/App info/Uninstall. "Edit" membuka dialog gabungan `startEditApp`: pratinjau ikon + "Ganti icon" (pemilih galeri), "Kembalikan icon bawaan" (hanya bila ikon kustom aktif), field nama aplikasi (sama dengan dialog ubah nama, IME Done = simpan), tombol "Kembalikan nama bawaan" bila nama kustom, plus Batal/Simpan. Header (tap tahan ikon & pensil) tetap ada. Preview index.html ikut (tombol lingkaran SVG + urutan & label baru; dialog Edit hanya muncul di APK).
- Haptik terpusat (v1.193): objek `Haptics` (Haptics.kt) — `tap` = EFFECT_CLICK (fallback one-shot 28ms/60; menerima Context MAUPUN View, jadi bisa disisipkan di mana pun), `hold` = EFFECT_HEAVY_CLICK (fallback 42ms/120). Semua `setOnClickListener` di MainActivity (68 situs) diawali `Haptics.tap(this)` — termasuk tombol settings, popup, dialog, alarm, stepper, dll. Sel ikon Super App & App Drawer (attachIconReorder touch-listener): tap saat ACTION_DOWN + `hold` saat hold terdeteksi (420ms armed). Wajah suara (VoiceFaceView) ikut bergetar saat diketuk. Keyboard (T9InputMethodService) sudah bergetar per tuts lewat `tick()` (menghormati toggle "Umpan balik haptik" di Setelan KeyboardGT, default ON, 250ms). Fallback sistem: performHapticFeedback bila Vibrator tidak tersedia.
- Haptik lebih terasa (v1.194): `Haptics` beralih dari predefined CLICK/HEAVY_CLICK ke amplitudo eksplisit — tap 32ms@140, hold 55ms@255 (maks); karena minSdk 28, predefined belum dijamin tersedia/terasa di banyak perangkat (keluhan "getar tidak terasa di mana pun"). Catatan: jika perangkat (mis. tablet) TIDAK punya motor getar, hasVibrator()=false dan tidak ada haptik yang bisa dihasilkan aplikasi.
- Pengaturan Launcher: swipe kiri/kanan antar tab (v1.194): `installSettingsSwipe()` (observe-only, tidak menelan event) di jendela Pengaturan — gesek kiri → tab berikutnya (Launcher→KeyboardGT→EdgeGT→Island), gesek kanan → sebelumnya; ambang ≥48dp & |dx|>|dy|×1.6; gesekan yang mulai di atas SeekBar diabaikan (hit-test rekursif view SeekBar) supaya tidak bentrok dengan drag slider; bergetar saat pindah tab. Preview ikut (touchstart/touchend + activateSettingsTab).
- Slider "Tampilan Island" (v1.194): desain sesuai gambar referensi neumorphism (kanal CEKUNG gelap-atas/terang-bawah + knob putih RAISED offset gelap), isi kanal ORANYE (#DC834E→#EC9A5A, pengganti biru pada gambar). Drawable `island_seek_progress.xml` (layer-list: background kanal slim 10dp berkat insets top/bottom 9dp + clip progress oranye) dan `island_seek_thumb.xml` (layer-list: oval bayangan offset + oval putih gradient + stroke). Dipakai di islandWidthSeek & islandHeightSeek (splitTrack=false, tinggi 30dp). Preview: track/progress ::-webkit/::-moz styled dengan --p (diisi via input event), sama persis oranye.
- Perbaikan slider & swipe (v1.195): (1) knob slider Island tidak terlihat karena `<shape>` di layer-list `island_seek_thumb.xml` tidak punya ukuran intrinsik → kini item diberi `android:width/height=26dp` (bayangan offset 1.5/2.5dp tetap). (2) Swipe antar tab Pengaturan v1.194 dipasang sebagai `View.setOnTouchListener` di container Pengaturan — untuk ViewGroup listener HANYA jalan bila tidak ada child yang konsumsi, dan ScrollView selalu konsumsi DOWN → tidak pernah terpicu; kini dipantau di `MainActivity.dispatchTouchEvent` (observe-only, sebelum anak mana pun) saat `settingsOpen` dengan hit-test SeekBar yang sama; gesek kiri = tab kanan, gesek kanan = tab kiri; bergetar saat pindah.
- Slider Island diganti view kustom (v1.196): `NeumorphicSeekView.kt` — Canvas langsung (kanal cekung + garis dalam gelap/terang + isi oranye #DC834E→#EC9A5A + knob putih RAISED berbayangan blur). Menggantikan SeekBar layer-list yang tidak merender isian oranye di perangkat (bug level/clip pada Drawable layer-list). Drawable `island_seek_progress.xml` & `island_seek_thumb.xml` DIHAPUS. API: `max`, `progress`, `setProgressSilently()`, `onProgressChanged(progress, fromUser)`; touch: DOWN/MOVE menggerakkan knob, `requestDisallowInterceptTouchEvent` supaya ScrollView tidak merebut geseran; hit-test `settingsSliderUnder` ikut mengenali view ini.
- Swipe-up dari tepi bawah layar = kembali ke homescreen (v1.196): terdeteksi di `dispatchTouchEvent` (down Y dalam 30dp terbawah; UP bergerak naik ≥40dp dan dominan vertikal). `goHomeFromAnywhere()` menutup Jam, IkonGT, Pengaturan, Super App SEMUANYA + pager App Drawer kembali ke halaman 0, bergetar. Di tab Pengaturan, gesekan tepi bawah TIDAK mengganti tab (go-home menang). Preview ikut (touchstart/touchend di `.screen`: tutup semua modul + halaman 0, bergetar).
- Pratinjau Island saat mengatur tampilan (v1.197): tab Island di Pengaturan menampilkan pill Island secara NYATA sebagai aktivitas internal `Kind.PREVIEW` (`islandController?.setPreview(true)` di `selectSettingsTab`); keluar tab / tutup Pengaturan / `onStop` (aplikasi ke latar) → `setPreview(false)`. Di IslandView, PREVIEW digambar tanpa tombol aksi & tanpa progress bar (rank -1, di atas aktivitas lain). Di preview web (index.html): saat Pengaturan terbuka di tab Island, label pill menjadi "Pratinjau — Ukuran pil langsung terlihat"; slider tetap me-resize pill secara live.
- Posisi Island bisa digeser (v1.198): Pengaturan → Island → TAMPILAN kini punya slider "Geser horizontal" (−100…+100 dp dari tengah layar) & "Geser vertikal" (−20…+140 dp dari posisi default di punch-hole) + tombol "Kembalikan posisi ke bawaan (tengah)". `IslandController.setPosition(xDp, yDp)` menpersist ke prefs (`island_offset_x_dp`/`island_offset_y_dp`) & menerapkan langsung lewat `recomputePosition()` (ganti `snapToCutout`): dasar y = tengah cutout (atau 6dp) + offset; x = simpangan dari tengah (gravity TOP|CENTER_HORIZONTAL membaca `params.x`), dijepit agar pil tetap di layar; y dijepit ≥ 0. `NeumorphicSeekView` kini mendukung `min` (range bertanda) selain `max`.
- Perbaikan gestur tepi bawah (v1.199): gesekan yang sama sebelumnya memicu go-home di dispatchTouchEvent DAN lalu "membuka Super App" lagi di listener homeRoot (karena superAppOpen sudah false) — akibatnya pengguna merasa "kembali ke halaman terakhir launcher", bukan ke homescreen. Kini gesekan tepi bawah yang memicu go-home men-set `suppressHomeGestureAction` → listener root melewati penanganan gestur itu. Pager juga direset ke halaman 0 SECARA INSTAN (`setPage(0, false)`) saat kembali ke homescreen.
- Baris "Buka kunci: wajah & sidik jari" di Pengaturan → Launcher (v1.199): membuka Setelan keamanan (ACTION_SECURITY_SETTINGS) — face unlock/fingerprint diprioritaskan sistem di atas PIN saat layar menyala; membangunkan layar dengan ketuk 2× tersedia di Setelan → Tampilan bila perangkat mendukung (aplikasi biasa tidak bisa menyalakan layar yang mati, dan tidak bisa melewati keyguard secara aman).
- Kembali ke homescreen kini aktif LEWAT SEMUA area layar (v1.200): gestur naik TIDAK hanya di tepi bawah — di `installSwipeGestures` (homeRoot listener), naik dari mana pun kini kembali ke homescreen bila Jam/IkonGT/Pengaturan/Super App terbuka (sebelumnya hanya swipe-BAWAH yang menutup modul; Super App mengabaikan swipe-atas sepenuhnya karena pager menelan gestur). Pager juga menangani swipe-atas: `verticalSwipeListener` kini memanggil `goHomeFromAnywhere()` untuk dy < 0 (menutup Super App + pager → 0). Gestur ke atas di homescreen tetap = membuka Super App. Alasan perubahan: perangkat dengan gesture navigation mendelegasikan tepi fisik bawah ke sistem, sehingga deteksi 30dp tepi (v1.196) sering tidak pernah sampai ke aplikasi.
- Bug chip saran pencarian crash NPE (v1.201): `createSearchSuggestionChip` & `createGoogleSearchChip` memanggil `findViewById<EditText>(R.id.superAppSearch)` DI DALAM lambda klik yang berada di dalam `LinearLayout(this).apply { ... }` — penerima terdalam adalah view, sehingga `findViewById` resolusi ke `View.findViewById` (hanya subtree chip) → null → NPE saat ketuk chip saran. Kini `this@MainActivity.findViewById<EditText>(...)` dengan `?.` aman. Audit pola sama (View apply + findViewById): tidak ada instans lain.
- Uninstall aplikasi (v1.193): `requestUninstall` sekarang mencoba ACTION_UNINSTALL_PACKAGE lalu ACTION_DELETE (mengirim ActivityNotFoundException ke logcat "MainActivity"); bila tidak ada yang menjawab (mis. perangkat/OS tertentu), alih-alih gagal diam-diam, pengguna diarahkan ke halaman info aplikasi dengan toast "Gunakan tombol Uninstall / Nonaktifkan di info aplikasi". Catatan: ikon/perangkat APLIKASI SISTEM memang tidak bisa di-uninstall tanpa root/ADB — sistem menolak lewat dialog bawaan; bukan bug launcher.
- Tombol cari di search bar = raised #F2F3F7 (timbul), glyph #8B94B4.

## Instalasi di perangkat uji
Setiap build CI memakai debug keystore baru → beda signature. Untuk
memasang versi baru harus **uninstall versi lama dulu**.

## Wajah suara v1.108 (voice output + ekspresi mata + lip-sync viseme)

- Pengaturan baru di Pengaturan Launcher → Fitur: **"Keluaran suara"** (toggle, `voice_output`,
  default ON). Bila dimatikan, jawaban TIDAK dibacakan TTS — jawaban ditampilkan sebagai **kartu teks**
  neumorphic di tengah layar (ketuk kartu/wajah/di mana pun = tutup kartu & hentikan sesi; otomatis
  berhenti setelah 14 dtk). Palet kartu: #F2F3F7, radius 4,6mm, judul "Jawaban" periwinkle, isi teks #333947.
- **Ekspresi mata dari konteks jawaban** (aturan kata kunci lokal, offline & deterministik):
  mengandung "?" → bingung (pupil asimetris + alis kanan terangkat); error serius
  ("gagal (kode…", "tidak tersedia…", "izin mikrofon", "tidak diizinkan") → marah (alis ujung dalam turun,
  pupil 0,35×); "maaf/tidak ditemukan/tidak ada/bermasalah/tidak bisa/tidak dikenali/tidak mendengar/
  tidak dapat" → sedih (pupil turun + alis ujung dalam terangkat); mengandung "!" atau "wah/wow/hebat/
  mantap/keren" → kaget (mata & pupil membesar); "membuka/berhasil/selamat/tentu/siap/baik" → senang
  (mata tertutup busur "^^"); selain itu → netral. Mendengarkan tetap EXPR_LISTENING (pupil berdenyut).
- **Mulut viseme mengikuti kata yang diucapkan**: 10 bentuk viseme palet launcher (outline #8B94B4,
  interior #332B31, gigi #EFEBDF, lidah #A96A5E): SILENT (garis), A (a), E (e/i), O (o/u), BCD
  (p b m c d, bibir tertutup), GKNI (g k n s z x, celah gigi), FVY (f v y j), QWY (q w, bulat besar),
  TH (t h, mulut lebar terbuka), R (r, persegi), L (l, terbuka + lidah). Tiap viseme berubah memicu
  pop elastis (0,62→1,16→1, ~175 dtk) agar terasa menggigit.
- **Penyuapan viseme**: TTS `UtteranceProgressListener.onRangeStart` (minSdk 28 > API 26) memetakan
  rentang karakter → viseme pertama yang bukan SILENT; bila engine tidak mengirim event dalam 800 mdtk
  sejak onStart, ticker viseme cadangan (~118 mdtk/viseme, urutan karakter) berjalan hingga teks habis.
  Mulut tetap DI LUAR bingkai (y = 0,25 cm di atas tepi bawah layar). View VoiceFaceView kini 124dp
  (marginTop -23dp) agar viseme terbesar (A) tidak ter-clip software layer.
- index.html & versi di-sync (1.108/110); pengaturan di pratinjau web ikut bertambah satu baris feat.

## Integrasi suara lintas aplikasi v1.109 (baca & klik layar, sesi menempel, tombol mata melayang)

- Sesi suara kini MENEMPEL sampai ditutup: jawaban tidak mengakhiri sesi; mic di-rearm ~320ms setelah TTS selesai.
  Berhenti lewat: perintah "berhenti"/"selesai"/"keluar"/"matikan", ketukan wajah suara, ketukan tombol mata melayang,
  3× gagal dengar beruntun, atau diam 45 detik. Tampilan jawaban saat launcher tidak terlihat = Toast (kartu teks
  hanya bisa tampil di dalam launcher).
- Tombol mata melayang (EyeOverlayView, 62dp): muncul di atas jendela aplikasi lain hanya saat sesi suara aktif dan
  launcher di latar; ketuk = hentikan sesi. Butuh izin SYSTEM_ALERT_WINDOW ("Tampil di atas aplikasi lain" — pintasan
  ada di Pengaturan → Fitur, toggle `eye_overlay` default ON) + sesi tetap hidup karena proses launcher tertahan
  (bound accessibility service). Bila izin tidak diberikan: tidak ada overlay, sesi bisa dihentikan dengan "berhenti".
- Perintah suara baru/diperbarui: "klik|ketuk|tekan|pencet|sentuh [tombol] <teks>" → ACTION_CLICK pada node klik paling
  cocok (teks/contentDescription; ancestor clickable maks 8 tingkat; skor exact 100 / prefix 80 / contains 65), konfirmasi
  "Mengklik <label>"; "kembali"/"tutup" → GLOBAL_ACTION_BACK; "beranda"/"home"/"layar utama" → GLOBAL_ACTION_HOME;
  "jam berapa"/"pukul berapa"; "tanggal berapa"/"hari apa"; "tutup jam"; "tutup pengaturan"; "buka jam"; "buka super app";
  "buka pengaturan [launcher|perangkat|android|sistem|setelan …]"; "cari <teks>" (hanya dari Super App);
  "berhenti" mengucapkan "Sesi suara dihentikan" lalu menutup sesi. "baca layar" kini membaca RINGKASAN native saat
  launcher di depan, dan dump jendela aktif (ScreenActionBridge.dumpText, fresh) di aplikasi lain.
- VoiceAccessibilityService kini juga mengeklik: ScreenActionBridge (click/back/home/dumpText); layanan diberi label
  "Baca & klik layar"; deskripsi Play/aksesibilitas & salinan Pengaturan → Fitur diperbarui sesuai (dulunya "hanya membaca").
- Keluaran suara OFF: mode teks tetap berjalan lintas aplikasi (jawaban = Toast saat di aplikasi lain; kartu saat launcher
  terlihat). Sesi lintas aplikasi tanpa izin aksesibilitas: klik/back/home/baca-lintas-aplikasi meminta aktivasi layanan
  (+ langsung membuka Pengaturan Aksesibilitas).

## Voice Match & Asisten Digital v1.110 (verifikasi suara on-device + aktivasi gesture)

- **Voice Match** (Pengaturan → Suara saya): enrollment 6 rekaman kalimat latihan
  ("Hadir, ini suara saya."); fitur MFCC 13 → (mean, std) = 26-dimensi per sampel, disimpan di
  SharedPreferences + salinan biner (voice_match.bin); TIDAK pernah keluar dari perangkat.
  Verifikasi tiap perintah: PCM capture PARALEL dengan SpeechRecognizer (AudioSource.MIC);
  trim ke hening → MFCC → cosine vs sampel enrollment (ambil terbaik) → gerbang ambang
  hasil kalibrasi enrollment (mean antar-pasangan − 0,20 margin, dibatasi 0,45..0,85).
  Suara tidak cocok → perintah DIABAIKAN SUNYI (ekspresi marah ±1,4 dtk, tanpa TTS), mic re-arm.
- Sinkronisasi mic: SpeechRecognizer menangkap di proses layanan sistem; PcmCapture paralel
  di proses kita. Bila perangkat menolak dua pembaca mic sekaligus → verifikasi dilewati sesi
  ini + toast sekali (tidak memblokir perintah).
- Ambang MIN_RMS 0,0045 (hening lolos ke pengenalan); utterance <550 md lewat (dianggap lolos).
- **Asisten digital**: GT30VoiceInteractionService + GT30VoiceInteractionSessionService +
  stub GT30RecognitionService (WAJIB: voice-interaction-service.xml menuntut atribut
  sessionService & recognitionService; stub tidak mendaftarkan intent-filter STT,
  BIND_RECOGNITION_SERVICE). Aktivasi: RoleManager ROLE_ASSISTANT (Android 10+) — jadikan
  default asisten → tahan Home/gesture asisten membuka sesi suara di layar mana pun
  (session.onShow → startActivity MainActivity dengan EXTRA_START_VOICE → onVoiceButtonTapped).
  Fallback bila RoleManager tidak tersedia: Settings.ACTION_VOICE_INPUT_SETTINGS →
  ACTION_SETTINGS + panduan.
- Pengaturan → Suara saya: toggle Voice Match (`voice_match`, default ON), status
  ("Terdaftar (n rekaman)" / "Belum dilatih"), tombol Latih (overlay enrollment, mic
  2,3 dtk per sampel, progress "Rekaman k dari 6"), tombol Hapus (dengan konfirmasi),
  baris Asisten digital (status Aktif/Belum dipilih + tombol Jadikan/Kelola).
- Jujur: ini penyaring, BUKAN setingkat Voice Match Google (itu tertutup). Di keramaian
  akurasi turun; tanpa sidik suara komersial (SDK pihak ketiga) tidak ada jaminan penuh.

## GTKeyboard (dulu "Keyboard T9") v1.111 (10-key ala Nokia + slide-tap + voice typing)

- Modul IME di APK yang sama: `T9InputMethodService` (`android.permission.BIND_INPUT_METHOD`,
  `android.view.im` meta-data → `res/xml/method.xml`), diaktifkan lewat Pengaturan →
  Suara saya/…→ "GTKeyboard" (Pengaturan > Bahasa & masukan > Keyboard), lalu dipilih manual.
- Layout `ime_t9.xml`: bar saran 3 kata, tuts 0–9 (dengan huruf abc–wxyz), baris fungsi
  (⇧ kapital/caps-lock, 0 = spasi, . titik, ⌫ hapus, ⏎ enter, 🎤 mic), light neumorphism,
  tuts ditangani overlay transparan `t9TouchOverlay` (multi-tap / tahan = angka / slide-tap).
- Kamus: `assets/t9_id.txt` — ±31 ribu kata Bahasa Indonesia, terurut frekuensi
  (wordfreq id; © Robyn Speer & kontributor, CC BY-SA 4.0). Dipetakan ke signature T9
  (a–c=2 … w–z=9) → `HashMap<signature, List<kata>>`; lookup O(1). Hanya dimuat sekali.
- Slide-tap: encoder menyimpan URUTAN tuts yang disentuh (bukan geometri piksel — pendekatan
  standar 10-key); dekode = lookup signature → kandidat terurut frekuensi; spasi = komit
  saran pertama. Multi-tap: ketuk berulang (siklus + digit di akhir, mis. "abc2"), jeda
  650 ms menutup sesi multi-tap; tahan tuts >450 ms memasukkan angka.
- Voice typing 🎤: SpeechRecognizer (language id-ID, partial results) → teks mengalir ke
  kolom aktif; dikte TIDAK digerbangi Voice Match (ini ketikan, bukan perintah asisten).
- Di luar jangkauan v1.111 (jujur): tidak ada koreksi otomatis/typo recovery yang cerdas,
  tidak ada saklar bahasa Inggris, tidak ada gesture geometri seperti SlideIT asli, belum
  ada pengujian di perangkat nyata. Pengguna keyboard lama mungkin perlu adaptasi.

## Aplikasi GTKeyboard v1.112 (ikon + set default perangkat)

- Ikon aplikasi: `T9KeyboardActivity` (MAIN/LAUNCHER, `@drawable/ic_t9` — squircle gelap
  #14171C + grid titik 10-key; titik kanan-bawah copper #B5765F = voice). Muncul sebagai
  "GTKeyboard" di drawer/grid; membuka layar: info keyboard, status (belum/terpasang/aktif),
  tombol **Aktifkan keyboard** (Settings.ACTION_INPUT_METHOD_SETTINGS) dan
  **Jadikan default** (`InputMethodManager.showInputMethodPicker()` — API publik,
  tanpa izin apa pun; membuka pemilih IME sistem; pengguna tetap yang memilih).
- Pengaturan keyboard di dalam layar: toggle Voice typing, Saran kata (bar 3 kandidat),
  Kapital otomatis — disimpan di SharedPreferences `t9_prefs` dan **dibaca langsung oleh
  T9InputMethodService** (voice_button → mic disembunyikan; suggestions → prediksi nonaktif;
  auto_caps → tanpa kapital otomatis awal kalimat/akhir kalimat).
- Pengaturan launcher → GTKeyboard kini dua aksi: **Jadikan default** (pemilih IME)
  dan **Aktifkan** (setelan enable) — sesuai permintaan: fitur set-default di Pengaturan.
- Jujur: tidak ada aplikasi pihak ketiga/system yang bisa MEMAKSA keyboard default;
  pemilihan akhir selalu oleh pengguna di pemilih sistem atau setelan keyboard.

## GTKeyboard v1.113 (ganti nama dari "Keyboard T9" + tampil di preview)

- Semua label yang DILIHAT PENGGUNA berubah menjadi **GTKeyboard**: label ikon aplikasi,
  label IME (muncul di daftar keyboard sistem), label layanan, status/toast, teks Pengaturan
  launcher & toasts, dan index.html. Identifier internal (nama file, id, kelas R,
  `t9_prefs`, `assets/t9_id.txt`) sengaja TIDAK diubah agar tidak memutus preferensi
  dan state terpasang di perangkat pengguna.
- Preview (index.html) kini menampilkan GTKeyboard: ikon di halaman Super App (di samping
  Jam) dan tile "G" di App Drawer; ketuk membuka layar GTKeyboard di dalam mock (slide-up
  ala Jam): info, status (berubah jadi Aktif setelah "Jadikan default"), tombol
  Aktifkan/Jadikan default, toggle Voice typing/Saran kata/Kapital otomatis.
  Catatan jujur: preview adalah mock statis — "Jadikan default" hanya mengubah status
  visual, bukan memilih keyboard sungguhan.

## GTKeyboard v1.114 (tab Coba keyboard di preview + perbaikan IME)

- Preview: layar GTKeyboard kini bertab — **Kelola** (status/pengaturan seperti v1.113)
  dan **Coba keyboard**: keyboard T9 interaktif di dalam mock (multi-tap 650 ms, kapital,
  spasi/titik, bar saran 3 kandidat, kamus mini demo ±150 kata tersering). Kamus mini =
  demonstrasi; kamus penuh ±31 ribu kata hanya di APK. 🎤 di preview = toast saja.
- APK: `supportsSwitchingToNextInputMethod="true"` DIPINDAH ke `res/xml/method.xml` —
  AOSP membaca atribut itu dari meta-data `<input-method>`, BUKAN dari manifest;
  tombol "pilih keyboard berikutnya" di bilah navigasi kini berfungsi.
  (Atribut manifest dibiarkan — sah di schema, tidak dipakai parser.)
- Catatan diagnosis (belum dikonfirmasi di perangkat): deklarasi IME sudah mengikuti
  aturan parse AOSP (root <input-method>, meta-data android.view.im, permission
  BIND_INPUT_METHOD, android:exported, label+icon). Bila GTKeyboard tidak muncul di
  "On-screen keyboard / Kelola keyboard", kemungkinan: package belum rescan (reinstall),
  pembatalan pada dialog peringatan keyboard, atau jalur setelan OEM (XOS) yang berbeda.

## GTKeyboard v1.115 (ikon muncul di Super App & App Drawer)

- Bug: drawer menyembunyikan SELURUH package kita (`computeDrawerApps` memfilter
  `packageName == packageName`), jadi ikon GTKeyboard tak pernah tampil.
- Perbaikan: filter kini hanya mengecualikan `MainActivity`; GTKeyboard (dan aktivitas
  LAUNCHER lain dalam package) muncul di drawer dengan label dari manifest.
- Super App: item bawaan "GTKeyboard" (ic_t9) — ketuk membuka layar T9KeyboardActivity
  (Intent ke aktivitas dalam package, tanpa extras).

## GTKeyboard v1.116 (keyboard GT-30PRO — redesain total dari citra referensi pengguna)

Pengguna melampirkan gambar keyboard perangkat keras retro ("GT-30PRO": bodi aluminium
brushed, bezel FIELD + tulisan GT-30PRO + grille speaker + lubang mic, baki hitam,
layar hitam kiri-atas, tombol oranye, tuts pelat gading dengan tombol bundar) dan
mendikte peta gestur lengkap. v1.116 mengimplementasikan persis itu.

### Tata letak (APK)
- Bodi aluminium (`gta_body_bg` gradient + bezel bawah: badge FIELD, teks GT-30PRO,
  grille 5 slot, lubang mic), baki near-black (`gta_tray_bg`).
- Baris 1: **layar hitam** (mode abc/Abc/ABC/123 + 3 saran kata + status mic) + tuts
  1 2 3 ⌫; Baris 2: **tombol oranye voice** (span 2) + 4 5 6 0; Baris 3:
  **NAV 4 arah** + ✳ * 7 8 9 #. Tuts = pelat gading rounded-square, tombol bundar
  timbul (gradient `gta_key_*_bg`). Tidak ada tombol tambahan; semua setelan lewat tahan.
- Layar hitam = `SwipeDownFrameLayout` (intercept swipe vertikal tanpa menelan tap tombol saran):
  **gesek bawah = laci aksi cepat** (Setelan / Clipboard / Ganti keyboard); tap saran = sisipkan kata.

### Peta gestur (ambang 18 dp, kalibrasi di Setelan; gesek = 1/2/3/4 = kiri/kanan/atas/bawah)
- Tuts 2–9 (kecuali 7/9): kiri = huruf 1, ketuk = tengah, kanan = huruf terakhir,
  **atas/tahan = angka**, bawah = KAPITAL huruf tengah. 7 & 9 (4 huruf):
  kiri P/W, ketuk Q/X, ketuk 2x R/Y, kanan S/Z, atas/tahan angka.
- 1: kiri `.`, ketuk `,`, 2x `?`, kanan `!`, atas/tahan `1`.
- 0: ketuk = spasi, 2x = Enter/baris baru, kiri/kanan `+`, atas/tahan `0`.
- ✳: ketuk = panel Simbol, 2x / atas = panel Emoji, kiri/kanan = ganti kata saran aktif
  (predik), tap saat panel terbuka = kembali, tahan = menu cepat (Setelan / Satu tangan /
  Bahasa dikte).
- #: ketuk = Shift 1 huruf, 2x = Caps Lock, atas = kunci mode angka 123,
  tahan 1 dtk = Setelan keyboard. (User minta rekomendasi → dipilih versi "layar sentuh"
  dari dua versi spesifikasi yang bertentangan; toggle auto-prediksi tetap ada di layar Setelan.)
- ⌫: ketuk = 1 char, kiri = hapus kata, tahan = hapus berulang.
- Oranye: ketuk = mulai/stop voice typing, tahan ≥320 ms = push-to-talk (lepas = kirim).
- NAV: seret = trackpad kursor (per 20 dp; saat mode pilih, Shift dikirim → memperluas
  seleksi), ketuk = mode pilih, 2x = pilih kata (offset dari buffer penuh, dok ≤100k char).
- Popup kandidat melayang di atas tuts selama gestur (huruf yang akan tersisipkan, live);
  haptik KEYBOARD_TAP saat ambang tercapai (opsional); bunyi klik mekanikal berbeda
  ketuk vs gesek (opsional, default mati).
- Double-tap: diimplementasikan sebagai "eskalasi" (aksi ketuk pertama berlaku langsung,
  ketuk kedua dalam jendela menggantikan/meningkatkan — mis. q→r, `,`→`?`, spasi→Enter),
  sehingga TIDAK ada latensi tap tambahan.

### Setelan (layar GTKeyboard — bagian "GT-30PRO")
Haptik (default nyala) · Klik tuts mekanikal (default mati) · Balik tata letak tangan kiri
(baris di-reverse programatik: layar+oranye+NAV pindah ke kanan) · Satu tangan
(Nonaktif/Kiri/Kanan = lebar 80%, rata tepi) · Jarak gesek 12–30 dp · Kecepatan
double-tap 180–500 ms · Bahasa dikte (id-ID ⇄ en-US, via menu cepat ✳ tahan; kamus tetap
Bahasa Indonesia saja — jujur). Pengaturan di-recreate saat keyboard dibuka kembali;
satu tangan bisa diganti live dari menu cepat.

### Jujur / belum ada
Belum diuji di perangkat nyata (CI = build saja). Dikte bergantung SpeechRecognizer id-ID
setempat. Decoder T9 adalah pencocokan urutan tuts (bukan SlideIT geometri). Clipboard di
laci hanya bekerja bila keyboard = IME default (batasan Android 10+). Pilih kata NAV pakai
setSelection pada offset dokumen (dok >100k karakter bisa meleset). Emoji/simbol di panel
adalah set bawaan (40 simbol, 40 emoji) — bukan seluruh Unicode. Preview (index.html) =
cermin manual: panel Simbol/Emoji/laci/menu ada di kedua sisi; audio klik di preview =
WebAudio bip; haptik preview = navigator.vibrate; voice typing di preview = simulasi UI saja.


## GTKeyboard v1.117 (AKHIRNYA muncul di daftar On-Screen Keyboard)

- Akar masalah v1.111–v1.116 ("tidak muncul di Setelan > On-Screen Keyboard"):
  InputMethodManagerService membangun daftar IME via
  `queryIntentServices(new Intent("android.view.InputMethod"), MATCH_*)`
  (lihat `queryRawInputMethodServiceMap` di AOSP). Layanan GTKeyboard TIDAK punya
  intent-filter untuk action tersebut, jadi tidak pernah lolos query — status meta-data
  (`android.view.im`) selama ini hanya dipakai SETELAH layanan ditemukan, bukan untuk
  menemukannya. Ini sebab sebenarnya; perbaikan ikon/drawer v1.115 tidak berhubungan.
- Perbaikan: `<intent-filter><action android:name="android.view.InputMethod"/></intent-filter>`
  ditambahkan ke `.T9InputMethodService`; ikon IME di daftar diganti `@drawable/ic_t9`;
  `settingsActivity` di `res/xml/method.xml` diarahkan ke `T9KeyboardActivity`
  (setelan GTKeyboard, bukan halaman utama launcher).
- Instal v1.117 lalu buka Setelan > On-Screen Keyboard: GTKeyboard seharusnya muncul
  dan bisa diaktifkan; centang, lalu pilih sebagai default. Bila belum muncul, reboot
  sekali (PackageManager cache).

## GTKeyboard v1.118 (perbaikan pasca-on-device pertama + input angka)

- Jendela IME kini **transparan** (`getWindow().window?.setBackgroundDrawable(TRANSPARENT)` —
  getWindow() memang mengembalikan android.app.Dialog, diverifikasi di android-35):
  area di sekitar bodi melayang menampilkan aplikasi di belakang; bodi diberi margin
  6dp samping / 4dp atas-bawah + radius 20dp.
- Tombol keyboard **lebih tinggi** (IME 250dp → 292dp).
- **Perizinan Mikrofon** ditambahkan di layar GTKeyboard (kartu "Perizinan"):
  status Diizinkan/Belum + tombol Izinkan → requestPermissions(RECORD_AUDIO);
  status disegarkan onResume & onRequestPermissionsResult.
- **Saran kata diurutkan dari yang paling sering dipilih**: preferensi frekuensi
  (`freq_<kata>`) di-bump setiap kata dikomit (ketuk saran / spasi); kandidat diambil
  2x lebih banyak dari kamus lalu diurutkan frekuensi pilihan (desc) → urutan kamus.
  Kamus dasar tetap Bahasa Indonesia (wordfreq).
- **Backspace** kini mengirim KEYCODE_DEL (menghapus karakter di kiri kursor,
  lebih andal lintas editor) dengan fallback deleteSurroundingText(1,0).
- **Input angka diperbaiki**: di mode 123, ketuk tuts 1 dan 0 sebelumnya menghasilkan
  ',' dan spasi — kini semua digit 0–9 menghasilkan digit (guard digitMode di performTap).
- **7 & 9 ditukar** sesuai permintaan: tap = 3 huruf (7=R, 9=Y), ketuk 2x = 2 huruf (7=Q, 9=X).
- Preview (index.html): tinggi tuts 8.6mm, margin mengambang, saran diurutkan dari yang
  paling sering dipilih (localStorage `gt9_freq`), 7/9 sesuai di atas.

Jujur: tetap belum divalidasi otomatis di perangkat — perubahan ini kesimpulan dari
umpan balik on-device pengguna (keyboard sudah tampil & bisa diketik).


## GTKeyboard v1.119 (redesign sesuai foto referensi + perbaikan angka)

Permintaan: (1) input angka setelah tahan tombol muncul di awal kata — harus di kiri
kursor; (2) hapus label mode ("abc") di layar; (3) font layar lebih kecil, boleh 2 baris;
(4) desain keyboard PERSIS seperti foto referensi (font, angka, simbol, warna).

**Perbaikan input angka**: akar masalah — digit dikomit via `commitText` saat kata masih
composing → Android mengganti region composing (angka tersisa/menempel di awal kata).
`commitDirect` kini selalu `flushComposing()` dulu (komit kata yang tersusun) baru digit —
angka mendarat tepat di kiri kursor, sama seperti `insertPunctuation`. Berlaku untuk tahan
tuts angka, gesek atas, dan commit digit pada mode 123.

**Layar**: label mode dihapus total; saran kata kini Montserrat Medium 10sp, maks 2 baris
(lineSpacingMultiplier 1.05); status mic oranye hangat #FFA03C.

**Desain (sampel warna dari foto)**: bodi aluminium perak hangat (gradient #E0DEDC→#8F8C88,
sudut 22dp, stroke #6E6B66); baki hitam pekat (#171512→#060505); layar #080807 dengan
bezel tipis #2C2A26; tuts putih gading (gradient #F3F1EC→#D6D3CB, sudut 13dp); lingkaran
timbul radial (#FFF→#EDECE6→#CBC7BE); key voice: bingkai oranye #FF8214→#D6540A + pil
lebih dalam #E0610C dengan waveform "terukir" gelap #94400A; ikon NAV digambar ulang gaya
ukir (garis + chevron); backspace tag + X; tombol * memakai glyph asterisk Montserrat;
bezel: badge "field" vertikal (rotasi 270), wordmark "GT-30PRO" Montserrat Light
letterSpacing 0.18, grille celah gelap, lubang mic #1A1815. Panel Simbol/Emoji/Menu &
laci aksi cepat ikut di-retune ke terang (kartu krem #F1EFEB, teks #37342F, chip #FBFAF7).

**Font**: Montserrat (OFL 1.1) di-subset (basic Latin + Latin-1, U+2018-2026, panah,
U+2310/23B5/25C4/25BA/2733) — APK: `res/font/montserrat_{light,regular,medium,semibold,bold}.ttf`
masing-masing ~37KB (lisensi OFL disertakan, `res/font/OFL-Montserrat.txt`); preview:
woff2 data-URI (~14KB × 5).

Jujur: preview & APK belum dirender di perangkat pada giliran ini (APK belum diuji on-device;
preview tidak di-screenshot karena environment tanpa browser). Perubahan tampilan murni
drawables/layout — tidak menyentuh logika gestur selain perbaikan commitDirect.

## GTKeyboard v1.120 (match 1:1 dengan foto referensi + voice waveform)

Umpan balik pengguna: warna tombol & jarak antar tuts belum sama; lingkaran dalam tuts
squircle harus lebih kecil + timbul; font = Nunito Sans (terlihat terukir); tombol voice
memakai oranye switch (#F97316); label "(ketuk oranye utk stop)" dihapus; selama suara
terdengar tampilkan gelombang suara di layar; setelah mendengarkan tampilkan kata yang
tertangkap.

- Font diganti Montserrat → **Nunito Sans** (subset OFL, res/font/nunito_*.ttf).
- Teks angka/huruf pada lingkaran diberi efek **terukir** (shadowColor putih alfa +
  offset vertikal 1.1dp pada teks gelap #FF3B3A37).
- Lingkaran tombol diperkecil 54dp → **44dp** + elevation 1.6dp (timbul nyata) dengan
  radial gradient (#FEFEFE → #ECEBEB → #CAC9CA) dan rim #FFB5B4B4.
- Warna tuts datar sampel foto: #DEDDDE→#D4D3D4; fungsi #D9D8D9→#CFCFCF; radius 8dp;
  baki #0F0F0F→#040404; layar #141313; bodi perak #EAE9EA→#9D9C9D; celah antar tuts
  3dp→2dp margin + tray padding 5dp→3.5dp.
- Tombol voice: oranye **switch #F97316** — bingkai gradient (#FF8A3D→#F97316→#C2410C),
  pil cekung (#CF5209→#E8620F→#F97316, stroke #9E4007), waveform terukir gelap #803206.
- **Voice typing rework**: label dihapus; saat mendengarkan konten layar (saran+mic)
  disembunyikan dan layar menampilkan `VoiceWaveView` — 26 batang oranye yang mengembang
  mengikuti amplitudo `onRmsChanged` (level di-smoothing + fase per-batang; mengekspresikan
  nada/intonasi; catatan jujur: onRmsChanged hanya menyediakan volume, bukan frekuensi
  fundamental sejati). Kata parsial ditampilkan realtime di caption bawah layar;
  setelah selesai, teks "Terdengar: …" tampil ±6.5 detik.
- Preview HTML: font-face Nunito Sans, kanvas simulasi gelombang + caption yang sama.

Jujur: masih belum diverifikasi di perangkat; gelombang volume ≠ analisis pitch sejati.

## GTKeyboard v1.121 (koreksi detail pasca-v1.120)

Permintaan: celah antar tuts lebih kecil lagi; warna font huruf/angka/simbol disamakan
dengan referensi; lingkaran tombol 50%; rapatkan jarak angka↔huruf; angka tidak bold.

- Celah: margin tuts 2dp → 1.5dp, tray padding 3.5dp → 3dp.
- Warna glyph disamakan ke sampel foto (near-black #1F1E1C): angka, huruf, caption, *,
  #, ikon backspace/NAV (stroke). Wordmark & grille ikut digelapkan (#434240 / #403F3C).
- Lingkaran tuts 44dp → 38dp (≈50% tinggi tuts).
- Angka tidak lagi bold (nunito_regular); star/hash regular 21/19sp.
- Jarak angka↔huruf dirapatkan: includeFontPadding=false + marginTop -2dp pada caption;
  angka 17sp → 15sp.
- Preview HTML mengikuti: gap .3mm, tray pad .55mm, kapsul 4.25mm, glyph near-black weight 400.

## GTKeyboard v1.122 (permintaan ulang)

Permintaan: ukuran lingkaran/oval di tuts dipertahankan; bentuk tuts squircle seperti
semula; celah antar tuts diperkecil lagi; layar keyboard diberi bingkai tipis warna
sesuai; tombol baru di bawah tombol grid pada preview untuk melihat tampilan keyboard.

- Tuts squircle: radius kembali 8dp → 13dp (Android) dan 1.5mm → 1.9mm (preview).
  Lingkaran timbul tetap 38dp (≈50% tinggi tuts).
- Celah antar tuts diperkecil lagi: margin tuts 1.5dp → 1dp; tray padding 3dp → 2.5dp;
  preview: row gap .3mm → .22mm, tray pad .55mm → .5mm, column gap .45mm → .38mm.
- Layar keyboard (#141313) diberi bingkai tipis dua lapis — ring gelap hangat
  #1C1B1A + stroke #3A3835 (1.5dp) di luar, stroke #262525 (1dp) di dalam; Android:
  drawable `gta_screen_frame` (11dp/9dp radius) menggantikan `gta_black_bg`; preview:
  border #3A3835 + outline #1C1B1A. (gta_black_bg dibiarkan ada, tak dipakai layout.)
- Preview HTML: tombol baru `kbdPreviewToggle` di bawah tombol grid (`.kbd-bar`, cermin
  `.grid-bar`); menekan tombol membuka layar GTKeyboard langsung ke tab "Coba keyboard"
  (toggle buka/tutup; status `aria-pressed` disinkronkan saat tutup via back/Escape/
  swipe-down/icon). Pressed = oranye voice #F97316.

## GTKeyboard v1.123 (tombol pratinjau = keyboard saja)

Permintaan: tombol keyboard di preview hanya menampilkan desain keyboard.

- Tombol `kbdPreviewToggle` tidak lagi membuka layar GTKeyboard (tab Kelola/Coba
  keyboard). Sekarang membuka overlay `kbdOverlay` di dalam layar ponsel preview:
  latar redup (ala IME di atas aplikasi), strip teks tipis hasil ketikan (mirror
  `#gtkKbField`, tersinkron tiap 140 ms), dan keyboard `#gtaKbd` hidup dipindahkan
  apa adanya ke bawah (listener tidak hilang); saat ditutup, keyboard dikembalikan
  ke tab "Coba keyboard" seperti semula.
- Tutup: klik latar redup / tombol kembali / Escape / tombol toggle itu lagi
  (aria-pressed oranye #F97316 saat aktif).
- Tidak ada perubahan Android pada build ini selain versionCode/versionName.

## GTKeyboard v1.124 (keypad persegi, label field 1 kolom)

Permintaan: keypad jadi persegi dengan rounded kecil; tinggi voice key = keypad lain;
tuts (lingkaran di tengah keypad) dipertahankan; label `field` di bingkai bawah
diperkecil agar muat 1 kolom. (Terminologi user: keypad = tombol, tuts = lingkaran.)

- Keypad persegi: lebar keypad = 1/6 lebar konten baki, tinggi = lebarnya.
  Layar & voice = 2 unit (tinggi otomatis sama dengan keypad 1 unit). Android:
  `squarifyKeys()` dipanggil di akhir `applyLayoutOptions()` (mengikuti lebar
  aktual: penuh / satu tangan 80%), men-set tinggi baris = unit px, dan tinggi
  FrameLayout/body/tray = wrap_content (tinggi keyboard = isi, tak lagi 292dp).
  XML rows jadi fallback 64dp. Preview: `aspect-ratio: 1/1` (voice & layar 2/1),
  tinggi baris tetap dihapus.
- Rounded kecil: radius tuts keypad 13dp → 5dp (preview 1.9mm → .8mm).
- Lingkaran (tuts) tetap 38dp — tidak disentuh.
- Label `field` di bingkai bawah diperkecil: 7.5sp → 6sp (preview 1.25mm → .92mm,
  letter-spacing 1.5px → .7px) agar muat 1 kolom.
- Catatan: bila voice key disembunyikan lewat setelan (voice typing off), baris 2
  hanya berisi 4 keypad yang meregang — keypad tidak lagi persegi (limitasi weight).

## GTKeyboard v1.125 (bayangan tuts ala tombol Settings, warna = gambar, grille cekung)

Permintaan (dilampiri gambar referensi):
1. Tuts (lingkaran) diberi bayangan seperti tombol Pengaturan launcher agar timbul.
2. Warna keyboard disamakan dengan gambar referensi.
3. Garis putus-putus (grille) di bingkai bawah dibuat cekung + diposisikan di bawah
   tombol 8 & 9; lubang mic diposisikan di bawah tombol #.
4. Keyboard dinaikkan 5 mm dari bingkai bawah.

- Tuts: elevasi lingkaran 1.6dp → 5dp (sama dengan tombol Pengaturan/Jam/Back di
  MainActivity: OVAL #F2F3F7 + elevation 5dp). Preview: .gta-cap shadow mengikuti
  gaya jam-back (bayangan lembut rgba(80,86,100,.42) + kontak gelap + rim bawah putih).
- Warna = gambar (sampel PIL 1344×756): bodi #EAE9EA→#C9C8C9→#9D9C9D diubah jadi
  #D1D1D0→#C3C2C1→#B0B0AE; wordmark GT-30PRO & label field di bingkai bawah → #5C5B59/#5B5A58
  (sampel ±93); key/voice/tray/screen sudah sama dengan gambar (#DEDDDE/#F97316/#141313).
- Grille cekung: vector digambar ulang — slot gelap #26241F + bibir highlight bawah
  #E9E7E3 (ala slot terukir); target raster menggantikan #403F3C flat. Pos x diukur runtime
  dari lebar baki (`positionBezelExtras`): titik tengah grille = 4.0 unit (di bawah tombol
  8 & 9), lubang mic = 5.5 unit (di bawah tombol #). Preview: grille diganti SVG data-uri
  yang sama + JS `positionBezelExtras()` (getBoundingClientRect), dipanggil saat tab
  "Coba keyboard" / overlay pratinjau dibuka dan saat resize.
- Keyboard naik 5 mm dari bingkai bawah: marginBottom 20dp pada tray (preview:
  margin-bottom .gta-tray = 5mm).

## GTKeyboard v1.126 (warna #EBECF0 ala launcher, voice solid, shadow tuts = gambar)

Permintaan: warna keypad & tuts diubah seperti warna background launcher; tombol voice
oranye dibuat solid; pil voice diberi bayangan agar timbul; tuts diberi shadow seperti
gambar referensi (bukan bayangan tombol Settings — user lebih suka versi gambar).

- Keypad (angka/fungsi/NAV/backspace/*/#): solid #EBECF0 (warna background launcher
  neumorphic). Rim tipis #B9B9BE (angka) / #AEAEB4 (fungsi). Glyph #1F1E1C tetap terbaca.
- Tuts (lingkaran): wajah #EBECF0 (radial #FEFEFE → #EBECF0 → #D8D8DE), rim tipis
  #9E9EA4; bayangan ala gambar digambar di drawable `gta_circle` (view 46dp, wajah tetap
  38dp): halo samping-atas tipis + halo bawah tebal (linear, jatuh ke bawah) + AO bawah
  wajah — elevasi dihapus (shadow tak lagi bergantung pada elevation). Preview: box-shadow
  dua lapis lembut (0 .55mm .85mm rgba(0,0,0,.42) + kontak .16mm), tanpa rim keras.
- Voice: tombol oranye solid #F97316 (gradient dihapus). Pil voice dibuat TUMBUL
  (bukan cekung): gradient #ED6F0F → #FA8130 → #E35A0B (menangkap cahaya di tengah,
  seperti gambar), bayangan jatuh ke bawah via elevation 3dp (preview: drop shadow onto key).

## GTKeyboard v1.127 (mode pilih NAV, cut/copy/paste di ★, voice preview-then-commit)

Permintaan: (1) simbol (`*`/`#`) ukuran & tebal = angka; (2) simbol cut/copy/paste
di bawah bintang (gaya huruf di bawah angka): gesek kiri = potong, gesek kanan = salin,
gesek atas = tempel; ★ tap 1x = mode pilih, tap 2x = panel Simbol; (3) mode pilih aktif →
bintang oranye gelap; kombo select + navigasi panah (NAV): gesek kiri = pilih kata di kiri,
gesek kanan = pilih kata di kanan, gesek atas = pilih semua, gesek bawah = pilih kalimat;
(4) voice typing tidak mengetik langsung — hasil hanya tampil di layar keyboard,
ketuk tombol voice lagi = masukkan teks, tahan = hapus hasil; (5)+(6) jawaban teknis
terlampir di pesan rilis.

- Simbol: `*` & `#` textSize 21sp/19sp → 15sp (sama dengan angka); ikon backspace & NAV
  26/27dp → 24dp; stroke backspace 2.2, stroke NAV 2.1 (ketebalan ikon disamakan angka).
- Ikon cut/copy/paste sebagai sub-label ★ (seperti "ABC" di bawah angka): tiga ikon ukir
  baru (ic_cut = scissors, ic_copy = dua lembar, ic_paste = papan klip, stroke 2.1,
  #1F1E1C, 9dp di APK / .95mm di preview) di bawah glyph `*`.
- Gestur ★: gesek kiri = potong, gesek kanan = salin, gesek atas = tempel
  (`InputConnection.performContextMenuAction(cut/copy)` + `pasteFromClipboard()` yang sama
  dengan QuickBar; gesek bawah = kandidat berikut, menjaga siklus kandidat T9).
  Popup menampilkan "Potong" / "Salin" / "Tempel" / "Kandidat".
- ★ tap 1x = mode pilih (mulai aktif setelah jeda ketuk ganda, delay doubleTapMs+40),
  ★ tap 2x = panel Simbol; tahan ★ = panel Emoji (jawaban pengguna).
  ★ tanpa seleksi aktif tidak lagi membuka Simbol dengan sekali ketuk.
- Mode pilih aktif → ★ oranye gelap: keypad ★ memakai `gta_key_select_bg`
  (#C2410C + stroke #7E3806) dan tuts lingkaran memakai `gta_circle_select`
  (radial #E07A2E → #C2410C → #8F2F05); glyph `*` & ketiga ikon sub-label menjadi
  #FFE3C7. `updateStarSelectionStyle()` dipanggil setiap perubahan selectionMode.
- NAV saat mode pilih: trackpad per-piksel dimatikan; gesek = gestur seleksi
  (kiri = perluas/pilih kata kiri, kanan = kata kanan, atas = pilih semua via
  getTextBefore/AfterCursor(100000) + setSelection(0,len), bawah = kalimat di kursor
  (batas kalimat = `. ! ? \n`)). Pemilihan kata memakai batas `WORD_BREAKS`
  (kata <-> whitespace/tanda baca), termasuk varian memperluas seleksi yang ada.
- Voice typing: `onResults` TIDAK lagi commitText — hasil dibersihkan
  (`normalizeVoiceCommands`), disimpan di `pendingVoiceText`, ditampilkan di caption layar
  keyboard (tanpa batas waktu). Alur: ketuk = mulai; ketuk lagi (saat mendengarkan) =
  berhenti & hasil tampil; ketuk lagi (hasil tampil) = masukkan teks; tahan (hasil tampil) =
  hapus hasil. `cancelDictation` membersihkan pending. Teks tidak pernah mengetik sendiri.
- Perintah suara (jawaban poin 5 & 6 user): SpeechRecognizer tidak mengekspos intonasi,
  jadi tanda baca HANYA lewat perintah lisan — implementasi: "titik" → `.`, "koma" → `,`,
  "tanda tanya" → `?`, "tanda seru" → `!`, "titik dua" `:`, "titik koma" `;`,
  "sama dengan" `=`, "kurung buka/tutup", "garis miring", "baris baru", "plus/minus/tambah/
  kurang/kali/bagi/persen/bintang/pagar". Kata bilangan Indonesia → angka
  ("seratus lima puluh ribu" → 150000; unit berjalan, puluh/ratus diskalakan pada digit
  terakhir, ribu/juta diskalakan pada chunk). Catatan jujur: disambiguasi kata vs angka vs
  simbol tanpa perintah eksplisit tidak bisa diandalkan (mis. "satu" vs "1") — solusi:
  pengguna mengucapkan perintah simbol/angka lisan; intonasi TIDAK bisa dipakai untuk
  tanda baca apa pun di Android (prosodi tidak diekspos API).
- Pratinjau (index.html) dicerminkan penuh: ★ oranye saat mode pilih, ikon sub-label,
  gestur ★ (potong/salin/tempel via clipboard API), NAV select-mode gestures,
  voice preview-then-commit dengan port `normalizeVoiceCommands` (diuji di node:
  "besok saya bayar seratus lima puluh ribu titik" → "Besok saya bayar 150000."),
  hint gesek layar & note gesture diperbarui.

## GTKeyboard v1.128 (voice: masuk otomatis + hitung mundur; rail mode 123/ABC/Sym)

Permintaan (lanjutan v1.127 poin 4): hasil dikte tidak mengetik langsung — hanya tampil
di layar, MAKA masuk sendiri setelah batas waktu (auto-commit, default ON 5 detik,
bisa diubah/dimatikan di Settings); ketuk tuts/voice lain membatalkan mundur; haptic
saat commit otomatis; fokus hilang = pending hangus. Plus: tiga label vertikal di
tepi kanan layar keyboard — `123` (angka), `ABC` (huruf), `Sym` (simbol) — hanya untuk
voice, keypad tidak diubah.

- Auto-commit voice: `KEY_VOICE_AUTO_COMMIT` (default `true`) & `KEY_VOICE_AUTO_COMMIT_SEC`
  (default `5`, chip 2/5/10 detik di Setelan GTKeyboard). Hasil dikte tetap hanya tampil
  di caption; `scheduleVoiceAutoCommit()` memasang `voiceAutoCommitRunnable` pada
  `voiceAutoCommitSec*1000` dan `voiceCountdownTick` tiap 1 detik yang menggambar ulang
  caption sebagai `<teks>\n(masuk otomatis N)`. `commitPendingVoiceText(auto=true)`
  memasukkan teks + `HapticFeedbackConstants.LONG_PRESS` + pesan "Dimasukkan otomatis".
  Ketuk tuts mana pun (`setupKey` ACTION_DOWN) / tombol voice / geser / bersihkan
  menghapus hitung mundur (`cancelVoiceAutoCommit`) dan mengembalikan caption ke teks
  polos; `onStartInputView`/`onFinishInputView`/`cancelDictation` juga membersihkan
  pending & timer — fokus hilang = pending hangus. Caption `maxLines` 2→3.
- Rail mode voice (voice-only, keypad tetap `digitMode`): tiga pill 26×15dp vertikal di
  kanan layar (LinearLayout `kbdVoiceModeRail` di dalam SwipeDownFrameLayout, gravity
  end|center_vertical, paddingEnd 2dp), font Nunito 8.5sp; inaktif #8F8E8A (transparan),
  aktif #FFFFFF di atas pil oranye `gta_voice_mode_active` (#F97316, radius 4dp);
  default aktif = ABC. `KEY_VOICE_MODE`: 0 huruf (ABC) / 1 angka (123) / 2 simbol (Sym).
- Konversi mode-aware di `normalizeVoiceCommands(raw, mode)`: tanda baca lisan
  ("titik/koma/tanda tanya/…") berlaku di SEMUA mode; simbol kata ("plus/kali/persen/…")
  hanya mode Sym; kata bilangan Indonesia → digit ("seratus lima puluh ribu" → 150000)
  hanya mode 123; ABC = huruf apa adanya tanpa konversi angka/simbol. Mengganti mode saat
  ada teks pending → teks mentah (`pendingVoiceRaw`) dinormalisasi ulang langsung dan
  hitung mundur dipertahankan. Haptic `KEYBOARD_TAP` + pesan singkat saat mode diganti.
- Pengaturan (activity_t9_keyboard.xml + T9KeyboardActivity): dua baris baru setelah
  "Voice typing 🎤" — toggle "Masuk otomatis (voice)" (ToggleView `t9VoiceAutoToggle`)
  dan baris chip "Detik hitung mundur" (2/5/10 detik, `gta_chip_on`/`gta_chip_off`,
  drawable baru `gta_chip_on.xml`). Sama seperti pref `t9_prefs` yang dipakai IME.
- Pratinjau (index.html) dicerminkan: rail 123/ABC/Sym kanan layar interaktif,
  `normalizeVoiceCommands` mode-aware (default ABC), auto-commit dengan hitung mundur
  di caption (toggle "Masuk otomatis (voice)" + chip 2/5/10 detik di panel Setelan),
  ketuk tuts/voice membatalkan mundur, pesan "Dimasukkan otomatis".
- Jawaban Wispr Flow (poin "kenapa bisa tanda baca per intonasi"): tidak diimplementasikan
  — Android SpeechRecognizer tidak mengekspos prosodi; Wispr = ASR cloud + label tanda
  baca hasil model + LLM; meniru = kirim audio keluar perangkat, API key di APK, biaya per
  menit, wajib internet. Rekomendasi: tetap perintah lisan + rail mode; bila suatu hari
  diperlukan, spike terpisah (key sendiri, persetujuan privasi, flag debug) — bukan rilis
  keyboard biasa.

## GTKeyboard v1.129 (shadow tuts ala tombol pengaturan, glyph #8B94B4, ikon backspace/NAV lebih tipis, bingkai rail, ikon GT baru)

Permintaan: (1) shadow tuts disamakan dengan shadow tombol pengaturan launcher (gear);
(2) warna font pada tuts disamakan dengan warna glyph ikon Jam di launcher (#8B94B4);
(3) ikon backspace & NAV masih terlalu tebal vs glyph tagar (#) — perkecil lagi;
(4) bingkai untuk memisahkan layar keyboard dengan rail mode voice;
(5) ikon aplikasi keyboard diganti: squircle ala keypad fisik, keypad mini lengkap 12 tuts
    + layar kecil "GT", label GT, tuts baris 2 kiri oranye (posisi tombol voice).

- Shadow tuts: `gta_circle.xml` & `gta_circle_select.xml` — lapisan halo/AO lama dihapus;
  diganti drop shadow diagonal ala `.sa-gear` / elevation gear: offset bawah-kanan
  (item top/left 7dp, gradient radial rgba(80,86,100,…)) + highlight putih tipis atas-kiri
  (offset -1..8dp, radial #E6FFFFFF→transparent). Wajah & rim dipertahankan. Pratinjau:
  `.gta-cap` box-shadow = `calc(.45mm .45mm .9mm rgba(80,86,100,.45), -.2mm -.2mm .5mm
  rgba(255,255,255,.9))`; `:active` = inset shadow ala .sa-gear:active.
- Warna font tuts: semua teks glyph tuts di `ime_t9.xml` #FF1F1E1C → **#FF8B94B4**
  (sama dengan glyph Jam `ic_sa_jam.xml`); ikon tuts (`ic_backspace`, `ic_nav4`, `ic_cut`,
  `ic_copy`, `ic_paste`) di-redraw #FF8B94B4. Voice tetap oranye (#803206 di atas oranye),
  state select tetap #FFE3C7. Pratinjau: `.gta-cap .k/.s`, `.s-icons svg`, backspace & NAV
  SVG → #8B94B4.
- Backspace & NAV: strokeWidth #1F1E1C→#FF8B94B4 dan 2.2/2.1 → **1.5** (≈ ketebalan glyph
  tagar di Nunito regular 15sp); pratinjau SVG 1.9/2 → 1.5, warna #8B94B4.
- Bingkai rail: `gta_rail_frame.xml` baru (rounded rect #FF181715, stroke #FF3A3835 1dp,
  radius 6dp) dipasang sebagai background `kbdVoiceModeRail`; rail kini height
  wrap_content (mengikuti 3 pil) dengan layout_marginEnd 3dp; caption tetap
  layout_marginEnd 27dp sehingga area layar/teks dan rail terpisah jelas.
  Pratinjau: `.gta-moderail` border 1px #3A3835 + radius 6px + background #181715,
  vertikal terpusat.
- Ikon GTKeyboard baru (`ic_t9.xml` APK & `GTKEYBOARD_ICON` pratinjau): squircle gelap
  #FF14171C berbingkai #FF2E2D2A; layar mini (#FF1B1A17, stroke #FF3A3835) berisi
  "GT" oranye #F97316 ("G" = busur terbuka + spur, "T" = batang atas + tangkai); keypad
  mini 3×4 tuts #EBECF0 (tuts baris 2 kiri oranye, meniru posisi tombol voice); ikon ini
  dipakai untuk GTKeyboard di switcher & header Setelan GTKeyboard (activity_t9_keyboard.xml),
  Super App preview, dan drawer.


## GTKeyboard v1.130 (tuts = tombol pengaturan launcher: tanpa outline, shadow sama)

Permintaan: "Buat tuts seperti tombol pengaturan launcher, Tanpa outline dengan shadow
yg sama."

- Wajah tuts (`gta_circle.xml`, `gta_circle_select.xml`): flat #F2F3F7 (mode pilih:
  #C2410C), rim/outline dihapus; shadow tetap shadow gear launcher (offset diagonal
  bawah-kanan + highlight tipis atas-kiri). Body key (`gta_key_bg`, `gta_key_func_bg`,
  `gta_key_orange_bg`, `gta_key_select_bg`): stroke 1dp dihapus — tuts menyatu polos di
  atas tray hitam, dipisah hanya oleh shadow seperti tombol gear.
- Pratinjau: `.gta-cap` wajah flat #f2f3f7 + `border: 0` (sudah shadow gear sejak
  v1.129); select = flat #c2410c; body `.gta-key`/`.gta-key-func`/`.gta-key-voice`/
  `.gta-key-func.sel`: border dihapus (sudah) dan hard edge/inset highlight dihapus —
  kini flat tanpa shadow/outline, persis cermin APK; pemilah tuts satu sama lain hanya
  wajah flat + shadow gear pada tuts lingkaran.

## GTKeyboard v1.131 (ikon cut/copy/paste diperkecil + jarak antar ikon dikurangi)

Permintaan: perkecil glyph ikon cut/copy/paste (sub-label ★) dan kurangi jarak antar
ikon. APK: ikon 9dp → 7dp, spacer 4dp → 2dp. Pratinjau: svg .95mm → .72mm, gap
.5mm → .3mm.

## GTKeyboard v1.132 (jarak ikon cut/copy/paste diperkecil lagi)

Permintaan: kurangi lagi jarak antar ikon cut/copy/paste (sub-label ★). APK: spacer
2dp → 1dp. Pratinjau: gap .3mm → .12mm.

## GTKeyboard v1.133 (keyboard digambar 1 cm di atas dasar layar)

Permintaan: naikkan keyboard 1 cm. APK: `ime_t9.xml` root FrameLayout diberi
`paddingBottom="38dp"` (1 cm ≈ 37,8dp) — keyboard melayang 1 cm di atas tepi bawah
layar (area transparan di bawah keyboard memperlihatkan isi app di belakang).
Pratinjau: `.kbd-overlay-slot` (overlay keyboard di layar GT-30PRO) bottom 1.2mm →
11.2mm; perubahan ini tidak memengaruhi keyboard pada pane "Coba ketik" (alur dokumen).

## GTKeyboard v1.134 (elemen bingkai bawah naik, font rail lebih kecil, glyph ★ = warna angka, ketuk di luar = tutup)

Permintaan: (1) naikkan posisi semua elemen di bingkai bawah; (2) perkecil font di
rail 123/ABC/Sym; (3) warna glyph `*` disamakan dengan warna angka; (4) ketuk di luar
keyboard = keluar dari keyboard.

- Bingkai bawah (bezel): jarak baki hitam → bezel 20dp → 8dp (pratinjau 5mm → 2mm);
  semua elemen (`field` rotated, `GT-30PRO`, grille, lubang mic) ikut naik ±12dp.
- Rail: font 8.5sp → 7sp (APK) / 8.5px → 7px (pratinjau). Quick bar Setelan/Clipboard/
  Ganti tetap 8.5sp.
- Glyph `*`: akar masalah = `updateStarSelectionStyle()` me-reset warna tuts star saat
  mode pilih nonaktif ke 0xFF1F1E1C (warna lama) — diubah ke 0xFF8B94B4 (warna angka),
  sehingga `*` selalu sama dengan angka; mode pilih tetap #FFE3C7 di atas oranye.
- Ketuk di luar keyboard: `ime_t9.xml` mendapat View `kbdOutsideTap` (strip bawah 38dp,
  transparan, clickable) — ketuk pada strip = `requestHideSelf(0)` (fallback: kirim
  KEYCODE_BACK). Strip di bawah keyboard (1 cm, v1.133) kini berfungsi sebagai tombol
  tutup keyboard. Di pratinjau, mengetuk area di luar keyboard pada overlay sudah
  menutup overlay (backdrop). Ketukan pada area kosong baki tidak menutup keyboard.

## GTKeyboard v1.135 (bingkai bawah naik 8dp, sisi siku, ★ hanya glyph oranye, ⌫ swipe kanan/atas/bawah, NAV swipe+tahan)

Permintaan (4 poin + 1 bug + 2 penyempurnaan gesture):

1. Bingkai bawah (bezel: field, GT-30PRO, grille, lubang mic) dinaikkan 8dp — padding
   bawah bodi `gta_body_bg` 5dp → 13dp (pratinjau 1.1mm → 2.4mm). Koreksi catatan v1.134:
   perubahan margin baki tidak menaikkan elemen bezel; perubahan ini yang benar-benar
   mengangkat elemen tersebut.
2. Sisi bawah bingkai keyboard dibuat tidak melengkung: sudut bawah-kiri & bawah-kanan
   `gta_body_bg` (APK) dan `.gta-body` (pratinjau) → 0dp/0; sudut atas tetap 20dp/3.4mm.
3. Backspace: swipe kanan = hapus karakter di KANAN kursor (`KEYCODE_FORWARD_DEL`,
   fallback `deleteSurroundingText(0,1)`); swipe atas = hapus SELURUH teks di kolom
   (stash disimpan di `lastDeletedAll`); swipe bawah = kembalikan teks yang dihapus
   (`commitText` + `setSelection` tepat setelah ujung teks). Swipe kiri (kata) tidak berubah.
   Pratinjau: fwd-delete hanya efektif untuk seleksi/caret mid-field; delete-all & undo
   tersimpan di `lastDeletedAllPreview`.
4. Bug terhapusnya karakter TERAKHIR (bukan kiri kursor): `setComposingText` selalu
   menulis ulang SEBAGAI TEKS KOMPOSING dan menempatkan kursor di ujung, jadi backspace
   membaca buffer dari belakang. Perbaikan: `navStep()` melakukan `flushComposing()` saat
   kursor dipindah NAV — komposing di-komit di posisi lama; backspace lalu menghapus via
   `deleteSurroundingText(1,0)`/KEYCODE_DEL yang membaca karakter di KIRI kursor.
5. ★ (bintang): HANYA glyph `*` yang oranye saat mode pilih aktif (0xFFC2410C); bodi tuts,
   wajah lingkaran, ikon cut/copy/paste TIDAK berubah oranye (permintaan: "bukan tombolnya,
   hanya glyph"). Mode pilih lain (NAV, dll) tidak berubah.
6. Glyph `#` berubah oranye (0xFFC2410C) saat kapital aktif (shift atau caps lock);
   `updateHashCapsStyle()` dipanggil dari `refreshSuggestions()`.
7. NAV: swipe (melewati slop) + tahan = kursor bergerak terus menerus ke arah swipe
   (APK: `navRepeat` tiap 45ms setelah delay 160ms, horizontal & vertikal; pratinjau:
   hanya horizontal karena trackpad pratinjau juga hanya horizontal). Trackpad berhenti
   sesaat setelah swipe terdeteksi; mode pilih tetap mengirim aksi NAV saat tap.
8. Ketuk 2x pada `0`: Enter selalu commit "\n" — TIDAK lagi `performEditorAction`
   (penyebab keyboard tertutup: aksi `IME_ACTION_DONE` mengakhiri input).
9. Swipe bawah pada tuts 2–9 = tap 1x (tuts 3 huruf: 2,3,4,5,6,8 → huruf tengah) atau
   tap 2x (tuts 4 huruf: 7 PQRS → Q, 9 WXYZ → X); menggantikan gesek bawah = kapital.
   Popup gesek bawah menampilkan huruf yang akan diketik.
10. drawables `gta_key_select_bg` / `gta_circle_select` masih ada namun tidak lagi
    direferensikan kode (mode pilih STAR = hanya glyph oranye).

## GTKeyboard v1.136 (NAV swipe sekali = 1 langkah; teks layar berhenti di kiri rail; prediksi pelengkapi prefix)

Permintaan: (1) [koreksi user atas v1.135] swipe sekali pada NAV menggeser kursor
satu langkah sesuai arah; (2) teks layar keyboard lebih kecil/sempit, hanya sampai sisi
kiri bingkai rail (123/ABC/Sym); (3) tambahkan prediksi melengkapi huruf (mis. ketik "ba"
→ baju/baru). Swipe bawah tuts 4 huruf (7=Q, 9=X) SUDAH sesuai di v1.135 — tidak ada
perubahan kode; user mungkin menguji build lama.

1. NAV: saat gesek terdeteksi (slop terlampaui) && !selectionMode, kirim SATU dpad step
   ke arah gesek; tahan lalu berlanjut terus (delay awal 400ms, lalu tiap 45ms).
   Mode pilih tetap memakai aksi NAV saat tap (kata kiri/kanan/semua/kalimat).
   Pratinjau: swipe sekali = caretMove 1 (horizontal); hold tetap interval 45ms.
2. Teks layar (saran/kata) dibatasi sampai sisi KIRI bingkai rail: `kbdScreenContent`
   paddingEnd 6dp → 34dp (rail ≈30dp + margin 3dp); caption marginEnd 27dp → 0dp
   (tercakup paddingEnd konten). Pratinjau: `.gta-sugs` padding-right 9mm; `.gta-voicecap`
   sudah berhenti sebelum rail (right .8mm+27px, dipertahankan).
3. Prediksi pelengkapi (APK): `T9Dictionary.prefixSuggestions(digits, limit)` —
   kata kamus terurut frekuensi (urutan file) yang SIGNATURE-nya diawali digit yang
   diketik ("22" → baru/baju/… selain exact "2278"); dipanggil dengan kandidat
   CANDIDATE_COUNT*6 lalu di-rank dengan boost frekuensi belajar (`rankCandidates`).
   Pratinjau: pencocokan `signature.indexOf(digits) === 0`; kamus mini demo
   diperkaya 28 kata (baju, bangun, bahasa, …), tetap terurut frekuensi.
   Catatan: ketikan "ba" default menampilkan baru/bahasa/barat (paling sering di wordfreq);
   "baju" naik setelah dipilih beberapa kali (learned freq).

## GTKeyboard v1.137 (gesek bawah 2-9 = tambahan huruf; rail 123/ABC/Sym untuk ketikan biasa)

Permintaan: (1) v1.135 gesek bawah hanya MENGGANTI huruf terakhir (tidak menambah) —
perbaiki; (2) rail 123/ABC/Sym sebelumnya hanya untuk voice typing, sekarang juga untuk
ketikan biasa.

1. Gesek bawah pada tuts 2–9 = MENAMBAH huruf (seperti ketuk, bukan mengganti):
   7 → q, 9 → x, lainnya → huruf tengah (2–6, 8). Tap 2x (mengganti huruf ke huruf kedua)
   tetap berfungsi seperti semula. Popup gesek bawah tidak berubah.
2. Rail 123/ABC/Sym kini juga mengatur mode KETIKAN, selain mode konversi voice:
   - 123 → mode angka (digitMode=true, sama dengan # gesek atas); panel ditutup.
   - ABC → mode huruf (digitMode=false); panel ditutup.
   - Sym → digitMode=false + buka/tutup panel Simbol (toggle).
   - Highlight rail terpadu dengan prioritas: digitMode > panel Simbol terbuka > voiceMode
     (jadi status tampil konsisten; voice normalization tidak berubah).
   - Disinkronkan dari: setVoiceMode, toggleDigitMode, showPanel, hidePanel,
     dan render() di pratinjau.
   Catatan: ketik Simbol tetap melalui panel (ketuk simbol = sisip; ABC/2x-tap tutup).

## GTKeyboard v1.138 (bingkai bawah lebih ramping; tahan NAV = Setelan; prediksi kata — status)

Permintaan: (1) bingkai bawah terlalu tinggi → perkecil&pendekkan; (2) kenapa prediksi
kata belum muncul di layar keyboard?; (3) tahan NAV = buka pengaturan keyboard.

1. Bingkai bawah (bezel) diperkecil: APK paddingTop 5dp→2dp, field 15x27→12x20dp
   (teks 6→5sp), GT-30PRO 15sp→11sp & letterSpacing 0.18→(tetap), spacer 40→32dp,
   grille 78x7dp→64x5dp, gap 14→10dp, lubang mic 7→5dp, padding bawah bodi 13dp→9dp.
   Pratinjau: `.gta-bezel` padding/min-height mengecil (5.6mm→4mm), `.gta-field`,
   `.gta-model` (2.1mm→1.5mm), `.gta-grille` (19.8x1.11mm→15x0.85mm), `.gta-michole`
   (.95mm→.68mm), `.gta-body` padding bawah 2.4mm→1.7mm.
2. Prediksi kata: tidak ada bug teridentifikasi. Pratinjau teruji (node): ketik 2-2 →
   baju/bangun/bahasa. APK: kamus t9_id.txt (±30.7 ribu kata, terurut frekuensi)
   prefix-matched sejak v1.136; "Saran kata" default ON (Settings → GTKeyboard).
   Yang mungkin terjadi: (a) perangkat user di build ≤v1.135 (prediksi prefix baru ada
   di v1.136); exact-match lama tidak menampilkan apa pun untuk awalan kebanyakan kata;
   (b) toggle Saran kata di Setelan mati; (c) user berharap teks prediksi tampil
   inline di field (saat ini kandidat tampil di strip saran 3 slot; literal tetap
   ditampilkan sebagai teks komposing). Butuh jawaban user untuk memilih perbaikan.
3. Tahan NAV (tanpa gesek, gestureDir==0) = buka Setelan GTKeyboard (`openKeyboardSettings()`);
   saat NAV digesek, NAV tetap mode kursor. Pratinjau: ketuk tab manajemen + toast.

## GTKeyboard v1.139 (getar pada ketukan tuts; log bila kamus gagal muat)

Permintaan: "Kenapa haptic feedback belum ada? saran atau prediksi belum ada."

- Haptic: APK hanya memicu `tick()` saat gesek/tahan/ketuk saran — getar TIDAK pernah
  terjadi pada ketukan tuts biasa. Sekarang ACTION_UP pada jalur tap memanggil `tick(v)`.
  Pratinjau: `haptic(false)` juga dipanggil pada jalur performTap (sebelumnya hanya
  gesek/tahan). Catatan: di pratinjau, getar butuh `navigator.vibrate` — tersedia di
  browser mobile; di desktop/artifact tidak berbunyi/bergetar (diabaikan diam-diam).
- Kamus gagal muat: `T9Dictionary.ensureLoaded` kini menulis logcat WARNING
  ("T9Dictionary: kamus T9 gagal dimuat") bila `assets/t9_id.txt` tidak bisa dibuka —
  rute paling mungkin penyebab strip saran selalu kosong di perangkat tertentu.
- Analisis jalur saran APK tidak menemukan bug (kode prefix-match v1.136 benar,
  asset ter-commit dan terpaket, toggle Saran kata default ON, store t9_prefs sama
  dengan Setelan). Pertanyaan terbuka untuk user: muncul strip 3 kandidat di layar?
  device ≤ v1.135? apakah mode voice/digitMode aktif? Lihat balasan.

## GTKeyboard v1.140 (getar via Vibrator API; prediksi = teks hantu inline di kolom teks)

Permintaan: haptic masih belum terasa & tambahkan ke pengaturan keyboard; prediksi belum
muncul di perangkat (v1.139) → tampilkan sebagai teks hantu di kolom teks.

1. Haptic: mesin getar diganti dari `View.performHapticFeedback` (bergantung setelan
   touch feedback sistem — pada perangkat ini tidak menghasilkan getaran) ke **Vibrator
   API** (izin `VIBRATE` ditambahkan): one-shot 10ms (ringan) / 25ms (kuat: hold &
   ketuk saran), API 26+ `VibrationEffect`, API 31+ `VibratorManager`, fallback
   performHapticFeedback bila Vibrator gagal. Toggle "Umpan balik haptik" sudah tersedia
   di Setelan GTKeyboard (default ON) — tidak ditambah lagi, karena toggle bukan
   masalahnya.
2. Prediksi inline (teks hantu): teks komposing = huruf ketikan (warna normal) +
   akhiran kandidat terpilih (warna **abu-abu muda #9AA0A6**, Spannable
   ForegroundColorSpan) — terlihat langsung di kolom teks saat mengetik. Kompatibel
   dengan backspace/NAV (flush saat gesek mengkomit huruf tanpa akhiran hantu) dan
   spasi komit kandidat. Kandidat tetap seperti sebelumnya (strip 3 + learning).
3. `replaceLastWith`: deleSurroundingText kini SETELAH flush komposing — akhiran
   hantu tidak lagi ikut terhapus (urutan sebelumnya salah sejak teks hantu ada).
4. Pratinjau: ghost inline tidak direplikasi (textarea tidak bisa menampilkan dua warna);
   pratinjau tetap menampilkan prediksi di strip saran.

## GTKeyboard v1.141 (diagnostik: visibilitas gagal muat kamus)

Semua fitur yang terlontar pekan ini (haptic Vibrator, teks hantu, strip saran, prediksi
prefix) dikabarkan "belum bekerja" di perangkat — pola kegagalan total serentak.
Dugaan: (1) proses IME tidak dibuat ulang setelah APK di-update (kode lama masih
melayani — di Android IME hidup sebagai proses persisten; upgrade tidak me-restart
ike); (2) atau kamus `t9_id.txt` gagal dimuat saat runtime.

Perubahan (diagnostik, bukan fitur baru):
- T9Dictionary mencatat `loadError`; sukses dicatat via logcat
  ("T9Dictionary: kamus T9 dimuat: N kata").
- Bila kamus gagal dimuat, status kecil di keyboard menampilkan pesan
  "Kamus gagal dimuat — saran/prediksi tidak aktif (cek logcat: T9Dictionary)"
  setiap input dimulai — alih-alih strip kosong tanpa penjelasan.

## GTKeyboard v1.142 (penanda versi & statistik kamus saat keyboard dibuka; getar tap 16ms)

Semua gejala "belum berubah" di perangkat (haptic Vibrator, teks hantu, strip saran)
masih sama setelah update — mencurigakan bahwa keyboard berjalan kode lama atau kamus
tidak termuat dengan senyap. Perubahan:
- Setiap keyboard dibuka, status kecil menampilkan "GTKeyboard v1.142 · kamus N kata"
  (atau "Kamus gagal dimuat…" bila gagal) selama ±3.8 detik. Satu-satunya cara
  memastikan build yang tampil di perangkat memang baru + status kamus secara langsung.
- Getar ketukan tap 10→16ms (kuat 25→30ms) agar terasa.

## GTKeyboard v1.143 (AKAR BUG: prediksi/teks hantu/strip — kata tidak pernah di-clear daftar)

`T9Dictionary.ensureLoaded()` mengisi `wordsInOrder` (30k+ kata) lalu — sisa refactor —
memanggil `wordsInOrder.clear()` tepat sebelum keluar. `prefixSuggestions()` (dipakai
refreshSuggestions → strip 3 kandidat, kandidat teratas untuk teks hantu & prediksi)
meng-iterasi `wordsInOrder` sehingga **selalu mengembalikan daftar kosong**.
Akibatnya: strip kosong, teks hantu tidak muncul, prediksi tidak ada — di semua build
sejak prediksi prefix diperkenalkan (gejala sejak awal pelaporan "saran tidak ada").
Penanda v1.142 ("GTKeyboard v1.142 · kamus 0 kata") membuktikan kamus terbaca normal
(tidak ada loadError) tetapi daftarnya kosong — menunjuk langsung ke clear() ini.

Perbaikan: hapus `wordsInOrder.clear()` (sigToWords tetap di-rebuild dari acc).
Bump VC145 / "1.143".

## GTKeyboard v1.144 (haptic diperkuat; uji getar di pengaturan; status menyebut haptik mati)

Laporan "Haptic feedback belum terasa" (v1.142–1.143). Kode tick() terbukti terpanggil
setiap tap non-gesture & prefs KEY_HAPTIC benar (t9_prefs, default on), izin VIBRATE ada.
Kemungkinan tersisa: amplitudo default terlalu lemah / perangkat+OEM menekan haptik app.

Perubahan:
- Tangkapan getar tap: amplitudo penuh 255 (API 26+), durasi 20/40ms — terkuat yang
  diizinkan tanpa bergantung pada tuning motor OEM.
- Setelan GTKeyboard → "Umpan balik haptik": menghidupkan toggle kini memicu getar uji
  45ms — bila tidak terasa, masalahnya di sistem/perangkat, bukan di keyboard.
- Deskripsi toggle diperbaiki (setiap ketukan, bukan hanya gesek).
- Status kecil keyboard menyebut "getar MATI — Setelan GTKeyboard → Umpan balik haptik"
  bila KEY_HAPTIC=false (dulu hanya versi+kata kamus).
Bump VC146 / "1.144".

## GTKeyboard v1.145 (VC147) — paket 9-kandidat, kamus belajar, tombol 1, haptik 250ms

Permintaan pengguna setelah v1.144 terbukti memuat kamus ("GTKeyboard v1.145 · kamus
30ribuan kata" — fix v1.143 berhasil; strip kandidat & teks hantu ikut hidup):

1. **Haptic lebih panjang**: ketukan tap & fallback 20→250ms (amplitudo tetap 255;
   getar uji di pengaturan juga 250ms).
2. **Layar keyboard = grid 3 kolom × 3 baris (9 kata)**: strip 3 kandidat diperluas
   menjadi GridLayout kbdSugGrid (kbdSug1..9); CANDIDATE_COUNT 3→9; 9 sel bisa
   diketuk untuk komit. Teks layar dimulai dari kiri atas (kbdScreenContent
   gravity top|start; caption voice & gelombang suara top-left & berhenti di kiri
   bingkai rail; paddingEnd 34dp).
3. **Kamus bertambah dari input**: T9Dictionary memuat `filesDir/user_dict.txt`
   (kata pengguna) & menulis kata baru ke sana (a-z/apostrof/strip, ≥2 huruf).
   flushComposing & commitPendingVoiceText memanggil learnWord. Kata tersebut ikut
   muncul di strip/prediksi. Frekuensi pilihan (bumpLearnedFreq saat komit literal)
   menentukan urutan — prediksi berbasis kata yang sering dipilih.
4. **Tombol 1**: ketuk = ","; ketuk 2× = "." (dulu "?"); gesek kiri = "?"
   (dulu "."); gesek kanan = "!" (tetap); gesek atas = "1" (tetap); tahanan = "1".
5. **Auto-commit teks suara dipercepat**: default 5→1 detik; chip Setelan 2/5/10 →
   1/2/5 detik (coerceIn(1,5)).

Layout APK & pratinjau index.html disinkronkan (grid 3×3, kamus belajar localStorage
gt9_userdict, auto 1 dtk, haptik 250ms, tombol 1, caption kiri atas).
Bump VC147 / "1.145".

## GTKeyboard v1.146 (VC148) — spasi tidak lagi memilih saran

Laporan: "spasi selalu memilih kata yang disarankan" — kini kata hanya masuk ke kolom
bila diketuk di layar (grid 3×3 kbdSug1..9 → commitWord). onSpaceKey() hanya flush
l literal yang diketik apa adanya + spasi. (Pratinjau index.html ikut disinkronkan.)
Bump VC148 / "1.146".

## Launcher v1.147 (VC149) — glyph GTKeyboard ala Jam; search bar: apps selalu tampil + baris saran

1. **Ikon aplikasi GTKeyboard → glyph ala kit (sama seperti Jam / ic_sa_jam)**: siluet flat
   monochrome #8B94B4 (bodi keyboard rounded-rect) + knockout tuts #EBECF0, 47.25dp
   viewport 48, group scale 1.05, tanpa stroke. Dipakai: manifest (activity GTKeyboard
   & IME icon) + ikon Super App grid (sebelumnya ic_t9 detail; file ic_t9 dipertahankan
   untuk header Setelan GTKeyboard).
2. **Search bar**: ikon aplikasi TIDAK lagi disembunyikan saat mengetik — semua aplikasi
   selalu tampil di halamannya (filter visibility dihapus). Sebagai gantinya:
   - baris saran aplikasi di ATAS search bar (HorizontalScrollView + HorizontalScrollView
     > LinearLayout, di atas barContainer), muncul saat query non-kosong; tiap chip =
     tile #F2F3F7 rounded + ikon (ikon asli aplikasi / glyph bawaan) + nama (maks 8,
     scroll horizontal);
   - ketuk chip = kosongkan kolom cari, tutup keyboard, buka aplikasinya;
   - query tidak cocok = teks redup "Tidak ada aplikasi cocok";
   - tombol Search di keyboard = buka saran teratas (bila ada);
   - "Auto-buka hasil pencarian tunggal" + toggle-nya DIHAPUS dari setelan (digantikan
     saran; memuat otomatis dihapus karena berlawanan dengan browsing bebas).
Bump VC149 / "1.147".

## Launcher v1.148 (VC150) — tiga saran pencarian: urut frekuensi, chip Google, tutup cepat

Menindaklanjuti saran v1.147:
1. **Saran diurutkan dari yang paling sering dibuka** — appOpenFreq (prefs app_open_freq_*);
   dihitung di jalur buka konkret (grid/saran/tombol Search/popup) — drawer pakai nama
   paket, Super App pakai key ("jam"/"gtkeyboard"). Urutan saran (dan saran teratas saat
   tombol Search) kini frekuensi desc, lalu alfabet/urutan bawaan.
2. **Chip terakhir "Cari" (Google)** — selalu tampil di akhir baris saran; ketuk =
   kosongkan kolom + tutup keyboard + ACTION_WEB_SEARCH (fallback URL google.com/search).
3. **Tutup cepat** — gesek ke bawah (vertikal-dominan) pada baris saran menutup baris
   + keyboard; tombol × (ic_close #A3A8B2, end|center_vertical di search bar) mengosongkan
   query (baris saran & × ikut hilang lewat afterTextChanged).
Bump VC150 / "1.148".

## Launcher v1.149 (VC151) — HOTFIX: crash saat startup (VectorDrawable tanp apath)

Laporan crash (Resources$NotFoundException → "no path defined") pada build v1.147/v1.148:
ikon `ic_sa_gtkeyboard` ditulis dengan elemen `<rect>`; VectorDrawable Android HANYA
mendukung `<group>`/`<path>`/`<clip-path>` → inflate gagal di SoftTileView saat
buildSuperAppPage (onCreate) → aplikasi crash langsung. aapt2 link tidak memvalidasi
ini & CI tidak menjalankan app — celah dua lapis.

Perbaikan: seluruh geometri glyph (bodi + 11 tuts) dikonversi ke path (rounded-rect
via arc). Audit: semua file drawable ber-root <vector> kini diverifikasi hanya memuat
group/path/clip-path dan minimal satu <path>.
Bump VC151 / "1.149".

## Launcher v1.150 (VC152) — glyph gear ala Jam; glyph voice oranye kit; FAB voice overlay di modul bawaan

Permintaan:
1. **Glyph ikon pengaturan launcher (gear)**: warna #FF55524D → #8B94B4 (glyph
   monochrome flat sama dengan Jam / ic_sa_jam).
2. **Glyph ikon voice command**: stroke gelap-cokelat #FF803206 → #F97316
   (oranye flat kit — sama dengan tombol voice/switch gta_key_orange_bg /
   gta_voice_mode_active / gta_chip_on). Asumsi: "glyph lingkaran orange" =
   oranye tombol voice kit (#F97316); bukan aksen copper keyboard (#B5765F).
3. **Tombol voice command selalu tampil sebagai overlay** untuk aplikasi bawaan
   launcher: ImageView baru `moduleVoiceFab` di level homeRoot (sibling Jam/
   Pengaturan, di atas keduanya), gaya raised oval #F2F3F7 + animasi sink
   (ikut daftar applyRaisedButtonStyle), posisi bawah-tengah margin 24dp,
   klik = onVoiceButtonTapped (identik tombol voice bar). Tampil HANYA saat
   modul bawaan terbuka (Jam / Pengaturan); disembunyikan di Super App/home
   (bar sudah punya tombol voice). updateModuleVoiceFab() dipanggil di
   open/closeSettings & open/closeJam.
   Catatan: GTKeyboard (aktivitas terpisah) tidak bisa di-overlay in-app —
   butuh overlay sistem terpisah; tidak termasuk.
Bump VC152 / "1.150".

## Launcher v1.151 (VC153) — Smart Edge: panel tepi melayang (volume + kecerahan) & gesture yang dapat diatur

Fitur baru khas Samsung Smart Edge versi GT (terang, neumorphic kit):
handle tipis di tepi kanan layar, selalu tampil di atas SEMUA aplikasi
(overlay sistem TYPE_APPLICATION_OVERLAY via WindowManager — pola tombol mata;
tanpa service/notifikasi; muncul ulang otomatis tiap launcher hidup / onStart).

Isi panel:
- Panel cepat (ketuk handle): slider volume media (STREAM_MUSIC, tanpa ijin),
  slider kecerahan sistem (0–255; butuh izin "Ubah setelan sistem"/WRITE_SETTINGS;
  menggesernya otomatis mematikan auto-brightness — mode manual seperti Android),
  chip "Bisu media" + chip "Otomatis" (toggle kecerahan otomatis).
- Panel audio lengkap (tekan lama handle): slider Media/Dering/Alarm/Notifikasi,
  toggle "Jangan ganggu" (butuh izin khusus "Akses Jangan ganggu"/Notification
  Policy Access; jika belum ada -> buka halaman ijin sistem), tombol "Bisu semua"
  (media+dering+notifikasi; ALARM sengaja tidak disentuh — konvensi mode senyap
  Android).

Gesture handle (semuanya dapat diubah di Pengaturan > Panel tepi Smart Edge):
- Ketuk = buka/tutup panel · Ketuk 2× = bisu media · Tekan lama = panel audio
  lengkap · Geser ←/→ = kecerahan −/+ · Geser ↑/↓ = volume media +/− ·
  Tahan lalu geser vertikal = pindahkan posisi handle (tidak dapat diatur;
  posisi tersimpan di prefs).
- Aksi yang bisa dipilih per gesture: panel cepat, panel audio lengkap, volume
  naik/turun, bisu media, kecerahan naik/turun, kecerahan otomatis, DND,
  buka Pengaturan Launcher, buka Super App, tidak ada.
- Panel tutup: tombol ×, ketuk area luar kartu, atau ketuk handle lagi.
  Kartu panel konsumsi ketukan; scrim transparan di sisa layar.

Ijin baru di manifest: WRITE_SETTINGS (kecerahan) & ACCESS_NOTIFICATION_POLICY
(DND) — keduanya jenis "halaman ijin khusus", sekali aktif langsung jalan.
Volume dering/alarm/notifikasi tanpa ijin.

Arsitektur:
- EdgeHandleView.kt — pil raised #F2F3F7 digambar programatik (canvas), 3 garis
  grip #8B94B4 (oranye #F97316 saat panel terbuka); deteksi gesture
  (tap/double/hold/swipe; tahan>140ms+geser vertikal = pindah posisi);
  denyut + haptic saat gesture dikenali.
- SmartEdgeController.kt — orkestrator: overlay (handle + 2 panel), prefs
  (launcher_settings: smart_edge_enabled default TRUE, smart_edge_y, aksi gesture,
  snapshot volume saat bisu), AudioManager/Settings.System/NotificationManager,
  toast umpan balik.
- Panel XML: view_smart_edge_panel.xml, view_smart_edge_audio_panel.xml;
  seekbar kit: gta_seekbar.xml (track #D8D9DE, fill #F97316) + gta_seekbar_thumb.xml;
  panel bg: gta_edge_panel_bg.xml (radius sisi kiri saja).
- Pengaturan Launcher: section "Panel tepi Smart Edge" — toggle master (default ON),
  7 baris "AKSI GESTURE" (ketuk baris → dialog radio), baris Posisi handle
  ("Ke tengah"), baris Reset gesture.
- Glyph #8B94B4 flat baru: ic_volume, ic_mute, ic_brightness, ic_bell, ic_alarm,
  ic_notif, ic_dnd.
Tombol voice & overlay Jam/Pengaturan dari v1.150 tidak berubah.
Bump VC153 / "1.151".

## Launcher v1.152 (VC154) — Ikon aplikasi "Smart Edge" (bawaan) + buka Pengaturan langsung ke section

Permintaan: tambahkan icon aplikasi untuk pengaturan Smart Edge.

Implementasi (aplikasi bawaan ketiga di Super App, sejajar Jam & GTKeyboard):
- superAppItems() + ic_sa_smart_edge.xml (47.25dp, viewport 48, gaya icon-button
  kit: siluet panel melayang + handle pil tepi kanan flat #8B94B4, knockout
  slider #EBECF0; HANYA path+group).
- Ketuk (atau cari "smart edge" di search/burst): buka Pengaturan Launcher
  lalu smoothScroll ke section "Panel tepi Smart Edge" (settingsScroll /
  smartEdgeSectionTitle — id baru).
- Ikut sistem reorder ikon & pencarian built-in yang sudah ada.
Bump VC154 / "1.152".

## Launcher v1.153 (VC155) — Smart Edge redesign minimalis; settings dipindah ke aplikasi "Smart Edge" sendiri

Permintaan: handle setengah masuk tepi kanan; slider seperti referensi (vertikal);
ikon matahari = kecerahan otomatis; panel & ikon lebih kecil/minimalis;
ikon "Smart Edge" HANYA untuk pengaturan Smart Edge; section Smart Edge
DIHAPUS dari Pengaturan Launcher (sudah ada aplikasi untuknya).

Perubahan:
1. Handle: jendela overlay memakai FLAG_LAYOUT_NO_LIMITS; x = -(lebar/2) —
   setengah pil tersembunyi di luar tepi kanan (sliver ala Edge Samsung).
   Catatan: OEM yang meng-clamp posisi overlay ke layar akan menampilkan
   handle utuh (tidak berbahaya) — tergantung firmware perangkat.
2. Panel cepat didesain ulang ala referensi: kartu near-white #F7F8FB
   (radius 20, border #E7E8EC, elevation 9dp), dua slider VERTIKAL custom
   (VerticalSlider.kt, Canvas; track #DFE0E6; fill: volume #5E8FD6 biru
   lembut / kecerahan #F97316; knob putih ber-ring), ikon speaker & matahari
   17dp di bawahnya; TANPA teks/tombol × (ketuk luar = tutup, ketuk handle
   lagi). Ganti nama id: volSlider/brightSlider/speakerIcon/sunIcon.
   - Ketuk ikon speaker = bisu/suarakan media (oranye saat bisu).
   - Ketuk ikon matahari = toggle kecerahan otomatis (oranye saat aktif).
   - Panel & kartu audio lengkap diperkecil juga (248dp, radius 20).
3. Pengaturan Smart Edge dipindah SEPENUHNYA dari Pengaturan Launcher ke
   layar khusus SmartEdgeActivity (activity baru, layout activity_smart_edge.xml):
   back button, judul, toggle master (+ link izin overlay), 7 baris AKSI
   GESTURE (dialog radio), Posisi handle ("Ke tengah"), Reset gesture.
   Ikon aplikasi "Smart Edge" di Super App (ic_sa_smart_edge) membuka layar ini.
   MainActivity tidak lagi memuat section itu (helper/row/scroll-hack dihapus).
   SmartEdgeController.instance (singleton, diisi MainActivity) membuat
   perubahan langsung berlaku; perubahan prefs juga terbaca saat launcher hidup.
Bump VC155 / "1.153".

## Launcher v1.154 (VC156) — Smart Edge: panel lebih ramping & tinggi, groove cekung, tahan-speaker membuka panel audio lengkap

Permintaan lanjutan terhadap v1.153: "panel terlalu lebar dan masih kurang tinggi;
design slider belum sama, garis belum terlihat cekung; hold ikon speaker membuka
slider volume lengkap; glyph ikon gunakan warna seperti glyph ikon jam."

Perubahan:
1. Panel cepat: lebar 96dp → 76dp (≈21% lebar layar ala referensi), area slider
   122dp → 178dp (total panel ≈ 230dp, rasio ≈ 1:3), padding dirapatkan.
2. VerticalSlider digambar ulang: groove CEKUNG neumorphic — crescent bayangan
   #B9BAC1 di tepi atas + highlight putih tepi bawah, badan #DCDCE1, fill lebih
   tipis (fillHalf 2.5dp) gradient vertikal (terang→pekat), knob 8.2dp.
3. Ikon speaker: ketuk = bisu media (seperti sebelumnya); TAHAN = buka/tutup
   panel audio lengkap (semua volume + Jangan ganggu).
4. Glyph ikon panel idle = #8B94B4 (persis glyph ikon Jam); status aktif tetap
   oranye kit #F97316 (bisu media / kecerahan otomatis aktif).
Bump VC156 / "1.154".

## Launcher v1.155 (VC157) — Satu panel yang MELEBAR; volume lengkap di dalamnya; tanpa label; kartu transparan

Permintaan lanjutan: desain panel volume lengkap HARUS sama dengan panel
volume+kecerahan (groove cekung, slider vertikal); tahan ikon speaker -> panel
MELEBAR berisi panel volume lengkap; glyph hening = speaker dicoret; hapus label
di panel volume lengkap, DND & Bisu semua jadi ikon; panel lebih ramping lagi dan
transparan.

Implementasi (view_smart_edge_audio_panel.xml DIHAPUS — semuanya satu kartu):
- Satu kartu (quickPanelCard) dua mode lebar, anchor tepi kanan:
  sempit 64dp [Media | Kecerahan] + [speaker | matahari];
  lebar 232dp (animasi 230ms, ekstra fade) [Media|Dering|Alarm|Notifikasi|Kecerahan]
  + [speaker|dering|alarm|notif|dnd|bisu-semua|matahari].
- Hold ikon speaker = toggle melebar/menyempit (juga aksi "Tekan lama" default ->
  buka panel dalam mode melebar). Kunci layout: slider/ikon ekstra visibility
  gone->visible; WeightSum otomatis; gesture hold handle tidak berubah.
- Semua stream volume = slider vertikal biru lembut #5E8FD6 gaya sama (cekung,
  knob putih); kecerahan tetap oranye kit.
- Label teks DIHAPUS semua di panel; tiap slider dikenali ikon di bawahnya
  (ketuk ikon bell/alarm/notif = bisu stream itu; dnd = Jangan ganggu toggle;
  ikon speaker-dicoret = Bisu semua (media+dering+notifikasi); matahari =
  kecerahan otomatis). Toast tetap memberi umpan balik nilai.
- ic_mute.xml digambar ulang: speaker dicoret (stroke-only monochrome
  #8B94B4 — sejajar glyph Jam), menggantikan speaker+silang lama.
- Kartu panel kini TRANSPARAN: #BFF7F8FB (putih 75% alpha) + border #66E7E8EC;
  ikon nonaktif #8B94B4; aktif #F97316. Panel sempit 76dp -> 64dp.
Bump VC157 / "1.155".

## Launcher v1.156 (VC158) — Panel = pil seukuran tombol volume fisik, 2 bagian (volume/kecerahan) via gesek

Permintaan: "buat ukuran panel sama dengan ukuran tombol volume fisik, kemudian
bagi menjadi 2 bagian. swipe up down bagian atas untuk mengatur volume, swipe up
down bagian bawah untuk mengatur kecerahan."

Implementasi (EdgeRockerView.kt, view_edge_rocker.xml):
- Panel = pil 30dp×108dp (~8×26mm — setara visual tombol volume fisik di sisi
  perangkat; referensi: tombol atas di gambar ≈2× lebih panjang dari tombol bawah).
- Dibagi 2 bagian oleh divider 1dp: ATAS = volume media (gesek ↑ naik / ↓ turun,
  1 step = 1 tingkat / 15; ikon speaker), BAWAH = kecerahan
  (1 step = 14/255; ikon matahari; otomatis mematikan auto-brightness).
  Ikon #8B94B4 (glyph Jam); oranye kit + denyut + haptic tiap step saat digesek.
- Ketuk bagian atas = bisu media; ketuk bagian bawah = kecerahan otomatis.
- TAHAN pil = tukar dengan panel volume lengkap (semua stream + DND + bisu semua,
  gaya v1.155); tahan/ketuk handle lagi = kembali ke pil.
- Toast nilai hanya saat gesekan selesai (tidak spam per step).
Panel slider vertikal 5-stream (v1.155) tetap ada sebagai "panel volume lengkap"
via tahan — tidak ada fitur yang hilang. VC158 / "1.156".

## Launcher v1.157 (VC159) — Koreksi: yang diubah HANDLE-nya, bukan panel (revert panel v1.156)

Koreksi dari pengguna: "kembalikan seperti sebelumnya, yang saya maksud bukan
panel nya tapi handlenya yg diubah."

- Panel Smart Edge dikembalikan ke perilaku v1.155: ketuk handle = buka/tutup
  panel cepat (64dp), tahan = melebar jadi panel volume lengkap (semua stream
  + Jangan ganggu + Bisu semua). Panel pil (EdgeRockerView) DIHAPUS
  (view_edge_rocker.xml + EdgeRockerView.kt dihapus).
- HANDLE yang diubah menjadi pil seukuran tombol volume fisik, tampil penuh di
  tepi kanan layar (tidak lagi setengah tersembunyi / sliver):
  - Ukuran 30dp x 108dp; dibagi 2 bagian oleh divider 1dp.
  - Bagian ATAS = ikon speaker (volume media); bagian BAWAH = ikon matahari
    (kecerahan). Glyph flat monochrome #8B94B4 (sejajar glyph Jam); oranye kit
    #F97316 saat ditekan / panel terbuka.
  - Geser atas/bawah di bagian atas = volume media; di bagian bawah =
    kecerahan (bawaan — bila tidak diubah di Pengaturan; aksi kustom berlaku
    untuk kedua bagian). Geser = 1 tingkat per gesekan (26dp), toast nilai.
  - Ketuk/ketuk 2x/tahan/geser kiri-kanan tetap bisa diatur di Pengaturan
    (bawaan: ketuk = buka/tutup panel, ketuk 2x = bisu media, tahan = panel
    volume lengkap melebar, kiri/kanan = kecerahan turun/naik).
  - Kartu transparan #BFF7F8FB + border #66E7E8EC (seperti panel).
  - Reposition (tahan lalu geser vertikal) tetap berfungsi; posisi tersimpan.
- Pengaturan Smart Edge: deskripsi diperbarui; catatan kecil bahwa geser
  atas/bawah di bagian bawah bawaannya kecerahan; teks posisi handle diperbaiki.
Bump VC159 / "1.157".

## Launcher v1.158 (VC160) — Rename aplikasi bawaan: JamGT / KeyboardGT / EdgeGT

Permintaan: "bisa ganti nama aplikasi bawaan? jam menjadi JamGT, keyboard
menjadi KeyboardGT, Smart edge menjadi EdgeGT."

Ya — semua nama tampilan aplikasi bawaan diubah (bukan nama paket/id, tidak ada
perubahan perilaku):
- "Jam" -> "JamGT" (ikon Super App; contentDescription jamScreen; TTS menyebut
  "Jam GT").
- "GTKeyboard" -> "KeyboardGT" (label activity & service keyboard di manifest —
  nama di daftar keyboard & Settings -> Apps; teks Super App; layar info
  keyboard; toast; pesan sementara IME; label di Pengaturan launcher; TTS).
- "Smart Edge" -> "EdgeGT" (label SmartEdgeActivity di manifest; judul layar &
  toast di layar pengaturan panel; contentDescription handle; label Super App).
- Voice assistant: nama Super App kini terbaca "Jam GT, KeyboardGT, dan EdgeGT";
  matchAppForVoice mendapat cabang yang sebelumnya HILANG untuk gtkeyboard
  ("buka keyboardgt" dulu merespons tanpa aksi).
- Nama teknis (id paket com.gt30pro.launcher, key "jam"/"gtkeyboard"/"smart_edge",
  kelas SmartEdgeActivity/T9KeyboardActivity, recordAppOpen) sengaja dipertahankan
  agar statistik & preferensi tersimpan tetap valid.
Bump VC160 / "1.158".

## Launcher v1.159 (VC161) — LauncherGT + setelan KeyboardGT & EdgeGT jadi tab di Pengaturan, ikon aplikasi dihapus

Permintaan: "ganti LauncherGT. bisa masukkan pengaturan keyboardgt dan edgegt ke
pengaturan launcher saja? tetapi pisahkan sebagai tab. kemudian hapus ikon
aplikasinya. bagaimana menurutmu?"

Jawaban singkat: setuju — lebih rapi (satu tempat setelan, lebih sedikit ikon,
sesuai pola Pengaturan Android) dengan catatan: roda gigi IME tetap harus
berfungsi. Diterapkan:

- Nama aplikasi launcher: "GT30 Pro Launcher" -> "LauncherGT" (application label
  di manifest; sebutan lain yang menyebut nama launcher ikut diperbarui;
  id paket tetap com.gt30pro.launcher).
- Pengaturan KeyboardGT & EdgeGT dipindah ke layar Pengaturan Launcher sebagai
  TAB terpisah: [ Launcher | KeyboardGT | EdgeGT ] (tab bar ikon-teks dengan
  indikator copper; panel di-toggle, satu ScrollView bersama).
- Tab KeyboardGT = seluruh isi layar info KeyboardGT lama (status IME & tombol
  Aktifkan/Jadikan default, perizinan mikrofon, pengaturan tombol: voice
  typing, masuk otomatis + detik hitung mundur, saran kata, kapital otomatis,
  haptik + getar uji, klik mekanikal, flip tangan kiri, satu tangan, jarak
  gesek, kecepatan double-tap, teks kredit versi) — satu sumber kode di
  MainActivity (wireKeyboardTab / refreshKeyboardTabStatus).
- Tab EdgeGT = seluruh isi layar EdgeGT lama (toggle panel tepi, izinkan
  "Tampil di atas aplikasi lain", baris gesture -> dialog aksi, posisi handle,
  reset gesture) — wireEdgeTab / refreshEdgeGestureLabels.
- Ikon aplikasi DIHAPUS: T9KeyboardActivity tidak lagi punya intent-filter
  LAUNCHER/icon (kini trampoline untuk roda gigi IME — membuka Pengaturan tab
  KeyboardGT; method.xml settingsActivity tetap menunjuk ke sini);
  SmartEdgeActivity dihapus; ikon Super App KeyboardGT & EdgeGT dihapus
  (tersisa JamGT + gear + tombol voice); drawable ic_sa_gtkeyboard /
  ic_sa_smart_edge dihapus.
- Baris "KeyboardGT" ringkas di tab Launcher dihapus (kini redundan);
  voice command baru: "buka keyboardgt" / "buka edgegt" (buka tab terkait);
  onNewIntent meneruskan tab extra; permission result REQ_T9_MIC menyegarkan
  status mikrofon; gear roda gigi IME dari aplikasi lain tetap membuka setelan
  keyboard di Pengaturan tab KeyboardGT.
Bump VC161 / "1.159".

## Launcher v1.160 (VC162) — Island: pil aktivitas langsung mengitari punch-hole kamera (pengganti "Dynamic Island")

Permintaan: "bisa tambahkan lagi sepeeti dinamic island? … seperti island pada
iphone?" Lanjutan diskusi & persetujuan pengguna:

- Scope **C (event launcher + musik + notifikasi aplikasi lain yang diizinkan)**,
  tampil **hanya saat ada aktivitas** (event-driven; idle = tidak ada tampilan),
  pill **menempel di tengah atas (attached punch-hole)** mengikuti `displayCutout`,
  interaksi **penuh** (ketuk = perluas/kecilkan, gesek atas = tutup/sembunyikan,
  gesek kiri/kanan = pindah antar aktivitas, tombol aksi langsung di mode perluas),
  kebijakan notifikasi **mix**: ongoing/musik selalu tampil + daftar aplikasi
  pilihan pengguna, **semua sekaligus** (bukan bertahap).

Diterapkan:

- `IslandView.kt` (baru): pil hitam mengambang (canvas, tanpa resource proprietary).
  Mode compact (ikon/inisial + judul + equalizer/denyut mic) & expanded (ikon besar,
  judul + subjudul, progress chip media, tombol aksi: media mundur/play-pause/maju;
  sesi suara = tombol stop; notifikasi/charging = tombol buka). Ketuk = toggle;
  gesek atas = tutup; gesek samping = pindah; haptik; animasi lebar/tinggi 300 ms;
  zona sentuh aksi di-hit-test hanya saat mode expanded.
- `IslandController.kt` (baru): sumber aktivitas & pemilik overlay
  `TYPE_APPLICATION_OVERLAY` + `FLAG_NOT_FOCUSABLE`, `LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES`,
  posisi y disesuaikan `WindowInsets.displayCutout.boundingRects` (center punch-hole) —
  bukan meniru hardware iOS; tidak ada cara menyatukan punch-hole secara fisik.
  Sumber: (1) sesi suara asisten launcher (`beginVoiceSession/stopVoiceSession/say`
  melewati `MainActivity` → `setVoiceActive/setVoiceSpeaking`), (2) media lewat
  `MediaSessionManager`/`MediaController` (play/pause/prev/next + progress, butuh
  izin Akses notifikasi), (3) notifikasi ongoing (call/navigation/progress/service)
  selalu tampil, (4) notifikasi aplikasi lain hanya dari **allowlist** pengguna
  (ordinal `IslandNotificationListener` → `island_allowlist`), (5) pengisian daya
  via `ACTION_BATTERY_CHANGED`. Aktivitas sementara (notifikasi non-ongoing) kedaluwarsa
  setelah ±7 detik. Semua disimpan hanya di memori; **tidak ada isi notifikasi yang
  ditulis ke disk atau dikirim ke jaringan**; hanya ringkasan (judul/teks pendek)
  dibatasi panjangnya. `IslandController.instance` adalah titik sambung service.
- `IslandNotificationListener.kt` (baru): `NotificationListenerService` minimal
  (hanya `onNotificationPosted/Removed` → diteruskan ke controller; filter & privasi
  di controller). Didaftarkan di manifest dengan `BIND_NOTIFICATION_LISTENER_SERVICE`;
  pengguna **harus** mengaktifkannya manual lewat Setelan (tidak bisa di-grant otomatis).
- Pengaturan Launcher → tab **Island** (tab ke-4, setelah EdgeGT):
  master toggle (bawaan ON) + tautan izin "Tampil di atas aplikasi lain",
  seksi Musik & Notifikasi: tautan setelan Akses notifikasi + status,
  toggle "Tampilkan isi teks" (bawaan **mati** — hanya nama aplikasi; peringatan OTP),
  daftar "Aplikasi yang boleh tampil" (dialog multi-pilih app-launcher terpasang,
  tersimpan di `island_allowlist`), teks privasi (isi tidak disimpan/dikirim).
- Hook suara: `say()` menandai "Menjawab…", `onDone/onError` mengembalikan ke
  "Mendengarkan…", `begin/stopVoiceSession` menambah/menghapus aktivitas suara;
  tombol stop di island memanggil `stopVoiceSession()`.
- `handleOpenSettingsTabExtra`/Deep-link menerima tab `island`.
- Ikon baru: `ic_music.xml`, `ic_charge.xml`.

Privasi (penting): Akses notifikasi adalah izin SYSTEM-level — pengguna harus
menyetujuinya sadar (leaflet menjelaskan risikonya). Jika tidak diberikan, Island
musik/notifikasi **silently kosong**; event lain (suara, charging) tetap jalan.
OTP/pesan pribadi bisa tampil bila "Tampilkan isi teks" diaktifkan — bawaan mati.

Belum ada uji perangkat untuk Island; animasi/posisi punch-hole perlu divalidasi di
GT 30 Pro yang sebenarnya (punch-hole tenggara/tengah atas?). VC162 / "1.160".

## Launcher v1.161 (VC163) — Tombol voice di halaman aplikasi bawaan dipindah ke bar atas (setara Super App/App Drawer)

Permintaan: "buat posisi tombol voice command di halaman aplikasi bawaan sama
seperti posisi tombol voice command di halaman super app atau app drawer."

Diterapkan:

- Tombol voice modul bawaan (JamGT & Pengaturan) dipindah dari FAB melayang
  bawah-tengah menjadi ImageView `moduleVoiceJam` / `moduleVoiceSettings` di baris
  atas modul (setelah tombol kembali, rata akhir) — persis posisi & gaya tombol
  voice di bar Super App/App Drawer (47.25dp, padding 12dp, glyph `ic_voice`,
  latar oval raised #F2F3F7 + animasi sink, elevasi 5dp).
- FAB `moduleVoiceFab` (bottom|center_horizontal) dihapus seluruhnya; logika
  show/hide `updateModuleVoiceFab()` dihapus — tombol kini permanen di baris bar.
- Ketukan tetap memulai/menghentikan sesi suara (`onVoiceButtonTapped()`).
Bump VC163 / "1.161".

## Launcher v1.162 (VC164) — Handle EdgeGT: pil → garis tipis, ikon dihapus

Permintaan: "apakah bisa handle smart edge dibuat lebih tipis lagi(bisa dibuat
seperti garis saja), icon speaker dan icon kecerahan pada handle bisa dihilangkan saja."

Diterapkan:

- `EdgeHandleView` digambar ulang: satu garis kapsul vertikal (4dp × 76dp di
  dalam jendela sentuh 16dp × 108dp — area sentuh tetap lebar, visual sangat tipis).
  Ikon speaker & matahari serta divider dihapus seluruhnya.
- Warna: abu-biru redup `#BF8B94B4` saat idle → oranye kit `#F97316` saat ditekan /
  panel terbuka. Pulse gesture kini menebalkan garis (×1.6) alih-alih membesarkan glyph.
- Zona tak terlihat dipertahankan (setengah atas = volume, setengah bawah = kecerahan;
  gesture & reposisi tidak berubah). Teks setelan EdgeGT diperbarui.
Bump VC164 / "1.162".

## Launcher v1.163 (VC165) — Panel penuh: ikon sejajar per slider, ukuran = panel normal, panel solid

Permintaan: "Sesuaikan ukuran ikon panel penuh agar sama dengan ukuran ikon panel
normal. Jangan buat panel transparan. sesuaikan juga ikon untuk setiap slider pada
panel penuh. posisikan icon tepat di bawah slider."

Diterapkan:

- Kartu panel `gta_edge_panel_card` kini putih solid opak (#FFF7F8FB), tidak lagi
  transparan (quick panel ikut solid).
- Ikon per-slider disusun dalam kolom ber-weight yang sejajar persis dengan kolom
  slider (speaker→media, bel→dering, alarm→alarm, notifikasi→notifikasi,
  matahari→kecerahan), masing-masing dibungkus sel FrameLayout; ImageView dipaksa
  24dp (padding 3dp → glyph 18dp) — identik dengan ikon panel normal di kedua mode.
- Aksi global Jangan ganggu & Bisu semua pindah ke baris `auxIconRow` (di tengah)
  khusus mode lebar; tampil hanya di panel penuh.
- `extraViews()` sekarang mengontrol sel (`cellBell/cellAlarm/cellNotif`) & `auxIconRow`.
Bump VC165 / "1.163".

## Launcher v1.164 (VC166) — Tombol voice modul = posisi & animasi bar Super App; seluruh launcher pakai Nunito Sans

Permintaan: "Samakan posisi dan animasi tombol voice command di halaman
aplikasi bawaan agar sama seperti posisi dan animasi tombol voice command di
halaman super app. Selalu gunakan font nunito Sans untuk semua font di
launcher, termasuk di aplikasi bawaan."

Diterapkan:

- Tombol voice di JamGT & Pengaturan dipindah dari baris atas (v1.161) ke
  **kanan-bawah** — posisi, ukuran (47.25dp + padding 12dp), margin
  (end 35.7dp / bottom 39.4dp, identik bar Super App), elevasi 5dp, ripple
  borderless, dan animasi sink 0.94 + latar oval raised #F2F3F7
  (ikut `applyRaisedButtonStyle`) persis tombol `superAppVoice`.
- Font: keluarga tunggal **Nunito Sans** (OFL) via `res/font/nunito_sans.xml`
  (300/400/500/600/700 → nunito_light..bold), diterapkan di tema
  `Theme.GT30ProLauncher` (`android:fontFamily`) sehingga SELURUH teks XML &
  TextView bawaan (termasuk JamGT/Pengaturan/dialog) mewarisinya; bobot bold
  dipilih otomatis (weight mapping, minSdk 28). Teks canvas (IslandView)
  eksplisit `nunito_bold/nunito_regular`; sisa `Typeface.create(DEFAULT,BOLD)`
  & `setTypeface(typeface, BOLD)` diganti `resources.getFont(R.font.nunito_bold)`.
  KeyboardGT (ime_t9.xml) sudah eksplisit Nunito sejak awal.
Bump VC166 / "1.164".

## Launcher v1.165 (VC167) — Wajah suara tampil juga di halaman aplikasi bawaan (JamGT/Pengaturan)

Permintaan: "Kenapa tombol voice command di aplikasi jam tidak punya animasi
yg sama seperti di halaman super app?"

Akar masalah: wajah suara (VoiceFaceView — animasi mata/bingkai/mulut spring)
hidup di dalam bar Super App; saat JamGT/Pengaturan terbuka (opaque, menutupi
Super App), wajah tetap jalan tapi tidak terlihat — tombol voice modul hanya
menampilkan sink press biasa, tanpa umpan balik sesi.

Diterapkan:

- `moduleVoiceFace` (VoiceFaceView kedua) ditambahkan di homeRoot, gravity
  bottom|center_horizontal, marginBottom 14dp — ukuran & animasi identik wajah
  bar Super App; tampil HANYA saat sesi suara dimulai dari modul (jamOpen atau
  settingsOpen); `onFaceTap` = hentikan sesi.
- Saat modul + sesi aktif: tombol voice modul disembunyikan (seperti wajah yang
  menutupi tombol di bar Super App), dikembalikan saat sesi berakhir.
- Kartu jawaban/TTS: kartu hanya tampil di layar Super App; di modul jawaban
  lewat Toast (teks) atau TTS (jika aktif).
Bump VC167 / "1.165".
## Launcher v1.166 (VC168) — Alat JamGT: switch Alarm / Timer / Stopwatch (mesin internal JamGT)

Permintaan: switch Alarm, Timer, dan Stopwatch di halaman JamGT — implementasi
penuh, mesin internal JamGT (bukan pintasan ke Jam bawaan), baris ala halaman
setelan (ToggleView oranye), switch = hidup/mati yang sebenarnya.

Diterapkan:

- `JamScheduler` (object, baru): mesin internal — alarm harian & timer dijadwalkan
  lewat `AlarmManager.setAlarmClock` (tepat waktu; TIDAK butuh izin
  SCHEDULE_EXACT_ALARM; tetap berbunyi saat launcher ditutup, HP terkunci, atau
  restart — dipasang ulang via `JamBootReceiver` setelah boot). Snooze 5 menit
  (ACTION_SNOOZE di notifikasi dering). Stopwatch berbasis prefs `jam_prefs`.
  Semua status disimpan lokal di perangkat; tidak ada data keluar.
- `JamAlarmReceiver` (internal, exported=false): ACTION_JAM_ALARM → jadwal ulang
  harian + mulai dering; ACTION_JAM_TIMER → tandai timer selesai + dering.
- `JamAlarmService` (foreground, mediaPlayback): deringan loop dengan
  USAGE_ALARM (nada alarm sistem), wake lock parsial, auto-mati 5 menit,
  notifikasi ketuk-buka JamGT dengan aksi "Tunda 5 mnt" (alarm) & "Hentikan";
  channel `jam_gt_alarm` IMPORTANCE_HIGH (sound null — bunyi dari MediaPlayer).
- UI: kartu `jamToolsCard` di bagian bawah JamGT (3 baris ala Pengaturan:
  ikon 24dp, judul 13.5sp, status 11sp muted, ToggleView compact oranye);
  ikon ikut warna aktif (#F97316) vs idle (#8B94B4).
  - Alarm: switch ON → TimePickerDialog (24 jam, default 07:00) → jadwal harian;
    baris menampilkan "HH:mm · setiap hari — ketuk baris untuk ubah"; switch OFF →
    alarm dinonaktifkan & dibatalkan; ketuk baris saat aktif membuka picker lagi.
  - Timer: switch ON → dialog durasi (1/5/10/15/30/60 menit) → countdown;
    baris menampilkan "Berbunyi HH:mm · tersisa mm:ss" (diperbarui tiap 0.5 dtk
    lewat clockTicker); switch OFF → timer dibatalkan.
  - Stopwatch: switch ON → mulai menghitung (00:00); switch OFF → berhenti &
    reset; baris menampilkan mm:ss · berjalan.
- Izin baru: POST_NOTIFICATIONS (Android 13+), FOREGROUND_SERVICE(_MEDIA_PLAYBACK),
  WAKE_LOCK, RECEIVE_BOOT_COMPLETED, USE_FULL_SCREEN_INTENT (layar terkunci
  menampilkan notifikasi alarm; di Android 14+ izin ini dibatasi untuk aplikasi
  alarm — jika ditolak, dering tetap berjalan + notifikasi tetap muncul).
- Saat izin notifikasi belum diberikan, alarm tetap terjadwal (setAlarmClock
  tidak mensyaratkannya); notifikasi dering bisa tak tampil sampai izin di-grant —
  modal permintaan dipicu saat switch dinyalakan.
Bump VC168 / "1.166".
## Launcher v1.167 (VC169) — Wajah jam analog jadi squircle; kartu alat JamGT dihapus atas permintaan pengguna

Permintaan: "Kembalikan jam seperti sebelumnya. Ganti dulur desain hud-nya,
saya ingin berbentuk squircle." — dikonfirmasi lewat tanya-jawab: kartu
Alarm/Timer/Stopwatch dihapus (layar JamGT kembali seperti v1.165) dan
wajah jam analog ("hud") diubah menjadi squircle.

Diterapkan:

- Kartu `jamToolsCard` (3 baris Alarm/Timer/Stopwatch) DIHAPUS dari
  activity_main.xml; spacer bawah (weight 1.15) dikembalikan sehingga susunan
  JamGT persis v1.165. Wiring UI-nya (wireJamTools/refreshJamToolRows/
  showAlarmTimeDialog/showTimerDurationDialog/requestNotificationPermissionIfNeeded)
  dihapus dari MainActivity — TIDAK ADA referensi R.id tersisa.
  Mesin v1.166 (JamScheduler / JamAlarmReceiver / JamAlarmService + manifest +
  prefs jam_prefs) TETAP di kode untuk penggunaan mendatang (tidak ada UI).
  Drawable ic_timer.xml / ic_stopwatch.xml (baru di v1.166) belum dipakai.
- AnalogClockView: dial lingkaran diganti **super-ellipse (squircle, n=4.5)** —
  wajah luar (radius 0.44·size, superellipsePath, 96 sampel), inner dial
  (0.88), dan rim light atas (0.83, t=200°→340°, stroke round cap) semuanya
  squircle; drop-shadow soft-UI tetap (dual shadow via LAYER_TYPE_SOFTWARE).
  Tick 60 menit & jarum tetap pada geometri radial lingkaran (ring tick 0.80
  muat di dalam super-ellipse karena extent minimalnya = a·(√2/2)^(2/n) ≈ 0.857·a).
- Pratinjau web (index.html) ikut disinkronkan: lingkaran SVG dial diganti path
  squircle literal (outer/inner/rim, n=4.5, 128 sampel, viewBox 300).
Bump VC169 / "1.167".
## Pratinjau web v1.167 — Sinkron dengan APK; tombol "Pratinjau keyboard" dihapus

Permintaan: "Sesuaikan tampilkan preview dengan android, hapus tabel keyboard
pada tampilkan preview."

Diterapkan di index.html (pratinjau interaktif di repo root):

- DIHAPUS: overlay "Pratinjau keyboard GT-30PRO" (kbdOverlay + tombol .kbd-bar
  "Pratinjau keyboard GT-30PRO" di bawah tombol grid, CSS .kbd-overlay*,
  JS reparenting gtaKbd + timer field). Keyboard interaktif tetap ada di
  modul GTKeyboard (tab "Coba keyboard").
- Teks & versi disamakan v1.167: settingsVersion → 1.167 (169); modul
  GTKeyboard & keterangan kamus disamakan dengan APK (bawaan LauncherGT,
  Deskripsi GT-30PRO, saran 3 kandidat / spasi komit saran teratas,
  haptik + getar uji, Jarak gesek (dp), Kecepatan double-tap (180–500 ms),
  catatan perubahan tata letak, footer "LauncherGT — KeyboardGT").
- Pengaturan Launcher ditulis ulang menjadi 4 tab ala APK (role=tablist):
  **Launcher | KeyboardGT | EdgeGT | Island** (tab aktif oranye #F97316).
  Tab Launcher: teks APK (Launcher default, Asisten digital, Voice Match
  lengkap), baris "Auto-buka hasil tunggal" DIHAPUS (tidak ada di APK),
  baris GTKeyboard dipindah ke tab sendiri, "Reset ikon kustom" pindah ke
  bagian Fitur, baris Aksesibilitas kini punya status + tombol Aktifkan.
  Tab KeyboardGT: konten APK 1:1 (ikon, status, Aktifkan/Jadikan default,
  Perizinan mikrofon, Pengaturan keyboard, GT-30PRO, kredit kamus).
  Tab EdgeGT: handle tepi kanan — toggle Panel tepi EdgeGT, AKSI GESTURE
  (Ketuk→Buka/tutup panel, Ketuk 2×→Bisu media, Tekan lama→Panel audio
  lengkap, Geser kiri/kanan→Kecerahan −/+, Geser atas/bawah→Volume +/−),
  Posisi handle (Ke tengah), Reset gesture, catatan izin khusus.
  Tab Island: intro, toggle Island (master), Akses notifikasi (status +
  tombol), Tampilkan isi teks (bawaan mati), Aplikasi yang boleh tampil
  (summary + Pilih), catatan hukum teks.
- JamGT & Pengaturan: tombol voice modul kanan-bawah + wajah suara sesi
  tengah-bawah (APK v1.161/v1.165) — ketuk voice = mulai sesi, ketuk wajah =
  berhenti (sembunyikan tombol saat sesi aktif).
- EdgeGT: garis tipis tepi kanan layar (idle #8B94B4 alfa) di atas semua
  halaman; toggle EdgeGT mematikan/menghidupkan garis.
- Island: pil mengambang di sekitar kamera depan (demo: "Musik"); tampil saat
  master toggle aktif; ketuk = perbesar; "Tampilkan isi teks" menampilkan
  judul demo.
- Super App: catatan — ikon GTKeyboard tetap tampil sebagai pintu masuk demo
  keyboard interaktif (di APK tidak ada ikon itu; Super App hanya menampilkan
  JamGT). Sengaja dipertahankan agar demo "Coba keyboard" tetap dapat
  dijangkau; hapus bila pratinjau harus identik 1:1.
- Verifikasi: JS lolos node --check; HTML lolos tag-balance check; tidak ada
  id ganda; semua getElementById terjawab.
## Launcher v1.168 (VC170) — JamGT: sisi atas wajah jam tepat 14 cm dari tepi bawah layar (APK + pratinjau)

Permintaan: "Naikkan posisi hud-nya jam hingga sisi atasnya berada pada
14cm dari layar bawah" — berlaku untuk pratinjau (index.html) dan Android.

Diterapkan:

- Android (layout + MainActivity): spacer atas (`jamTopSpacer`, tanpa weight)
  tinggi-nya dihitung runtime di `positionJamClock()` saat JamGT dibuka:
  `targetTop = H_layar − 140 mm` (1 dp = 0,15875 mm; pxPerMm =
  density × 160/25,4); tinggi spacer = targetTop − posisi bawah tombol back.
  H diambil dari tinggi parent homeRoot (selalu ter-layout, juga saat
  JamGT pertama dibuka), fallback ke tinggi jamScreen. Spacer bawah
  (weight 1.15) menyerap sisa. Pada layar sempit/kecil spacer nihil minimum 0.
- Pratinjau (index.html): `.jam-wrap` kini justify-content flex-start;
  `.jam-face` diberi margin-top 4.975mm — sisi atas wajah jam tepat
  157,04 − 140 = 17,04 mm dari atas layar (= 140 mm dari tepi bawah;
  konteks: padding-top 4,7625 + back 7,3 = 12,06). Digital time & tanggal
  ikut naik mengikuti wajah.
Bump VC170 / "1.168".
## Launcher v1.169 (VC171) — JamGT: jam digital di dalam dial, detik step, voice modul identik Super App (APK + pratinjau)

Permintaan (3 item):

1. Jam digital di dalam jam analog, di bawah titik tengah.
2. Jarum detik step-by-step (bukan sweep halus).
3. Animasi voice command di halaman JamGT persis seperti di Super App,
   termasuk lebar wajah (frame) dan posisi mata.

Diterapkan (preview index.html + Android, sesuai aturan pratinjau & APK
harus selalu selaras):

- Android (AnalogClockView): `HH:mm` (Nunito Bold, 0,15R, ink #3B4048
  @90%) digambar di dalam dial di bawah titik tengah (pusat jendela
  0,48R). Jendela digital dibingkai seperti BINGKAI TOGGLE Super App:
  ring stadium RAISED (#F7F8FC + dual shadow gelap/glow putih) + channel
  CEKUNG (#DBDEE8 + shadow dalam tepi atas/bawah). Seluruh jendela
  digambar SEBELUM jarum (berada di belakang garis detik/menit/jam).
  Jarum detik kini step: `second = Calendar.SECOND` (tanpa MILLISECOND);
  menit/jam ikut terkuantisasi ke detik bulat.
- Android (MainActivity + activity_main.xml): `moduleVoiceFace` kini
  geometri persis `voiceFace` Super App relatif terhadap tepi layar
  (match_parent, gravity bottom, marginStart 17,5dp / marginEnd 21,7dp,
  marginBottom −14,35dp, tinggi 124dp) → bingkai 31,5dp..layar−35,7dp,
  lebar bingkai & lintasan mata identik Super App. Semua event wajah
  (setExpression/viseme onRangeStart/fallback/mode teks) dialirkan ke
  KEDUA wajah via `forEachFace {}` (sebelumnya viseme/ekspresi hanya ke
  voiceFace Super App). Mulut (mouthY) dibetulkan melayang ~0,24 cm di
  atas tepi bawah layar (sebelumnya 4,17 mm; sesuai spek & pratinjau).
- Pratinjau (index.html): `.module-face` dibuat identik `.sa-face`
  (right 5,6739mm, bottom 5,15mm, tinggi 9,7mm, lebar listening
  calc(100% − 10,6739mm), mata & mulut sharing class); `.module-voice`
  digeser ke posisi tombol voice Super App (right 5,674mm, bottom 6,25mm).
  Jam analog SVG: detik step (tanpa milidetik) + `#jamFaceTime` di dalam
  dial dengan jendela toggle-frame yang sama (ring + channel + teks).
  Hari & tanggal dipindah ke ATAS wajah jam (absolute top 14,29mm);
  `.jam-time` (jam digital besar di bawah wajah) DIHAPUS — kini hanya
  ada satu pembacaan digital (di dalam dial). Jarum menggambar jendela
  lebih dulu (jendela di belakang jarum), urut dengan APK.
- Android: `dateText` dipindah ke atas `jamTopSpacer`; `positionJamClock()`
  menghitung `above = dateText.bottom` — sisi atas wajah tetap tepat
  140 mm dari tepi bawah layar. `digitalTime` (46sp, besar, di bawah
  wajah) DIHAPUS dari layout & kode (`updateDigitalTime()` kini hanya
  mengisi tanggal).

Bump VC171 / "1.169". Pratinjau: label versi Pengaturan → "1.169 (171)".
## Launcher v1.170 (VC172) — JamGT: toolbar alat 4-glyph dalam bingkai toggle selebar wajah jam, knob squircle sesumbu glyph, daftar kota jam dunia dalam kartu cembung (APK + pratinjau)

Permintaan beruntun (sesi revisi toolbar JamGT):

1. Hari/tanggal paling atas halaman JamGT & jam digital di dalam dial — sudah ada di v1.169.
2. "Naikkan lagi posisi jam digital" → jendela digital di dial dipindah dari 0,48R → 0,40R dari pusat.
3. "Tambahkan 4 glyph ikon dengan gaya seperti glyph ikon pada pengaturan launcher…
   ikon jam dunia, alarm, timer, stopwatch" → toolbar 4 alat di bawah wajah jam.
4. "Terkecil ikon. Bingkai seperti bingkai jam digital dengan lebar sampai sisi kiri
   dan kanan hudud jam. Tambahkan lingkaran seperti pada toggle di posisi jam dunia.
   Di bawahnya tambahkan daftar kota seperti pada jam dunia."
5. Revisi: knob selalu sesumbu glyph; ikon diperbesar; bingkai dipersempit sejajar
   sisi samping wajah jam; nama kota dibuat BOLD (bukan bola/badge); label daftar
   kota di-engrave cekung; bingkai kartu cembung; font dikonfirmasi Nunito Sans.

Diterapkan (preview index.html + Android, sesuai aturan pratinjau & APK
harus selalu selaras):

- Android (ToggleFrameView BARU): lapisan bingkai alat = bingkai jendela jam
  digital (sekarang dipakai ulang programmatically, software layer): ring stadium
  RAISED #F7F8FC + dual shadow (gelap bawah-kanan, glow putih atas-kiri) + channel
  CEKUNG #DBDEE8 (inset periwinkle op.38 + tepi putih op.7, stroke 0,72dp blur,
  clipPath). Bukan lagi raised pill datar (jam_tools_pill.xml dihapus).
- Android (activity_main.xml + MainActivity): 4 glyph flat monochrome #8B94B4
  (ic_world_clock BARU: globe; ic_alarm/ic_timer/ic_stopwatch dipakai apa adanya),
  gaya Pengaturan (stroke-2). Padding slot 11dp → 16dp (terkecil) → 12dp → 9dp
  (ikon ~29dp). Lebar bingkai awal match_parent → 300dp → **264dp** (= 0,44R×2,
  sisi samping wajah jam analog, sesumbu dengan squircle).
- Knob: View putih #FCFCFE @drawable/knob_squircle BARU (kotak membulat radius
  15dp) — evolusi 33,5dp → 46dp (terlalu besar/terjepit) → 40dp → oval 56×46dp →
  **SQUIRCLE 54×34dp, celah ±6dp terhadap sisi dalam channel**. Knob selalu
  sesumbu dengan glyph alat aktif: Android mengukur `icon.left + width/2` setelah
  layout (translation = pusatGlyph(target) − pusatGlyph(jam dunia)), bukan
  aritmetika slot; preview mengukur `offsetLeft + offsetWidth/2` tombol
  (re-measure saat resize). Alat aktif bergeser 240ms (DecelerateInterpolator
  1,6f); glyph alat aktif oranye #F97316 / idle #8B94B4 (pola Pengaturan).
- Interaksi toolbar: tap alat → knob bergeser sesumbu glyph + ganti konten.
  Jam dunia → daftar kota; Alarm/Timer/Stopwatch → kartu placeholder raised
  dengan teks terukir "… — segera hadir". `ImageView` icons: click listeners
  `setActiveJamTool(index, animate)`.
- Android (MainActivity): daftar kota jam dunia (JamGMT) di bawah bingkai:
  6 kota (Jakarta·lokal, Tokyo, Singapura, Sydney, London, New York), nama kota
  BOLD 17sp Nunito, GMT offset live + indikator besok/kemarin (berbasis kalender),
  jam HH:mm live (refresh 30s saat JamGT terbuka; timer berhenti saat ditutup),
  label mikro (GMT/besok) Nunito Medium #5F636A engrave cekung (setShadowLayer:
  shadow putih op.230 offset bawah 1,05dp radius 0,8dp). Divider diukir ganda
  (garis gelap op.26 di atas garis putih op.140). Seluruh daftar dibungkus
  **kartu cembung (raised) #F7F8FC radius 16dp** selebar wajah jam (elevation
  4dp; @drawable/jw_frame BARU). Badge bola (lingkaran berisi nama kota) sempat
  dibuat lalu dihapus atas permintaan ("di bold bukan bola").
- Pratinjau (index.html): `.jam-tools` ring raised + `::after` channel cekung;
  `.jam-knob` squircle (border-radius 2,38mm) dengan transisi left; 4 tombol
  `.jam-tool` (aria-pressed, stroke #8B94B4 → #f97316 saat .active); JS
  `wireJamTools()` mengukur tombol & memindahkan knob; `.jam-world` kartu raised
  + `.jw-row` (nama 800 weight 2,55mm bold, jam tabular-nums, mikro `.jw-gmt`/
  `.jw-day` engrave text-shadow putih); `.jw-divider` diukir; `.jam-placeholder`
  raised + teks terukir; `<meta>` no-cache ditambahkan agar preview tidak
  menampilkan versi kedil.
- Verifikasi: aapt2 compile+link OK; kotlinc exit 0; JS node --check OK;
  XML ElementTree OK; preview http 200.

Bump VC172 / "1.170". Pratinjau: label versi Pengaturan → "1.170 (172)".


## Launcher v1.171 (VC173) — Stopwatch JamGT lengkap + Island (Putaran 9)

Permintaan (Putaran 9, scope dipilih "Lengkap + Island"): halaman stopwatch
penuh di modul JamGT — angka besar mm:ss.cc (centidetik, tick ~47 ms /
≈21 Hz), tombol Mulai/Jeda oranye, Reset & Catat Putaran (bendera) ikon-only
cembung, dan daftar putaran dengan penanda lap tercepat (gelap) & terlambat
(terracotta) — plus tampil sebagai live activity di Island saat berjalan.

- Model data (JamScheduler.kt, DI REWROTE): prefs `jam_prefs`, timestamp absolut
  — `sw_running` (bool), `sw_started_at` (ms), `sw_base_ms` (akumulasi sebelum
  segmen berjalan). `stopwatchElapsedMs()` = base + (now − startedAt) saat
  berjalan; tahan proses dimatikan / reboot / layar mati. API: `stopwatchRunning`,
  `stopwatchElapsedMs`, `startStopwatch`, `pauseStopwatch`, `toggleStopwatch`
  (return true = kini berjalan), `resetStopwatch` (sekalian menghapus putaran),
  `addStopwatchLap` (lapMs vs total putaran sebelumnya; null bila tidak berjalan),
  `stopwatchLaps` (JSON `sw_laps_json` → `JamStopwatchLap(n, lapMs, totalMs)`).
  Variabel lama `stopwatch_running`/`stopwatch_started_at` dihapus.
- Panel (activity_main.xml `jamStopwatchPanel`, selebar bingkai 264dp, `jw_frame`,
  padding 14dp, match pola panel timer/alarm): `jamStopwatchTime` 44sp bold
  Nunito (tabular-nums, `sa_text`) angka mm:ss.cc; `jamStopwatchState` mikro
  9.5sp huruf terentang (SIAP/BERJALAN/DIJEDA, `sa_muted`); baris tombol:
  Reset (ic_reset, 54dp, `jw_chip_selector`) · CTA Mulai/Jeda (ic_play/ic_pause,
  68dp, `jw_start_selector` / `jw_pause_selector`, ikon oranye #F97316 saat
  jeda — pola tombol mulai timer) · Lap (ic_flag BARU, 54dp, `jw_chip_selector`);
  label `jamStopwatchLapsLabel` "PUTARAN" (mikro terentang, tampil hanya bila ada
  putaran); `jamStopwatchLapsEmpty` — teks ajakan ("Ketuk bendera saat berjalan
  untuk mencatat putaran") saat kosong; `jamStopwatchLapsScroll` (ScrollView,
  bar tersembunyi) berisi `jamStopwatchLaps`.
  Tombol sekunder: Reset hanya aktif/muncul saat stopwatch berhenti & waktu > 0
  (alpha .30 + disabled saat tidak aktif); Lap hanya aktif saat berjalan.
- Daftar putaran (MainActivity `refreshStopwatchLaps`): lap terbaru di atas;
  rebuild hanya saat sidik-jari konten berubah (n/lap/total), bukan tiap tick.
  Baris = kartu putih `jw_card` (radius 14dp, stroke #E4E5EC), padding 12×7dp,
  gap 6dp; kolom: "PUTARAN n" mikro 10.5sp #8B909E letterSpacing .12 → waktu lap
  15sp bold (`#141519` tercepat / `#B5765F` terracotta terlambat / `#2B2F36`
  biasa; penanda hanya bila ≥ 2 putaran) → total mm:ss.cc 12sp #8B909E rata kanan.
- Logika UI (MainActivity): `stopwatchTicker` (postDelayed 47 ms) hanya hidup
  saat berjalan — mati sendiri saat dijeda; `refreshStopwatchUi()` menggambar
  ulang teks waktu/state/tombol/list dari prefs (idempoten, aman dipanggil dari
  mana pun); `ensureStopwatchTicker()` dipanggil saat masuk alat stopwatch &
  setiap toggle (agar centidetik hidup lagi setelah lanjut). `refreshStopwatchIsland()`
  di-throttle 450 ms (paksa via `force = true` saat aksi) dan ikut dipanggil
  `clockTicker` (500 ms) — pola `refreshTimerIsland()`. `onDestroy` meng-cancel
  ticker. `setActiveJamTool(3)` kini menampilkan panel stopwatch (placeholder
  "Stopwatch — segera hadir" dihapus dari jalur kode; swipe alat 0→1→2→3 tetap).
- Island (Kind STOPWATCH(2), menggeser rank MEDIA/NOTIFICATION/CHARGING):
  `setStopwatchState("running"|"paused"|…, elapsedMs)` — tayang hanya saat
  berjalan/dijeda (hilang saat reset/idle); judul "Stopwatch mm:ss" (formatClock
  bawaan, h:mm:ss bila ≥ 1 jam), subtitle "Stopwatch berjalan"/"Stopwatch dijeda",
  ikon ic_stopwatch, tanpa progress bar (progress01 = -1f; durasi tak berbatas),
  ongoing + expiresAt MAX_VALUE, update harian (`silent`).
  Expanded: area teks = OPEN_STOPWATCH (ketuk membuka JamGT alat stopwatch),
  tombol play/jeda (PLAY_PAUSE → `onToggleStopwatch` → toggle stopwatch) dan
  kotak stop (STOP_STOPWATCH → `onStopStopwatch` → reset ke nol + hapus putaran);
  kontrolW 80dp seperti Timer. Action enum +`STOP_STOPWATCH`,`OPEN_STOPWATCH`;
  handleAction dipetakan; compact = ikon + judul saja (tanpa equalizer).
  Wiring MainActivity: onToggleStopwatch → stopwatchTogglePressed(); onStopStopwatch
  → resetStopwatch + refresh; onOpenStopwatch → openJam + setActiveJamTool(3).
- Pratinjau (index.html): `.jam-stopwatch-panel` (tinggi 58mm, pola frame raised
  timer/alarm) + `.jw-time` (6.4mm bold tabular-nums), `.jw-state` mikro .26 em,
  `.sw-cta` lingkaran oranye #F97316 (pause-state = inset abu #DBDEE8 + glyph
  oranye, seperti jt-cta.pause-state), `.sw-btn` cembung putih, `.sw-lap*` kartu
  putih ber-border (fastest #141519 / slowest #B5765F); state tersimpan di
  localStorage `launchergt.jam.stopwatch.v1`; tick 47 ms; pill Island dibagi
  sumber `islandPillSource` (stopwatch > timer > media) via `applyIslandPill()`;
  tap alat ke-4 di `wireJamTools` menampilkan panel (placeholder disembunyikan).
- Verifikasi statis: XML ElementTree OK (activity_main), Python balanced-brace
  check, JS `node -e new Function` untuk seluruh <script> — OK. **Belum** ada
  JVM di sandbox → kotlinc/CI belum dijalankan; belum rilis.

### Addendum Putaran 9b — HUD stopwatch di wajah jam (permintaan pengguna: "Ganti hud jam jadi hud stopwatch")

Halaman stopwatch kini memakai wajah jam analog sebagai HUD (bukan lagi jam
biasa), searah pola HUD timer. Desain final (dipilih pengguna dari 3 referensi;
ilham utama = gambar 2 "wedge + jarum", semua dalam palet launcher & neumorphism):

- Android (AnalogClockView): mode baru `stopwatchMode` — saling eksklusif dengan
  `timerMode` (setMode satu mematikan yang lain). `setStopwatchHud(mode, running,
  elapsedMs)` menyimpan anchor (`stopwatchElapsedAtSyncMs`/`stopwatchSyncAtMs`);
  draw menghitung ulang elapsed = anchor + (now − syncAt) bila berjalan, sehingga
  sapuan tetap halus tanpa sinkron berkala dari caller. Tampilan:
  **WEDGE ORANYE #F97316** (sektor pie solid terisi dari posisi 12 searah jarum
  jam, 1 putaran / 60 detik, radius 0.64×radius wajah, digambar SEBELUM jendela —
  di bawah jendela & jarum; ala gambar 2) + **JARUM GELAP TEBAL #2B2F36** (stroke
  0.024×size, panjang 0.55R, ekor 0.13R, tanpa titik penyeimbang) menyapu halus;
  TANPA jarum jam/menit; ring tick + titik copper 12 tetap; pin tengah gelap +
  copper seperti mode lain. Jendela digital menampilkan **mm:ss.cc** (h:mm:ss bila
  ≥ 1 jam) — teks di-auto-fit (disusutkan maks. 88% lebar jendela) agar muat.
  Draw berkelanjutan via `postOnAnimation`. `onTouchEvent` (drag jendela) tetap
  eksklusif mode timer. contentDescription: "Hud stopwatch berjalan/dijeda".
- MainActivity: `setActiveJamTool` memakai `when` per alat — index 2 → timer
  (stopwatch HUD off), index 3 → timer off + `applyJamStopwatchHud(clock)`,
  selain itu keduanya off. `refreshStopwatchUi()` memanggil `applyJamStopwatchHud`
  saat alat aktif == 3 (anchor me-resync tiap aksi/tick 47 ms — aman karena draw
  menghitung ulang dari anchor).
- Pratinjau (index.html): `jamSwWedge` (`<path>` sektor pie oranye, radius 84,5,
  digambar setelah `jamTicks`) + `jamStopwatchSecondG` kini jarum gelap #2b2f36
  tebal (8.4px) tanpa titik ekor; `refresh()` memanggil `renderFace()` yang saat
  alat == 3 menyembunyikan `jamHour`/`jamMinute`/`jamSecondG`, mengisi `d` wedge
  dari fraksi detik berjalan, memutar jarum, dan mengisi `jamFaceTime` dengan
  **mm:ss.cc** (font-size 13.6 + textLength 66 spacingAndGlyphs; < 1 menit 19.8);
  `renderJam` tidak menimpa jendela saat stopwatch aktif dan memulihkan
  font-size/textLength saat kembali ke mode normal. `window.stopwatchHudOn`
  dipakai renderJam sebagai penjaga.

### Addendum Putaran 9c — Chrome stopwatch (ring + mahkota knob + pusher) HUD stopwatch

Permintaan user: "tambahkan seperti tombol di atas dan di sudut kanan kiri atas"
(referensi: stopwatch klasik — loop tali di puncak, mahkota knob lebar T,
2 pusher silindris miring, badan bundar). HUD tetap neumorphism & warna
launcher (navy gelap referensi sengaja TIDAK dipakai); yang diambil dari
referensi adalah SILUETnya.

- Wajah stopwatch dikecilkan & diturunkan (Android: `canvas.translate(cx, cy +
  0.017·size); scale(0.86)`; pratinjau: `jamSwDial` di-transform `translate(150
  155.1) scale(.86)`) — WAJIB karena canvas Android tidak overflow; di dalam
  transform itu digambar chrome SEBELUM dial (basisnya tersembunyi di balik
  bingkai wajah). Chrome juga dibungkus `translate(0, 4u)` (u = radius/132)
  agar ujung atas ring tetap di dalam kanvas/viewBox:
  - **Ring tali (lanyard loop)**: stroke rounded-rect #EEF0F5 (stroke 8u) dengan
    dual shadow (gelap #A69AA5B1 + glow putih, blur) + 2 outline edge #6E7590
    (luar/dalam); kecil & proporsional ala referensi (±46×21u).
  - **Batang ring → mahkota**: inset #DBDEE8 (jembatan antara ring & knob).
  - **Mahkota**: knob lebar T (53×27u, radius 7.5u) fill #EEF0F5 + outline
    #6E7590 + 3-layer dual shadow, 5 alur grip vertikal #5F6680 (2.7u).
  - **2 pusher silindris miring ±38°**: bodi 28×38u + tutup lebar 36×15u
    (radius 7u), keduanya #EEF0F5 + outline #6E7590, 2 alur grip (#5F6680);
    poros di ±77u dari pusat, sejajar posisi sudut stopwatch referensi.
  - Pratinjau TikTok-chrome: `.jamSwChrome`/`jamSwChrome` berisi ketiga elemen;
    `renderFace()` menampilkan/menyembunyikan pada alat 3 (transform dial &
    display chrome dilepas saat keluar alat). Geometri web disamakan persis
    dengan APK lewat unit yang sama (APK: u = radius/132; web: viewBox 300).
- Catatan revisi:
  1. Kontras awal terlalu lembut (#F7F8FC + alur #C9CCD6 @45%) — tombol
     nyaris tak terlihat di latar #EBECF0. Dinaikkan ke #EEF0F5 + outline
     #6E7590 + alpha bayangan ≈.65–.7; pratinjau dirender headless (resvg)
     sebelum dilaporkan.
  2. Siluet diperbarui mengikuti referensi user: ring tali + knob lebar
     (semula stadium tinggi beralur 4) + pusher 40°→38° & lebih silindris.
### Addendum Putaran 9d — Stopwatch HUD: tanpa jarum, jendela digital besar di tengah, daftar lap dinaikkan, bug waktu jam dunia

Permintaan user (Putaran 12, sesi lanjut):
1. "Kenapa waktu pada jam dunia terlihat lebih besar?" — Bug CSS di pratinjau:
   aturan `.jw-time{font-size:6.4mm;font-weight:900;...}` (milik waktu besar
   panel stopwatch) specificity-nya sama dengan `.jw-time{2.85mm}` milik baris
   jam dunia dan menang karena lebih akhir → semua waktu jam dunia ikut besar.
   Diperbaiki: aturan stopwatch di-scope ke `#jwTime`. APK tidak terdampak
   (jam dunia 18sp vs stopwatch 44sp, di XML terpisah).
2. "Pada HUD stopwatch, hilangkan garis jam, menit, dan detik." (dikonfirmasi
   via ask_user: opsi "tangan" = semua garis menyerupai jarum; tick tetap) —
   HUD stopwatch kini TANPA jarum sama sekali: jarum analog jam/menit (sudah
   disembunyikan) tetap sembunyi, dan jarum detik stopwatch gelap tebal
   DIHAPUS (APK: blok gambar jarum + pin tengah di stopwatchMode dihapus;
   pratinjau: `jamStopwatchSecondG` selalu display:none). Pin tengah (gelap +
   copper) juga disembunyikan saat stopwatch agar tidak menutupi jendela
   (web: `jamPinOuter`/`jamPinInner` display:none; APK: pin tidak digambar).
3. "Perbesar tampilan jam digital dan posisikan tepat di tengah." — jendela
   digital mm:ss.cc: pratinjau `jamFaceTime` dibungkus `<g id="jamWindow">`
   bersama pill/channel; alat 3 memberi transform `translate(150 150)
   scale(1.4) translate(-150 -202.8)` (teks ~27.7px, pill ~48px tinggi, tepat di
   pusat dial 150,150). APK: `drawDigitalWindow` dipanggil pada (cx, cy)
   dengan `canvas.scale(1.4)` di sekitar pusat. Timer (alat 2) & mode jam
   (alat 0/1) tetap: posisi jendela asli di y = cy + 0.40r, tanpa scale.
4. "Untuk daftar lap, bisa lebih dinaikkan." — spacer fleksibel di antara
   label PUTARAN dan daftar putaran di-nol-kan (web `.sw-spacer{flex:0}`,
   APK Space layout_weight 1→0) sehingga daftar langsung menempel di bawah
   label. Batas atas: berat label/scroll sendiri tetap.
5. Perbaikan penulisan jarum jam ganda (latent): `renderFace` (alat 3) dan
   `refreshJamTimerUi` (alat 2) sama-sama menulis `display` jarum → dipangkas;
   sekarang SATU penulis: `renderFace` (47ms) mematikan jarum saat alat 2|3
   (jadikan timer/stopwatch), menampilkan selain itu. `refreshJamTimerUi`
   tidak lagi menyentuh visibility jarum.
- Konsekuensi: wedge oranye tetap (pilihan opsi A) menyapu dari 12; chrome
  (ring + knob + pusher) tetap; tick tetap; jendela mm:ss.cc kini elemen
  sentral ala angka "1:00" di referensi stopwatch digital.
- Catatan render headless: resvg di sandbox TIDAK menggambar teks (tidak ada
  fontconfig; font_files yang dimuat pun tak menghasilkan glyph) — teks SVG
  tidak bisa diverifikasi visual di sini; struktur text element tidak berubah
  & path transform diverifikasi numerik (teks memetakan ke (150,150)).

- HUD tetap: wedge oranye terisi dari 12 + jendela mm:ss.cc (auto-fit); timer &
  mode jam tidak berubah sama sekali (chrome + transform hanya aktif saat
  `stopwatchMode`).

Penghapusan label "Ketuk bendera saat berjalan untuk mencatat putaran"
(atas permintaan): empty-state TextView `jamStopwatchLapsEmpty` dihapus dari
activity_main.xml (diganti `<Space>` weight=1 tanpa id agar isi panel tetap
seimbang), seluruh referensinya di MainActivity dihapus; pratinjau: `.sw-lapseempty`
dihapus (diganti `.sw-spacer`), `jwLapsEmpty` & logika hidden-nya dibersihkan.

### Addendum Putaran 9e — Alarm editor: unit waktu tergabung, toggle lebih terang, glyph centang lebih besar

Permintaan user (Putaran 12, sesi lanjut): "Pada pengaturan alarm, gabungkan jam
dan menit, perbaiki warna oranye gelap pada toggle agar lebih terang, terbesar
ikon glyph centang pada set alarm" (terbesar = perbesar).

1. **Jam & menit digabung jadi SATU unit waktu**: web `.ja-picker.big` kini
   berisi `.ja-timeunit` — pill inset CEKUNG (gradient #C9CEDD→#E6E8EF +
   dual inset shadow, radius 4.6mm) berisi [07][:][30] tanpa caption JAM/MENIT
   & tanpa chip raised terpisah; digits tetap 5.6mm, drag vertikal/ketuk +1
   per segmen (ids jaHour/jaMinute tak berubah; hint "GESER ANGKA UNTUK
   MENGUBAH" tetap). APK: blok dua kolom LinearLayout (+caption JAM/MENIT +
   kolon dengan marginBottom) diganti satu LinearLayout horizontal ber-
   background `@drawable/jw_time_channel` (layer-list inset gradient launcher,
   radius 18dp) berisi jamAlarmHour + ":" + jamAlarmMinute 40sp (naikan dari
   34sp), background angka @android:color/transparent; ids & wiring drag
   (setDragStepListener) tak berubah.
2. **Toggle oranye gelap → lebih terang**: `.mini-toggle.on` web `#b5765f →
   #e08a5a`; APK `ToggleView` compact `pTrackOn` `#B5765F → #E08A5A`
   (covers toggle "Alarm aktif" editor & toggle per-baris daftar alarm —
   keduanya ToggleView compact). Warna tetap oranye copper, hanya dinaikkan
   cahayanya; channel OFF tetap #DBDEE8.
3. **Ikon glyph centang tombol set alarm (save) diperbesar**: web
   `.ja-save svg` 42% → 57%; APK `jamAlarmSave` padding 8dp → 5dp
   (tombol 40dp tetap, glyph 22dp → 30dp ≈ +33%).

Catatan: di pratinjau headless, kedua toggle berubah untuk SEMUA .mini-toggle
(bukan hanya alarm) — konsisten dengan APK yang juga berbagi ToggleView
compact di halaman Pengaturan.

### Addendum Putaran 9j — Ikon alat JamGT aktif = oranye

Permintaan user (sesi lanjut 6): "Untuk 4 ikon figur jam, buat ikon aktif
berwarna orange, ikon tidak aktif tetap seperti ini."

- Web: `.jam-tool.active svg { stroke: #f97316 }` (sebelumnya `#3b4256`);
  ikon nonaktif tetap `#6a7284` via `.jam-tool svg`.
- APK: `setActiveJamTool` — `setColorFilter` ikon aktif `0xFFF97316`, idle
  `0xFF6A7284` (sebelumnya aktif `0xFF3B4256`). Sejalan dengan komentar
  `setActiveJamTool` yang sudah menyebut "glyph aktif oranye #F97316".
- Knob toggle tak diubah.

### Addendum Putaran 9i — Tombol chrome stopwatch di atas HUD bisa diklik

Permintaan user (Putaran 12, sesi lanjut 6): "Untuk stopwatch 3 tombol di atas
hud bisa di klik dengan fungsi yang sama dengan reset untuk tombol kiri,
play/pause untuk tombol tengah dan lap untuk tombol kanan."

Pemetaan (dipotret dari layout chrome stopwatch di wajah jam):
- **Pusher kiri** (silinder miring −38°) → sama dengan tombol **Reset**
  (web `jwReset`; APK `jamStopwatchReset`): hanya aktif saat berhenti & ada
  waktu (`!running && elapsed > 0`); guard dipindah ke dalam
  `stopwatchResetPressed()` agar jalur panel & chrome sama-sama aman.
- **Mahkota tengah** (knob lebar/T) → sama dengan tombol **Mulai/Jeda**
  (web `jwToggle`; APK `jamStopwatchToggle`): `toggleStopwatch` + refresh +
  island + ticker — `stopwatchTogglePressed()`.
- **Pusher kanan** (+38°) → sama dengan tombol **Lap**
  (web `jwLap`; APK `jamStopwatchLap`): hanya saat berjalan —
  `stopwatchLapPressed()` kini juga menjaga langsung.

Web: chrome TIDAK diubah sama sekali (tetap di dalam `<g id="jamSwDial">`,
muncul dari belakang bezel seperti desain sebelumnya — user eksplisit menolak
versi "tombol overlay" yang diundi paling atas + peredup opacity). Klik/tap
ditangani lewat **layer hit tak terlihat** `#jamSwChromeHit` (anak terakhir
`<svg>`, di atas segalanya, `fill-opacity=0`, `pointer-events=all`): tiga area
`#jamHitLeft` (pusher kiri), `#jamHitCrown` (mahkota), `#jamHitRight`
(pusher kanan) — role=button, tabindex=0, aria-label, Enter/Space = klik,
`:focus-visible` stroke samar utk keyboard. `renderFace` memberi transform
IDENTIK dengan dial (`translate(150 155.1) scale(0.86) translate(-150 -150)`
saat alat stopwatch; di-reset di mode lain). Klik = `.click()` tombol panel
(`jwReset`/`jwToggle`/`jwLap`) → guard, umpan balik & island terbawa otomatis.

APK: `AnalogClockView` merekam area hit saat menggambar chrome
(`ChromeHit`: pivot + sudut rotasi + rect lokal ber-skala u; mahkota = rect
biasa — dihitung ulang tiap `onDraw`, termasuk offset translate 4u).
Karena SELURUH wajah (chrome + dial) digambar di dalam satu canvas ber-transform
(`translate(cx, cy + 0.017·size) → scale(0.86) → translate(-cx,-cy)` pada mode
stopwatch), hit disimpan dalam koordinat LOKAL (sebelum transform);
`hitStopwatchChrome()` mengonversi titik view → lokal
(`local = (view − (cx, cy + δ))/0.86 + (cx, cy)`) sebelum menguji
mahkota → 1, pusher kiri → 0, pusher kanan → 2.
`onTouchEvent(ACTION_DOWN)` pada `stopwatchMode` memanggil
`onStopwatchChromeButton`;
`MainActivity.setupJamStopwatchPanel()` memetakan 0/1/2 ke handler panel yang
sama. Redup versi sebelumnya (web `.sw-chrome-off` / APK `saveLayerAlpha`)
dihapus — redup bukan bagian dari desain sebelumnya & user tidak memintanya;
guard saja yang menentukan aktif/nonaktif (sama seperti tombol panel: no-op saat
buntu). Haptic final tetap dari handler (bukan dari view — menghindari getar
ganda). A11y: contentDescription HUD stopwatch menyebut fungsi tiap tombol.

### Addendum Putaran 9h — Bingkai jam digital TIMER & STOPWATCH menjadi lingkaran

Koreksi user (Putaran 12, sesi lanjut 5): yang dimaksud sebelumnya bukan alarm
& timer, melainkan **timer & stopwatch**; jendela kecil di jam dunia & alarm
**dikembalikan ke pill** seperti semula.

- **Mode jam dunia & Alarm**: jendela HH:MM kecil di bawah dial — pill 76.56×34.32
  seperti semula (dibatalkan jadi lingkaran pada 9h versi awal; dibatalkan
  kembali). Web: `#jamWindow` rect + clip `winChan` rect; APK:
  `else -> drawDigitalWindow(canvas, cx, wCy, size, radius, winText)`.
- **Mode TIMER** (tetap lingkaran seperti 9h versi awal): lingkaran d ≈ 160
  di tengah dial, `#jamTimerCircle` / `drawDigitalBadge(badgeScale = 2.1f)`,
  nyaris selebar ring track.
- **Mode STOPWATCH** (baru): ikut jadi lingkaran di tengah dial, badgeScale
  1.4f (d ≈ 0.81R, padanan lebar pill 1.4x yang lama). Teksnya berbagi
  `#jamHudTime` (web) / `drawDigitalBadge` (APK) dengan timer; pin tetap hilang.
- Catatan urutan kerja: 9h versi awal (lingkaran untuk jam kecil & timer)
  sempat dikerjakan, lalu dikoreksi user di sesi sama sebelum dirilis —
  keadaan akhir = pill untuk jam/alarm/dunia + lingkaran besar untuk
  timer & stopwatch.

### Addendum Putaran 9g — Koreksi unit pemilih timer (jam:menit), toggle daftar alarm mini, HUD timer TERBESAR

Putaran 12 sesi lanjut 3 (klarifikasi user):

1. **Timer: pemilih durasi menjadi JAM:MENIT ala pemilih set alarm** (mengoreksi
   menit:detik di 9f atas). Segmen JAM (00–02, ketuk/seret ±1 jam) & segmen MENIT
   (00–59, ketuk/seret ±1 menit); total tetap terkunci 60 dtk–120 mnt; geser di
   HUD wajah jam (menit/detik) tidak berubah. Format sisa tampil h:mm:ss bila ≥ 1
   jam (HUD wajah, pill Island, jam digital di face normal tidak terpengaruh).
   Web: `jtHour:jtMinute` menggantikan `jtMinute:jtSecond`; `MIN_TOTAL` kembali
   60 000 md. APK: `jamTimerHour` (dari `jamTimerSecond`), clamp kembali
   60 000 md, `refreshJamTimerPicker` jam/menit.
2. **Daftar alarm: toggle tampilan diperkecil agar tidak menabrak label waktu**:
   web `.ja-row .mini-toggle` 11→8 mm track (knob 3.6 mm); APK varian baru
   `ToggleView.mini` (track 40×19 dp, pad 1 mm, tanpa ring/glyph, channel ON
   #E08A5A) — editor & Pengaturan tetap varian compact (54×26 dp).
3. **HUD timer: jam digital TERBESAR + bingkai nyaris selebar lingkaran dalam**:
   jendela digital timer dipindah ke TENGAH dial, diperbesar scale 2.1×
   (lebar bingkai ≈ 1.22R ≈ 161 unit viewBox — hampir selebar ring track
   r = 0.68R diameter 180), font besar (auto-fit), PIN TENGAH dihilangkan;
   ring track/busur oranye/titik ujung tetap. Teks ≥ 1 jam = h:mm:ss.
   Web: `#jamTimerWindow` baru (`#jamHudTime`, clip `winChanTimer`) — dipakai
   timer & stopwatch; `#jamWindow` kecil kembali khusus mode jam normal
   (HH:MM); drag geser HUD memakai `jamHudTime`.
   APK: `drawDigitalWindow(..., scale: Float = 1f)`; timer memanggil
   `scale = 2.1f` di (cx, cy); pin tengah tidak digambar di timerMode.

### Addendum Putaran 9f — Alarm: daftar ber-tombol hapus, editor dirampingkan; Timer: pemilih menit:detik

Permintaan user (Putaran 12, sesi lanjut 2): "Pada pengaturan alarm, hapus
label GESER ANGKA UNTUK MENGUBAH dan keterangan Berbunyi hari ini pukul 10.00.
pada daftar alarm, tambahkan tombol hapus dengan glyph ikon yg sesuai di kanan
toggle. pada timer, ganti tombol panah atas bawah dengan pemilih waktu yg sama
dengan di pengaturan set alarm."

1. **Editor alarm dirampingkan (web + APK)**: label/caption "GESER ANGKA
   UNTUK MENGUBAH" DIHAPUS; baris keterangan/status "Berbunyi hari ini pukul
   HH.MM" (web `#jaStatus` / APK `jamAlarmStatus`) DIHAPUS — sisa info
   pengulangan (`.ja-repeat-hint` / `jamAlarmRepeatHint`) tetap. `statusLabel`/
   `alarmNextLabel` tetap dipakai untuk toast "Alarm tersimpan — ..." setelah
   simpan (screen editor bersih; notifikasi singkat tetap informatif). APK:
   fungsi `alarmNextLabel` dipertahankan (hanya pemanggil di 

   `refreshAlarmEditorViews` yang dicabut).
2. **Daftar alarm: tombol hapus tong-sampah di kanan toggle (web + APK)**:
   glyph `ic_delete` (tong sampah terracotta #C2410C, bentuk SAMA dengan tombol
   hapus editor). Web: tombol `.ja-del` datar (ikon #9AA0AD → hover/active
   #C2410C) disisipkan setelah `.mini-toggle`; APK: `ImageView` 38dp (ikon
   24dp) + background `jw_chip_selector`, setelah `ToggleView`. Klik = hapus
   langsung dari store + `scheduleAllAlarms` + refresh daftar + toast "Alarm
   HH:MM dihapus"; `stopPropagation`/terpisah dari zona buka editor.
3. **Timer: tombol panah ▲▼ diganti pemilih menit:detik tergabung** (pola
   persis unit waktu alarm / `.ja-timeunit` / `jw_time_channel`): segmen MENIT
   (ketuk +1 menit / seret vertikal ±1 menit, tampil s.d. 120) & segmen DETIK
   (ketuk +5 dtk / seret ±5 dtk) — geser/tap diabaikan saat timer berjalan
   (selaras geser di HUD; chips tetap “getar” sebagai umpan balik). Rentang
   total diperluas 60 dtk → 1 dtk (selaras geser-detik HUD). Web: markup
   `#jtTimeUnit > #jtMinute:#jtSecond` + handler `wirePickerDrag`; APK:
   `jamTimerPicker` berisi `jamTimerMinute`/`jamTimerSecond` via
   `setDragStepListener`; panah `jamTimerMinus`/`jamTimerPlus`,
   `setHoldRepeatListener`, `jamTimerStepPressed` dan ikon chevron dihapus.
   Chips 1–120 menit, Reset & Mulai/Jeda tetap.

Kandidat kenaikan: VC173 / "1.171" (live VC172 / 1.170). JANGAN bump/commit/rilis
tanpa perintah "Rilis".

Ikon aplikasi di dalam IkonGT (v1.202): ikon app perangkat dibuat SATU
PER SATU, diurutkan berdasarkan abjad (berdasarkan nama resource gt_*). Atas
permintaan, SEMUA ikon lama (48 buah, lingkaran #8B94B4 + glif putih) DIHAPUS —
tersisa hanya `gt_1111`. Desain barunya = tombol aplikasi di Super App: latar
penuh #EBECF0 + tile cembung squircle (radius 27.5, dual-shadow: tepi gelap
#A9AFBD +1.6dp bawah-kanan, highlight #FFFFFF −1.6dp atas-kiri, muka #EBECF0)
+ glif lingkaran periwinkle #8B94B4 (r=45 — persis 83,3% seperti PNG
`ic_sa_jam`/`ic_sa_icons` APK: bbox 360/432px) berisi numeral "1 pangkat 4"
knockout #EBECF0 — persis bahasa JAM_ICON / IKON_ICON di pratinjau. Angka 4
dibaris ulang: kaki diagonal (81,17→60,45), batang vertikal melebihi crossbar
(81,17→81,56), crossbar (56,45→95,45) — terbaca sebagai "4", bukan palang. `gt_1111` memetakan
app 1.1.1.1 (Cloudflare, package com.cloudflare.onedotonedotonedotone,
appfilter → com.cloudflare.app.presentation.main.SplashActivity + fallback
per-paket). `IconsCatalog.kt` kini hanya 1 entri; `appfilter.xml` kini hanya
1 pemetaan.

Preview & IkonGT APK (v1.202): halaman IkonGT menampilkan kisi ikon
(4 kolom, label di bawah, persis tampilan launcher Android). Web: `#iconsScreen`
di index.html berisi `.ig-scroll` (SVG inline hasil konversi langsung dari
gt_1111.xml). APK: `IconPackActivity` merender `IconsCatalog.ALL` via
ImageView + TextView dengan teks header "1 ikon gaya JamGT — dibangun ulang
bertahap satu per satu, mulai dari 1.1.1.1."

Aturan rilis (2026-12-12, atas permintaan): setiap ada perubahan → langsung
commit + push (CI) + rilis rolling `latest`, tanpa menunggu batch.

Launcher v1.203 (VC205) — Halaman IkonGT di DALAM LauncherGT berisi kisi ikon
(cermin pratinjau web & kisi IkonGT): ScrollView (#iconsModuleScroll) + header
"IkonGT" (22sp bold #2B2F36) + subjudul dinamis "N ikon gaya Super App —
tampilan seperti di Android" (#iconsModuleSub) + kisi 4 kolom ImageView(56dp)
+ label 11sp #3A3F4A (ikon & katalog dari :icons via IconsCatalog.ALL), padding
bawah 76dp agar tidak tertutup tombol voice. Sebelumnya halaman IkonGT di APK
hanya halaman bersih (kosong) — ikon hanya ada di pratinjau web & aplikasi
IkonGT. Dibangun lazy saat openIconsApp() pertama (iconsGridBuilt).

Launcher v1.204 (VC206) + IkonGT v1.8 (VC9) — Kisi halaman IkonGT dirombak jadi
ala App Drawer + tombol persis Super App; DESAIN IKON paket dipecah dua:
`gt_1111.xml` (full-bleed, untuk paket ikon) & `gt_1111_art.xml` (transparan —
lingkaran periwinkle + numeral 1⁴ knockout; dipakai tombol Super App di kisi).
- `SoftTileView` DIPINDAH ke modul :icons (package com.gt30pro.icons); launcher
  memakai typealias `SoftTileView` lama; dipakai bersama KEDUA aplikasi.
- Halaman IkonGT (LauncherGT) & kisi pratinjau (IkonGT): tata letak seperti
  halaman App Drawer — baris dari atas (paddingTop ~mm2f), kolom TETAP selebar
  1/gridCols (launcher: gridCols() dari pengaturan, default 5; IkonGT: 5), tile
  di tengah slot, tanpa label, padding bawah 76dp clear tombol voice (launcher).
- Tombol = SoftTileView (47.25dp, radius 2mm, dual-shadow cembung #EBECF0) +
  glif 75% (porsi kit) — persis tombol JamGT/IkonGT Super App. Header "IkonGT"
  dihapus (drawer tak berjudul; tombol voice tetap).
- Preview index.html: `.ig-page` (grid 5 kolom, `.app-icon` tiles Super App)
  menggantikan `.ig-scroll`/label; label versi 1.204 (206).

Launcher v1.205 (VC207) + IkonGT v1.9 (VC10) — Kisi ikon IkonGT dibuat
IDENTIK halaman App Drawer: nol padding horizontal (flush tepi kiri-kanan,
sel + spacer bobot seperti createRowSpacer APK), padding atas mm(2f)
(≈12.6dp), baris dari atas, kolom tetap 5 (bukan gridCols pengaturan),
kapasitas 5 x 10 = 50 ikon, tanpa label, tile = SoftTileView + glif 75%
(persis tombol Super App & sel drawer). App IkonGT: grid dikompensasi
marginStart/End −28dp agar flush meski halaman memakai padding 28dp.
Preview index.html: `.ig-page` → grid 5 kolom `auto` + `space-between`,
padding 0 horizontal, padding-top 2mm, align-content start (cermin APK).

Launcher v1.207 (VC209) + IkonGT v1.11 (VC12) — REVERT v1.206 (permintaan
pengguna "Kembalikan seperti sebelumnya"): halaman IkonGT dikembalikan persis
kondisi v1.205 (kisi flush 5 kolom x 10 baris, tile SoftTileView glif 75%,
TANPA bar bawah toggle/gear/search/voice; tombol voice melayang bottom|end
kembali). Nomor versi dinaikkan agar terpasang di atas v1.206/VC208.

Launcher v1.208 (VC210) + IkonGT v1.12 (VC13) — Halaman IkonGT kini punya AREA
tampilan ikon: inset 5mm (31.5dp) dari tepi kiri-kanan layar; area membentang
vertikal dari 2 cm (126dp) sampai 14,5 cm (913.5dp) dari tepi bawah (tinggi
12,5 cm / 787.5dp, dipatok layout_gravity=bottom lewat FrameLayout
#iconsModuleArea). Kisi di dalam area tetap gaya App Drawer (baris dari atas,
kolam tetap 5, tanpa label, tile flush tepi area). Preview index.html:
`.ig-page` absolute dengan left/right 5mm, bottom 20mm, tinggi 12,5cm.

Launcher v1.209 (VC211) + IkonGT v1.13 (VC14) — AREA tampilan ikon IkonGT
diubah persis mengikuti screenshot App Drawer perangkat (Screenshot_20261213-
001851, 1224x2720, skala 47.25dp tile = 156px => 1dp = 3.3px):
- FrameLayout #iconsModuleArea: inset 39.7dp (6,3mm) tepi kiri, 35.9dp (5,7mm)
  tepi kanan; dipatok tepi atas (layout_gravity=top) dengan marginTop 76.7dp
  (12,2mm) — persis posisi baris pertama di screenshot.
- Tinggi sel baris kisi = mm(9.72f) (61.2dp / 202px) — tile 47.25dp + gap
  vertikal ~13.95dp; 10 baris => bbox ikon ~598dp (94.9mm) persis gambar.
- Preview index.html: `.ig-page` absolute left 6.3mm / right 5.7mm / top
  12.2mm / tinggi 97.2mm, grid-auto-rows 9.72mm (cermin APK).

Launcher v1.210 (VC212) + IkonGT v1.14 (VC15) — AREA tampilan ikon IkonGT
disamakan PERSIS dengan posisi awal ikon App Drawer (jawaban pengguna:
"Samakan saja persis dengan app drawer (60,15dp spacer + padding drawer di
kode launcher)"; punchhole = atas-tengah): marginTop area = 60.15dp +
mm(2f)=12.6dp => ikon mulai 72.75dp dari tepi atas (drawer: superAppScreen
LinearLayout spacer 60.15dp + HorizontalPagerView -> halaman paddingTop mm2f).
Inset kiri 39.7dp / kanan 35.9dp dan tinggi sel baris 61.2dp TIDAK berubah.
Preview index.html: `.ig-page` top = 11.5476mm (9.5476+2).

Launcher v1.211 (VC213) + IkonGT v1.15 (VC16) — Ikon 1.1.1.1 (dalam aplikasi)
diperkecil glif "1 pangkat 4"-nya: gt_1111_art.xml DIHAPUS; diganti
`gt_1111_art.png` (supersample 432px, transparan): bingkai lingkaran TETAP
r=45 (#8B94B4) + inner shadow gelap #141A26 (blur ~2.6mm arc TL, alpha ~.65)
+ inner shadow terang #FFFFFF (arc BR, alpha ~.8), keduanya clipped ke disc;
glif numerals diperkecil 0.72 -> 0.56 (knockout transparan). Preview web:
tile katalog SVG ikut diperbarui (numeral scale 0.56 + 2 gradien inner shadow
ig1111ShTL/ig1111ShBR). Paket ikon (gt_1111.xml, full-bleed) TIDAK berubah.

Launcher v1.212 (VC214) + IkonGT v1.16 (VC17) — Inner shadow bingkai lingkaran
ikon 1.1.1.1 DISAMAKAN PERSIS dengan inner shadow ikon JamGT di Super App
(ic_sa_jam.png): di APK arc-blur diganti shading diagonal yang diekstrak
PER-PIXEL dari ic_sa_jam.png (Geometri lingkaran identik 432px/r=45; mask
hands Jam disingkirkan + di-blur 7px untuk mengisi area di bawah numeral).
Pratinjau web: gradien tile katalog = gradien JamGT web (ig1111ShTL 18,18 ->
61.875,61.875 #141A26 .5 -> 0; ig1111ShBR 90,90 -> 46.125,46.125 #FFFFFF .62
-> 0).

Launcher v1.213 (VC215) + IkonGT v1.17 (VC18) — Empat perubahan:
1. IKON BARU: WhatsApp (`gt_wa`). Aturan pembuatan ikon IkonGT (berlaku
   untuk semua ikon berikutnya, konsisten): desain 1.1.1.1 = tile cembung
   #EBECF0 (radius 27.5, dual-shadow #A9AFBD +1.6 / #FFFFFF −1.6, muka
   #EBECF0, full-bleed `gt_<app>.xml` untuk paket ikon) + glif lingkaran
   periwinkle #8B94B4 (r=45) dengan inner shadow = shading diagonal yang
   diekstrak per-pixel dari `ic_sa_jam.png` (lihat v1.212) + glif aplikasi
   knockout transparan (artwork `gt_<app>_art.png`, supersample 432px/4x).
   Glif WhatsApp = path resmi simple-icons (CC0) viewBox 24, digambar
   translate(35.25,35.25) scale(1.5625) — tinggi ≈37.5 unit (42% diameter
   disc, setara numeral 0.56 milik 1.1.1.1); knockout via subtract mask,
   tepi knockout blur ~1px. `appfilter.xml`: com.whatsapp/com.whatsapp.HomeActivity
   → gt_wa (fallback per-paket mencakup activity lain di paket yang sama).
   `IconsCatalog` kini 2 entri (1.1.1.1, WhatsApp); teks IkonGT app "2 ikon".
2. GANTI ICON (hold aplikasi perangkat): pemilih gambar dari GALERI DIHAPUS;
   kini menampilkan kisi ikon IkonGT (dialog #F2F3F7, 5 kolom ala halaman
   IkonGT, SoftTileView glif 75%). Ketuk ikon = render artwork ke PNG 432px
   & simpan sebagai ikon kustom aplikasi (draw di tile SoftTileView, persis
   jalur ikon bawaan/jamStyle). "Kembalikan icon bawaan" tetap tersedia.
3. SEARCH BAR IKONGT: halaman IkonGT kini punya bar bawah (Cermin bar Super
   App — SearchBarView ring RAISED + channel cekung #DBDEE8, posisi & margin
   identik: marginStart 31.5dp, marginEnd 35.7dp, marginBottom 39.4dp;
   tombol voice di kanan menggantikan tombol voice melayang lama, id
   `moduleVoiceIcons` dipertahankan). FUNGSI HANYA mencari ikon di dalam
   IkonGT (filter label katalog live; state kosong = "Tidak ada ikon cocok").
   Tanpa switch/gear (tidak ada fungsinya di halaman ini). Back di searchbar
   = lepas fokus. Pratinjau web: `.ig-bottom` (cermin APK) + `#igSearch`.
4. Preview web (index.html): tile WhatsApp (SVG cermin; gradien igWAShTL/
   igWAShBR, glif #EBECF0), filter kisi `#igSearch`, `#igEmpty`, bar bawah
   `.ig-bottom`, teks versi 1.213 (215).

Catatan: halaman IkonGT sebelumnya menolak bar bawah (v1.206 di-revert oleh
pengguna 2026-12-13) — penambahan kali ini ATAS permintaan eksplisit
pengguna ("apakah di ikongt sudah diberi searchbar ... fungsinya hanya
untuk mencari ikon di dalam ikongt").

Launcher v1.214 (VC216) — FIX kisi IkonGT "tidak urut / meloncat ke kolom 5":
baris parsial sebelumnya memakai spacer berbobot tanpa spacer penutup, sehingga
ikon terakhir terdorong ke tepi kanan (posisi kolom 5). Kisi IkonGT kini memakai
KOLOM TETAP 1/5 layar per kolom dengan tile di tengah (persis halaman Super App) —
ikon selalu berurutan dari kolom 1; sisa kolom baris terakhir diisi slot kosong
berbobot sama untuk menjaga alignment. Preview: `.ig-page` grid-template-columns
repeat(5, 1fr) + justify-items center.

Launcher v1.215 (VC217) — Search bar IkonGT: saran/prediksi kini tampil sebagai
DAFTAR VERTIKAL autocomplete di atas searchbar (persis mekanisme saran apps di
search bar Super App, tapi khusus ikon IkonGT): satu baris per hasil = tile art
ikon (8.2mm) + nama 14.5sp; maks 8 hasil; kartu #F2F3F7 radius 3.2mm elevation
(dp 8), ripple per baris; muncul saat mengetik (query kosong/0 hasil = hilang);
ketuk baris = TERAPKAN TEKS saja (set teks = label persis + filter; keyboard
ditutup; daftar hilang) — TIDAK ada aksi lain (bukan membuka app / menerapkan
ikon). Back saat daftar terbuka = tutup daftar; back lagi = lepas fokus input;
halaman ditutup = daftar ditutup. Pratinjau web: `.ig-suggest` (cermin) +
`renderIgSuggest`; Escape menutup daftar.

Launcher v1.216 (VC218) + IkonGT v1.18 (VC19) — Ikon baru: GALERI.
Glif digambar sendiri (bukan glyph merek): bingkai foto (rounded rect stroke
5.5) + matahari (circle fill r4.4 @ 40,44.5) + pegunungan (polyline stroke 4.5) —
bahasa stroke knockout identik numeral 1.1.1.1. Artwork `gt_gallery_art.png`
(432px; shading diagonal per-pixel dari ic_sa_jam.png; knockout) & full-bleed
`gt_gallery.xml` (glif #EBECF0). `appfilter.xml`: pemetaan UMUM lintas ROM/OEM
atas permintaan pengguna ("pakai paket umum saja") — com.android.gallery3d,
com.sec.android.gallery3d, com.miui.gallery, com.coloros.gallery3d,
com.oplus.gallery3d, com.vivo.gallery, com.huawei.gallery, com.transsion.gallery,
com.transsion.gallery3d (semua → gt_gallery; fallback per-paket di IconPack.kt).
Bila ikon Galeri tidak berubah di Infinix GT 30 Pro, pengguna diminta menyebut
nama paket persis Galeri (Setelan → Aplikasi → Galeri → info aplikasi).
IconsCatalog kini 3 entri (1.1.1.1, WhatsApp, Galeri); app IkonGT "3 ikon".
Preview web: tile Galeri (gradien igGalShTL/BR, glif #EBECF0), versi 1.216 (218).

Launcher v1.217 (VC219) + IkonGT v1.19 (VC20) — Ikon Galeri diganti GLIF AI
Gallery (Infinix XOS) + ukuran glif disamakan dengan glif WhatsApp.
Glif lama (bingkai foto + matahari + pegunungan bergaya stroke) DIHAPUS.
Glif baru = siluet ikon AI Gallery resmi (diukur per-pixel dari ikon resmi
(image-search/infinix-ai-gallery-app-icon-2.jpg)): matahari = lingkaran
(730,262) r=92; gunung kiri apex rounded (392,360), base (104,894)-(566,894);
gunung kanan apex rounded (719,474), base (545,894)-(996,894); ketiganya FILL
pilih knockout (tanpa stroke). Seluruh glif dirender dengan transform
translate(25.707,26.509) scale(0.0517241) pada viewBox 108 ⇒ tinggi glif
37,5 unit PERSIS sama dengan glif WhatsApp (24 × 1,5625) — permintaan pengguna
("Samakan ukuran glif dengan glif whatsapp"). Artwork `gt_gallery_art.png`,
full-bleed `gt_gallery.xml` (group translate/scale + fill #EBECF0), dan tile
web (index.html) memakai geometri identik. `image-search/` tetap untracked.

Launcher v1.218 (VC220) + IkonGT v1.20 (VC21) — Ikon Alibaba (Alibaba.com)
ditambahkan sebagai ikon ke-4. Glif = huruf “a” wajah Alibaba.com (siluet
resmi, warna putih pada ikon resmi), ditelusuri per-pixel dari ikon resmi
(500px, image-search/alibaba-com-app-icon-official-2.jpg; hanya area glif,
wordmark “Alibaba.com” DIHAPUS karena tidak terbaca pada ukuran ikon).
Segmentasi: ambang near-white, bbox (162..332, 135..248), satu kontur terluar
(cv2.RETR_EXTERNAL, approxPolyDP eps 4.0 → 181 titik, dihaluskan Catmull-Rom →
kubik Bezier), dinormalisasi ke tinggi 37,5 unit (viewBox 108) PERSIS seperti
glif WhatsApp/Galeri, terpusat di (54,54). Knockout solid #EBECF0 (tanpa
stroke) konsisten dengan glif lainnya; kontur digambar fillType evenOdd
(Android) / fill-rule evenodd (web). `appfilter.xml` memetakan
com.alibaba.intl.android.apps.poseidon (paket Alibaba.com terverifikasi) →
gt_alibaba dengan fallback per-paket. IconsCatalog = 4 entri, kisi IkonGT &
dlganti icon ikut, tile web ke-4, label "4 ikon" di IconPackActivity.
`image-search/` tetap untracked. Verifikasi visual di HP = pengguna.

Launcher v1.219 (VC221) — Fix: gestur navigasi sistem (swipe-up dari tepi
bawah = aksi Home) kini kembali ke homescreen dari halaman mana pun di
dalam launcher. Akar masalah: seluruh layar bawaan launcher (Jam, IkonGT,
Pengaturan, Super App, App Drawer = halaman-halaman HorizontalPagerView)
berada di MainActivity tunggal yang sama (launchMode singleTask), sedangkan
gestuir swipe-up di tepi bawah ditangani SISTEM, bukan oleh touch listener
launcher; ia tiba sebagai intent MAIN+CATEGORY_HOME di onNewIntent — yang
sebelumnya tidak bereaksi sama sekali (hanya ekstra voice/pengaturan/
iconpack yang diproses). Fix: onNewIntent kini memanggil goHomeFromAnywhere()
bila intent memuat kategori HOME (menutup Jam/IkonGT/Pengaturan/Super App +
pager ke halaman 0). IkonGT tidak berubah (v1.20).

Launcher v1.220 (VC222) + IkonGT v1.21 (VC22)
1) Kisi IkonGT (dan semua pemakai IconsCatalog.ALL: dialog "Ganti icon",
   saran pencarian, halaman IkonGT, pratinjau web) kini TERURUT BERDASARKAN
   NAMA APLIKASI (alfabet): 1.1.1.1, Alibaba, Android TV Remote, Galeri,
   WhatsApp — permintaan pengguna ("Udutkan daftar ikon di IkonGT berdasarkan
   nama aplikasi"). Penerapannya: `sortedBy` di IconsCatalog + urut tile di
   index.html.
2) Ikon baru: Android TV Remote (Google). Glif = d-pad melingkar dari ikon
   resmi (image-search/android-tv-remote-app-icon-google-4.png, 140px, diukur
   per pixel): lingkaran putih luar r=41 px di (70,89), cakram dalam r=19,
   4 segitiga arah (▲▼◀▶) di atas ring — dinormalisasi ke viewBox 108 dengan
   diameter glif 37,5 unit (persis glif WhatsApp). Aturan knockout: RING saja
   yang ditransparankan (artwork) / difill #EBECF0 (paket ikon); segitiga &
   cakram tengah TETAP periwinkle #8B94B4 (seperti aslinya abu & teal).
   appfilter: com.google.android.tv.remote + com.google.android.tv.remote.service
   → gt_androidtvremote (fallback per-paket). Nama aktivitas utama kedua
   paket belum diverifikasi — dipetakan via fallback per-paket. Verifikasi
   visual di HP = pengguna.

Launcher v1.221 (VC223) + IkonGT v1.22 (VC23) — Glif WhatsApp & Android TV
Remote diperbesar agar sebanding dengan glif lainnya (permintaan pengguna).
Ukuran tinta sebelum → sesudah (diukur dari artwork, viewBox 108):
WhatsApp 37,2 × 37,2 unit → 44,8 × 44,8 unit (transform
translate(31,5,31,5) scale(1,875) di XML/HTML); Android TV Remote
37,5 × 37,5 unit → 45,0 × 45,0 unit (ring r 18,75→22,5; cakram dalam
r 8,69→10,43; segitiga di-scale x1,2 dari pusat 54,54: apex 38,45→35,34,
base 41,65→39,18, half 3,05→3,66). Sebagai pembanding: 1.1.1.1 tinta
36,0 × 40,8; Alibaba 56,5 × 37,5; Galeri 45,2 × 37,5.

CATATAN ALUR KERJA BARU (permintaan pengguna): mulai ikon berikutnya,
desain ikon DITAMPILKAN DAHULU di chat untuk konfirmasi SEBELUM dibuat/rilis.

Launcher v1.222 (VC224) + IkonGT v1.23 (VC24) — Ikon APK Extractor
(Frameware, com.frameware.apkextractor) ditambahkan sebagai ikon ke-6.
Desain dikonfirmasi pengguna SEBELUM rilis (alur kerja baru): Varian A —
minimal (dokumen outline bersudut lipat + kubah kepala robot Android,
tanpa teks). Geometri (viewBox 108, tinggi glif 45 unit + stroke 4,7):
page M42,31.5 … V37 Q36.5,31.5 42,31.5 Z; fold M57.5,31.5 V45.5 H71.5;
kubah robot R10.5 di (54,56) FILL #EBECF0; dua mata periwinkle
(50.2/57.8, y 51.5/52.8, r 1.3–1.4) — di XML flat #8B94B4; di art PNG
disalin dari disc_full yang di-shade dan di-multiply 0.78 (lebih gelap) agar
mata terbaca pada kubah yang transparan. Knockout: page + fold (stroke
#EBECF0) & kubah solid; mata TIDAK diknockout (periwinkle). appfilter:
com.frameware.apkextractor (paket dari Play Store) → gt_apkextractor via
fallback per-paket (nama aktivitas utama belum diverifikasi). Daftar IkonGT
terurut alfabet (1.1.1.1 … WhatsApp, APK Extractor di posisi 4) — alur
"tampilkan desain dulu di chat" berlaku mulai ikon ini.

Launcher v1.223 (VC225) + IkonGT v1.24 (VC25) — Ikon APK Extractor:
ditambahkan LABEL "APK" di bawah kubah robot (permintaan pengguna;
dikonfirmasi di chat sebelum rilis). Huruf stroke 2,05 #EBECF0:
A M40.3,73 L44.6,61 L48.9,73 (palang M42.1,69.3 H47.1);
P M52.4,73 V61 H57.3 A3.7,3.5 0 0 1 57.3,67.6 H52.4;
K M61.9,73 V61 + M61.9,65.6 L67.1,61 + M61.9,63.8 L67.8,73.
Knockout art PNG ikut memasukkan goresan teks ke mask. Tata letak lainnya
tidak berubah (dokumen lipat + kubah R10.5 + mata periwinkle).

Launcher v1.224 (VC226) + IkonGT v1.25 (VC26) — Ikon Google Authenticator
(Google) ditambahkan sebagai ikon ke-7. Desain dikonfirmasi pengguna di chat
SEBELUM rilis (alur kerja "tampilkan desain dulu"): glif "brankas G" monochrome
gaya ikon resmi Google Authenticator (rounded-square putih + glif abu gelap —
referensi image-search/google-authenticator-app-icon-3.png; paket Android
saat ini com.google.android.apps.authenticator2, paket lawas
com.google.android.apps.authenticator). Geometri (viewBox 108, knockout
#EBECF0, stroke-linecap butt, tile cembung + disc #8B94B4 standar IkonGT):
busur luar r=17.5 stroke 8.0 M70.4446,48.0146 A17.5,17.5 0 1 1
57.0388,36.7659 (celah 10°–70° di kanan-atas); busur dalam r=9.0 stroke 5.5
M62.4572,50.9218 A9.0,9.0 0 1 1 51.2188,45.4405 (celah 342°–70° di atas);
lingkaran pusat r=5.0 #EBECF0 (lubang kunci); tuas brankas horizontal =
stadion 24×6.2 rx=3.1 (M53.6,50.9 H71.4 A3.1,3.1 0 0 1 71.4,57.1 H53.6
A3.1,3.1 0 0 1 53.6,50.9 Z) FILL #8B94B4 di atas knockout — seperti gagang
brankas (di art PNG tuas dipulihkan dari disc_full agar shading disc
berkelanjutan; di XML/HTML flat #8B94B4). Rivet/titik-titik kecil ikon resmi
TIDAK ikut (terlalu rapat pada ukuran ini). appfilter:
com.google.android.apps.authenticator2 → gt_gauthenticator (aktivitas utama
terverifikasi: com.google.android.apps.authenticator2.main.MainActivity) +
com.google.android.apps.authenticator → gt_gauthenticator (AuthenticatorActivity,
ikon lawas); fallback per-paket tetap cocok untuk aktivitas lain. IconsCatalog =
7 entri terurut alfabet (… Galeri, Google Authenticator, WhatsApp); tile web
ke-7 disisipkan di index.html (gradien igGAShTL/igGAShBR, settings 1.224 (226));
label halaman IconPackActivity "7 ikon"; APK app 1.224 (VC226); IkonGT 1.25 (VC26).
image-search/ tetap untracked. Verifikasi visual di HP = pengguna.

Launcher v1.225 (VC227) + IkonGT v1.26 (VC27) — Ikon Google Authenticator
DIREDISAIN ULANG: ikon resmi Google Authenticator sudah BERUBAH sejak sinkronisasi
akun Google (Android v6.0 / iOS v4.0, 24 Apr 2023) dari "G brankas abu-abu"
menjadi asterisk enam lengan warna Google (kuning #F9AB00, hijau #34A853, biru
#1A73E8, merah #EA4335) dengan segitiga tengah navy #174EA6. Referensi lama
(uxwing google-authenticator-app-icon-3.png, "G brankas") dipakai pada v1.224
— KELIRU, pengguna mengoreksi di chat dengan screenshot ikon resmi baru.
Desain baru DIKONFIRMASI pengguna di chat sebelum rilis: Varian A — asterisk
sebagai siluet knockout #EBECF0 di atas disc periwinkle (paling konsisten
dengan gaya IkonGT). Geometri (viewBox 108, siluet = union 3 kapsul sumbu
0°/60°/120°, setengah tebal R=3.70, setengah panjang pusat-ke-pusat kap
L=18.83; tinggi tinta ±40, lebar ±45, terpusat di (54,54)); diverifikasi
pada raster resmi (600px: bbox siluet x117–482 y137–462, R=30, L=152.5,
W=60, segitiga navy apex (299.5,241) base y329). Tiga path kapsul pada XML
(gt_gauthenticator.xml) digambar eksplisit (tanpa transform) — 0°:
M35.17,50.30 … A3.70; 60°/120° hasil rotasi matematis (sweep tetap 1).
Art PNG: knockout = siluet 3 kapsul (disc shading dari Jam tetap
berkelanjutan di sisa area). HTML (igGASh*) & settings ikut asterisk;
settings 1.225 (227); APK app 1.225 (VC227); IkonGT 1.26 (VC27).
Verifikasi visual di HP = pengguna.

Launcher v1.226 (VC228) — Fix: menu tahan-lama "Hapus" pada aplikasi kini
benar-benar menghapus aplikasi. Akar masalah: manifest tidak mendeklarasikan
android.permission.REQUEST_DELETE_PACKAGES, sehingga ACTION_UNINSTALL_PACKAGE
dan ACTION_DELETE (a.k.a. requestUninstall() di MainActivity) gagal dengan
SecurityException — tertangkap dan hanya tercatat di log — lalu launcher
jatuh ke fallback: toast "Gunakan tombol Uninstall / Nonaktifkan di info
aplikasi" + membuka halaman info aplikasi. Pengguna mempertanyakan mengapa
aplikasi tidak terhapus. Fix: tambahkan REQUEST_DELETE_PACKAGES (izin normal,
diberikan otomatis saat install; seperti launcher pihak ketiga lainnya —
Nova dkk.). Fallback info-aplikasi tetap dipertahankan untuk aplikasi
bawaan/sistem yang memang tidak bisa dihapus (hanya dinonaktifkan) dan
untuk perangkat OEM yang memblokir intent hapus. IkonGT tidak berubah
(v1.26, VC27). Verifikasi di HP = pengguna.

Launcher v1.227 (VC229) — Fix: ikon aplikasi yang sudah di-uninstall tidak
lagi muncul di App Drawer. Akar masalah: launcher tidak memantau perubahan
daftar paket (tidak ada receiver ACTION_PACKAGE_REMOVED dan onStart() tidak
membangun ulang drawer); daftar "computeDrawerApps()" selalu di-query dari
PackageManager tetapi pager hanya dibangun ulang saat rebuildDrawer()
dipanggil eksplisit — jadi ikon aplikasi yang dihapus tetap tampil dan
ketukannya gagal dengan toast "Tidak dapat membuka …". Fix: tanda tangan
ringan daftar komponen peluncur ("pkg/act", queryIntentActivities tanpa
label/ikon) disimpan di buildPagerPages(); di onStart() launcher membandingkan
tanda tangan sekarang dengan yang tersimpan — bila berubah, pager dibangun
ulang otomatis (mempertahankan halaman aktif) dan data tersimpan milik paket
hilang ikut dibersihkan (hidden apps, label kustom, urutan ikon "drawer_order").
Menangani semua jalur: uninstall dari dialog dalam launcher, dari Pengaturan,
atau dari mana pun — launcher selalu disegarkan saat kembali ke depan. IkonGT
tidak berubah (v1.26, VC27). Verifikasi di HP = pengguna.

Launcher v1.228 (VC230) + IkonGT v1.27 (VC28) — Ikon BiliBili ditambahkan
sebagai ikon ke-8. Desain dikonfirmasi pengguna di chat sebelum rilis: TV
mascot BiliBili (ring badan sudut membulat + 2 antena miring + 2 mata
miring turun-ke-pusat + mulut omega + 2 kaki) sebagai knockout #EBECF0 di
atas disc periwinkle — gaya IkonGT. Geometri (viewBox 108, diukur dari
referensi raster resmi 768px, dinormalisasi ke tinggi tinta ±40 unit,
terpusat (54,54)): badan ring luar 47.6×31.8 r6.4 stroke 4.6 (dalam r3.2,
fillType evenOdd), antena kapsul 3.0 miring 38° dari vertikal (tip ±13.3
dari pusat, y 34.6), mata kapsul 8.4×2.8 miring ±13° (cy 52.0, cx ±9.6),
mulut omega stroke 2.0 (M49.4,60.2 … Q54,58.3 … 58.6,60.2), 2 kaki
5.2×3.5 r1.6 di y70.2 (dx ±11.8). appfilter: com.bilibili.app.in
(internasional, Play Store) + tv.danmaku.bili + tv.danmaku.bilibilihd
(versi Tiongkok) → gt_bilibili (fallback per-paket; nama aktivitas utama
tidak diverifikasi). IconsCatalog = 8 entri alfabet (… APK Extractor,
BiliBili, Galeri …); tile web ke-8 (igBiliShTL/igBiliShBR, settings
1.228 (230)); label IconPackActivity "8 ikon". image-search/ tetap
untracked. Verifikasi visual di HP = pengguna.

Launcher v1.229 (VC231) + IkonGT v1.28 (VC29) — Ikon Brave (Brave Browser)
ditambahkan sebagai ikon ke-9. Desain dikonfirmasi pengguna di chat
(varian A dari 2 kandidat): singa Brave lengkap dengan pola wajah (mata /
hidung / pipi / dagu sebagai ruang negatif) sebagai knockout #EBECF0 di atas
disc periwinkle — gaya IkonGT. Geometri glif di-trace dari raster resmi
(640px, referensi image-search/, tidak di-commit): path singa skala
dari tinta 560px -> 42 unit, tinta ±21 unit di viewBox 108, terpusat
(54,54); fillType evenOdd (lubang wajah + mulut). appfilter:
com.brave.browser / org.chromium.chrome.browser.ChromeTabbedActivity
(aktivitas utama dari manifest brave-core). IconsCatalog 9 entri alfabet
(… BiliBili, Brave, Galeri …); tile web ke-9 (igBraveShTL/igBraveShBR,
settings 1.229 (231)); label IconPackActivity "9 ikon". image-search/
tetap untracked. Verifikasi visual di HP = pengguna.

Launcher v1.230 (VC232) + IkonGT v1.29 (VC30) — Ikon BYOND by BSI
ditambahkan sebagai ikon ke-10; sekaligus ikon Brave diperbesar
(k=1.18, tinta 41.5x49.5 unit; sebelumnya 35.2x41.9 — permintaan pengguna).
Desain BYOND dikonfirmasi pengguna di chat: "B" BYOND (Bank Syariah
Indonesia) — batang kiri membulat + 2 lobus elips yang saling tumpang
tina + notch cekung di sisi kanan — knockout #EBECF0 di atas disc
periwinkle, gaya IkonGT. Geometri: y 31..77 (tinggi tinta 46), batang
kiri x 32..48 (sudut kiri r=5), lobus atas elips c=(48,44) rx=27 ry=12.2,
perpotongan dua lobus di y=54.06 x=60.32 (notch); lobus bawah elips
c=(48,64.8) rx=26 ry=12.2. Referensi: splash screen resmi BYOND by BSI
(image-search/, tidak di-commit); package co.id.bankbsi.superapp
(Google Play/IndieTower); aktivitas utama tidak diverifikasi, appfilter
memakai fallback per-paket. IconsCatalog 10 entri alfabet (… BiliBili,
Brave, BYOND, Galeri …); tile web ke-10 (igByondShTL/igByondShBR, settings
1.230 (232)); label IconPackActivity "10 ikon". image-search/ tetap
untracked. Verifikasi visual di HP = pengguna.

Launcher v1.231 (VC233) + IkonGT v1.30 (VC31) — Sembilan ikon aplikasi
Google ditambahkan (satu rilis untuk semua, sesuai permintaan pengguna):
Chrome, Gmail, Google (Search), Google Maps, YouTube, Google Drive,
Google Photos, Google Calendar, Google Play Store. Semua dikonfirmasi
pengguna di chat (contact sheet). Desain mono knockout #EBECF0 di atas
disc periwinkle, gaya IkonGT. Glif (viewBox 108): Chrome = cincin + titik
(evenOdd); Gmail = amplop + flap M (stroke 4.6); Google = huruf G (busur
16 r + bar, stroke 8.6); Maps = pin + lubang (evenOdd); YouTube =
rounded rect + segitiga play periwinkle; Drive = segitiga membulat ring
(evenOdd, r8.5/4.5); Photos = kincir 4 setengah-lingkaran (rotasi resmi,
bullseye di pusat); Calendar = lembar kalender (stroke + 2 pengait,
garis header); Play Store = segitiga play membulat (solid). appfilter:
com.android.chrome, com.google.android.gm,
com.google.android.googlequicksearchbox, com.google.android.apps.maps,
com.google.android.youtube, com.google.android.apps.docs,
com.google.android.apps.photos, com.google.android.calendar,
com.android.vending (fallback per-paket). IconsCatalog 19 entri alfabet
(… BYOND, Chrome, Galeri, Gmail, Google, Google Authenticator, …,
WhatsApp, YouTube); tile web ke-19 (settings 1.231 (233)); label
IconPackActivity "19 ikon". image-search/ tetap untracked. Verifikasi
visual di HP = pengguna.

Launcher v1.232 (VC234) + IkonGT v1.31 (VC32) — SoftTileView: garis
pemisah tipis di sekeliling tile (stroke 1.1dp, #858C9D @60% alpha, digambar
di atas fill #EBECF0, sebelum glyph). Latar App Drawer / halaman IkonGT =
#EBECF0, identik dengan tile → tile tidak terbaca (hanya bayangan lembut
diagonal yang memisahkan). Sesuai permintaan pengguna: tambahkan garis
pemisah tipis. Berlaku untuk semua SoftTileView (app + iconpack, termasuk
varian round tombol cari). Verifikasi visual di HP = pengguna.

Launcher v1.233 (VC235) + IkonGT v1.32 (VC33) — Revert: garis pemisah
tipis SoftTileView (v1.232) DIHAPUS atas permintaan pengguna ("Kembalikan
seperti sebelumnya"). Tile kembali seperti semula: #EBECF0 tanpa garis;
hanya bayangan lembut diagonal (highlight putih kiri-atas + shadow gelap
kanan-bawah) yang membedakan tile dari latar. Verifikasi visual di HP =
pengguna.

Launcher v1.234 (VC236) + IkonGT v1.33 (VC34) — Revisi glif ikon Google
(permintaan pengguna): Chrome = simbol Chrome RESMI (referensi gambar
pengguna): lingkaran putih R21.5 + cincin periwinkle (evenOdd r7..10.5)
+ 3 juru bicara periwinkle konstan sudut (layar 90°/210°/330°, lebar
2.66 unit, r 10..22.5), diukur dari referensi. 8 glif lainnya
TETAP seperti v1.231 (permintaan pengguna: "tidak perlu dibuat lebih
tebal" — arah ketebalan sebelumnya dibatalkan). XML drawable + art PNG
+ tile web diperbarui; kisi, urutan, dan appfilter tidak berubah.
Verifikasi visual di HP = pengguna.

Launcher v1.235 (VC237) + IkonGT v1.34 (VC35) — Restyle glif 5 ikon
Google (Gmail, Google, Drive, Photos, Calendar) agar GAYA-nya sama
dengan glif Chrome resmi v1.234 (permintaan pengguna: "Sesuaikan lagi
untuk glif ikon dari aplikasi google yg lain agar gaya nya sama seperti
glif chrome yg terakhir"). Bentuk PUTIH SOLID/ FILLED di atas disc
periwinkle dengan detail periwinkle-knockout — bukan lagi outline.
Spec (viewport 108): Gmail = amplop putih filled + flap stroke
periwinkle (7.2, round); Google = busur annulus putih (R17/Ri9.6, gap
±24° kanan) + batang horizontal putih (y 49.9..58.1, x 53..71);
Drive = segitiga rounded putih FILLED + segitiga dalam periwinkle (0.52);
Photos = 4 petal putih + titik pusat periwinkle r3.3; Calendar = lembar
putih FILLED + garis header periwinkle (4.6) + 6 titik periwinkle
(x∈{45,54,63}, y∈{60,68.5}, r1.8). Chrome/Maps/YouTube/Play Store tidak
berubah. XML drawable + art PNG (tile #EBECF0) + tile web (settings
1.235 (237)) diperbarui; kisi, urutan, dan appfilter tidak berubah.
Verifikasi visual di HP = pengguna.

Launcher v1.236 (VC238) + IkonGT v1.35 (VC36) — Glif 6 ikon Google
diganti dengan TRACING SILUET RESMI dari referensi gambar pengguna
(google-calendar.png, google-photos.png, youtube(1).png,
google-maps.png, gmail.png, google-drive.png): alpha channel di-threshold,
contour diekstrak (RETR_TREE, evenOdd per island), diskalakan uniform ke
maks 56 unit, dipusatkan di (54,54) — diwarnai putih seperti gaya Chrome
resmi; detail knockout ('31' + notch samping & 2 lubang binder = Calendar,
ring segitiga = YouTube, ring + 2 stripe diagonal + lingkaran = Maps,
gap diagonal = Gmail & Drive, gap pinwheel = Photos) menjadi lubang
evenOdd sehingga disc periwinkle tampil menembus. Menimpa glif restyle
v1.235 (yang bukan siluet resmi). Chrome/Google/Play Store tidak
berubah. XML drawable + art PNG (tile #EBECF0) + tile web (settings
1.236 (238)) disinkronkan; kisi, urutan, dan appfilter tidak berubah.
Verifikasi visual di HP = pengguna.

Launcher v1.237 (VC239) + IkonGT v1.36 (VC37) — Glif 5 ikon Google
diganti dengan TRACING SILUET RESMI dari referensi gambar pengguna
berikutnya (calendar.png, photos.png, gmail(1).png, playstore.png,
google.png): Calendar '31' TANPA notch samping + binder 2 lubang; Photos
pinwheel panah 4 arah dengan lubang segitiga + titik tengah; Gmail
envelope-squircle dengan gap M (knockout); Play Store segitiga
segmentasi resmi; Google G resmi (annulus terpotong + bar, knockout
diagonal). Teknik sama seperti v1.236 (threshold alpha, RETR_TREE,
evenOdd, uniform scale ke maks 56 unit, pusat 54,54, warna putih).
Menimpa glif Gmail/Calendar/Photos v1.236 dan glif Google restyle
v1.235 + Play Store rounded-triangle lama; Maps/YouTube/Drive tetap
tracing v1.236; Chrome tetap v1.234. XML drawable + art PNG (tile
#EBECF0) + tile web (settings 1.237 (239)) disinkronkan; kisi, urutan,
dan appfilter tidak berubah. Verifikasi visual di HP = pengguna.

Launcher v1.238 (VC240) + IkonGT v1.36 (VC37, TIDAK berubah) — Hold
ikon aplikasi (atau tombol "Ganti icon" di dialog Edit) sekarang
MENGARAHKAN ke halaman IkonGT untuk memilih ikonnya (permintaan
pengguna: "Ketika ingin mengganti ikon saat hold icon, arahkan ke
halaman ikongt untuk memilihnya"). Halaman IkonGT masuk mode pilih
(pendingIconChangePkg): petunjuk "Pilih ikon untuk <nama app>" muncul di
atas kisi (ketuk petunjuk = batal), kisi ikon dapat ditap (ripple), tap
ikon = terapkan ikon IkonGT ke aplikasi lewat applyIkongtIcon (render art
PNG 432px) + rebuildDrawer + kembali ke App Drawer. Tombol back / swipe
menutup mode pilih tanpa menerapkan; closeIconsApp selalu membersihkan
state mode pilih. Dialog picker lama (startEditIcon) DIHAPUS.
Verifikasi visual di HP = pengguna.

Launcher v1.239 (VC241) + IkonGT v1.37 (VC38) — Tambah ikon KAMERA ke
IkonGT (permintaan pengguna: "Sekarang untuk icon kamera"). Glif baru
dirancang dari nol gaya IkonGT/Chrome resmi (putih solid + knockout
evenOdd, disc periwinkle tampil): body + hump (outline tunggal), lensa =
cincin evenOdd r11.3/r5.0 di (54,54.5) (ring periwinkle + titik putih),
flash dot r2.0 di (76.3,46.8). Bukan tracing dari referensi (tidak ada
referensi dilampirkan; disetujui pengguna dari pratinjau). Wiring:
IconsCatalog ('Kamera'), appfilter (11 paket kamera lintas ROM/OEM,
fallback per-paket), IconPackActivity "20 ikon", tile web + settings
1.239 (241). XML drawable + art PNG masuk lewat pipeline gen.py/art.py.
Kisi/urutan label: Kamera di antara Google Play Store dan WhatsApp.
Verifikasi visual di HP = pengguna.

Launcher v1.240 (VC242) + IkonGT v1.38 (VC39) — Tambah ikon ChatGPT ke
IkonGT (permintaan pengguna: "Icon chatgpt"). Glif = TRACING knot ChatGPT
resmi (referensi web dblogo/pngimg, siluet hitam di atas squircle hitam;
pixel terang diekstrak, threshold 128, RETR_TREE, evenOdd, uniform scale
mks 56 unit, pusat 54,54) — diwarnai putih di atas disc periwinkle;
seluruh lubang knot tampil sebagai disc. Disetujui pengguna dari
pratinjau. Wiring: IconsCatalog ('ChatGPT'), appfilter (com.openai.chatgpt,
fallback per-paket), IconPackActivity "21 ikon", tile web di antara Brave
dan Chrome + settings 1.240 (242). XML drawable + art PNG masuk lewat
pipeline gen.py/art.py. Verifikasi visual di HP = pengguna.

Launcher v1.241 (VC243) + IkonGT v1.39 (VC40) — Tambah ikon ChatterUI ke
IkonGT (permintaan pengguna: "Ikon chatterui"). Glif = TRACING logo resmi
ChatterUI (icon.png dari repo Vali-98/ChatterUI; ring 'C' + 3 titik;
alpha threshold 128, RETR_TREE, evenOdd per island, uniform scale maks 56
unit, pusat 54,54) — putih di atas disc periwinkle. ATURAN BARU
permintaan pengguna: pembuatan ikon LANGsung dirilis TANPA konfirmasi
akhir ("Untuk selanjutnya, pembuatan ikon langsung rilis tanpa
konfirmasi"). Wiring: IconsCatalog ('ChatterUI'), appfilter
(com.Vali98.ChatterUI, fallback per-paket), IconPackActivity
"22 ikon", tile web antara ChatGPT dan Chrome + settings 1.241 (243).
Verifikasi visual di HP = pengguna.

Launcher v1.242 (VC244) + IkonGT v1.40 (VC41) — Tambah 5 ikon ke IkonGT
(permintaan pengguna: "Ikon clock, compass, contact, google doc, ebay";
langsung dirilis tanpa konfirmasi akhir sesuai aturan baru):
- Clock: Material Symbols `schedule` (filled, circle + hands) —
  subpath Material direkalibrasi & skala 24→108 (maks 56 unit, pusat
  54,54), everyOdd; mirip siluet Google Clock.
- Compass: Material Symbols `explore` (filled, disc + jarum) — evenOdd.
- Contact: Material Symbols `person` (filled bust).
- Google Docs: Material Symbols `description` (filled: halaman +
  sudut lipat + 2 garis) — evenOdd.
- eBay: TRACING wordmark resmi "ebay" (logo hitam transparan dari web;
  background putih opaque — mask = piksel gelap; RETR_TREE, evenOdd;
  TARGET 68 unit lebar).
Sources: @material-design-icons/svg (Apache-2.0) — file Material
diambil dari npm registry. Wiring: IconsCatalog ('Clock', 'Compass',
'Contact', 'Google Docs', 'eBay'), appfilter (Clock/Compass/Contact =
paket lintas ROM/OEM, Google Docs = docs.editors.docs, eBay =
com.ebay.mobile; fallback per-paket), IconPackActivity "27 ikon",
tile web pada posisi alfabet + settings 1.242 (244). XML drawable +
art PNG lewat pipeline gen.py/art.py. Verifikasi visual di HP =
pengguna.

Launcher v1.243 (VC245) + IkonGT v1.41 (VC42) — Tambah 4 ikon ke IkonGT
(permintaan pengguna: "Ikon excel, f-droid, facebook, fm radio"; langsung
dirilrs tanpa konfirmasi akhir) + permintaan UI: tombol "Terapkan ke
LauncherGT" di halaman IkonGT kini rata kiri, lebar membungkus teks
(WRAP_CONTENT, gravity START, padding horizontal 24dp), bukan lebar penuh:
- Excel: TRACING logo flat Microsoft Excel (buku hijau + X putih) dari web;
  mask = piksel hijau (G>R+30, G>B+10, G<200); evenOdd; TARGET 60.
- F-Droid: TRACING logo robot F-Droid (siluet putih di atas transparan dari
  dashboardicons, "white variant for dark backgrounds"); evenOdd; TARGET 62.
- Facebook: TRACING huruf "f" putih (transparan; corner di luar rounded-rect
  memang transparan); evenOdd; tinggi TARGET 62.
- FM Radio: Material Symbols `radio` (filled, radio tabung lama) —
  direkalibrasi 24→108 (s=56/24, pusat 54,54); evenOdd.
Sources: @material-design-icons/svg (Apache-2.0); logo brand dari web
(tracing). Wiring: IconsCatalog ('Excel', 'Facebook', 'F-Droid', 'FM Radio'),
appfilter (Excel = apphost.LaunchActivity Microsoft (+ legacy /.Excel);
F-Droid = org.fdroid.IconActivity (+ views.main.MainActivity);
Facebook = com.facebook.katana.LoginActivity (dikonfirmasi dari appfilter
icon pack lain); FM Radio = 15 paket lintas ROM/OEM — TIDAK ada paket
universal), IconPackActivity "31 ikon", tile web alfabet, settings
1.243 (245). Verifikasi visual di HP = pengguna.

Launcher v1.244 (VC246) + IkonGT v1.42 (VC43) — Tombol Apply di halaman IkonGT
(feedback pengguna: tombol Terapkan belum tampil di halaman IkonGT; aplikasi
paket ikon IkonGT diubah labelnya menjadi "Apply"):
- Halaman IkonGT (modul bawaan launcher, id iconsScreen) kini punya tombol
  "Apply" ORANYE di sisi KIRI bar bawah (sebelum search bar, sejajar voice di
  kanan): TextView 47.25dp, pill #F97316 (corner 23.625dp, bg_apply_pill.xml),
  teks putih bold 15sp, elevation 5dp. Ketuk = setIconPackPkg(packageName)
  (IkonGT bawaan) + updateIconPackDisplay() + rebuildDrawer() + toast
  "Paket ikon diterapkan: IkonGT" — ikon aplikasi di app drawer langsung
  memakai IkonGT.
- Aplikasi paket ikon IkonGT (IconPackActivity): label tombol oranye
  "Terapkan ke LauncherGT" → "Apply" (aksi tetap sama: intent
  APPLY_ICON_PACK ke launcher).
- Web mock index.html: tombol .ig-apply (pill oranye) di kiri .ig-bottom +
  flashToast('Paket ikon diterapkan: IkonGT'); settings 1.244 (246).
- Catatan: tombol lebar instan ini BEDA dengan aksi "pilih ikon per aplikasi"
  (tahan lama ikon aplikasi → IkonGT mode pilih); Apply = pasang IkonGT
  sebagai paket ikon aktif drawer.

Launcher v1.245 (VC247) + IkonGT v1.43 (VC44) — Apply hanya memetakan ikon yang cocok
(feedback pengguna: tombol Apply hanya boleh menerapkan ikon yang sesuai aplikasinya;
aplikasi tanpa ikon di IkonGT memakai ikon bawaan aplikasi):
- Sebelumnya paket ikon bawaan "IkonGT (bawaan)" di drawer memakai jalur
  jamStyleIcon() (lingkaran periwinkle + glif monochrome adaptive icon /
  inisial label) untuk SEMUA aplikasi — tidak memakai artwork IconsCatalog.
- Sekarang jalur itu dihapus: paket ikon bawaan memakai jalur appfilter yang
  sama seperti paket lain (IconPack.iconFor: component → fallback per-paket);
  aplikasi yang TIDAK ada di appfilter → null → ri.loadIcon(pm) (ikon bawaan
  aplikasi). Tombol Apply (dan dialog "Paket ikon" → "IkonGT (bawaan)")
  berperilaku sama.
- Fallback per-paket tetap menjadi kunci (appfilter memakai komponen relatif
  seperti /.DeskClock; dicocokkan per package bila activity berbeda gaya);
  entri dengan activity penuh (docs.editors.docs, apphost.LaunchActivity, dll.)
  dicocokkan persis.
- jamStyleIcon()/jamStyleIconCache dihapus (tidak dipakai lagi).

Launcher v1.246 (VC248) + IkonGT v1.44 (VC45) — 5 ikon baru, rename label, keyboard tidak muncul di homescreen
- 5 ikon baru di IkonGT (kelompok): Folax (knot biru resmi Folax, alpha langsung),
  GBoard (badge "G"), Gemini (sparkle), GitHub (Invertocat + knockout evenodd),
  Grab (wordmark "Grab" outline). Semua glif di-trace dari logo resmi (sumber di
  image-search/, tidak di-commit) ke path SVG evenodd; render artwork = pipeline
  26 glif yang sama (disc #8B94B4 + knockout #EBECF0). appfilter (format appfilter
  dibagi :icons dan dipakai :app & :iconpack): Folax
  com.transsion.folax → gt_folax; GBoard com.google.android.inputmethod.latin
  → gt_gboard (Gboard tidak mengekspor launcher activity di banyak build — entri
  best-effort, fallback per-paket tetap cocok); Gemini
  com.google.android.apps.bard → gt_gemini; GitHub com.github.android (dua
  activity utama) → gt_github; Grab com.grabtaxi.passenger (Home + DefaultLauncherAlias)
  → gt_grab. Fallback per-paket di IconPack.iconFor memungkinkan cocok per package.
- IkonGT 36 ikon (sebelumnya 31). IconsCatalog + halaman pratinjau IkonGT di
  APK (IconPackActivity) + index.html semuanya ikut; urutan alfabetis dipertahankan.
- Rename label bawaan (label tampil saja; package/class/file tetap):
  JamGT → GTclock, IkonGT → GTcon, IslandGT → GTland, KeyboardGT → GTboard,
  EdgeGT → GTedge (semua string user-facing di Kotlin/XML/index.html + komentar).
  Identitas teknis (launcherGT, package com.gt30pro.launcher, nama kelas, id view)
  TIDAK berubah.
- Keyboard tidak muncul di halaman homescreen lagi: hideSearchKeyboard() kini
  SEKALIGUS melepas fokus kolom cari (clearFocus) + menyembunyikan IME; dipanggil
  dari closeSuperApp(), goHomeFromAnywhere(), dan onWindowFocusChanged() (bila
  Super App tidak terbuka). Field cari halaman GTcon (iconsSearch) ditangani
  serupa lewat hideIconsKeyboard()/hideImeFor() (closeIconsApp(), goHomeFromAnywhere(),
  onWindowFocusChanged()). Sebelumnya keyboard bisa tetap tampil di atas
  homescreen setelah Super App/App Drawer/GTcon ditutup.

Launcher v1.247 (VC249) + IkonGT v1.45 (VC46) — BUG: Apply tidak menerapkan apa pun (diperbaiki)
- Gejala (laporan pengguna: "kenapa belum bisa menerapkan ikon sesuai aplikasi?"):
  ketuk Apply → toast "Paket ikon diterapkan" muncul, tapi ikon drawer tidak
  berubah sama sekali.
- Akar masalah: IconPack.loadMaps() membaca meta-data lewat
  createPackageContext(...).applicationInfo.metaData. ApplicationInfo dari
  createPackageContext dimuat via PackageManager.getApplicationInfoAsUserCached
  TANPA PackageManager.GET_META_DATA (hanya GET_SHARED_LIBRARY_FILES |
  MATCH_DEBUG_TRIAGED_MISSING — diverifikasi di sumber AOSP
  ActivityThread.getPackageInfo) ⇒ metaData selalu null ⇒ getInt(META) NPE ⇒
  catch(Throwable) mengosongkan cache ⇒ iconFor() mengembalikan null untuk
  SEMUA aplikasi ⇒ drawer selalu jatuh ke ikon bawaan aplikasi. Bug ada sejak
  IconPack.kt dibuat — jalur "fallback per-paket" tidak pernah benar-benar
  bekerja di runtime; v1.245 (apply hanya yang cocok) secara kebetulan terlihat
  benar di kode tapi tidak pernah bisa menerapkan ikon apa pun.
- Perbaikan: meta-data diambil lewat context.packageManager.getApplicationInfo(
  pkg, GET_META_DATA).metaData (sama seperti packInfo() yang sudah benar);
  createPackageContext tetap dipakai HANYA untuk resources milik paket ikon.
- Setelah perbaikan: aplikasi yang ada di appfilter (:icons) memakai artwork
  GTcon; aplikasi tanpa pemetaan tetap ikon bawaan aplikasi (perilaku yang
  diminta pengguna sejak v1.245). Decode: komponen exact → fallback per-paket.

Launcher v1.248 (VC250) + IkonGT v1.46 (VC47) — Desain ulang ikon Folax mengikuti referensi resmi
- Permintaan pengguna: "Ini untuk referensi ikon folax" (screenshot logo Folax:
  tile putih membulat, knot transparan/kaca — segitiga membulat gradien
  cyan→ungu di depan + dua lingkaran lobe kiri/kanan + lingkaran bawah di
  belakang). Referensi dipakai sebagai acuan BENTUK; gaya IkonGT dipertahankan
  (glif putih solid #EBECF0 di disc periwinkle #8B94B4, knockout periwinkle).
- Glif lama (traced blob "popcorn" dari versi v1.246) digantikan konstruksi
  vektor baru yang meniru susunan logo resmi: lingkaran-lingkaran & segitiga
  membulat sebagai TUBE (outline) putih, bukan isian solid:
  * lingkaran bawah: pusat (55.5, 71) r 15.5, tube 5.2 (dip di bawah alas segitiga);
  * lingkaran lobe kiri/kanan: pusat (39, 42) & (69, 42), r 16.0, tube 5.2;
  * segitiga membulat di depan: titik (54.3, 19.5) / (27.5, 70) / (81.1, 70),
    sudut membulat r 9 (luar) / r 3.8 (dalam); dalam = inset paralel sejati
    (jarak tegak lurus = tube 5.2): titik (54.1, 30.6) / (36.0, 64.8) / (72.4, 64.8).
  Urutan gambar belakang→depan: lingkaran bawah → lobe samping → segitiga
  (segitiga di depan; lobe menutupi lingkaran bawah). Knockout dalam tiap
  bentuk = #8B94B4 (paket ikon full-bleed & ubin katalog) / transparan
  (artwork `gt_folax_art.png`, knockout tembus pandang seperti glif lain).
- `gt_folax_art.png` diregenerasi: disc + inner shadow (shading diagonal yang
  diekstrak per-pixel dari `ic_sa_jam.png`) DIBANGUN ULANG dari gabungan (union
  alpha) seluruh `*_art.png` yang ada (shading identik di semua ikon), lalu
  glif knot dilukis putih di atasnya dan bagian dalam tiap tube dilubangi
  (alpha=0) mengikuti urutan lapisan — hasil: knot tube putih dengan disc
  + shading terlihat menembus lubang, persis bahasa "knockout transparan".
- `gt_folax.xml` (full-bleed paket ikon): glif = jalur tube putih + jalur
  dalam #8B94B4 (knockout) di atas disc (tile cembung GTcon tidak berubah).
- Pratinjau web index.html: ubin katalog Folax diperbarui dengan jalur yang
  sama (knockout #8B94B4 datar; gradien inner shadow ubin tetap di bawah).
- appfilter TIDAK berubah (com.transsion.folax → gt_folax). IkonGT tetap
  36 ikon. Efek: ikon Folax di Apply & halaman GTcon kini menyerupai logo
  resmi Folax (knot segitiga + 3 lobe) dalam gaya flat IkonGT.

Launcher v1.249 (VC251) + IkonGT v1.47 (VC48) — 8 ikon baru (kelompok) + perbaikan bug ubin pratinjau
- Permintaan pengguna: "ikon instagram, instapaper, kde connect, keymapper, link to windows,
  localsend, macrodroid, microsoft admin panel" — menambah 8 ikon ke IkonGT (satu rilis kelompok).
- Mapping paket → drawable (appfilter, komponen per Arcticons appfilter + fallback per-paket):
  instagram com.instagram.android (activity MainTabActivity) → gt_instagram;
  instapaper com.instapaper.android (MainActivity + HomeActivity) → gt_instapaper;
  kdeconnect org.kde.kdeconnect_tp (UserInterface.MainActivity + 2 varian UI) → gt_kdeconnect;
  keymapper io.github.sds100.keymapper (MainActivity + SplashActivity + DeviceAssistantActivity) → gt_keymapper;
  linktowindows com.microsoft.appmanager (StartUpActivity + StartUpCoreActivity) → gt_linktowindows;
  localsend org.localsend.localsend_app (MainActivity) → gt_localsend;
  macrodroid com.arlosoft.macrodroid (LauncherActivity + 2 varian MacroDroidActivity) → gt_macrodroid;
  msadmin com.ms.office365admin (SplashScreen + MainActivity) → gt_msadmin.
  Fallback per-paket di IconPack.iconFor tetap menjadi kunci bila activity berbeda gaya.
- Artwork: glif satu-warna #EBECF0 digambar dari geometri sendiri (bukan traced dari logo resmi —
  berbeda dengan ikon kelompok v1.246/v1.248), diacu dari bentuk referensi resmi (image-search/,
  tidak di-commit): Instagram = squircle + ring + lensa + titik; Instapaper = "I" serif
  (DejaVu Serif Bold); KDE Connect = ponsel + "K" sans di layar + speaker-bar; Key Mapper =
  papan ketik (10 titik + spacebar) + gamepad dengan plus; Link to Windows = ponsel di depan
  laptop + alas + speaker-bar; LocalSend = cakram + 8 busur (kontruksi mirip logo resmi);
  MacroDroid = kubah android + antena + mata + bodi bertuliskan "M"; Microsoft 365 Admin =
  roda gigi 8 gigi + panel bertuliskan "A". Knockout = transparan (gt_*_art.png, pipeline
  sama seperti glif lain) / #8B94B4 (gt_*.xml full-bleed). Glif dicentang tetap di dalam
  lingkaran r45 disc (radius terburuk ≈ 44,4 pada kasus Key Mapper di sudut rrect — masih di
  dalam disc; ubin cembung full-bleed tetap tidak terpotong).
- IkonGT 44 ikon (sebelumnya 36). IconsCatalog + IconPackActivity (teks "44 ikon" + daftar) +
  index.html (ubin katalog + settings 1.249 (251)) semuanya ikut; urutan alfabetis dipertahankan
  (Instagram, Instapaper, Kamera, KDE Connect, Key Mapper, Link to Windows, LocalSend,
  MacroDroid, Microsoft 365 Admin).
- Ubin pratinjau web memakai <mask> per ubin (putih/hitam sesuai urutan lapisan glif) di atas
  disc+shading — knockout tembus ke gradien disc persis seperti full-bleed, tanpa fill-rule
  evenodd (bentuk white/erase yang bertumpuk tidak bisa dievenodd-kan).
- Perbaikan bug lama di index.html: tag pembuka ubin YouTube diawali "</" (sisa edit tangan),
  membuat ubin YouTube tidak ter-render — dihapus; hitungan class="app-icon" kini 47 (44 ubin
  katalog + 3 tombol utilitas lama di halaman Super App).

Launcher v1.250 (VC252) + IkonGT v1.48 (VC49) — aplikasi tersembunyi tidak lagi tampil/bisa dibuka lewat search bar; GTboard: saran 2 kolom × 3 baris kata lengkap
- Permintaan pengguna: "Aplikasi yang disembunyikan tetap bisa tampil di search bar dan bisa dibuka."
  Akar masalah: chip saran di baris atas search bar dibangun dari searchSuggestions yang dibuat SAAT
  halaman dibangun; saat aplikasi disembunyikan (popup tahan lama → Sembunyikan) `rebuildDrawer()`
  memang membangun ulang daftar, TAPI baris chip yang sedang tampil di atas search bar tidak pernah
  dibangun ulang — chip aplikasi tersembunyi yang tersisa tetap terlihat & tetap membuka aplikasi.
  Perbaikan (defense in depth, semua jalur):
  * updateSearchSuggestionRow & tombol Search (IME_ACTION_SEARCH): entri dengan key yang ada di
    set aplikasi tersembunyi tidak pernah ikut;
  * rebuildDrawer(): setelah pager & searchSuggestions dibangun ulang, baris saran dibangun ulang
    dengan query aktif (atau disembunyikan bila query kosong) — chip basi langsung hilang;
  * launchDrawerApp(): guard — paket tersembunyi tidak bisa dibuka dari jalur mana pun
    (chip saran, voice "buka X", dsb); muncul toast "Aplikasi tersembunyi — tampilkan kembali
    lewat Pengaturan Launcher";
  * matchAppForVoice sudah aman (computeDrawerApps mengecualikan aplikasi tersembunyi) — suara
    tidak bisa membuka aplikasi tersembunyi; grid drawer & saran tetap tidak menampilkannya.
- Permintaan pengguna: "Saran dan prediksi pada GTBoard, buat berisi dua kolom dan tiga baris,
  ditampilkan dengan lengkap untuk kata-katanya."
  * ime_t9.xml: kbdSugGrid columnCount 3→2, rowCount 3 tetap; kbdSug7/8/9 DIHAPUS (sisa 6 sel:
    kbdSug1..6); setiap sel: textSize 10→13sp, maxLines 1 + autoSizeTextType uniform
    (8–13sp, step 0.5sp) → kata selalu tampil lengkap (diperkecil otomatis bila terlalu panjang),
    ellipsize dihapus.
  * T9InputMethodService.kt: CANDIDATE_COUNT 9→6; suggestViews 9→6; komentar grid 3×3→2×3.
  * Pratinjau index.html: .gta-sugs repeat(2,1fr) × repeat(3,1fr); 6 tombol .gta-sug; CSS kata
    tidak lagi di-clamp (overflow: visible, word-break: break-word); JS kandidat 9→6.
  * Voice (voice caption/mic/wave) tidak berubah.

Launcher v1.251 (VC253) + IkonGT v1.49 (VC50) — perbaikan lanjutan: aplikasi tersembunyi tidak boleh "muncul lagi" karena query paket gagal
- Laporan pengguna (v1.250): "aplikasi yang disembunyikan tetap bisa ditampilkan di search".
  Audit jalur saran (chip di atas search bar, tombol Search, voice, App Drawer) sudah benar;
  ditemukan lubang lain yang bisa menghilangkan SEMUA penyembunyian sekaligus:
  * pruneRemovedLauncherPackages() memanggil installedLauncherComponents() yang pada kegagalan
    (exception ATAU hasil kosong) mengembalikan emptySet() → hidden set dipangkas menjadi ∅ →
    SEMUA aplikasi tersembunyi diam-diam ter-aktivasi lagi (muncul di drawer DAN di search).
    Pemicu: query daftar peluncur mendatang gagal/kosong (OEM tertentu, profil kerja, paket
    rusak, dsb) tepat saat ada perubahan daftar aplikasi terpasang (Play Store auto-update).
  * Perbaikan: installedLauncherComponents() kini mengembalikan Set? — null bila gagal/kosong;
    onStart() melewati cek sinyal & pruneRemovedLauncherPackages() tidak menyentuh data
    tersembunyi sama sekali saat daftar tidak bisa dipercaya (fail-safe: tetap tersembunyi).
  * setHiddenApps() kini commit() (sinkron, bukan apply) supaya penyembunyian tidak hilang bila
    proses dimatikan langsung setelah pengguna menyembunyikan aplikasi.
- Filter chip saran (updateSearchSuggestionRow) & tombol Search di keyboard sudah mengecualikan
  aplikasi tersembunyi; baris saran dibangun ulang setiap rebuildDrawer() (mis. saat hide).

Launcher v1.252 (VC254) + IkonGT v1.50 (VC51) — font saran & prediksi GTboard selalu sama
- Permintaan pengguna: "Buat ukuran font untuk saran dan prediksi di layar keyboard selalu sama."
  Penyebab: ime_t9.xml memakai autoSizeTextType="uniform" PER-SEL — setiap sel menyusut
  sendiri sesuai panjang kata → ukuran font antar slot (dan antar baris) berbeda-beda.
- Perbaikan: autoSize dihapus; ukuran tetap (baseline 12.5sp) + skala SERAGAM dihitung setiap
  refresh (applyUniformSuggestionTextSize): Paint nunito_medium mengukur ke-6 kandidat,
  ukuran diturunkan bertahap 0.5sp (min 8sp) sampai kata terpanjang muat di lebar sel —
  semua slot memakai ukuran yang SAMA PERSIS, dan kata tetap tampil lengkap.
- ime_t9.xml: sel saran kembali textSize tetap (12.5sp) tanpa autoSize.

Launcher v1.253 (VC255) + IkonGT v1.50 (VC51) — aplikasi tersembunyi tampil lagi di kolom cari
- Permintaan pengguna: "Kenapa aplikasi yang disembunyikan masih belum bisa tampil di search bar?"
  Akar masalah: v1.250 (dan v1.251) SENGAJA memblokir aplikasi tersembunyi di semua jalur cari
  (filter chip saran + IME_ACTION_SEARCH + guard launchDrawerApp) — arah yang keliru:
  menyembunyikan seharusnya HANYA berlaku untuk grid App Drawer.
- Perbaikan (mengembalikan ke perilaku yang diminta):
  * computeDrawerApps(includeHidden=false) — grid drawer & voice (matchAppForVoice) TETAP
    menyaring aplikasi tersembunyi (tidak diubah).
  * rebuildDrawer() mendaftarkan aplikasi tersembunyi sebagai searchSuggestions TAMBAHAN
    (chip saran + IME_ACTION_SEARCH memperlakukan aplikasi tersembunyi sama dengan yang lain,
    diurutkan frekuensi buka).
  * Guard blokir launchDrawerApp() dihapus — aplikasi tersembunyi bisa DIBUKA dari kolom cari
    Super App (chip saran / tombol Search keyboard).
  * v1.251 fail-safe prune (installedLauncherComponents → Set?; onStart skip bila gagal;
    setHiddenApps commit()) TETAP dipakai.
- Preview index.html ikut disamakan: “Sembunyikan” di popup tidak lagi menghapus ikon dari DOM,
  melainkan menandai data-hidden; grid tidak menampilkannya, tapi chip saran di atas search bar
  TETAP memunculkannya untuk kata kunci yang cocok (maks 8, klik = buka). Daftar “Aplikasi
  tersembunyi” di Pengaturan kini hidup: tiap entri punya tombol “Tampilkan”.

Launcher v1.254 (VC256) + IkonGT v1.50 (VC51) — perbaikan: hidden apps di cold start
- v1.253 mendaftarkan aplikasi tersembunyi sebagai searchSuggestions HANYA di rebuildDrawer(),
  padahal onCreate memanggil buildPagerPages() langsung — cold start tidak pernah mendaftarkan
  hidden apps → tidak muncul di chip saran sampai ada pemicu rebuild (hide/unhide/ganti ikon).
- Perbaikan: pendaftaran dipindah ke buildPagerPages() (lewat registerHiddenAppSuggestions()),
  jadi semua jalur pembangunan halaman (cold start & rebuild) mendaftarkan hidden apps
  sebagai saran cari; guard anti-duplikat (searchSuggestions.any { it.key == pkg }) tetap dipakai.

Launcher v1.255 (VC257) + IkonGT v1.51 (VC52) — ikon Magic Chess
- Permintaan pengguna: "Ikon Magic chess, gunakan referensi dari gambar yang saya kirim"
  (referensi: mark “M” pita oranye-kuning gradien + bintang, logo resmi Magic Chess: Go Go).
- Glif ditelusuri langsung dari gambar referensi (threshold non-hitam, RETR_CCOMP,
  approxPolyDP eps 1.7, union bbox diskalakan ke viewBox 108 — tinggi glif 58 unit):
  3 sub-path (kait kiri, badan-M utama + lubang slit kanan, bintang tembak menyatu) —
  dipisah sesuai garis pemisah hitam di desain asli; slit kanan = knockout (transparan).
- Mengikuti gaya ikon GTcon (bebas merek, mono): lingkaran periwinkle #8B94B4 + glif
  #EBECF0 off-white di atas tile cembung #EBECF0 — seperti WhatsApp/Folax, BUKAN
  gradien oranye asli (konsisten dengan seluruh katalog).
- File baru: icons/res/drawable/gt_magicchess_art.png (432×432 RGBA, lingkaran
  cembung + glif, latar transparan) & gt_magicchess.xml (vektor 108dp, tile +
  lingkaran + glif evenOdd). Katalog: IconsCatalog "Magic Chess" (alfabetis),
  appfilter com.mobilechess.gp (terverifikasi — Softonic/APKPure/Uptodown;
  aktivitas via fallback per-paket). Preview index.html ikut (SVG inline senada).

Launcher v1.256 (VC258) + IkonGT v1.52 (VC53) — 9 ikon baru: Miracast, Mobile JKN, Music Player, MX Player, My Health, myIM3, Netflix, Notion, Pinterest
- Permintaan pengguna: "Ikon miracast, mobile jkn, Music player, mx Player, my health, myim3, netflix, notion, pinterest".
- Semua glif ditelusuri dari referensi resmi (citra resmi/brand asset, threshold +
  RETR_CCOMP, approxPolyDP, diskalakan ke viewBox 108 — tinggi glif 42–58 unit):
  Miracast = glif “cast” (layar + gelombang WiFi, Cast4TV); Mobile JKN = bingkai
  rounded-square + “mobile JKN” (BPJS Kesehatan); Music Player = not seperdelapan
  (InShot); MX Player = segitiga “play” + tulisan MXPLAYER di bawah (MX Technologies);
  My Health = figur pelari (Shalltry/Transsion); myIM3 = senyum merah ber-knockout
  “my” + “im3” (strip ooredoo dihapus karena tidak terbaca di ukuran launcher);
  Netflix = “N” pita (Netflix); Notion = “N” serif (Notion Labs, kubus/frame diabaikan);
  Pinterest = “P” putih di dalam lingkaran merah (Pinterest).
- Mengikuti gaya ikon GTcon (bebas merek, mono): lingkaran periwinkle #8B94B4 + glif
  #EBECF0 off-white di atas tile cembung #EBECF0 — seperti WhatsApp/Folax, BUKAN
  warna asli masing-masing merek (konsisten dengan seluruh katalog).
- File baru: icons/res/drawable/gt_{miracast,mobilejkn,musicplayer,mxplayer,myhealth,myim3,netflix,notion,pinterest}_art.png
  (432×432 RGBA) & vektor .xml senada (tile + lingkaran + glif evenOdd).
- Katalog: IconsCatalog 9 entri baru. appfilter (paket terverifikasi, fallback per-paket):
  com.cast4tv.miracast (Cast4TV — dipilih pengguna), app.bpjs.mobile (Mobile JKN),
  musicplayer.musicapps.music.mp3player (Music Player InShot),
  com.mxtech.videoplayer.ad (MX Player), com.transsion.healthlife (My Health),
  com.pure.indosat.care (myIM3), com.netflix.mediaclient (Netflix), notion.id (Notion),
  com.pinterest (Pinterest). Preview index.html ikut (SVG inline senada).

Launcher v1.257 (VC259) + IkonGT v1.53 (VC54) — ikon Play Games
- Permintaan pengguna: lanjutkan batch ikon dari screenshot app drawer GT30,
  satu per satu. Ikon pertama: Play Games (r3c3 di screenshot).
- Verifikasi: logo resmi Google Play Games (2023 — Wikimedia Commons
  "Google Play Games logo (2023)", 9to5Google/AndroidPolice) — siluet segitiga
  play membulat gelap-green + controller mint + 4 titik D-pad; cocok dengan
  cell r3c3 di screenshot.
- Glif ditelusuri dari logo resmi: siluet segitiga (ikon senada referensi),
  4 titik D-pad jadi knockout evenOdd (dibaca sebagai lingkaran periwinkle).
  Opsi "controller saja" dan "segitiga − knockout controller" dicoba lalu ditolak
  (kehilangan identitas Play / terfragmentasi).
- Mengikuti gaya ikon GTcon (bebas merek, mono): lingkaran periwinkle #8B94B4 + glif
  #EBECF0 off-white di atas tile cembung #EBECF0 — seperti WhatsApp/Folax, BUKAN
  warna asli merek (konsisten dengan seluruh katalog).
- File baru: icons/res/drawable/gt_playgames_art.png (432×432 RGBA) & gt_playgames.xml
  (vektor 108dp, tile + lingkaran + glif evenOdd).
- Katalog: IconsCatalog "Play Games". appfilter com.google.android.play.games
  (terverifikasi — Play Store; aktivitas utama apa pun via fallback per-paket).
  Preview index.html ikut (SVG inline senada).

Launcher v1.258 (VC260) + IkonGT v1.54 (VC55) — ikon Pocket
- Ikon kedua dari batch screenshot app drawer GT30 (satu per satu): Pocket (r3c5).
- Verifikasi: logo resmi Mozilla Pocket (mozilla.org trademarks — "Pocket iOS
  logo"): pocket merah dengan chevron putih; cocok dengan cell r3c5 di screenshot.
- Glif ditelusuri dari logo resmi: siluet pocket (rounded-bottom) sebagai glif,
  chevron jadi knockout evenOdd (dibaca sebagai lingkaran periwinkle). Komponen
  merah non-pocket pada logo resmi (aksen gradien tile Mozilla) dibuang karena
  bukan bagian logo Pocket.
- Mengikuti gaya ikon GTcon (bebas merek, mono): lingkaran periwinkle #8B94B4 + glif
  #EBECF0 off-white di atas tile cembung #EBECF0 — seperti WhatsApp/Folax, BUKAN
  warna asli merek (konsisten dengan seluruh katalog).
- File baru: icons/res/drawable/gt_pocket_art.png (432×432 RGBA) & gt_pocket.xml
  (vektor 108dp, tile + lingkaran + glif evenOdd).
- Katalog: IconsCatalog "Pocket". appfilter com.ideashower.readitlater.pro
  (terverifikasi — APKMirror/AndroidAPKsFree/pocket.apk.gold; aktivitas utama
  apa pun via fallback per-paket). Preview index.html ikut (SVG inline senada).

Launcher v1.259 (VC261) + IkonGT v1.55 (VC56) — ikon Privary
- Ikon ketiga dari batch screenshot app drawer GT30 (satu per satu): Privary (r4c1).
- Verifikasi: logo resmi Fourchars Privary: Secure Photo Vault (asset 500×500 dari
  CDN toko/play — APKPure/APPrecs/AppBrain/Pgyer; empat sumber memuat paket
  com.fourchars.privary): shield putih dengan battlements + iris kamera; cocok
  dengan cell r4c1 di screenshot.
- Glif ditelusuri dari logo resmi: union siluet putih (massa shield + battlements
  + iris) sebagai glif — area gelap diagonal "band" pada logo resmi BUKAN shape
  terpisah (menyatu dengan latar tile), jadi area itu tetap terbuka (lingkaran
  periwinkle terlihat) seperti di logo asli; sela battlement & celah iris jadi
  knockout natural. Bar gradien warna-warni di bagian bawah pada artwork resmi
  (bukan bagian glif putih / tidak tampil pada cell r4c1) tidak ikut ke trace.
- Mengikuti gaya ikon GTcon (bebas merek, mono): lingkaran periwinkle #8B94B4 + glif
  #EBECF0 off-white di atas tile cembung #EBECF0 — seperti WhatsApp/Folax, BUKAN
  warna asli merek (konsisten dengan seluruh katalog).
- File baru: icons/res/drawable/gt_privary_art.png (432×432 RGBA) & gt_privary.xml
  (vektor 108dp, tile + lingkaran + glif evenOdd).
- Katalog: IconsCatalog "Privary". appfilter com.fourchars.privary (terverifikasi —
  APKPure/AppBrain/APPrecs/Pgyer; aktivitas utama apa pun via fallback per-paket).
  Preview index.html ikut (SVG inline senada).

Launcher v1.260 (VC262) + IkonGT v1.56 (VC57) — ikon SAI
- Ikon keempat dari batch screenshot app drawer GT30 (satu per satu): SAI (r5c2).
- Verifikasi: logo resmi Aefyr/SAI — Split APKs Installer (repo GitHub Aefyr/SAI,
  assets/icon/ic_install_full.svg, viewBox 17×17): garpu "Y" dengan panah bawah;
  cocok persis dengan cell r5c2 di screenshot. Paket com.aefyr.sai terverifikasi
  (repo resmi + F-Droid/Google Play/captain-droid).
- Glif ditelusuri dari SVG resmi (dirender jadi mask 1400² via svgpath2mpl): dua
  komponen — gurat pendek kiri + bentuk utama (cabang kanan + batang +
  panah bawah).
- Mengikuti gaya ikon GTcon (bebas merek, mono): lingkaran periwinkle #8B94B4 + glif
  #EBECF0 off-white di atas tile cembung #EBECF0 — seperti WhatsApp/Folax, BUKAN
  warna biru asli merek (konsisten dengan seluruh katalog).
- File baru: icons/res/drawable/gt_sai_art.png (432×432 RGBA) & gt_sai.xml
  (vektor 108dp, tile + lingkaran + glif evenOdd).
- Katalog: IconsCatalog "SAI". appfilter com.aefyr.sai (aktivitas utama apa pun
  via fallback per-paket). Preview index.html ikut (SVG inline senada).

Launcher v1.261 (VC263) + IkonGT v1.57 (VC58) — ikon Shopee
- Ikon kelima dari batch screenshot app drawer GT30 (satu per satu): Shopee (r6c2).
- Keputusan varian: screenshot menampilkan launcher icon kampanye "12.12 Birthday
  Sale" (2025 — confetti + kotak kado + teks "12.12") yang bersifat musiman
  (Play Store menyajikan art kampanye saat 12.12; akan kembali ke ikon standar
  setelah kampanye). Dipakai LOGO STANDAR Shopee yang evergreen — sama terbacanya,
  tidak kadaluarsa, konsisten dengan perlakuan ikon lain di katalog.
  (Catatan: Tokopedia r9c1 terverifikasi sebagai varian 12.12 — dilaporkan ke
  pengguna untuk diputuskan ulang.)
- Verifikasi logo standar: logo resmi Shopee (orange bag #EE4D2D + "S" putih;
  ikon = bag + S, tanpa wordmark — lih. logo-teka.com/en/shopee, 1000logos,
  designyourway). Glif ditelusuri dari art resmi: siluet bag + handle,
  "S" jadi knockout evenOdd.
- Mengikuti gaya ikon GTcon (bebas merek, mono): lingkaran periwinkle #8B94B4 + glif
  #EBECF0 off-white di atas tile cembung #EBECF0 — seperti WhatsApp/Folax, BUKAN
  warna oranye asli merek (konsisten dengan seluruh katalog).
- File baru: icons/res/drawable/gt_shopee_art.png (432×432 RGBA) & gt_shopee.xml
  (vektor 108dp, tile + lingkaran + glif evenOdd).
- Katalog: IconsCatalog "Shopee". appfilter com.shopee.id (terverifikasi — Play
  Store; aktivitas utama apa pun via fallback per-paket). Preview index.html
  ikut (SVG inline senada).

Launcher v1.262 (VC264) + IkonGT v1.58 (VC59) — ikon spacedesk
- Ikon keenam dari batch screenshot app drawer GT30 (satu per satu): spacedesk (r7c2).
- Verifikasi: logo resmi spacedesk — Display for PC+Mac (datronicsoft): green tile
  #34A853-ish dengan glif putih — monitor + kursor + gelombang WiFi + 2 layar di
  belakang; cocok dengan cell r7c2 di screenshot dan dengan asset Play Store
  (APKPure ph.spacedesk.beta / Uptodown spacedesk icon). Paket terverifikasi:
  ph.spacedesk.beta.
- Glif ditelusuri dari cell screenshot (crop 426×423, segmen hijau-isian +
  segmen putih di dalam squircle; sudut putih di luar squircle dibuang agar
  tidak ikut ter-trace).
- Mengikuti gaya ikon GTcon (bebas merek, mono): lingkaran periwinkle #8B94B4 + glif
  #EBECF0 off-white di atas tile cembung #EBECF0 — seperti WhatsApp/Folax, BUKAN
  warna hijau asli merek (konsisten dengan seluruh katalog).
- File baru: icons/res/drawable/gt_spacedesk_art.png (432×432 RGBA) & gt_spacedesk.xml
  (vektor 108dp, tile + lingkaran + glif evenOdd).
- Katalog: IconsCatalog "spacedesk". appfilter ph.spacedesk.beta (terverifikasi —
  Play Store/Uptodown/Malavida; aktivitas utama apa pun via fallback per-paket).
  Preview index.html ikut (SVG inline senada).

Launcher v1.263 (VC265) + IkonGT v1.59 (VC60) — ikon Tarnhelm
- Ikon ketujuh dari batch screenshot app drawer GT30 (satu per satu): Tarnhelm (r7c5).
- Verifikasi: SVG resmi lz233/Tarnhelm (repo GitHub lz233/Tarnhelm —
  art/icon.svg, viewBox 24×24): gear outline + hub kubah + chain link outline +
  batang tengah; cocok dengan cell r7c5 di screenshot. Paket terverifikasi:
  cn.ac.lz233.tarnhelm (repo resmi + F-Droid + Play Store — Fish Institution).
- Glif ditelusuri dari SVG resmi (dirender jadi mask 1400² via svgpath2mpl):
  dua komponen — batang tengah (4 titik) + bentuk utama (gear+dome+link, 79 titik,
  1 knockout inner gear).
- Mengikuti gaya ikon GTcon (bebas merek, mono): lingkaran periwinkle #8B94B4 + glif
  #EBECF0 off-white di atas tile cembung #EBECF0 — seperti WhatsApp/Folax, BUKAN
  warna asli merek (konsisten dengan seluruh katalog).
- File baru: icons/res/drawable/gt_tarnhelm_art.png (432×432 RGBA) & gt_tarnhelm.xml
  (vektor 108dp, tile + lingkaran + glif evenOdd).
- Katalog: IconsCatalog "Tarnhelm". appfilter cn.ac.lz233.tarnhelm (aktivitas
  utama apa pun via fallback per-paket). Preview index.html ikut (SVG inline senada).

Launcher v1.264 (VC266) + IkonGT v1.60 (VC61) — ikon Vivaldi
- Ikon kedelapan dari batch screenshot app drawer GT30 (satu per satu): Vivaldi (r10c1).
- Verifikasi: logo resmi Vivaldi 2025 (icon-icons.com 512px — asset toko resmi):
  rounded-square merah + lingkaran putih + "V" merah (ujung mengembung, terminal
  kanan melengkung); cocok dengan cell r10c1 di screenshot. Paket terverifikasi:
  com.vivaldi.browser.
- Glif ditelusuri dari lingkaran putih logo (area isi lingkaran ∩ piksel merah
  gelap = bentuk "V" — area merah tile dikeluarkan; bayangan panjang pada tile
  tidak ikut karena di luar lingkaran).
- Mengikuti gaya ikon GTcon (bebas merek, mono): lingkaran periwinkle #8B94B4 + glif
  #EBECF0 off-white di atas tile cembung #EBECF0 — seperti WhatsApp/Folax, BUKAN
  warna merah asli merek (konsisten dengan seluruh katalog).
- File baru: icons/res/drawable/gt_vivaldi_art.png (432×432 RGBA) & gt_vivaldi.xml
  (vektor 108dp, tile + lingkaran + glif evenOdd).
- Katalog: IconsCatalog "Vivaldi". appfilter com.vivaldi.browser (terverifikasi —
  APKPure/APKMirror; aktivitas utama apa pun via fallback per-paket). Preview
  index.html ikut (SVG inline senada).

Launcher v1.265 (VC267) + IkonGT v1.61 (VC62) — ikon Traveloka
- Ikon kesembilan dari batch screenshot app drawer GT30 (satu per satu): Traveloka (r9c2).
- Verifikasi: logo resmi Traveloka terkini (flat blue tile #0194F3 + burung
  hummingbird putih, tanpa wordmark — lih. webcatalog.io Traveloka icon, Play
  Store); cocok dengan cell r9c2 di screenshot. Paket terverifikasi:
  com.traveloka.android.
- Glif ditelusuri dari logo resmi: siluet burung putih (komponen putih tunggal).
- Mengikuti gaya ikon GTcon (bebas merek, mono): lingkaran periwinkle #8B94B4 + glif
  #EBECF0 off-white di atas tile cembung #EBECF0 — seperti WhatsApp/Folax, BUKAN
  warna biru asli merek (konsisten dengan seluruh katalog).
- File baru: icons/res/drawable/gt_traveloka_art.png (432×432 RGBA) & gt_traveloka.xml
  (vektor 108dp, tile + lingkaran + glif evenOdd).
- Katalog: IconsCatalog "Traveloka". appfilter com.traveloka.android (terverifikasi —
  Play Store; aktivitas utama apa pun via fallback per-paket). Preview index.html
  ikut (SVG inline senada).

Launcher v1.266 (VC268) + IkonGT v1.62 (VC63) — ikon Wispr Flow
- Ikon kesepuluh dari batch screenshot app drawer GT30 (satu per satu): Wispr Flow.
  Ditemukan di screenshot sebagai sel r10c5 (bar hitam + 5 garis kapur); sel r6c5
  (dua cakram biru/tosca di latar hitam) TIDAK dikenali sebagai produk mana pun
  & TIDAK ada padanan logo resmi yang cocok — di-skip sesuai cakupan visible_only.
- Verifikasi: logo resmi Wispr Flow terkini (app store/Wikimedia Commons, People
  "Wispr Flow Logo.png" — 5 garis vertikal kapur #F5F3EB di atas tile hitam pekat,
  dipakai juga oleh APKMirror/Uptodown); cocok dengan sel r10c5. Paket terverifikasi:
  com.wispr.flowapp (Google Play — dikonfirmasi tim Wispr/wisprflow.ai).
- Glif ditelusuri dari logo resmi: 5 pill vertikal (2 tinggi di tepi, 2 pendek, 1
  sedang di tengah) — 1 komponen per pill, disatukan dalam 1 path.
- Mengikuti gaya ikon GTcon (bebas merek, mono): lingkaran periwinkle #8B94B4 + glif
  #EBECF0 off-white di atas tile cembung #EBECF0 — seperti WhatsApp/Folax, BUKAN
  warna asli (konsisten dengan seluruh katalog).
- File baru: icons/res/drawable/gt_wisprflow_art.png (432×432 RGBA) & gt_wisprflow.xml
  (vektor 108dp, tile + lingkaran + glif evenOdd).
- Katalog: IconsCatalog "Wispr Flow". appfilter com.wispr.flowapp (terverifikasi —
  Google Play; aktivitas utama apa pun via fallback per-paket). Preview index.html
  ikut (SVG inline senada).

Launcher v1.267 (VC269) + IkonGT v1.63 (VC64) — ikon Shizuku
- Ikon kesebelas dari batch screenshot app drawer GT30 (satu per satu): Shizuku (r6c1).
- Verifikasi: aset resmi dari repo sumber resmi RikkaApps/Shizuku (GitHub —
  manager/src/main/res/mipmap-xxxhdpi/ic_launcher*.png, adaptif icon; terkonfirmasi
  Google Play listing moe.shizuku.privileged.api, pengembang Xingchen & Rikka).
  Latar resmi: tile biru (jendela senyum resmi memakai mask lingkaran untuk preview;
  squircle terang di screenshot). Glif: kepala kucing putih Shizuku + 2 mata.
  Hexagon translusen latar TIDAK ditelusuri — inilah latar dekoratif resmi, bukan
  separuh identitas (kepala kucing adalah marka utama; komposit hexagon+cat malah
  menyatu jadi blob tak terbaca dalam gaya mono).
- Glif ditelusuri dari komposit resmi ic_launcher_foreground+background (432×432):
  siluet kepala kucing putih (1 kontur) + 2 lubang evenOdd (mata).
- Mengikuti gaya ikon GTcon (bebas merek, mono): lingkaran periwinkle #8B94B4 + glif
  #EBECF0 off-white di atas tile cembung #EBECF0 (konsisten dengan seluruh katalog).
- File baru: icons/res/drawable/gt_shizuku_art.png (432×432 RGBA) & gt_shizuku.xml
  (vektor 108dp, tile + lingkaran + glif evenOdd).
- Katalog: IconsCatalog "Shizuku". appfilter moe.shizuku.privileged.api (terverifikasi
  — Google Play; aktivitas utama apa pun via fallback per-paket). Preview index.html
  ikut (SVG inline senada).

Launcher v1.268 (VC270) + IkonGT v1.64 (VC65) — ikon Telegram
- Ikon keduabelas dari batch screenshot app drawer GT30 (satu per satu): Telegram (r8c1).
- Verifikasi: glif resmi Telegram (paper plane) dari repo resmi telegramdesktop/Telegram
  (GitHub — Telegram/Resources/icons/plane_white.svg); IoU terhadap siluet pesawat pada
  cell r8c1 = 0.972 (setelah normalisasi bbox) — nyaris identik. Paket terverifikasi:
  org.telegram.messenger.
- Glif ditelusuri dari SVG resmi: 1 kontur path M/C/Z yang sama persis dengan logo;
  tanpa rotasi (varian rotasi ±11° diuji via template-match, keduanya jauh lebih buruk).
- Mengikuti gaya ikon GTcon (bebas merek, mono): lingkaran periwinkle #8B94B4 + glif
  #EBECF0 off-white di atas tile cembung #EBECF0 (konsisten dengan seluruh katalog).
- File baru: icons/res/drawable/gt_telegram_art.png (432×432 RGBA) & gt_telegram.xml
  (vektor 108dp, tile + lingkaran + glif evenOdd).
- Katalog: IconsCatalog "Telegram". appfilter org.telegram.messenger (terverifikasi —
  Google Play; aktivitas utama apa pun via fallback per-paket). Preview index.html
  ikut (SVG inline senada).

Launcher v1.269 (VC271) + IkonGT v1.65 (VC66) — ikon Termux
- Ikon ketigabelas dari batch screenshot app drawer GT30 (satu per satu): Termux (r8c2).
- Verifikasi: VEKTOR RESMI TERMUX — repo resmi termux/termux-app (GitHub),
  app/src/main/res/drawable/ic_foreground.xml (path 108dp, chevron ">" + underscore
  "_" putih di atas tile hitam); sumber: F-Droid/GitHub (paket terverifikasi com.termux).
- Glif: path resmi langsung dipakai (skala 1,65× tentang pusat 54,54 agar seukuran
  glif GTcon lain — pathData resmi: chevron M34,38 h6 l12,16 l-12,16 h-6 l12,-16 +
  bar M56,66 h18 v4 h-18). TIDAK raster→trace (geometri resmi vektor utuh).
- Mengikuti gaya ikon GTcon (bebas merek, mono): lingkaran periwinkle #8B94B4 + glif
  #EBECF0 off-white di atas tile cembung #EBECF0 (konsisten dengan seluruh katalog).
- File baru: icons/res/drawable/gt_termux_art.png (432×432 RGBA) & gt_termux.xml
  (vektor 108dp, tile + lingkaran + glif).
- Katalog: IconsCatalog "Termux". appfilter com.termux (terverifikasi — F-Droid/
  GitHub; aktivitas utama apa pun via fallback per-paket). Preview index.html
  ikut (SVG inline senada).

Launcher v1.270 (VC272) + IkonGT v1.66 (VC67) — ikon TikTok
- Ikon keempatbelas dari batch screenshot app drawer GT30 (satu per satu): TikTok (r8c4).
- Verifikasi: glif resmi TikTok (musical note quaver) dari simple-icons/simple-icons
  (GitHub — icons/tiktok.svg, CC0, viewBox 24×24; bentuk identik dengan sel r8c4:
  siluet not tunggal dengan lubang bawah). Efek "glitch" RGB (cyan/magenta off-set)
  pada ikon resmi TIDAK ditelusuri — itu efek warna, bukan bentuk; gaya GTcon mono
  hanya membawa siluet. Paket terverifikasi: com.zhiliaoapp.musically (build
  internasional Google Play; varian Tiongkok/SEA com.ss.android.ugc.trill tidak dipakai).
- Glif ditelusuri dari path resmi simple-icons: 1 kontur (dengan lubang bahkan-odd
  untuk area dalam note, otomatis evenOdd).
- Mengikuti gaya ikon GTcon (bebas merek, mono): lingkaran periwinkle #8B94B4 + glif
  #EBECF0 off-white di atas tile cembung #EBECF0 (konsisten dengan seluruh katalog).
- File baru: icons/res/drawable/gt_tiktok_art.png (432×432 RGBA) & gt_tiktok.xml
  (vektor 108dp, tile + lingkaran + glif evenOdd).
- Katalog: IconsCatalog "TikTok". appfilter com.zhiliaoapp.musically (terverifikasi —
  Google Play; aktivitas utama apa pun via fallback per-paket). Preview index.html
  ikut (SVG inline senada).

Launcher v1.271 (VC273) + IkonGT v1.67 (VC68) — ikon Tokopedia
- Ikon kelimabelas dari batch screenshot app drawer GT30 (satu per satu): Tokopedia (r9c1).
  PENTING: sel r9c1 di screenshot menampilkan varian musiman "12.12" (maskot Toped + teks
  "12.12" + bingkai emas) — SAMA PERSIS seperti Shopee: varian promo kedaluwarsa, BUKAN
  ikon evergreen. Sesuai cakupan visible_only & keputusan Shopee ("evergreen-over-seasonal"),
  glif yang dipakai = maskot Toped RESMI evergreen, bukan varian 12.12.
- Verifikasi: ikon resmi Tokopedia TERKINI (Play Store listing id=com.tokopedia.tkpd,
  aset Evergreen Toped tegak; terkonfirmasi juga brand asset resmi tokopedia.com/about/
  brand-asset — mascot "Toped" bag-shaped owl). Paket terverifikasi: com.tokopedia.tkpd.
- Glif ditelusuri dari ikon resmi Play Store (240×240): siluet Toped (badan tas + handle
  + mata wink + paruh) — 1 kontur luar badan (5 lubang evenOdd: mata/pupil/paruh) + 1
  kontur handle terpisah.
- Mengikuti gaya ikon GTcon (bebas merek, mono): lingkaran periwinkle #8B94B4 + glif
  #EBECF0 off-white di atas tile cembung #EBECF0 (konsisten dengan seluruh katalog).
- File baru: icons/res/drawable/gt_tokopedia_art.png (432×432 RGBA) & gt_tokopedia.xml
  (vektor 108dp, tile + lingkaran + glif evenOdd).
- Katalog: IconsCatalog "Tokopedia". appfilter com.tokopedia.tkpd (terverifikasi —
  Google Play; aktivitas utama apa pun via fallback per-paket). Preview index.html
  ikut (SVG inline senada).

Launcher v1.272 (VC274) — GTcon: swipe atas-bawah menggulir kisi ikon; GTboard: ghost text dihapus
- Halaman GTcon (iconsModuleArea) diubah dari FrameLayout diam menjadi ScrollView
  (tinggi penuh, mulai 72.75dp dari atas, berhenti 96dp di atas tepi bawah agar
  tidak menutupi bar Apply/search). Kisi ikon (iconsModuleGrid) kini bisa digulir
  dengan swipe/geser atas-bawah — sebelumnya kisi tidak bisa digulir sama sekali
  dan baris di bawah terpotong. Posisi awal sel tetap mulai persis di posisi App
  Drawer (72.75dp), tepi kiri/kanan 39.7/35.9dp, pitch baris 9,72mm — tidak berubah.
- GTboard: ghost text (akhiran prediksi kandidat terpilih berwarna abu-abu #9AA0A6
  yang ditampilkan setelah huruf yang sudah diketik) DIHAPUS sepenuhnya — fungsi
  ghostSuffix/composingPreview dan impor Spannable/SpannableString/ForegroundColorSpan
  ikut dihapus; composing text kini menampilkan literal huruf yang sedang diketik
  tanpa sisipan prediksi. Pratinjau saran kata di strip saran tidak berubah.
- Pratinjau index.html: tidak berubah (tidak pernah menampilkan ghost inline).

Launcher v1.273 (VC275) + IkonGT v1.68 (VC69) — ikon Raindrop.io
- Ikon pertama di luar batch screenshot awal — dipicu pengguna (lampiran foto app
  drawer: ubin putih dengan awan biru gradient di atasnya = Raindrop.io).
- Verifikasi: logo resmi Raindrop.io (logo awan biru: lingkaran atas + 2 lobe samping,
  gradient cyan→royal blue, baya bawah rata dengan sudut membulat) — cocok dengan
  lampiran pengguna; ikon resmi Play Store (id=io.raindrop.raindropio, pengembang
  Rustem Mussabekov) menampilkan glyph yang sama. Paket terverifikasi:
  io.raindrop.raindropio.
- Glif ditelusuri dari logo resmi hi-res transparan (420×334, xda-developers
  1-raindrop-io-logo.png): siluet awan (union ketiga komponen) — seam gradien &
  overlap internal hilang dalam gaya mono; sudut bawah kiri-kanan membulat, tengah
  rata, sesuai logo asli.
- Mengikuti gaya ikon GTcon (bebas merek, mono): lingkaran periwinkle #8B94B4 + glif
  #EBECF0 off-white di atas tile cembung #EBECF0 (konsisten dengan seluruh katalog).
- File baru: icons/res/drawable/gt_raindrop_art.png (432×432 RGBA) & gt_raindrop.xml
  (vektor 108dp, tile + lingkaran + glif evenOdd).
- Katalog: IconsCatalog "Raindrop.io". appfilter io.raindrop.raindropio (terverifikasi
  — Google Play; aktivitas utama apa pun via fallback per-paket). Preview index.html
  ikut (SVG inline senada).

Launcher v1.274 (VC276) + IkonGT v1.69 (VC70) — ikon Sound Recorder (Transsion/XOS)
- Ikon ke; dipicu pengguna (lampiran foto app drawer: kaset cokelat dengan 2 spool emas
  di atas ubin oranye-kemerahan = Sound Recorder bawaan Infinix GT 30 Pro (XOS)).
- Verifikasi: "Sound Recorder" (sistem Transsion — Tecno/Infinix/itel), paket
  com.transsion.soundrecorder (Uptodown & Aptoide; versi APK XOS15 memakai kaset,
  cocok dengan screenshot pengguna r4c4). CATATAN: ikon APK versi terbaru di toko
  ("MyRecorder"/waveform merah) BERBEDA — yang dipakai adalah varian kaset sesuai
  perangkat pengguna; user's own screenshot = referensi otoritatif untuk varian XOS ini.
- Glif digambar geometris dari pengukuran sel screenshot r4c4 (426×423):
  shell kaset = stadium 268×121 (radius penuh), 2 spool emas radius 44.5 (pusat
  dx=±71 dari tengah), hub gear 8 gigi flat-top (R=27.5, valley r=19.5).
  Skala: lebar glif 70 unit (H≈31.6, aspek asli 268:121).
- Gaya GTcon mono: stadium #EBECF0, 2 spool dipunch evenOdd (periwinkle), hub gear
  putih di level evenOdd ketiga — 3 nada dari 1 path fillRule evenOdd.
- File baru: icons/res/drawable/gt_recorder_art.png (432×432 RGBA) & gt_recorder.xml
  (vektor 108dp, tile + lingkaran + glif evenOdd).
- Katalog: IconsCatalog "Sound Recorder". appfilter com.transsion.soundrecorder
  (terverifikasi — APK stores; aktivitas utama apa pun via fallback per-paket).
  Preview index.html ikut (SVG inline senada).
Launcher v1.275 (VC277) + IkonGT v1.70 (VC71) — ikon Safety (XOS)
- Ikon dipicu pengguna (lampiran foto, IMG_20261214_191933_268.jpg, 204×226): ubin putih
  bergaya XOS berisi splat 6 cuping biru (3 kapsul saling tumpang-tindih pada sudut 60°,
  batang vertikal atas-bawah) dengan chevron ">" merah tepat di atasnya.
- Identitas: dikonfirmasi pengguna = aplikasi sistem "Safety/Keamanan" bawaan Transsion
  (XOS — Infinix GT 30 Pro). HANYA berdasarkan keterangan pengguna — TIDAK ada verifikasi
  toko/APK: pencarian ikon toko & daftar debloat tidak menampilkan artwork yang sama
  (com.scorpio.securitycom/SecurityPlugin memakai generic icon; com.transsion.phonemanager
  dan com.transsion.phonemaster = perisai biru, BUKAN artwork ini; ikon Google Safety
  bukan kandidat). Nama paket belum diberikan pengguna (jawaban "belum tahu" saat ditanya)
  → TIDAK ada entri appfilter rilis ini (aturan visible_only: tidak memaksa pemetaan).
  Ikon hadir di kisi katalog/pratinjau GTcon; pemetaan appfilter ditambahkan setelah
  nama paket diterima dari pengguna.
- Glif digambar geometris dari pengukuran lampiran (bukan dari toko): pusat splat
  (103,119) px, centerline arm CL=24 px, radius cuping RC=9 px (radius luar 33), arm
  pada 90°/30°/−30° (y-down). Skala ke viewBox 108: radius luar 30 unit. Chevron merah
  (kiri 74–117 px, apex kanan (117,119.5)) tertutup splat kecuali tipnya di notch kanan —
  pada varian mono artefak warna hilang; pengguna memilih "Monokrom saja" (bukan varian
  berwarna), jadi chevron DIBUANG dari glif mono ini.
- Percobaan evenOdd (chevron sebagai cutout, skala 1.0 dan 0.78) DITOLAK: memakan cuping
  kiri hingga menyisakan sabit tipis 1–2 unit — tidak legible di ukuran kecil. Glif final
  = splat solid.
- Gaya GTcon mono: splat #EBECF0 di lingkaran periwinkle #8B94B4 di atas tile cembung
  #EBECF0 (konsisten dengan seluruh katalog).
- File baru: icons/res/drawable/gt_safety_art.png (432×432 RGBA) & gt_safety.xml
  (vektor 108dp, tile + lingkaran + glif evenOdd single-subpath).
- Katalog: IconsCatalog "Safety" (72 entri). Preview index.html ikut (SVG inline
  igSafe*, disematkan setelah YouTube). appfilter: TIDAK ADA rilis ini (paket tidak
  diketahui). IconPackActivity: teks basi "44 ikon" (tidak diperbarui sejak v1.249;
  katalog sudah 71) diperbaiki → "72 ikon" + daftar lengkap urutan code-unit (konsisten
  dengan sortedBy { it.label }).
- Gradle: LauncherGT 1.274→1.275 (VC276→277); IkonGT 1.69→1.70 (VC70→71).
Launcher v1.276 (VC278) + IkonGT v1.71 (VC72) — ikon Settings (Setelan Android/XOS)
- Dipicu pengguna ("ikon setting" — jawaban ask_user: aplikasi Setelan Android/XOS
  (sistem), boleh pakai referensi resmi).
- Sumber RESMI: AOSP packages/apps/Settings res/mipmap-xxxhdpi/ic_launcher_settings.png
  (aosp-mirror/platform_packages_apps_settings, diambil via api.github.com 2026-12-14;
  432×432, adaptive-icon foreground putih). Shadow Material abu (131,135,143) DIBUANG
  via threshold putih (>225); shadow bukan bagian siluet.
- Struktur glif resmi: gir 6 gigi + cakram tengah, dipisah annulus transparan (di foto
  tampak background navy gradien #1A2A7A-an). R_out=101 px (radial profile), ujung gigi
  pada 30°/90°/…/330° (satu gigi di atas & bawah), annulus r≈27–47, cakram r≈27.
  Pusat (215,216). Trace langsung dari aset resmi (bukan rekaan) → 3 subpath evenOdd:
  cakram (level 1) + gir (level 1) + annulus (level 2 → hole, menunjukkan lingkaran).
  Skala → radius luar 30 unit (viewBox 108), pusat (54,54).
- Gaya GTcon mono: #EBECF0 di lingkaran periwinkle #8B94B4 di atas tile cembung #EBECF0.
- Verifikasi paket: com.android.settings — aplikasi sistem inti (coreApp, uid system)
  terverifikasi dari sumber AOSP android-15.0.0_r1 (AndroidManifest) & master
  (aosp-mirror GitHub); launcher alias Settings (MAIN/LAUNCHER, targetActivity
  Settings/.homepage.SettingsHomepageActivity per versi). XOS/Transsion memakai paket
  yang sama. appfilter ComponentInfo{com.android.settings/.Settings} + fallback
  per-paket (alias/targetActivity dapat berbeda per ROM).
- File baru: icons/res/drawable/gt_settings_art.png (432×432 RGBA) & gt_settings.xml
  (vektor 108dp, tile + lingkaran + glif evenOdd 3 subpath).
- Katalog: IconsCatalog "Settings" (73 entri). Preview index.html ikut (SVG inline
  igSett*, disematkan setelah Safety). IconPackActivity: "73 ikon" + daftar code-unit.
- Gradle: LauncherGT 1.275→1.276 (VC277→278); IkonGT 1.70→1.71 (VC71→72).
Launcher v1.277 (VC279) + IkonGT v1.72 (VC73) — ikon Google Sheets
- Dipicu pengguna ("ikon sheet" — jawaban ask_user: Google Sheets, referensi resmi).
- Sumber RESMI logo: Google Sheets 2020 Logo (Wikipedia/Wikimedia Commons, salinan
  logo resmi Google LLC; 500×688, slab putih tabel 2×2 di atas ubin hijau dengan
  lipatan sudut gelap).
- Glif digambar geometris dari pengukuran logo resmi: slab tabel 312×226 sudut tajam,
  4 lubang sel 101×58, margin & celah 37/36/37 (simetris kedua sumbu). Skala → slab
  54 unit (viewBox 108), aspek asli dijaga; sudut tajam sesuai asli.
- Keputusan glif: hanya bagian PUTIH logo resmi yang ditiru (konsisten gaya mono GTcon
  & ikon Google Docs di paket ini = siluet bagian putih). Halaman hijau & lipatan
  sudut TIDAK diikutkan — glif = slab tabel 2×2 (berbeda dari Docs = halaman+garis,
  masing-masing sesuai bagian putih aslinya).
- Verifikasi paket: com.google.android.apps.docs.editors.sheets — Google LLC, 1B+
  install (Google Play / Wikidata Q125492695 / Uptodown). Launcher proxy
  com.google.android.apps.docs.app.NewMainProxyActivity (pola yang sama dengan
  editors.docs di appfilter); aktivitas apa pun via fallback per-paket.
- Gaya GTcon mono: slab & lubang sel evenOdd (#EBECF0 di lingkaran periwinkle
  #8B94B4).
- File baru: icons/res/drawable/gt_sheets_art.png (432×432 RGBA) & gt_sheets.xml
  (vektor 108dp, tile + lingkaran + glif evenOdd).
- Katalog: IconsCatalog "Google Sheets" (74 entri). Preview index.html ikut (SVG
  inline igSheets*, disematkan setelah Settings). appfilter Sheets→gt_sheets.
  IconPackActivity: "74 ikon" + daftar code-unit.
- Gradle: LauncherGT 1.276→1.277 (VC278→279); IkonGT 1.71→1.72 (VC72→73).
Launcher v1.278 (VC280) + IkonGT v1.73 (VC74) — ikon SIM Toolkit
- Dipicu pengguna ("ikon sim toolkit" + lampiran IMG_20261214_192200_040.jpg, 188×180,
  ubin putih XOS bergaya berisi kartu SIM biru muda di atas ubin biru gradasi, chip
  emas dengan pola kontak).
- Glif ditelusuri dari lampiran (referensi otoritatif perangkat pengguna): kartu SIM
  = persegi membulat dengan chamfer 45° di kanan atas (traced dari mask cahaya
  desaturasi di dalam ubin biru; bdr<130 & r>110; tepi AA ubin dibuang via crop
  interior). Lubang chip = rounded rect GEOMETRIS (x 62–107, y 87–121, r=6; puncak
  sisi luar polygon 24 titik) menggantikan trace emas yang cacat (bump kanan/bawah
  akibat glow AA) — hasil bersih & simetris.
- Gaya GTcon mono: kartu #EBECF0, lubang chip evenOdd (menunjukkan lingkaran
  periwinkle).
- Verifikasi paket: com.android.stk — aplikasi sistem (/system/app/Stk, sharedUserId
  android.uid.phone), sumber AOSP packages_apps_stk (master & android.googlesource).
  Launcher alias StkLauncherActivity (MAIN/LAUNCHER; versi lama: StkMain);
  enabled=false di AOSP lalu diaktifkan sistem saat SIM punya aplikasi STK — ikon
  tampil di perangkat pengguna. appfilter 2 entri (StkLauncherActivity & StkMain) +
  fallback per-paket.
- File baru: icons/res/drawable/gt_simtoolkit_art.png (432×432 RGBA) &
  gt_simtoolkit.xml (vektor 108dp, tile + lingkaran + glif evenOdd 2 subpath).
- Katalog: IconsCatalog "SIM Toolkit" (75 entri). Preview index.html ikut (SVG inline
  igSim*, disematkan setelah Google Sheets). IconPackActivity: "75 ikon" + daftar
  code-unit.
- Gradle: LauncherGT 1.277→1.278 (VC279→280); IkonGT 1.72→1.73 (VC73→74).
Launcher v1.279 (VC281) + IkonGT v1.74 (VC75) — ikon System UI Tuner
- Dipicu pengguna ("ikon system ui tuner" + lampiran IMG_20261215_015727_908.jpg,
  214×206: ubin putih XOS berisi wrench hitam 45° — identik artwork resmi Google Play).
- Identitas terverifikasi: System UI Tuner / SystemUI Tuner (Zachary Wander) — Google
  Play & Aptoide (id=com.zacharee1.systemuituner, 1jt+ install; versi 362, Feb 2024),
  sumber resmi github.com/zacharee/Tweaker. Artwork resmi = wrench hitam di tile putih
  (konfirmasi pengguna Reddit r/GooglePixel sesuai). Bukan aplikasi bawaan XOS.
- Glif ditelusuri dari lampiran pengguna (siluet wrench hitam, threshold lum<200,
  komponen terbesar) → 1 subpath tanpa hole; skala max-dimensi 60 unit.
- Gaya GTcon mono: #EBECF0 di lingkaran periwinkle.
- Verifikasi paket: com.zacharee1.systemuituner (Play Store / Aptoide / sumber GitHub).
  Nama aktivitas utama BELUM diverifikasi — appfilter .MainActivity + fallback per-paket
  (mengacu pola repo; komponen apa pun di paket ini tetap cocok).
- File baru: icons/res/drawable/gt_systemuituner_art.png (432×432 RGBA) &
  gt_systemuituner.xml (vektor 108dp).
- Katalog: IconsCatalog "System UI Tuner" (76 entri). Preview index.html ikut (SVG
  inline igSuit*, disematkan setelah SIM Toolkit). IconPackActivity: "76 ikon" + daftar
  code-unit.
- Gradle: LauncherGT 1.278→1.279 (VC280→281); IkonGT 1.73→1.74 (VC74→75).
Launcher v1.280 (VC282) + IkonGT v1.75 (VC76) — ikon Sinaga Jateng
- Dipicu pengguna ("sinaga jateng" + lampiran IMG_20261214_192302_483.jpg,
  200×202: ikon resmi Sinaga Jateng — cincin 5 segmen warna + crest di tengah).
- Identitas terverifikasi: Sinaga (Sistem Informasi pelayanan kepegawaian) Jateng —
  BKD Provinsi Jawa Tengah; paket id.go.jatengprov.bkd.sinaga (Google Play/AppBrain,
  v5.1.34, rilis resmi Des 2026, 50–65rb install, developer BKD Provinsi Jawa Tengah).
  Alternatif ditolak pengguna: Sinaga Jateng 4 (com.sinagajateng.bkdprov) &
  Versi Tiga (com.sinagaohsinaga.bkdjatengprov).
- User memilih "Mono dengan crest di tengah" — bukan varian warna penuh.
- Glif digambar ulang geometris (gear 12-gigi #EBECF0 + lubang tengah lingkaran +
  siluet crest satu poligon: lengkung ogival + badan meruncing + alas 2 tingkat,
  lubang bintang 5). Crest resmi tidak dapat direproduksi detail dari lampiran 200px
  (blur berat) — siluet "candi/meru" bergaya, bukan replika lambang.
- File baru: icons/res/drawable/gt_sinagajateng_art.png (432×432 RGBA) &
  gt_sinagajateng.xml (vektor 108dp, evenOdd 4 subpath).
- appfilter: id.go.jatengprov.bkd.sinaga/.MainActivity (aktivitas utama
  BELUM diverifikasi — best-effort + fallback per-paket; catatan inline).
- Katalog: IconsCatalog "Sinaga Jateng" (77 entri, alfabetis). Preview index.html ikut
  (SVG inline igSinag*, disematkan sebelum System UI Tuner). IconPackActivity:
  "77 ikon" + daftar code-unit.
- Gradle: LauncherGT 1.279→1.280 (VC281→282); IkonGT 1.74→1.75 (VC75→76).
Launcher v1.281 (VC283) + IkonGT v1.76 (VC77) — ikon TikTok
- Dipicu pengguna ("tiktok"; terkonfirmasi flavor yang terinstal = com.ss.android.ugc.trill,
  varian Asia Tenggara — bukan com.zhiliaoapp.musically global).
- Tanpa lampiran — artwork resmi dipakai sebagai referensi (ikon Play Store TikTok,
  hitam dengan note putih + duotone cyan/merah); glif = siluet note putih (threshold
  lum>600 di dalam tile, flood-fill tepi untuk membuang latar putih di luar tile);
  traced via contour (52 titik, 1 subpath), kanvas 108.
- Gaya GTcon mono: #EBECF0 di lingkaran periwinkle.
- Verifikasi paket: com.ss.android.ugc.trill (Uptodown — TikTok 48.2.3, TikTok Pte. Ltd.;
  Microsoft security advisory CVE-2022-28799 menyebut trill = flavor Asia Timur &
  Tenggara). Aktivitas utama BELUM diverifikasi — appfilter .MainActivity + fallback
  per-paket. Global com.zhiliaoapp.musically sengaja TIDAK dipetakan (pilihan pengguna).
- File baru: icons/res/drawable/gt_tiktok_art.png (432×432 RGBA) &
  gt_tiktok.xml (vektor 108dp).
- Katalog: IconsCatalog "TikTok" (78 entri). Preview index.html ikut (SVG inline
  igTik*, disematkan setelah System UI Tuner). IconPackActivity: "78 ikon" + daftar
  code-unit.
- Gradle: LauncherGT 1.280→1.281 (VC282→283); IkonGT 1.75→1.76 (VC76→77).
Launcher v1.282 (VC284) + IkonGT v1.77 (VC78) — perbaikan duplikat TikTok
- TikTok ternyata SUDAH ada sejak v1.270 (cb636b0): entri katalog, tile preview
  (igTt*), mapping appfilter com.zhiliaoapp.musically. Release v1.281 tanpa sengaja
  menimpa glif gt_tiktok dengan hasil traced ikon resmi Play Store + menambahkan
  entri katalog & tile preview KEDUA (igTik*).
- Perbaikan: entri katalog duplikat dihapus (kembali 77 entri, posisi asli TikTok);
  tile preview basi (igTt*, glif beda dari artwork terpasang) dihapus — tile traced
  (igTik*) yang dipertahankan; komentar appfilter diperbaiki (musically TETAP
  dipetakan; trill = flavor SE Asia terkonfirmasi pengguna).
- Glif gt_tiktok saat ini = traced resmi dari ikon Play Store (lebih akurat). Bila
  pengguna menginginkan glif v1.270 dikembalikan, bilang saja.
- Gradle: LauncherGT 1.281→1.282 (VC283→284); IkonGT 1.76→1.77 (VC77→78).
Launcher v1.283 (VC285) + IkonGT v1.78 (VC79) — ikon Theme (XOS)
- Dipicu pengguna ("theme"; dikonfirmasi = Theme XOS Infinix; lampiran
  IMG_20261215_024551_587.jpg 628×190: kuas putih di atas gradient oranye→teal
  ubin rounded XOS — kiri dari 3 ikon).
- Glif = siluet kuas dari lampiran pengguna (threshold saturasi/luminance di
  dalam ubin terisi; komponen terbesar; traced contour, 98 titik, 1 subpath;
  skala target_h=58 unit).
- Identitas terverifikasi: XTheme (Transsion Holdings) — paket com.transsion.theme
  (APKMirror XTheme 15.1.2.038 & 15.1.0.030, Transsion Holdings; pemisahan dari
  XOSLauncher sejak XOS 15.1.1; disebut di daftar system apps XOS 15.1.2).
  Aktivitas utama BELUM diverifikasi — appfilter .MainActivity + fallback per-paket.
- Gaya GTcon mono: #EBECF0 di lingkaran periwinkle.
- File baru: icons/res/drawable/gt_theme_art.png (432×432 RGBA) & gt_theme.xml.
- Katalog: IconsCatalog "Theme" (78 entri). Preview index.html ikut (SVG inline
  igThm*, disematkan setelah TikTok). IconPackActivity: "78 ikon".
- Gradle: LauncherGT 1.282→1.283 (VC284→285); IkonGT 1.77→1.78 (VC78→79).
Launcher v1.284 (VC286) + IkonGT v1.79 (VC80) — ikon Tips (XOS)
- Dipicu pengguna ("tips"; dikonfirmasi = Tips XOS Infinix; lampiran
  IMG_20261215_024551_587.jpg 628×190: bohlam putih di atas gradient oranye ubin
  rounded XOS — kanan dari 3 ikon).
- Glif digambar ulang geometris dari referensi pengguna: kubah lingkaran (r=30,
  pusat 92,92 crop) + leher trapezoid menyatu + 2 bilah rounded terpisah
  (lebar: w39×h9 y128-137; sempit: w31×h9 y142-151) — gap oranye dipertahankan
  oleh mask union → 2 subpath (konektor leher + bilah terpisah digabung via union,
  contour terluar 18 & 107 titik).
- Gaya GTcon mono: #EBECF0 di lingkaran periwinkle.
- Paket TIDAK dipetakan di appfilter: package name Tips XOS (TranssionTips) tidak
  dapat diverifikasi dari sumber publik (bukan di Play Store/APKMirror yang dapat
  diakses) — tidak menebak. Pengguna dapat memeriksa: Pengaturan → Aplikasi →
  Tips → Info aplikasi (catat nama paket), lalu beri tahu untuk ditambahkan.
- File baru: icons/res/drawable/gt_tips_art.png (432×432 RGBA) & gt_tips.xml.
- Katalog: IconsCatalog "Tips" (79 entri). Preview index.html ikut (SVG inline
  igTips*, disematkan setelah Theme). IconPackActivity: "79 ikon".
- Gradle: LauncherGT 1.283→1.284 (VC285→286); IkonGT 1.78→1.79 (VC79→80).
Launcher v1.285 (VC287) + IkonGT v1.80 (VC81) — ikon WPS Office
- Dipicu pengguna ("wps office"); artwork ref = ikon resmi (bukan lampiran):
  ubin gradient oranye-merah dengan huruf "W" putih (sumber referensi: icon WPS
  utama, gaya yang sama dengan Google Play id=cn.wps.moffice_eng).
- Glif = siluet "W" putih ditelusuri dari ref (threshold saturasi/luminance di
  dalam ubin; komponen terbesar; traced contour, 46 titik, 1 subpath).
- Identitas: WPS Office 26.11.2 (WPS SOFTWARE PTE. LTD. / Kingsoft, Google Play
  & Uptodown, Nov 2026); paket cn.wps.moffice_eng (terverifikasi). Aktivitas
  utama belum diverifikasi — appfilter .MainActivity + fallback per-paket.
  WPS Office Lite (cn.wps.moffice_i18n) sengaja tidak dipetakan.
- Gaya GTcon mono: #EBECF0 di lingkaran periwinkle.
- File baru: icons/res/drawable/gt_wpsoffice_art.png & gt_wpsoffice.xml.
- Katalog: "WPS Office" (80 entri). Preview index.html (igWps*, setelah Tips).
  IconPackActivity: "80 ikon".
- Gradle: LauncherGT 1.284→1.285 (VC286→287); IkonGT 1.79→1.80 (VC80→81).
Launcher v1.286 (VC288) + IkonGT v1.81 (VC82) — ikon X (Twitter)
- Dipicu pengguna ("X"); artwork ref = ikon resmi (bukan lampiran): X putih
  dengan sela tengah khas di ubin hitam (referensi: icon resmi X Corp./Twitter
  sesuai Google Play id=com.twitter.android).
- Glif = siluet X putih ditelusuri (mask putih di dalam ubin gelap; traced
  contour, 16 titik + lubang sela 6 titik, evenOdd).
- Paket com.twitter.android terverifikasi (Google Play); aktivitas utama
  belum diverifikasi — appfilter .MainActivity + fallback per-paket.
- Gaya GTcon mono: #EBECF0 di lingkaran periwinkle.
- File baru: icons/res/drawable/gt_x_art.png & gt_x.xml.
- Katalog: "X" (81 entri). Preview index.html (igXX*, setelah WPS Office).
  IconPackActivity: "81 ikon".
- Gradle: LauncherGT 1.285→1.286 (VC287→288); IkonGT 1.80→1.81 (VC81→82).
Launcher v1.287 (VC289) + IkonGT v1.82 (VC83) — ikon XAPK (Orbixion)
- Dipicu pengguna ("xapk"; dikonfirmasi = Orbixion X APK Installer);
  artwork ref = ikon resmi (bukan lampiran): robot Android putih + kapsul
  "XAPK" putih di ubin hijau (Softonic — XAPK Installer, icon resmi).
- Glif = siluet robot + kapsul ditelusuri dari ref 112px (mask putih di dalam
  ubin hijau; antena 8-titik; kepala+mata via contour dengan lubang mata;
  teks "XAPK" dibiarkan berlubang di kapsul — evenOdd; min_hole kecil karena
  sumber 112px).
- Paket com.orbixion.xapkinstaller terverifikasi (Google Play — developer
  Orbixion; Softonic); aktivitas utama belum diverifikasi — appfilter
  .MainActivity + fallback per-paket.
- Gaya GTcon mono: #EBECF0 di lingkaran periwinkle.
- File baru: icons/res/drawable/gt_xapk_art.png & gt_xapk.xml.
- Katalog: "XAPK" (82 entri). Preview index.html (igXapk*, setelah X).
  IconPackActivity: "82 ikon".
- Gradle: LauncherGT 1.286→1.287 (VC288→289); IkonGT 1.81→1.82 (VC82→83).
Launcher v1.288 (VC290) + IkonGT v1.83 (VC84) — ikon XClub
- Dipicu pengguna ("xclub"; sudah dikonfirmasi = XClub Transsion — komunitas
  Infinix/XOS). Artwork ref = ikon resmi app: huruf "X" kristal (panel
  segitiga terpisah) putih di ubin biru cyan (Aptoide icon resmi).
- Glif = siluet X kristal ditelusuri (mask putih di dalam ubin biru; 8 panel
  terpisah, evenOdd; traced contour).
- Paket com.trassion.infinix.xclub (sic, "trassion" — sesuai Google Play,
  AppBrain, chrome-stats; bukan typo). Aktivitas utama belum diverifikasi —
  appfilter .MainActivity + fallback per-paket.
- Gaya GTcon mono: #EBECF0 di lingkaran periwinkle.
- File baru: icons/res/drawable/gt_xclub_art.png & gt_xclub.xml.
- Katalog: "XClub" (83 entri). Preview index.html (igXcl*, setelah XAPK).
  IconPackActivity: "83 ikon".
- Gradle: LauncherGT 1.287→1.288 (VC289→290); IkonGT 1.82→1.83 (VC83→84).
Launcher v1.289 (VC291) + IkonGT v1.84 (VC85) — ikon ZArchiver Pro
- Dipicu pengguna ("zarchiever pro"; dikonfirmasi = ZArchiver Pro /
  ZArchiver Donate — ZDevs). Artwork ref = ikon resmi: huruf "ZA" putih di
  ubin hijau gelap-terang faceted (ZArchiver Pro, 512px).
- Glif = siluet ZA putih ditelusuri (outside-flood-fill untuk sudut ubin
  rounded, mask putih di dalamnya; 2 komponen — Z dan A — traced contour).
- Paket ru.zdevs.zarchiver.pro terverifikasi (Google Play — ZDevs; Softonic
  & 4PDA). Aktivitas utama ru.zdevs.zarchiver.pro.ZArchiver (kelas lengkap
  per analisis maldun) — dinyatakan + fallback per-paket.
- Gaya GTcon mono: #EBECF0 di lingkaran periwinkle.
- File baru: icons/res/drawable/gt_zarchiverpro_art.png & gt_zarchiverpro.xml.
- Katalog: "ZArchiver Pro" (84 entri). Preview index.html (igZa*, setelah XClub).
  IconPackActivity: "84 ikon".
- Gradle: LauncherGT 1.288→1.289 (VC290→291); IkonGT 1.83→1.84 (VC84→85).
Launcher v1.290 (VC292) + IkonGT v1.85 (VC86) — ikon XArena (XOS)
- Dipicu pengguna ("xarena"; dikonfirmasi = XArena gaming bawaan XOS Infinix;
  lampiran IMG_20261215_091305_839.jpg 206×250: ubin gelap berisi 4 bilah
  kipas bercahaya — bilah kiri atas abu, bilah kanan atas cyan, bilah kiri
  bawah perak, bilah kanan bawah gelap memudar membentuk X khas).
- Glif digambar ulang geometris (pilihan setelah traced ref 200px hasilnya
  tidak rapi karena bilah gelap memudar ke latar): 4 kelopak kipas identik
  (r_out 36.5, tip_half 10, base_half 3.4, sapuan shear 0.16 di ujung)
  diputar -135°/-45°/45°/135°, union → contour 32 titik.
- Gaya GTcon mono: #EBECF0 di lingkaran periwinkle.
- Paket TIDAK dipetakan di appfilter: nama paket XArena/Game Space XOS tidak
  dapat diverifikasi dari sumber publik — tidak menebak. Pengguna dapat
  memeriksa Pengaturan → Aplikasi → XArena → Info aplikasi (catat nama paket).
- File baru: icons/res/drawable/gt_xarena_art.png & gt_xarena.xml.
- Katalog: "XArena" (85 entri). Preview index.html (igXar*, setelah ZArchiver Pro).
  IconPackActivity: "85 ikon".
- Gradle: LauncherGT 1.289→1.290 (VC291→292); IkonGT 1.84→1.85 (VC85→86).
Launcher v1.291 (VC293) + IkonGT v1.86 (VC87) — ikon YouTube RVX
- Dipicu pengguna ("youtubervx"; dikonfirmasi = ReVanced/RVX — patched
  YouTube; lampiran IMG_20261215_092557_097.jpg 192×208: ubin hitam berisi
  bar vertikal merah + chevron play putih tebal bersudut membulat — lubang
  tengah segitiga mengarah kanan; bar merah menutupi pangkal chevron).
- Glif = siluet gabungan bar+chevron ditelusuri dari lampiran (mask
  lum>230 di dalam ubin gelap; 1 komponen + lubang segitiga (evenOdd)).
  Gaya GTcon mono: #EBECF0 di lingkaran periwinkle.
- PENTING: RVX memakai paket yang SAMA dengan YouTube (com.google.android.youtube)
  — appfilter TIDAK dapat membedakan; com.google.android.youtube sudah dipetakan
  ke gt_youtube. Tidak ada entri appfilter untuk RVX (tidak menebak/ganda).
  Ikon ini tampil di katalog/preview pack saja.
- File baru: icons/res/drawable/gt_youtubervx_art.png & gt_youtubervx.xml.
- Katalog: "YouTube RVX" (86 entri). Preview index.html (igRvx*, setelah XArena).
  IconPackActivity: "86 ikon".
- Gradle: LauncherGT 1.290→1.291 (VC292→293); IkonGT 1.85→1.86 (VC86→87).
Launcher v1.292 (VC294) — GTboard: mode QWERTY (mode tata letak 2, selain T9)
- Dipicu pengguna (2026-12-16): GTboard punya dua tata letak. T9 (10-key
  retro, bawaan GT-30PRO) TETAP default & tidak berubah perilakunya.
  QWERTY penuh 3 baris 10-9-7 + Shift/⌫/SPASI/Enter + halaman simbol/angka
  (?123), dipilih di Setelan GTboard (chip "Tata letak keyboard" T9|QWERTY;
  di APK berlaku saat keyboard dibuka ulang). Fitur paritas penuh: ketik
  dasar + kamus ID (±31 ribu kata) + voice typing + NAV + gesek atas
  huruf = simbol (glide typing dihapus atas permintaan user).
- Android (app/src/main/res/layout/ime_qwerty.xml BARU; gaya identik
  ime_t9.xml: baki hitam, layar hitam + koin saran 2×3, bezel, tuts ukir
  #EBECF0/#8B94B4):
  * Halaman huruf (default): Q..P / A..L (indent ½ tuts kiri-kanan) /
    Shift Z..M ⌫ (Shift & ⌫ lebar 1,5 tuts). Baris huruf tidak ikut flip
    (tag "letters" dilewati flipHorizontalRows).
  * Halaman simbol (?123): 1..0 / @ # $ % & - + ( ) / / ⌫ " ' ! ? ; : _ ~
    (⌫ lebar 1,5 di baris ketiga). Tombol di kanan layar berganti
    ?123 ↔ ABC.
  * Baris bawah bersama: voice (oranye) + koma + SPASI + titik + NAV + Enter.
  * Layar & chrome (bezel, strip saran, moderail 123/ABC/Sym, panel,
    quick bar) memakai id yang sama dengan ime_t9.xml (dipakai dua-duanya).
  * Tinggi baris (squarifyTray khusus QWERTY): baris layar 54dp, baris tuts
    = (lebar baki/10)+2dp, baris bawah = unit+2dp. Bezel pitch /10 (vs /6
    T9); posisi grille = 5,5·pitch, lubang mic = 9·pitch.
- T9InputMethodService.kt: cabang isQwertyMode() di setiap titik interaksi —
  inflate ime_qwerty; wiring tuts QWERTY (huruf = swipe-typing: jalur tuts
  yang dilewati dikompres & dicocokkan ke kamus sebagai subsequence,
  fraksi cocok ≥ 0,5, panjang path dibatasi kata+6; gagal = toast "Gestur
  tidak dikenali"); saran huruf diambil prefixWords(literal); Shift =
  kapital 1 huruf / 2× = caps lock (ikon panah oranye saat aktif);
  ?123/ABC ganti halaman (toggleDigitMode dirutekan ke toggle halaman);
  voice rail: 123 → halaman simbol, ABC → halaman huruf, Sym → panel Simbol;
  backspace mencancel kandidat gestur (kembali ke mode prefix); render
  saran & commitText diperlakukan sama dengan T9.
- T9Dictionary.kt BARU: prefixWords() (saran awalan, frekuensi kamus,
  scanCap 400), gestureCandidates() (skor subsequence path↔kata / kata↔path,
  ambang 0,5, seri → urutan kamus), compressConsecutive().
- Setelan GTboard (MainActivity.kt + activity_main.xml): kartu "Tata
  letak keyboard" (T9|QWERTY) di atas "Pengaturan keyboard"; pref
  t9_prefs/layout_mode (0=T9 default, 1=QWERTY); toast "berlaku saat
  keyboard dibuka ulang".
- Ikon baru: ic_shift (panah atas ukir), ic_enter (return).
- index.html (pratinjau — cermin): Kelola GTboard → "Tata letak keyboard"
  (chip T9/QWERTY, persist localStorage gt9_layout); keyboard pratinjau
  menampilkan QWERTY 3 baris 10-9-7 + halaman ?123 + baris bawah
  voice/koma/SPASI/titik/NAV/Enter; swipe antar tuts diimplementasikan
  ulang di JS (subsequence + frekuensi) dengan hasil yang sama; strip
  saran, NAV (kursor/pilih/kalimat), voice & moderail berfungsi identik;
  panel Pengaturan → GTboard (mock statis) ikut menampilkan chip yang sama.
- Gradle: LauncherGT 1.291→1.292 (VC293→294). IkonGT tidak berubah.
- BELUM di-verifikasi di perangkat fisik. CI branch arena/f57090c0-
  gt30prolauncher = compiler; rilis rolling "latest".

## Launcher v1.293 (VC295) — GTboard: mode QWERTY jadi layout 40% (tanpa halaman ?123)
Koreksi arah dari v1.292 (masuk atas permintaan "layout-nya berubah menjadi
layout QWERTY seperti keyboard 40%"): halaman angka/simbol TIDAK lagi
terpisah — angkanya diakses lewat lapisan mod Fn, seperti papan 40%
sungguhan (tanpa baris angka & tanpa halaman terpisah).
- ime_qwerty.xml: halaman simbol (?123) DIHAPUS; tombol ?123 di kanan layar
  DIHAPUS (layar membentang penuh); baris 0 tinggal layar (kolom rail
  123/ABC/Sym tetap ada di dalam layar). Baris bawah jadi voice + koma +
  Fn + SPASI (2,2 unit) + titik + NAV + Enter. Tuts huruf tidak berubah.
- Lapisan Fn (T9InputMethodService.kt + preview JS): Fn+Q..P = 1..0,
  Fn+A..L = ! @ # $ % & * ( ), Fn+Z..M = - + / ' " ? :.  Ketuk Fn =
  lapisan aktif untuk 1 tuts berikutnya (lalu padam sendiri); tahan Fn =
  aktif selama ditekan (padam saat dilepas); ketuk Fn saat aktif = mati.
  Shift+Fn diabaikan (caps tetap berlaku untuk huruf). Label tuts huruf
  beralih ke karakter lapisan saat Fn aktif (ikon tuts Fn oranye #F97316).
  Swipe-typing nonaktif selama lapisan Fn (tuts = karakter lapisan).
- voice rail 123 = lapisan Fn aktif; ABC = huruf; Sym = panel Simbol
  (semua simbol 40% tetap ada lewat panel: tahan * = Emoji, 2× * = Simbol).
- Setelan: toggle "T9|QWERTY" tidak berubah (layout_mode).
- index.html: cermin perubahan (tombol Fn oranye saat aktif, ?123 dihapus,
  label tuts berubah saat Fn aktif).
- BELUM di-verifikasi di perangkat fisik. CI branch arena/f57090c0-
  gt30prolauncher; rilis rolling "latest".

## Launcher v1.294 (VC296) — GTboard: QWERTY jadi grid ortholinear 12 kolom (Open36)
Koreksi arah dari v1.293 atas permintaan "layout qwerty seperti pada gambar
(Open36 / papan 40% ortho), disesuaikan dengan desain sekarang".
- ime_qwerty.xml: tuts huruf kini grid sempurna (tanpa stagger), 12 kolom ×
  4 baris, semua tuts 1u; ★ pindah ke kiri atas, ⌫ ke kanan atas:
  Baris 1: ★ Q W E R T Y U I O P ⌫
  Baris 2: Fn A S D F G H J K L , .
  Baris 3: ⇧ Z X C V B N M - : ; '
  Baris 4 (baris bawah): voice(2u, oranye) SPASI(6u) NAV(2u) ⏎(2u)
  Baris 1-3 tag "letters" (tidak ikut flip); baris 4 flip voice↔sisi lain
  pada mode satu tangan/flip. Star face diperkecil ke 28dp, ikon cut/copy/
  paste dilepas dari key (updateStarSelectionStyle toleran terhadap view
  yang hilang). 4 tuts baru: - : ; ' (ketuk langsung commitDirect).
- T9InputMethodService.kt: squarifyKeys QWERTY unit = (baki−12dp)/12 + 2dp;
  bezel pitch /12 (grille 6,0u, lubang mic 10,5u); wiring 4 tuts baca
  langsung. Fn layer, swipe-typing, voice, NAV, moderail tidak berubah.
- index.html: cermin (baris identik, star compact, SPASI 6u, NAV/Enter 2u,
  tuts baca - : ; ', deskripsi Setelan/Kelola diperbarui).
- Tinggi baris kini unit+2dp (±25dp @360dp) — jauh lebih pendek dari
  v1.293 (64dp). RISIKO:  target sentuh kecil; bila terlalu sulit, angka
  unit/2dp di squarifyKeys & tinggi baris XML adalah satu-satunya yang
  perlu dinaikkan.
- LauncherGT 1.293 -> 1.294 (VC295 -> 296). IkonGT tidak berubah.
- BELUM di-verifikasi di perangkat fisik. CI branch arena/f57090c0-
  gt30prolauncher; rilis rolling "latest".

## Launcher v1.295 (VC297) — GTboard: label tuts huruf kecil, besar hanya saat Shift/Caps
Permintaan pengguna 2026-12-16: "label huruf pada keyboard dibuat huruf kecil
saja; menjadi kapital hanya saat memang mengetik huruf besar."
- ime_qwerty.xml: huruf tuts Q..P, A..L, Z..M kini huruf kecil
  (default cocok capsState = 0; size tetap 14sp).
- T9InputMethodService.kt: updateQwertyFnLabels() menampilkan huruf besar
  HANYA saat capsState > 0 (shift 1× / caps lock 2×), kecil bila tidak;
  Fn-layer tetap menampilkan karakter Fn (angka/simbol). Sinkronisasi label
  dipanggil di semua titik perubahan capsState (onStartInputView,
  typeQwertyLetter — reset 1× setelah 1 huruf, typeLetter[T9, no-op],
  insertPunctuation auto-caps, commitWord, cycleShiftTap, toggleCapsLock,
  voice commit/partial/mode-rail, dan setelah setup awal). setTextSize
  17/19sp dibuang — ukuran label seragam 14sp (XML).
- index.html: cermin (label statis kecil; updateQwertyFnLabels() peka
  `caps > 0`; updateHashUI() — dipanggil render() — ikut menyinkronkan
  label tuts, mencakup semua titik perubahan caps).
- T9: label multi-tap ABC/DEF tidak diubah. Fn layer tidak diubah.
- LauncherGT 1.294 -> 1.295 (VC296 -> 297). IkonGT tidak berubah.
- BELUM di-verifikasi di perangkat fisik. CI branch arena/f57090c0-
  gt30prolauncher; rilis rolling "latest".

## Launcher v1.296 (VC298) — GTboard: simbol jadi label sudut tuts + gesek atas; tombol Fn jadi Emoji
Permintaan pengguna 2026-12-16: "label huruf diperkecil lalu ditandai simbol
sudut kanan atas (gesek atas = ketik simbol); fungsi Fn kini menampilkan emoji."
Keputusan (ask_user): peta simbol = peta Fn lama (Q..P = 1..0, A..L =
!@#$%&*(), Z..M = -+/'"?:), simbol diketik via gesek ATAS (vertikal ke atas,
domonasi vertikal > 1.4x horizontal; horizontal tetap swipe-typing), Fn jadi
tombol emoji (ketuk buka/tutup panel emoji), ukuran huruf 11sp + simbol 7sp.
- ime_qwerty.xml: 26 tuts huruf LinearLayout -> FrameLayout; huruf 11sp
  di tengah; label simbol 7sp di sudut kanan atas (statis, tidak ikut caps).
  Tombol eks-Fn (id kbdQwertyFn dipertahankan) kini ikon senyum
  (ic_emoji_face.xml, mono #8B94B4) + contentDescription "Emoji".
- T9InputMethodService.kt: lapisan Fn 40% DIHAPUS total (state
  qwertyFnActive/OneShot, setFn/toggleFn, popup "Fn/ABC", orange tint).
  setupQwertyLetterKey: gesek atas (dy<0 dominan) = performDirectional ->
  qwertyDirectional dir 3 -> insertPunctuation(QWERTY_FN_MAP[huruf]);
  popup menampilkan simbol. Shift gesek atas = caps lock (pengganti bind
  Fn); Shift ketuk = kapital, 2x = caps lock (registerDoubleTap kini
  tersambung di QWERTY — sebelumnya caps lock hanya via T9 HASH).
  Rail voice 123/ABC/Sym di QWERTY: hanya mode dikte (123 = kata bilangan,
  Sym = kata simbol) + Sym tetap toggle panel Simbol; ABC = tutup panel.
  Tombol Emoji = togglePanel(2).
- index.html: cermin (label sudut .gta-sym 7sp, huruf 1.28mm, tombol Fn ->
  senyum SVG -> togglePanel('emoji'), huruf gesek atas = simbol, Fn-layer
  machinery dihapus, rail & teks Setelan disamakan).
- LauncherGT 1.295 -> 1.296 (VC297 -> 298). IkonGT tidak berubah.
- BELUM di-verifikasi di perangkat fisik. CI branch arena/f57090c0-
  gt30prolauncher; rilis rolling "latest".

## GTCal — tombol Hari Ini, label bulan singkat, shadow timbul, anti-duplikat (2026-12-18, v1.312)
- **Tombol "Hari Ini"**: pil `jw_pill_raised_selector` + teks nunito_bold 13sp, ditempatkan di KIRI tombol panah ◀ di baris kepala GTCal (`@+id/calTodayButton`); ketuk = kembali ke bulan berjalan & memilih tanggal hari ini (`goCalToday()` → `buildCalGrid()`).
- **Label bulan disingkat**: pil bulan menampilkan `calMonthShort` (Jan..Des), bukan `calMonthNames` (daftar penuh dihapus); daftar pilih bulan & grid tanggal (aria) tetap nama penuh di pemilih.
- **Shadow tombol & kartu dipertegas + anti-terpotong**: `jw_circle_raised` / `jw_pill_raised` (tombol ◀ ▶, pil bulan/tahun, tombol Hari Ini) kini rim gelap kanan-bawah & highlight kiri-atas lebih pekat + pusat radial putih→#ECEDF2 (kecembungan jelas). Kartu kalender `calCard` elevation 6→9dp, kartu mini Acara/ToDo elevation 3→7dp; `calContentColumn`, `calCard`, `calMiniRow`, kartu mini, dan kontainer agenda diberi `clipChildren="false" clipToPadding="false"` agar bayangan tidak lagi terpotong.
- **Acara Terdekat tanpa duplikat**: `calLoadMonthEvents` (grid/agenda) & `refreshCalUpcoming` (daftar Acara Terdekat) memfilter instance kembar (kunci `judul|begin|end`) yang muncul saat acara yang sama terdaftar di beberapa kalender langganan.
- **Hari Ini juga di cermin web** (index.html): tombol `.cal-today` di kiri ◀, label bulan `GTCAL_MONTHS_SHORT`, shadow `.cal-nav`/`.cal-pill`/`.cal-card`/`.cal-mini-card` dipertegas (radial putih + inset highlight + drop shadow lebih dalam), dedup acara mock.
- LauncherGT 1.311 -> 1.312 (VC313 -> 314). IkonGT tidak berubah.
- BELUM di-verifikasi di perangkat fisik. CI branch arena/f57090c0-gt30prolauncher; rilis rolling "latest".

## GTCal — perapihan jarak tombol kepala (2026-12-18, v1.313)
- Jarak antar-tombol kepala GTCal diseragamkan **8dp** (sebelumnya 12dp & tidak konsisten) — baris menjadi lebih ringkas agar muat di lebar layar kecil; tombol "Hari Ini" padding 17→12dp (teks 12sp), pil bulan/tahun paddingHorizontal 20/18→12dp, label bulan/tahun 15→14sp, chevron pil marginStart 8→6dp, label bawaan pil bulan = "Des".
- Jawaban pertanyaan margin label hari (SEN..MIN): **tidak ada margin** — label membagi lebar kolom via `layout_weight="1"` + `gravity="center"`, kartu kalender tanpa padding horizontal; kartu hanya ber-padding atas 18dp & bawah 16dp. Judul agenda `layout_marginTop` kontainer 14dp, title 13.5sp tanpa margin.
- LauncherGT 1.312 -> 1.313 (VC314 -> 315).

## GTCal — jarak tombol panah & padding label (2026-12-18, v1.314)
- Baris kepala: kolom fleksibel SAMA di kiri pasangan panah dan di kanannya (`Space layout_weight="1"` dua sisi) — jarak `Hari Ini→◀` selalu sama dengan `▶→pil bulan` di lebar layar mana pun; ◀↔▶ tetap 8dp. Pesan pengguna: "sesuaikan jarak 2 tombol panah agar jaraknya dengan tombol hari ini dan tombol bulan sama".
- Kartu kalender: baris label SEN..MIN & grid tanggal (`calDayGrid`) diberi `paddingHorizontal="14dp"` (saran yang disetujui pengguna) — label tidak lagi menempel tepi membulat kartu, tetap rata kolom dengan tanggal; gaya neumorphic dipertahankan.
- Pratinjau (index.html) ikut dicerminkan (dua `.cal-spacer` + padding kartu 14px).
- LauncherGT 1.313 -> 1.314 (VC315 -> 316).

## GTCal — arah cahaya neumorphic dibenarkan (2026-12-18, v1.315)
- Umpan balik pengguna + gambar referensi: dengan sumber cahaya dari kiri-atas, **sisi kiri-atas yang menghadap cahaya harus PUTIH**, bayangan gelap jatuh kanan-bawah. Implementasi lama memakai `android:elevation` → bayangan gelap material **uniform ke semua sisi termasuk kiri-atas** (tidak sesuai arah cahaya).
- Semua latar timbul dibangun ulang jadi layer-list "halo": halo putih kiri-atas (tebal, putih solid + langkah #B3FFFFFF) + halo gelap kanan-bawah (langkah #1F9AA5B1/#2E9AA5B1) + permukaan dengan gradient (radial untuk tombol/lingkaran, linear 45° untuk kartu). `cal_card_bg`, `cal_mini_card_bg`, `jw_circle_raised`, `jw_pill_raised`, `cal_day_today`.
- `android:elevation` DIBUANG dari kartu kalender & kartu mini (tidak ada lagi bayangan material; halo sepenuhnya di dalam batas drawable → tidak bisa terpotong).
- `jw_*_raised_pressed` tetap versi cekungan (inset) — sesuai gaya neumorphic (ditekan = tenggelam).
- Pratinjau (index.html): `.cal-nav`/`.cal-pill`/`.cal-card`/`.cal-mini-card`/`.cal-num(.today)` box-shadow diubah: putih di kiri-atas, gelap di kanan-bawah (bukan bayangan ke segala arah).
- LauncherGT 1.314 -> 1.315 (VC316 -> 317).

## GTCal — tanda hari ini cekung, geser bulan, kartu mini diperpanjang (2026-12-18, v1.316)
- **Tanda hari ini/tanggal terpilih = CEKUNG** (`cal_day_today`): meniru channel cekung tanda alat terpilih di GTclock (`jw_tool_channel`) — gradient vertikal sudut 270°, gelap di atas (#8F97AB→…), terang di bawah (#F5F6FA) — bukan lingkaran timbul lagi. Teks tanggal tetap kontras (#3A3F4A).
- **Geser kartu kalender = pindah bulan**: `GestureDetector` pada `calCard` — fling horizontal >96px, dominan horizontal (>1.5× vertikal), kecepatan >120 — pemanggilan `shiftCalMonth(±1)`; listener mengembalikan false sehingga ketukan tanggal & tombol tetap berfungsi.
- **Kartu mini diperpanjang**: `calMiniRow` dari tinggi tetap 170dp → `height=0dp + layout_weight="1"`; kontainer agenda `layout_weight` 1 → 0.7 (agenda TETAP ada, lebih kecil; persetujuan pengguna). Kartu mini kini memenuhi sisa ruang ke arah bawah seperti area isi GTclock.
- Pratinjau (index.html) ikut dicerminkan (flex 1 / 0.7, today cell cekung).
- LauncherGT 1.315 -> 1.316 (VC317 -> 318). BELUM di-verifikasi di perangkat fisik.

## GTCal — halo gelap konsisten & baris tanggal di atas kalender (2026-12-18, v1.317)
- **Arah cahaya diperketat**: halo gelap "dekat" pada `cal_card_bg`, `cal_mini_card_bg`, `jw_circle_raised`, `jw_pill_raised` sebelumnya ternyata menonjol tipis di sisi KIRI (arah highlight) — kini hanya menonjol kanan-bawah (kiri/atas > 3dp, kanan/bawah < surface). Sudut kiri-atas sepenuhnya halo putih; sudut kanan-bawah sepenuhnya halo gelap — sesuai permintaan pengguna ("untuk drop shadow sudut kanan bawah bukankah gelap?").
- **Baris tanggal dipindah ke ATAS kalender** (permintaan pengguna): `calAgendaTitle` — "Jumat, 18 Desember 2026" (hari, tanggal, bulan, tahun; `EEEE, d MMMM yyyy`) — kini berdiri sendiri di antara baris kepala dan kartu kalender, rata tengah, nunito_bold 13sp, #FF6F747E — meniru `dateText` GTclock di atas wajah jam. Isi TETAP tanggal terpilih (diperbarui di `refreshCalAgenda()`). Blok agenda di bawah tidak punya judul lagi (hanya daftar); margin kartu kalender 18→8dp.
- Pratinjau (index.html) ikut dicerminkan (`.cal-dateline`).
- LauncherGT 1.316 -> 1.317 (VC318 -> 319). BELUM di-verifikasi di perangkat fisik.

## Semua aplikasi bawaan — Shadow 1 dari referensi gambar diterapkan (2026-12-18, v1.318)
- Referensi pengguna (Shadow 1, "Drop Shadow"): halo **putih #FFFFFF offset (-20,-20) blur 28 opacity 100%** di kiri-atas + halo **gelap #0D2750 offset (+20,+20) blur 28 opacity 18%** di kanan-bawah.
- Diterapkan apa adanya (skala lapisan) pada seluruh latar timbul gaya neumorphic yang dipakai modul bawaan: `cal_card_bg`, `cal_mini_card_bg` (GTCal), `jw_circle_raised`, `jw_pill_raised` (tombol/pil GTCal/GTclock/Pengaturan/chip Setelan), `jw_chip` (chip/tab). Tiap halo digambar 3 langkah alpha (#2EFFFFFF/#99FFFFFF/#FFFFFF dan #100D2750/#1C0D2750/#2E0D2750) — pengganti blur karena drawable klasik tidak bisa blur Gaussian; tepi terluar paling transparan.
- Elevasi material TETAP dihapus; sudut kiri-atas murni putih, kanan-bawah murni #0D2750@18%.
- Tombol saat ditekan tetap cekung; tanda "hari ini" di GTCal tetap cekung ala alat terpilih GTclock. Tombol CTA oranye (timer/start/stop) & GTboard keys TIDAK diubah (identitas warna, bukan permukaan neumorphic).
- Pratinjau (index.html): `.cal-card` memakai persis offset 20/blur 28; `.cal-nav`/`.cal-pill`/`.cal-mini-card` skala lebih kecil; seluruh pasangan neumorphic lama (80,86,100/255,255,255 & 139,148,180/255,255,255) diganti `#FFFFFF` kiri-atas + `rgba(13,39,80,.18)` kanan-bawah; chip pemilih bulan/tahun ikut.
- LauncherGT 1.317 -> 1.318 (VC319 -> 320). BELUM di-verifikasi di perangkat fisik.

## Semua aplikasi bawaan — Shadow 1 disamakan dengan resep bayangan IKON (2026-12-18, v1.319)
- Umpan balik pengguna: "Bisa sesuaikan shadow tadi dengan shadow pada ikon aplikasi?"
- Resep ikon (SoftTileView, dipakai bersama :app & :iconpack): fill #EBECF0, bayangan gelap `argb(128,80,86,100)` = #505664 @50% offset +0.45mm blur 0.9mm (BlurMaskFilter NORMAL) + highlight putih `argb(242,255,255)` = #F2FFFFFF @95% offset −0.2mm blur 0.5mm.
- Semua latar timbul neumorphic modul bawaan kini memakai WARNA & kekuatan yang sama: halo gelap langkah #14505664 (8%) / #3D505664 (24%) / #80505664 (50%); halo putih langkah #33FFFFFF / #80FFFFFF / #F2FFFFFF. `cal_card_bg`, `cal_mini_card_bg`, `jw_circle_raised`, `jw_pill_raised`, `jw_chip`.
- Blur Gaussian sejati (BlurMaskFilter) TIDAK dipakai karena drawable klasik tidak bisa blur; diganti 3 langkah alpha (tepi terluar paling transparan). SoftTileView memakai view software-layer + kanvas asli — bila menginginkan blur sejati di kartu/tombol, itu perlu custom view/drawable + LAYER_TYPE_SOFTWARE (belum diminta).
- Pratinjau (index.html): seluruh box-shadow neumorphic memakai rgba(80,86,100,.5) kanan-bawah + #F2FFFFFF kiri-atas.
- LauncherGT 1.318 -> 1.319 (VC320 -> 321). BELUM di-verifikasi di perangkat fisik.

## GTclock — dock alat pindah ke bawah sejajar tombol voice; shortcut "Perintah suara" untuk GT Trigger (2026-12-19, v1.329)
- Permintaan pengguna: (1) "Untuk daftar 4 fitur apakah bisa dipindahkan ke bawah sejajar dengan tombol voice command?" (2) "Apakah tombol voice command bisa diakses dengan gt trigger pada infinix gt30 pro?"
- **Dock alat GTclock (jamToolsPill) dipindah ke bawah** (bukan permintaan eksplisit tetapi ditanyakan sebagai "apakah BISA" — diimplementasikan karena diminta untuk memperbaiki desain):
  - `jamToolsPill` (4 glyph: Jam Dunia / Alarm / Timer / Stopwatch di dalam 1 bingkai toggle identik jendela jam digital) dihapus dari posisi antara wajah jam dan panel alat.
  - `jamClockColumn`: `paddingBottom="28dp"` → **0dp**; sebelum `jamToolsPill` ditambahkan `Space` dengan `weight=1` → pill terdorong ke tepi bawah kolom; `jamToolsPill` diberi `layout_marginBottom="39.4dp"` = **persis margin bawah `moduleVoiceJam`** (tombol voice command) dan tinggi pill 47.25dp = tinggi tombol voice → keduanya sesumbu horizontal (pill rata tengah, tombol voice kanan; sejajar vertikal persis).
  - `knobTranslationFor()` tidak berubah (berbasis `left/width`, agnostik posisi vertikal) — knob tetap sesumbu dengan glyph alat aktif saat pindah alat.
  - Web mirror index.html: `.jam-tools` → `margin-top: auto`, `.jam-wrap` padding-bottom → `calc(6.25mm)` (bottom voice button = 6.25mm) — sejajar persis dengan `.module-voice`.
- **GT Trigger (Infinix GT30 Pro) → perintah suara:**
  - Mencari referensi: GT Trigger GT30 Pro = 2 tombol bahu kapasitatif (sisi kanan), bisa dikustomisasi di XOS lewat **Settings → GT Trigger** (single/double/long-press) — fungsi sistem + **satu slot "shortcut aplikasi pihak ketiga"** (di luar game; di game hanya pemetaan layar L/R via XBOOST/XArena). Tidak ada API publik untuk aplikasi pihak ketiga menerima event mentah GT Trigger; semua pemetaan dilakukan XOS.
  - Solusi: LauncherGT kini mempublikasikan **static shortcut "Perintah suara"** (`res/xml/shortcuts.xml`, meta-data `android.app.shortcuts` di MainActivity, ikon `ic_voice`, id `voice_command`) yang menembak `MainActivity` dengan `EXTRA_START_VOICE="extra_start_voice"` → diproses jalur voice yang sudah ada (`onCreate`/`onNewIntent`: `uiHandler.postDelayed({ if (!voiceActive) onVoiceButtonTapped() }, 350)`).
  - Dengan begini, di **XOS → Settings → GT Trigger**, user dapat memetakan GT Trigger (mis. **double-press**) ke shortcut "Perintah suara — dengarkan & jalankan" (long-press ikon LauncherGT juga menampilkannya). Setelah map: tekan trigger di mana pun → LauncherGT terbuka → langsung mendengar.
  - Keterbatasan yang diketahui: tidak bisa mendeteksi event GT Trigger langsung dari dalam aplikasi; saat di game, trigger hanya memetakan posisi layar; nama menu XOS bisa berbeda (GT Trigger / "GT Trigger shortcuts" / slot shortcut pihak ketiga); bila shortcut tidak muncul di daftar, tombol trigger tetap bisa dilempar ke "buka LauncherGT" (tanpa auto-voice) atau pakai asisten suara bawaan (tahan Home, VoiceInteractionService yang sudah ada).
- index.html: hanya perataan dock (di atas) — tidak ada fitur baru.
- LauncherGT 1.328 -> 1.329 (VC330 -> 331). BELUM di-verifikasi di perangkat fisik (terutama posisi dock vs tombol voice, dan apakah XOS menampilkan static shortcut "Perintah suara" di daftar slot shortcut pihak ketiga GT Trigger).

## GTclock — margin label seragam; GTboard — optimasi performa respons/gesit (2026-12-19, v1.328)
- Permintaan pengguna: "Bisa perbaiki margin label pada semua fitur gtclock?" + "Kenapa terlihat gtboard kurang responsive?" + "Perbaiki semua walaupun nanti file size lebih besar."
- **GTclock — margin & metrik label dirapikan lintas fitur (World Clock, Timer, Alarm, Stopwatch):**
  - Semua TextView dalam blok jamScreen (activity_main.xml, ~31 buah) diberi `android:includeFontPadding="false"` — tinggi baris diukur riil, teks tidak lagi "mengambang".
  - Sejumlah label & kode-built baris menuai masalah yang sama lalu diperbaiki: `jamStopwatchLapsLabel` (PUTARAN) — `layout_marginStart="2dp"` dihapus (panel sudah berpadding 10dp → label rata kiri persis), letterSpacing 0.22 → **0.2** (standar caption launcher); `jamToolPlaceholder` ("Segera hadir") — teks hitam default → `sa_muted` + Nunito Medium; row "Alarm aktif" → Nunito Medium; `PENGULANGAN` — marginTop 4dp → **10dp** (grup caption+hint: caption 10dp/hint 4dp konsisten dengan seksi lain); huruf hari Senin..Minggu di chip alarm — **5sp → 8sp** (sebelumnya nyaris tak terbaca); `jamWorldList` — paddingHorizontal 25dp → **14dp** (selaras inset GTCal/label).
  - Baris dibangun kode (MainActivity.kt): world-clock rows & label GMT/gmt (`minHeight=dp(13)`, `setIncludeFontPadding(false)`), divider dunia — marginStart/End 3dp → **0** (baris sudah inset); baris alarm — waktu & summary diberi includeFontPadding(false); baris lap stopwatch — padding `dp(10),dp(8)` → **`dp(13),dp(9)`** dan bottomMargin 6 → **10dp** (disamakan dengan kartu alarm: satu gaya kartu).
  - Web mirror index.html dicerminkan minimal: `.sw-lapslabel` (margin-left .3mm dihapus; letter-spacing .2em) dan `.jam-world` (padding horizontal 4mm → 2.3mm, selaras 25→14dp). Tidak menyentuh gaya lain.
- **GTboard — akar sebab "kurang responsive" (lag/respons/gesit) dan perbaikannya** (semua titik ditambal, bukan satu patch):
  1. **Kamus fuzzy-scan seluruh fail untuk typo/ koreksi** (T9Dictionary.fuzzyWords/fuzzySignature: Levenshtein atas ~30rb kata/signature tanpa cap) → kini memakai **index bucket per panjang (byWordLen/bySigLen)** + **freqRank** untuk tiebreak: hanya kandidat dengan panjang relevan yang diuji (±5–15% kamus). Tetap akurat, jauh lebih sedikit kerja per keystroke.
  2. **prefixWords / prefixSuggestions full-scan** (QWERTY & T9) → kini lewat **index prefix 1–2 karakter** (`byWordFirst`/`byWordFirst2`/`bySigFirst`/`bySigFirst2`) yang mempertahankan urutan frekuensi kamus; `scanCap=400` tetap.
  3. **user_dict (kata yang dipelajari) tidak ikut terindeks** → `addUserWord()` ikut memasukkan ke semua bucket + freqRank (kata terpelajari tampil di prediksi & fuzzy typo).
  4. **applyUniformSuggestionTextSize()** — loop ukur ulang font 12.5→8sp per refresh (±9 iterasi × 6 slot measureText) → kini **di-memoize** (`lastUniformKey` = kata+lebar sel+caps): tidak ada pengukuran ulang bila strip saran tidak berubah; di-reset saat view baru dibuat.
  5. **Global layout listener yang terus-menerus memicu re-measure** → diubah menjadi **self-removing one-shot** (pass pertama saja).
  6. **updateHashCapsStyle()/updateQwertyLetterLabels()** — findViewById + findFirstTextView (rekursi) & set teks 26 label per ketukan → kini **view di-cache** + **skip bila state caps tidak berubah**.
  7. **Haptics.tap()** membuat Vibrator lookup & VibrationEffect baru SETIAP ketuk (dan `Haptics` dipakai semua tombol) → Vibrator & VibrationEffect **di-cache** (sekali proses; fallback view bila gagal).
  8. **ToneGenerator baru/latensi tone** → tuts pakai **SoundPool + sampel WAV bawaan** (`res/raw/key_click.wav` 2100Hz, `res/raw/key_swipe.wav` 1350Hz — delta pendek, halus): `playTone()` memutar SoundPool bila termuat, fallback ToneGenerator (dibuat sekali) bila tidak; SoundPool dilepas di onDestroy. Ukuran APK hanya +±3.4KB.
  9. **swipeSlopPx()/doubleTapMs()** membaca SharedPreferences pada setiap MOVE/keystroke → kini **di-cache** (invalidate hanya saat pref berubah).
  10. Frekuensi/rancangan: `rankCandidates`, `containsWord` tidak diubah (cukup murah).
- Catatan aset & lisensi: kedua WAV dibuat sintetis di repo (bukan aset pihak ketiga); CC0 secara praktis (produksi sendiri). INDEX.html tidak disentuh untuk hal APK-only (poin 10 di checklist tetap berlaku).
- LauncherGT 1.327 -> 1.328 (VC329 -> 330). BELUM di-verifikasi di perangkat fisik (terutama: nuansa SoundPool/haptik, ukuran teks saran seragam, & latensi ketukan di GTboard).

## Aplikasi bawaan — Pop-up & form seragam gaya neumorphic launcher (2026-12-18, v1.327)
- Permintaan pengguna: desain ulang pop-up dan form di SEMUA aplikasi bawaan agar sesuai gaya neumorphic launcher, termasuk font.
- **Sistem dialog neumorphic** (semua di MainActivity.kt, dipakai lintas modul GTCal/GTclock/Pengaturan/GTcon):
  - `showNeoDialog(title, message?, view?, positiveText?/destructive?/negativeText?/neutralText?/onPositive/onDismiss)` → `android.app.Dialog` transparan + dim 0.45; kartu **timbul Gaussian** (`neoCard()` = RaisedHaloDrawable radius 25dp, putih→#EDEEF3, fallback `jw_card`; software layer), radius 25dp, padding launcher.
  - Font **Nunito** di seluruh dialog (`nunito_bold` judul 17sp #2B2F36 · `nunito_regular` pesan 13.5sp #6F747E, lineSpacing 1.18; pesan >400 char digulir via `neoLongMessage()` dengan teks selectable).
  - Tombol teks: **periwinkle** `#8B94B4` = Batal/netral (Bold) & aksi netral (Medium), **terracotta** `#B5765F` = aksi utama, **merah bata** `#B3402F` = destruktif. Ripple borderless (`dialogButton()`), haptics tetap.
  - `onPositive` mengembalikan Boolean: `false` = dialog tetap terbuka (validasi form), `true`/null = tutup.
  - Field form: `neoEditText()`/`neoFieldBackground()` — inset #E4E6EC, sudut 2.2mm, tanpa garis bawah material, Nunito Regular 15sp #2B2F36, hint #A3A8B2.
  - Daftar pilihan: `neoSingleChoiceList` / `neoMultiChoiceList` (scroll maks ±9 baris) — baris label Nunito + **lingkaran cek terracotta** (terpilih: isi #B5765F + ✓ putih; kosong: outline #C7C8D2), pengganti single/multi choice AlertDialog.
- **Semua AlertDialog material bawaan dihapus** (14×). Yang dikonversi: crash terakhir, kesalahan fatal, hapus template Voice Match, reset ikon kustom, paket ikon (single choice), reset gesture GTedge, allowlist aplikasi GTland (multi choice), aksi gesture GTedge (single choice), Tugas baru, Hapus tugas?, Acara baru, Jadwal Mengajar, pilih bulan GTCal, pilih tahun GTCal.
- **DatePickerDialog/TimePickerDialog** diberi `Theme.NeoDialogPicker` (styles.xml): Nunito Sans, `colorPrimary`/`colorAccent` = terracotta #B5765F, kartu membulat 27dp (`neo_dialog_bg.xml`, putih→#EDEEF3 315°), dim 0.45.
- **Popup aksi aplikasi** (`showAppPopup`, long-press) & **dialog Edit/Ubah nama aplikasi** dinormalkan: kartu GradientDrawable+elevation → `neoCard()` Gaussian (popup radius 14dp); field #E4E6EC via `neoFieldBackground()`; input Nunito Regular.
- Tombol "Ubah" di dialog GTCal: #FF8B909E → #FF8B94B4 (periwinkle launcher).
- Toast tetap memakai Toast sistem (tidak bisa/tidak layak ditembalkan gaya kustom) — di luar scope.
- Pratinjau index.html tidak diubah: dialog tidak pernah ditampilkan di pratinjau web (hanya popup aksi aplikasi yang sudah neumorphic di sana); semua dialog adalah UI APK.
- Section "Pola aplikasi bawaan launcher" mendapat poin 8 (dialog WAJIB pakai sistem ini).
- LauncherGT 1.326 -> 1.327 (VC328 -> 329). BELUM di-verifikasi di perangkat fisik (terutama: RaisedHaloDrawable di dalam Dialog, ScrollView multi-choice, & tema picker di Material.Light.Dialog).

## GTCal — "+ Jadwal Mengajar" (acara berulang mingguan, in-app) (2026-12-18, v1.326)
- Permintaan pengguna (lanjutan v1.325): menambahkan **jadwal mengajar** ke kalender secara in-app, dengan acara **berulang mingguan** (bukan input satu-per-satu).
- Tombol baru **"+ Jadwal Mengajar"** di kartu mini "Acara Terdekat" (di bawah "+ Tambah Acara"); pratinjau index.html ikut dicerminkan (toast "Jadwal mengajar tersimpan (pratinjau)").
- Dialog "Jadwal Mengajar": Mata pelajaran (wajib), Ruang/kelas (opsional → kolom LOCATION), pemilih **Hari** SEN..MIN (chip, multi-pilih, oranye = terpilih), Jam Mulai/Selesai (default 07.00–08.30; selesai harus > mulai), Mulai & Sampai (date picker; default = tanggal terpilih → +6 bulan / satu semester; Sampai otomatis ≥ Mulai), checkbox "Ingatkan 10 menit sebelum" (default aktif).
- Disimpan sebagai **SATU acara berulang** via CalendarContract.Events dengan **RRULE:FREQ=WEEKLY;BYDAY=…;UNTIL=…** (UNTIL dalam UTC sesuai RFC 5545 saat DTSTART memakai TZID lokal; format yyyyMMdd'T'HHmmss'Z'). DTSTART = hari pertama ≥ tanggal Mulai yang cocok dengan hari terpilih (dengan jam mengajar) — mencegah pertemuan pertama jatuh di hari non-mengajar. DTEND = DTSTART + durasi. Ruangan disimpan di LOCATION, deskripsi "Jadwal mengajar".
- Reminder (bila dicentang) ditulis ke CalendarContract.Reminders (METHOD_ALERT, 10 menit) — dibungkus try/catch sendiri sehingga kegagalan reminder tidak menggagalkan acara.
- Toast konfirmasi menyebut **jumlah pertemuan** yang dihitung dari rentang tanggal × hari terpilih.
- Izin tetap memakai alur REQ_WRITE_CALENDAR (diminta hanya saat tombol ditekan): `pendingCalTeach` → dialog terbuka otomatis setelah granted; penolakan → toast + flag direset. READ_CALENDAR tetap untuk tampilan.
- Setelah simpan: grid titik, agenda & Acara Terdekat di-refresh. Acara berulang tampil otomatis lewat query CalendarContract.Instances yang sudah ada (grid, agenda, upcoming) — tidak ada jalur data baru.
- Batasan yang disadari: hari libur/akhir semester TIDAK dikecualikan otomatis (RRULE murni; hapus manual pertemuan libur di kalender) — EXDATE/impor CSV dipertimbangkan terpisah bila dibutuhkan. Kalender tujuan = kalender writable yang sama dengan "+ Tambah Acara" (utama IS_PRIMARY, selain itu VISIBLE pertama) — belum ada pemilih kalender khusus "Mengajar". Lihat section "Pola aplikasi bawaan launcher".
- index.html: tombol "+ Jadwal Mengajar" dicerminkan + wiring toast pratinjau.
- LauncherGT 1.325 -> 1.326 (VC327 -> 328). BELUM di-verifikasi di perangkat fisik (termasuk ekspansi RRULE di Instances pada vendor kalender yang berbeda).

## GTCal — "+ Tambah Acara" LANGSUNG di aplikasi (bukan kalender sistem) (2026-12-18, v1.325)
- Permintaan pengguna: "Tambahkan acara pada kalender bisa langsung tanpa membuka kalender sistem" — dan GTCal dijadikan dasar pola aplikasi bawaan berikutnya.
- Sebelumnya tombol "+ Tambah Acara" memicu ACTION_INSERT ke editor kalender sistem. Kini membuka dialog "Acara baru" di dalam GTCal:
  judul (kapital di awal kalimat), Tanggal (date picker, default = tanggal terpilih), Mulai & Selesai (time picker, default sekarang+1 jam, durasi 1 jam; jam selesai otomatis ≥ mulai+1 jam), checkbox "Sepanjang hari" (menyembunyikan baris jam).
- Disimpan LANGSUNG ke kalender perangkat via ContentResolver ke CalendarContract.Events — memilih kalender yang bisa ditulisi (utama: IS_PRIMARY; selain itu kalender VISIBLE pertama). All-day: DTSTART = UTC midnight + ALL_DAY=1 + EVENT_TIMEZONE=UTC; terjadwal: DTSTART/DTEND lokal + EVENT_TIMEZONE = zona lokal. Setelah simpan: grid titik, agenda & daftar Acara Terdekat di-refresh.
- Izin baru: **WRITE_CALENDAR** (manifest). Diminta hanya saat mengetuk "+ Tambah Acara" (bukan saat startup). Bila ditolak: toast menjelaskan; dialog tidak dibuka. REQ_WRITE_CALENDAR=7707; setelah granted, dialog dibuka otomatis (pendingCalAddEvent).
- Judul kosong → ditolak; jam selesai ≤ mulai → ditolak; kalender non-writable → toast.
- Perubahan sikap desain: fitur inti aplikasi bawaan TIDAK boleh lagi hanya "membuka aplikasi sistem lewat intent" — untuk aksi yang bisa dilakukan in-app, buat in-app flow (konsisten dengan ToDo GTCal yang sudah in-app). ACTION_* tetap dipakai hanya bila tidak bisa in-app (mis. kamera, browser).
- index.html: toast "+ Tambah Acara" diubah menjadi "Acara ditambahkan (pratinjau)".
- LauncherGT 1.324 -> 1.325 (VC326 -> 327). BELUM di-verifikasi di perangkat fisik. READ_CALENDAR tetap dipakai untuk tampilan; WRITE_CALENDAR hanya untuk penulisan acara.

## GTclock — shadow element disamakan dengan squircle ikon (2026-12-18, v1.324)
- Permintaan pengguna: "Samakan juga untuk gtclock."
- Dikonversi ke RaisedHaloDrawable (Gaussian sejati ala SoftTileView):
  - 4 bingkai panel besar: jamWorldList, jamTimerPanel, jamAlarmPanel, jamStopwatchPanel (radius 31.5dp, pad 6dp, gradasi putih→#EDEEF3) — dulu jw_frame 3-langkah alpha palet lama.
  - Chip preset timer (jw_circle, saat tidak terpilih), chip hari alarm (jw_day_off, saat tidak terpilih) — Gaussian round halo pad 5dp.
  - Kartu baris alarm & putaran stopwatch (R.drawable.jw_card, putih + stroke 1dp) — Gaussian radius 21.4dp pad 6dp ala kartu mini GTCal.
- TIDAK diubah (sesuai bahasa desain): chip TERPILIH/aktif tetap cekung (jw_circle_on / jw_day_on + teks oranye), channel cekung (jw_time_channel/jw_tool_channel), tombol CTA oranye, GTboard, wajah jam analog (sudah Gaussian).
- Kode: raisedHaloOrFallback dipakai untuk semua view programatik (fallback jw_* klasik bila gagal); frame XML diganti lewat applyRaisedHalo (fallback jw_frame utuh).
- LauncherGT 1.323 -> 1.324 (VC325 -> 326). BELUM di-verifikasi di perangkat fisik.

## Semua aplikasi bawaan — shadow element = shadow squircle ikon (Gaussian sejati) (2026-12-18, v1.323)
- Permintaan pengguna: "Shadow pada element di aplikasi samakan dengan shadow pada squircle ikon aplikasi."
- Implementasi TANPA DrawableInflater: `RaisedHaloDrawable` hanya dibuat dari KODE (app module) —
  v1.320 gagal di perangkat karena kelas drawable kustom dirujuk dari XML (`Resources$NotFoundException`
  "File res/vX.xml"); sekarang setiap pemasangan dibungkus try/catch — bila gagal, latar v1.319
  (3-langkah alpha) tetap dipakai; crash TIDAK mungkin terjadi dari jalur ini.
- Resep sama persis dengan squircle ikon (SoftTileView): gelap #505664 @50% offset (0,5×blur) blur
  min(0,9mm, 0,62×pad); putih #F2FFFFFF @95% offset (0,4×blur) blur min(0,5mm, 0,55×pad); permukaan
  gradasi 45° putih → #EDEEF3 / #F6F6F9. Blur diperkecil sebanding ruang agar tidak terpotong.
- Diterapkan ke: 14 view di activity_main.xml (calCard pad 9dp, calEventsCard/calTodoCard 6dp,
  pil 21.6dp radius pad 6dp, lingkaran round pad 6dp) + view programatik (pil bulan/tahun, tombol
  alarm/timer/stopwatch). Semua view diberi layerType=software (wajib blur Gaussian).
- Drawable XML dibiarkan utuh (v1.319) sebagai fallback otomatis — tidak dihapus, tidak direferensikan dari kode lagi.
- index.html dicerminkan ulang (box-shadow Gaussian kecil).
- LauncherGT 1.322 -> 1.323 (VC324 -> 325). BELUM di-verifikasi di perangkat fisik.

## Ikon GTCal — lingkaran disamakan dengan ikon GTclock (2026-12-18, v1.322)
- Ketidaksesuaian ikon: lingkaran GTCal penuh ke tepi kanvas (432px, bbox 6..426, gradien VERTIKAL terang-atas → gelap-bawah); ikon GTclock memakai cakram lebih kecil (bbox 36..395, gradien HORIZONTAL gelap kiri → terang kanan (120,129,157)→(160,168,193)) dengan margin transparan ~36px.
- Perbaikan: `ic_sa_cal.png` digambar ulang — cakram persis geometri & gradien GTclock (pad 36.5px dari tepi 432, r≈180, gradien horizontal), glyph kalender dipertahankan bentuknya tapi diskala ×(360/421) (rasio cakram baru) dan diberi bayangan lembut di bawah seperti glyph GTclock. Ukuran berkas tetap 432×432 nodpi.
- Hanya ikon Super App GTCal yang diubah; GTclock tidak disentuh.
- LauncherGT 1.321 -> 1.322 (VC323 -> 324). BELUM di-verifikasi di perangkat fisik.

## Semua aplikasi bawaan — v1.320 GAGAL START (crash) → diperbaiki (2026-12-18, v1.321)
- v1.320 (VC322) crash saat membuka MainActivity: `InflateException` di `activity_main.xml` baris #510
  (ImageView `jamTimerReset`, background `@drawable/jw_pill_raised_selector`) → ditelusuri ke
  `@drawable/jw_pill_raised` = `<com.gt30pro.launcher.RaisedHaloDrawable>` (drawable kustom). Framework
  gagal memuat drawable kustom (muncul sebagai `Resources$NotFoundException` "File res/vX.xml from
  drawable resource ID"; penyebab detail berada di bawah lipatan dialog "Terjadi kesalahan" yang tidak
  terlihat utuh). Semua selector yang mengarah ke drawable kustom ikut gagal → crash saat start.
- Perbaikan v1.321: **custom drawable DIBATI seluruhnya** — kembali ke latar drawable klasik v1.319
  (3-langkah alpha Shadow 1 ala resep ikon, kondisi yang SUDAH TERBUKTI jalan di perangkat pengguna),
  `RaisedHaloDrawable.kt` & `values/attrs.xml` dihapus, `layerType="software"` dicabut dari layout & kode.
- **Bug swipe modul bawaan menggeser Super App TETAP DIPERBAIKI** (independen dari drawable):
  `HorizontalPagerView.gestureEnabled=false` selama Jam/GTCal/GTcon/Pengaturan terbuka
  (`syncPagerGestureEnabled()` dipanggil di semua jalur buka/tutup modul).
- Pelajaran: jangan mengganti latar view yang dipakai layout inti dengan drawable kustom tanpa uji
  perangkat — CI hanya kompilasi. Bila blur Gaussian sejati di kartu/tombol benar-benar diinginkan lagi,
  lakukan bertahap (satu drawable + satu view uji) dengan verifikasi perangkat sebelum dilempar ke semua permukaan.
- index.html dikembalikan ke cermin v1.319.
- LauncherGT 1.320 -> 1.321 (VC322 -> 323). BELUM di-verifikasi di perangkat fisik.

## Semua aplikasi bawaan — blur Gaussian sejati (seperti IKON) & perbaikan swipe modul (2026-12-18, v1.320, CRASH saat start — lihat v1.321)
- Umpan balik pengguna: "Masih belum sama." — 3-langkah alpha di drawable klasik memang tidak bisa meniru blur Gaussian ikon.
- **Latar timbul kini memakai blur Gaussian SEJATI**: drawable kustom `RaisedHaloDrawable` (`app/src/main/java/com/gt30pro/launcher/RaisedHaloDrawable.kt`)
  menggambar bayangan diagonal dengan `BlurMaskFilter` NORMAL persis seperti `SoftTileView` — gelap kanan-bawah `#505664 @50%`
  (offset 0,5× radius blur), putih ke kiri-atas `#F2FFFFFF @95%` (offset 0,4× radius blur), permukaan gradasi 45° #FFFFFF → #F6F6F9/#EDEEF3/#F0F1F6.
  Radius blur mengikuti ruang (`raisedPad`): memakai resep ikon utuh (blur .9mm, offset .45mm; putih blur .5mm/offset .2mm) bila ruang cukup —
  kartu kalender (pad 9dp) mendapat resep ikon penuh — diperkecil sebanding untuk tombol/pil/chip (pad 5–6dp) agar tidak terpotong bounds view.
  Semua view pemakai latar ini diberi `android:layerType="software"` (drawable butuh software rendering).
- `cal_card_bg`, `cal_mini_card_bg`, `jw_circle_raised`, `jw_pill_raised`, `jw_chip` kini `RaisedHaloDrawable` (radius & fill dipertahankan).
  Drawable klasik lama dihapus isinya (diganti penuh); `jw_*_raised_pressed` tidak diubah.
- **Bug: swipe di aplikasi bawaan menggeser halaman Super App — DIPERBAIKI.** Penyebab: halaman modul (Jam/GTCal/GTcon/Pengaturan)
  adalah overlay transparan terhad sentuhan di area kosong — aliran sentuh yang tidak dikonsumsi modul jatuh ke cabang paling bawah
  (pager `superAppPager`), sehingga swipe horizontal di dalam modul flip halaman Super App. Perbaikan: `HorizontalPagerView` kini
  punya `gestureEnabled` (default true); `onInterceptTouchEvent`/`onTouchEvent` mengembalikan false bila nonaktif, dan
  `syncPagerGestureEnabled()` mem-nonaktifkan pager selama salah satu modul bawaan terbuka (dibuka/ditutup di semua jalur
  openJam/closeJam/openCal/closeCal/openIconsApp/closeIconsApp/openSettings/closeSettings). Swipe-bawah tutup modul tetap bekerja
  (listener root menangani).
- Pratinjau (index.html): seluruh box-shadow neumorphic diubah ke blur kecil sejati ala resep ikon (mis. kartu `-1.3px -1.3px 3.2px rgba(255,255,255,.95) + 2.9px 2.9px 5.7px rgba(80,86,100,.5)`).
- LauncherGT 1.319 -> 1.320 (VC321 -> 322). BELUM di-verifikasi di perangkat fisik.

## GTCal — kartu mini "Acara Terdekat" & "ToDo" (2026-12-18, diminta pengguna)
- Dua kartu putih kecil berdampingan HORIZONTAL tepat di bawah kartu kalender (keputusan pengguna: 2 kolom; referensi gambar = kartu Upcoming Events + ToDo List). Agenda tanggal terpilih TETAP ada di bawahnya (tidak dihapus).
- **Acara Terdekat**: dari `CalendarContract.Instances` (read-only, permission READ_CALENDAR yang sama; bila izin belum diberikan menampilkan tombol "Berikan izin Kalender"). Rentang: 7 hari (label "Minggu Ini") ↔ 30 hari ("Bulan Ini"), ketuk label untuk berganti. Maks. 8 baris; baris = dot warna kalender + meta ("Hari ini/Besok/Jum 19 Des · jam–jam / Sepanjang hari") + judul. Tombol **"+ Tambah Acara"** membuka editor kalender SISTEM via `Intent(ACTION_INSERT)` ke `CalendarContract.Events` (launcher tidak pernah menulis langsung ke kalender); bila tak ada aplikasi kalender → toast.
- **ToDo**: LOKAL di perangkat — `filesDir/todo.json` (JSON array, maks. 200 item, judul maks. 120 char). Panjang-tekan baris = hapus (dialog konfirmasi). Ketuk baris/checkbox = toggle selesai (coret + abu). Filter "Aktif" ↔ "Semua" (ketuk label). "+ Tambah Tugas" = dialog input (AlertDialog + EditText, kapital di awal kalimat). Tidak ada akun/internet/sync.
- ToDo sengaja TANPA tanggal jatuh tempo (lingkup sederhana; "Hari Ini" tidak diterapkan — gantinya filter Aktif/Semua).
- Pratinjau (index.html): kartu mini ikut dicerminkan dengan data mock (3 acara contoh + 3 tugas contoh); hapus tugas di preview lewat tombol × (preview saja; APK = ketuk lama), tambah acara di preview = toast "Membuka editor kalender…".
- Verifikasi: bracket-balance Kotlin OK, XML valid, JS/HTML parse OK; BELUM build/uji perangkat.

## Aplikasi bawaan — GTCal (kalender) — modul bawaan LauncherGT
- Permintaan pengguna: aplikasi kalender bernama **GTCal**, gaya gambar referensi (kartu putih membulat di latar #EBECF0, chevron `<` `>` lingkaran raised, pil bulan + pil tahun seperti gambar), nama mengikuti konvensi GT*.
- Keputusan desain (tanya jawab langsung):
  - **Modul bawaan di APK LauncherGT** (seperti GTclock/GTcon) — bukan APK terpisah. Tile "GTCal" di Super App + perintah suara "buka GTCal"/"buka kalender".
  - **Baca kalender sistem** (CalendarContract.Instances, read-only, izin runtime READ_CALENDAR; tidak pernah menulis). Titik oranye di bawah tanggal = ada acara; ketuk tanggal = panel agenda (waktu + judul + nama kalender; semua-hari = "Sepanjang hari"; warna meta = warna kalender). Tanpa izin: blok izin + tombol "Berikan izin Kalender" (acara tidak tampil, kalender tetap bisa dipakai).
  - **Minggu dimulai Senin**; kolom MIN berwarna merah (#D64545), begitu juga **tanggal merah libur nasional & cuti bersama** (aset `holidays_id.json`, sumber SKB 3 Menteri 2026 & 2027; nama libur ikut tampil di agenda sebagai "LIBUR NASIONAL"/"CUTI BERSAMA"). Tanggal di luar bulan tampil abu (libur: merah pudar).
  - **Geser kiri/kanan di kartu** = ganti bulan (ketukan sel tanggal tetap berfungsi).
  - Gaya mengikuti gambar referensi (penyesuaian 2026-12-17): kartu putih radius 30dp tanpa stroke (bayangan elevation), chevron prev/next tipis #3A3F4A dalam lingkaran raised, weekday abu #A3A4AE (MIN merah tetap), angka slate #3A3F4A, hari di luar bulan #C9CAD4, **tanggal terpilih & hari ini = lingkaran putih raised neumorphism (cincin oranye dihapus)**, titik acara diwarnai warna kalender acara pertama hari itu (fallback #F97316). Grid tetap SEN..MIN (Senin pertama) sesuai keputusan awal.
  - Navigasi: pil bulan & pil tahun membuka daftar (dialog); tanggal terpilih ikut pindah bulan (di-clamp) saat geser bulan.
- Margin samping: konten GTCal & GTclock = 24dp dari tepi layar (disamakan, diminta pengguna).
- Posisi elemen teratas: baris chevron + pil bulan/tahun dimulai DI BAWAH punch-hole kamera — jarak minimal = tepi bawah DisplayCutout + 24dp (dibaca dari `rootWindowInsets.displayCutout`, fallback ke rumus anchor GTclock bila cutout tidak terbaca; dihitung runtime di `positionCalTop()`).
- Kelengkapan: tile Super App "GTCal" (ikon `ic_sa_cal.png` — lingkaran periwinkle + glif kalender putih ala ikon GTclock/GTcon), mode tahan-ikon GTcon TIDAK berubah, voice "buka GTCal"/"kalender"/"calendar" + alias pencarian suara. Urutan Super App APK: GTclock lalu GTCal (chip saran pencarian ikut otomatis dari data-name).
- Catatan teknik: rute buka/tutup memakai pola `openJam()/closeJam()` (animasi geser+fade, `translationY`), integrasi back/swipe-up/goHomeFromAnywhere/globalBackCommand ikut; `moduleVoiceCal` sejajar tombol voice modul lain; `recordAppOpen("cal")`.
- Belum diverifikasi di perangkat; perilaku izin kalender (denial/permanent denial) belum diuji — bila ditolak permanen, tombol izin mengarah ke requestPermissions (mungkin perlu ACTION_APPLICATION_DETAILS_SETTINGS).

## Pola aplikasi bawaan launcher (dasar untuk aplikasi berikutnya) — 2026-12-18
Checklist konsisten yang dipakai GTCal/GTclock dan HARUS diikuti aplikasi bawaan berikutnya:
1. Modul bawaan = overlay penuh (FrameLayout `xxxScreen`, background #EBECF0, visibility gone) di atas `superAppPager`; dibuka lewat pattern `openX()/closeX()` (translationY+alpha, `DecelerateInterpolator`), `recordAppOpen("key")`, tile di Super App (ikon PNG 432×432, cakram 360px ala GTclock/GTCal, gradien horizontal gelap-kiri→terang-kanan).
2. `syncPagerGestureEnabled()` saat modul terbuka/tutup (pager tidak boleh mencuri swipe di dalam modul); swipe-bawah menutup modul (installSwipeGestures menangani); `goHomeFromAnywhere()` & `globalBackCommand()` menutup semua modul; `handleBackPressed` ikut.
3. Permukaan timbul pakai gaya IKON (squircle SoftTileView): Gaussian sejati via `RaisedHaloDrawable` (gelap #505664@50% kanan-bawah, putih #F2FFFFFF@95% kiri-atas, offset 0,5/0,4×blur, blur diskala ruang), dipasang lewat kode (`applyRaisedHalo`/`raisedHaloOrFallback`) + `layerType=software`; **jangan** rujuk kelas drawable kustom dari XML (crash v1.320). Terpilih/aktif = CEKUNG + oranye; CTA utama = oranye; shadow = diagonal kiri-atas→kanan-bawah (bukan uniform).
4. Fitur inti in-app (hindari ACTION_* ke aplikasi sistem): contoh acuan = ToDo GTCal & "+ Tambah Acara" (dialog in-app, ContentResolver). ACTION_* hanya bila terpaksa.
5. Ikon tile Super App & pratinjau web (index.html) ikut di-mirror saat aset berubah; DESIGN.md wajib di-update tiap perubahan; versionCode+1 tiap rilis; commit → push → CI → `gh release view latest` (rilis = `latest`).
6. Kalender: READ_CALENDAR read-only untuk tampilan; WRITE_CALENDAR hanya saat pengguna eksplisit menambah acara.
7. Belum ada verifikasi perangkat fisik — setiap rilis diperbaiki lewat masukan pengguna; jaga perubahan kecil & terukur.
8. Pop-up & form WAJIB memakai sistem dialog neumorphic (v1.327): `showNeoDialog` (kartu Gaussian `neoCard()` + Nunito + tombol periwinkle `#8B94B4` / terracotta `#B5765F`; destruktif `#B3402F`), field inset `neoEditText()`/`neoFieldBackground()`, daftar pilihan `neoSingleChoiceList`/`neoMultiChoiceList`, DatePicker/TimePicker diberi tema `Theme.NeoDialogPicker`. JANGAN pakai `AlertDialog` material bawaan.
