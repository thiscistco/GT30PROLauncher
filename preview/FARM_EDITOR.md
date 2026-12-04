# Editor Kebun — reset v0.1.281

Editor Kebun sekarang hanya menampilkan bingkai HP, layar kosong, dan lubang kamera. Peta, karakter, palet, toolbar, simulasi, dan impor/ekspor belum tersedia; ini adalah awal baru, bukan implementasi isometrik.

Saat preview dimuat atau editor Android dibuka, kode menghapus rancangan lama dengan kunci `gt30_farm_design_v1` dari penyimpanan lokal pada origin tersebut, tanpa menyentuh data lain. Penyimpanan browser dan WebView Android terpisah: masing-masing perlu dibuka agar penghapusan berjalan. Jika penghapusan gagal, peringatan ditampilkan dan dicoba lagi saat editor preview dibuka kembali (atau Android dibuka ulang). Salinan sementara ekspor dalam cache aplikasi juga dihapus saat Editor Kebun dibuka.

Penghapusan ini tidak dapat menghapus berkas JSON yang pernah diekspor ke penyimpanan lain, cadangan sistem, atau data pada perangkat/browser lain; hapus salinan tersebut secara manual jika tidak diperlukan. Perubahan belum diuji pada perangkat Android fisik.

Preview dapat dijalankan dengan `python3 preview/serve.py`. Aset WebView offline dibuat dari sumber yang sama oleh `tools/prepare_farm_assets.py` saat build.
