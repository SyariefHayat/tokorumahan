# Inventory (INV) — Requirements

> Kebutuhan untuk persediaan, batch, dan pergerakan stok. Pembelian/kulakan dimiliki PUR. Aturan lintas modul mengikuti Constitution.

## Cakupan dan aktor

INV mengelola stok per unit, batch, penyesuaian dan barang rusak/hilang, pergerakan stok, batas minimum, daftar belanja manual untuk kulakan, serta penanda stok rendah/habis. PUR memiliki pembelian dan rincian kulakan; INV menyediakan antarmuka penerimaan untuk menambah stok secara terlacak.

Pemilik mengelola penyesuaian, barang rusak/hilang, stok minimum, dan daftar belanja manual. Pemilik dan Kasir dapat melihat produk serta stok sesuai hak akses. INV bekerja sama dengan PRD untuk produk/satuan, PUR untuk penerimaan kulakan, SAL untuk alokasi stok penjualan, AUD untuk jejak perubahan, NTF untuk notifikasi, dan SYNC untuk konflik stok offline.

## Kebutuhan fungsional

| ID              | Pernyataan kebutuhan                                                                                                                                                                                        | Prioritas |
| --------------- | ----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | --------- |
| `REQ-F-INV-001` | Sistem **HARUS** menampilkan jumlah stok setiap produk untuk masing-masing unit usaha.                                                                                                                      | Wajib     |
| `REQ-F-INV-004` | Sistem **HARUS** menyimpan setiap penerimaan barang sebagai batch dengan kuantitas dan harga modal pada saat pembelian.                                                                                     | Wajib     |
| `REQ-F-INV-005` | Sistem **HARUS** mencatat batch dan kuantitas yang benar-benar dikeluarkan dari persediaan sesuai kondisi fisik dan keputusan operasional toko, tanpa menetapkan urutan batch berdasarkan waktu penerimaan. | Wajib     |
| `REQ-F-INV-006` | Sistem **HARUS** mempertahankan harga jual yang berlaku untuk batch lama dan memungkinkan harga jual batch baru berbeda ketika harga modal berubah.                                                         | Wajib     |
| `REQ-F-INV-007` | Sistem **HARUS** mengizinkan Pemilik melakukan penyesuaian stok dengan alasan wajib dan mencatat waktu serta pelakunya.                                                                                     | Wajib     |
| `REQ-F-INV-008` | Sistem **HARUS** mengizinkan Pemilik mencatat barang rusak/hilang sehingga kuantitas stok berkurang dan riwayatnya tersimpan.                                                                               | Wajib     |
| `REQ-F-INV-009` | Sistem **HARUS** menyimpan riwayat pergerakan stok yang meliputi pembelian, penjualan, pembatalan, penyesuaian, dan barang rusak.                                                                           | Wajib     |
| `REQ-F-INV-010` | Sistem **HARUS** menandai produk yang mencapai atau berada di bawah batas stok minimum yang ditetapkan Pemilik.                                                                                             | Wajib     |
| `REQ-F-INV-011` | Sistem **HARUS** menyediakan daftar produk dengan stok rendah dan stok habis untuk membantu Pemilik menyusun kulakan.                                                                                       | Wajib     |
| `REQ-F-INV-012` | Sistem **HARUS** mengizinkan Pemilik membuat dan mengubah daftar belanja kulakan secara manual.                                                                                                             | Wajib     |
| `REQ-F-INV-013` | Sistem **TIDAK BOLEH** membuat prediksi otomatis atau menentukan jumlah pembelian yang direkomendasikan berdasarkan riwayat penjualan.                                                                      | Wajib     |
| `REQ-F-INV-015` | Sistem **HARUS** membatasi pengelolaan produk, harga, kulakan, penyesuaian stok, dan pencatatan barang rusak kepada Pemilik.                                                                                | Wajib     |
| `REQ-F-INV-016` | Sistem **HARUS** menampilkan notifikasi stok habis; daftar stok rendah tetap tersedia pada halaman persediaan.                                                                                              | Wajib     |
| `REQ-F-INV-017` | Sistem **HARUS** memisahkan stok galon siap jual dan stok LPG siap jual dari stok barang sembako, tanpa mewajibkan pelacakan galon yang berada di pelanggan atau tabung kosong LPG secara terpisah.         | Wajib     |

## Kebutuhan lintas modul

Kebutuhan berikut tetap dimiliki modul sumbernya, tetapi memengaruhi Inventory:

| ID                                                   | Dampak pada Inventory                                                                |
| ---------------------------------------------------- | ------------------------------------------------------------------------------------ |
| `REQ-F-PRD-007`                                      | Produk dan stok harus terpisah menurut unit usaha.                                   |
| `REQ-F-AUD-005`                                      | Pemilik menetapkan batas stok minimum per produk.                                    |
| `REQ-F-SAL-013`                                      | Penjualan mengurangi stok pada saat transaksi dikonfirmasi, termasuk bagian bon.     |
| `REQ-F-SAL-016`                                      | Pembatalan penjualan mengembalikan stok sesuai item yang dibatalkan.                 |
| `REQ-F-INV-003`                                      | PUR meminta INV menerima barang; INV menambah stok dan mencatat pergerakan masuk.   |
| `REQ-F-INV-004`                                      | Penerimaan PUR menghasilkan batch milik INV dengan snapshot biaya perolehan.        |
| `REQ-F-INV-014`                                      | Riwayat pembelian dan modal perolehan disediakan PUR untuk produk terkait.           |
| `REQ-F-INV-015`                                      | Hak akses pada penyesuaian, barang rusak, dan tindakan stok ditegakkan backend.      |
| `REQ-F-OFF-008`                                      | Konflik stok setelah sinkronisasi dipertahankan dan ditandai untuk ditinjau Pemilik. |
| `REQ-NFR-CON-01`, `REQ-NFR-CON-02`, `REQ-NFR-CON-06` | Unit usaha, konsistensi stok/penjualan, dan perhitungan HPP harus terjaga.           |

## Acceptance Criteria

| ID           | Kriteria penerimaan                                                                                                                                                                                                                                                                                                                                                                                 |
| ------------ | --------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `AC-INV-001` | **Given** produk yang sama tersedia pada beberapa unit usaha, **when** Pemilik atau Kasir melihat stok dengan konteks suatu unit, **then** sistem menampilkan stok unit tersebut secara terpisah dan tidak mencampur saldo antarunit. (`REQ-F-INV-001`, `REQ-F-PRD-007`, `REQ-NFR-CON-01`)                                                                                                          |
| `AC-INV-002` | **Given** PUR meminta penerimaan untuk produk, unit, dan kuantitas dasar yang valid, **when** INV memprosesnya, **then** stok unit yang tepat bertambah dan pergerakan stok masuk tercatat dengan referensi pembelian sumber. (`REQ-F-INV-003`, `CON-02`, `CON-05`) |
| `AC-INV-003` | **Given** penerimaan memiliki beberapa baris barang, **when** satu baris gagal divalidasi atau disimpan, **then** seluruh dampak penerimaan pada batch, saldo, dan stock movement dibatalkan sehingga tidak ada stok parsial. (`REQ-F-INV-003`, `CON-03`) |
| `AC-INV-004` | **Given** barang diterima dari suatu pembelian, **when** penerimaan disimpan, **then** sistem membuat batch dengan kuantitas dan harga modal saat pembelian; batch terhubung ke unit dan produk yang sama. (`REQ-F-INV-004`, `CON-05`)                                                                                                                                                              |
| `AC-INV-005` | **Given** satu produk memiliki beberapa batch yang masih tersedia, **when** penjualan mengeluarkan stok, **then** Pemilik/Kasir dapat menggunakan stok sesuai kondisi fisik dan keputusan operasional, dan sistem mencatat batch serta kuantitas aktual untuk HPP dan audit tanpa memaksakan urutan berdasarkan tanggal penerimaan. (`REQ-F-INV-005`, `CON-05`)                                     |
| `AC-INV-006` | **Given** batch lama dan batch baru memiliki harga jual berbeda, **when** produk terjual dari suatu batch, **then** harga yang tersimpan pada batch yang benar-benar dikeluarkan digunakan dan perubahan harga batch baru tidak mengubah batch lama atau transaksi historis. (`REQ-F-INV-006`, `REQ-F-SAL-008`, `REQ-NFR-CON-05`)                                                                   |
| `AC-INV-007` | **Given** Pemilik melakukan penyesuaian stok, **when** alasan dan perubahan kuantitas dicatat, **then** waktu, pelaku, alasan, unit, produk, dan dampak kuantitas tersimpan pada riwayat. Alasan kosong ditolak. (`REQ-F-INV-007`, `CON-12`)                                                                                                                                                        |
| `AC-INV-008` | **Given** Pemilik mencatat barang rusak atau hilang, **when** kejadian disimpan, **then** stok berkurang dan pergerakan stok yang dapat ditelusuri tercatat. (`REQ-F-INV-008`, `REQ-F-INV-009`)                                                                                                                                                                                                     |
| `AC-INV-009` | **Given** pembelian, penjualan, pembatalan, penyesuaian, atau barang rusak terjadi, **when** riwayat stok dilihat, **then** masing-masing perubahan muncul dengan sumber dan dampak kuantitas yang dapat ditelusuri. (`REQ-F-INV-009`)                                                                                                                                                              |
| `AC-INV-010` | **Given** batas stok minimum ditetapkan Pemilik, **when** stok mencapai atau turun di bawah batas itu, **then** produk ditandai sebagai stok rendah; ketika stok habis, status menunjukkan stok habis. (`REQ-F-INV-010`, `REQ-F-AUD-005`)                                                                                                                                                           |
| `AC-INV-011` | **Given** terdapat produk rendah atau habis, **when** Pemilik membuka daftar persediaan, **then** kedua kelompok dapat ditemukan dan digunakan untuk menyusun kulakan. (`REQ-F-INV-011`)                                                                                                                                                                                                            |
| `AC-INV-012` | **Given** Pemilik mengelola daftar belanja kulakan, **when** item ditambah, diubah, atau dihapus dari daftar sebelum menjadi pembelian, **then** daftar manual tersimpan tanpa membuat pembelian atau menambah stok secara otomatis. (`REQ-F-INV-012`)                                                                                                                                              |
| `AC-INV-013` | **Given** riwayat penjualan dan stok tersedia, **when** sistem menyajikan daftar kulakan, **then** sistem tidak menghasilkan prediksi otomatis atau jumlah pembelian rekomendasi dari riwayat penjualan. (`REQ-F-INV-013`)                                                                                                                                                                          |
| `AC-INV-015` | **Given** Kasir mencoba menyesuaikan stok atau mencatat barang rusak/hilang, **when** permintaan mencapai backend, **then** backend menolak operasi; Pemilik dapat menjalankannya sesuai otorisasi. Pengelolaan produk/harga dan pembelian ditangani PRD/PUR. (`REQ-F-INV-015`, `CON-10`)                                                                                                                                 |
| `AC-INV-016` | **Given** stok suatu produk mencapai nol, **when** perubahan stok disimpan, **then** notifikasi stok habis ditampilkan di dalam aplikasi dan daftar stok rendah tetap tersedia pada halaman persediaan; kanal eksternal tidak digunakan. (`REQ-F-INV-016`)                                                                                                                                          |
| `AC-INV-017` | **Given** katalog berisi produk sembako, galon siap jual, dan LPG siap jual, **when** stok ditampilkan, **then** saldo siap jual ketiganya terpisah; sistem tidak mewajibkan pelacakan galon pada pelanggan atau tabung LPG kosong. (`REQ-F-INV-017`)                                                                                                                                               |

## Aturan yang telah diputuskan

- Pemilihan batch mengikuti kondisi fisik dan keputusan operasional; sistem tidak memaksakan urutan berdasarkan umur batch (`CON-05`). Setiap batch yang benar-benar dikeluarkan tetap dicatat agar harga modal dan HPP dapat ditelusuri.
- Harga jual disimpan per batch; perubahan harga berlaku pada batch baru dan tidak mengubah harga jual batch lama atau transaksi historis ([Decision Log #5](../../decision-log.md)).
- Pemilik menutup penanda konflik offline setelah menghitung stok fisik dan mencatat penyesuaian dengan alasan. Transaksi dan riwayat asal tidak dibatalkan atau dihapus.
- Notifikasi stok habis dan pengeluaran hanya ditampilkan di dalam aplikasi.
- Hanya beras 50 kg ke kilogram yang menggunakan konversi satuan saat ini. Faktor konversi disimpan sebagai data satuan produk; produk lain tidak memerlukan konversi.
