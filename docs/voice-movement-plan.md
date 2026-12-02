# Rencana penyatuan dan pemindahan tombol suara

**Status: belum terintegrasi ke UI preview maupun Android.** Perubahan ini baru
menyiapkan logika gestur dan geometri serta tesnya, bukan tombol mengambang yang
bekerja. Tidak menambah izin overlay atau mengubah perilaku mikrofon.

Acuan pengguna: semua halaman launcher dan aplikasi perangkat memakai tampilan,
animasi, dan aturan suara seperti Super App (termasuk bingkai). Tombol dapat
menempel pada keempat tepi dengan margin seperti acuan saat ini; posisi dipilih
dengan ketuk, ketuk lagi dan tahan, lalu seret. Ketuk dan tahan biasa tetap
berfungsi. Ketuk tunggal harus menunggu batas waktu ketuk kedua sebelum
mengaktifkan suara, sehingga gestur pemindahan tidak menyalakan mikrofon tanpa
sengaja. Pertahankan umpan balik aksesibel dan alternatif bagi pengguna yang
tidak dapat melakukan gestur tersebut.

`VoiceMoveGesture` memodelkan penundaan ketuk, tahan biasa, awal dan akhir seret,
pembatalan, dan pergerakan sebelum ambang. `VoiceEdgePosition` menghitung posisi
konsentris, margin horizontal/vertikal, tepi terdekat, dan fraksi posisi untuk
perubahan ukuran viewport; simpan preferensi hanya saat seret selesai. Keduanya
masih belum dipakai oleh komponen aplikasi. `tests/test-voice-move-logic.sh`
menguji logika murninya.

Untuk menyelesaikan pekerjaan, hubungkan logika ini ke UI native dan preview;
satukan tombol, panel review, dan aksesibilitas pada semua halaman (termasuk
beranda, setelan, dan editor); sesuaikan panel agar aman saat tombol berada di
tepi atas/kiri; lindungi gesture dari konflik navigasi dan keyboard. Overlay di
atas aplikasi lain memerlukan persetujuan eksplisit `SYSTEM_ALERT_WINDOW`,
pengaturan untuk menyalakan/mematikan, layanan yang sesuai aturan Android dan
notifikasi, penanganan izin dicabut/proses dihentikan serta pengujian pada
perangkat. Tampilan overlay tidak berarti mikrofon aktif. Jangan memperluas
dikte ke kolom aplikasi lain tanpa solusi dan izin yang jelas: implementasi
suara saat ini hanya menargetkan kolom launcher. Android dapat membatasi overlay
pada layar terkunci, sistem, atau aplikasi tertentu; jangan menjanjikan tampil
mutlak di semua layar.
