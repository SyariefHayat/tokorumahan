# ADR-0009: Format Respons, Error, dan Pagination API

## Status

Diterima — 2026-12-10

## Konteks

- SDD menetapkan JSON sebagai format data API, pagination menggunakan `page` dan `per_page`, serta respons daftar menggunakan struktur `{ "data": [...], "meta": {...} }`.
- Kontrak OpenAPI yang ditinjau (`openapi_toko_keluarga.yaml`) telah menetapkan bentuk respons sukses, error, dan pagination; kontrak API tetap mengikuti ADR-0008.
- Klien perlu mengenali error secara stabil tanpa bergantung pada teks pesan.
- UI membutuhkan pesan error yang jelas dalam Bahasa Indonesia. Detail error tidak boleh membocorkan informasi internal atau data sensitif.

## Keputusan

- Semua respons menggunakan JSON. Bentuk sukses mengikuti skema endpoint di kontrak; respons daftar menggunakan `{ "data": [...], "meta": {...} }`, dengan metadata `page`, `per_page`, dan `total`.
- Error menggunakan `application/json` dengan objek `{ "error": { "code": string, "message": string, "details"?: object } }`. `code` adalah kode mesin yang stabil; `message` berbahasa Indonesia dan ditujukan kepada pengguna. Klien tidak boleh menggunakan teks `message` untuk logika program.
- `details` bersifat opsional dan hanya boleh memuat rincian yang aman untuk klien; stack trace, query, kredensial, dan detail internal tidak dikirim.
- Status HTTP dicantumkan per operasi di OpenAPI dan digunakan sesuai jenis kegagalan. Kontrak saat ini mendefinisikan 401, 403, 404, 409, 422, 423, serta 429 pada login; implementasi tidak mengganti status dengan kode di body.
- Pagination memakai parameter `page` (minimal 1, default 1) dan `per_page` (minimal 1, default 25, maksimum 100).
- Bentuk respons sukses, error, status, serta parameter pagination dan metadata-nya didokumentasikan dalam kontrak OpenAPI sesuai ADR-0008.

## Konsekuensi

- (+) Klien dapat menangani error melalui status HTTP dan kode mesin yang stabil tanpa mengurai pesan.
- (+) Respons daftar memakai struktur dan metadata pagination yang konsisten.
- (−) Setiap endpoint perlu mendokumentasikan skema respons dan status error yang mungkin terjadi.
- (−) Pagination berbasis halaman dapat menjadi kurang efisien pada daftar sangat besar.
- (−) Error memakai format JSON khusus aplikasi, bukan format standar Problem Details; perubahan format di masa depan harus diperlakukan sebagai perubahan kontrak.
- (−) Kontrak OpenAPI perlu diperbarui dan dijaga konsistensinya dengan implementasi API.
