# Master (MST) — Requirements

> Data induk unit usaha dan kategori produk yang menjadi acuan modul operasional.

## Cakupan dan aktor

MST menyediakan daftar tiga unit usaha dan mengelola kategori produk per unit. Pemilik dapat mengelola kategori; Pemilik dan Kasir dapat membaca pilihan unit dan kategori yang diperlukan untuk menjalankan tugasnya. Pengubahan nama, alamat, dan nomor kontak unit mengikuti modul Settings.

## Kebutuhan lintas modul

| ID               | Dampak pada MST                                                                                                                                   |
| ---------------- | ------------------------------------------------------------------------------------------------------------------------------------------------- |
| `REQ-F-PRD-007`  | Data produk dan persediaan dipisahkan menurut unit usaha sembako, air galon, dan LPG. MST menyediakan identitas unit yang dirujuk modul tersebut. |
| `REQ-F-PRD-001`  | Produk memiliki kategori dan unit usaha; kategori yang tersedia mengikuti unit yang dipilih.                                                      |
| `REQ-F-SAL-001`  | Penjualan memilih satu unit usaha sebelum transaksi dimulai. MST menyediakan daftar unit yang dapat dipilih.                                      |
| `REQ-F-AUD-004`  | Identitas unit dikelola Pemilik melalui Settings; MST menyediakan unit yang identitasnya ditampilkan.                                             |
| `REQ-NFR-CON-01` | Transaksi, stok, pembayaran, piutang, dan kas harus tetap terikat pada unit usaha yang sama.                                                      |

## Acceptance Criteria

| ID           | Kriteria penerimaan                                                                                                                                                                                                                                                                            |
| ------------ | ---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `AC-MST-001` | **Given** sistem baru disiapkan, **when** data awal master dimuat, **then** tersedia tepat tiga unit usaha: `SEMBAKO` (Toko Sembako), `GALON` (Air Galon), dan `LPG` (LPG 3 kg), masing-masing dengan identitas yang stabil. (`REQ-F-PRD-007`, `REQ-NFR-CON-01`)                               |
| `AC-MST-002` | **Given** Pemilik atau Kasir memilih konteks operasional, **when** daftar unit diminta, **then** sistem menampilkan unit yang tersedia dan konteks pilihan diteruskan oleh modul pemanggil; transaksi tidak dibuat tanpa unit yang valid. (`REQ-F-SAL-001`, `REQ-F-PRD-007`, `CON-02`)         |
| `AC-MST-003` | **Given** Pemilik mengelola kategori pada unit yang dipilih, **when** kategori dibuat, diperbarui, dinonaktifkan, atau dibaca, **then** kategori tetap terikat ke unit tersebut dan perubahan tulis dicatat dengan pelaku serta waktu. (`REQ-F-PRD-001`, `CON-10`, `CON-12`)                   |
| `AC-MST-004` | **Given** produk dibuat atau diperbarui untuk suatu unit, **when** kategori dipilih, **then** hanya kategori aktif dari unit yang sama yang dapat digunakan; kategori dari unit lain atau kategori tidak aktif ditolak backend. (`REQ-F-PRD-001`, `REQ-F-PRD-007`, `REQ-NFR-CON-01`, `CON-02`) |
| `AC-MST-005` | **Given** data produk atau operasi merujuk unit usaha, **when** data disimpan atau dibaca, **then** validasi memastikan unit rujukan ada dan data operasional terkait tetap terikat pada unit asalnya. (`REQ-F-PRD-007`, `REQ-NFR-CON-01`, `CON-02`)                                           |

## Batas modul

- MST memiliki data unit usaha dan kategori. PRD memiliki produk, satuan, dan harga; modul operasional tetap menjadi pemilik transaksi, stok, piutang, dan kas.
- Tiga unit awal ditentukan sebagai Toko Sembako, Air Galon, dan LPG 3 kg. Penambahan atau penghapusan unit usaha bukan bagian dari cakupan saat ini.
- Nama, alamat, dan nomor kontak unit diubah melalui Settings; identitas teknis unit tetap stabil ketika nama tampilan berubah.
- Data milik satu unit wajib membawa `business_unit_id`; data global bersama hanya boleh tanpa ID unit jika cakupannya eksplisit (`CON-02`).
