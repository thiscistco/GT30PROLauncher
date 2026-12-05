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
animasi, dan aturan suara seperti Super App (tombol suara dengan bingkai kapsul dekoratif, silang cembung). Tombol dapat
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

## Panel review mendatar

Kontrol review hanya dua tombol: **batal dan setuju**. Keduanya memakai ikon
lingkaran seperti mata robot; merah gelap untuk batal dan hijau gelap untuk
setuju. Centang hijau menempati posisi dan ukuran tombol suara; silang merah
menjadi bayangan lintas pusat layar sehingga jarak sisi kirinya ke sisi kiri
layar sama dengan jarak sisi kanan centang ke sisi kanan layar. Urutan kiri dan
kanan mengikuti posisi tombol suara. Tinggi bingkai mata dipulihkan seperti
semula. Bingkai
mulut dekoratif berada di bagian bawah bingkai mata dengan sisi bawah 2,5 mm
model di atas sisi bawah bingkai mata, bukan di antara tombol. Garis merah
diganti dengan bingkai switch kecil hitam di dalam bingkai mulut. Mulut mengikuti
pembukaan teks dan tidak bisa diklik; bingkainya mengikuti gaya switch dan warna
aplikasi. Mata berkedip saat diam tanpa mengubah tombol atau area
sentuh, dan kedipan dinonaktifkan saat animasi sistem dikurangi. Label
aksesibilitas dan fungsi masing-masing tetap ada. Bingkai hitam penampung teks
bertambah tinggi mengikuti panjang perintah atau jawaban; mulut
kecil tetap berada di dalam bingkai mata. Voice typing, editor manual, dan chatbot telah
dihapus; tombol untuk sementara hanya menjalankan voice command. Bingkai panel
teks dihapus; teks tampil di dalam bingkai hitam mulut pada sisi dalam bingkai
mata dan bertambah tinggi mengikuti isi.
Centang mula-mula menutupi tombol suara dan silang menutupi centang. Centang
kemudian tetap pada posisi tombol suara, sedangkan silang bergerak ke posisi
cerminnya. Bingkai dekoratif melebar mengikuti kedua tombol. Jika tombol suara
berada tepat di tengah horizontal, posisi cermin berimpit; silang dipisahkan
secara vertikal agar tetap terlihat tanpa mengubah jarak sisi layar. Setelah
keduanya berada pada posisi akhir, panel teks membuka ke sisi dalam: ke atas
saat bingkai mata berada di tepi bawah, atau ke bawah saat bingkai mata berada
di tepi atas. Bingkai mata dan kedua kontrol tidak ikut terangkat ketika teks
muncul. Label bawaan dihapus, namun hasil pengenalan tetap ditampilkan. Saat
ditutup, mikrofon berhenti segera, panel teks menyusut dulu, kemudian kontrol
kembali ke titik awal. Posisi akhir silang dan centang memenuhi jarak sisi layar
yang sama; keduanya tidak terangkat saat teks membuka. Jarak bidang tombol ke
sisi kiri/kanan bingkai sama dengan jarak bidang tombol ke sisi atas dan bawah
bingkai. Garis tepi tipis tambahan di batas bingkai mata dihapus. Tombol suara
memakai bingkai dekoratif berbentuk bulat mengikuti tombol, sedikit lebih besar
dari bidang tombol dan tetap di dalam area sentuh, dengan ikon di tengah saat
panel tertutup; bingkai ini dekoratif dan tidak menunjukkan status mikrofon.
Bingkai mata mengikuti batas kedua kontrol, bukan lagi margin 5 mm model dari
viewport. Mulut hitam dan teks di dalamnya memakai jarak 2,5 mm model dari sisi
kiri dan kanan. Ketika ruang di atas tidak cukup, isi teks berada di bawah
kontrol dan kontrol tetap di bagian atas agar tidak keluar layar. Animasi panel
teks membuka ke sisi dalam bingkai mata, bukan mengangkat bingkai mata.
Pengaturan kurangi animasi menampilkan keadaan akhir secara langsung. Centang
dinonaktifkan sementara kontrol masih bertumpuk, sehingga sentuhan awal tidak
mengirim perintah secara tidak sengaja. Kontrol dan teks tetap memerlukan uji
perangkat nyata, termasuk overlay, keyboard, rotasi, dan TalkBack.

Maskot dihapus dari tampilan dan aset aplikasi, menunggu desain ulang. Konsep
lama tetap disimpan di direktori `concepts/robot-head/` sebagai arsip.
