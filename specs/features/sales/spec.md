# Feature Spec: SAL — Penjualan (Issue #9)

- **Issue**: `#9` (`SAL — Penjualan`)
- **Sumber kanonis**:
  - `specs/requirements/modules/sales/requirements.md` (`REQ-F-SAL-001` s.d. `REQ-F-SAL-020`, `AC-SAL-001` s.d. `AC-SAL-020`)
  - `specs/requirements/modules/sales/design.md`
  - `specs/requirements/decision-log.md` (`D-00`, `#3`, `#5`, `#8`, `#12`)
  - `specs/00-constitution.md` (`CON-01`–`CON-06`, `CON-08`–`CON-10`, `CON-12`–`CON-16`)
  - `contracts/paths/sales.yaml`, `contracts/schemas/sales.yaml`
- **Dependensi**: `PRD` (`#4`) + `INV` (`#7`) + `MST` (`#3`) + `AUD` (`#3`); menerbitkan event penjualan/pembatalan/koreksi untuk `CRD` (`#10`) dan `FIN` (`#11`) tanpa siklus modul.

## Ruang Lingkup

1. **Pencatatan Penjualan Atomik (`REQ-F-SAL-001`–`015`, `018`, `019`, `CON-01`–`03`, `CON-05`)**:
   - Pemilik dan Kasir dapat membuat transaksi penjualan pada satu unit usaha terpilih (`business_unit_id` UUID).
   - Identitas kasir diambil dari sesi terautentikasi di server (`REQ-F-SAL-019`, `CON-10`), bukan dari perangkat.
   - Tidak ada field diskon (`REQ-F-SAL-018`) dan tidak ada harga dari klien; server menghitung harga dari batch persediaan aktual yang dialokasikan melalui `InventoryApi.allocateStock` (`REQ-F-SAL-008`, `CON-05`).
   - Mendukung `preferred_batch_id` opsional per item untuk pemilihan batch fisik sesuai `CON-05` & Decision Log #5.
   - Saat online (`POST /sales`), stok kurang ditolak `409 CONFLICT` (`INSUFFICIENT_STOCK`) secara atomik tanpa data parsial (`CON-03`).
   - Mendukung pembayaran tunai penuh, bon penuh (`cash_amount = 0`), dan kombinasi tunai + bon (`REQ-F-SAL-009`):
     - `bon_amount = total_amount - cash_amount`
     - `bon_amount > 0` wajib menyertakan `customer_id` (`422 VALIDATION_ERROR`, `AC-SAL-009`).
     - `cash_amount > 0` wajib menyertakan `cash_received >= cash_amount` (`422 VALIDATION_ERROR`, `AC-SAL-011`).
     - `change_amount = cash_received - cash_amount` (`AC-SAL-010`).
   - Semua nilai uang disimpan sebagai `BIGINT` Rupiah utuh (`CON-01`).
   - Nomor transaksi unik (`SAL-YYYYMMDD-NNNNNN` berbasis tanggal operasional WIB `Asia/Jakarta`, `CON-13`).
2. **Idempotensi & Deteksi Konflik Payload (`REQ-F-SAL-014`, `AC-SAL-014`, `CON-08`)**:
   - `client_uuid` wajib unik per transaksi.
   - Retry dengan `client_uuid` dan isi payload sama mengembalikan transaksi awal dengan HTTP `200 OK` tanpa membuat transaksi atau pengurangan stok ganda.
   - `client_uuid` sama dengan isi payload berbeda ditolak `409 CONFLICT` (`IDEMPOTENCY_CONFLICT`).
3. **Hak Akses & Privasi Kasir (`CON-10`, `AC-SAL-016`, `AC-SAL-020`)**:
   - `GET /sales` dan `GET /sales/{id}`: Kasir hanya melihat transaksi miliknya sendiri (parameter `cashier_id` diabaikan; akses transaksi kasir lain ditolak `403 FORBIDDEN`). Pemilik melihat seluruh transaksi.
   - `allocations[].unit_cost` hanya dikirim untuk Pemilik; selalu `null` bagi Kasir (`CON-10`).
4. **Pembatalan Beralasan (`REQ-F-SAL-016`, `017`, `AC-SAL-016`, `017`, `CON-04`, `Decision Log D-00`)**:
   - `POST /sales/{id}/cancel` **khusus Pemilik** (Kasir ditolak `403 FORBIDDEN`).
   - Alasan wajib diisi; transaksi asal tidak dihapus permanen, status berubah menjadi `cancelled`, catatan pembatalan disimpan di `sale_cancellations`, stok dikembalikan ke batch asal via `InventoryApi.reverseSaleAllocation`, audit dicatat (`SALE_CANCELLED`), dan event `SaleCancelledEvent` diterbitkan untuk `CRD`/`FIN`.
5. **Koreksi Beralasan (`REQ-F-SAL-020`, `AC-SAL-020`, `CON-04`, `CON-12`, `Decision Log D-00` & `#12`)**:
   - `POST /sales/{id}/corrections`: Pemilik dapat mengoreksi transaksi mana saja yang berstatus `completed`; Kasir dapat mengoreksi transaksi miliknya sendiri pada hari operasional WIB yang sama (transaksi kasir lain atau hari sebelumnya ditolak `403 FORBIDDEN`).
   - Membalik alokasi stok lama, mengalokasikan stok baru secara atomik, menjaga `sale_items` tetap append-only lewat `revision`/`is_current`, mencatat nilai sebelum/sesudah + alasan + pelaku + waktu di `sale_corrections` dan `audit_logs` (`SALE_CORRECTED`), serta menerbitkan `SaleCorrectedEvent`.
6. **Event Lintas Modul (`CRD` & `FIN`)**:
   - Menerbitkan `SaleCompletedEvent`, `SaleCancelledEvent`, dan `SaleCorrectedEvent` dalam transaksi agar modul `CRD` (#10) dan `FIN` (#11) dapat mengonsumsi tanpa menciptakan dependensi siklik.
7. **Frontend `/sales`**:
   - Antarmuka kasir responsif (HP Android & laptop) berbahasa Indonesia: pilih unit usaha, cari produk (nama, kategori, barcode + pemindai kamera opsional), keranjang multi-item tanpa diskon, pratinjau total/kembalian/sisa bon, status pengiriman & retry memakai `client_uuid` sama (`CON-08`, `CON-09`), ringkasan transaksi setelah pengakuan server, serta tab Riwayat Penjualan dengan detail, koreksi beralasan, dan pembatalan beralasan khusus Pemilik.
