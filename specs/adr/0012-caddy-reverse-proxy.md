# ADR-0012: Caddy sebagai Reverse Proxy

## Status

Diterima — 2026-12-11

## Konteks

- Constitution mewajibkan komunikasi client-server menggunakan HTTPS/TLS (CON-11).
- Bagian Deployment & Infrastructure di `ARCHITECTURE.md` merencanakan Caddy pada jalur API, tetapi belum mencatat keputusan dan cakupannya.
- Stack Docker proyek memerlukan satu pintu masuk untuk meneruskan permintaan API ke backend. Pilihan reverse proxy harus konsisten agar konfigurasi TLS dan routing dapat dikelola bersama.
- Docker Compose lokal saat ini menggunakan target development frontend berbasis Vite; kebutuhan proxy production tidak mengharuskan perubahan alur development lokal.

## Keputusan

- Gunakan Caddy sebagai reverse proxy pada deployment yang menjalankan stack Docker proyek.
- Caddy menjadi pintu masuk HTTP(S) dan meneruskan permintaan `/api/v1/*` ke layanan backend API.
- Untuk domain publik production, Caddy menangani terminasi HTTPS menggunakan sertifikat otomatis. Detail domain dan hosting production ditetapkan saat keputusan deployment dibuat.
- Konfigurasi development lokal tetap dapat mengakses Vite dan API secara langsung; Caddy tidak diwajibkan untuk menjalankan development stack.

## Konsekuensi

- (+) Routing API dan terminasi TLS dikelola dalam konfigurasi Caddy yang dapat disimpan bersama kode.
- (+) Development lokal tidak memerlukan konfigurasi sertifikat atau domain.
- (−) Deployment production perlu mengatur DNS, membuka port yang dibutuhkan Caddy, dan mempertahankan data sertifikat Caddy.
- Konfigurasi Docker production dan dokumentasi deployment perlu diperbarui untuk menerapkan keputusan ini sebelum digunakan secara operasional.
