# Rencana penyatuan dan pemindahan tombol suara

**Status: sebagian diimplementasikan.** Gestur ketuk, ketuk-tahan-seret,
posisi tersimpan, alternatif aksesibilitas, panel yang membuka ke arah dalam,
dan animasi baru telah dihubungkan di preview dan kode Android launcher.
Bidang teks sedikit lebih tinggi dan lebih lebar daripada panel suara agar seluruh tombol berada di dalam bidang, dengan bayangan dalam bercorak cekung pada tema terang maupun gelap. Jarak tepi luar bidang teks ke tombol sama dengan jarak tepi vertikal terdekat ke centang, dengan pencerminan dan penyesuaian dekat tepi layar;
setelah panel selesai terbuka, teks melebar ke kiri (atau ke kanan jika tombol
berada di tepi kiri). Saat silang ditekan, mikrofon berhenti seketika, bidang teks menyempit, lalu panel suara kembali menyempit ke tombol. Teks panjang bergulir dalam bidang yang tingginya tetap.
Preview juga menyediakan tombol pada editor Game dan saat menggambar jalur.
Pengujian browser dan logika murni tersedia, tetapi gestur, lifecycle, perizinan,
dan tampilan Android belum diuji pada perangkat atau emulator. Overlay lintas aplikasi dan alur izinnya telah diimplementasikan, tetapi belum diuji di perangkat.

Acuan pengguna: semua halaman launcher dan aplikasi perangkat memakai tampilan,
animasi, dan aturan suara seperti Super App (tombol cembung tanpa underlay cekung). Tombol dapat
menempel pada keempat tepi dengan margin seperti acuan saat ini; posisi dipilih
dengan ketuk, ketuk lagi dan tahan, lalu seret. Ketuk dan tahan biasa tetap
berfungsi. Ketuk tunggal harus menunggu batas waktu ketuk kedua sebelum
mengaktifkan suara, sehingga gestur pemindahan tidak menyalakan mikrofon tanpa
sengaja. Pertahankan umpan balik aksesibel dan alternatif bagi pengguna yang
tidak dapat melakukan gestur tersebut.

`VoiceMoveGesture` memodelkan penundaan ketuk, tahan biasa, awal dan akhir seret,
pembatalan, dan pergerakan sebelum ambang. `VoiceEdgePosition` menghitung posisi
konsentris, margin horizontal/vertikal, tepi terdekat, dan fraksi posisi untuk
perubahan ukuran viewport; preferensi disimpan hanya saat seret selesai.
`tests/test-voice-move-logic.sh`, `tests/test-voice-review-layout.sh`, dan
`tests/preview-voice-move-browser.mjs` menguji logika dan preview.

Overlay Android dinyalakan secara eksplisit di Setelan setelah izin
`SYSTEM_ALERT_WINDOW` dan notifikasi diberikan. Service foreground khusus
overlay hanya menampilkan tombol, tidak mengakses mikrofon, tidak dimulai ulang
otomatis dan memiliki tindakan notifikasi untuk menyembunyikannya. Activity
transparan sementara menampilkan review suara di atas aplikasi lain; ia tidak
membaca layar atau menulis ke kolom aplikasi lain. Mikrofon baru dimulai setelah
interaksi pengguna, persetujuan, izin dan activity berada di depan. Penutupan,
kehilangan fokus, layar mati dan pencabutan izin ditangani secara defensif.
Tombol mengikuti ukuran dan posisi tersimpan yang sama dan disembunyikan ketika
launcher berada di depan atau perangkat terkunci. Preview tidak dapat tampil di
atas aplikasi lain.

Yang masih harus dikerjakan: verifikasi Android di perangkat nyata, termasuk
gesture tahan dan navigasi, pengaturan/pencabutan izin, notifikasi, TalkBack,
keyboard, perubahan ukuran layar, animasi, batasan peluncuran activity dan layar
terkunci. Android atau aplikasi tertentu dapat membatasi overlay; jangan
menjanjikan tampil mutlak di semua layar. Dikte lintas aplikasi tidak tersedia.

## Kemunculan maskot

Setelah panel teks terbuka, maskot muncul melalui area terpotong di luar panel:
dari arah tepi panel lalu melewati posisi akhirnya sedikit dan kembali, tanpa
kepala bergoyang. Jika ruang di atas tidak cukup dan maskot ditempatkan di
bawah, arah kemunculan dicerminkan agar tetap berasal dari tepi panel.
Bayangan tetap di bawahnya dan muncul bertahap. Menutup panel membatalkan
animasi; pengaturan kurangi animasi menampilkan maskot langsung. Ini masih aset
2D, bukan model atau animasi 3D sungguhan, dan perlu diuji di Android nyata.

Susunan tombol review masih vertikal: perubahan centang bergeser ke kiri,
kontrol mendatar, dan panel teks naik dari bawah **belum diimplementasikan**.
