# Requirements Traceability Matrix (RTM)

RTM ini dibangun bertahap. Cakupannya saat ini **Sales (SAL)**, **Inventory (INV)**, **Purchasing (PUR)**, **Authentication (AUTH)**, **User (USR)**, **Sync**, **Audit (AUD)**, **Finance (FIN)**, **Operations (OPS)**, **Reporting (RPT)**, **Notifications (NTF)**, **Settings (SET)**, **Master (MST)**, **Product (PRD)**, dan **Credit (CRD)**.

| Requirement ID  | Sumber kanonis                | Turunan desain                                  | Acceptance Criteria | Status verifikasi implementasi/uji |
| --------------- | ----------------------------- | ----------------------------------------------- | ------------------- | ---------------------------------- |
| `REQ-F-SAL-001` | modules/sales/requirements.md; modules/master/requirements.md | Sales design — Alur teknis penjualan; Master design — Alur unit usaha | `AC-SAL-001`, `AC-MST-002` | Parsial: referensi daftar unit usaha MST diverifikasi (`MasterServiceTest`, `MasterFlowIT`, `MasterPage.test.tsx`); alur penjualan SAL belum diverifikasi |
| `REQ-F-SAL-002` | modules/sales/requirements.md; modules/products/requirements.md | Sales design — Alur teknis penjualan; Product design — Hak akses dan privasi | `AC-SAL-002`, `AC-PRD-009` | Parsial: filter default produk aktif untuk Kasir & pencarian katalog per unit diverifikasi (`ProductServiceTest`, `ProductsControllerWebMvcTest`, `ProductFlowIT`, `ProductsPage.test.tsx`); alur transaksi SAL belum diverifikasi |
| `REQ-F-SAL-003` | modules/sales/requirements.md; modules/products/requirements.md | Sales design — Alur teknis penjualan; Product design — API dan edge cases | `AC-SAL-003`, `AC-PRD-008` | Parsial: respons `ProductPublic` tanpa harga modal & harga jual katalog per unit diverifikasi (`ProductsControllerWebMvcTest`, `ProductFlowIT`, `ProductsPage.test.tsx`); harga batch FIFO INV/SAL belum diverifikasi |
| `REQ-F-SAL-004` | modules/sales/requirements.md | Sales design — State transaksi                  | `AC-SAL-004`        | Belum diverifikasi                 |
| `REQ-F-SAL-005` | modules/sales/requirements.md | Sales design — State transaksi                  | `AC-SAL-005`        | Belum diverifikasi                 |
| `REQ-F-SAL-006` | modules/sales/requirements.md | Sales design — Alur teknis penjualan            | `AC-SAL-006`        | Belum diverifikasi                 |
| `REQ-F-SAL-007` | modules/sales/requirements.md | Sales design — Alur teknis penjualan            | `AC-SAL-007`        | Belum diverifikasi                 |
| `REQ-F-SAL-008` | modules/sales/requirements.md | Sales design — Batch dan konflik sumber         | `AC-SAL-008`        | Belum diverifikasi                 |
| `REQ-F-SAL-009` | modules/sales/requirements.md | Sales design — Alur teknis penjualan            | `AC-SAL-009`        | Belum diverifikasi                 |
| `REQ-F-SAL-010` | modules/sales/requirements.md | Sales design — Aturan transaksi dan data        | `AC-SAL-010`        | Belum diverifikasi                 |
| `REQ-F-SAL-011` | modules/sales/requirements.md | Sales design — Edge cases dan kegagalan         | `AC-SAL-011`        | Belum diverifikasi                 |
| `REQ-F-SAL-012` | modules/sales/requirements.md | Sales design — Aturan transaksi dan data        | `AC-SAL-012`        | Belum diverifikasi                 |
| `REQ-F-SAL-013` | modules/sales/requirements.md | Sales design — Aturan transaksi dan data        | `AC-SAL-013`        | Belum diverifikasi                 |
| `REQ-F-SAL-014` | modules/sales/requirements.md; modules/sync/requirements.md | Sales design — Idempotensi; Sync design — Aturan idempotensi dan batch | `AC-SAL-014`, `AC-SYNC-005`, `AC-SYNC-007`, `AC-SYNC-011` | Belum diverifikasi |
| `REQ-F-SAL-015` | modules/sales/requirements.md | Sales design — State transaksi dan sinkronisasi | `AC-SAL-015`        | Belum diverifikasi                 |
| `REQ-F-SAL-016` | modules/sales/requirements.md | Sales design — Aturan transaksi dan data        | `AC-SAL-016`        | Belum diverifikasi                 |
| `REQ-F-SAL-017` | modules/sales/requirements.md | Sales design — Aturan transaksi dan data        | `AC-SAL-017`        | Belum diverifikasi                 |
| `REQ-F-SAL-018` | modules/sales/requirements.md | Sales design — Aturan transaksi dan data        | `AC-SAL-018`        | Belum diverifikasi                 |
| `REQ-F-SAL-019` | modules/sales/requirements.md | Sales design — Aturan transaksi dan data        | `AC-SAL-019`        | Belum diverifikasi                 |
| `REQ-F-SAL-020` | modules/sales/requirements.md | Sales design — Aturan transaksi dan data        | `AC-SAL-020`        | Belum diverifikasi                 |

| `REQ-F-INV-001` | modules/inventory/requirements.md | Inventory design — State persediaan | `AC-INV-001` | Diverifikasi (`InventoryServiceTest`, `InventoryControllerWebMvcTest`, `InventoryFlowIT`, `InventoryPage.test.tsx`) |
| `REQ-F-INV-002` | modules/purchasing/requirements.md | Purchasing design — Alur pembelian dan penerimaan | `AC-PUR-001` | Diverifikasi (`PurchasingServiceTest`, `PurchasingControllerWebMvcTest`, `PurchasingFlowIT`, `PurchasingPage.test.tsx`) |
| `REQ-F-INV-003` | modules/purchasing/requirements.md; modules/inventory/requirements.md | Purchasing design — Alur pembelian dan penerimaan; Inventory design — Penerimaan barang dari PUR | `AC-PUR-002`, `AC-INV-002`, `AC-INV-003` | Diverifikasi (`PurchasingServiceTest`, `PurchasingFlowIT`, `InventoryServiceTest`, `InventoryFlowIT`, `PurchasingPage.test.tsx`) |
| `REQ-F-INV-004` | modules/inventory/requirements.md; modules/purchasing/requirements.md | Inventory design — Data dan integritas; Purchasing design — Alur pembelian dan penerimaan | `AC-INV-004`, `AC-PUR-006` | Diverifikasi (`PurchasingServiceTest`, `PurchasingFlowIT`, `InventoryServiceTest`, `InventoryFlowIT`) |
| `REQ-F-INV-005` | modules/inventory/requirements.md | Inventory design — Pemilihan batch dan HPP | `AC-INV-005` | Diverifikasi (`InventoryServiceTest`, `InventoryFlowIT`) |
| `REQ-F-INV-006` | modules/inventory/requirements.md | Inventory design — Data dan integritas | `AC-INV-006` | Diverifikasi (`InventoryServiceTest`, `InventoryFlowIT`) |
| `REQ-F-INV-007` | modules/inventory/requirements.md | Inventory design — Data dan integritas | `AC-INV-007` | Diverifikasi (`InventoryServiceTest`, `InventoryControllerWebMvcTest`, `InventoryFlowIT`, `InventoryPage.test.tsx`) |
| `REQ-F-INV-008` | modules/inventory/requirements.md | Inventory design — Data dan integritas | `AC-INV-008` | Diverifikasi (`InventoryServiceTest`, `InventoryControllerWebMvcTest`, `InventoryFlowIT`, `InventoryPage.test.tsx`) |
| `REQ-F-INV-009` | modules/inventory/requirements.md | Inventory design — Data dan integritas | `AC-INV-009` | Diverifikasi (`InventoryServiceTest`, `InventoryFlowIT`) |
| `REQ-F-INV-010` | modules/inventory/requirements.md | Inventory design — State persediaan | `AC-INV-010` | Diverifikasi (`InventoryServiceTest`, `InventoryFlowIT`, `InventoryPage.test.tsx`) |
| `REQ-F-INV-011` | modules/inventory/requirements.md | Inventory design — Daftar kulakan dan stok minimum | `AC-INV-011` | Diverifikasi (`InventoryServiceTest`, `InventoryFlowIT`, `InventoryPage.test.tsx`) |
| `REQ-F-INV-012` | modules/inventory/requirements.md | Inventory design — Daftar kulakan dan stok minimum | `AC-INV-012` | Diverifikasi (`InventoryServiceTest`, `InventoryFlowIT`, `InventoryPage.test.tsx`) |
| `REQ-F-INV-013` | modules/inventory/requirements.md | Inventory design — Daftar kulakan dan stok minimum | `AC-INV-013` | Diverifikasi (`InventoryServiceTest`, `InventoryPage.test.tsx`) |
| `REQ-F-INV-014` | modules/purchasing/requirements.md | Purchasing design — Riwayat dan hak akses | `AC-PUR-003` | Diverifikasi (`PurchasingServiceTest`, `PurchasingFlowIT`, `PurchasingPage.test.tsx`) |
| `REQ-F-INV-015` | modules/inventory/requirements.md; modules/purchasing/requirements.md | Inventory design — Aktor dan hak akses; Purchasing design — Riwayat dan hak akses | `AC-INV-015`, `AC-PUR-005` | Diverifikasi (`InventoryServiceTest`, `InventoryControllerWebMvcTest`, `PurchasingServiceTest`, `PurchasingControllerWebMvcTest`, `InventoryPage.test.tsx`, `PurchasingPage.test.tsx`) |
| `REQ-F-INV-016` | modules/inventory/requirements.md; modules/notifications/requirements.md | Inventory design — Daftar kulakan dan stok minimum; Notifications design — Alur peristiwa dan baca | `AC-INV-016`, `AC-NTF-001`, `AC-NTF-003`, `AC-NTF-005` | Parsial: domain event `StockDepletedEvent` & indikator stok habis/rendah di halaman persediaan INV diverifikasi (`InventoryServiceTest`, `InventoryPage.test.tsx`); pusat notifikasi NTF belum diverifikasi |
| `REQ-F-INV-017` | modules/inventory/requirements.md | Inventory design — State persediaan | `AC-INV-017` | Diverifikasi (`InventoryServiceTest`, `InventoryFlowIT`, `InventoryPage.test.tsx`) |
| `REQ-F-PRD-001` | modules/products/requirements.md; modules/master/requirements.md | Product design — Alur pengelolaan produk; Master design — Alur kategori | `AC-PRD-001`, `AC-MST-003`, `AC-MST-004` | Diverifikasi: pengelolaan kategori MST dan CRUD katalog produk per unit & kategori aktif PRD (`MasterServiceTest`, `ProductServiceTest`, `ProductsControllerWebMvcTest`, `ProductFlowIT`, `ProductsPage.test.tsx`) |
| `REQ-F-PRD-002` | modules/products/requirements.md | Product design — Alur pengelolaan produk | `AC-PRD-003`, `AC-PRD-007` | Diverifikasi (`ProductServiceTest`, `ProductsControllerWebMvcTest`, `ProductFlowIT`, `ProductsPage.test.tsx`) |
| `REQ-F-PRD-003` | modules/products/requirements.md | Product design — Harga dan riwayat; Hak akses dan privasi | `AC-PRD-004` | Diverifikasi (`ProductServiceTest`, `ProductsControllerWebMvcTest`, `ProductFlowIT`, `ProductsPage.test.tsx`) |
| `REQ-F-PRD-004` | modules/products/requirements.md | Product design — Harga dan riwayat | `AC-PRD-005` | Diverifikasi (`ProductServiceTest`, `ProductsControllerWebMvcTest`, `ProductFlowIT`, `ProductsPage.test.tsx`) |
| `REQ-F-PRD-005` | modules/products/requirements.md | Product design — Satuan dan konversi | `AC-PRD-002` | Diverifikasi (`ProductServiceTest`, `ProductsControllerWebMvcTest`, `ProductFlowIT`, `ProductsPage.test.tsx`) |
| `REQ-F-PRD-006` | modules/products/requirements.md | Product design — Satuan dan konversi | `AC-PRD-002` | Diverifikasi (`ProductServiceTest`, `ProductsControllerWebMvcTest`, `ProductFlowIT`, `ProductsPage.test.tsx`) |
| `REQ-F-PRD-007` | modules/inventory/requirements.md; modules/master/requirements.md | Inventory design — Data dan integritas; Master design — Model data logis | `AC-INV-001`, `AC-MST-001`, `AC-MST-004` | Parsial: 3 unit usaha tetap & keterikatan kategori/produk-unit MST+PRD diverifikasi (`BaselineMigrationIT`, `MasterServiceTest`, `ProductServiceTest`, `ProductFlowIT`, `MasterPage.test.tsx`, `ProductsPage.test.tsx`); persediaan INV belum diverifikasi |
| `REQ-F-PRD-008` | modules/products/requirements.md | Product design — Model data logis; API dan edge cases | `AC-PRD-006` | Diverifikasi (`ProductServiceTest`, `ProductsControllerWebMvcTest`, `ProductFlowIT`, `ProductsPage.test.tsx`) |
| `REQ-F-PRD-009` | modules/products/requirements.md | Product design — Hak akses dan privasi; API dan edge cases | `AC-PRD-007` | Diverifikasi (`ProductServiceTest`, `ProductsControllerWebMvcTest`, `ProductFlowIT`, `ProductsPage.test.tsx`) |
| `REQ-F-PRD-010` | modules/products/requirements.md | Product design — Hak akses dan privasi | `AC-PRD-008` | Diverifikasi (`ProductServiceTest`, `ProductsControllerWebMvcTest`, `ProductFlowIT`, `ProductsPage.test.tsx`) |
| `REQ-F-PRD-011` | modules/products/requirements.md | Product design — API dan edge cases | `AC-PRD-010` | Parsial: input & pencarian barcode per unit diverifikasi (`ProductServiceTest`, `ProductFlowIT`, `ProductsPage.test.tsx`); pemindai kamera perangkat akan disempurnakan bersama layar kasir SAL |
| `REQ-F-CRD-001` | modules/credit/requirements.md | Credit design — Model data logis | `AC-CRD-001` | Belum diverifikasi |
| `REQ-F-CRD-002` | modules/credit/requirements.md | Credit design — Alur pembayaran dan alokasi | `AC-CRD-002` | Belum diverifikasi |
| `REQ-F-CRD-003` | modules/credit/requirements.md | Credit design — Alur pembentukan piutang | `AC-CRD-003` | Belum diverifikasi |
| `REQ-F-CRD-004` | modules/credit/requirements.md | Credit design — Alur pembentukan piutang | `AC-CRD-004` | Belum diverifikasi |
| `REQ-F-CRD-005` | modules/credit/requirements.md | Credit design — Model data logis; Alur pembentukan piutang | `AC-CRD-005` | Belum diverifikasi |
| `REQ-F-CRD-006` | modules/credit/requirements.md | Credit design — Alur pembayaran dan alokasi | `AC-CRD-006`, `AC-CRD-013` | Belum diverifikasi |
| `REQ-F-CRD-007` | modules/credit/requirements.md | Credit design — Alur pembayaran dan alokasi | `AC-CRD-007` | Belum diverifikasi |
| `REQ-F-CRD-008` | modules/credit/requirements.md | Credit design — Integrasi laporan dan konsistensi | `AC-CRD-008` | Belum diverifikasi |
| `REQ-F-CRD-009` | modules/credit/requirements.md | Credit design — Alur pembayaran dan alokasi | `AC-CRD-009` | Belum diverifikasi |
| `REQ-F-CRD-010` | modules/credit/requirements.md | Credit design — Hak akses dan privasi | `AC-CRD-010` | Belum diverifikasi |
| `REQ-F-CRD-011` | modules/credit/requirements.md | Credit design — Model data logis; Alur pembayaran dan alokasi | `AC-CRD-011` | Belum diverifikasi |
| `REQ-F-CRD-012` | modules/credit/requirements.md | Credit design — Model data logis; Integrasi laporan dan konsistensi | `AC-CRD-012` | Belum diverifikasi |
| `REQ-F-AUD-005` | modules/inventory/requirements.md | Inventory design — Daftar kulakan dan stok minimum | `AC-INV-010` | Belum diverifikasi |
| `REQ-F-AUD-001` | modules/audit/requirements.md; modules/users/requirements.md | Audit design — Data dan pencatatan; User design — Integrasi audit dan sesi | `AC-AUD-001`, `AC-AUD-002`, `AC-USR-005` | Belum diverifikasi |
| `REQ-F-AUD-002` | modules/audit/requirements.md; modules/users/requirements.md | Audit design — Data dan pencatatan; User design — Integrasi audit dan sesi | `AC-AUD-001`, `AC-USR-005` | Belum diverifikasi |
| `REQ-F-AUD-003` | modules/audit/requirements.md; modules/users/requirements.md | Audit design — Integritas dan akses; User design — API dan edge cases | `AC-AUD-003`, `AC-USR-007` | Belum diverifikasi |
| `REQ-F-AUD-004` | modules/settings/requirements.md | Settings design — Perubahan identitas usaha | `AC-SET-001`, `AC-SET-002`, `AC-SET-003` | Belum diverifikasi |
| `REQ-F-AUD-006` | 00-overview.md — aturan lintas sistem | Lapisan presentasi | — | Belum diverifikasi |
| `REQ-F-USR-010` | modules/audit/requirements.md; modules/users/requirements.md | Audit design — Integritas dan akses; User design — Integrasi audit dan sesi | `AC-AUD-001`, `AC-AUD-003`, `AC-USR-007` | Belum diverifikasi |
| `REQ-NFR-SEC-07` | modules/audit/requirements.md | Audit design — Integritas dan akses | `AC-AUD-003`, `AC-AUD-004` | Belum diverifikasi |
| `REQ-NFR-MNT-01` | modules/audit/requirements.md | Audit design — Integritas dan akses | `AC-AUD-004` | Belum diverifikasi |

| `REQ-F-FIN-001` | modules/finance/requirements.md | Finance design — Model data dan ledger | `AC-FIN-001` | Belum diverifikasi |
| `REQ-F-FIN-002` | modules/finance/requirements.md | Finance design — Model data dan ledger | `AC-FIN-002` | Belum diverifikasi |
| `REQ-F-FIN-003` | modules/finance/requirements.md | Finance design — Model data dan ledger | `AC-FIN-003` | Belum diverifikasi |
| `REQ-F-FIN-004` | modules/finance/requirements.md | Finance design — Alur dan integritas | `AC-FIN-004` | Belum diverifikasi |
| `REQ-F-FIN-005` | modules/finance/requirements.md | Finance design — Alur dan integritas | `AC-FIN-005` | Belum diverifikasi |
| `REQ-F-FIN-006` | modules/finance/requirements.md | Finance design — Hak akses dan notifikasi | `AC-FIN-006` | Belum diverifikasi |
| `REQ-F-FIN-007` | modules/finance/requirements.md | Finance design — Hak akses dan notifikasi | `AC-FIN-007` | Belum diverifikasi |
| `REQ-F-FIN-008` | modules/finance/requirements.md | Finance design — Model data dan ledger | `AC-FIN-008` | Belum diverifikasi |
| `REQ-F-FIN-009` | modules/finance/requirements.md | Finance design — Alur dan integritas | `AC-FIN-009` | Belum diverifikasi |
| `REQ-F-FIN-010` | modules/finance/requirements.md | Finance design — Alur dan integritas | `AC-FIN-010` | Belum diverifikasi |
| `REQ-F-FIN-011` | modules/finance/requirements.md | Finance design — Model data dan ledger | `AC-FIN-011` | Belum diverifikasi |
| `REQ-F-FIN-012` | modules/finance/requirements.md | Finance design — Hak akses dan ringkasan | `AC-FIN-012` | Belum diverifikasi |
| `REQ-F-FIN-013` | modules/finance/requirements.md | Finance design — Model data dan ledger | `AC-FIN-013` | Belum diverifikasi |
| `REQ-F-FIN-014` | modules/finance/requirements.md; modules/notifications/requirements.md | Finance design — Hak akses dan notifikasi; Notifications design — Alur peristiwa dan baca | `AC-FIN-014`, `AC-NTF-002`, `AC-NTF-003`, `AC-NTF-005` | Belum diverifikasi |
| `REQ-F-FIN-015` | modules/finance/requirements.md | Finance design — Alur dan integritas | `AC-FIN-015` | Belum diverifikasi |
| `REQ-F-OPS-002`, `REQ-F-OPS-004`–`REQ-F-OPS-008` | modules/finance/requirements.md | Finance design — Integrasi dengan OPS | `AC-FIN-002`, `AC-FIN-012` | Belum diverifikasi |
| `REQ-F-PRD-007` | modules/finance/requirements.md; modules/master/requirements.md | Finance design — Model data dan ledger; Master design — Model data logis | `AC-FIN-001`, `AC-MST-001`, `AC-MST-004` | Belum diverifikasi |
| `REQ-F-RPT-008`, `REQ-F-RPT-012`, `REQ-F-RPT-013` | modules/finance/requirements.md | Finance design — Hak akses dan ringkasan | `AC-FIN-012` | Belum diverifikasi |
| `REQ-NFR-CON-01` | modules/finance/requirements.md; modules/master/requirements.md; modules/credit/requirements.md | Finance design — Model data dan ledger; Master design — Integrasi lintas modul; Credit design — Model data logis | `AC-FIN-001`, `AC-MST-005`, `AC-CRD-005`, `AC-CRD-010`, `AC-CRD-011` | Belum diverifikasi |
| `REQ-NFR-CON-03` | modules/finance/requirements.md; modules/credit/requirements.md | Finance design — Alur dan integritas; Credit design — Alur pembayaran dan alokasi | `AC-FIN-005`, `AC-CRD-008`, `AC-CRD-011` | Belum diverifikasi |
| `REQ-NFR-CON-04` | modules/finance/requirements.md | Finance design — Alur dan integritas | `AC-FIN-009`, `AC-FIN-010` | Belum diverifikasi |

| `REQ-F-USR-001` | modules/users/requirements.md | User design — Model data logis; Bootstrap akun Pemilik pertama | `AC-USR-001`, `AC-USR-B01`–`AC-USR-B04` | Parsial: bootstrap akun Pemilik pertama diimplementasikan & diuji (`OwnerBootstrapServiceTest`, `OwnerBootstrapIT`, `OwnerBootstrapPage.test.tsx`); administrasi akun pasca-setup belum diverifikasi |
| `REQ-F-USR-002` | modules/auth/requirements.md | Authentication design — Siklus sesi | `AC-AUTH-001`, `AC-AUTH-004`, `AC-AUTH-S01`–`AC-AUTH-S03`, `AC-AUTH-S06` | Parsial: login online, pembatasan 5x gagal/15 menit, sesi server, dan logout diverifikasi (`AuthServiceTest`, `AuthFlowIT`, `AuthFlow.test.tsx`); unlock offline ditangani SYNC |
| `REQ-F-USR-003` | modules/users/requirements.md | User design — Pembuatan dan perubahan akun; Bootstrap akun Pemilik pertama | `AC-USR-002`, `AC-USR-B02`–`AC-USR-B05` | Parsial: bootstrap akun Pemilik pertama diimplementasikan & diuji (`OwnerBootstrapServiceTest`, `OwnerBootstrapIT`, `OwnerBootstrapPage.test.tsx`); pembuatan akun Kasir pasca-setup belum diverifikasi |
| `REQ-F-USR-004` | modules/users/requirements.md | User design — Pembuatan dan perubahan akun | `AC-USR-003` | Belum diverifikasi |
| `REQ-F-USR-005` | modules/users/requirements.md; modules/notifications/requirements.md | User design — Peran dan otorisasi; Notifications design — Hak akses dan privasi | `AC-USR-004`, `AC-USR-008`, `AC-NTF-004` | Belum diverifikasi |
| `REQ-F-USR-006` | modules/auth/requirements.md | Authentication design — Siklus sesi | `AC-AUTH-002`, `AC-AUTH-S04` | Diverifikasi (`AuthServiceTest`, `AuthFlowIT`, `AuthFlow.test.tsx`) |
| `REQ-F-USR-007` | modules/auth/requirements.md | Authentication design — Unlock offline | `AC-AUTH-003`, `AC-AUTH-004`, `AC-AUTH-S05` | Parsial: unlock online diverifikasi (`AuthServiceTest`, `AuthFlowIT`, `AuthFlow.test.tsx`); unlock offline ditangani SYNC |
| `REQ-F-USR-008` | modules/users/requirements.md | User design — Peran dan otorisasi | `AC-USR-005` | Belum diverifikasi |
| `REQ-F-USR-009` | modules/users/requirements.md; modules/auth/requirements.md | User design — Integrasi audit dan sesi; Authentication design — Siklus sesi | `AC-USR-006` | Belum diverifikasi |
| `REQ-F-USR-010` | modules/users/requirements.md | User design — Integrasi audit dan sesi | `AC-USR-007` | Belum diverifikasi |
| `REQ-F-USR-011` | modules/users/requirements.md | User design — Peran dan otorisasi | `AC-USR-008` | Belum diverifikasi |
| `REQ-NFR-SEC-01` | modules/auth/requirements.md; modules/users/requirements.md | Authentication design — Model data dan kredensial; User design — Model data logis | `AC-AUTH-001`, `AC-USR-002`, `AC-USR-003`, `AC-USR-B06`, `AC-AUTH-S01`, `AC-AUTH-S07` | Parsial: hashing & verifikasi Argon2id pada bootstrap USR dan login/unlock AUTH diverifikasi (`OwnerBootstrapServiceTest`, `OwnerBootstrapIT`, `AuthServiceTest`, `AuthFlowIT`); reset PIN pasca-setup belum diverifikasi |
| `REQ-NFR-SEC-02` | modules/users/requirements.md; modules/notifications/requirements.md | User design — Peran dan otorisasi; Notifications design — Hak akses dan privasi | `AC-USR-004`, `AC-USR-008`, `AC-NTF-004` | Belum diverifikasi |
| `REQ-NFR-SEC-03` | modules/auth/requirements.md | Authentication design — Siklus sesi; Unlock offline | `AC-AUTH-002`, `AC-AUTH-003`, `AC-AUTH-004`, `AC-AUTH-S04`, `AC-AUTH-S05` | Parsial: auto-lock 5 menit (`423`) dan unlock online diverifikasi (`AuthServiceTest`, `AuthFlowIT`, `AuthFlow.test.tsx`); unlock offline ditangani SYNC |
| `REQ-NFR-SEC-04` | modules/users/requirements.md | User design — Pembuatan dan perubahan akun; Bootstrap akun Pemilik pertama | `AC-USR-003`, `AC-USR-B02`, `AC-USR-B07` | Parsial: bootstrap awal memaksa role `owner` & ditutup permanen (`OwnerBootstrapServiceTest`, `OwnerBootstrapIT`, `OwnerBootstrapPage.test.tsx`); reset PIN pasca-setup belum diverifikasi |
| `REQ-NFR-SEC-05` | modules/auth/requirements.md | Authentication design — Siklus sesi | `AC-AUTH-001`, `AC-AUTH-S07` | Parsial: template Caddy HTTPS/TLS & kebijakan token memori diverifikasi (`AuthFlow.test.tsx`); verifikasi TLS produksi dilakukan saat deployment |
| `REQ-F-OFF-001`–`REQ-F-OFF-003` | modules/auth/requirements.md | Authentication design — Unlock offline | `AC-AUTH-004`, `AC-AUTH-005` | Belum diverifikasi |
| `REQ-F-OFF-009` | modules/users/requirements.md | User design — Peran dan otorisasi | `AC-USR-006` | Belum diverifikasi |

| `REQ-F-RPT-001` | modules/reporting/requirements.md | Reporting design — Model baca dan agregasi | `AC-RPT-001` | Belum diverifikasi |
| `REQ-F-RPT-002` | modules/reporting/requirements.md | Reporting design — Model baca dan agregasi | `AC-RPT-002` | Belum diverifikasi |
| `REQ-F-RPT-003` | modules/reporting/requirements.md | Reporting design — Rumus dan semantik laporan | `AC-RPT-003` | Belum diverifikasi |
| `REQ-F-RPT-004` | modules/reporting/requirements.md | Reporting design — Model baca dan agregasi | `AC-RPT-004` | Belum diverifikasi |
| `REQ-F-RPT-005` | modules/reporting/requirements.md | Reporting design — Rumus dan semantik laporan | `AC-RPT-005` | Belum diverifikasi |
| `REQ-F-RPT-006` | modules/reporting/requirements.md | Reporting design — Rumus dan semantik laporan | `AC-RPT-005`, `AC-RPT-006` | Belum diverifikasi |
| `REQ-F-RPT-007` | modules/reporting/requirements.md | Reporting design — Model baca dan agregasi | `AC-RPT-007` | Belum diverifikasi |
| `REQ-F-RPT-008` | modules/reporting/requirements.md | Reporting design — Model baca dan agregasi | `AC-RPT-008` | Belum diverifikasi |
| `REQ-F-RPT-009` | modules/reporting/requirements.md | Reporting design — Model baca dan agregasi | `AC-RPT-009` | Belum diverifikasi |
| `REQ-F-RPT-010` | modules/reporting/requirements.md | Reporting design — Endpoint dan edge cases | `AC-RPT-010` | Belum diverifikasi |
| `REQ-F-RPT-011` | modules/reporting/requirements.md | Reporting design — Alur ekspor dan pencarian | `AC-RPT-002`, `AC-RPT-011` | Belum diverifikasi |
| `REQ-F-RPT-012` | modules/reporting/requirements.md | Reporting design — Otorisasi dan keamanan hasil | `AC-RPT-012` | Belum diverifikasi |
| `REQ-F-RPT-013` | modules/reporting/requirements.md | Reporting design — Otorisasi dan keamanan hasil | `AC-RPT-010`, `AC-RPT-013` | Belum diverifikasi |
| `REQ-F-RPT-014` | modules/reporting/requirements.md | Reporting design — Alur ekspor dan pencarian | `AC-RPT-014` | Belum diverifikasi |
| `REQ-F-RPT-015` | modules/reporting/requirements.md | Reporting design — Model baca dan agregasi | `AC-RPT-015` | Belum diverifikasi |
| `REQ-F-RPT-016` | modules/reporting/requirements.md | Reporting design — Rumus dan semantik laporan | `AC-RPT-016` | Belum diverifikasi |
| `REQ-NFR-REL-02` | modules/settings/requirements.md | Settings design — Alur backup | `AC-SET-004` | Kebijakan #2 ditetapkan; implementasi belum diverifikasi |
| `REQ-NFR-REL-03` | modules/settings/requirements.md | Settings design — Alur backup | `AC-SET-005` | Kebijakan #2 ditetapkan; implementasi belum diverifikasi |
| `REQ-NFR-REL-04` | modules/settings/requirements.md | Settings design — Prosedur pemulihan | `AC-SET-006` | Kebijakan #2 ditetapkan; prosedur dan uji implementasi belum diverifikasi |
| `REQ-NFR-REL-07` | modules/settings/requirements.md; modules/notifications/requirements.md | Settings design — Alur backup; Notifications design — API dan edge cases | `AC-SET-007`, `AC-NTF-006` | Kebijakan #14 ditetapkan; implementasi belum diverifikasi |
| `REQ-NFR-MNT-02` | modules/settings/requirements.md | Settings design — Prosedur pemulihan | `AC-SET-004`, `AC-SET-006`, `AC-SET-008` | Belum diverifikasi |
| `REQ-NFR-PERF-03`, `REQ-NFR-PERF-04` | modules/reporting/requirements.md | Reporting design — Batas dan target kinerja | `AC-RPT-017` | Target diputuskan; implementasi belum diverifikasi |
| `REQ-F-SAL-012`, `REQ-F-SAL-015`, `REQ-F-SAL-017`, `REQ-F-SAL-019`, `REQ-F-SAL-020` | modules/reporting/requirements.md | Reporting design — Model baca dan agregasi | `AC-RPT-004`, `AC-RPT-015` | Belum diverifikasi |
| `REQ-F-CRD-006`, `REQ-F-CRD-008`, `REQ-F-CRD-010`, `REQ-F-CRD-012` | modules/credit/requirements.md; modules/reporting/requirements.md | Credit design — Model data logis; Reporting design — Rumus dan semantik laporan | `AC-CRD-006`, `AC-CRD-008`, `AC-CRD-010`, `AC-CRD-012`, `AC-RPT-003`, `AC-RPT-007` | Belum diverifikasi |
| `REQ-F-FIN-001`, `REQ-F-FIN-012`, `REQ-F-FIN-013` | modules/reporting/requirements.md | Reporting design — Model baca dan agregasi | `AC-RPT-008` | Belum diverifikasi |
| `REQ-F-INV-001`, `REQ-F-INV-009`, `REQ-F-INV-014` | modules/inventory/requirements.md; modules/purchasing/requirements.md; modules/reporting/requirements.md | Inventory design — Data dan integritas; Purchasing design — Riwayat dan hak akses; Reporting design — Model baca dan agregasi | `AC-INV-001`, `AC-INV-009`, `AC-PUR-003`, `AC-RPT-006`, `AC-RPT-009` | Belum diverifikasi |
| `REQ-F-AUD-001`, `REQ-F-AUD-002` | modules/reporting/requirements.md | Reporting design — Otorisasi dan keamanan hasil | `AC-RPT-015` | Belum diverifikasi |
| `REQ-F-USR-005`, `REQ-F-USR-010`, `REQ-NFR-SEC-02` | modules/reporting/requirements.md | Reporting design — Otorisasi dan keamanan hasil | `AC-RPT-012`, `AC-RPT-013`, `AC-RPT-015` | Belum diverifikasi |
| `REQ-NFR-CON-01`, `REQ-NFR-CON-03`, `REQ-NFR-CON-04`, `REQ-NFR-CON-05`, `REQ-NFR-CON-06` | modules/reporting/requirements.md | Reporting design — Rumus dan semantik laporan | `AC-RPT-001`, `AC-RPT-003`, `AC-RPT-005`, `AC-RPT-006`, `AC-RPT-008`, `AC-RPT-016` | Belum diverifikasi |
| `REQ-NFR-USA-01`, `REQ-NFR-COMP-01` | modules/reporting/requirements.md | Reporting design — Otorisasi dan keamanan hasil | `AC-RPT-018` | Belum diverifikasi |

| `REQ-F-OPS-001` | modules/operations/requirements.md | Operations design — Pembukaan, rekap, dan penutupan | `AC-OPS-001` | Belum diverifikasi |
| `REQ-F-OPS-002` | modules/operations/requirements.md | Operations design — Data dan status | `AC-OPS-002` | Belum diverifikasi |
| `REQ-F-OPS-003` | modules/operations/requirements.md | Operations design — Pembukaan, rekap, dan penutupan | `AC-OPS-003` | Belum diverifikasi |
| `REQ-F-OPS-004` | modules/operations/requirements.md | Operations design — Rekonsiliasi dan koreksi | `AC-OPS-004` | Belum diverifikasi |
| `REQ-F-OPS-005` | modules/operations/requirements.md | Operations design — Rekonsiliasi dan koreksi | `AC-OPS-005` | Belum diverifikasi |
| `REQ-F-OPS-006` | modules/operations/requirements.md | Operations design — Rekonsiliasi dan koreksi | `AC-OPS-006` | Belum diverifikasi |
| `REQ-F-OPS-007` | modules/operations/requirements.md | Operations design — Rekonsiliasi dan koreksi | `AC-OPS-007` | Belum diverifikasi |
| `REQ-F-OPS-008` | modules/operations/requirements.md | Operations design — Pembukaan, rekap, dan penutupan | `AC-OPS-008` | Belum diverifikasi |
| `REQ-F-OPS-009` | modules/operations/requirements.md | Operations design — Data dan status | `AC-OPS-009` | Belum diverifikasi |
| `REQ-F-OPS-010` | modules/operations/requirements.md | Operations design — Data dan status | `AC-OPS-010` | Belum diverifikasi |
| `REQ-F-OPS-011` | modules/operations/requirements.md | Operations design — Rekonsiliasi dan koreksi | `AC-OPS-011` | Belum diverifikasi |
| `REQ-F-OPS-012` | modules/operations/requirements.md | Operations design — Data dan status | `AC-OPS-012` | Belum diverifikasi |
| `REQ-F-FIN-001`–`REQ-F-FIN-013`, `REQ-F-FIN-015` | modules/operations/requirements.md | Operations design — Pembukaan, rekap, dan penutupan | `AC-OPS-002`, `AC-OPS-005`, `AC-OPS-008` | Belum diverifikasi |
| `REQ-F-INV-001`, `REQ-F-INV-009` | modules/operations/requirements.md | Operations design — Pembukaan, rekap, dan penutupan | `AC-OPS-008` | Belum diverifikasi |
| `REQ-F-SAL-009`, `REQ-F-SAL-012`, `REQ-F-SAL-015` | modules/operations/requirements.md | Operations design — Pembukaan, rekap, dan penutupan | `AC-OPS-008` | Belum diverifikasi |
| `REQ-F-AUD-001`–`REQ-F-AUD-003` | modules/operations/requirements.md | Operations design — Rekonsiliasi dan koreksi | `AC-OPS-002`, `AC-OPS-010`, `AC-OPS-011` | Belum diverifikasi |
| `REQ-F-OFF-006`, `REQ-F-OFF-010` | modules/operations/requirements.md | Operations design — Pembukaan, rekap, dan penutupan | `AC-OPS-013` | Belum diverifikasi |
| `REQ-NFR-CON-01` | modules/operations/requirements.md | Operations design — Data dan status | `AC-OPS-001`, `AC-OPS-004` | Belum diverifikasi |

| `REQ-F-OFF-001` | modules/sync/requirements.md | Sync design — Penyimpanan lokal dan outbox | `AC-SYNC-001` | Belum diverifikasi |
| `REQ-F-OFF-002` | modules/sync/requirements.md | Sync design — Penyimpanan lokal dan outbox | `AC-SYNC-002`, `AC-SYNC-004` | Belum diverifikasi |
| `REQ-F-OFF-003` | modules/sync/requirements.md | Sync design — Penyimpanan lokal dan outbox | `AC-SYNC-002` | Belum diverifikasi |
| `REQ-F-OFF-004` | modules/sync/requirements.md | Sync design — Alur sinkronisasi | `AC-SYNC-003` | Belum diverifikasi |
| `REQ-F-OFF-005` | modules/sync/requirements.md | Sync design — Aturan idempotensi dan batch | `AC-SYNC-005`, `AC-SYNC-011` | Belum diverifikasi |
| `REQ-F-OFF-006` | modules/sync/requirements.md | Sync design — State sinkronisasi | `AC-SYNC-006` | Belum diverifikasi |
| `REQ-F-OFF-007` | modules/sync/requirements.md | Sync design — Aturan idempotensi dan batch | `AC-SYNC-004`, `AC-SYNC-007`, `AC-SYNC-012` | Belum diverifikasi |
| `REQ-F-OFF-008` | modules/sync/requirements.md; modules/inventory/requirements.md | Sync design — Konflik, retry, dan kegagalan; Inventory design — konflik stok | `AC-SYNC-008`, `AC-INV-018` | Belum diverifikasi |
| `REQ-F-OFF-009` | modules/sync/requirements.md | Sync design — Alur sinkronisasi | `AC-SYNC-009` | Belum diverifikasi |
| `REQ-F-OFF-010` | modules/sync/requirements.md | Sync design — State sinkronisasi | `AC-SYNC-010` | Belum diverifikasi |
| `REQ-F-OFF-011` | modules/sync/requirements.md | Sync design — Aturan idempotensi dan batch | `AC-SYNC-005`, `AC-SYNC-011` | Belum diverifikasi |
| `REQ-NFR-REL-05` | modules/sync/requirements.md | Sync design — Penyimpanan lokal dan outbox | `AC-SYNC-001` | Belum diverifikasi |
| `REQ-NFR-REL-06` | modules/sync/requirements.md | Sync design — Konflik, retry, dan kegagalan | `AC-SYNC-010`, `AC-SYNC-013` | Belum diverifikasi |
| `REQ-NFR-SEC-06` | modules/sync/requirements.md | Sync design — Keamanan, privasi, dan batas offline | `AC-SYNC-002` | Belum diverifikasi |
| `REQ-NFR-COMP-02` | modules/sync/requirements.md | Sync design — Penyimpanan lokal dan outbox | `AC-SYNC-001`, `AC-SYNC-002` | Belum diverifikasi |
