# Feature Spec: INV — Batch dan Persediaan (Issue #7)

- **Issue**: `#7` (`INV — Batch dan persediaan`)
- **Sumber kanonis**:
  - `specs/requirements/modules/inventory/requirements.md` (`REQ-F-INV-001`–`017`)
  - `specs/requirements/modules/inventory/design.md`
  - `specs/00-constitution.md` (`CON-01`–`CON-05`, `CON-07`, `CON-10`, `CON-12`–`CON-15`)
  - `contracts/paths/inventory.yaml`, `contracts/schemas/inventory.yaml`
- **Dependensi**: `MST` (`#3`) + `PRD` (`#4`).

## Ruang Lingkup

1. **Sumber Kebenaran Saldo & Batch (`REQ-F-INV-001`, `REQ-F-INV-004`–`006`, `REQ-F-INV-017`)**:
   - Menyimpan batch persediaan (`inventory_batches`) dengan `business_unit_id`, `product_id`, `initial_qty`, `remaining_qty`, `unit_cost`, `selling_price`, `received_at`, `source_type`, dan `is_deficit`.
   - Saldo stok per produk diturunkan dari batch pada unit usaha terkait; stok `SEMBAKO`, `GALON`, dan `LPG` terpisah mutlak (`CON-02`).
   - Batch normal tidak boleh memiliki `remaining_qty < 0`. Batch defisit hanya dipakai saat konflik sinkronisasi offline dan otomatis memicu `stock_review_flags` berstatus `open`.
   - Harga modal dan harga jual tersimpan per batch sehingga perubahan harga batch baru tidak mengubah batch lama atau transaksi historis (`AC-INV-006`).
2. **Pemilihan Batch Fisik & Ledger Pergerakan (`REQ-F-INV-005`, `REQ-F-INV-009`)**:
   - Sistem tidak memaksakan urutan pengeluaran berdasarkan tanggal penerimaan (`CON-05`); pemanggil (penyesuaian/penjualan) dapat menentukan `batch_id` fisik tertentu atau mengalokasikan dari batch tersedia, dan setiap alokasi mencatat `batch_id`, kuantitas, `unit_cost`, serta `selling_price` aktual untuk HPP dan audit.
   - Setiap perubahan stok wajib menulis ledger `stock_movements` secara append-only (`opening`, `purchase`, `sale`, `sale_cancel`, `adjustment`, `damaged`, `lost`) secara atomik (`CON-03`).
3. **Penyesuaian Stok & Barang Rusak/Hilang (`REQ-F-INV-007`, `REQ-F-INV-008`, `REQ-F-INV-015`)**:
   - Khusus Pemilik (`CON-10`); Kasir ditolak `403 FORBIDDEN`.
   - `reason` wajib diisi (alasan kosong ditolak `422`).
   - `correction` positif wajib menyertakan `unit_cost >= 0` dan membuat batch baru (`source_type = 'adjustment'`).
   - `damaged`, `lost`, dan `correction` negatif mengurangi stok dari `batch_id` yang dipilih atau batch tersedia; ditolak `409 INSUFFICIENT_STOCK` bila saldo tidak mencukupi.
   - Mencatat `stock_adjustments`, `stock_movements`, dan `audit_logs` secara atomik (`CON-03`, `CON-12`).
4. **Stok Minimum, Status Stok, & Notifikasi Habis (`REQ-F-INV-010`, `REQ-F-INV-011`, `REQ-F-INV-016`)**:
   - Status stok diturunkan otomatis: `habis` bila `stock_qty <= 0`, `rendah` bila `0 < stock_qty <= min_stock`, dan `aman` bila `stock_qty > min_stock`.
   - Endpoint `GET /inventory/stock` (Pemilik & Kasir) dan `GET /inventory/low-stock` (khusus Pemilik).
   - Ketika perubahan stok membuat saldo produk mencapai `0`, modul menerbitkan domain event `StockDepletedEvent` untuk notifikasi dalam aplikasi (`AC-INV-016`).
5. **Daftar Belanja Kulakan Manual (`REQ-F-INV-012`, `REQ-F-INV-013`)**:
   - Pemilik mengelola item daftar belanja (`GET/POST /shopping-list`, `PATCH /shopping-list/{id}`) secara manual dengan status `pending`, `purchased`, atau `cancelled`.
   - Tidak ada prediksi otomatis atau rekomendasi jumlah pembelian dari riwayat penjualan (`AC-INV-013`).
   - Perubahan daftar belanja tidak otomatis membuat pembelian atau mengubah saldo stok.
6. **Penanda Konflik Stok (`REQ-F-OFF-008`)**:
   - Pemilik melihat (`GET /stock-review-flags`) dan menutup penanda (`POST /stock-review-flags/{id}/resolve`) dengan `resolution_note` wajib dan pencatatan audit; transaksi asal tidak dihapus.
7. **API Publik Lintas Modul (`InventoryApi`)**:
   - Menyediakan kontrak publik untuk penerimaan barang dari PUR (`receiveStock`), alokasi pengeluaran stok dari SAL/SYNC (`allocateStock`), dan pembalikan pembatalan penjualan (`reverseSaleAllocation`).

## Kriteria Penerimaan Ringkas

- `AC-INV-001`–`AC-INV-017` sesuai `specs/requirements/modules/inventory/requirements.md`.
- Operasi tulis (`POST /stock-adjustments`, `POST/PATCH /shopping-list`, `POST /stock-review-flags/{id}/resolve`) dan data sensitif (`/inventory/low-stock`, `/inventory/movements`, `/stock-adjustments`, `/products/{id}/batches`, `/shopping-list`, `/stock-review-flags`) hanya dapat diakses Pemilik (`403` untuk Kasir).
- Halaman frontend `/inventory` menampilkan stok per unit untuk Pemilik dan Kasir, serta tab Penyesuaian, Pergerakan, Batch, Daftar Kulakan Manual, dan Tinjauan Konflik khusus Pemilik.
