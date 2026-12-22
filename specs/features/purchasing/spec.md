# Feature Spec: PUR — Pembelian / Kulakan (Issue #8)

- **Issue**: `#8` (`PUR — Pembelian/kulakan`)
- **Sumber kanonis**:
  - `specs/requirements/modules/purchasing/requirements.md` (`REQ-F-INV-002`, `003`, `014`, `015`)
  - `specs/requirements/modules/purchasing/design.md`
  - `specs/00-constitution.md` (`CON-01`–`CON-03`, `CON-05`–`CON-08`, `CON-10`, `CON-12`, `CON-14`, `CON-15`)
  - `contracts/paths/purchasing.yaml`, `contracts/schemas/purchasing.yaml`
- **Dependensi**: `PRD` (`#4`) + `INV` (`#7`); menerbitkan event pembayaran untuk `FIN` (`#11`).

## Ruang Lingkup

1. **Pencatatan Pembelian / Kulakan (`REQ-F-INV-002`, `AC-PUR-001`)**:
   - Khusus Pemilik (`CON-10`); Kasir ditolak `403 FORBIDDEN` pada seluruh endpoint `PUR` (`/stock-purchases`, `/stock-purchases/{id}`, `/products/{id}/purchase-history`).
   - Mencatat header pembelian (`stock_purchases`: `business_unit_id`, `purchase_date`, `total_cost`, `paid_from_cash`, `payment_status`, `note`, `client_uuid` opsional untuk idempotensi `CON-08`) beserta rincian item (`stock_purchase_items`).
   - Nilai uang menggunakan Rupiah utuh (`BIGINT`, `CON-01`). Pembelian persediaan tidak langsung diperlakukan sebagai HPP (`CON-06`).
2. **Konversi Satuan PRD & Penerimaan Atomik ke INV (`REQ-F-INV-003`, `AC-PUR-002`, `AC-PUR-006`)**:
   - Setiap item memvalidasi `product_id` terikat pada `business_unit_id` yang sama via `ProductApi`.
   - Bila `unit_name` kosong/`null`, memakai `base_unit` produk dengan `factor_to_base = 1.000`; bila diisi, dikonversi ke satuan dasar melalui `ProductApi.convertToBaseUnit` (mis. beras `1 karung -> 50.000 kg`, Decision Log #4). Satuan tidak terdaftar ditolak `422` tanpa perubahan parsial.
   - `unit_cost = line_cost / quantity_base` (skala 2 desimal, `HALF_UP`).
   - PUR memanggil `InventoryApi.receiveStock(...)` untuk setiap baris dalam **satu transaksi atomik** (`CON-03`); INV membuat batch penerimaan (`inventory_batches`) dengan snapshot `unit_cost` dan `selling_price` batch baru tanpa mengubah batch lama (`AC-PUR-006`, Decision Log #5), lalu PUR menyimpan referensi `inventory_batch_id` pada baris pembelian.
   - Kegagalan pada satu baris membatalkan seluruh header, item, batch, dan movement terkait.
3. **Status Pembayaran & Pemisahan Kas (`AC-PUR-004`, Decision Log #9)**:
   - Pembelian dapat dicatat belum dibayar (`paid_from_cash = false`, `payment_status = 'unpaid'`): stok langsung bertambah saat diterima, tanpa menerbitkan pengeluaran kas.
   - Bila `paid_from_cash = true` (`payment_status = 'paid'`), PUR menerbitkan domain event `StockPurchasePaidEvent` untuk dibukukan ke ledger kas oleh modul `FIN` (#11).
4. **Idempotensi Retry (`CON-08`)**:
   - Pengiriman ulang `POST /stock-purchases` dengan `client_uuid` yang sama mengembalikan pembelian semula dengan HTTP `200 OK` tanpa membuat pembelian atau batch ganda.
5. **Riwayat Kulakan & Audit (`REQ-F-INV-014`, `AC-PUR-003`, `CON-12`)**:
   - `GET /stock-purchases` (filter unit & rentang tanggal WIB), `GET /stock-purchases/{id}`, dan `GET /products/{id}/purchase-history` menampilkan riwayat tanggal, kuantitas, satuan, konversi, `line_cost`, `unit_cost`, `selling_price`, dan `batch_id`.
   - Setiap pembelian mencatat `audit_logs` (`STOCK_PURCHASE_CREATED`).
6. **Frontend `/purchasing`**:
   - Halaman khusus Pemilik untuk mencatat kulakan multi-item (memilih unit usaha, tanggal, status bayar dari kas / belum dibayar, produk & satuan dasar/alternatif dengan pratinjau konversi, biaya baris, harga jual batch baru) dan meninjau riwayat kulakan serta rincian itemnya.
   - Kasir melihat pesan pembatasan akses tanpa form atau riwayat harga modal kulakan (`CON-10`).
