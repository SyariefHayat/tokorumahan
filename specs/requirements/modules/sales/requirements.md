# Sales (SAL) — Requirements

> Dokumen turunan dari [SRS v0.1 bagian 3.1 dan 3.11](../../SRS.md), diselaraskan dengan hak akses yang telah disetujui. Jika isi berbeda, SRS kanonis yang berlaku.

## Cakupan dan aktor

Sales menangani pemilihan unit usaha, pencarian produk, keranjang, perhitungan harga, pembayaran tunai/bon, penyimpanan transaksi, pembatalan, koreksi, dan ringkasan transaksi. Aktor utama pencatatan penjualan adalah Kasir. Pemilik dapat melakukan operasi penjualan yang diizinkan serta membatalkan transaksi. Pemilik dan Kasir dapat mengoreksi transaksi dengan jejak perubahan.

Sales berkolaborasi dengan PRD/INV untuk harga dan stok, CRD untuk pelanggan dan piutang, FIN untuk kas, AUTH/USR untuk identitas dan hak akses, AUD untuk jejak audit, serta SYNC untuk transaksi offline.

## Kebutuhan fungsional

| ID              | Pernyataan kebutuhan                                                                                                                                        | Prioritas |
| --------------- | ----------------------------------------------------------------------------------------------------------------------------------------------------------- | --------- |
| `REQ-F-SAL-001` | Sistem **HARUS** menampilkan pilihan unit usaha sebelum kasir memulai transaksi dan mengikat transaksi ke satu unit usaha yang dipilih.                     | Wajib     |
| `REQ-F-SAL-002` | Sistem **HARUS** menyediakan pencarian produk berdasarkan nama dan kategori serta menampilkan harga jual dan ketersediaan stok.                             | Wajib     |
| `REQ-F-SAL-003` | Sistem **SEBAIKNYA** menyediakan pemindaian barcode menggunakan kamera perangkat yang mendukung fitur tersebut.                                             | Sebaiknya |
| `REQ-F-SAL-004` | Sistem **HARUS** mengizinkan kasir menambahkan beberapa produk ke keranjang dalam satu transaksi.                                                           | Wajib     |
| `REQ-F-SAL-005` | Sistem **HARUS** mengizinkan kasir mengubah kuantitas atau menghapus item dari keranjang sebelum transaksi dikonfirmasi.                                    | Wajib     |
| `REQ-F-SAL-006` | Sistem **HARUS** menghitung subtotal dan total transaksi secara otomatis berdasarkan kuantitas dan harga jual yang berlaku.                                 | Wajib     |
| `REQ-F-SAL-007` | Sistem **HARUS** menampilkan harga satuan, kuantitas, subtotal per item, dan total transaksi sebelum pembayaran dikonfirmasi.                               | Wajib     |
| `REQ-F-SAL-008` | Sistem **HARUS** menerapkan harga jual yang tersimpan pada batch persediaan yang dikeluarkan dan tidak mengubah harga transaksi yang telah tersimpan.       | Wajib     |
| `REQ-F-SAL-009` | Sistem **HARUS** menyediakan pembayaran tunai, pembayaran bon, dan kombinasi pembayaran sebagian tunai dengan sisa bon.                                     | Wajib     |
| `REQ-F-SAL-010` | Sistem **HARUS** menghitung kembalian apabila uang tunai yang diterima melebihi bagian pembayaran tunai yang harus dibayar.                                 | Wajib     |
| `REQ-F-SAL-011` | Sistem **HARUS** menolak konfirmasi pembayaran tunai apabila jumlah uang yang diterima kurang dari jumlah tunai yang harus dibayar.                         | Wajib     |
| `REQ-F-SAL-012` | Sistem **HARUS** menyimpan detail item, kuantitas, harga saat transaksi, unit usaha, kasir, waktu, total, dan rincian pembayaran.                           | Wajib     |
| `REQ-F-SAL-013` | Sistem **HARUS** mengurangi stok saat transaksi dikonfirmasi, termasuk bagian transaksi yang belum dibayar dan menjadi bon.                                 | Wajib     |
| `REQ-F-SAL-014` | Sistem **HARUS** membuat nomor transaksi unik dan mencegah penyimpanan transaksi yang sama lebih dari satu kali akibat ketukan ganda atau pengiriman ulang. | Wajib     |
| `REQ-F-SAL-015` | Sistem **HARUS** menampilkan ringkasan transaksi setelah berhasil, meliputi total, item, uang tunai diterima, sisa bon, dan kembalian jika ada.             | Wajib     |
| `REQ-F-SAL-016` | Sistem **HARUS** mengizinkan pembatalan transaksi dengan alasan dan mengembalikan stok sesuai item yang dibatalkan.                                         | Wajib     |
| `REQ-F-SAL-017` | Sistem **HARUS** menyimpan pembatalan sebagai catatan yang terhubung dengan transaksi asal dan tidak menghapus riwayat transaksi.                           | Wajib     |
| `REQ-F-SAL-018` | Sistem **TIDAK BOLEH** menerapkan diskon pada transaksi karena kebijakan harga yang disampaikan adalah harga tetap untuk semua pelanggan.                   | Wajib     |
| `REQ-F-SAL-019` | Sistem **HARUS** menyimpan identitas pengguna yang melakukan transaksi meskipun pengguna menggunakan perangkat milik anggota Rumahan lain.                  | Wajib     |
| `REQ-F-SAL-020` | Sistem **HARUS** mengizinkan Kasir mengoreksi transaksi sesuai hak akses dan mencatat nilai sebelum/sesudah, waktu, serta pengguna yang melakukan koreksi.  | Wajib     |

## Acceptance Criteria

Kriteria berikut diturunkan dari kebutuhan SAL, use case `UC-SAL-001`, dan aturan desain terkait. Setiap kriteria menyebutkan ID kebutuhan yang dibuktikan.

| ID           | Kriteria penerimaan                                                                                                                                                                                                                                                                                       |
| ------------ | --------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `AC-SAL-001` | **Given** Kasir memulai transaksi baru, **when** transaksi belum memiliki unit, **then** sistem meminta satu unit usaha dipilih dan menyimpan unit tersebut pada transaksi. (`REQ-F-SAL-001`)                                                                                                             |
| `AC-SAL-002` | **Given** katalog untuk unit terpilih tersedia, **when** Kasir mencari dengan nama atau kategori, **then** hasil menampilkan harga jual dan ketersediaan stok dari unit tersebut. (`REQ-F-SAL-002`)                                                                                                       |
| `AC-SAL-003` | **Given** perangkat memiliki kamera dan dukungan pemindaian, **when** barcode produk dipindai, **then** sistem menemukan produk yang sesuai; pencarian manual tetap dapat digunakan. (`REQ-F-SAL-003`, Sebaiknya)                                                                                         |
| `AC-SAL-004` | **Given** keranjang transaksi terbuka, **when** Kasir menambahkan lebih dari satu produk, **then** semua produk tampil sebagai item dalam transaksi yang sama. (`REQ-F-SAL-004`)                                                                                                                          |
| `AC-SAL-005` | **Given** transaksi belum dikonfirmasi, **when** Kasir mengubah kuantitas atau menghapus item, **then** keranjang diperbarui dan total dihitung ulang; perubahan item tidak tersedia setelah transaksi tersimpan. (`REQ-F-SAL-005`)                                                                       |
| `AC-SAL-006` | **Given** item memiliki kuantitas dan harga jual, **when** keranjang dihitung, **then** subtotal item dan total dihitung otomatis dari nilai item. (`REQ-F-SAL-006`)                                                                                                                                      |
| `AC-SAL-007` | **Given** Kasir berada pada langkah konfirmasi pembayaran, **when** transaksi ditampilkan, **then** harga satuan, kuantitas, subtotal tiap item, dan total terlihat sebelum konfirmasi. (`REQ-F-SAL-007`)                                                                                                 |
| `AC-SAL-008` | **Given** transaksi mengambil barang dari batch persediaan, **when** transaksi disimpan, **then** harga batch yang benar-benar dikeluarkan menjadi snapshot harga transaksi dan perubahan harga kemudian tidak mengubah transaksi historis. (`REQ-F-SAL-008`, `REQ-NFR-CON-05`)                           |
| `AC-SAL-009` | **Given** Kasir memilih pembayaran, **when** metode dipilih sebagai tunai, bon, atau kombinasi, **then** transaksi menerima metode tersebut; pembayaran bon mensyaratkan pelanggan dipilih. (`REQ-F-SAL-009`, UC-SAL-001)                                                                                 |
| `AC-SAL-010` | **Given** uang tunai diterima lebih besar dari bagian tunai yang harus dibayar, **when** sistem menghitung transaksi, **then** kembalian sama dengan selisih kedua nilai tersebut. (`REQ-F-SAL-010`)                                                                                                      |
| `AC-SAL-011` | **Given** bagian tunai harus dibayar, **when** uang yang diterima kurang dari nilai itu dan Kasir mencoba mengonfirmasi, **then** sistem menolak konfirmasi dan transaksi belum tersimpan sebagai berhasil. (`REQ-F-SAL-011`)                                                                             |
| `AC-SAL-012` | **Given** penjualan berhasil direkam, **when** data transaksi dibaca kembali, **then** item, kuantitas, harga snapshot, unit, aktor, waktu, total, dan rincian pembayaran tersedia. (`REQ-F-SAL-012`)                                                                                                     |
| `AC-SAL-013` | **Given** penjualan dikonfirmasi, **when** transaksi berhasil dicatat, **then** stok berkurang untuk seluruh item termasuk item yang dibayar dengan bon; penjualan dan dampak stok/piutang/kas terkait berhasil seluruhnya atau tidak meninggalkan perubahan parsial. (`REQ-F-SAL-013`, `REQ-NFR-CON-02`) |
| `AC-SAL-014` | **Given** permintaan transaksi dikirim dua kali dengan `client_uuid` dan isi sama, **when** server memproses retry, **then** hanya satu transaksi tersimpan dan hasil transaksi terdahulu dikenali; UUID sama dengan isi berbeda ditolak atau dikembalikan sebagai konflik. (`REQ-F-SAL-014`, `CON-08`)   |
| `AC-SAL-015` | **Given** server telah mengakui transaksi, **when** hasil ditampilkan, **then** ringkasan memuat total, item, uang tunai diterima, sisa bon, dan kembalian bila ada. Transaksi offline tetap berstatus belum tersinkron sampai server mengakui. (`REQ-F-SAL-015`, `CON-09`)                               |
| `AC-SAL-016` | **Given** transaksi tersimpan dan Pemilik meminta pembatalan, **when** alasan pembatalan diberikan dan pembatalan berhasil, **then** sistem mencatat alasan, mengembalikan dampak stok sesuai item, dan tidak menyediakan operasi pembatalan bagi Kasir. (`REQ-F-SAL-016`, hak akses SDD 1.5)             |
| `AC-SAL-017` | **Given** transaksi dibatalkan, **when** riwayat transaksi ditampilkan, **then** transaksi asal tetap ada dan terhubung ke catatan pembatalan beserta pelaku serta alasan. (`REQ-F-SAL-017`, `CON-04`)                                                                                                    |
| `AC-SAL-018` | **Given** transaksi baru dibuat atau dikoreksi, **when** harga dan total dihitung, **then** tidak ada diskon yang diterapkan atau mengurangi harga tetap. (`REQ-F-SAL-018`)                                                                                                                               |
| `AC-SAL-019` | **Given** Kasir masuk pada perangkat yang dipakai bersama, **when** transaksi disimpan, **then** aktor yang tercatat adalah akun Kasir yang sedang terautentikasi, bukan pemilik perangkat. (`REQ-F-SAL-019`, `CON-10`)                                                                                   |
| `AC-SAL-020` | **Given** Pemilik atau Kasir yang berwenang mengoreksi transaksi, **when** koreksi disimpan dengan alasan, **then** perubahan mencatat nilai sebelum/sesudah, waktu, pelaku, dan referensi transaksi asal; pengguna tanpa hak ditolak oleh backend. (`REQ-F-SAL-020`, `CON-10`, `CON-12`)                 |

## Use case: Membuat penjualan tunai atau bon

**Aktor utama:** Kasir.  
**Pra-kondisi:** Kasir masuk menggunakan PIN, memilih unit usaha, dan produk tersedia pada katalog.  
**Pasca-kondisi:** Transaksi memperoleh nomor unik; stok berkurang; penerimaan tunai tercatat pada kas unit; sisa bon tercatat sebagai piutang.

1. Kasir memilih unit usaha.
2. Kasir mencari produk berdasarkan nama/kategori atau memindai barcode jika perangkat mendukungnya.
3. Kasir memasukkan kuantitas dan menambahkan item ke keranjang.
4. Sistem menghitung dan menampilkan subtotal serta total.
5. Kasir memilih tunai, bon, atau kombinasi tunai dan bon.
6. Untuk bon, Kasir memilih pelanggan dan meninjau informasi piutang yang tersedia.
7. Kasir memasukkan uang tunai yang diterima bila ada.
8. Sistem menampilkan sisa bon dan/atau kembalian.
9. Kasir mengonfirmasi transaksi.
10. Sistem menyimpan transaksi dan mengurangi stok secara konsisten.

**Alur pengecualian:**

- Produk tidak ditemukan: sistem memberi pesan dan transaksi tidak menambahkan produk tersebut.
- Stok tidak cukup: sistem menampilkan stok yang diketahui dan mencegah jumlah melebihi stok yang dapat dipenuhi; konflik akibat transaksi offline ditangani sebagai penanda tinjauan setelah sinkronisasi.
- Pelanggan bon belum dipilih: sistem meminta pelanggan sebelum mengonfirmasi bagian bon.
- Penyimpanan gagal: sistem tidak menampilkan transaksi sebagai berhasil dan mempertahankan keranjang/data lokal yang belum tersinkron.
