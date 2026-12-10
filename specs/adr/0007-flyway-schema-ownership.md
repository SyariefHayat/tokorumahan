# ADR-0007: Flyway sebagai Satu-satunya Pemilik Skema

## Status

Diterima — 2026-12-09

## Konteks

- Keputusan ini dirinci pada SDD AD-09.
- Skema harus berubah secara terkendali dan tersimpan di version control (CON-14).
- Hibernate dan dashboard Supabase sama-sama dapat mengubah skema, sehingga skema bisa menyimpang tanpa jejak.

## Keputusan

- Flyway adalah satu-satunya pemilik skema. Migration berada di `apps/api/src/main/resources/db/migration` dan dijalankan saat deployment backend, sebelum versi backend baru menerima trafik.
- Hibernate hanya memvalidasi skema, tidak mengubahnya. Perubahan skema lewat dashboard Supabase dilarang.
- Migration yang sudah diterapkan di lingkungan bersama atau produksi tidak diedit; koreksi dibuat sebagai migration baru.

## Konsekuensi

- (+) Skema dapat direproduksi di semua lingkungan dan ditinjau lewat pull request; constraint dan trigger integritas hidup di SQL.
- (−) Perubahan skema membutuhkan SQL manual dan pengujian migration (CON-16); kesalahan di produksi diperbaiki dengan migration baru.
