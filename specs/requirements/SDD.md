# System Design Document (SDD)

## Sistem Manajemen Toko Rumahan

_Dokumen desain teknis untuk aplikasi pengelolaan penjualan, persediaan, piutang, kas, dan laporan pada usaha Rumahan yang terdiri dari unit toko sembako, air galon, dan LPG._

| Atribut       | Keterangan                                                                      |
| ------------- | ------------------------------------------------------------------------------- |
| Versi dokumen | 0.1                                                                             |
| Tanggal       | 9 Desember 2026                                                                 |
| Status        | Disetujui Pemilik pada 10 Desember 2026; keputusan terbuka tetap tercatat di bagian 13.1 |
| Penyusun      | Syarief                                                                         |
| Dokumen acuan | SRS Sistem Manajemen Toko Rumahan v0.1 (sumber kebutuhan kanonis)                    |
| Standar acuan | IEEE 1016 sebagai pedoman dokumentasi desain; disesuaikan dengan skala aplikasi |

## Daftar Isi

- [Kontrol Dokumen](#kontrol-dokumen)
  - [Riwayat Versi](#riwayat-versi)
  - [Persetujuan](#persetujuan)
- [1. Gambaran Proyek](#1-gambaran-proyek)
  - [1.1 Identitas Proyek](#11-identitas-proyek)
  - [1.2 Deskripsi Proyek](#12-deskripsi-proyek)
  - [1.3 Pemangku Kepentingan](#13-pemangku-kepentingan)
  - [1.4 Asumsi dan Batasan Desain](#14-asumsi-dan-batasan-desain)
  - [1.5 Ringkasan Use-case](#15-ringkasan-use-case)
- [2. Kebutuhan yang Menjadi Dasar Desain](#2-kebutuhan-yang-menjadi-dasar-desain)
  - [2.1 Kebutuhan Fungsional](#21-kebutuhan-fungsional)
  - [2.2 Kebutuhan Non-Fungsional](#22-kebutuhan-non-fungsional)
- [3. Arsitektur Sistem](#3-arsitektur-sistem)
  - [3.1 Diagram Arsitektur Tingkat Tinggi](#31-diagram-arsitektur-tingkat-tinggi)
  - [3.2 Gaya Arsitektur dan Alasan](#32-gaya-arsitektur-dan-alasan)
  - [3.3 Technology Stack](#33-technology-stack)
  - [3.4 Komponen Sistem](#34-komponen-sistem)
  - [3.5 Layanan Pihak Ketiga](#35-layanan-pihak-ketiga)
- [4. Desain Modul Aplikasi](#4-desain-modul-aplikasi)
  - [4.1 Peta Modul](#41-peta-modul)
  - [4.2 Rincian Modul](#42-rincian-modul)
- [5. Desain Basis Data](#5-desain-basis-data)
  - [5.1 DBMS dan Pendekatan](#51-dbms-dan-pendekatan)
  - [5.2 Konvensi Skema](#52-konvensi-skema)
  - [5.3 Kelompok Tabel](#53-kelompok-tabel)
  - [5.4 Relasi dan Aturan Integritas](#54-relasi-dan-aturan-integritas)
  - [5.5 FIFO dan Perhitungan HPP](#55-fifo-dan-perhitungan-hpp)
  - [5.6 Transaksi Database](#56-transaksi-database)
  - [5.7 View Laporan](#57-view-laporan)
- [6. Desain API](#6-desain-api)
  - [6.1 Konvensi API](#61-konvensi-api)
  - [6.2 Kelompok Endpoint](#62-kelompok-endpoint)
  - [6.3 Autentikasi dan Otorisasi](#63-autentikasi-dan-otorisasi)
  - [6.4 Idempotensi dan Penanganan Galat](#64-idempotensi-dan-penanganan-galat)
- [7. Desain Keamanan](#7-desain-keamanan)
  - [7.1 Autentikasi dan Otorisasi](#71-autentikasi-dan-otorisasi)
  - [7.2 Perlindungan Data](#72-perlindungan-data)
  - [7.3 Audit dan Integritas](#73-audit-dan-integritas)
  - [7.4 Risiko Keamanan dan Mitigasi](#74-risiko-keamanan-dan-mitigasi)
- [8. Deployment dan Infrastruktur](#8-deployment-dan-infrastruktur)
  - [8.1 Diagram Deployment](#81-diagram-deployment)
  - [8.2 Lingkungan](#82-lingkungan)
  - [8.3 Strategi Deployment](#83-strategi-deployment)
  - [8.4 Ketersediaan dan Skalabilitas](#84-ketersediaan-dan-skalabilitas)
  - [8.5 Biaya Infrastruktur](#85-biaya-infrastruktur)
- [9. Desain Offline dan Sinkronisasi](#9-desain-offline-dan-sinkronisasi)
  - [9.1 Penyimpanan Lokal](#91-penyimpanan-lokal)
  - [9.2 Alur Sinkronisasi](#92-alur-sinkronisasi)
  - [9.3 Konflik dan Kegagalan](#93-konflik-dan-kegagalan)
- [10. Pengujian dan Kualitas](#10-pengujian-dan-kualitas)
  - [10.1 Strategi Pengujian](#101-strategi-pengujian)
  - [10.2 Skenario Uji Bisnis Kritis](#102-skenario-uji-bisnis-kritis)
  - [10.3 Kriteria Penerimaan Teknis](#103-kriteria-penerimaan-teknis)
- [11. Backup dan Pemulihan](#11-backup-dan-pemulihan)
  - [11.1 Strategi Backup](#111-strategi-backup)
  - [11.2 Pemulihan](#112-pemulihan)
- [12. Risiko Teknis dan Mitigasi](#12-risiko-teknis-dan-mitigasi)
- [13. Roadmap Implementasi](#13-roadmap-implementasi)
  - [13.1 Keputusan yang Masih Perlu Dikonfirmasi](#131-keputusan-yang-masih-perlu-dikonfirmasi)
- [14. Lampiran dan Artefak Teknis](#14-lampiran-dan-artefak-teknis)
  - [14.1 Catatan Konsistensi Artefak](#141-catatan-konsistensi-artefak)

---

## Kontrol Dokumen

### Riwayat Versi

| Versi | Tanggal         | Penulis | Perubahan                                                                     |
| ----- | --------------- | ------- | ----------------------------------------------------------------------------- |
| 0.1   | 9 Desember 2026 | Syarief | Draf awal System Design Document                                               |
| 0.1   | 10 Desember 2026| Syarief | Penyelarasan kebutuhan, hak akses, traceability, keputusan desain, dan persetujuan Pemilik |

### Persetujuan

Isi SDD v0.1 disetujui Pemilik pada 10 Desember 2026. Keputusan yang masih terbuka tetap tercatat pada bagian 13.1.

| Peran         | Nama     | Tanda tangan | Tanggal |
| ------------- | -------- | ------------ | ------- |
| Pemilik usaha | Ibu Rini |              | 10 Desember 2026 |
| Pengembang    | Syarief  |              |         |

---

## 1. Gambaran Proyek

### 1.1 Identitas Proyek

| Atribut          | Keterangan                                                         |
| ---------------- | ------------------------------------------------------------------ |
| Nama proyek      | Sistem Manajemen Toko Rumahan                                      |
| Domain           | Point of Sale (POS), inventaris, piutang, dan keuangan usaha kecil |
| Jenis sistem     | Aplikasi web responsif berbasis Progressive Web App (PWA)          |
| Pengguna utama   | Pemilik dan kasir                                                  |
| Unit usaha       | Toko Sembako, Air Galon, dan LPG 3 kg                              |
| Bahasa antarmuka | Bahasa Indonesia                                                   |
| Zona waktu       | Asia/Jakarta (WIB)                                                 |
| Mata uang        | Rupiah (IDR)                                                       |
| Basis data       | PostgreSQL                                                         |

### 1.2 Deskripsi Proyek

Sistem Manajemen Toko Rumahan dirancang untuk membantu pengelolaan tiga unit usaha yang berada dalam satu lingkungan usaha Rumahan, yaitu toko sembako, penjualan air galon, dan penjualan LPG 3 kg. Sistem menyediakan pencatatan penjualan, pengelolaan produk dan persediaan, pembelian stok, piutang pelanggan, penerimaan pembayaran piutang, pengeluaran, penarikan pemilik, transfer kas antarunit, serta laporan operasional dan keuangan.

Setiap unit usaha memiliki pencatatan stok, kas, dan hasil usaha masing-masing. Pemilik dapat melihat ringkasan gabungan melalui dashboard, sedangkan data operasional tetap dapat ditelusuri berdasarkan unit usaha. Sistem menyediakan dua peran utama, yaitu Pemilik dan Kasir, dengan pembatasan akses sesuai tanggung jawab masing-masing.

Aplikasi dirancang dengan pendekatan _offline-capable_. Pada saat koneksi internet terputus, perangkat dapat menyimpan transaksi secara lokal melalui IndexedDB dan mengirimkannya kembali ketika koneksi tersedia. Backend tetap menjadi sumber kebenaran data bersama setelah transaksi berhasil disinkronkan.

Dokumen ini menjelaskan arsitektur, komponen, modul, basis data, API, keamanan, deployment, pengujian, dan pemulihan sistem. SRS tetap menjadi sumber kebutuhan; keputusan desain di dokumen ini diturunkan dari kebutuhan tersebut serta artefak teknis yang tersedia.

### 1.3 Pemangku Kepentingan

| Pemangku kepentingan | Peran                                | Kepentingan terhadap desain                                                                    |
| -------------------- | ------------------------------------ | ---------------------------------------------------------------------------------------------- |
| Pemilik usaha        | Pengambil keputusan dan pengguna     | Kontrol produk, harga, stok, kas, piutang, laporan laba, dan audit                             |
| Kasir                | Pengguna operasional                 | Pencatatan penjualan yang cepat, pencarian produk, pencatatan bon, dan penggunaan saat offline |
| Pengembang           | Perancang, pembangun, dan pemelihara | Arsitektur sederhana, konsistensi data, keamanan, dan kemudahan pengujian                      |
| Penyedia layanan     | Pihak ketiga                         | Ketersediaan hosting, basis data, dan penyimpanan cadangan                                     |

### 1.4 Asumsi dan Batasan Desain

| ID      | Asumsi / batasan                                                                                  | Dampak pada desain                                                         | Kebutuhan terkait                                                   |
| ------- | ------------------------------------------------------------------------------------------------- | -------------------------------------------------------------------------- | ------------------------------------------------------------------- |
| `DA-01` | Sistem mengelola tiga unit usaha: sembako, air galon, dan LPG 3 kg                                | Data transaksi dan operasional dihubungkan dengan `business_unit_id`       | `REQ-F-PRD-007`, `REQ-NFR-CON-01`                                   |
| `DA-02` | Pengguna sistem terdiri dari Pemilik dan Kasir                                                    | Otorisasi berbasis peran diperiksa di backend                              | `REQ-F-USR-005`, `REQ-NFR-SEC-02`                                   |
| `DA-03` | Aplikasi digunakan melalui HP Android maupun laptop                                               | Antarmuka responsif dan PWA                                                | `REQ-NFR-USA-04`, `REQ-NFR-COMP-01`, `REQ-NFR-COMP-02`              |
| `DA-04` | Koneksi internet dapat terputus                                                                   | Service Worker, IndexedDB, antrean sinkronisasi, dan idempotensi transaksi | `REQ-F-OFF-001`, `REQ-F-OFF-002`, `REQ-F-OFF-005`, `REQ-NFR-REL-05` |
| `DA-05` | Data stok, kas, dan laporan harus dapat dipisahkan per unit usaha                                 | Setiap transaksi relevan terikat ke satu unit usaha                        | `REQ-F-PRD-007`, `REQ-F-FIN-001`, `REQ-NFR-CON-01`                  |
| `DA-06` | Penjualan beras dapat menggunakan satuan kilogram walaupun pembelian dilakukan per karung 50 kg   | Satuan pembelian alternatif dikonversi ke satuan dasar                     | `REQ-F-PRD-005`, `REQ-F-PRD-006`                                    |
| `DA-07` | Penilaian persediaan menggunakan FIFO berbasis batch                                              | Setiap batch memiliki kuantitas tersisa, modal, dan harga jual             | `REQ-F-INV-004`, `REQ-F-INV-005`, `REQ-F-INV-006`, `REQ-NFR-CON-06` |
| `DA-08` | Pembayaran bon bukan transaksi penjualan baru                                                     | Pembayaran bon dicatat sebagai penerimaan piutang                          | `REQ-F-CRD-008`, `REQ-NFR-CON-03`                                   |
| `DA-09` | Data transaksi penting tidak dihapus permanen                                                     | Pembatalan dan koreksi mempertahankan jejak historis                       | `REQ-F-SAL-017`, `REQ-F-PRD-009`, `REQ-F-OPS-010`, `REQ-F-AUD-003`  |
| `DA-10` | PIN pengguna harus disimpan dalam bentuk hash                                                     | PIN tidak disimpan sebagai teks biasa                                      | `REQ-NFR-SEC-01`                                                    |
| `DA-11` | Satu backend monolitik dan satu basis data relasional cukup untuk skala awal                      | Tidak diperlukan microservices atau sharding pada tahap awal               | `REQ-NFR-SCALE-01`, `REQ-NFR-SCALE-03`                              |
| `DA-12` | Sistem harus menekan biaya operasional dan memanfaatkan layanan gratis/berbiaya rendah jika layak | Biaya dan batas paket hosting perlu dievaluasi sebelum produksi            | — (tidak ada padanan di SRS; lihat keputusan no. 10)                |

Prefiks `DA-` (Desain Asumsi) dipakai agar tidak bertabrakan dengan `A-xx` pada SRS bagian 2.4. Padanan makna: `DA-01` = SRS `A-01`; `DA-07` mendekati SRS `A-07` (SRS menambahkan bahwa batch lama dijual lebih dahulu dengan harga jual batch tersebut); `DA-04` ≈ SRS `A-12`; `DA-06` ≈ SRS `A-08`; `DA-02` ≈ SRS `A-03`. Asumsi `DA` lainnya khusus desain teknis dan tidak punya padanan di SRS.

#### Batasan ruang lingkup

Fitur berikut tidak menjadi bagian dari desain versi ini kecuali kemudian ditetapkan melalui perubahan kebutuhan: modul pemasok khusus, prediksi otomatis jumlah kulakan, foto produk, diskon, retur penjualan, pembayaran QRIS atau transfer otomatis, serta pelacakan kompleks tabung LPG/galon kosong yang berada di tangan pelanggan.

### 1.5 Ringkasan Use-case

| Kelompok | Use-case / fitur                                          | Modul     | Aktor                                 |
| -------- | --------------------------------------------------------- | --------- | ------------------------------------- |
| Inti     | Login, logout, dan membuka kembali sesi terkunci          | AUTH, USR | Pemilik, Kasir                        |
| Inti     | Mengelola pengguna dan PIN                                | USR       | Pemilik                               |
| Inti     | Mengelola unit usaha, kategori, produk, satuan, dan harga | MST, PRD  | Pemilik                               |
| Inti     | Mencari produk dan melihat stok                           | PRD, INV  | Pemilik, Kasir                        |
| Inti     | Mencatat penjualan tunai dan bon                          | SAL, CRD  | Kasir                                 |
| Inti     | Membatalkan transaksi                                     | SAL, AUD  | Pemilik                               |
| Inti     | Mengoreksi transaksi dengan jejak perubahan               | SAL, AUD  | Pemilik, Kasir                        |
| Inti     | Mencatat pembelian/kulakan dan batch stok                 | PUR, INV  | Pemilik                               |
| Inti     | Mengelola stok dan penyesuaian stok                       | INV       | Pemilik                               |
| Inti     | Mencatat pembayaran piutang pelanggan                     | CRD, FIN  | Pemilik, Kasir                        |
| Inti     | Mencatat pengeluaran operasional                         | FIN       | Pemilik, Kasir                        |
| Inti     | Mencatat penarikan rumah tangga dan transfer kas         | FIN       | Pemilik                               |
| Inti     | Membuka dan menutup operasional harian per unit usaha     | OPS, FIN  | Pemilik                               |
| Inti     | Melihat dashboard dan laporan                             | RPT       | Pemilik; laporan terbatas untuk Kasir |
| Inti     | Menyimpan transaksi saat offline dan sinkronisasi         | SYNC      | Pemilik, Kasir                        |
| Inti     | Melihat audit log dan notifikasi                          | AUD, NTF  | Pemilik                               |


---

## 2. Kebutuhan yang Menjadi Dasar Desain

### 2.1 Kebutuhan Fungsional

| Modul      | Fitur utama                                                                        | Implementasi desain                                                                     | Kebutuhan terkait                                                                                                                                                                                                                                                                                                                                                                      |
| ---------- | ---------------------------------------------------------------------------------- | --------------------------------------------------------------------------------------- | -------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| AUTH       | Login PIN, logout, unlock, dan pengelolaan sesi 5 menit                            | `user_sessions`, endpoint `/auth/*`                                                   | `REQ-F-USR-002`, `REQ-F-USR-006`, `REQ-F-USR-007`, `REQ-NFR-SEC-01`, `REQ-NFR-SEC-03`, `REQ-NFR-SEC-05`, `REQ-F-OFF-001`–`REQ-F-OFF-003`                                                                                                                                                                                               |
| USR        | Akun, identitas login, peran, status, dan reset PIN                                | `users`, endpoint `/users/*`                                                         | `REQ-F-USR-001`, `REQ-F-USR-003`, `REQ-F-USR-004`, `REQ-F-USR-005`, `REQ-F-USR-008`, `REQ-F-USR-009`, `REQ-F-USR-010`, `REQ-F-USR-011`, `REQ-NFR-SEC-01`, `REQ-NFR-SEC-02`, `REQ-NFR-SEC-04`                                                                                                                                           |
| MST        | Tiga unit usaha dan kategori per unit                                              | `business_units`, `categories`                                                          | `REQ-F-PRD-007`, `REQ-F-AUD-004`, `REQ-NFR-CON-01`                                                                                                                                                                                                                                                                                                                                     |
| PRD        | Produk, kode/barcode, satuan, harga, riwayat harga, status aktif                   | `products`, `product_units`, `product_price_history`                                    | `REQ-F-PRD-001`, `REQ-F-PRD-002`, `REQ-F-PRD-003`, `REQ-F-PRD-004`, `REQ-F-PRD-005`, `REQ-F-PRD-006`, `REQ-F-PRD-007`, `REQ-F-PRD-008`, `REQ-F-PRD-009`, `REQ-F-PRD-010`, `REQ-F-PRD-011`, `REQ-NFR-CON-05`                                                                                                                                                                            |
| SAL        | Penjualan, rincian item, pembayaran tunai/bon, pembatalan dan koreksi              | `sales`, `sale_items`, `sale_payments`, `sale_cancellations`                            | `REQ-F-SAL-001`, `REQ-F-SAL-002`, `REQ-F-SAL-003`, `REQ-F-SAL-004`, `REQ-F-SAL-005`, `REQ-F-SAL-006`, `REQ-F-SAL-007`, `REQ-F-SAL-008`, `REQ-F-SAL-009`, `REQ-F-SAL-010`, `REQ-F-SAL-011`, `REQ-F-SAL-012`, `REQ-F-SAL-013`, `REQ-F-SAL-014`, `REQ-F-SAL-015`, `REQ-F-SAL-016`, `REQ-F-SAL-017`, `REQ-F-SAL-018`, `REQ-F-SAL-019`, `REQ-F-SAL-020`, `REQ-NFR-CON-02`, `REQ-NFR-CON-05` |
| INV        | Batch stok, FIFO, pergerakan, penyesuaian, stok minimum                            | `inventory_batches`, `stock_movements`, `stock_adjustments`                             | `REQ-F-INV-001`, `REQ-F-INV-004`, `REQ-F-INV-005`, `REQ-F-INV-006`, `REQ-F-INV-007`, `REQ-F-INV-008`, `REQ-F-INV-009`, `REQ-F-INV-010`, `REQ-F-INV-011`, `REQ-F-INV-012`, `REQ-F-INV-013`, `REQ-F-INV-015`, `REQ-F-INV-016`, `REQ-F-INV-017`, `REQ-F-AUD-005`, `REQ-NFR-CON-06`                                                                                                        |
| PUR        | Pencatatan kulakan dan item pembelian                                              | `stock_purchases`, `stock_purchase_items`                                               | `REQ-F-INV-002`, `REQ-F-INV-003`, `REQ-F-INV-004`, `REQ-F-INV-014`                                                                                                                                                                                                                                                                                                                     |
| CRD        | Pelanggan, piutang per transaksi bon, pembayaran dan alokasi pembayaran            | `customers`, `receivables`, `receivable_payments`, `receivable_payment_allocations`     | `REQ-F-CRD-001`, `REQ-F-CRD-002`, `REQ-F-CRD-003`, `REQ-F-CRD-004`, `REQ-F-CRD-005`, `REQ-F-CRD-006`, `REQ-F-CRD-007`, `REQ-F-CRD-008`, `REQ-F-CRD-009`, `REQ-F-CRD-010`, `REQ-F-CRD-011`, `REQ-F-CRD-012`, `REQ-NFR-CON-03`                                                                                                                                                           |
| FIN        | Kas, pengeluaran, penarikan pemilik, transfer antarunit                            | `cash_accounts`, `cash_transactions`, `expenses`, `owner_withdrawals`, `cash_transfers` | `REQ-F-FIN-001`, `REQ-F-FIN-002`, `REQ-F-FIN-003`, `REQ-F-FIN-004`, `REQ-F-FIN-005`, `REQ-F-FIN-006`, `REQ-F-FIN-007`, `REQ-F-FIN-008`, `REQ-F-FIN-009`, `REQ-F-FIN-010`, `REQ-F-FIN-011`, `REQ-F-FIN-012`, `REQ-F-FIN-013`, `REQ-F-FIN-014`, `REQ-F-FIN-015`, `REQ-NFR-CON-04`                                                                                                        |
| OPS        | Pembukaan dan penutupan operasional harian, saldo awal, saldo fisik, selisih       | `daily_operations`                                                                      | `REQ-F-OPS-001`, `REQ-F-OPS-002`, `REQ-F-OPS-003`, `REQ-F-OPS-004`, `REQ-F-OPS-005`, `REQ-F-OPS-006`, `REQ-F-OPS-007`, `REQ-F-OPS-008`, `REQ-F-OPS-009`, `REQ-F-OPS-010`, `REQ-F-OPS-011`, `REQ-F-OPS-012`                                                                                                                                                                             |
| RPT        | Dashboard, laporan penjualan, laba, piutang, kas, stok, aktivitas kasir            | View dan endpoint `/dashboard`, `/reports/*`                                            | `REQ-F-RPT-001`, `REQ-F-RPT-002`, `REQ-F-RPT-003`, `REQ-F-RPT-004`, `REQ-F-RPT-005`, `REQ-F-RPT-006`, `REQ-F-RPT-007`, `REQ-F-RPT-008`, `REQ-F-RPT-009`, `REQ-F-RPT-010`, `REQ-F-RPT-011`, `REQ-F-RPT-012`, `REQ-F-RPT-013`, `REQ-F-RPT-014`, `REQ-F-RPT-015`, `REQ-F-RPT-016`, `REQ-NFR-PERF-03`, `REQ-NFR-PERF-04`                                                                   |
| SYNC       | Bootstrap data lokal, batch sinkronisasi, status catatan sinkronisasi              | `sync_records`, endpoint `/sync/*`                                                      | `REQ-F-OFF-001`, `REQ-F-OFF-002`, `REQ-F-OFF-003`, `REQ-F-OFF-004`, `REQ-F-OFF-005`, `REQ-F-OFF-006`, `REQ-F-OFF-007`, `REQ-F-OFF-008`, `REQ-F-OFF-009`, `REQ-F-OFF-010`, `REQ-F-OFF-011`, `REQ-F-SAL-014`, `REQ-NFR-REL-01`, `REQ-NFR-REL-05`, `REQ-NFR-SEC-06`, `REQ-NFR-COMP-02`, `REQ-NFR-SCALE-01`                                                                                |
| AUD        | Riwayat perubahan penting                                                          | `audit_logs`                                                                            | `REQ-F-AUD-001`, `REQ-F-AUD-002`, `REQ-F-AUD-003`, `REQ-F-USR-010`, `REQ-NFR-SEC-07`, `REQ-NFR-MNT-01`                                                                                                                                                                                                                                                                                 |
| NTF        | Notifikasi dan status baca                                                         | `notifications`, `notification_reads`                                                   | `REQ-F-INV-016`, `REQ-F-FIN-014`                                                                                                                                                                                                                                                                                                                                                       |
| SET        | Pengaturan sistem dan pencatatan backup                                            | `app_settings`, `backup_logs`                                                           | `REQ-F-AUD-004`, `REQ-F-AUD-006`, `REQ-NFR-REL-02`, `REQ-NFR-REL-03`, `REQ-NFR-REL-07`, `REQ-NFR-MNT-02`                                                                                                                                                                                                                                                                               |

### 2.2 Kebutuhan Non-Fungsional

| Kategori        | Kebutuhan desain                                                       | Pendekatan                                                                 | Kebutuhan terkait                                                                                                                                                                                           |
| --------------- | ---------------------------------------------------------------------- | -------------------------------------------------------------------------- | ----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| Konsistensi     | Penjualan, pembayaran, piutang, stok, dan kas harus saling konsisten   | Transaksi basis data atomik, constraint, foreign key, dan trigger validasi | `REQ-NFR-CON-01`, `REQ-NFR-CON-02`, `REQ-NFR-CON-03`, `REQ-NFR-CON-04`, `REQ-NFR-CON-05`, `REQ-NFR-CON-06`                                                                                                  |
| Offline         | Penjualan tertentu dapat dicatat tanpa internet                        | IndexedDB sebagai antrean lokal dan mekanisme sinkronisasi                 | `REQ-F-OFF-001`, `REQ-F-OFF-002`, `REQ-F-OFF-003`, `REQ-F-OFF-004`, `REQ-F-OFF-005`, `REQ-F-OFF-006`, `REQ-F-OFF-007`, `REQ-F-OFF-008`, `REQ-F-OFF-009`, `REQ-F-OFF-010`, `REQ-F-OFF-011`, `REQ-NFR-REL-05` |
| Idempotensi     | Pengiriman ulang tidak boleh membuat transaksi ganda                   | UUID dari klien dengan unique constraint di server                         | `REQ-F-SAL-014`, `REQ-F-OFF-005`, `REQ-F-OFF-011`                                                                                                                                                           |
| Keamanan        | PIN tidak disimpan sebagai teks biasa                                  | Hash PIN, HTTPS/TLS, validasi input, dan RBAC                              | `REQ-NFR-SEC-01`, `REQ-NFR-SEC-02`, `REQ-NFR-SEC-03`, `REQ-NFR-SEC-04`, `REQ-NFR-SEC-05`, `REQ-NFR-SEC-06`, `REQ-NFR-SEC-07`                                                                                |
| Privasi peran   | Kasir tidak boleh melihat informasi modal dan laporan keuangan pemilik | Respons API disaring menurut peran dan otorisasi backend                   | `REQ-F-RPT-012`, `REQ-F-RPT-013`, `REQ-NFR-SEC-02`                                                                                                                                                          |
| Auditabilitas   | Perubahan penting harus dapat ditelusuri                               | `audit_logs` dan koreksi tanpa penghapusan permanen                        | `REQ-F-AUD-001`, `REQ-F-AUD-002`, `REQ-F-AUD-003`, `REQ-NFR-SEC-07`                                                                                                                                         |
| Keterpeliharaan | Perubahan struktur basis data harus terkontrol                         | Migrasi skema berversi menggunakan Flyway                                  | `REQ-NFR-MNT-01`, `REQ-NFR-MNT-02`, `REQ-NFR-MNT-03`                                                                                                                                                        |
| Ketersediaan    | Data harus dapat dipulihkan setelah gangguan                           | Backup harian, retensi 7 hari (usulan), lokasi terpisah, dan uji pemulihan | `REQ-NFR-REL-01`, `REQ-NFR-REL-02`, `REQ-NFR-REL-03`, `REQ-NFR-REL-04`, `REQ-NFR-REL-07`                                                                                                                    |
| Kegunaan        | Antarmuka harus mudah dipakai pada HP dan laptop                       | Desain responsif, bahasa Indonesia, dan alur kasir ringkas                 | `REQ-NFR-USA-01`, `REQ-NFR-USA-02`, `REQ-NFR-USA-03`, `REQ-NFR-USA-04`, `REQ-NFR-USA-05`, `REQ-NFR-USA-06`, `REQ-NFR-COMP-01`                                                                               |
| Biaya           | Infrastruktur sesuai kemampuan usaha                                   | Evaluasi kuota dan biaya aktual setiap penyedia sebelum produksi           | — (tidak ada padanan di SRS; lihat keputusan no. 10)                                                                                                                                                        |

---

## 3. Arsitektur Sistem

### 3.1 Diagram Arsitektur Tingkat Tinggi

```mermaid
flowchart TB
    U[Pengguna: Pemilik / Kasir]
    subgraph CLIENT[Perangkat pengguna]
      PWA[React PWA]
      SW[Service Worker]
      IDB[(IndexedDB)]
      QUEUE[Antrean transaksi offline]
      CACHE[Cache produk, harga, stok]
      PWA <--> SW
      PWA <--> IDB
      IDB --- QUEUE
      IDB --- CACHE
    end

    subgraph EDGE[Lapisan akses]
      HTTPS[HTTPS / TLS]
      RP[Reverse Proxy: Caddy atau Nginx]
    end

    subgraph APP[Backend Java - Modular Monolith]
      API[REST API]
      AUTH[Autentikasi dan RBAC]
      BIZ[Modul bisnis]
      SYNC[Layanan sinkronisasi]
      AUD[Audit log]
      API --> AUTH
      API --> BIZ
      API --> SYNC
      BIZ --> AUD
      SYNC --> AUD
    end

    DB[(PostgreSQL / Supabase)]
    OBJ[(Object Storage: backup di lokasi terpisah)]

    U --> PWA
    PWA <-->|HTTPS saat online| HTTPS
    HTTPS --> RP --> API
    BIZ <--> DB
    SYNC <--> DB
    DB -. backup harian .-> OBJ
```

**Penjelasan alur:**

1. Pengguna mengakses aplikasi melalui browser atau PWA di HP/laptop.
2. Service Worker menyajikan app shell dan aset yang telah dicache.
3. Data operasional lokal yang dibutuhkan untuk mode offline disimpan di IndexedDB.
4. Ketika online, permintaan dikirim melalui HTTPS dan reverse proxy menuju REST API.
5. Backend memvalidasi autentikasi, peran, aturan bisnis, dan konsistensi data.
6. PostgreSQL menjadi sumber kebenaran data bersama.
7. Perubahan penting dicatat ke audit log. Backup basis data disimpan terpisah dari database utama.

### 3.2 Gaya Arsitektur dan Alasan

Arsitektur yang dipilih adalah **modular monolith** pada backend dan **PWA local-first** pada sisi klien.

| ID      | Keputusan arsitektur                           | Alasan                                                                                                                        | Kebutuhan terkait                                                                                                            | ADR terkait |
| ------- | ---------------------------------------------- | ----------------------------------------------------------------------------------------------------------------------------- | ---------------------------------------------------------------------------------------------------------------------------- | ----------- |
| `AD-01` | Backend modular monolith                       | Satu proses deployment dan satu basis data lebih sederhana untuk skala usaha Rumahan                                          | `REQ-NFR-SCALE-01`, `REQ-NFR-SCALE-03`, `REQ-NFR-CON-02`                                                                     | ADR-0002 |
| `AD-02` | PWA React dengan Service Worker                | Satu aplikasi responsif untuk HP dan laptop serta mendukung cache aplikasi                                                    | `REQ-NFR-USA-04`, `REQ-NFR-COMP-01`, `REQ-NFR-COMP-02`                                                                       | — |
| `AD-03` | IndexedDB untuk data lokal dan antrean offline | Transaksi dapat disimpan di perangkat ketika jaringan terputus                                                                | `REQ-F-OFF-001`, `REQ-F-OFF-002`, `REQ-F-OFF-003`, `REQ-NFR-REL-05`, `REQ-NFR-SEC-06`, `REQ-NFR-COMP-02`                     | ADR-0010 |
| `AD-04` | PostgreSQL sebagai sumber kebenaran            | Relasi dan transaksi kuat dibutuhkan untuk stok, penjualan, piutang, serta kas                                                | `REQ-NFR-CON-01`, `REQ-NFR-CON-02`, `REQ-NFR-CON-03`, `REQ-NFR-CON-04`, `REQ-NFR-CON-05`, `REQ-NFR-CON-06`, `REQ-NFR-REL-01` | ADR-0004, ADR-0005, ADR-0006 |
| `AD-05` | REST API berversi `/api/v1`                    | Kontrak komunikasi frontend-backend jelas dan terdokumentasi                                                                  | `REQ-F-USR-009`, `REQ-F-OFF-009`, `REQ-NFR-SCALE-01`                                                                         | ADR-0008 |
| `AD-06` | UUID klien dan operasi idempoten               | Pengiriman ulang transaksi offline tidak menggandakan data                                                                    | `REQ-F-SAL-014`, `REQ-F-OFF-005`, `REQ-F-OFF-007`, `REQ-F-OFF-011`                                                           | ADR-0010 |
| `AD-07` | Audit log append-only secara konseptual        | Perubahan penting dapat ditelusuri tanpa menghapus riwayat                                                                    | `REQ-F-AUD-001`, `REQ-F-AUD-002`, `REQ-F-AUD-003`, `REQ-NFR-SEC-07`                                                          | — |
| `AD-08` | Pemisahan data berdasarkan unit usaha          | Laporan dan saldo dapat dipisahkan untuk sembako, galon, dan LPG                                                              | `REQ-F-PRD-007`, `REQ-F-FIN-001`, `REQ-F-RPT-016`, `REQ-NFR-CON-01`                                                          | CON-02 |
| `AD-09` | Flyway untuk migrasi skema                     | Struktur database berubah melalui skrip SQL berversi (format `V<n>__<deskripsi>.sql` pada `src/main/resources/db/migration/`) | `REQ-NFR-MNT-01`, `REQ-NFR-MNT-03`                                                                                           | ADR-0007 |

#### Batasan offline

Mode offline berlaku pada perangkat yang telah memiliki aplikasi dan data lokal yang diperlukan. Sinkronisasi antarperangkat tetap memerlukan koneksi ke backend. Apabila beberapa perangkat harus saling bertukar transaksi secara langsung ketika internet mati, diperlukan server lokal/LAN yang tidak termasuk dalam rancangan dasar ini.

### 3.3 Technology Stack

| Lapisan            | Teknologi                       | Tanggung jawab / alasan                                                                                  |
| ------------------ | ------------------------------- | -------------------------------------------------------------------------------------------------------- |
| Frontend           | React + JavaScript/TypeScript   | Antarmuka komponen dan aplikasi responsif                                                                |
| Build frontend     | Vite                            | Build dan development server frontend                                                                    |
| PWA                | Service Worker                  | Cache app shell dan dukungan aplikasi terpasang                                                          |
| Penyimpanan lokal  | IndexedDB                       | Cache data dan antrean transaksi offline                                                                 |
| Backend            | Java + Spring Boot              | REST API, aturan bisnis, keamanan, dan transaksi                                                         |
| ORM / akses data   | Spring Data JPA + Hibernate     | Pemetaan objek Java ke tabel relasional                                                                  |
| Verifikasi modul   | Spring Modulith                 | Memverifikasi batas dan dependensi asiklik antarmodul (`ApplicationModules.verify()`)                    |
| Database migration | Flyway                          | Migrasi skema SQL yang berversi                                                                          |
| Database           | PostgreSQL                      | Penyimpanan relasional transaksional                                                                     |
| Platform database  | Supabase (PostgreSQL terkelola) | Hosting database; bukan pengganti PostgreSQL atau ORM                                                    |
| Frontend hosting   | Vercel                          | Hosting aplikasi frontend; ketentuan paket komersial harus diperiksa                                     |
| Backend hosting    | Railway                         | Deployment layanan Java; biaya dan kebijakan tidur layanan perlu diperiksa                               |
| Reverse proxy      | Caddy (pilihan awal)            | Reverse proxy dan otomatisasi HTTPS; Nginx menjadi alternatif bila membutuhkan kontrol rate-limit bawaan |
| Source control     | GitHub                          | Pengelolaan kode dan riwayat perubahan                                                                   |
| CI/CD              | GitHub Actions                  | Build, pengujian, dan deployment otomatis                                                                |
| Dokumentasi API    | OpenAPI 3.1                     | Kontrak endpoint dan skema request/response                                                              |

**Catatan keputusan infrastruktur:** Vercel dan Railway merupakan pilihan deployment yang direncanakan, bukan jaminan bahwa sistem produksi dapat berjalan tanpa biaya. Paket gratis, batas pemakaian, kebijakan komersial, persistensi, dan biaya aktual harus diverifikasi sebelum aplikasi digunakan untuk transaksi usaha sehari-hari.

### 3.4 Komponen Sistem

| Komponen                    | Tanggung jawab                                                         | Lokasi                           |
| --------------------------- | ---------------------------------------------------------------------- | -------------------------------- |
| React PWA                   | Antarmuka kasir, pemilik, produk, stok, piutang, dan laporan           | Browser HP/laptop                |
| Service Worker              | Cache app shell dan aset statis                                        | Browser                          |
| IndexedDB                   | Cache produk/harga/stok dan antrean transaksi                          | Browser                          |
| API Gateway / Reverse Proxy | Terminasi TLS, penerusan request, dan perlindungan akses dasar         | Lapisan hosting                  |
| Spring Boot API             | Autentikasi, otorisasi, validasi, aturan bisnis, dan response API      | Railway atau server Java         |
| Modul bisnis                | Penjualan, produk, inventaris, piutang, keuangan, operasional, laporan | Backend                          |
| Sync Service                | Penerimaan, pemeriksaan, dan pemrosesan transaksi offline              | Backend                          |
| PostgreSQL                  | Data utama dan relasi transaksi                                        | Supabase                         |
| Flyway                      | Menjalankan migrasi database secara berurutan                          | Pipeline/backend                 |
| Audit Service               | Mencatat perubahan penting                                             | Backend + PostgreSQL             |
| Backup job                  | Membuat dan mengirim backup harian                                     | Runner terpisah / layanan backup |

### 3.5 Layanan Pihak Ketiga

| Layanan        | Fungsi                              | Catatan                                                            |
| -------------- | ----------------------------------- | ------------------------------------------------------------------ |
| GitHub         | Repositori kode dan workflow CI/CD  | Akses repositori perlu diamankan                                   |
| Vercel         | Hosting frontend                    | Pastikan paket dan ketentuan sesuai penggunaan komersial           |
| Railway        | Hosting backend Java                | Periksa biaya berdasarkan pemakaian dan ketersediaan layanan       |
| Supabase       | PostgreSQL terkelola                | Periksa batas penyimpanan, jeda proyek, backup, dan opsi pemulihan |
| Object Storage | Menyimpan backup di lokasi terpisah | Penyedia dan paket belum dikunci                                   |
| Monitoring     | Memantau endpoint dan error         | Produk dan paket final belum ditetapkan                            |

---

## 4. Desain Modul Aplikasi

### 4.1 Peta Modul

| Kode   | Modul              | Tanggung jawab                                     | Ketergantungan utama                           |
| ------ | ------------------ | -------------------------------------------------- | ---------------------------------------------- |
| `AUTH` | Autentikasi        | Login, logout, unlock, sesi                        | USR                                            |
| `USR`  | Pengguna           | Identitas, peran, PIN, status akun                 | AUD                                            |
| `MST`  | Master Unit        | Unit usaha dan kategori                            | USR                                            |
| `PRD`  | Produk dan Harga   | Produk, satuan, harga, riwayat harga               | MST, USR                                       |
| `SAL`  | Penjualan          | Transaksi, item, pembayaran, pembatalan            | PRD, INV, CRD, FIN                             |
| `PUR`  | Pembelian/Kulakan  | Pencatatan pembelian dan item pembelian            | PRD, INV, FIN                                  |
| `INV`  | Persediaan         | Batch, FIFO, pergerakan, penyesuaian, stok minimum | PRD                                            |
| `CRD`  | Piutang            | Pelanggan, piutang, pembayaran, alokasi            | FIN                                            |
| `FIN`  | Keuangan dan Kas   | Kas, pengeluaran, penarikan, transfer              | MST                                            |
| `OPS`  | Operasional Harian | Buka/tutup operasional dan rekonsiliasi            | FIN                                            |
| `RPT`  | Laporan            | Dashboard, penjualan, laba, kas, stok, piutang     | Semua modul transaksi                          |
| `SYNC` | Sinkronisasi       | Bootstrap, antrean, idempotensi, status sinkron    | SAL, CRD, FIN, INV                             |
| `AUD`  | Audit Log          | Riwayat perubahan penting                          | — (modul lain yang memanggil AUD)              |
| `NTF`  | Notifikasi         | Notifikasi stok dan informasi sistem               | INV, FIN, OPS, SET (mendengarkan domain event) |
| `SET`  | Pengaturan         | Pengaturan aplikasi dan backup log                 | AUTH, AUD                                      |

**Aturan dependensi antarmodul**

- Graf dependensi pada tabel di atas harus **asiklik**. Arahnya dari modul transaksi (`SAL`, `PUR`, `CRD`, `OPS`) ke modul dasar (`INV`, `FIN`, `PRD`, `MST`, `USR`, `AUD`). Contoh: `SAL` memanggil `INV`, `CRD`, dan `FIN`, tetapi `INV`, `CRD`, dan `FIN` tidak memanggil balik `SAL`; `PUR` memanggil `INV` dan `FIN`; `CRD` memanggil `FIN`; `OPS` membaca `FIN`; `AUTH` memakai `USR`.
- Modul dasar tidak boleh mengetahui modul transaksi. Catatan kas dan pergerakan stok merujuk sumbernya melalui tipe dan ID sumber, dan hubungan antartabel di basis data (foreign key) tidak dihitung sebagai dependensi kode.
- Kejadian yang perlu diketahui modul lain (stok habis, pengeluaran baru, backup gagal) diumumkan sebagai domain event. `NTF` yang mendengarkan event tersebut, sehingga `INV`, `FIN`, dan `SET` tidak bergantung pada `NTF`.
- Aturan ini diverifikasi otomatis dengan Spring Modulith (`ApplicationModules.verify()`) pada pipeline CI; siklus antarmodul membuat build gagal.

### 4.2 Rincian Modul

#### 4.2.1 AUTH — Autentikasi

**Kebutuhan terkait:** `REQ-F-USR-002`, `REQ-F-USR-006`, `REQ-F-USR-007`, `REQ-NFR-SEC-01`, `REQ-NFR-SEC-03`

- Login menggunakan username dan PIN.
- PIN disimpan sebagai hash, bukan teks biasa.
- Sesi terkunci otomatis setelah 5 menit tidak aktif.
- Saat terkunci, pengguna harus melakukan autentikasi ulang.
- Percobaan PIN salah dibatasi dan dapat menyebabkan penguncian sementara.
- Token autentikasi digunakan untuk mengakses endpoint terlindungi.
- **Pembukaan sesi terkunci saat offline (`REQ-F-USR-007`):** perangkat memverifikasi PIN secara lokal tanpa memanggil server, supaya Kasir tetap dapat mencatat transaksi offline (`REQ-F-OFF-001`). Saat online, pembukaan tetap memakai `/auth/unlock`. Rancangannya:
  - _Verifier PIN lokal_ dibuat di perangkat setiap kali pengguna berhasil login atau unlock secara online. Verifier adalah hasil turunan kunci yang lambat dan berasam acak per perangkat (misalnya PBKDF2 melalui WebCrypto) dari PIN yang baru diketik. Verifier disimpan di IndexedDB beserta ID pengguna, parameter, dan waktu pembuatan.
  - PIN asli dan hash PIN milik server tidak pernah disimpan di perangkat. Verifier hanya berlaku di perangkat tersebut dan untuk pengguna tersebut.
  - Unlock offline hanya melanjutkan sesi pengguna yang terakhir masuk di perangkat itu dan hanya membuka fungsi yang tersedia offline (pencatatan transaksi). Fungsi khusus Pemilik tetap membutuhkan koneksi.
  - Percobaan PIN salah dibatasi secara lokal. Setelah batas terlampaui (usulan 5 kali berturut-turut), unlock offline ditolak sampai pengguna berhasil mengautentikasi secara online.
  - Verifier punya masa berlaku sejak autentikasi online terakhir (usulan 7 hari). Setelah kedaluwarsa, unlock offline ditolak.
  - Verifier dihapus saat logout, saat server menandai akun nonaktif atau PIN direset (diketahui pada kontak berikutnya dengan server), dan saat pengguna berpindah ke akun lain di perangkat yang sama.
  - Penguncian otomatis 5 menit tanpa aktivitas tetap berjalan di klien saat offline.
  - Unlock offline tidak menghasilkan token server. Saat koneksi kembali, pengguna wajib login atau unlock online sebelum antrean dikirim. Transaksi yang dibuat setelah unlock offline diberi penanda pada metadata sinkronisasi. Bila server menemukan akun sudah nonaktif atau PIN sudah direset, transaksi ditandai untuk ditinjau (bagian 9.3), tidak ditolak diam-diam dan tidak diterima begitu saja.

#### 4.2.2 USR — Pengguna dan Hak Akses

**Kebutuhan terkait:** `REQ-F-USR-001`, `REQ-F-USR-003`, `REQ-F-USR-004`, `REQ-F-USR-005`, `REQ-F-USR-008`, `REQ-F-USR-009`, `REQ-F-USR-010`, `REQ-F-USR-011`, `REQ-NFR-SEC-02`, `REQ-NFR-SEC-04`

- Peran utama: `owner` dan `cashier`.
- Pemilik dapat membuat pengguna, mengubah peran/status, dan mengatur ulang PIN.
- Kasir tidak memperoleh akses ke harga modal dan laporan keuangan yang dibatasi.
- Pemeriksaan hak akses wajib dilakukan di backend pada setiap endpoint; menyembunyikan menu di frontend bukan mekanisme keamanan.

#### 4.2.3 MST — Unit Usaha dan Kategori

**Kebutuhan terkait:** `REQ-F-PRD-007`, `REQ-F-AUD-004`, `REQ-NFR-CON-01`

Unit usaha awal yang dimasukkan ke database:

| Kode    | Nama         |
| ------- | ------------ |
| SEMBAKO | Toko Sembako |
| GALON   | Air Galon    |
| LPG     | LPG 3 kg     |

Kategori produk terikat pada unit usaha. Setiap data transaksi dan stok harus merujuk pada unit yang sesuai untuk mencegah pencampuran pencatatan.

#### 4.2.4 PRD — Produk dan Harga

**Kebutuhan terkait:** `REQ-F-PRD-001`, `REQ-F-PRD-002`, `REQ-F-PRD-003`, `REQ-F-PRD-004`, `REQ-F-PRD-005`, `REQ-F-PRD-006`, `REQ-F-PRD-007`, `REQ-F-PRD-008`, `REQ-F-PRD-009`, `REQ-F-PRD-010`, `REQ-F-PRD-011`, `REQ-NFR-CON-05`

- Produk memiliki nama, kode opsional, barcode opsional, satuan dasar, batas stok minimum, harga modal, dan harga jual.
- Kode, barcode, dan nama produk dijaga agar tidak duplikat dalam unit usaha yang sama.
- Produk dinonaktifkan, bukan dihapus permanen.
- Satuan pembelian alternatif memiliki faktor konversi ke satuan dasar. Contoh: satu karung beras = 50 kg.
- Riwayat perubahan harga disimpan sehingga perubahan harga saat ini tidak mengubah catatan transaksi terdahulu.
- Kasir menerima representasi produk tanpa harga modal.

#### 4.2.5 SAL — Penjualan

**Kebutuhan terkait:** `REQ-F-SAL-001`, `REQ-F-SAL-002`, `REQ-F-SAL-003`, `REQ-F-SAL-004`, `REQ-F-SAL-005`, `REQ-F-SAL-006`, `REQ-F-SAL-007`, `REQ-F-SAL-008`, `REQ-F-SAL-009`, `REQ-F-SAL-010`, `REQ-F-SAL-011`, `REQ-F-SAL-012`, `REQ-F-SAL-013`, `REQ-F-SAL-014`, `REQ-F-SAL-015`, `REQ-F-SAL-016`, `REQ-F-SAL-017`, `REQ-F-SAL-018`, `REQ-F-SAL-019`, `REQ-F-SAL-020`, `REQ-NFR-CON-02`, `REQ-NFR-CON-05`

Alur penjualan:

1. Kasir memilih unit usaha dan mencari produk.
2. Sistem memuat harga dan ketersediaan stok yang diketahui.
3. Kasir memasukkan kuantitas.
4. Backend/klien menghitung rincian dan total.
5. Kasir mencatat pembayaran tunai, bon, atau kombinasi keduanya sesuai aturan.
6. Transaksi disimpan secara atomik dan stok dialokasikan dari batch FIFO.
7. Sistem mencatat pergerakan stok, pembayaran, dan piutang bila terdapat bagian bon.
8. Transaksi memperoleh nomor dan identitas unik.

Aturan penting:

- Harga dan rincian transaksi disimpan sebagai snapshot.
- Total transaksi harus sama dengan total item dan total pembayaran.
- Bagian bon harus sama dengan nilai piutang yang dibuat.
- Transaksi bon wajib terhubung ke pelanggan.
- Pembatalan tidak menghapus transaksi asal; pembatalan memiliki catatan alasan dan pelaku.
- Koreksi transaksi dapat dilakukan oleh Pemilik dan Kasir (`REQ-F-SAL-020`). Setiap koreksi mencatat nilai sebelum dan sesudah, waktu, dan pengguna, serta terhubung ke transaksi asal. Kasir dan Pemilik berhak melakukan koreksi sesuai matriks hak akses SRS v0.1; pemeriksaan peran dilakukan di backend pada `/sales/{id}/corrections`.
- Transaksi tidak boleh menghasilkan stok atau kas yang berubah sebagian akibat kegagalan proses.

#### 4.2.6 PUR — Pembelian / Kulakan

**Kebutuhan terkait:** `REQ-F-INV-002`, `REQ-F-INV-003`, `REQ-F-INV-004`, `REQ-F-INV-014`

- Pembelian dicatat per unit usaha.
- Setiap pembelian memiliki rincian produk, kuantitas, satuan pembelian, faktor konversi, biaya, dan harga jual batch.
- Kuantitas pembelian dikonversi ke satuan dasar.
- Pembelian menghasilkan batch persediaan baru.
- Pembelian stok tidak langsung diperlakukan sebagai beban laba-rugi; HPP diakui ketika barang terjual.
- Status pembayaran kulakan dan dampaknya terhadap kas harus mengikuti aturan transaksi yang ditetapkan pada skema.

#### 4.2.7 INV — Persediaan dan FIFO

**Kebutuhan terkait:** `REQ-F-INV-001`, `REQ-F-INV-004`, `REQ-F-INV-005`, `REQ-F-INV-006`, `REQ-F-INV-007`, `REQ-F-INV-008`, `REQ-F-INV-009`, `REQ-F-INV-010`, `REQ-F-INV-011`, `REQ-F-INV-012`, `REQ-F-INV-013`, `REQ-F-INV-015`, `REQ-F-INV-016`, `REQ-F-INV-017`, `REQ-F-AUD-005`, `REQ-NFR-CON-06`

- Persediaan dilacak per batch.
- Batch menyimpan kuantitas awal, sisa kuantitas, modal per satuan, harga jual, dan waktu penerimaan.
- Pengeluaran stok penjualan menggunakan batch tertua yang masih memiliki stok (FIFO).
- Setiap perubahan stok dicatat di `stock_movements`.
- Penyesuaian stok membutuhkan alasan.
- Stok minimum digunakan untuk menandai status aman, rendah, atau habis.
- Daftar kulakan bersifat manual; sistem tidak menghitung prediksi jumlah pembelian otomatis.
- Batch deficit disediakan untuk menangani kondisi stok minus yang timbul dari konflik/sinkronisasi offline dan harus ditinjau.

#### 4.2.8 CRD — Pelanggan dan Piutang

**Kebutuhan terkait:** `REQ-F-CRD-001`, `REQ-F-CRD-002`, `REQ-F-CRD-003`, `REQ-F-CRD-004`, `REQ-F-CRD-005`, `REQ-F-CRD-006`, `REQ-F-CRD-007`, `REQ-F-CRD-008`, `REQ-F-CRD-009`, `REQ-F-CRD-010`, `REQ-F-CRD-011`, `REQ-F-CRD-012`, `REQ-NFR-CON-03`

- Pelanggan dapat digunakan lintas unit usaha.
- Setiap transaksi yang memiliki bagian bon membuat piutang yang terikat pada unit asal transaksi.
- Pembayaran piutang dicatat terpisah dari penjualan.
- Satu pembayaran dapat dialokasikan ke satu atau lebih piutang melalui tabel alokasi.
- Jumlah alokasi harus sama dengan jumlah pembayaran dan tidak boleh dialokasikan ke piutang pelanggan lain.
- Sisa piutang tidak boleh menjadi negatif.
- Pembayaran dialokasikan terlebih dahulu ke piutang yang dipilih pelanggan/Kasir. Jika pembayaran melebihi sisa piutang tersebut, kelebihannya dialokasikan ke piutang pelanggan yang belum lunas paling lama, termasuk lintas unit usaha. Setiap alokasi dan penerimaan kas tetap dicatat pada unit usaha asal piutang yang menerimanya ([Decision Log #1](decision-log.md)).

#### 4.2.9 FIN — Keuangan dan Kas

**Kebutuhan terkait:** `REQ-F-FIN-001`, `REQ-F-FIN-002`, `REQ-F-FIN-003`, `REQ-F-FIN-004`, `REQ-F-FIN-005`, `REQ-F-FIN-006`, `REQ-F-FIN-007`, `REQ-F-FIN-008`, `REQ-F-FIN-009`, `REQ-F-FIN-010`, `REQ-F-FIN-011`, `REQ-F-FIN-012`, `REQ-F-FIN-013`, `REQ-F-FIN-014`, `REQ-F-FIN-015`, `REQ-NFR-CON-04`

- Kas dicatat per unit usaha.
- Penerimaan dan pengeluaran kas direkam sebagai transaksi kas yang terhubung dengan sumbernya.
- Jenis transaksi mencakup dampak penjualan tunai, pembayaran piutang, pengeluaran, penarikan pemilik, transfer antarunit, pembelian stok, dan penutupan operasional sesuai skema.
- Transfer antarunit harus memiliki sisi asal dan tujuan agar tidak dihitung sebagai pendapatan usaha gabungan.
- Penarikan rumah tangga dibedakan dari biaya operasional.
- Perhitungan kas harus dapat direkonsiliasi dengan saldo fisik.
- Pemilik dan Kasir dapat mencatat pengeluaran operasional (`REQ-F-FIN-006`). Penarikan rumah tangga dan transfer kas hanya dapat dicatat Pemilik sesuai matriks hak akses SRS v0.1.
- Pencatatan pengeluaran baru menerbitkan domain event yang diubah `NTF` menjadi notifikasi ke Pemilik (`REQ-F-FIN-014`).

#### 4.2.10 OPS — Operasional Harian

**Kebutuhan terkait:** `REQ-F-OPS-001`, `REQ-F-OPS-002`, `REQ-F-OPS-003`, `REQ-F-OPS-004`, `REQ-F-OPS-005`, `REQ-F-OPS-006`, `REQ-F-OPS-007`, `REQ-F-OPS-008`, `REQ-F-OPS-009`, `REQ-F-OPS-010`, `REQ-F-OPS-011`, `REQ-F-OPS-012`

- Operasional dibuka dan ditutup per unit usaha.
- Saldo awal, saldo fisik, dan selisih kas dicatat.
- Hari tanpa aktivitas dapat dicatat sebagai non-operasional.
- Koreksi setelah penutupan harus mempertahankan riwayat perubahan.
- Ringkasan penutupan dihitung dari transaksi kas yang terkait dengan tanggal operasional dan unit usaha.

#### 4.2.11 RPT — Dashboard dan Laporan

**Kebutuhan terkait:** `REQ-F-RPT-001`, `REQ-F-RPT-002`, `REQ-F-RPT-003`, `REQ-F-RPT-004`, `REQ-F-RPT-005`, `REQ-F-RPT-006`, `REQ-F-RPT-007`, `REQ-F-RPT-008`, `REQ-F-RPT-009`, `REQ-F-RPT-010`, `REQ-F-RPT-011`, `REQ-F-RPT-012`, `REQ-F-RPT-013`, `REQ-F-RPT-014`, `REQ-F-RPT-015`, `REQ-F-RPT-016`, `REQ-NFR-PERF-03`, `REQ-NFR-PERF-04`

Laporan yang disediakan melalui kontrak API meliputi:

- Ringkasan penjualan.
- Penjualan per produk.
- Laba.
- Piutang.
- Kas.
- Stok.
- Aktivitas kasir.
- Dashboard gabungan dan informasi per unit usaha.
- Ekspor laporan PDF melalui endpoint laporan.

Laporan laba menggunakan pendapatan dikurangi HPP dari alokasi batch. Pengeluaran operasional dan penarikan pemilik ditampilkan sebagai kategori keuangan yang berbeda.

#### 4.2.12 SYNC — Offline dan Sinkronisasi

**Kebutuhan terkait:** `REQ-F-OFF-001`, `REQ-F-OFF-002`, `REQ-F-OFF-003`, `REQ-F-OFF-004`, `REQ-F-OFF-005`, `REQ-F-OFF-006`, `REQ-F-OFF-007`, `REQ-F-OFF-008`, `REQ-F-OFF-009`, `REQ-F-OFF-010`, `REQ-F-OFF-011`, `REQ-F-SAL-014`, `REQ-NFR-REL-01`, `REQ-NFR-REL-05`, `REQ-NFR-SEC-06`, `REQ-NFR-COMP-02`, `REQ-NFR-SCALE-01`

- Aplikasi menyimpan transaksi offline yang didukung ke IndexedDB.
- Setiap transaksi offline memiliki `client_uuid` yang unik.
- Saat koneksi kembali, klien mengirim antrean secara terkontrol.
- Server memeriksa UUID agar pengiriman ulang tidak membuat data ganda.
- Server mencatat status penerimaan/pemrosesan sinkronisasi.
- Konflik stok atau kondisi yang membutuhkan pemeriksaan ditandai untuk ditinjau, bukan diam-diam dianggap sukses.
- Status sukses online hanya ditampilkan setelah server memberikan pengakuan; saat offline, status lokal harus dibedakan dari status tersinkron.

#### 4.2.13 AUD — Audit Log

**Kebutuhan terkait:** `REQ-F-AUD-001`, `REQ-F-AUD-002`, `REQ-F-AUD-003`, `REQ-F-USR-010`, `REQ-NFR-SEC-07`, `REQ-NFR-MNT-01`

- Perubahan penting dicatat di sisi server.
- Catatan audit memuat pelaku, waktu, tindakan, entitas, dan informasi perubahan yang relevan sesuai implementasi.
- Audit log tidak boleh dihapus atau diubah melalui fungsi operasional biasa.
- Koreksi transaksi menggunakan catatan koreksi/pembatalan yang terhubung ke transaksi asal.

#### 4.2.14 NTF — Notifikasi

**Kebutuhan terkait:** `REQ-F-INV-016`, `REQ-F-FIN-014`

- Sistem menyediakan notifikasi dan status baca per pengguna.
- Notifikasi dapat digunakan untuk informasi stok rendah/habis dan kejadian operasional yang ditetapkan.
- Notifikasi stok habis dibuat ketika stok produk mencapai nol; daftar stok rendah tetap tersedia pada halaman persediaan (`REQ-F-INV-016`).
- Notifikasi pengeluaran baru dibuat setiap kali pengeluaran dicatat (`REQ-F-FIN-014`), dan ditampilkan kepada Pemilik di dalam aplikasi. Pemberitahuan di luar aplikasi menunggu keputusan no. 7 (bagian 13.1).
- Notifikasi bukan pengganti validasi bisnis pada saat transaksi.

#### 4.2.15 SET — Pengaturan

**Kebutuhan terkait:** `REQ-F-AUD-004`, `REQ-F-AUD-006`, `REQ-NFR-REL-02`, `REQ-NFR-REL-03`, `REQ-NFR-REL-07`, `REQ-NFR-MNT-02`

- Pengaturan aplikasi disimpan di `app_settings`; hasil setiap eksekusi backup disimpan di `backup_logs`.
- Pemilik dapat mengubah nama unit usaha dan identitas dasar usaha (`REQ-F-AUD-004`). Hanya Pemilik yang dapat mengubah pengaturan; peran diperiksa di backend dan setiap perubahan dicatat di audit log.
- Kebijakan backup (interval harian dan retensi 7 hari, usulan) dibaca job backup dari pengaturan ini (bagian 11.1).
- Entri `backup_logs` berstatus gagal menerbitkan domain event yang diubah `NTF` menjadi peringatan kepada Pemilik (`REQ-NFR-REL-07`).
- Waktu ditampilkan dalam WIB dan uang dalam Rupiah tanpa desimal sebagai ketentuan tetap (`REQ-F-AUD-006`), bukan opsi pengguna.

---

## 5. Desain Basis Data

### 5.1 DBMS dan Pendekatan

DBMS yang digunakan adalah **PostgreSQL**. PostgreSQL dipilih karena mendukung relasi, foreign key, constraint, transaksi ACID, indeks, view, dan tipe data numerik yang sesuai untuk penjualan, persediaan, piutang, dan kas.

Supabase digunakan sebagai layanan PostgreSQL terkelola. Supabase bukan DBMS yang berbeda dan bukan pengganti ORM. Aplikasi Java berkomunikasi ke PostgreSQL melalui driver JDBC dan lapisan akses data Hibernate/JPA.

### 5.2 Konvensi Skema

| Aspek             | Konvensi                                                          |
| ----------------- | ----------------------------------------------------------------- |
| Nama tabel/kolom  | `snake_case`                                                      |
| Primary key       | Identity integer/bigint sesuai kebutuhan                          |
| Uang              | `BIGINT` dalam Rupiah tanpa pecahan                               |
| Kuantitas         | `NUMERIC(14,3)` untuk mendukung kuantitas pecahan                 |
| Modal per satuan  | `NUMERIC(14,4)` untuk mengurangi kesalahan pembulatan             |
| Waktu             | `TIMESTAMPTZ`; simpan waktu absolut dan tampilkan dalam WIB       |
| Status            | Kolom status dengan `CHECK` constraint                            |
| Relasi unit usaha | `business_unit_id` pada data yang terikat unit                    |
| Penghapusan       | Data transaksi tidak dihapus permanen; gunakan pembatalan/koreksi |
| Migrasi           | Skrip SQL berversi melalui Flyway                                 |

**Cakupan data unit dan data bersama:** kategori, produk, pembelian, batch/pergerakan stok, penjualan, piutang/pembayaran, akun kas, dan operasional harian yang dimiliki unit membawa `business_unit_id`. `users`, direktori `customers`, dan `app_settings` merupakan data bersama/global tanpa `business_unit_id`; setiap piutang, pembayaran, transaksi kas, dan transaksi lain yang timbul tetap terikat ke unit asalnya.

### 5.3 Kelompok Tabel

#### A. Master Data

| Tabel                   | Fungsi                                                |
| ----------------------- | ----------------------------------------------------- |
| `business_units`        | Data unit usaha                                       |
| `users`                 | Akun pengguna global, peran, hash PIN, dan status penguncian |
| `categories`            | Kategori produk per unit usaha                        |
| `products`              | Data produk, satuan dasar, harga, dan batas stok      |
| `product_units`         | Satuan pembelian alternatif dan faktor konversi       |
| `product_price_history` | Riwayat perubahan harga modal dan harga jual          |
| `customers`             | Direktori pelanggan bersama lintas unit usaha         |

#### B. Pembelian (PUR) dan Persediaan (INV)

| Tabel                  | Fungsi                                   |
| ---------------------- | ---------------------------------------- |
| `stock_purchases`      | Header pembelian/kulakan                 |
| `stock_purchase_items` | Rincian barang yang dibeli               |
| `inventory_batches`    | Batch persediaan untuk FIFO dan HPP      |
| `stock_movements`      | Riwayat pergerakan stok                  |
| `stock_adjustments`    | Penyesuaian, barang rusak, atau hilang   |
| `shopping_list_items`  | Daftar kulakan manual                    |
| `stock_review_flags`   | Penanda kondisi stok yang perlu ditinjau |

#### C. Penjualan

| Tabel                         | Fungsi                                                      |
| ----------------------------- | ----------------------------------------------------------- |
| `sales`                       | Header transaksi penjualan                                  |
| `sale_items`                  | Rincian produk dalam transaksi                              |
| `sale_payments`               | Bagian pembayaran tunai dan/atau bon                        |
| `sale_item_batch_allocations` | Alokasi item penjualan ke batch FIFO dan snapshot HPP/harga |
| `sale_cancellations`          | Catatan pembatalan transaksi                                |

#### D. Piutang

| Tabel                            | Fungsi                                           |
| -------------------------------- | ------------------------------------------------ |
| `receivables`                    | Piutang yang berasal dari transaksi bon          |
| `receivable_payments`            | Penerimaan pembayaran piutang                    |
| `receivable_payment_allocations` | Alokasi pembayaran ke satu atau beberapa piutang |

#### E. Kas dan Operasional

| Tabel               | Fungsi                                         |
| ------------------- | ---------------------------------------------- |
| `cash_accounts`     | Akun kas per unit usaha                        |
| `cash_transactions` | Buku pergerakan kas                            |
| `expenses`          | Pengeluaran operasional                        |
| `owner_withdrawals` | Penarikan pemilik untuk kebutuhan rumah tangga |
| `cash_transfers`    | Transfer dana antarunit usaha                  |
| `daily_operations`  | Pembukaan, penutupan, dan rekonsiliasi harian  |

#### F. Keamanan, Sinkronisasi, dan Pengaturan

| Tabel                | Fungsi                              |
| -------------------- | ----------------------------------- |
| `user_sessions`      | Sesi autentikasi pengguna           |
| `audit_logs`         | Jejak audit perubahan               |
| `sync_records`       | Status pemrosesan sinkronisasi      |
| `notifications`      | Data notifikasi                     |
| `notification_reads` | Status baca notifikasi per pengguna |
| `app_settings`       | Pengaturan aplikasi global          |
| `backup_logs`        | Riwayat proses backup               |

### 5.4 Relasi dan Aturan Integritas

Relasi inti:

- Satu `business_unit` memiliki banyak kategori, produk, pembelian, transaksi, akun kas, dan operasional harian.
- Satu produk dapat memiliki banyak satuan pembelian dan banyak batch persediaan.
- Satu pembelian memiliki banyak item pembelian; setiap item dapat membentuk batch persediaan.
- Satu penjualan memiliki banyak item dan pembayaran.
- Satu item penjualan dapat mengambil kuantitas dari beberapa batch FIFO.
- Satu transaksi bon menghasilkan satu piutang.
- Satu pelanggan dapat memiliki banyak piutang.
- Satu pembayaran piutang dapat dialokasikan ke beberapa piutang pelanggan yang sama.
- Pergerakan kas dihubungkan ke sumber transaksi terkait untuk mencegah pencatatan ganda.

Aturan integritas penting:

1. Foreign key memastikan referensi data valid.
2. Composite foreign key menjaga agar produk, batch, dan transaksi berada dalam unit usaha yang sama.
3. Unique constraint pada `client_uuid` menjaga idempotensi.
4. Constraint dan trigger memeriksa kesesuaian total item, pembayaran, alokasi batch, dan piutang.
5. Sisa kuantitas batch tidak boleh negatif pada batch normal.
6. Pembayaran piutang tidak boleh melebihi saldo piutang.
7. Jumlah alokasi pembayaran harus sama dengan nilai pembayaran.
8. Transaksi historis tidak dihapus permanen.

### 5.5 FIFO dan Perhitungan HPP

Setiap penerimaan barang membentuk batch yang menyimpan kuantitas awal, kuantitas tersisa, modal per satuan, harga jual, dan waktu penerimaan.

Ketika penjualan terjadi, sistem memilih batch dengan waktu penerimaan paling lama yang masih memiliki kuantitas. Jika satu item penjualan membutuhkan kuantitas lebih besar daripada sisa batch tertua, kebutuhan dilanjutkan ke batch berikutnya.

Contoh konseptual:

| Batch | Waktu masuk | Stok awal | Sisa stok | Modal/kg |
| ----- | ----------: | --------: | --------: | -------: |
| B-001 |  1 Desember |     50 kg |     10 kg | Rp12.000 |
| B-002 |  5 Desember |     50 kg |     50 kg | Rp12.500 |

Penjualan 15 kg mengambil 10 kg dari B-001 dan 5 kg dari B-002. Alokasi batch menyimpan snapshot modal dan harga jual agar HPP dan pendapatan historis tidak berubah ketika harga produk diperbarui.

#### Aturan pembulatan

Kuantitas bertipe `NUMERIC(14,3)`, modal per satuan `NUMERIC(14,4)`, dan uang `BIGINT` Rupiah tanpa pecahan. Karena itu hasil perkalian harus dibulatkan ke Rupiah utuh pada titik yang tetap, sebagai berikut (usulan desain):

1. Mode pembulatan adalah `HALF_UP` dan dihitung di backend dengan `BigDecimal`; klien hanya menampilkan.
2. Subtotal item = kuantitas × harga jual, dibulatkan ke Rupiah. Total transaksi = jumlah subtotal item yang sudah dibulatkan, bukan pembulatan dari hasil kali total.
3. HPP dihitung per alokasi batch = kuantitas alokasi × modal per satuan, dibulatkan ke Rupiah, lalu disimpan sebagai snapshot `BIGINT` pada alokasi. HPP item dan HPP transaksi adalah jumlah nilai tersimpan itu.
4. Laporan menjumlahkan nilai tersimpan dan tidak menghitung ulang dari kuantitas × modal, sehingga angka laporan tidak bergeser.
5. Alokasi yang menghabiskan sisa kuantitas sebuah batch memakai sisa nilai batch (total biaya batch dikurangi HPP yang sudah dialokasikan). Dengan begitu total HPP sebuah batch yang habis sama persis dengan biaya perolehannya, dan selisih pembulatan tidak menumpuk.
6. Pembatalan mengembalikan HPP dan stok sesuai nilai alokasi yang tersimpan, bukan hasil hitung ulang.
7. Modal per satuan hasil konversi satuan (misalnya harga per karung ÷ 50) dibulatkan `HALF_UP` ke 4 desimal dan disimpan pada batch.

### 5.6 Transaksi Database

Operasi penjualan diproses dalam satu transaksi database yang mencakup header penjualan, item, pembayaran, alokasi batch, perubahan stok, piutang (jika ada), dan catatan kas terkait. Jika salah satu langkah gagal, seluruh transaksi dibatalkan (_rollback_).

Pembayaran piutang diproses sebagai transaksi tersendiri dan bukan penjualan baru. Proses ini membuat catatan pembayaran, alokasi ke piutang, pembaruan saldo piutang, dan penerimaan kas dalam satu unit kerja yang konsisten.

### 5.7 View Laporan

Skema menyediakan view untuk kebutuhan pembacaan/rekap, antara lain:

- `v_product_stock`: ringkasan stok dan status stok.
- `v_sale_profit`: pendapatan, HPP, dan laba kotor per transaksi.
- `v_customer_receivables`: ringkasan saldo piutang per pelanggan dan unit.
- `v_daily_cash_expected`: saldo kas yang diharapkan berdasarkan pergerakan kas.

View merupakan data turunan yang dapat dibangun ulang dari data transaksi utama.

---

## 6. Desain API

### 6.1 Konvensi API

| Aspek               | Konvensi                                         |
| ------------------- | ------------------------------------------------ |
| Standar dokumentasi | OpenAPI 3.1                                      |
| Base path           | `/api/v1`                                        |
| Protokol            | HTTPS                                            |
| Autentikasi         | Bearer token                                     |
| Format data         | JSON                                             |
| Uang                | Integer Rupiah                                   |
| Kuantitas           | Angka desimal hingga 3 digit                     |
| Waktu               | ISO-8601                                         |
| Pagination          | Parameter `page` dan `per_page`                  |
| Respons daftar      | `{ "data": [...], "meta": {...} }`               |
| Idempotensi         | `client_uuid` pada operasi tulis offline-capable |
| Penghapusan         | Tidak menyediakan DELETE untuk data transaksi    |

### 6.2 Kelompok Endpoint

Daftar berikut merangkum endpoint yang direncanakan dalam `openapi_toko_Rumahan.yaml`. Berkas ini belum ada di repositori, sehingga daftar belum diverifikasi terhadap kontrak API yang sebenarnya.

| Kelompok     | Endpoint                                 | Metode     | Fungsi                                  |
| ------------ | ---------------------------------------- | ---------- | --------------------------------------- |
| Auth         | `/auth/login`                            | POST       | Login username dan PIN                  |
| Auth         | `/auth/unlock`                           | POST       | Autentikasi ulang setelah sesi terkunci |
| Auth         | `/auth/logout`                           | POST       | Mengakhiri sesi                         |
| Auth         | `/auth/me`                               | GET        | Profil dan hak akses pengguna           |
| Pengguna     | `/users`                                 | GET, POST  | Daftar dan membuat pengguna             |
| Pengguna     | `/users/{id}`                            | GET, PATCH | Detail dan perubahan pengguna           |
| Pengguna     | `/users/{id}/pin`                        | PUT        | Mengatur ulang PIN                      |
| Master       | `/business-units`                        | GET        | Daftar unit usaha                       |
| Master       | `/business-units/{id}`                   | PATCH      | Mengubah unit usaha                     |
| Produk       | `/categories`                            | GET, POST  | Daftar dan membuat kategori             |
| Produk       | `/categories/{id}`                       | PATCH      | Mengubah/nonaktifkan kategori           |
| Produk       | `/products`                              | GET, POST  | Pencarian dan penambahan produk         |
| Produk       | `/products/{id}`                         | GET, PATCH | Detail dan perubahan produk             |
| Produk       | `/products/{id}/units`                   | GET, POST  | Satuan alternatif produk                |
| Produk       | `/products/{id}/price-history`           | GET        | Riwayat harga                           |
| Produk       | `/products/{id}/batches`                 | GET        | Batch produk                            |
| Produk       | `/products/{id}/purchase-history`        | GET        | Riwayat pembelian produk                |
| Pelanggan    | `/customers`                             | GET, POST  | Daftar dan membuat pelanggan            |
| Pelanggan    | `/customers/{id}`                        | GET, PATCH | Detail dan perubahan pelanggan          |
| Penjualan    | `/sales`                                 | GET, POST  | Daftar dan membuat penjualan            |
| Penjualan    | `/sales/{id}`                            | GET        | Detail penjualan                        |
| Penjualan    | `/sales/{id}/cancel`                     | POST       | Membatalkan penjualan                   |
| Penjualan    | `/sales/{id}/corrections`                | POST       | Mencatat koreksi penjualan              |
| Piutang      | `/receivables`                           | GET        | Daftar piutang                          |
| Piutang      | `/receivables/summary`                   | GET        | Ringkasan piutang                       |
| Piutang      | `/receivables/{id}`                      | GET        | Detail piutang                          |
| Piutang      | `/receivable-payments`                   | GET, POST  | Daftar dan mencatat pembayaran piutang  |
| Inventaris   | `/inventory/stock`                       | GET        | Ringkasan stok                          |
| Inventaris   | `/inventory/low-stock`                   | GET        | Stok rendah/habis                       |
| Inventaris   | `/inventory/movements`                   | GET        | Riwayat pergerakan stok                 |
| Pembelian    | `/stock-purchases`                       | GET, POST  | Daftar dan mencatat kulakan             |
| Pembelian    | `/stock-purchases/{id}`                  | GET        | Detail pembelian                        |
| Inventaris   | `/stock-adjustments`                     | GET, POST  | Daftar dan penyesuaian stok             |
| Kulakan      | `/shopping-list`                         | GET, POST  | Daftar dan membuat daftar belanja       |
| Kulakan      | `/shopping-list/{id}`                    | PATCH      | Mengubah status/item daftar belanja     |
| Inventaris   | `/stock-review-flags`                    | GET        | Daftar penanda stok untuk ditinjau      |
| Inventaris   | `/stock-review-flags/{id}/resolve`       | POST       | Menyelesaikan peninjauan                |
| Kas          | `/cash/balances`                         | GET        | Saldo kas                               |
| Kas          | `/cash/transactions`                     | GET        | Riwayat kas                             |
| Keuangan     | `/expenses`                              | GET, POST  | Pengeluaran                             |
| Keuangan     | `/owner-withdrawals`                     | GET, POST  | Penarikan pemilik                       |
| Keuangan     | `/cash-transfers`                        | GET, POST  | Transfer antarunit                      |
| Operasional  | `/daily-operations`                      | GET        | Daftar operasional harian               |
| Operasional  | `/daily-operations/open`                 | POST       | Membuka operasional                     |
| Operasional  | `/daily-operations/non-operational`      | POST       | Menandai hari non-operasional           |
| Operasional  | `/daily-operations/{id}/closing-summary` | GET        | Ringkasan penutupan                     |
| Operasional  | `/daily-operations/{id}/close`           | POST       | Menutup operasional                     |
| Operasional  | `/daily-operations/{id}/corrections`     | POST       | Koreksi setelah penutupan               |
| Dashboard    | `/dashboard`                             | GET        | Dashboard                               |
| Laporan      | `/reports/sales-summary`                 | GET        | Ringkasan penjualan                     |
| Laporan      | `/reports/sales-by-product`              | GET        | Penjualan per produk                    |
| Laporan      | `/reports/profit`                        | GET        | Laporan laba                            |
| Laporan      | `/reports/receivables`                   | GET        | Laporan piutang                         |
| Laporan      | `/reports/cash`                          | GET        | Laporan kas                             |
| Laporan      | `/reports/stock`                         | GET        | Laporan stok                            |
| Laporan      | `/reports/cashier-activity`              | GET        | Aktivitas kasir                         |
| Laporan      | `/reports/{report}/pdf`                  | GET        | Ekspor PDF                              |
| Sinkronisasi | `/sync/bootstrap`                        | GET        | Data awal untuk perangkat               |
| Sinkronisasi | `/sync/batch`                            | POST       | Mengirim batch transaksi offline        |
| Sinkronisasi | `/sync/records`                          | GET        | Status catatan sinkronisasi             |
| Audit        | `/audit-logs`                            | GET        | Riwayat audit                           |
| Notifikasi   | `/notifications`                         | GET        | Daftar notifikasi                       |
| Notifikasi   | `/notifications/{id}/read`               | POST       | Menandai notifikasi dibaca              |
| Pengaturan   | `/settings`                              | GET, PATCH | Membaca/mengubah pengaturan             |
| Backup       | `/backups`                               | GET, POST  | Daftar dan pencatatan backup            |
| Sistem       | `/health`                                | GET        | Pemeriksaan kesehatan layanan           |

> Metode dan skema request/response rinci mengikuti kontrak OpenAPI. Jika terdapat perbedaan antara tabel ringkasan ini dan berkas OpenAPI, berkas OpenAPI menjadi acuan implementasi endpoint.

### 6.3 Autentikasi dan Otorisasi

- Endpoint terlindungi menggunakan Bearer token.
- Login merupakan endpoint publik.
- Endpoint memeriksa peran pengguna sesuai definisi `x-roles` pada OpenAPI.
- Pemilik memiliki akses pengelolaan pengguna dan data keuangan.
- Kasir hanya memperoleh akses operasional yang diizinkan.
- Sesi terkunci hanya mengizinkan proses unlock dan logout sesuai kontrak API. Saat perangkat offline, unlock dilakukan lokal (bagian 4.2.1) dan tidak melalui `/auth/unlock`; backend tetap memeriksa pengguna dan hak akses setiap transaksi saat sinkronisasi.
- Backend tetap memeriksa kepemilikan unit usaha dan hak akses pada setiap permintaan.

### 6.4 Idempotensi dan Penanganan Galat

Operasi tulis yang mendukung offline, seperti penjualan, pembayaran piutang, pengeluaran, dan penarikan pemilik, harus membawa `client_uuid`. Server menyimpan identitas tersebut dengan constraint unik. Jika permintaan yang sama dikirim ulang, server mengembalikan hasil transaksi yang telah tercatat dan tidak membuat transaksi baru.

Respons API menggunakan kode HTTP yang sesuai, antara lain:

| Kode | Makna                                     |
| ---- | ----------------------------------------- |
| 200  | Berhasil                                  |
| 201  | Data berhasil dibuat                      |
| 204  | Berhasil tanpa isi respons                |
| 401  | Belum terautentikasi                      |
| 403  | Tidak memiliki hak akses                  |
| 404  | Data tidak ditemukan                      |
| 409  | Konflik data                              |
| 422  | Validasi gagal                            |
| 423  | Sesi terkunci                             |
| 429  | Terlalu banyak permintaan / percobaan PIN |

---

## 7. Desain Keamanan

### 7.1 Autentikasi dan Otorisasi

1. PIN di-hash sebelum disimpan.
2. Backend memvalidasi token dan status sesi pada endpoint terlindungi.
3. Hak akses diperiksa pada sisi server.
4. Akun nonaktif tidak boleh digunakan untuk login.
5. Percobaan PIN salah dibatasi dan akun dapat dikunci sementara.
6. Sesi otomatis terkunci setelah 5 menit tidak aktif.
7. Unlock offline memakai verifier PIN lokal berbatas percobaan dan masa berlaku (bagian 4.2.1); verifier tidak menggantikan hash PIN di server.

### 7.2 Perlindungan Data

- Seluruh komunikasi client-server menggunakan HTTPS/TLS.
- Kredensial database dan secret aplikasi disimpan sebagai environment variables, bukan di repositori.
- Validasi input dilakukan di frontend untuk pengalaman pengguna dan di backend sebagai kontrol utama.
- Query database menggunakan parameter binding/ORM untuk mengurangi risiko SQL injection.
- Data harga modal dan laporan keuangan tidak dikirim ke peran yang tidak berhak.
- Backup berisi data sensitif dan harus memiliki kontrol akses yang memadai.

### 7.3 Audit dan Integritas

- Perubahan penting dicatat di `audit_logs`.
- Data transaksi tidak dihapus permanen.
- Pembatalan dan koreksi memerlukan alasan dan identitas pengguna.
- Audit log hanya dapat diakses oleh peran yang berwenang.
- Perubahan harga, stok, transaksi, kas, dan pengaturan penting harus memiliki jejak perubahan.

### 7.4 Risiko Keamanan dan Mitigasi

| Risiko                                                | Mitigasi                                                                                                                                                                                                                                                                                                                                                                                                        |
| ----------------------------------------------------- | --------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| PIN ditebak berulang kali                             | Rate limiting, penghitung gagal, dan penguncian sementara                                                                                                                                                                                                                                                                                                                                                       |
| Token dicuri                                          | HTTPS, masa berlaku sesi, logout, dan penyimpanan token yang aman                                                                                                                                                                                                                                                                                                                                               |
| Kasir mengakses laporan pemilik                       | RBAC backend dan penyaringan data respons                                                                                                                                                                                                                                                                                                                                                                       |
| SQL injection                                         | Parameterized query dan validasi input                                                                                                                                                                                                                                                                                                                                                                          |
| Transaksi offline terkirim berulang                   | `client_uuid` dan unique constraint                                                                                                                                                                                                                                                                                                                                                                             |
| Verifier PIN lokal disalin dan ditebak secara offline | Turunan kunci lambat berasam acak, PIN tidak disimpan, batas percobaan, masa berlaku, penghapusan saat logout/akun nonaktif, dan transaksi dari unlock offline ditinjau bila akun sudah tidak sah. Batas percobaan lokal dapat dilewati oleh pihak yang menguasai penyimpanan perangkat, sehingga PIN pendek tetap berisiko; risiko ini diterima untuk skala usaha Rumahan dan bergantung pada keputusan no. 11 |
| Perubahan transaksi tanpa jejak                       | Audit log dan mekanisme koreksi                                                                                                                                                                                                                                                                                                                                                                                 |
| Kebocoran kredensial                                  | Secret management melalui environment variables                                                                                                                                                                                                                                                                                                                                                                 |

---

## 8. Deployment dan Infrastruktur

### 8.1 Diagram Deployment

```mermaid
flowchart TB
    B[Browser / PWA pada HP atau Laptop]
    V[Vercel: Frontend React]
    C[Caddy / Reverse Proxy]
    R[Railway: Backend Java Spring Boot]
    S[Supabase: PostgreSQL]
    G[GitHub: Source Repository]
    A[GitHub Actions: CI/CD dan Backup Job]
    O[Object Storage: Backup terpisah]

    B -->|HTTPS| V
    B -->|HTTPS API| C
    C --> R
    R --> S
    G --> A
    A -->|Build & Deploy| V
    A -->|Build & Deploy| R
    A -->|Backup harian| S
    A --> O
```

### 8.2 Lingkungan

| Lingkungan  | Tujuan              | Konfigurasi                                                         |
| ----------- | ------------------- | ------------------------------------------------------------------- |
| Development | Pengembangan lokal  | Frontend dan backend lokal, database development                    |
| Testing     | Pengujian integrasi | Konfigurasi terpisah dari data usaha                                |
| Production  | Operasional toko    | Frontend, backend, dan database dengan secret serta backup terpisah |

Konfigurasi sensitif disimpan di environment variables, antara lain:

```env
SPRING_PROFILES_ACTIVE=prod
SPRING_DATASOURCE_URL=
SPRING_DATASOURCE_USERNAME=
SPRING_DATASOURCE_PASSWORD=
JWT_SECRET=
CORS_ALLOWED_ORIGINS=
```

Nilai rahasia tidak boleh ditulis langsung ke file konfigurasi yang masuk repositori.

### 8.3 Strategi Deployment

1. Kode disimpan pada GitHub.
2. Pull request menjalankan pemeriksaan build dan pengujian.
3. Pipeline membangun frontend dan backend.
4. Flyway menjalankan migrasi database yang belum diterapkan.
5. Backend dideploy ke Railway.
6. Frontend dideploy ke Vercel.
7. Health check dilakukan setelah deployment.
8. Jika migrasi atau health check gagal, deployment dihentikan dan dilakukan pemeriksaan sebelum melanjutkan.

Migrasi database harus diuji terlebih dahulu pada lingkungan non-produksi. Skrip migrasi yang telah diterapkan tidak diedit; perubahan berikutnya dibuat melalui versi migrasi baru.

### 8.4 Ketersediaan dan Skalabilitas

Arsitektur satu backend dan satu database dipertahankan selama beban operasional masih sesuai kebutuhan. Optimasi awal dilakukan melalui indeks, pagination, query yang efisien, dan pemisahan proses laporan dari jalur transaksi bila diperlukan.

Microservices, read replica, atau pemisahan database tidak menjadi kebutuhan awal. Evaluasi ulang dilakukan jika volume transaksi, jumlah perangkat, atau waktu respons tidak lagi memenuhi target.

### 8.5 Biaya Infrastruktur

Biaya harus dihitung berdasarkan pemakaian aktual, bukan hanya label paket gratis. Komponen yang perlu diperiksa:

- Hosting frontend.
- Hosting backend Java dan alokasi RAM/CPU.
- Database PostgreSQL dan penyimpanan.
- Transfer data/egress.
- Penyimpanan backup eksternal.
- Domain dan sertifikat bila diperlukan.
- Monitoring dan logging.

Paket gratis dapat memiliki batas penggunaan, jeda layanan, batas penyimpanan, atau larangan penggunaan komersial. Sebelum sistem dipakai sebagai sistem operasional toko, pastikan ketentuan penyedia sesuai dan anggaran bulanan telah disetujui.

---

## 9. Desain Offline dan Sinkronisasi

### 9.1 Penyimpanan Lokal

IndexedDB digunakan untuk menyimpan:

- App state dan metadata perangkat.
- Cache produk dan kategori.
- Cache harga jual yang diperlukan untuk transaksi.
- Snapshot stok terakhir yang diketahui.
- Antrean transaksi yang belum tersinkron.
- Status sinkronisasi dan pesan konflik.
- Verifier PIN lokal untuk membuka sesi terkunci saat offline, beserta penghitung percobaan gagal (bagian 4.2.1).

Data lokal bukan sumber kebenaran global. Stok lokal merupakan informasi terakhir yang diketahui perangkat dan dapat berubah setelah transaksi perangkat lain disinkronkan.

### 9.2 Alur Sinkronisasi

```mermaid
sequenceDiagram
    participant K as Kasir PWA
    participant I as IndexedDB
    participant API as Spring Boot API
    participant DB as PostgreSQL

    K->>I: Simpan transaksi + client_uuid
    I-->>K: Penyimpanan lokal berhasil
    alt Koneksi tersedia
        K->>API: Kirim transaksi
        API->>DB: Cek client_uuid
        alt UUID belum pernah diproses
            API->>DB: Validasi dan simpan atomik
            DB-->>API: Commit
            API-->>K: ACK transaksi
            K->>I: Tandai tersinkron
        else UUID sudah diproses
            API-->>K: Kembalikan hasil sebelumnya
            K->>I: Tandai tersinkron
        end
    else Koneksi terputus
        K-->>K: Tampilkan status menunggu sinkronisasi
    end
```

### 9.3 Konflik dan Kegagalan

- Kegagalan jaringan tidak menghapus transaksi lokal.
- Pengiriman ulang menggunakan UUID yang sama.
- Server membedakan transaksi baru, transaksi yang telah diproses, dan transaksi yang perlu ditinjau.
- Konflik stok tidak boleh diselesaikan dengan menampilkan status sukses palsu.
- Transaksi yang gagal validasi tetap terlihat pada daftar sinkronisasi agar dapat ditangani pengguna berwenang.
- Transaksi yang dibuat setelah unlock offline oleh pengguna yang kemudian diketahui nonaktif atau PIN-nya direset ditandai untuk ditinjau Pemilik.
- Penghapusan antrean lokal hanya dilakukan setelah status server telah diketahui dan hasil telah disimpan secara aman di perangkat.

---

## 10. Pengujian dan Kualitas

### 10.1 Strategi Pengujian

| Jenis pengujian          | Fokus                                                      |
| ------------------------ | ---------------------------------------------------------- |
| Unit test                | Perhitungan total, konversi satuan, FIFO, piutang, dan kas |
| Repository/database test | Constraint, foreign key, trigger, dan transaksi            |
| API integration test     | Autentikasi, role, request/response, dan status HTTP       |
| Idempotency test         | Pengiriman ulang UUID tidak membuat duplikasi              |
| Offline test             | Transaksi lokal tetap tersimpan saat koneksi terputus      |
| Sync test                | Urutan sinkronisasi, retry, dan konflik                    |
| Security test            | RBAC, validasi input, rate limiting, dan akses data        |
| UI test                  | Alur kasir pada HP dan laptop                              |
| Backup/restore test      | Database dapat dipulihkan dari backup                      |
| Regression test          | Fitur lama tetap berjalan setelah perubahan                |

### 10.2 Skenario Uji Bisnis Kritis

1. Penjualan tunai mengurangi stok dan menambah kas sesuai total.
2. Penjualan bon membuat piutang dan tidak menambah kas tunai.
3. Penjualan campuran membagi nilai tunai dan bon secara tepat.
4. Pembayaran bon mengurangi piutang dan menambah kas, tanpa membuat penjualan baru.
5. Penjualan produk yang stoknya berasal dari beberapa batch menerapkan FIFO.
6. Perubahan harga produk tidak mengubah snapshot transaksi terdahulu.
7. Pembelian beras satu karung dikonversi ke kuantitas kilogram yang benar.
8. Pengeluaran, penarikan pemilik, dan transfer antarunit memiliki klasifikasi berbeda.
9. Kasir tidak dapat membaca harga modal atau laporan yang dibatasi.
10. Transaksi offline yang dikirim ulang tidak menghasilkan duplikasi.
11. Pembatalan transaksi mengembalikan dampak stok/kas sesuai aturan dan mempertahankan riwayat.
12. Penutupan operasional menghasilkan rekonsiliasi kas yang dapat ditelusuri.
13. Pembulatan: total HPP semua alokasi sebuah batch yang habis sama dengan biaya perolehan batch, dan total transaksi sama dengan jumlah subtotal item untuk kuantitas pecahan (contoh kuantitas 0,333 kg).
14. Dependensi antarmodul tidak membentuk siklus (`ApplicationModules.verify()` lulus).
15. Sesi terkunci saat offline dapat dibuka dengan PIN benar tanpa koneksi, dan ditolak setelah batas percobaan atau masa berlaku verifier terlampaui.
16. Verifier lokal dihapus saat logout, dan transaksi dari unlock offline oleh akun yang sudah nonaktif ditandai untuk ditinjau saat sinkronisasi.

### 10.3 Kriteria Penerimaan Teknis

- Seluruh operasi penjualan dan pembayaran terkait konsisten secara atomik.
- UUID yang sama tidak membuat transaksi kedua.
- Stok normal tidak menjadi negatif tanpa penanganan konflik yang eksplisit.
- Hak akses diverifikasi oleh backend.
- Data historis tetap dapat ditelusuri setelah koreksi/pembatalan.
- Aplikasi dapat membuka app shell dan menyimpan transaksi offline yang didukung.
- Backup dapat dipulihkan dalam pengujian.

---

## 11. Backup dan Pemulihan

### 11.1 Strategi Backup

- Database utama menjadi sumber data transaksi.
- Backup dijalankan otomatis **setiap hari** (usulan awal, `REQ-NFR-REL-03`) dan disimpan di object storage pada lokasi terpisah dari database utama (`REQ-NFR-REL-02`). Object storage adalah komponen wajib, bukan opsional.
- Retensi awal adalah **7 hari terakhir** (usulan untuk menekan biaya penyimpanan). Nilai ini dikonfigurasi pada pengaturan aplikasi dan menunggu persetujuan Pemilik (keputusan no. 2).
- Dengan backup harian, kehilangan data maksimum (RPO) sekitar 24 jam. Angka ini usulan dan menunggu keputusan no. 2.
- Jika backup gagal, Pemilik diberi peringatan melalui notifikasi (`REQ-NFR-REL-07`, usulan); penerima peringatan menunggu keputusan no. 2.
- `backup_logs` mencatat hasil eksekusi backup, termasuk yang gagal.
- Kredensial backup dibatasi dan tidak disimpan di repositori.
- Backup harus diuji dengan proses restore; keberhasilan membuat file backup saja tidak cukup.

### 11.2 Pemulihan

Urutan pemulihan:

1. Siapkan PostgreSQL pengganti.
2. Pulihkan backup terakhir yang valid.
3. Jalankan pemeriksaan integritas dan konsistensi.
4. Pastikan jumlah dan relasi transaksi penting dapat dibaca.
5. Arahkan backend ke database hasil pemulihan.
6. Jalankan health check dan uji transaksi.
7. Aktifkan kembali penggunaan operasional setelah diverifikasi.

Target RPO/RTO final harus ditetapkan dalam SRS atau kesepakatan operasional. Jangan mengklaim target pemulihan tercapai sebelum strategi backup, penyedia, dan uji restore mendukungnya.

---

## 12. Risiko Teknis dan Mitigasi

| Risiko                                         | Dampak                                           | Mitigasi                                         |
| ---------------------------------------------- | ------------------------------------------------ | ------------------------------------------------ |
| Internet tidak tersedia                        | Transaksi tidak dapat langsung masuk ke server   | IndexedDB dan antrean offline                    |
| Transaksi offline dikirim berulang             | Data penjualan ganda                             | UUID dan idempotensi server                      |
| Dua perangkat menjual stok terakhir            | Stok menjadi tidak konsisten                     | Validasi stok atomik di server; konflik ditandai |
| Salah alokasi pembayaran bon                   | Saldo piutang pelanggan keliru                   | Tabel alokasi dan validasi total                 |
| FIFO salah urutan                              | HPP dan laba tidak akurat                        | Batch, indeks FIFO, dan pengujian                |
| Harga berubah                                  | Laporan historis berubah bila tidak ada snapshot | Simpan harga dan modal pada alokasi batch        |
| Transfer antarunit dihitung sebagai pendapatan | Laporan usaha gabungan salah                     | Catat transfer sebagai perpindahan internal      |
| Backup gagal                                   | Risiko kehilangan data                           | Monitoring backup, log, dan uji restore          |
| Paket hosting berubah                          | Biaya meningkat atau layanan berhenti            | Evaluasi biaya dan rencana migrasi               |
| Kebocoran PIN/token                            | Akun disalahgunakan                              | Hash PIN, TLS, RBAC, dan penguncian sesi         |

---

## 13. Roadmap Implementasi

| Tahap                      | Fokus                                                                   | Hasil                         |
| -------------------------- | ----------------------------------------------------------------------- | ----------------------------- |
| 1. Finalisasi desain       | Konfirmasi aturan bisnis yang belum diputuskan, ERD, dan kontrak API    | SDD dan rancangan final       |
| 2. Fondasi backend         | Spring Boot, konfigurasi, autentikasi, RBAC, Flyway, koneksi PostgreSQL | Backend dasar                 |
| 3. Master data             | Unit usaha, pengguna, kategori, produk, satuan, harga                   | Modul master                  |
| 4. Persediaan dan kulakan  | Pembelian, batch, FIFO, penyesuaian, stok minimum                       | Modul inventaris              |
| 5. Penjualan               | Penjualan, pembayaran tunai/bon, alokasi batch, pembatalan              | Modul POS                     |
| 6. Piutang dan keuangan    | Pelanggan, pembayaran piutang, kas, pengeluaran, penarikan, transfer    | Modul keuangan                |
| 7. Operasional dan laporan | Buka/tutup harian, dashboard, laporan                                   | Modul operasional dan laporan |
| 8. PWA offline             | Service Worker, IndexedDB, antrean, sinkronisasi                        | Mode offline                  |
| 9. Pengujian               | Uji integrasi, keamanan, offline, backup/restore                        | Hasil pengujian               |
| 10. Deployment             | CI/CD, hosting, monitoring, backup produksi                             | Sistem siap digunakan         |

### 13.1 Keputusan yang Masih Perlu Dikonfirmasi

Daftar ini mengikuti topik pada SRS bagian 9; status keputusan final dicatat di Decision Log. Kebijakan alokasi pembayaran bon pada butir 1 telah disepakati dan dirinci pada modul CRD.

| No. | Keputusan                                                                                                         | Mengapa perlu dipastikan                                              | Status sementara                                                                                     |
| --- | ----------------------------------------------------------------------------------------------------------------- | --------------------------------------------------------------------- | ---------------------------------------------------------------------------------------------------- |
| 1   | Kebijakan alokasi pembayaran ketika pelanggan memiliki beberapa bon                                               | Menentukan perilaku UI dan proses alokasi pembayaran                  | Diputuskan: bon terpilih dahulu, kelebihan ke bon pelanggan tertua yang belum lunas, termasuk lintas unit; dampak kas per unit asal (Decision Log #1) |
| 2   | Pencadangan: frekuensi, retensi, penerima peringatan jika gagal, penyedia object storage, dan target RPO/RTO      | Menentukan biaya, retensi, dan pemulihan                              | Usulan: harian, retensi 7 hari, peringatan ke Pemilik; penyedia dan RPO/RTO final belum ditetapkan   |
| 3   | Batas penggunaan offline: lama operasi, jumlah transaksi, dan perangkat yang boleh bertransaksi offline bersamaan | Menentukan batas konflik stok dan kapasitas IndexedDB                 | Belum diputuskan                                                                                     |
| 4   | Daftar produk selain beras 50 kg yang memerlukan konversi satuan                                                  | Menentukan data awal `product_units`                                  | Belum diputuskan                                                                                     |
| 5   | Apakah harga jual baru selalu hanya berlaku untuk batch baru pada semua jenis produk                              | Menentukan aturan harga pada `inventory_batches`                      | Belum diputuskan                                                                                     |
| 6   | Waktu penutupan harian: jam tertentu atau kapan saja                                                              | Menentukan validasi pada modul OPS                                    | Belum diputuskan                                                                                     |
| 7   | Notifikasi hanya di dalam aplikasi atau juga di luar aplikasi                                                     | Menentukan kebutuhan layanan notifikasi tambahan                      | Notifikasi pengeluaran di dalam aplikasi diwajibkan; kanal luar aplikasi dan notifikasi stok perlu dikonfirmasi                                                                                       |
| 8   | Target kinerja dan kapasitas transaksi final                                                                      | Menentukan target pengujian dan ukuran infrastruktur                  | Belum diputuskan                                                                                     |
| 9   | Apakah pembayaran kulakan selalu langsung mengurangi kas atau dapat dicatat belum dibayar                         | Memastikan hubungan pembelian dan kas                                 | Belum diputuskan                                                                                     |
| 10  | Ketentuan deployment produksi dan anggaran hosting                                                                | Memastikan layanan boleh digunakan secara komersial dan berkelanjutan | Belum diputuskan                                                                                     |
| 11  | Parameter unlock offline: batas percobaan PIN dan masa berlaku verifier lokal                                     | Menentukan keseimbangan keamanan dan kemudahan Kasir saat offline     | Cara unlock: verifier PIN lokal (diputuskan). Usulan parameter: 5 percobaan, 7 hari; belum disetujui |

---

## 14. Lampiran dan Artefak Teknis

| Artefak                                                 | Isi                                                              | Fungsi                                                                                                                              | Status                                      |
| ------------------------------------------------------- | ---------------------------------------------------------------- | ----------------------------------------------------------------------------------------------------------------------------------- | ------------------------------------------- |
| `V1__skema_awal.sql` (semula `schema_toko_Rumahan.sql`) | DDL PostgreSQL, constraint, trigger, indeks, view, dan data awal | Implementasi struktur database; ditempatkan di `src/main/resources/db/migration/` dengan format nama Flyway `V<n>__<deskripsi>.sql` | Belum ada di repositori; belum diverifikasi |
| `openapi_toko_Rumahan.yaml`                             | Kontrak REST API OpenAPI 3.1                                     | Acuan implementasi dan pengujian API                                                                                                | Belum ada di repositori; belum diverifikasi |
| SRS Sistem Manajemen Toko Rumahan                       | Kebutuhan fungsional dan non-fungsional                          | Sumber kebutuhan kanonis; dokumen pecahan hanya turunan                                                                           | v0.1                                        |
| System Design Document ini                              | Arsitektur dan rancangan teknis                                  | Dokumen desain turunan dari SRS                                                                                                     | v0.1                                        |

### 14.1 Catatan Konsistensi Artefak

- Nama tabel dan kolom pada implementasi harus mengikuti skema SQL yang telah disetujui.
- Kecocokan SRS, SQL, dan OpenAPI belum diverifikasi karena kedua artefak belum ada di repositori. Saat tersedia, periksa minimal: kecocokan REQ-ID dengan tabel dan endpoint; `x-roles` setiap endpoint terhadap matriks SRS 2.2; relasi sumber pada catatan kas dan stok yang tidak memaksa modul dasar memanggil modul transaksi (bagian 4.1); tipe data uang, kuantitas, dan modal sesuai aturan pembulatan (bagian 5.5).
- Berkas migrasi Flyway diberi nama `V<n>__<deskripsi>.sql`, sehingga nama `schema_toko_Rumahan.sql` hanya berlaku sebagai nama sumber sebelum dimigrasi.
- Nama endpoint, metode HTTP, role, dan skema request/response harus mengikuti OpenAPI.
- Jika SRS, OpenAPI, dan SQL berbeda, perbedaan harus dicatat sebagai isu desain dan diselesaikan sebelum implementasi fitur terkait.
- Perubahan kebutuhan harus tercermin pada SRS, SDD, OpenAPI, dan migrasi database.
- Jangan mengubah migrasi database yang sudah pernah diterapkan pada lingkungan bersama; buat migrasi baru.
- Tindak lanjut dari SDD v0.1 pada artefak implementasi yang belum dibuat: (a) `x-roles` untuk `/sales/{id}/corrections` di OpenAPI harus mencakup `cashier`; (b) jenis notifikasi pengeluaran baru harus ada di SQL dan OpenAPI; (c) nilai bawaan retensi backup di `app_settings` harus 7 hari; (d) payload sinkronisasi dan `sync_records` perlu penanda transaksi hasil unlock offline serta status 'perlu ditinjau' untuk akun yang sudah nonaktif.

---

**Akhir Dokumen — System Design Document Sistem Manajemen Toko Rumahan v0.1**
