# Contributing Guide

**English first · Bahasa Indonesia below**

Thank you for helping develop the Home Store Management System. This guide explains how to propose changes that follow the project's requirements, API contract, and architecture.

---

## Table of Contents

- [English](#english)
  - [Before You Start](#before-you-start)
  - [Development Workflow](#development-workflow)
  - [Project Guidelines](#project-guidelines)
  - [Checks Before Opening a Pull Request](#checks-before-opening-a-pull-request)
  - [Commit Messages](#commit-messages)
  - [Pull Requests](#pull-requests)
  - [Security](#security)
- [Bahasa Indonesia](#bahasa-indonesia)
  - [Sebelum Mulai](#sebelum-mulai)
  - [Alur Pengembangan](#alur-pengembangan)
  - [Panduan Proyek](#panduan-proyek)
  - [Pemeriksaan Sebelum Membuat Pull Request](#pemeriksaan-sebelum-membuat-pull-request)
  - [Pesan Commit](#pesan-commit)
  - [Pull Request](#pull-request)
  - [Keamanan](#keamanan)

---

## English

### Before You Start

- Check the prerequisites and local setup in [README.md](README.md).
- Read the [Constitution](specs/00-constitution.md), [ARCHITECTURE.md](ARCHITECTURE.md), and the feature specification related to your change.
- For API changes, read the OpenAPI contract at contracts/openapi.yaml.
- Keep each pull request focused on one specification or one logical change. If requirements are ambiguous or conflict, ask for clarification before choosing behavior.

### Development Workflow

1. Create a branch from main with a short, descriptive name.
2. Update contracts/openapi.yaml first when changing an API endpoint, request, response, or schema.
3. Regenerate code affected by the contract:
   - Backend interfaces: from apps/api, run ./mvnw -B generate-sources.
   - Frontend client and schemas: from the repository root, run pnpm --dir apps/web gen:api.
4. Never edit generated code by hand. Include checked-in frontend generated files when a contract change updates them.
5. Add a new Flyway migration for database schema changes. Do not modify migrations already applied to shared environments.
6. Implement only the behavior in scope and add or update related tests.
7. Run relevant checks and include the actual results in your pull request.

### Project Guidelines

- Backend: Java and Spring Boot modular monolith. Keep dependencies directed inward: infrastructure/adapters → application → domain. Cross-module access goes through public module APIs.
- Frontend: React and TypeScript. Avoid any. Use generated Orval/Zod code for endpoints already defined in OpenAPI; do not add a separate manual fetch or duplicate API type.
- Tests for requirements must identify their REQ-ID. See CON-15 in the Constitution.
- Follow the Constitution for transaction integrity, audit history, idempotency, authorization, time and currency handling, and sensitive data.
- Do not add features, dependencies, or architectural patterns outside the approved specification.

### Checks Before Opening a Pull Request

Run the relevant frontend checks from the repository root:

    pnpm --dir apps/web gen:api
    pnpm --dir apps/web lint
    pnpm --dir apps/web typecheck
    pnpm --dir apps/web test
    pnpm --dir apps/web build

Check that generated frontend output is in sync with the contract:

    git status --porcelain apps/web/src/shared/api/generated

Run backend verification from apps/api. Docker must be running because integration tests use Testcontainers:

    cd apps/api
    ./mvnw -B verify

For contract linting, install root development dependencies and run:

    pnpm install --frozen-lockfile
    pnpm exec spectral lint contracts/openapi.yaml

Do not report a check as passing unless it was actually run.

### Commit Messages

Use Conventional Commits with one logical change per commit and a header no longer than 72 characters. A scope is optional; when present, it must be allowed by commitlint.config.mjs.

Examples:

    feat(sales): add checkout validation
    fix(api): handle duplicate client uuid
    docs(repo): clarify local Docker setup

Local hooks run lint-staged before a commit, Commitlint for commit messages, and frontend/backend checks before a push.

### Pull Requests

Include:

- A concise summary and the reason for the change.
- Related requirements or REQ-IDs, when applicable.
- Checks actually run and their results.
- API contract and migration notes, when applicable.
- Screenshots or a short recording for visible UI changes.

CI checks contract linting, backend verification, frontend lint/typecheck/tests/build, generated client consistency, and commit messages.

### Security

- Never commit .env files, credentials, tokens, PINs, or private keys.
- Keep example environment files free of real secrets.
- Do not log PINs or authentication tokens.
- Do not include real customer or business data in tests, screenshots, or pull request discussions.

---

## Bahasa Indonesia

### Sebelum Mulai

- Periksa prasyarat dan cara menjalankan proyek di [README.md](README.md).
- Baca [Constitution](specs/00-constitution.md), [ARCHITECTURE.md](ARCHITECTURE.md), dan spesifikasi fitur yang terkait dengan perubahan.
- Untuk perubahan API, baca kontrak OpenAPI di contracts/openapi.yaml.
- Fokuskan setiap pull request pada satu spesifikasi atau satu perubahan logis. Jika requirement ambigu atau bertentangan, minta klarifikasi sebelum menentukan perilaku.

### Alur Pengembangan

1. Buat branch dari main dengan nama singkat dan deskriptif.
2. Ubah contracts/openapi.yaml terlebih dahulu jika mengubah endpoint, request, response, atau skema API.
3. Generate ulang kode yang terdampak kontrak:
   - Interface backend: dari apps/api, jalankan ./mvnw -B generate-sources.
   - Client dan skema frontend: dari root repositori, jalankan pnpm --dir apps/web gen:api.
4. Jangan mengedit kode hasil generate secara manual. Sertakan file generated frontend yang dilacak Git jika perubahan kontrak mengubah hasilnya.
5. Tambahkan migration Flyway baru untuk perubahan skema database. Jangan mengubah migration yang sudah diterapkan pada lingkungan bersama.
6. Implementasikan hanya perilaku yang termasuk cakupan dan tambahkan atau perbarui tes terkait.
7. Jalankan pemeriksaan yang relevan dan cantumkan hasil sebenarnya pada pull request.

### Panduan Proyek

- Backend: modular monolith Java dan Spring Boot. Arah dependensi ke dalam: infrastructure/adapters → application → domain. Akses lintas modul melalui API publik modul.
- Frontend: React dan TypeScript. Hindari any. Gunakan kode Orval/Zod hasil generate untuk endpoint yang sudah ada di OpenAPI; jangan menulis fetch manual atau tipe API duplikat.
- Tes yang memeriksa requirement harus mencantumkan REQ-ID. Lihat CON-15 di Constitution.
- Ikuti Constitution untuk integritas transaksi, riwayat audit, idempotensi, otorisasi, pengelolaan waktu dan uang, serta data sensitif.
- Jangan menambahkan fitur, dependensi, atau pola arsitektur di luar spesifikasi yang disetujui.

### Pemeriksaan Sebelum Membuat Pull Request

Jalankan pemeriksaan frontend yang relevan dari root repositori:

    pnpm --dir apps/web gen:api
    pnpm --dir apps/web lint
    pnpm --dir apps/web typecheck
    pnpm --dir apps/web test
    pnpm --dir apps/web build

Periksa apakah hasil generate frontend sudah sesuai dengan kontrak:

    git status --porcelain apps/web/src/shared/api/generated

Jalankan verifikasi backend dari apps/api. Docker harus berjalan karena tes integrasi menggunakan Testcontainers:

    cd apps/api
    ./mvnw -B verify

Untuk lint kontrak, pasang dependency development root lalu jalankan:

    pnpm install --frozen-lockfile
    pnpm exec spectral lint contracts/openapi.yaml

Jangan menyatakan pemeriksaan berhasil jika belum benar-benar dijalankan.

### Pesan Commit

Gunakan Conventional Commits, satu perubahan logis per commit, dan header maksimal 72 karakter. Scope opsional; jika dipakai, scope harus termasuk daftar di commitlint.config.mjs.

Contoh:

    feat(sales): add checkout validation
    fix(api): handle duplicate client uuid
    docs(repo): clarify local Docker setup

Hook lokal menjalankan lint-staged sebelum commit, Commitlint untuk pesan commit, serta pemeriksaan frontend/backend sebelum push.

### Pull Request

Sertakan:

- Ringkasan perubahan dan alasannya.
- Requirement atau REQ-ID yang terkait, jika ada.
- Pemeriksaan yang benar-benar dijalankan beserta hasilnya.
- Catatan kontrak API dan migration, jika berlaku.
- Screenshot atau rekaman singkat untuk perubahan UI yang terlihat.

CI memeriksa lint kontrak, verifikasi backend, lint/typecheck/tes/build frontend, konsistensi hasil generate, dan pesan commit.

### Keamanan

- Jangan commit file .env, kredensial, token, PIN, atau private key.
- Jangan masukkan secret asli ke file contoh environment.
- Jangan menulis PIN atau token autentikasi ke log.
- Jangan memasukkan data pelanggan atau bisnis yang nyata ke tes, screenshot, atau diskusi pull request.
