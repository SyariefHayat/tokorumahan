# Inventory (INV) — Design

> Desain teknis untuk stok, batch, pergerakan, dan penyesuaian persediaan. Pembelian/kulakan dimiliki PUR. Aturan wajib lintas modul mengikuti Constitution.

## Tanggung jawab dan batas modul

INV memiliki saldo stok per unit, batch, stock movement, penyesuaian, barang rusak/hilang, stok minimum, daftar stok rendah/habis, dan penanda konflik untuk ditinjau. PUR memiliki pembelian dan item pembelian serta meminta INV menerima barang melalui kontrak publik. INV tidak bergantung pada PUR; foreign key bukan dependensi kode.

## Aktor dan hak akses

- Pemilik: mengelola penyesuaian, barang rusak/hilang, batas minimum, dan daftar belanja manual.
- Pemilik dan Kasir: melihat produk dan stok sesuai unit yang diizinkan.
- Semua operasi tulis memeriksa peran dan unit usaha di backend. Menyembunyikan tombol pada frontend bukan otorisasi.

## Penerimaan barang dari PUR

- PUR meminta INV menerima kuantitas dalam satuan dasar beserta produk, unit, harga modal, harga jual batch, waktu penerimaan, dan referensi pembelian.
- INV memvalidasi produk dan unit, membuat batch, menambah saldo, serta mencatat stock movement masuk.
- Penerimaan, batch, saldo, dan stock movement harus konsisten secara atomik (`CON-03`). PUR menyimpan catatan pembeliannya sendiri.
- Pembayaran pembelian ditangani PUR/FIN dan tidak mengubah saldo stok; stok berubah ketika INV menerima barang.

## Alur stok dan penjualan

- INV menyediakan stok/batch yang diketahui untuk tampilan dan validasi transaksi penjualan.
- SAL memberi tahu INV tentang kuantitas yang benar-benar dikeluarkan; INV mencatat alokasi batch dan stock movement.
- Penjualan, alokasi stok, pembayaran/piutang, dan catatan kas terkait harus atomik di backend sesuai CON-03.
- Pembatalan penjualan mencatat pergerakan pembalik dan mengembalikan dampak stok sesuai alokasi asal; riwayat awal tetap ada.
- Bila transaksi offline menyebabkan stok tidak cukup setelah sinkronisasi, sistem tetap mencatat dan mengakui transaksi serta membuat penanda stok untuk ditinjau. Pemilik menghitung stok fisik dan membuat penyesuaian beralasan; penanda ditutup setelah rekonsiliasi dicatat. Transaksi asal tetap ada.

## State persediaan

```mermaid
stateDiagram-v2
    [*] --> Available: penerimaan batch
    Available --> Low: stok <= batas minimum
    Low --> Available: stok > batas minimum
    Available --> Depleted: stok = 0
    Low --> Depleted: stok = 0
    Depleted --> Available: penerimaan / penyesuaian masuk
    Available --> Review: konflik sinkronisasi / deficit
    Low --> Review: konflik sinkronisasi / deficit
    Depleted --> Review: konflik sinkronisasi / deficit
    Review --> Available: stok fisik > minimum; penyesuaian dicatat
    Review --> Low: 0 < stok fisik <= minimum; penyesuaian dicatat
    Review --> Depleted: stok fisik = 0; penyesuaian dicatat
```

Status stok rendah/habis diturunkan dari kuantitas dan batas minimum. Penanda `Review` ditutup hanya setelah Pemilik menghitung kondisi fisik dan mencatat penyesuaian beralasan; transaksi sumber tidak dihapus.

## Data dan integritas

Entitas utama modul ini; skema final ditetapkan melalui migration Flyway:

| Tabel                  | Tanggung jawab                                                                                     |
| ---------------------- | -------------------------------------------------------------------------------------------------- |
| `inventory_batches`    | Kuantitas awal/sisa, modal per satuan, harga jual, waktu terima, dan unit.                         |
| `stock_movements`      | Ledger perubahan stok dari pembelian, penjualan, pembatalan, penyesuaian, dan barang rusak/hilang. |
| `stock_adjustments`    | Catatan koreksi kuantitas beserta alasan dan pelaku.                                               |
| `shopping_list_items`  | Daftar kulakan manual.                                                                             |
| `stock_review_flags`   | Penanda konflik/deficit stok yang perlu ditinjau.                                                  |

Aturan integritas:

- Setiap record yang dimiliki unit usaha membawa `business_unit_id`; produk dan batch yang dirujuk harus dari unit yang sama.
- Setiap kuantitas stok berubah melalui penerimaan atau stock movement yang punya sumber.
- Kuantitas batch normal tidak boleh negatif. Batch deficit hanya digunakan untuk menangani konflik offline dan harus ditinjau.
- Batch menyimpan snapshot modal dan harga jual sehingga laporan historis tidak berubah setelah harga produk diperbarui.
- Pengeluaran stok mencatat batch yang benar-benar dikeluarkan. Pemilihan batch mengikuti kondisi fisik dan keputusan operasional toko; batch aktual yang dikeluarkan selalu dicatat.
- Perhitungan uang menggunakan Rupiah utuh; kuantitas dan konversi mengikuti presisi dan aturan pembulatan sistem.

## Pemilihan batch dan perhitungan HPP

Sistem tidak menetapkan urutan pengeluaran batch berdasarkan tanggal penerimaan. Pemilihan stok mengikuti kondisi fisik dan keputusan operasional toko (`CON-05`). Setiap transaksi tetap mencatat identitas batch dan kuantitas yang benar-benar dikeluarkan, beserta snapshot harga modal dan harga jual, agar HPP, laporan, dan riwayat dapat ditelusuri.

## Daftar kulakan dan stok minimum

- Pemilik mengelola daftar belanja secara manual.
- Sistem dapat menampilkan stok rendah/habis untuk membantu Pemilik, tetapi tidak membuat prediksi atau jumlah pembelian rekomendasi otomatis.
- Saat stok mencapai nol, Inventory mengirim domain event; NTF menampilkan notifikasi di dalam aplikasi. Notifikasi eksternal tidak digunakan. Daftar stok rendah tetap tersedia di halaman persediaan.
- Pemilik mengatur batas minimum produk. Pengelolaan batas tersebut tidak membuka harga modal atau fungsi manajemen stok kepada Kasir.

## API dan edge cases

Ringkasan endpoint INV mencakup `GET /inventory/stock`, `GET /inventory/low-stock`, `GET /inventory/movements`, `GET/POST /stock-adjustments`, `GET /stock-review-flags`, dan `POST /stock-review-flags/{id}/resolve`. Endpoint pembelian dimiliki PUR. Kontrak request/response, status, dan `x-roles` wajib mengikuti `contracts/openapi.yaml`; ringkasan endpoint bukan kontrak API rinci.

| Kondisi                                             | Perilaku                                                                                                  |
| --------------------------------------------------- | --------------------------------------------------------------------------------------------------------- |
| Penyesuaian tanpa alasan                            | Tolak operasi.                                                                                            |
| Kasir mencoba operasi tulis                         | Backend menolak tanpa perubahan stok.                                                                     |
| Stok habis                                          | Status habis dan notifikasi stok habis dibuat; item tetap ada di riwayat.                                 |
| Konflik stok saat offline sync                      | Pertahankan transaksi hasil sinkronisasi dan tandai stok untuk tinjauan Pemilik.                          |
| Penjualan lintas unit atau batch tidak cocok produk | Tolak alokasi dan jangan mengurangi batch dari unit/produk lain.                                          |
