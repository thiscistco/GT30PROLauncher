# Panel wajah, perintah dan output suara

Tombol silang merah dan centang hijau tetap menjadi mata di dalam bingkai mata
yang tingginya dipulihkan seperti semula. Mulut kecil berada di bagian bawah
bingkai mata: sisi bawah bingkai mulut tepat 2,5 mm model di atas sisi bawah
bingkai mata. Centang hijau menempati posisi dan ukuran tombol suara, lalu
menjadi acuan tombol merah: sisi kiri tombol merah berjarak dari sisi kiri layar
sejauh sisi kanan tombol hijau dari sisi kanan layar. Bingkai mata mengikuti
kedua tombol, bukan lagi posisi tetap 5 mm model dari layar. Jarak bidang tombol
ke sisi kiri/kanan bingkai sama dengan jarak bidang tombol ke sisi atas dan
bawah bingkai. Jika tombol suara tepat di tengah horizontal, tombol merah
dipisahkan secara vertikal agar tidak bertumpuk dan ketentuan jarak sisi layar
tetap berlaku. Garis tepi tipis tambahan di batas bingkai mata dihapus. Mulut
hitam dan teks di dalamnya memakai jarak 2,5 mm model dari sisi kiri dan kanan
layar. Pada sisi dalam bingkai mata,
bingkai hitam mulut melebar menjadi tempat teks; bibir dan lubang hitamnya
tetap mengikuti tema. Untuk sementara tombol suara hanya menjalankan **voice
command**. Voice typing akan dibuat sebagai aplikasi keyboard di Super App;
aplikasi keyboard, penyuntingan manual di mulut, dan chatbot tidak tersedia di
launcher ini.

Hasil pengenalan perintah dan jawaban tampil di dalam bingkai hitam mulut,
bukan di panel berbingkai terpisah. Bingkai panel teks dihapus; teks tetap
hanya baca dan berada di dalam lubang hitam mulut. Mulut kecil tetap menampilkan
gerakan dan ekspresi, sementara bingkai hitam pada sisi dalam bingkai mata
menampung teks. Bingkai mata tidak bergeser ketika teks muncul: mulut hitam
membuka ke atas bila bingkai mata berada di tepi bawah, dan ke bawah bila
bingkai mata berada di tepi atas. Input dibatasi 1.500 karakter dan dapat
digulir; tidak ada editor teks manual. Hasil final diproses otomatis setelah 5
detik tanpa pembatalan. Centang atau ucapan terpisah “setuju” mempercepat persetujuan,
sedangkan “batal” atau tombol merah membatalkan. Jika pengenalan masih parsial
atau fokus tidak valid, perintah tidak dijalankan. Ucapan yang tidak cocok
dengan perintah ditolak dengan pesan, bukan dialihkan ke mode lain.

Ketukan di luar panel teks dan kedua tombol mata membatalkan seluruh sesi seperti
mata merah: perintah tidak dijalankan, pengenalan/TTS berhenti, dan jawaban
tertutup. Ketukan tidak diteruskan ke kontrol di belakang panel. Geser di luar
tidak dianggap ketukan; selama panel aktif, gestur di area luar tidak diteruskan
ke halaman di belakangnya.

Bingkai hitam penampung teks bertambah tinggi saat teks bertambah; teks yang
melampaui viewport dapat digulir. Mulut kecil tidak membesar mengikuti panjang
teks dan tetap berada di dalam bingkai mata. Pada layar kecil, tinggi bingkai
hitam dan ruang baca mengikuti viewport. Teks masukan berwarna putih tebal; jawaban berwarna
merah terang tebal yang tetap terbaca di atas hitam, dengan warna mata merah yang tidak berubah. Bidang di antara bingkai luar dan bingkai dalam adalah
bibir, sedangkan bagian dalam bingkai hitam adalah lubang mulut. Bingkai luar
mengikuti bentuk bibir sebagai satu grup, berjarak 2,5 mm model dari bingkai
dalam bila ruang cukup.

Saat panel aktif tanpa interaksi, mulut menguap mengikuti U–O–A–O–U, dengan A
dibuka penuh dan ditahan sebentar, lalu kembali ke idle. Setelahnya kedua mata
berkedip tiga kali; lengkungan ekspresi sementara kembali setelahnya. Awal
menguap berulang setiap 10 detik. Sentuhan, tombol, suara yang terdeteksi, input,
atau output suara membatalkan animasi dan mengulang jeda. Pengurangan gerakan
menonaktifkan animasi menguap dan kedipan. Gerak bicara memakai perkiraan suku
kata dari ejaan: setiap kelompok vokal menghasilkan satu gerakan dan jeda
menutup mulut. Pemisahan ini heuristik, tidak selalu sesuai pelafalan; angka,
singkatan dan istilah asing dapat berbeda dari suara TTS.

Output suara dapat dimatikan di Setelan; default aktif. Salam “Halo bos, siap
menjalankan perintah” dimulai setelah panel terbuka, dan pengenalan baru dimulai
setelah salam selesai atau fallback/timeout. Suara yang dipilih harus dilaporkan
sebagai Indonesia, offline, dan terpasang oleh mesin TTS. Mesin TTS adalah
komponen Android yang harus dipercaya; jika suara tidak tersedia, salam
dilewati. Label salam tidak ditampilkan di panel. Output dihentikan saat layar
tidak aktif/terkunci; ringkasan kalender tetap berupa teks saat output
dimatikan.

Di preview, buka **Simulasi gerakan mulut** di dekat zoom untuk melihat menguap,
bicara dengan contoh kata yang dapat diubah, contoh bentuk suku kata, atau tombol
bentuk acuan A/O/E/L-N/W-R/T-S/U-Q/M-B-P/F-V tanpa mikrofon atau TTS. Tombol
Tutup menghentikan simulasi; perpindahan halaman dan penutupan panel juga
membersihkannya. Jika pengurangan gerakan aktif, bentuk ditampilkan diam.
Simulasi menggantikan panel suara yang sedang terbuka, bukan sesi pengenalan
sungguhan.

Ekspresi lengkung dibuat dari bentuk kedua bingkai mulut, tanpa garis atau
elemen pink di dalam switch hitam; senang/sayang melengkung naik di ujung,
sedih/kesal/takut/merasa bersalah melengkung turun di ujung; tertawa bahagia
melengkung naik, dan bingung membentuk zigzag atas-bawah pada kedua bingkai.
Pada ekspresi diam ukuran kedua bingkai mengikuti idle, termasuk terkejut/heran;
mata membedakan ekspresinya. Bentuk M memakai ukuran idle semula; bentuk lain
merupakan penyederhanaan referensi tanpa gigi/lidah pink.

Ekspresi mata dan mulut terinspirasi gambar referensi, bukan salinan persis:
netral, senang, tertawa bahagia, sedih, merasa bersalah, terkejut, sayang, kesal,
bingung, heran dan takut. Mata bingung berupa spiral, mata tertawa menyipit, dan
mata merasa bersalah bergambar air mata. Kata tertawa dan bahagia bersamaan
diperlakukan sebagai tertawa; emosi lain yang bercampur tetap netral. Ketiga
ekspresi baru memberi gerakan mata singkat saat berubah, dihentikan saat panel
ditutup atau pengurangan gerakan aktif. Warna mata merah dan hijau, area
sentuh, fungsi serta label tombol tetap sama. Jawaban suara memakai pencocokan
kata sederhana lokal pada teks jawaban; tanpa petunjuk, atau bila terdapat
negasi/emosi campuran, tampil netral. Ini bukan pemahaman suasana atau deteksi
emosi pengguna dan bisa salah; teks perintah pengguna tidak dipakai untuk
menyimpulkan emosi. Tidak ada pemanggilan jaringan tambahan atau penyimpanan
untuk fitur ini.

Saat pengguna berbicara, jika penyedia SpeechRecognizer mengirim buffer PCM,
pitch diperkirakan secara lokal dari periode sinyal. Tinggi-rendahnya relatif
terhadap nada bersuara pertama dalam satu ucapan (laju sampel tidak diberikan
oleh API), sehingga **bukan pengukuran frekuensi Hz absolut**. Nada lebih tinggi
menambah kerapatan dan kecepatan gelombang; RMS tetap hanya untuk ikon mikrofon,
bukan untuk mengukur nada. Tidak semua penyedia mengirim buffer: jika tidak ada
buffer atau suara tidak bernada, mulut tidak mengarang gerakan berdasarkan RMS.
Perhitungan berjalan di worker dengan buffer terbatas, dihapus saat sesi berhenti;
tidak ada mikrofon kedua, penyimpanan audio atau jaringan tambahan. Saat teks
ditampilkan, bibir luar tetap bergelombang sementara area hitam dan teks tetap
stabil. Pengurangan gerakan menonaktifkan gelombang. Browser SpeechRecognition
tidak menyediakan buffer audio; preview tidak menebak nada saat mendengar.
Gunakan **Simulasi gerakan mulut → Nada masuk** dan penggeser nada untuk melihat
simulasi tanpa mikrofon. Dukungan buffer, pitch, privasi dan performa harus
diverifikasi pada penyedia suara dan perangkat Android nyata.

Perintah diucapkan langsung tanpa kata pemicu, misalnya “buka kalender”, lalu
disetujui seperti dijelaskan di atas. Awalan “yo” masih diterima untuk
kompatibilitas, misalnya “yo buka kalender”, tetapi bukan syarat dan tidak lagi
memiliki pengaturan di Setelan. Perintah yang tidak dikenal ditolak dan mikrofon
dihentikan. Tidak ada fallback ke chatbot atau voice typing.
