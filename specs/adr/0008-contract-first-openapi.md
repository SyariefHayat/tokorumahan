# ADR-0008: Contract-First dengan OpenAPI

## Status

Diterima — 2026-12-09

## Konteks

- Keputusan ini mendasari SDD AD-05.
- Frontend dan backend dikembangkan bersamaan; tanpa acuan tunggal, tipe dan perilaku API mudah menyimpang.
- Kontrak API perlu mendokumentasikan operasi, skema request/response, dan peran yang diharapkan pada endpoint.
- Otorisasi wajib diperiksa dan ditegakkan di backend; metadata kontrak tidak menggantikan pemeriksaan tersebut (CON-10).

## Keputusan

- `contracts/openapi.yaml` menggunakan OpenAPI 3.1 dan menjadi sumber kebenaran kontrak API dengan base path `/api/v1` (CON-07). Jika dokumen lain berbeda, kontrak yang berlaku.
- Urutan kerja perubahan API: perbarui spec fitur, ubah kontrak, generate interface Spring dan klien Orval + Zod, implementasikan perilaku, lalu uji.
- Kode hasil generate tidak diedit manual; perubahannya dilakukan melalui kontrak dan konfigurasi generator.
- Ekstensi `x-roles` boleh mendokumentasikan peran yang diharapkan untuk suatu endpoint. Backend tetap wajib menegakkan autentikasi dan otorisasi secara mandiri.
- Perubahan yang memutus kompatibilitas harus dikelola secara eksplisit dan didokumentasikan pada kontrak.

## Konsekuensi

- (+) Frontend dan backend menggunakan kontrak yang sama; perubahan API terlihat pada diff kontrak.
- (+) Skema request/response dapat digunakan untuk menghasilkan interface backend serta klien dan validator frontend.
- (−) Setiap perubahan API membutuhkan langkah generate; CI sebaiknya memastikan artefak hasil generate sinkron dengan kontrak.
- (−) Kontrak dan implementasi perlu diperbarui bersama agar dokumentasi tidak tertinggal dari perilaku API.
