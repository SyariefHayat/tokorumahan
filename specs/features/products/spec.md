# Feature Spec: PRD — Produk dan Katalog

- **Modul**: Product (`PRD`)
- **Issue**: #4
- **Kebutuhan terkait**: `REQ-F-PRD-001`–`REQ-F-PRD-010`, `REQ-F-SAL-002`, `REQ-F-SAL-003`, `REQ-F-AUD-005`, `REQ-NFR-CON-01`, `REQ-NFR-CON-05`
- **Acceptance Criteria modul**: `AC-PRD-001`–`AC-PRD-009`
- **Constitution**: `CON-01`, `CON-02`, `CON-03`, `CON-04`, `CON-05`, `CON-07`, `CON-10`, `CON-12`, `CON-13`, `CON-14`, `CON-15`
- **Decision Log**: `#4` (satuan & konversi beras 50 kg → kg), `#5` (harga jual per batch, perubahan katalog tidak mengubah batch/transaksi historis)

## 1. Ringkasan

Menyediakan katalog produk per unit usaha (`SEMBAKO`, `GALON`, `LPG`), satuan pembelian alternatif dan faktor konversi ke satuan dasar (termasuk beras karung 50 kg → kg), pengelolaan harga modal & harga jual khusus Pemilik, riwayat perubahan harga append-only, penonaktifan produk tanpa penghapusan permanen, serta pencarian katalog yang menyembunyikan harga modal dari Kasir.

## 2. Cakupan

### Termasuk
1. **CRUD & penonaktifan produk** (tanpa endpoint `DELETE`):
   - `POST /api/v1/products` (khusus Pemilik): memvalidasi `business_unit_id` dan `category_id` (bila diisi) melalui `MasterApi` (hanya kategori aktif dari unit usaha yang sama), memvalidasi keunikan `name`, `code` (opsional), dan `barcode` (opsional) per unit usaha (`409 DUPLICATE_PRODUCT`), menyimpan satuan pembelian alternatif, mencatat entri awal `product_price_history`, dan menulis audit log secara atomik (`CON-03`, `CON-12`).
   - `PATCH /api/v1/products/{id}` (khusus Pemilik): mengubah detail produk, kategori (tetap tervalidasi pada unit asal), harga modal/jual, stok minimum, atau status `is_active` (`false` untuk menonaktifkan). Perubahan harga otomatis menambah baris append-only ke `product_price_history` dan `audit_logs` dalam transaksi yang sama tanpa mengubah batch/transaksi historis (`CON-04`, `CON-05`).
2. **Satuan pembelian alternatif & konversi**:
   - `PUT /api/v1/products/{id}/units` (khusus Pemilik): mengatur daftar `product_units` (`unit_name`, `factor_to_base > 0`, misal `karung` → `50.000` untuk `base_unit: kg`).
   - API publik `ProductApi.convertToBaseUnit(productId, unitName, quantity)` mengonversi kuantitas pembelian ke satuan dasar dengan presisi 3 digit desimal.
3. **Riwayat perubahan harga append-only**:
   - `GET /api/v1/products/{id}/price-history` (khusus Pemilik; Kasir ditolak `403 FORBIDDEN`): menampilkan riwayat nilai harga sebelum/sesudah, `changed_by`, dan `changed_at` (UTC, tampil WIB).
4. **Pencarian & detail katalog sesuai peran (`CON-10`)**:
   - `GET /api/v1/products` dan `GET /api/v1/products/{id}` (Pemilik & Kasir): mendukung filter `business_unit_id`, `q` (nama/kode), `category_id`, `barcode`, `is_active`, serta pagination `page`/`per_page`.
   - Pemilik menerima representasi `Product` (termasuk `current_cost_price`, `current_selling_price`, `min_stock`, `units`).
   - Kasir menerima representasi `ProductPublic` (`sale_price`, **tanpa** `current_cost_price`, **tanpa** `min_stock`) dan secara default hanya menerima produk aktif (`is_active = true`) agar produk nonaktif tidak ditawarkan pada transaksi baru (`AC-PRD-008`, `AC-PRD-009`).
5. **Frontend (`/products`)**:
   - Katalog responsif per unit usaha memakai klien Orval & skema Zod hasil generate, dengan pencarian nama/kode/barcode, filter kategori, modal/form tambah & ubah produk, pengaturan satuan konversi, riwayat harga (khusus Pemilik), serta tampilan aman tanpa harga modal untuk Kasir.

### Di luar cakupan
- Impor CSV (`REQ-F-PRD-011` bersifat opsional/Dapat, tidak termasuk cakupan Issue #4).
- Batch persediaan (`GET /products/{id}/batches`, milik INV #7) dan riwayat kulakan (`GET /products/{id}/purchase-history`, milik PUR #8).

## 3. Acceptance Criteria

| ID | Kriteria Penerimaan | Acuan |
| --- | --- | --- |
| `AC-PRD-001` | Pemilik membuat produk valid pada suatu unit; kategori dari unit berbeda atau nonaktif ditolak backend dan constraint FK database `(business_unit_id, category_id)`. | `REQ-F-PRD-001`, `REQ-F-PRD-007`, `CON-02` |
| `AC-PRD-002` | Satuan pembelian alternatif menyimpan `factor_to_base > 0`; konversi 1 karung 50 kg menghasilkan 50.000 kg; faktor <= 0 ditolak `422`. | `REQ-F-PRD-005`, `REQ-F-PRD-006`, `CON-05`, Decision Log #4 |
| `AC-PRD-003` | Pemilik mengubah detail produk dengan unit usaha tetap konsisten dan jejak audit `AUD` tercatat. | `REQ-F-PRD-002`, `CON-02`, `CON-12` |
| `AC-PRD-004` | Perubahan produk, harga, satuan, dan pembacaan riwayat harga dibatasi khusus Pemilik; Kasir ditolak `403 FORBIDDEN` tanpa mengubah data. | `REQ-F-PRD-003`, `CON-10` |
| `AC-PRD-005` | Perubahan harga modal/jual otomatis menulis `product_price_history` (nilai lama/baru, aktor, waktu UTC) dan `audit_logs` dalam transaksi yang sama. | `REQ-F-PRD-004`, `CON-01`, `CON-04`, `CON-12` |
| `AC-PRD-006` | Nama, kode, atau barcode duplikat pada unit yang sama ditolak `409 DUPLICATE_PRODUCT`; identitas sama pada unit berbeda diperbolehkan. | `REQ-F-PRD-008`, `REQ-F-PRD-007`, `CON-02` |
| `AC-PRD-007` | Tidak ada penghapusan permanen produk; penonaktifan (`is_active: false`) mempertahankan data historis untuk pembacaan. | `REQ-F-PRD-002`, `REQ-F-PRD-009`, `CON-04` |
| `AC-PRD-008` | Respons `GET /products` dan `GET /products/{id}` bagi Kasir hanya memuat `ProductPublic` (`sale_price`, tanpa `current_cost_price`). | `REQ-F-PRD-010`, `CON-10` |
| `AC-PRD-009` | Pencarian berdasarkan unit, nama/kode, kategori, dan barcode terisolasi per unit; produk nonaktif tidak ditawarkan pada pencarian default Kasir. | `REQ-F-SAL-002`, `REQ-F-SAL-003`, `REQ-F-PRD-007`, `CON-02` |
