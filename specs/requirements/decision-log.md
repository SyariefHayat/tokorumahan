# Decision Log

Daftar ini memuat keputusan lintas modul. Setelah Pemilik menjawab, pindahkan keputusan dari tabel terbuka ke tabel disepakati, ubah Status menjadi `Decided`, lalu isi Keputusan Final dan tanggal. Default sementara hanya berlaku selama keputusan masih Open.

## Keputusan yang Sudah Disepakati

| # | Topik | Status | Default sementara | Modul terdampak | Keputusan final |
|---|---|---|---|---|---|
| D-00 | Kewenangan Kasir (pengeluaran operasional, koreksi transaksi) | Decided | — | FIN, SAL, AUTH/USR | Kasir boleh mencatat pengeluaran operasional dan mengoreksi transaksi dengan alasan serta jejak perubahan. Penarikan rumah tangga, transfer kas, dan pembatalan transaksi tetap menjadi kewenangan Pemilik. Disepakati 2026-12-10. |
| 1 | Pembayaran bon | Decided | — | CRD, FIN | Pembayaran dialokasikan terlebih dahulu ke bon yang dipilih. Jika pembayaran melebihi sisa bon terpilih, kelebihannya dialokasikan ke bon belum lunas yang paling lama. Disepakati 2026-12-10. |
| 3 | Batas penggunaan offline | Decided | — | SYNC, INV, SAL, AUTH/USR | Tidak ada batas waktu offline tetap. Jumlah transaksi antrean dibatasi kapasitas penyimpanan perangkat. Beberapa perangkat boleh bertransaksi offline bersamaan; konflik stok ditandai untuk Pemilik. Disepakati 2026-12-10. |
| 4 | Satuan dan konversi | Decided | — | PRD, INV | Hanya konversi beras 50 kg ke kilogram yang digunakan. Faktor konversi disimpan sebagai data satuan produk. Tidak ada produk lain yang memerlukan konversi saat ini. Disepakati 2026-12-10. |
| 6 | Penutupan harian | Decided | — | OPS, FIN | Pemilik dapat menutup operasional kapan saja setelah rekap selesai dan ditinjau. Disepakati 2026-12-10. |
| 7 | Notifikasi | Decided | — | NTF, FIN, INV | Notifikasi stok habis dan pengeluaran ditampilkan di dalam aplikasi saja; kanal eksternal tidak digunakan. Disepakati 2026-12-10. |
| 8 | Target kinerja | Decided | — | RPT, API, SAL | Target resmi: pencarian produk maksimal 2 detik, penyimpanan transaksi online 3 detik, dashboard harian 5 detik, dan pembuatan PDF bulanan 15 detik. Perangkat/browser uji, volume data, dan metodologi ukur disepakati setelah prototipe tersedia. Disepakati 2026-12-10. |
| 9 | Pembayaran kulakan | Decided | — | PUR, FIN, INV | Kulakan boleh dicatat sebelum dibayar. Stok bertambah ketika barang diterima; kas unit berkurang hanya ketika pembayaran benar-benar dicatat. Disepakati 2026-12-10. |
| 11 | Unlock offline | Decided | — | AUTH, USR, SYNC | Verifier PIN offline berlaku 7 hari sejak autentikasi online terakhir. Unlock ditolak setelah 5 percobaan PIN salah berturut-turut; autentikasi online diperlukan untuk membuka kembali akses offline. Disepakati 2026-12-10. |
| 12 | Koreksi operasional hari sebelumnya | Decided | — | OPS, AUTH/USR, AUD | Hanya Pemilik yang boleh mengoreksi data operasional hari sebelumnya. Koreksi menyimpan nilai lama dan baru, waktu, pelaku, alasan, serta referensi ke data asal; Kasir tidak diizinkan. Disepakati 2026-12-10. |
| 13 | Kontrol kredensial dan sesi AUTH/USR | Decided | — | AUTH, USR, SYNC | PIN server di-hash dengan Argon2id (minimum 19 MiB, 2 iterasi, paralelisme 1; parameter ditinjau melalui benchmark deployment). Verifier offline memakai PBKDF2-HMAC-SHA256 melalui WebCrypto dengan biaya yang diuji pada Android sasaran. Login online dibatasi 5 kegagalan berturut-turut per akun, lalu jeda 15 menit; login berhasil mengatur ulang penghitung. Bearer token hanya disimpan di memori; setelah reload perlu autentikasi online, atau unlock lokal untuk fungsi offline terbatas jika tidak ada koneksi. Reset PIN atau penonaktifan akun mencabut semua sesi server; beberapa perangkat boleh memiliki sesi aktif bersamaan. Disepakati 2026-12-10. |

## Keputusan yang Masih Terbuka

| # | Topik | Status | Default sementara | Modul terdampak | Keputusan final |
|---|---|---|---|---|---|
| 2 | Pencadangan | Open | Backup harian, retensi 7 hari, dan peringatan kegagalan kepada Pemilik; simpan di lokasi terpisah. Tetapkan penyedia dan target RPO/RTO sebelum produksi. | SET, AUD, INFRA | - |
| 5 | Penentuan batch harga jual | Open | Harga jual baru berlaku untuk batch baru; batch lama mempertahankan harga jual yang tersimpan. | PRD, INV, SAL | - |
| 10 | Hosting dan anggaran | Open | Jangan aktifkan produksi berbayar sebelum batas penggunaan komersial, biaya bulanan, dan persetujuan Pemilik dikonfirmasi. | INFRA, SET | - |
