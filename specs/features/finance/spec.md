# Feature Spec: FIN — Kas dan Ledger Keuangan (Issue #11)

- **Issue**: `#11` (`FIN — Kas dan ledger keuangan`)
- **Sumber kanonis**:
  - `specs/requirements/modules/finance/requirements.md` (`REQ-F-FIN-001` s.d. `REQ-F-FIN-015`, `AC-FIN-001` s.d. `AC-FIN-015`)
  - `specs/requirements/modules/finance/design.md`
  - `specs/requirements/decision-log.md` (`D-00`, `#6`, `#7`, `#9`)
  - `specs/00-constitution.md` (`CON-01`–`CON-04`, `CON-06`–`CON-08`, `CON-10`, `CON-12`–`CON-16`)
  - `contracts/paths/finance.yaml`, `contracts/schemas/finance.yaml`
- **Dependensi**: `SAL` (`#9`), `CRD` (`#10`), `PUR` (`#8`), `MST` (`#3`), `AUD` (`#3`); menerbitkan `ExpenseRecordedEvent` untuk `NTF` dan menyediakan `FinanceApi` untuk `OPS` (`#16`) & `RPT` tanpa siklus modul.

## Ruang Lingkup

1. **Ledger Kas Append-Only per Unit Usaha (`REQ-F-FIN-001`, `012`, `013`, `CON-01`, `CON-02`, `CON-04`)**:
   - Setiap pergerakan kas disimpan append-only pada `cash_transactions` dengan `business_unit_id` UUID, `txn_type`, `amount` (`BIGINT` bertanda: `+` masuk, `-` keluar), `operation_date` (tanggal WIB), `occurred_at` (UTC), `source_type`, `source_id`, `created_by`, dan `note`.
   - `GET /cash/balances` dan `GET /cash/transactions` **khusus Pemilik** (`CON-10`); saldo tiap unit usaha selalu ditampilkan terpisah, tidak digabung (`AC-FIN-001`, `AC-FIN-012`).
2. **Integrasi Otomatis Event `SAL`, `CRD`, dan `PUR` (`REQ-F-FIN-004`, `005`, `008`, `015`, `CON-03`, `CON-06`)**:
   - `SaleCompletedEvent`: mencatat `sale_cash` (`+cashAmount`) hanya bila `cashAmount > 0`; porsi bon tidak pernah masuk kas sebelum dibayar (`AC-FIN-004`, `AC-FIN-015`).
   - `SaleCancelledEvent`: mencatat `sale_refund` (`-cashRefundAmount`) bila ada porsi tunai.
   - `SaleCorrectedEvent`: mencatat `sale_correction` (`newCashAmount - oldCashAmount`) bila porsi tunai berubah.
   - `ReceivablePaymentRecordedEvent`: mencatat `receivable_payment` (`+amount`) pada unit usaha asal bon (`AC-FIN-005`, `CON-06`).
   - `StockPurchasePaidEvent`: mencatat `stock_purchase` (`-totalCost`) hanya ketika pembelian benar-benar dibayar dari kas (`paid_from_cash = true`); pembelian persediaan tetap dipisahkan dari pengeluaran operasional dan bukan HPP (`AC-FIN-008`, Decision Log #9).
3. **Pengeluaran Operasional (`REQ-F-FIN-006`, `008`, `014`, `AC-FIN-006`, `AC-FIN-014`, Decision Log D-00)**:
   - `POST /expenses` dan `GET /expenses` diizinkan untuk **Pemilik dan Kasir** (Kasir pada `GET /expenses` hanya melihat pengeluaran yang dicatatnya sendiri).
   - Mendukung idempotensi `client_uuid` (`200 OK` replay / `409 IDEMPOTENCY_CONFLICT` jika payload berbeda), menulis ledger `expense` (`-amount`), `audit_logs`, dan menerbitkan `ExpenseRecordedEvent` untuk notifikasi Pemilik dalam aplikasi.
4. **Penarikan Rumah Tangga (`REQ-F-FIN-007`, `008`, `AC-FIN-007`, Decision Log D-00)**:
   - `POST /owner-withdrawals` dan `GET /owner-withdrawals` **khusus Pemilik** (Kasir ditolak `403 FORBIDDEN`).
   - Mendukung idempotensi `client_uuid`, menulis ledger `owner_withdrawal` (`-amount`) terpisah dari pengeluaran operasional dan pembelian persediaan, serta mencatat `audit_logs`.
5. **Transfer Kas Antarunit (`REQ-F-FIN-009`, `010`, `AC-FIN-009`, `AC-FIN-010`, `CON-03`, `CON-06`)**:
   - `POST /cash-transfers` dan `GET /cash-transfers` **khusus Pemilik** (Kasir ditolak `403 FORBIDDEN`).
   - Unit asal dan tujuan wajib berbeda (`422` jika sama); membuat pasangan `transfer_out` (`-amount` di unit asal) dan `transfer_in` (`+amount` di unit tujuan) dalam satu transaksi atomik. Tidak dihitung sebagai pendapatan maupun beban.
6. **Dukungan `FinanceApi` untuk `OPS` (#16) (`REQ-F-FIN-002`, `003`, `011`)**:
   - Menyediakan kontrak publik untuk mencatat saldo awal (`opening_balance`), selisih kas (`cash_difference` — tidak digolongkan sebagai pengeluaran operasional), dan ringkasan kas per unit/rentang tanggal.
7. **Frontend `/finance`**:
   - Pemilik: melihat ringkasan saldo & kategori arus kas terpisah per unit (`GET /cash/balances`), buku kas (`GET /cash/transactions`), serta mencatat pengeluaran operasional, penarikan rumah tangga, dan transfer kas antarunit.
   - Kasir: hanya melihat formulir & daftar pengeluaran operasional miliknya sendiri tanpa saldo kas, buku kas, penarikan, ataupun transfer (`CON-10`).
