# Peta Dokumen Requirements

Dokumen ini menavigasikan kebutuhan dan desain per modul. File modul menjadi acuan kebutuhan dan desain untuk cakupannya.

## Dokumen lintas sistem

- [Overview](00-overview.md) — konteks, prinsip lintas modul, dan glosarium ringkas.
- [Decision Log](decision-log.md) — status keputusan dan default sementara.
- [RTM](traceability/RTM.md) — cakupan keterlacakan modul yang sudah dipecah.

## Modul

| Modul               | Requirements + acceptance criteria                   | Desain                                   |
| ------------------- | ---------------------------------------------------- | ---------------------------------------- |
| Sales (SAL)         | [requirements.md](modules/sales/requirements.md)     | [design.md](modules/sales/design.md)     |
| Purchasing (PUR) | [requirements.md](modules/purchasing/requirements.md) | [design.md](modules/purchasing/design.md) |
| Inventory (INV) | [requirements.md](modules/inventory/requirements.md) | [design.md](modules/inventory/design.md) |
| Sync                | [requirements.md](modules/sync/requirements.md) | [design.md](modules/sync/design.md) |
| Audit (AUD)         | [requirements.md](modules/audit/requirements.md) | [design.md](modules/audit/design.md) |
| Finance (FIN)       | [requirements.md](modules/finance/requirements.md) | [design.md](modules/finance/design.md) |
| Operations (OPS)    | [requirements.md](modules/operations/requirements.md) | [design.md](modules/operations/design.md) |
| Authentication (AUTH) | [requirements.md](modules/auth/requirements.md) | [design.md](modules/auth/design.md) |
| User (USR) | [requirements.md](modules/users/requirements.md) | [design.md](modules/users/design.md) |
| Reporting (RPT)    | [requirements.md](modules/reporting/requirements.md) | [design.md](modules/reporting/design.md) |
| Notifications (NTF) | [requirements.md](modules/notifications/requirements.md) | [design.md](modules/notifications/design.md) |
| Settings (SET) | [requirements.md](modules/settings/requirements.md) | [design.md](modules/settings/design.md) |
| Master (MST) | [requirements.md](modules/master/requirements.md) | [design.md](modules/master/design.md) |
| Product (PRD) | [requirements.md](modules/products/requirements.md) | [design.md](modules/products/design.md) |
| Credit (CRD) | [requirements.md](modules/credit/requirements.md) | [design.md](modules/credit/design.md) |

Inventory (INV) mengelola batch, saldo, pergerakan, dan penyesuaian stok; Purchasing (PUR) mencatat pembelian dan meminta penerimaan barang melalui antarmuka INV; Authentication (AUTH) mengelola login dan sesi; User (USR) mengelola akun, peran, status, dan PIN. Audit mencakup jejak aktivitas penting; Finance mencatat ledger kas; Operations mengelola pembukaan, penutupan, serta rekonsiliasi harian; Reporting mengagregasi data baca lintas modul; Notifications menyimpan notifikasi in-app; Settings mengelola identitas usaha serta backup dan pemulihan; Master menyediakan unit usaha dan kategori per unit; Product mengelola katalog produk, satuan, dan riwayat harga; Credit mengelola pelanggan, piutang per transaksi bon, pembayaran, dan alokasi. Modul lain akan ditambahkan pada peta ini saat dokumennya tersedia.
