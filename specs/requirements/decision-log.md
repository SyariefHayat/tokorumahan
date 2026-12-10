# Decision Log

Sumber keputusan terbuka: [SRS bagian 9](SRS.md#9-keputusan-yang-masih-memerlukan-konfirmasi). Daftar Open di bawah mengikuti nomor SRS. Ubah Status menjadi `Decided` setelah Pemilik menjawab, lalu isi kolom Keputusan Final dan tanggalnya. Default sementara adalah panduan kerja dan tidak menggantikan keputusan Pemilik.

## Keputusan yang Sudah Disepakati

| #    | Topik                                                         | Status  | Default sementara | Modul terdampak    | Keputusan final                                                                                                                                                                                                                    |
| ---- | ------------------------------------------------------------- | ------- | ----------------- | ------------------ | ---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| D-00 | Kewenangan Kasir (pengeluaran operasional, koreksi transaksi) | Decided | —                 | FIN, SAL, AUTH/USR | Kasir boleh mencatat pengeluaran operasional dan mengoreksi transaksi dengan alasan serta jejak perubahan. Penarikan rumah tangga, transfer kas, dan pembatalan transaksi tetap menjadi kewenangan Pemilik. Disepakati 2026-12-10. |

## Keputusan yang Masih Terbuka

| #   | Topik                      | Status | Default sementara                                                                                                                                                                  | Modul terdampak | Keputusan final |
| --- | -------------------------- | ------ | ---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | --------------- | --------------- |
| 1   | Pembayaran bon             | Open   | Alokasikan pembayaran ke bon yang dipilih; sisa pembayaran dialokasikan ke bon terlama yang belum lunas.                                                                           | CRD, FIN        | -               |
| 2   | Pencadangan                | Open   | Backup harian, retensi 7 hari, dan peringatan kegagalan kepada Pemilik; simpan di lokasi terpisah. Tetapkan penyedia dan target RPO/RTO sebelum produksi.                          | SET, AUD, INFRA | -               |
| 3   | Batas penggunaan offline   | Open   | Tidak membatasi lama offline; kapasitas transaksi mengikuti ruang penyimpanan perangkat. Tampilkan konflik stok untuk ditinjau setelah sinkronisasi.                               | SYNC, INV, SAL  | -               |
| 4   | Satuan dan konversi        | Open   | Hanya beras 50 kg ke kilogram; faktor konversi disimpan sebagai data produk.                                                                                                       | PRD, INV        | -               |
| 5   | Penentuan batch harga jual | Open   | Harga jual baru berlaku untuk batch baru; batch lama mempertahankan harga jual yang tersimpan.                                                                                     | PRD, INV, SAL   | -               |
| 6   | Penutupan harian           | Open   | Pemilik dapat menutup operasional kapan saja setelah rekap selesai.                                                                                                                | OPS, FIN        | -               |
| 7   | Notifikasi                 | Open   | Notifikasi tampil di dalam aplikasi saja. Notifikasi pengeluaran kepada Pemilik tetap berjalan sesuai `REQ-F-FIN-014`; kanal luar aplikasi dan notifikasi stok menunggu keputusan. | NTF, FIN, INV   | -               |
| 8   | Target kinerja             | Open   | Gunakan target usulan pada SRS `REQ-NFR-PERF-01` sampai `REQ-NFR-PERF-04`; validasi setelah prototipe pada perangkat sasaran.                                                      | RPT, API        | -               |
| 9   | Pembayaran kulakan         | Open   | Pembayaran tunai saat kulakan langsung dicatat pada kas unit; pembelian yang belum dibayar tidak mengurangi saldo kas.                                                             | PUR, FIN, INV   | -               |
| 10  | Hosting dan anggaran       | Open   | Jangan aktifkan produksi berbayar sebelum batas penggunaan komersial, biaya bulanan, dan persetujuan Pemilik dikonfirmasi.                                                         | INFRA, SET      | -               |
| 11  | Unlock offline             | Open   | Gunakan verifier PIN lokal dengan maksimal 5 percobaan dan masa berlaku 7 hari sejak login online terakhir.                                                                        | AUTH, USR, SYNC | -               |
