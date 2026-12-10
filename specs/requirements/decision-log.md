# Decision Log

Daftar ini memuat keputusan lintas modul. Setelah Pemilik menjawab, pindahkan keputusan dari tabel terbuka ke tabel disepakati, ubah Status menjadi `Decided`, lalu isi Keputusan Final dan tanggal. Default sementara hanya berlaku selama keputusan masih Open.

## Keputusan yang Sudah Disepakati

| # | Topik | Status | Default sementara | Modul terdampak | Keputusan final |
|---|---|---|---|---|---|
| D-00 | Kewenangan Kasir (pengeluaran operasional, koreksi transaksi) | Decided | — | FIN, SAL, AUTH/USR | Kasir boleh mencatat pengeluaran operasional dan mengoreksi transaksi dengan alasan serta jejak perubahan. Penarikan rumah tangga, transfer kas, dan pembatalan transaksi tetap menjadi kewenangan Pemilik. Disepakati 2026-12-10. |
| 3 | Batas penggunaan offline | Decided | — | SYNC, INV, SAL, AUTH/USR | Tidak ada batas waktu offline tetap. Jumlah transaksi antrean dibatasi kapasitas penyimpanan perangkat. Beberapa perangkat boleh bertransaksi offline bersamaan; konflik stok ditandai untuk Pemilik. Disepakati 2026-12-10. |
| 4 | Satuan dan konversi | Decided | — | PRD, INV | Hanya konversi beras 50 kg ke kilogram yang digunakan. Faktor konversi disimpan sebagai data satuan produk. Tidak ada produk lain yang memerlukan konversi saat ini. Disepakati 2026-12-10. |
| 7 | Notifikasi | Decided | — | NTF, FIN, INV | Notifikasi stok habis dan pengeluaran ditampilkan di dalam aplikasi saja; kanal eksternal tidak digunakan. Disepakati 2026-12-10. |
| 9 | Pembayaran kulakan | Decided | — | PUR, FIN, INV | Kulakan boleh dicatat sebelum dibayar. Stok bertambah ketika barang diterima; kas unit berkurang hanya ketika pembayaran benar-benar dicatat. Disepakati 2026-12-10. |
| 11 | Unlock offline | Decided | — | AUTH, USR, SYNC | Verifier PIN offline berlaku 7 hari sejak autentikasi online terakhir. Unlock ditolak setelah 5 percobaan PIN salah berturut-turut; autentikasi online diperlukan untuk membuka kembali akses offline. Disepakati 2026-12-10. |

## Keputusan yang Masih Terbuka

| # | Topik | Status | Default sementara | Modul terdampak | Keputusan final |
|---|---|---|---|---|---|
| 1 | Pembayaran bon | Open | Alokasikan pembayaran ke bon yang dipilih; sisa pembayaran dialokasikan ke bon terlama yang belum lunas. | CRD, FIN | - |
| 2 | Pencadangan | Open | Backup harian, retensi 7 hari, dan peringatan kegagalan kepada Pemilik; simpan di lokasi terpisah. Tetapkan penyedia dan target RPO/RTO sebelum produksi. | SET, AUD, INFRA | - |
| 5 | Penentuan batch harga jual | Open | Harga jual baru berlaku untuk batch baru; batch lama mempertahankan harga jual yang tersimpan. | PRD, INV, SAL | - |
| 6 | Penutupan harian | Open | Pemilik dapat menutup operasional kapan saja setelah rekap selesai. | OPS, FIN | - |
| 8 | Target kinerja | Open | Gunakan target awal: pencarian maksimal 2 detik, simpan transaksi online 3 detik, dashboard harian 5 detik, dan laporan PDF bulanan 15 detik; validasi setelah prototipe pada perangkat sasaran. | RPT, API | - |
| 10 | Hosting dan anggaran | Open | Jangan aktifkan produksi berbayar sebelum batas penggunaan komersial, biaya bulanan, dan persetujuan Pemilik dikonfirmasi. | INFRA, SET | - |
