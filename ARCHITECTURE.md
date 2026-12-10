# Architecture Overview — Sistem Manajemen Toko Rumahan

Dokumen ini merangkum struktur repository, komponen utama, alur data, penyimpanan, dan keputusan arsitektur sistem. Dokumen bersifat _living document_ dan perlu diperbarui ketika implementasi atau keputusan teknis berubah.

## 1. Project Structure

```text
[Project Root]/
├── apps/
│   ├── api/                    # Backend Java + Spring Boot
│   │   └── src/
│   │       ├── main/
│   │       │   ├── java/       # Modul dan layer backend
│   │       │   └── resources/
│   │       │       └── db/migration/  # Flyway migrations
│   │       └── test/           # Backend tests
│   └── web/                    # Frontend React + TypeScript
│       ├── src/
│       │   ├── components/     # Komponen UI bersama
│       │   ├── features/       # Fitur berdasarkan kapabilitas
│       │   ├── hooks/
│       │   ├── lib/
│       │   ├── services/       # API client dan layanan frontend
│       │   └── types/
│       └── public/
├── specs/features/             # Spesifikasi fitur
├── contracts/openapi.yaml      # Kontrak REST API
├── docs/                       # Dokumentasi proyek
├── .github/                    # Konfigurasi GitHub/CI
├── README.md
├── constitution.md
└── ARCHITECTURE.md
```

Backend menerapkan **Modular Monolith**. Modul dipisahkan berdasarkan kapabilitas bisnis, dengan Clean Architecture sebagai pola pemisahan layer: `domain`, `application`, `adapters`, dan `infrastructure`. Detail package dibuat sesuai kebutuhan modul, bukan diwajibkan seragam untuk seluruh modul.

Kapabilitas backend mencakup identitas dan pengguna, master data, produk, pembelian/kulakan, inventaris, penjualan, piutang, keuangan, operasional harian, pelaporan, sinkronisasi, audit, dan notifikasi.

## 2. High-Level System Diagram

```mermaid
flowchart TD
    U["Pemilik / Kasir"] <--> FE["React + TypeScript SPA / PWA"]
    FE <--> IDB[("IndexedDB")]
    FE -->|"HTTPS / REST API"| BE["Java + Spring Boot Modular Monolith"]
    BE <--> DB[("Supabase Managed PostgreSQL")]
```

- Frontend menyediakan antarmuka untuk Pemilik dan Kasir serta menyimpan data lokal yang diperlukan untuk penggunaan offline.
- Frontend berkomunikasi dengan backend melalui REST API; frontend tidak mengakses database secara langsung.
- Supabase digunakan hanya sebagai PostgreSQL terkelola. Frontend tidak memakai klien Supabase atau Data API; Data API dinonaktifkan sesuai ADR-0006.
- Backend menjalankan autentikasi, otorisasi, aturan bisnis, sinkronisasi, dan akses database.
- PostgreSQL menjadi sumber data utama bersama setelah transaksi diterima dan diproses oleh server.

## 3. Core Components

### 3.1. Frontend

**Name:** Web Application (SPA/PWA)

**Description:** Antarmuka responsif untuk mengelola produk, stok, penjualan, bon/piutang, kas, operasional, dan laporan sesuai hak akses pengguna. PWA dirancang agar fungsi yang didukung tetap dapat digunakan saat koneksi terputus.

**Technologies:** React, TypeScript, Vite, Service Worker/PWA, IndexedDB, Orval, dan Zod.

**Deployment:** Vercel merupakan rencana deployment frontend; konfigurasi produksi final perlu dikonfirmasi.

### 3.2. Backend Services

**Name:** Modular Monolith API

**Description:** Satu aplikasi backend yang menyediakan REST API dan menjalankan seluruh kapabilitas bisnis. Modul utama meliputi:

| Modul/kapabilitas      | Tanggung jawab                                               |
| ---------------------- | ------------------------------------------------------------ |
| Identity & Users       | Login PIN, pengguna, sesi, dan hak akses                     |
| Master & Catalog       | Unit usaha, kategori, produk, dan satuan                     |
| Purchasing & Inventory | Kulakan, batch stok, FIFO, penyesuaian, dan pergerakan stok  |
| Sales                  | Penjualan, pembayaran, pembatalan, dan koreksi               |
| Credit                 | Pelanggan, bon/piutang, dan pembayaran piutang               |
| Finance                | Kas, pengeluaran, penarikan pemilik, dan transfer antarunit  |
| Operations             | Pembukaan dan penutupan operasional harian                   |
| Reporting              | Dashboard dan laporan                                        |
| Sync                   | Antrean dan sinkronisasi transaksi offline serta idempotensi |
| Audit & Notifications  | Jejak tindakan penting dan notifikasi                        |

**Technologies:** Java, Spring Boot, Spring Data JPA/Hibernate, JDBC, dan Flyway.

**Deployment:** Railway merupakan rencana hosting backend. Backend direncanakan berjalan sebagai satu aplikasi; bukan kumpulan microservices.

## 4. Data Stores

### 4.1. Primary Database

**Name:** Supabase PostgreSQL  
**Type:** Managed PostgreSQL  
**Purpose:** Menyimpan data utama aplikasi: pengguna, unit usaha, produk, pembelian, batch dan pergerakan stok, penjualan, pembayaran, piutang, kas, operasional, serta audit.

**Key schemas/tables:** Pengguna dan role, unit usaha, produk dan kategori, pembelian dan batch stok, penjualan dan item, pembayaran, piutang dan alokasi pembayaran, transaksi kas, operasional harian, serta audit log. Nama tabel dan kolom final mengikuti skema SQL proyek.

**Schema management:** Flyway adalah satu-satunya pemilik skema. Migration berada di `apps/api/src/main/resources/db/migration` dan dijalankan saat deployment backend sebelum versi baru menerima trafik. Hibernate hanya memvalidasi skema; perubahan skema lewat dashboard Supabase dilarang (ADR-0007, CON-14).

### 4.2. Local Storage

**Name:** Browser IndexedDB  
**Type:** Browser local database  
**Purpose:** Menyimpan cache data yang diperlukan aplikasi, snapshot stok terakhir yang diketahui, serta outbox transaksi offline dengan status tertunda, sedang dikirim, berhasil, atau gagal. Klien mempertahankan `client_uuid` yang sama saat retry dan tidak membersihkan item outbox sebelum server mengakui transaksi (ADR-0010, CON-08, CON-09). Data lokal bukan sumber kebenaran stok global.

### 4.3. Backup Storage

**Type:** Object storage terpisah dari database utama  
**Purpose:** Menyimpan backup database. Penyedia dan kebijakan final belum ditetapkan.

## 5. External Integrations / APIs

| Service / Tool              | Purpose                                     | Integration method              |
| --------------------------- | ------------------------------------------- | ------------------------------- |
| Supabase PostgreSQL         | Database utama terkelola                    | Koneksi PostgreSQL dari backend |
| OpenAPI 3.1                 | Kontrak REST API                            | `contracts/openapi.yaml`        |
| Spring interface generation | Membantu menghasilkan interface API backend | Dari kontrak OpenAPI            |
| Orval                       | Menghasilkan API client frontend            | Dari kontrak OpenAPI            |
| Zod                         | Validasi data frontend                      | Skema validasi pada frontend    |

API menggunakan base path `/api/v1`, HTTPS, Bearer token, dan JSON. `contracts/openapi.yaml` menjadi sumber kebenaran kontrak (ADR-0008, CON-07); metadata `x-roles` mendokumentasikan peran endpoint, sedangkan backend menegakkan otorisasinya (CON-10). Respons daftar memakai `{data, meta}` dengan pagination `page`/`per_page`; error memakai `{error: {code, message, details?}}` sebagaimana ADR-0009. Operasi tulis yang mendukung offline menggunakan `client_uuid` untuk mencegah transaksi ganda ketika permintaan dikirim ulang. Tidak ada penyedia pembayaran pihak ketiga yang ditetapkan.

## 6. Deployment & Infrastructure

- **Frontend:** Vercel (rencana).
- **Backend:** Railway (rencana), satu aplikasi Java + Spring Boot.
- **Database:** Supabase Managed PostgreSQL.
- **Reverse proxy:** Caddy direncanakan pada jalur API.
- **Source control:** GitHub.
- **CI/CD dan backup job:** GitHub Actions direncanakan.
- **Backup:** Object storage terpisah; penyedia belum ditentukan.
- **Monitoring dan logging:** Solusi final belum ditetapkan.

Rencana pipeline meliputi build dan pengujian, penerapan migration Flyway, deployment frontend/backend, lalu health check. Detail hosting, anggaran, monitoring, dan konfigurasi produksi harus dikonfirmasi sebelum operasional.

## 7. Security Considerations

- **Authentication:** Login identitas dan PIN ditangani backend Java pada modul `identity`; PIN disimpan dalam bentuk hash dan API terlindungi menggunakan Bearer token (ADR-0011, CON-11). Algoritma hash PIN dan penyimpanan token klien belum ditetapkan.
- **Authorization:** Role-Based Access Control (RBAC) untuk Pemilik dan Kasir. Pemeriksaan hak akses wajib dilakukan di backend.
- **Database access:** Hanya backend tepercaya yang terhubung langsung ke PostgreSQL Supabase dengan kredensial server. Data API dinonaktifkan; jika tidak dapat dinonaktifkan, akses role Data API dicabut dan RLS digunakan sesuai ADR-0006.
- **Data encryption:** Komunikasi client-server menggunakan HTTPS/TLS. Kredensial dan secret disimpan sebagai environment variables, bukan di frontend atau repositori.
- **Session protection:** Sesi terkunci otomatis setelah lima menit tidak aktif; percobaan PIN dibatasi.
- **Data integrity:** Transaksi penting diproses secara atomik. Transaksi tidak dihapus permanen; pembatalan/koreksi menyimpan alasan dan jejak audit.
- **Sensitive data:** Harga modal dan laporan keuangan hanya diberikan kepada role yang berwenang.

## 8. Development & Testing Environment

**Local setup:** Ikuti README proyek. Jalankan frontend dan backend pada lingkungan development serta gunakan database development terpisah dari data operasional.

**Tooling:** React, TypeScript, Vite, Java, Spring Boot, Flyway, OpenAPI, Orval, dan Zod.

**Testing focus:**

- Unit test untuk perhitungan transaksi, konversi satuan, FIFO, piutang, dan kas.
- Database/API integration test untuk constraint, transaksi atomik, autentikasi, dan role.
- Idempotency dan offline-sync test untuk retry, duplikasi, dan konflik.
- Security, UI, regression, serta backup/restore test.

Framework pengujian spesifik dan tool code quality belum ditetapkan. Alur kontrak API (ADR-0008): spesifikasi fitur → OpenAPI → generate interface/client → implementasi → pengujian.

## 9. Future Considerations / Roadmap

Prioritas pengembangan mengikuti tahapan SDD: finalisasi desain, fondasi backend, master data, persediaan dan kulakan, penjualan, piutang/keuangan, operasional dan laporan, PWA offline, pengujian, lalu deployment.

Keputusan yang masih perlu dikonfirmasi:

- Aturan alokasi pembayaran untuk pelanggan dengan beberapa bon.
- Apakah pembelian stok dapat dicatat belum dibayar.
- Perangkat yang harus mendukung transaksi offline secara bersamaan.
- Penyedia object storage dan kebijakan backup.
- Target RPO/RTO.
- Ketentuan deployment produksi dan anggaran hosting.

Microservices bukan target awal. Evaluasi skalabilitas dilakukan berdasarkan beban penggunaan nyata.

## 10. Project Identification

| Item                 | Value                                                     |
| -------------------- | --------------------------------------------------------- |
| Project Name         | Sistem Manajemen Toko Rumahan                             |
| Repository URL       | Belum ditetapkan                                          |
| Primary Contact/Team | Belum ditetapkan                                          |
| Architecture Style   | Modular Monolith + React/TypeScript SPA/PWA Offline-First |
| Source Design        | System Design Document v0.1                               |
| Date of Last Update  | 2026-12-09                                                |

## 11. Glossary / Acronyms

| Term               | Definition                                                                            |
| ------------------ | ------------------------------------------------------------------------------------- |
| POS                | Point of Sale; sistem pencatatan transaksi penjualan                                  |
| PWA                | Progressive Web App; aplikasi web dengan kemampuan instalasi dan dukungan offline     |
| SPA                | Single Page Application                                                               |
| Modular Monolith   | Satu aplikasi backend yang terdiri dari modul-modul dengan batas tanggung jawab jelas |
| Clean Architecture | Pemisahan aturan bisnis dari detail framework dan infrastruktur                       |
| FIFO               | First In, First Out; stok dari batch yang lebih dahulu masuk digunakan lebih dahulu   |
| HPP                | Harga Pokok Penjualan                                                                 |
| RBAC               | Role-Based Access Control; pembatasan akses berdasarkan peran                         |
| API                | Application Programming Interface                                                     |
| OpenAPI            | Spesifikasi standar untuk mendeskripsikan kontrak API                                 |
| IndexedDB          | Database lokal di browser                                                             |
| Idempotency        | Sifat operasi yang ketika dikirim ulang tidak menghasilkan efek transaksi ganda       |
| RPO                | Recovery Point Objective; batas toleransi kehilangan data berdasarkan waktu           |
| RTO                | Recovery Time Objective; target waktu pemulihan layanan                               |
| Flyway             | Tool versioning dan migration skema database                                          |
