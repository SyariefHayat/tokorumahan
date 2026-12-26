# Feature Spec: MST — Unit Usaha dan Kategori

- **Modul**: Master (`MST`)
- **Issue**: #3
- **Kebutuhan terkait**: `REQ-F-PRD-001`, `REQ-F-PRD-007`, `REQ-F-SAL-001`, `REQ-F-AUD-004`, `REQ-NFR-CON-01`
- **Acceptance Criteria modul**: `AC-MST-001`–`AC-MST-005`
- **Constitution**: `CON-02`, `CON-03`, `CON-04`, `CON-07`, `CON-10`, `CON-12`, `CON-13`, `CON-14`, `CON-15`

## 1. Ringkasan

Menyediakan data referensi tiga unit usaha tetap (`SEMBAKO`, `GALON`, `LPG`) serta pengelolaan kategori produk aktif/nonaktif yang terikat ketat pada masing-masing unit usaha. Modul bisnis (terutama PRD dan SAL) menggunakan API publik `MasterApi` dan constraint database untuk memastikan produk hanya dapat merujuk kategori aktif dari unit usaha yang sama.

## 2. Cakupan

### Termasuk
1. **Tiga unit usaha tetap** (`SEMBAKO` — `Toko Sembako`, `GALON` — `Air Galon`, `LPG` — `LPG 3 kg`) dengan UUID tetap dari migration `V2`:
   - `00000000-0000-0000-0000-000000000001` (`SEMBAKO`)
   - `00000000-0000-0000-0000-000000000002` (`GALON`)
   - `00000000-0000-0000-0000-000000000003` (`LPG`)
   - Tidak ada operasi penambahan atau penghapusan unit usaha.
2. **Endpoint daftar & pembaruan tampilan unit usaha**:
   - `GET /api/v1/business-units` (Pemilik & Kasir): mengembalikan daftar 3 unit usaha beserta metadata pagination.
   - `PATCH /api/v1/business-units/{id}` (khusus Pemilik): memperbarui nama tampilan (dan status aktif) unit tanpa mengubah `id` maupun `code`; mencatat jejak audit (`CON-12`).
3. **Pengelolaan kategori per unit usaha**:
   - `GET /api/v1/categories?business_unit_id=<uuid>&active_only=<bool>` (Pemilik & Kasir): membaca daftar kategori; mendukung filter unit usaha dan filter hanya kategori aktif.
   - `POST /api/v1/categories` (khusus Pemilik): menambah kategori baru pada unit usaha yang valid; menolak nama kategori duplikat (case-insensitive) dalam unit yang sama (`409 DUPLICATE_CATEGORY`); mencatat pelaku, waktu server, dan jejak audit (`CON-12`).
   - `PATCH /api/v1/categories/{id}` (khusus Pemilik): memperbarui nama dan/atau mengaktifkan/menonaktifkan (`is_active`) kategori sambil mempertahankan `business_unit_id` asal; mencatat pelaku, waktu server, dan jejak audit (`CON-12`).
4. **Validasi keterikatan unit & kategori (`MasterApi` + database constraint)**:
   - `MasterApi.requireBusinessUnit(UUID businessUnitId)` memastikan unit usaha valid dan ada (`AC-MST-005`).
   - `MasterApi.requireActiveCategoryInBusinessUnit(UUID businessUnitId, long categoryId)` memastikan kategori ada, berstatus aktif (`is_active = true`), dan berasal dari unit usaha yang sama (`AC-MST-004`).
   - Database menyediakan `UNIQUE (business_unit_id, id)` pada tabel `categories` sehingga modul PRD dapat menegakkan composite foreign key `(business_unit_id, category_id)` langsung di PostgreSQL (`CON-02`, `CON-03`).
5. **Jejak audit append-only (`CON-04`, `CON-12`)**:
   - Operasi tulis kategori dan perubahan unit usaha menulis catatan audit (`actor_user_id`, `business_unit_id`, `action`, `entity_type`, `entity_id`, `before_state`, `after_state`, `created_at`) dalam satu transaksi database yang sama melalui `AuditApi`.
6. **Frontend (`/master`)**:
   - Halaman pengelolaan unit usaha dan kategori per unit menggunakan klien Orval & skema Zod hasil generate.
   - Pemilik dan Kasir dapat melihat tiga unit usaha dan daftar kategori per unit; kontrol tambah/ubah/nonaktifkan kategori hanya tersedia bagi Pemilik (dan tetap ditegakkan di backend dengan `403 FORBIDDEN`).

### Di luar cakupan
- Pengelolaan produk, satuan, konversi, dan harga (Issue #4, modul PRD).
- Penambahan/penghapusan unit usaha baru.
- Pengaturan alamat/kontak usaha dan backup (modul Settings).

## 3. Acceptance Criteria

| ID | Kriteria Penerimaan | Acuan |
| --- | --- | --- |
| `AC-MST-001` | Tersedia tepat tiga unit usaha (`SEMBAKO`, `GALON`, `LPG`) dengan UUID tetap dari `V2`. | `REQ-F-PRD-007`, `REQ-NFR-CON-01` |
| `AC-MST-002` | Pemilik dan Kasir dapat membaca daftar unit (`GET /api/v1/business-units`) dan daftar kategori per unit (`GET /api/v1/categories`). | `REQ-F-SAL-001`, `REQ-F-PRD-007`, `CON-02` |
| `AC-MST-003` | Pemilik dapat membuat, mengubah nama, dan menonaktifkan/mengaktifkan kembali kategori pada suatu unit; kategori tetap terikat ke unit asal; Kasir ditolak `403 FORBIDDEN` tanpa mengubah data; perubahan tulis tercatat pada `audit_logs` bersama pelaku dan waktu server. | `REQ-F-PRD-001`, `CON-10`, `CON-12` |
| `AC-MST-004` | Validasi keterikatan kategori (`MasterApi.requireActiveCategoryInBusinessUnit`) hanya meloloskan kategori aktif dari unit usaha yang sama; kategori dari unit lain atau kategori nonaktif ditolak backend. | `REQ-F-PRD-001`, `REQ-F-PRD-007`, `REQ-NFR-CON-01`, `CON-02` |
| `AC-MST-005` | Validasi unit (`MasterApi.requireBusinessUnit` dan endpoint tulis kategori) menolak `business_unit_id` yang tidak dikenal tanpa membuat data parsial; perubahan nama unit mempertahankan UUID dan `code`. | `REQ-F-PRD-007`, `REQ-NFR-CON-01`, `CON-02` |
