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

## Instalasi di perangkat uji
Setiap build CI memakai debug keystore baru → beda signature. Untuk
memasang versi baru harus **uninstall versi lama dulu**.
