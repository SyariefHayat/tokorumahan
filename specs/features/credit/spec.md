# Feature Spec: CRD — Pelanggan dan Piutang (Issue #10)

- **Issue**: `#10` (`CRD — Pelanggan dan piutang`)
- **Sumber kanonis**:
  - `specs/requirements/modules/credit/requirements.md` (`REQ-F-CRD-001` s.d. `REQ-F-CRD-012`, `AC-CRD-001` s.d. `AC-CRD-013`)
  - `specs/requirements/modules/credit/design.md`
  - `specs/requirements/decision-log.md` (`#1`)
  - `specs/00-constitution.md` (`CON-01`–`CON-04`, `CON-06`–`CON-08`, `CON-10`, `CON-12`–`CON-16`)
  - `contracts/paths/credit.yaml`, `contracts/schemas/credit.yaml`
- **Dependensi**: `SAL` (`#9`) melalui domain event (`SaleCompletedEvent`, `SaleCancelledEvent`, `SaleCorrectedEvent`) + `SalesApi`; menerbitkan `ReceivablePaymentRecordedEvent` per unit usaha untuk `FIN` (`#11`) tanpa siklus modul.

## Ruang Lingkup

1. **Direktori Pelanggan Global (`REQ-F-CRD-001`–`003`, `AC-CRD-001`–`003`, `CON-02`)**:
   - Pelanggan bersifat global lintas unit usaha (tanpa `business_unit_id`): nama wajib, telepon/alamat/catatan opsional.
   - Pemilik dan Kasir dapat mencari (`GET /customers`), menambah (`POST /customers`), dan melihat detail pelanggan beserta total sisa piutang per unit (`GET /customers/{id}`).
   - Perubahan data atau penonaktifan pelanggan (`PATCH /customers/{id}`) khusus Pemilik (`CON-10`).
2. **Pembentukan Piutang Otomatis dari Penjualan Bon (`REQ-F-CRD-004`, `005`, `011`, `AC-CRD-004`, `005`)**:
   - `CRD` mendengarkan `SaleCompletedEvent`, `SaleCancelledEvent`, dan `SaleCorrectedEvent` dalam transaksi atomik yang sama (`CON-03`).
   - Setiap penjualan dengan `bon_amount > 0` memvalidasi pelanggan valid, membuat satu record `receivables` terpisah yang terikat ke `business_unit_id` asal penjualan, lalu mengaitkan `receivable_id` kembali ke penjualan melalui `SalesApi.attachReceivableId`.
   - Satu pelanggan dapat memiliki beberapa bon terbuka secara bersamaan (`REQ-F-CRD-004`).
   - Penjualan tunai penuh (`bon_amount = 0`) tidak membuat piutang.
3. **Daftar & Ringkasan Piutang per Unit (`REQ-F-CRD-010`, `012`, `AC-CRD-010`, `012`)**:
   - `GET /receivables` (filter `business_unit_id`, `customer_id`, `status`), `GET /receivables/summary` (total piutang per pelanggan per unit), dan `GET /receivables/{id}` (detail bon beserta riwayat alokasi pembayarannya).
4. **Pembayaran Bon Terpisah & Alokasi Decision Log #1 (`REQ-F-CRD-006`–`009`, `011`, `012`, `AC-CRD-006`–`013`, `CON-06`, `CON-08`)**:
   - `POST /receivable-payments` mencatat pembayaran bon terpisah dari penjualan (tidak pernah membuat penjualan baru) dan tidak mewajibkan tanggal jatuh tempo.
   - Idempotensi `client_uuid`: retry dengan payload sama mengembalikan `200 OK` tanpa alokasi ganda; `client_uuid` sama dengan payload berbeda ditolak `409 IDEMPOTENCY_CONFLICT`.
   - Aturan alokasi **Decision Log #1**:
     - Bila `allocations[]` diisi manual: validasi total alokasi == `amount`, seluruh bon milik pelanggan yang sama, dan tiap alokasi tidak melebihi sisa bon.
     - Bila otomatis: alokasikan terlebih dahulu ke `preferred_receivable_id` (jika dipilih), lalu kelebihannya ke bon terbuka pelanggan yang paling lama (`created_at ASC, id ASC`), termasuk lintas unit usaha.
     - Kelebihan bayar di atas total piutang terbuka ditolak `409 OVER_PAYMENT` tanpa saldo negatif.
   - Alokasi lintas unit dicatat sebagai baris `receivable_payments` terpisah per `business_unit_id` dalam satu transaksi atomik dan menerbitkan `ReceivablePaymentRecordedEvent` per unit untuk `FIN`.
   - Riwayat pembayaran (`GET /receivable-payments`) dan `audit_logs` bersifat append-only (`CON-04`, `CON-12`).
5. **Frontend `/credit`**:
   - Antarmuka responsif untuk Pemilik & Kasir: pencarian/tambah pelanggan global (edit/nonaktifkan khusus Pemilik), daftar & ringkasan piutang per unit/pelanggan, serta formulir pembayaran bon (memilih bon prioritas atau otomatis tertua, pratinjau alokasi, retry aman memakai `client_uuid` sama) dan riwayat pembayaran.
