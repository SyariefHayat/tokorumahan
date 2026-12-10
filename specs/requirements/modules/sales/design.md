# Sales (SAL) — Design

> Pecahan turunan dari [SDD v0.1 bagian 1.5, 2.1–2.2, 3.2, 4.1–4.2.5, 5, 6, 7, dan 9](../../SDD.md). Kebutuhan sumber berada di [SRS bagian 3.1 dan UC-SAL-001](../../SRS.md). Dokumen sumber kanonis tetap berlaku jika ada perbedaan.

## Tanggung jawab dan batas modul

SAL mengorkestrasi pembuatan, pembacaan, pembatalan, dan koreksi penjualan. SAL menggunakan kontrak modul, tidak mengakses tabel modul lain secara langsung.

| Kolaborator | Tanggung jawab yang dipakai SAL                                            |
| ----------- | -------------------------------------------------------------------------- |
| AUTH / USR  | Identitas aktor, sesi, dan otorisasi per operasi.                          |
| MST / PRD   | Unit usaha, pencarian produk, harga jual, satuan.                          |
| INV         | Ketersediaan stok, batch yang benar-benar dikeluarkan, dan stock movement. |
| CRD         | Pelanggan dan piutang untuk nilai bon.                                     |
| FIN         | Penerimaan kas yang terkait penjualan.                                     |
| AUD         | Jejak pembatalan dan koreksi yang dapat ditelusuri.                        |
| SYNC        | Penyimpanan lokal, `client_uuid`, retry, dan status sinkronisasi.          |

Arah komunikasi mengikuti graf dependensi SDD bagian 4.1; perubahan yang menyebabkan siklus harus ditolak.

## Alur teknis penjualan

1. Frontend meminta pilihan unit usaha dan memuat representasi produk yang boleh dilihat Kasir. Data untuk Kasir tidak memuat harga modal atau laba.
2. Frontend mencari produk berdasarkan nama/kategori dan, bila didukung perangkat, barcode. Ketersediaan yang terlihat pada klien dapat berupa snapshot saat offline.
3. Kasir menyusun keranjang. Klien menghitung subtotal/total untuk pratinjau; backend menghitung ulang dan memvalidasi harga, unit, pembayaran, serta dampak stok saat online atau ketika menerima sinkronisasi.
4. Untuk metode bon, transaksi harus merujuk pelanggan. Komponen tunai dan bon disimpan sebagai rincian pembayaran; uang tunai yang diterima dibandingkan dengan bagian tunai yang harus dibayar.
5. Klien mengirim perintah dengan identitas unik yang tetap sama saat retry. Online: backend memproses secara atomik. Offline: transaksi dan outbox disimpan lokal dengan status tertunda; UI tidak menyatakan berhasil disinkronkan sebelum server mengakui.
6. Backend mengoordinasikan penyimpanan penjualan, item dan snapshot harga, alokasi stok aktual, penerimaan kas dan/atau piutang. Seluruh perubahan terkait berhasil atau dibatalkan sebagai satu operasi.
7. Setelah pengakuan server, sistem menampilkan ringkasan penjualan. Hasil retry dengan UUID dan isi yang sama mengembalikan hasil yang sudah ada.

## State transaksi dan sinkronisasi

Status bisnis penjualan dan status sinkronisasi adalah dua hal terpisah.

```mermaid
stateDiagram-v2
    [*] --> Draft
    Draft --> Ready: unit, item, dan pembayaran valid
    Ready --> Draft: validasi gagal / diedit kembali
    Ready --> PendingSync: disimpan di outbox offline
    Ready --> Recorded: server menyimpan online
    PendingSync --> Recorded: sinkronisasi diakui server
    PendingSync --> Review: konflik perlu ditinjau
    PendingSync --> PendingSync: koneksi gagal / retry
    Recorded --> Cancelled: pembatalan oleh Pemilik dengan alasan
    Recorded --> Recorded: koreksi berizin dicatat sebagai perubahan tertaut
```

`Recorded`, `Cancelled`, dan `Corrected` adalah hasil bisnis; `PendingSync` dan `Review` menjelaskan keadaan antrean/perlu tindak lanjut. Kriteria status lokal rinci mengikuti SDD bagian 9 dan CON-09.

## Aturan transaksi dan data

- Batas transaksi mencakup penjualan, item, snapshot harga, alokasi dan pergerakan stok, pembayaran tunai, piutang bila ada, serta referensi audit yang diperlukan.
- Unit usaha penjualan harus sama dengan unit stok, kas, dan piutang yang terdampak.
- Total baris dan total transaksi harus konsisten dengan rincian pembayaran; porsi bon harus sama dengan nilai piutang yang dibuat.
- Harga pada penjualan adalah snapshot dan perubahan harga berikutnya tidak mengubah transaksi historis.
- Setiap transaksi membawa nomor transaksi unik dan `client_uuid` idempoten untuk operasi offline/retry. UUID sama dengan payload berbeda menghasilkan konflik sesuai CON-08.
- Pembatalan mempertahankan transaksi asal, menyimpan alasan/pelaku, dan menghasilkan dampak balik stok/keuangan yang ditautkan; hanya Pemilik berwenang membatalkan menurut SDD bagian 1.5.
- Koreksi dilakukan Pemilik atau Kasir dan mencatat nilai sebelum/sesudah, waktu, pelaku, alasan, serta referensi transaksi asal. Backend memeriksa peran setiap permintaan.
- Tidak ada diskon pada alur penjualan versi ini.

## Batch dan konflik sumber

SRS `REQ-F-SAL-008` mensyaratkan harga jual batch yang benar-benar dikeluarkan menjadi harga transaksi. SDD bagian 4.2.5 menyebut alokasi batch FIFO, sedangkan Constitution `CON-05` menyatakan sistem tidak mewajibkan FIFO dan pengambilan mengikuti kondisi fisik/keputusan operasional. Untuk pecahan ini, aturan Constitution dipakai: catat batch yang benar-benar dikeluarkan dan harganya; jangan mengasumsikan batch harus FIFO. SDD kanonis perlu diselaraskan melalui perubahan dokumen yang disetujui sebelum implementasi mengunci kebijakan FIFO.

## Edge cases dan kegagalan

| Kondisi                                              | Perilaku yang diharapkan                                                                                                          |
| ---------------------------------------------------- | --------------------------------------------------------------------------------------------------------------------------------- |
| Produk tidak ditemukan                               | Tampilkan pesan; jangan menambah item tanpa produk valid.                                                                         |
| Stok yang diketahui tidak cukup                      | Tampilkan stok dan cegah konfirmasi jumlah yang melebihi stok tersedia.                                                           |
| Stok berubah pada perangkat lain saat offline        | Jangan menghapus transaksi yang sudah terjadi; tandai konflik stok untuk ditinjau Pemilik setelah sinkronisasi (`REQ-F-OFF-008`). |
| Transaksi bon tanpa pelanggan                        | Minta pelanggan; jangan simpan bagian piutang tanpa referensi pelanggan.                                                          |
| Uang tunai kurang                                    | Tolak konfirmasi untuk bagian tunai yang kurang; Kasir dapat mengubah pembayaran sebelum menyimpan.                               |
| Ketukan ganda atau retry                             | UUID yang sama dan payload sama tidak membuat transaksi atau pergerakan stok kedua.                                               |
| UUID dipakai dengan payload berbeda                  | Tolak atau tandai konflik; jangan mengubah hasil transaksi pertama.                                                               |
| Jaringan putus sebelum server mengakui               | Pertahankan transaksi di outbox dan tampilkan status belum tersinkron; retry memakai UUID sama.                                   |
| Penyimpanan gagal                                    | Jangan menyatakan transaksi berhasil; pertahankan data lokal yang masih dapat dipulihkan.                                         |
| Koreksi oleh aktor tanpa hak / pembatalan oleh Kasir | Backend menolak operasi dan tidak mengubah data penjualan.                                                                        |
| Kegagalan salah satu dampak transaksi                | Rollback perubahan penjualan, stok, kas, dan piutang yang berada dalam satu transaksi server.                                     |

## API dan persistensi

Ringkasan endpoint pada SDD mencantumkan `GET/POST /sales`, `GET /sales/{id}`, `POST /sales/{id}/cancel`, dan `POST /sales/{id}/corrections`. Bentuk request/response, autentikasi, peran, status HTTP, dan skema rinci harus mengikuti `contracts/openapi.yaml` sesuai ADR-0008. Kontrak final belum tersedia pada artefak proyek saat pecahan ini dibuat; jangan menganggap ringkasan SDD sebagai kontrak lengkap.

SDD menyebut entitas utama `sales`, `sale_items`, `sale_payments`, dan `sale_cancellations`. Skema akhir, tabel koreksi, constraint, dan relasi sumber ditetapkan melalui migration Flyway; dokumen ini tidak menetapkan DDL baru.

## Keputusan terkait

- Kewenangan Kasir untuk koreksi telah disepakati: Kasir diizinkan mengoreksi dengan jejak perubahan. Lihat [Decision Log D-00](../../decision-log.md).
- Detail pembagian pembayaran ke beberapa bon tetap terbuka pada [Decision Log #1](../../decision-log.md); Sales hanya mensyaratkan pelanggan untuk bagian bon dan menyerahkan alokasi piutang ke CRD.
- Status keputusan alokasi batch harus diselaraskan antara SDD 4.2.5 dan CON-05 sebelum implementasi.
