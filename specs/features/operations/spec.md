# Feature Spec: OPS — Operasional Harian (Issue #16)

- **Issue**: `#16` (`OPS — Operasional harian`)
- **Sumber kanonis**:
  - `specs/requirements/modules/operations/requirements.md` (`REQ-F-OPS-001` s.d. `REQ-F-OPS-012`, `AC-OPS-001` s.d. `AC-OPS-013`)
  - `specs/requirements/modules/operations/design.md`
  - `specs/requirements/decision-log.md` (`#6`, `#12`)
  - `specs/00-constitution.md` (`CON-01`–`CON-04`, `CON-07`, `CON-10`, `CON-12`–`CON-16`)
  - `contracts/paths/operations.yaml`, `contracts/schemas/operations.yaml`
- **Dependensi**: `SAL` (`#9`), `INV` (`#7`), `FIN` (`#11`), `MST` (`#3`), `AUD` (`#3`).

## Ruang Lingkup

1. **Status Operasional per Unit Usaha & Tanggal WIB (`REQ-F-OPS-001`, `002`, `009`, `012`, `CON-02`, `CON-13`)**:
   - Satu unit usaha maksimal memiliki satu record operasional per `operation_date` (unique constraint `(business_unit_id, operation_date)`).
   - Unit usaha lain (`SEMBAKO`, `GALON`, `LPG`) memiliki siklus operasional terpisah.
   - Tidak ada konsep shift kasir tetap (`REQ-F-OPS-012`).
   - `GET /daily-operations`: dapat dibaca Pemilik dan Kasir untuk melihat status (`open`, `closed`, `non_operational`) dan riwayat penutupan.
   - `POST /daily-operations/open`: **khusus Pemilik**; mencatat waktu server (`opened_at`), aktor (`opened_by`), unit, tanggal bisnis, `opening_balance` (`BIGINT >= 0`), meneruskan saldo awal ke `FinanceApi.recordOpeningBalance` tanpa penggandaan, dan mencatat `audit_logs`. Duplikat unit+tanggal ditolak `409 ALREADY_OPEN`.
   - `POST /daily-operations/non-operational`: **khusus Pemilik**; menandai hari tidak beroperasi (`status = 'non_operational'`) tanpa membuat transaksi penjualan; duplikat unit+tanggal ditolak `409 ALREADY_OPEN`.
2. **Ringkasan Penutupan & Rekonsiliasi Kas Fisik (`REQ-F-OPS-003`–`008`, `010`, `AC-OPS-003`–`010`, `AC-OPS-013`, Decision Log #6)**:
   - `GET /daily-operations/{id}/closing-summary`: **khusus Pemilik**; menghimpun ringkasan unit & tanggal dari `FinanceApi.getUnitCashSummary`, `SalesApi.summarizeDailySales`, dan `InventoryApi.countLowOrEmptyStock` (`opening_balance`, `total_sales`, `transaction_count`, `cash_received`, `receivable_payments`, `bon_created`, `expenses`, `owner_withdrawals`, `stock_purchases`, `transfers_net`, `expected_cash`, `low_or_empty_stock_count`, `pending_sync_count`).
   - `POST /daily-operations/{id}/close`: **khusus Pemilik**, dapat dilakukan kapan saja setelah rekap ditinjau (`Decision Log #6`).
   - Menghitung `cash_difference = physical_cash - expected_cash`.
   - Bila `cash_difference != 0`, `difference_reason` wajib diisi (`422 VALIDATION_ERROR`) dan selisih dicatat melalui `FinanceApi.recordCashDifference` sebagai jenis aktivitas `cash_difference` (bukan pengeluaran operasional, `REQ-F-FIN-011`).
   - Menyimpan snapshot penutupan (`closed_by`, `closed_at`, `expected_cash`, `physical_cash`, `cash_difference`, `difference_reason`) dan mencatat `audit_logs` (`DAILY_OPERATION_CLOSED`). Riwayat penutupan tidak pernah dihapus (`CON-04`).
3. **Koreksi Operasional Hari yang Sudah Ditutup (`REQ-F-OPS-011`, `AC-OPS-011`, `CON-04`, `CON-10`, `CON-12`, Decision Log #12)**:
   - `POST /daily-operations/{id}/corrections`: **khusus Pemilik** (Kasir ditolak `403 FORBIDDEN`).
   - Hanya berlaku pada hari berstatus `closed` (`409` jika belum ditutup atau `non_operational`).
   - Alasan koreksi wajib diisi; menyimpan catatan append-only di `daily_operation_corrections` berisi `before_state`, `after_state`, `reason`, `corrected_by`, `corrected_at`, menulis selisih penyesuaian ke `FIN` bila `opening_balance` atau `cash_difference` berubah, mempertahankan status `closed`, serta mencatat `audit_logs` (`DAILY_OPERATION_CORRECTED`).
4. **Frontend `/operations`**:
   - Pemilik: membuka operasional harian + saldo awal per unit, menandai hari non-operasional, meninjau ringkasan penutupan lengkap (transaksi, kas, bon, pengeluaran, stok menipis/habis, peringatan transaksi tertunda), menutup hari dengan input kas fisik & alasan selisih, serta mengoreksi hari yang sudah ditutup dengan alasan & riwayat koreksi.
   - Kasir: hanya melihat status operasional per unit (read-only) tanpa tombol buka, tutup, non-operasional, atau koreksi (`CON-10`).
