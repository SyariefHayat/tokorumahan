# ADR-0010: Outbox IndexedDB dan ID Transaksi dari Klien

## Status

Diterima — 2026-12-09

## Konteks

- Keputusan ini dirinci pada SDD AD-03 (outbox IndexedDB) dan AD-06 (UUID klien/idempotensi).
- Koneksi internet dapat terputus saat kasir bertransaksi; transaksi tidak boleh hilang maupun ganda saat dikirim ulang (CON-08, CON-09).
- Server tetap menjadi sumber kebenaran. Sinkronisasi antarperangkat memerlukan backend, tanpa server lokal/LAN.

## Keputusan

- Transaksi offline disimpan di outbox IndexedDB dengan status tertunda, sedang dikirim, berhasil, atau gagal, dan baru dibersihkan setelah server mengakui.
- Klien membuat `client_uuid` saat transaksi dibuat dan memakainya kembali pada setiap retry melalui endpoint batch sync `/api/v1/sync/batch`. Bentuk endpoint dan payload wajib ditetapkan di `contracts/openapi.yaml` sebelum implementasi API sesuai ADR-0008.
- Server menerapkan unique constraint pada `client_uuid`: UUID yang sudah diproses mengembalikan hasil sebelumnya; UUID sama dengan isi berbeda ditolak atau ditangani sebagai konflik sesuai kontrak.

## Konsekuensi

- (+) Retry aman terhadap koneksi putus dan pengiriman ulang tanpa duplikasi.
- (−) Stok lokal hanya snapshot, sehingga konflik (misalnya dua perangkat menjual stok terakhir) dapat muncul dan ditandai untuk ditinjau.
- Format payload dan aturan resolusi konflik belum ditetapkan dan perlu diputuskan sebelum implementasi sinkronisasi.
