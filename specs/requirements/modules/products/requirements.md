# Product (PRD) — Requirements

> Kebutuhan katalog produk, satuan, dan harga. Aturan lintas modul mengikuti Constitution.

## Cakupan dan aktor

PRD mengelola identitas dan detail produk per unit usaha, satuan dasar serta satuan pembelian alternatif, harga saat ini, riwayat perubahan harga, dan status aktif produk. Pemilik mengelola produk dan harga. Pemilik dan Kasir dapat mencari serta melihat representasi produk sesuai hak akses; data yang diberikan kepada Kasir tidak memuat harga modal.

Kategori dan identitas unit usaha dimiliki MST. Batch persediaan dan harga aktual per batch dimiliki INV. PRD tidak mengelola saldo stok, kulakan, atau transaksi penjualan.

## Kebutuhan fungsional

| ID              | Pernyataan kebutuhan                                                                                                                                                                    | Prioritas |
| --------------- | --------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | --------- |
| `REQ-F-PRD-001` | Sistem **HARUS** mengizinkan Pemilik menambah produk dengan nama, kategori, unit usaha, satuan pembelian, satuan penjualan, faktor konversi, harga modal, harga jual, dan stok minimum. | Wajib     |
| `REQ-F-PRD-002` | Sistem **HARUS** mengizinkan Pemilik mengubah detail produk dan menonaktifkan produk yang tidak lagi dijual.                                                                            | Wajib     |
| `REQ-F-PRD-003` | Sistem **HARUS** membatasi perubahan harga jual dan harga modal hanya kepada Pemilik.                                                                                                   | Wajib     |
| `REQ-F-PRD-004` | Sistem **HARUS** menyimpan riwayat perubahan harga beserta waktu dan pengguna yang mengubahnya.                                                                                         | Wajib     |
| `REQ-F-PRD-005` | Sistem **HARUS** mendukung satuan pembelian yang berbeda dari satuan penjualan melalui faktor konversi yang ditentukan Pemilik.                                                         | Wajib     |
| `REQ-F-PRD-006` | Sistem **HARUS** mendukung produk yang dibeli per karung 50 kg dan dijual per kilogram dengan konversi stok yang sesuai.                                                                | Wajib     |
| `REQ-F-PRD-007` | Sistem **HARUS** memisahkan produk dan persediaan berdasarkan unit usaha sembako, air galon, dan LPG.                                                                                   | Wajib     |
| `REQ-F-PRD-008` | Sistem **HARUS** menolak kode/nama identifikasi produk yang duplikat dalam unit usaha yang sama apabila identifikasi tersebut digunakan.                                                | Wajib     |
| `REQ-F-PRD-009` | Sistem **HARUS** mempertahankan data produk yang telah memiliki riwayat transaksi dan hanya mengizinkan penonaktifan, bukan penghapusan permanen.                                       | Wajib     |
| `REQ-F-PRD-010` | Sistem **HARUS** menampilkan harga produk kepada Kasir agar Kasir tidak perlu menghubungi Pemilik untuk menanyakan harga.                                                               | Wajib     |
| `REQ-F-PRD-011` | Sistem **DAPAT** menyediakan impor data produk awal dari berkas CSV pada tahap implementasi.                                                                                            | Dapat     |

## Kebutuhan lintas modul

| ID                                                | Dampak pada PRD                                                                                                                        |
| ------------------------------------------------- | -------------------------------------------------------------------------------------------------------------------------------------- |
| `REQ-F-SAL-002`, `REQ-F-SAL-003`                  | Katalog dapat dicari berdasarkan nama/kategori dan dapat menyertakan barcode bila tersedia; pencarian berlaku pada unit terpilih.      |
| `REQ-F-INV-002`, `REQ-F-INV-014`                  | PUR memakai identitas produk dan satuan untuk pembelian serta riwayatnya.                                                              |
| `REQ-F-INV-004`–`REQ-F-INV-006`                   | INV menyimpan harga modal dan harga jual pada batch; harga batch lama tidak berubah ketika nilai harga produk atau batch baru berubah. |
| `REQ-F-AUD-005`                                   | Batas stok minimum ditetapkan pada produk oleh Pemilik dan dipakai INV untuk menentukan status stok.                                   |
| `REQ-F-AUD-001`, `REQ-F-AUD-002`, `REQ-F-AUD-003` | Perubahan produk dan harga yang termasuk tindakan penting harus dapat ditelusuri melalui AUD.                                          |
| `REQ-NFR-CON-01`, `CON-02`                        | Produk dan kategori terikat pada unit usaha; data lintas unit tidak boleh tercampur.                                                   |
| `REQ-NFR-CON-05`, `CON-01`, `CON-05`              | Harga uang disimpan sebagai Rupiah utuh; HPP dan harga aktual yang terjual mengikuti batch yang benar-benar dikeluarkan.               |

## Acceptance Criteria

| ID           | Kriteria penerimaan                                                                                                                                                                                                                                                                                                                                            |
| ------------ | -------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `AC-PRD-001` | **Given** Pemilik membuat produk, **when** seluruh atribut wajib, unit usaha, dan kategori valid diberikan, **then** produk tersimpan pada unit tersebut dengan identitas yang dapat dipakai modul lain. Kategori dari unit berbeda atau kategori nonaktif ditolak backend. (`REQ-F-PRD-001`, `REQ-F-PRD-007`, `CON-02`)                                       |
| `AC-PRD-002` | **Given** produk memiliki satuan dasar dan satuan pembelian alternatif, **when** kuantitas pembelian dikonversi, **then** kuantitas hasil dinyatakan dalam satuan dasar dengan faktor konversi produk yang tersimpan. Untuk beras, satu karung 50 kg setara dengan 50 kilogram. (`REQ-F-PRD-005`, `REQ-F-PRD-006`, `CON-05`)                                   |
| `AC-PRD-003` | **Given** Pemilik mengubah detail produk, **when** perubahan valid disimpan, **then** perubahan hanya berlaku pada data produk yang diizinkan, identitas unit tetap konsisten, dan perubahan penting mencatat aktor serta waktu melalui AUD. (`REQ-F-PRD-002`, `CON-02`, `CON-12`)                                                                             |
| `AC-PRD-004` | **Given** pengguna mencoba mengubah harga modal atau harga jual, **when** permintaan diproses backend, **then** hanya Pemilik yang dapat melanjutkan; Kasir ditolak tanpa perubahan data. (`REQ-F-PRD-003`, `CON-10`)                                                                                                                                          |
| `AC-PRD-005` | **Given** harga produk berubah, **when** perubahan disimpan, **then** nilai sebelum dan sesudah, waktu, serta pelaku tercatat dalam riwayat harga dan audit; harga historis transaksi dan batch yang telah ada tidak berubah. Harga jual aktual tetap ditentukan oleh batch yang dikeluarkan. (`REQ-F-PRD-004`, `REQ-F-INV-006`, `CON-04`, `CON-05`, `CON-12`) |
| `AC-PRD-006` | **Given** produk dibuat atau diperbarui pada unit yang sama, **when** nama, kode, atau barcode yang digunakan berbenturan dengan identitas produk lain pada unit itu, **then** backend menolak duplikasi; identitas yang sama pada unit usaha berbeda tidak mencampur katalog. (`REQ-F-PRD-008`, `REQ-F-PRD-007`, `CON-02`)                                    |
| `AC-PRD-007` | **Given** produk telah dirujuk transaksi atau riwayat persediaan, **when** Pemilik tidak lagi menjualnya, **then** produk dapat dinonaktifkan tetapi tidak dihapus permanen dan referensi historis tetap dapat dibaca. (`REQ-F-PRD-002`, `REQ-F-PRD-009`, `CON-04`)                                                                                            |
| `AC-PRD-008` | **Given** Kasir mencari produk pada unit terpilih, **when** produk aktif ditemukan, **then** nama, satuan penjualan, dan harga jual yang berlaku untuk penjualan ditampilkan tanpa harga modal. (`REQ-F-PRD-010`, `CON-10`)                                                                                                                                    |
| `AC-PRD-009` | **Given** Pemilik atau Kasir mencari produk, **when** filter nama/kategori diterapkan, **then** hasil hanya mencakup katalog unit yang diminta; produk nonaktif tidak ditawarkan untuk transaksi baru. (`REQ-F-SAL-002`, `REQ-F-PRD-007`, `CON-02`)                                                                                                            |
| `AC-PRD-010` | **Given** fitur impor CSV tersedia, **when** berkas berisi data tidak valid atau identitas duplikat, **then** baris yang ditolak dilaporkan dengan alasan dan tidak membuat produk parsial; ketersediaan fitur ini tetap opsional. (`REQ-F-PRD-011`, `CON-03`)                                                                                                 |

## Batas modul

- PRD memiliki produk, satuan produk, dan riwayat perubahan harga.
- MST memiliki unit usaha dan kategori. Produk wajib merujuk unit yang valid dan kategori aktif dari unit yang sama.
- INV memiliki batch, kuantitas stok, dan harga perolehan serta harga jual pada batch. Mengubah data harga produk tidak menulis ulang batch atau transaksi historis.
- Barcode bersifat opsional. Pemindaian barcode bukan syarat agar katalog dapat dicari.
- Impor CSV merupakan kemampuan opsional; tidak menjadi prasyarat pengelolaan produk.
