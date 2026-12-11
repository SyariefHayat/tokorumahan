# Home Store Management System

**English first · Bahasa Indonesia below**

A point-of-sale and store operations management system for family-owned stores. This project is under active development: the repository contains the API contract and development foundations, while most business workflows are still being implemented.

---

## Table of Contents

- [English](#english)
  - [About](#about)
  - [Features](#features)
  - [Tech Stack](#tech-stack)
  - [Architecture](#architecture)
  - [Project Structure](#project-structure)
  - [Getting Started](#getting-started)
  - [Configuration](#configuration)
  - [Security](#security)
  - [How to Contribute](#how-to-contribute)
  - [What's Next](#whats-next)
  - [License](#license)
  - [Acknowledgements](#acknowledgements)
  - [Author](#author)
- [Bahasa Indonesia](#bahasa-indonesia)
  - [Tentang](#tentang)
  - [Fitur](#fitur)
  - [Teknologi](#teknologi)
  - [Arsitektur](#arsitektur)
  - [Struktur Proyek](#struktur-proyek)
  - [Memulai](#memulai)
  - [Konfigurasi](#konfigurasi)
  - [Keamanan](#keamanan)
  - [Cara Berkontribusi](#cara-berkontribusi)
  - [Rencana Berikutnya](#rencana-berikutnya)
  - [Lisensi](#lisensi)
  - [Ucapan Terima Kasih](#ucapan-terima-kasih)
  - [Penulis](#penulis)

---

## English

### About

This project aims to provide a POS and operations system for family-owned stores. It is designed as a modular monolith with an API-first contract and a web frontend intended to support offline workflows. It is not production-ready.

### Features

**Available foundations**

- OpenAPI contract split into an entry point, path files, and schema files.
- Generated Spring interfaces, Orval API clients, and Zod schemas.
- React web application and a Docker Compose stack for local PostgreSQL, API, and web development.
- Flyway-managed database migrations.

**Planned product areas** — these describe the product scope; they do not mean every workflow is implemented:

- User identity, roles, and business units.
- Product catalog, purchasing, batches, and inventory movements.
- Sales, customer receivables, cash and expenses, and daily operations.
- Reporting, audit logs, notifications, settings, and offline synchronization.

### Tech Stack

| Area                             | Technology                                 |
| -------------------------------- | ------------------------------------------ |
| Frontend                         | React, TypeScript, Vite, Oxlint, Vitest    |
| API                              | Java 21, Spring Boot, Spring Modulith      |
| Database and migrations          | PostgreSQL, Spring Data JPA, Flyway        |
| API contract and code generation | OpenAPI 3.1, OpenAPI Generator, Orval, Zod |
| Local development                | Docker Compose, pnpm                       |

### Architecture

The backend is a modular monolith. The OpenAPI contract is the source of truth for API shapes; generated code is consumed by the frontend and backend. Flyway owns database schema changes. The local Docker stack runs PostgreSQL, the API, and Vite on one Compose network.

The offline-first behavior and production hosting are part of the design direction and remain under development. The `development` profile runs the local stack; `production` is a Docker deployment template.

`docker-compose.yml` supports two profiles: `development` runs local PostgreSQL, the API, and Vite; `production` runs the API and Caddy. Caddy serves the built SPA, proxies `/api/v1/*` to the API, and provides HTTPS for a public domain. The project is not production-ready yet; complete application authentication and production security configuration before exposing a deployment.

### Project Structure

    apps/api/             Java + Spring Boot backend
    apps/web/             React + Vite frontend
    contracts/openapi.yaml OpenAPI entry point
    contracts/paths/      Endpoint definitions by area
    contracts/schemas/    Shared and domain schemas
    infra/                Infrastructure configuration, including Caddy
    specs/                Constitution, requirements, traceability, and ADRs
    docker-compose.yml    Development and production Docker profiles

Generated API files live under apps/api/target/generated-sources and apps/web/src/shared/api/generated. Regenerate them from the contract; do not edit them by hand.

### Getting Started

**Prerequisite:** Docker with Docker Compose v2. To run checks directly on the host, use Node.js 22, pnpm 12.29.0, and JDK 21.

From the repository root:

    cp .env.example .env
    docker compose --profile development up --build -d
    docker compose --profile development ps

Local services:

| Service         | Address               |
| --------------- | --------------------- |
| Web application | http://localhost:5174 |
| API             | http://localhost:8080 |
| PostgreSQL      | localhost:5433        |

Ports 5174 and 5433 are the defaults so this stack can run alongside District 13. Change WEB_PORT or POSTGRES_PORT in .env if needed.

Useful commands:

    docker compose --profile development logs -f api
    docker compose --profile development logs -f web
    docker compose --profile development down

The command above stops development containers and keeps database data. To delete the local database volume and its data, run `docker compose --profile development down -v`.

Run frontend checks on the host:

    pnpm --dir apps/web install --frozen-lockfile
    pnpm --dir apps/web gen:api
    pnpm --dir apps/web lint
    pnpm --dir apps/web typecheck
    pnpm --dir apps/web test
    pnpm --dir apps/web build

Run backend verification from the API directory. Docker must be running for Testcontainers tests:

    cd apps/api
    ./mvnw -B verify

### Configuration

.env.example contains local development defaults and placeholders for the production profile. Local development defaults must not be reused in staging or production.

| Variable          | Default        | Purpose                               |
| ----------------- | -------------- | ------------------------------------- |
| POSTGRES_DB       | toko           | Local database name                   |
| POSTGRES_USER     | toko           | Local database user                   |
| POSTGRES_PASSWORD | toko_local_dev | Local database password               |
| POSTGRES_PORT     | 5433           | PostgreSQL port published on the host |
| API_PORT          | 8080           | API port published on the host        |
| WEB_PORT          | 5174           | Vite port published on the host       |

.env.example also lists the production variables DB_URL, DB_USER, DB_PASSWORD, and SITE_ADDRESS. They are placeholders, not deployable credentials.

To start the Docker production profile, copy `.env.example` to `.env.production`, set the database connection and `SITE_ADDRESS`, and point that public domain to the Docker host. Ensure inbound ports 80 and 443 are available, then run:

    docker compose --env-file .env.production --profile production up --build -d

Stop it with:

    docker compose --env-file .env.production --profile production down

### Security

- Compose credentials are for local development only. Do not reuse them in staging or production.
- Do not commit .env files, credentials, PINs, access tokens, or private keys.
- Do not write PINs or authentication tokens to logs.
- Do not expose the development stack or optional Docker deployment template publicly until application authentication and production security configuration are complete. Never commit real secrets.

### How to Contribute

Read [CONTRIBUTING.md](CONTRIBUTING.md) for the branch, code generation, testing, commit, and pull request workflow. Before changing behavior, read the applicable specifications in specs/, the [Constitution](specs/00-constitution.md), and [ARCHITECTURE.md](ARCHITECTURE.md).

### What's Next

Development follows the requirements and architecture roadmap: implement the business modules, complete contract-backed API and frontend workflows, build and verify offline synchronization, expand requirement-linked tests, and finalize production deployment decisions.

### License

No license has been specified in this repository yet. Please contact the project owner before redistributing or reusing the project.

### Acknowledgements

Thanks to the open-source communities behind Spring, React, Vite, PostgreSQL, OpenAPI, Orval, Zod, and the other tools used by this project.

### Author

**Project:** Sistem Manajemen Toko Rumahan
**Author / maintainer:** Not listed publicly yet.

---

## Bahasa Indonesia

### Tentang

Proyek ini bertujuan menyediakan sistem POS dan operasional untuk toko keluarga. Rancangannya menggunakan modular monolith, kontrak API sebagai acuan, dan frontend web yang ditujukan mendukung alur offline. Proyek belum siap digunakan sebagai layanan produksi.

### Fitur

**Fondasi yang tersedia**

- Kontrak OpenAPI yang dipisahkan menjadi entry point, file path, dan file skema.
- Interface Spring, API client Orval, dan skema Zod hasil generate.
- Aplikasi web React dan stack Docker Compose untuk development PostgreSQL, API, dan web secara lokal.
- Migration database yang dikelola Flyway.

**Cakupan produk yang direncanakan** — daftar ini menggambarkan ruang lingkup, bukan berarti semua alur sudah diimplementasikan:

- Identitas pengguna, peran, dan unit usaha.
- Katalog produk, pembelian, batch, dan pergerakan persediaan.
- Penjualan, piutang pelanggan, kas dan pengeluaran, serta operasional harian.
- Laporan, audit log, notifikasi, pengaturan, dan sinkronisasi offline.

### Teknologi

| Area                            | Teknologi                                  |
| ------------------------------- | ------------------------------------------ |
| Frontend                        | React, TypeScript, Vite, Oxlint, Vitest    |
| API                             | Java 21, Spring Boot, Spring Modulith      |
| Database dan migration          | PostgreSQL, Spring Data JPA, Flyway        |
| Kontrak API dan code generation | OpenAPI 3.1, OpenAPI Generator, Orval, Zod |
| Development lokal               | Docker Compose, pnpm                       |

### Arsitektur

Backend menggunakan modular monolith. Kontrak OpenAPI menjadi acuan bentuk API; kode hasil generate digunakan oleh frontend dan backend. Flyway mengelola perubahan skema database. Stack Docker lokal menjalankan PostgreSQL, API, dan Vite dalam satu jaringan Compose.

Perilaku offline-first dan hosting produksi merupakan arah desain yang masih dikembangkan. Profile `development` menjalankan stack lokal; `production` merupakan template deployment Docker.

`docker-compose.yml` menyediakan dua profile: `development` menjalankan PostgreSQL lokal, API, dan Vite; `production` menjalankan API dan Caddy. Caddy menyajikan SPA hasil build, meneruskan `/api/v1/*` ke API, dan menyediakan HTTPS untuk domain publik. Proyek belum siap untuk produksi; selesaikan autentikasi aplikasi dan konfigurasi keamanan produksi sebelum membuka deployment ke publik.

### Struktur Proyek

    apps/api/              Backend Java + Spring Boot
    apps/web/              Frontend React + Vite
    contracts/openapi.yaml Entry point OpenAPI
    contracts/paths/       Definisi endpoint per area
    contracts/schemas/     Skema bersama dan domain
    infra/                 Konfigurasi infrastruktur, termasuk Caddy
    specs/                 Constitution, kebutuhan, traceability, dan ADR
    docker-compose.yml     Profile Docker development dan production

File API hasil generate berada di apps/api/target/generated-sources dan apps/web/src/shared/api/generated. Hasilkan ulang dari kontrak; jangan mengeditnya secara manual.

### Memulai

**Prasyarat:** Docker dengan Docker Compose v2. Untuk menjalankan pemeriksaan langsung di host, gunakan Node.js 22, pnpm 12.29.0, dan JDK 21.

Dari root repositori:

    cp .env.example .env
    docker compose --profile development up --build -d
    docker compose --profile development ps

Layanan lokal:

| Layanan      | Alamat                |
| ------------ | --------------------- |
| Aplikasi web | http://localhost:5174 |
| API          | http://localhost:8080 |
| PostgreSQL   | localhost:5433        |

Port default 5174 dan 5433 dipilih agar stack dapat berjalan bersamaan dengan District 13. Ubah WEB_PORT atau POSTGRES_PORT di .env jika perlu.

Perintah yang berguna:

    docker compose --profile development logs -f api
    docker compose --profile development logs -f web
    docker compose --profile development down

Perintah di atas menghentikan container development dan mempertahankan data database. Untuk menghapus volume database lokal beserta datanya, jalankan `docker compose --profile development down -v`.

Pemeriksaan frontend di host:

    pnpm --dir apps/web install --frozen-lockfile
    pnpm --dir apps/web gen:api
    pnpm --dir apps/web lint
    pnpm --dir apps/web typecheck
    pnpm --dir apps/web test
    pnpm --dir apps/web build

Jalankan verifikasi backend dari direktori API. Docker harus berjalan untuk tes Testcontainers:

    cd apps/api
    ./mvnw -B verify

### Konfigurasi

.env.example berisi nilai default development lokal dan placeholder untuk profile production. Nilai default lokal tidak boleh digunakan ulang di staging atau produksi.

| Variabel          | Default        | Kegunaan                  |
| ----------------- | -------------- | ------------------------- |
| POSTGRES_DB       | toko           | Nama database lokal       |
| POSTGRES_USER     | toko           | Pengguna database lokal   |
| POSTGRES_PASSWORD | toko_local_dev | Password database lokal   |
| POSTGRES_PORT     | 5433           | Port PostgreSQL pada host |
| API_PORT          | 8080           | Port API pada host        |
| WEB_PORT          | 5174           | Port Vite pada host       |

.env.example juga mencantumkan variabel production DB_URL, DB_USER, DB_PASSWORD, dan SITE_ADDRESS. Nilainya berupa placeholder, bukan kredensial siap pakai.

Untuk menjalankan profile Docker production, salin `.env.example` menjadi `.env.production`, isi koneksi database dan `SITE_ADDRESS`, lalu arahkan domain publik tersebut ke host Docker. Pastikan port masuk 80 dan 443 tersedia, kemudian jalankan:

    docker compose --env-file .env.production --profile production up --build -d

Untuk menghentikannya:

    docker compose --env-file .env.production --profile production down

### Keamanan

- Kredensial Compose hanya untuk development lokal. Jangan gunakan ulang di staging atau produksi.
- Jangan commit file .env, kredensial, PIN, access token, atau private key.
- Jangan menulis PIN atau token autentikasi ke log.
- Jangan membuka stack development atau template deployment Docker opsional ke publik sebelum autentikasi aplikasi dan konfigurasi keamanan produksi selesai. Jangan pernah commit secret yang sebenarnya.

### Cara Berkontribusi

Baca [CONTRIBUTING.md](CONTRIBUTING.md) untuk alur branch, code generation, pengujian, commit, dan pull request. Sebelum mengubah perilaku, baca spesifikasi yang berlaku di specs/, [Constitution](specs/00-constitution.md), dan [ARCHITECTURE.md](ARCHITECTURE.md).

### Rencana Berikutnya

Pengembangan mengikuti requirement dan roadmap arsitektur: implementasi modul bisnis, penyelesaian alur API dan frontend berbasis kontrak, pembangunan dan verifikasi sinkronisasi offline, penambahan tes yang tertaut ke requirement, serta finalisasi keputusan deployment produksi.

### Lisensi

Repositori ini belum menetapkan lisensi. Hubungi pemilik proyek sebelum mendistribusikan atau menggunakan ulang proyek ini.

### Ucapan Terima Kasih

Terima kasih kepada komunitas open source di balik Spring, React, Vite, PostgreSQL, OpenAPI, Orval, Zod, dan perangkat lain yang digunakan proyek ini.

### Penulis

**Proyek:** Sistem Manajemen Toko Rumahan
**Penulis / maintainer:** Belum dicantumkan secara publik.
