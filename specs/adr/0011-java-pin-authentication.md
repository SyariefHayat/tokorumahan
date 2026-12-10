# ADR-0011: Autentikasi PIN Sendiri di Java

## Status

Diterima — 2026-12-09

## Konteks

- Keputusan ini dirinci pada desain autentikasi dan otorisasi SDD bagian 6.3 dan 7.1.
- Pengguna hanya Pemilik dan Kasir, dengan login identitas dan PIN, kunci sesi otomatis lima menit, dan pembatasan percobaan PIN (CON-11).
- Supabase hanya dipakai sebagai PostgreSQL terkelola (ADR-0006); alur PIN, unlock, dan sesi terkunci ditangani aplikasi.
- Autentikasi dan otorisasi wajib ditegakkan di server (CON-10).

## Keputusan

- Autentikasi dan otorisasi diimplementasikan di backend Java pada modul `identity`: username dan PIN, PIN disimpan sebagai hash, token Bearer, serta operasi login, unlock, logout, dan identitas sesi (`me`).
- Endpoint yang disediakan adalah `/api/v1/auth/login`, `/api/v1/auth/unlock`, `/api/v1/auth/logout`, dan `/api/v1/auth/me`. Request, response, status, dan skema keamanan endpoint tersebut wajib didefinisikan di `contracts/openapi.yaml` sebelum implementasi sesuai ADR-0008.
- Percobaan PIN dibatasi di server. Permintaan yang dibatasi mengembalikan 429.
- Sesi terkunci hanya mengizinkan unlock dan logout; permintaan lain ditolak dengan 423.
- RBAC diperiksa pada setiap endpoint di backend (CON-10).

## Konsekuensi

- (+) Satu mekanisme autentikasi digunakan untuk endpoint aplikasi dan sinkronisasi offline; perilaku kunci sesi dikendalikan aplikasi.
- (−) Tim bertanggung jawab atas keamanan kredensial dan sesi, termasuk pengujian RBAC serta pembatasan percobaan.
- Algoritma hash PIN dan penyimpanan token di klien belum ditetapkan dan harus diputuskan sebelum implementasi autentikasi.
