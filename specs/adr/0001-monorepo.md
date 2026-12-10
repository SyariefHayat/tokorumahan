# ADR-0001: Monorepo

## Status

Diterima — 2026-12-09

## Konteks

- Backend (Java), frontend (React), kontrak API, dan spesifikasi saling bergantung; satu perubahan kontrak memengaruhi kedua sisi.
- Tim kecil dan agen AI membutuhkan konteks lengkap di satu tempat agar spec, kontrak, dan kode tetap konsisten.

## Keputusan

- Satu repositori berisi `apps/api`, `apps/web`, `contracts/`, `specs/`, dan `docs/`.
- Perubahan lintas lapisan (spec, kontrak, backend, frontend) dikerjakan dan ditinjau bersama dalam repositori yang sama.

## Konsekuensi

- (+) Kontrak, kode hasil generate, dan tes mudah dijaga sinkron; riwayat perubahan lintas lapisan terlacak di satu tempat.
- (−) CI harus membangun dan menguji dua stack (Java dan TypeScript); Vercel dan Railway perlu diarahkan ke subfolder masing-masing.
