# Feature Spec: USR — Bootstrap Akun Pemilik Pertama

- **Modul**: User (`USR`)
- **Issue**: #2
- **Kebutuhan terkait**: `REQ-F-USR-001`, `REQ-F-USR-003`, `REQ-NFR-SEC-01`, `REQ-NFR-SEC-04`
- **Acceptance Criteria modul**: `AC-USR-001`, `AC-USR-002`
- **Constitution**: `CON-03`, `CON-10`, `CON-11`, `CON-14`, `CON-15`
- **Decision Log**: `#13` (Argon2id & kontrol kredensial), `#15` (kepemilikan operasi bootstrap akun Pemilik pertama)

## 1. Ringkasan

Sebagai Pemilik pertama yang menyiapkan aplikasi, saya ingin membuat akun Pemilik melalui wizard setup satu kali agar sistem dapat digunakan tanpa membuka pendaftaran publik permanen.

Sesuai Decision Log #15, operasi pembuatan akun Pemilik awal dimiliki modul **USR**. Modul **AUTH** tetap bertanggung jawab atas verifikasi kredensial dan pengelolaan sesi setelah akun berhasil dibuat.

## 2. Cakupan

### Termasuk
1. Endpoint publik status setup `GET /api/v1/users/bootstrap/status` yang hanya mengembalikan indikator apakah setup awal masih diperlukan (`bootstrap_required: boolean`), tanpa membuka data akun atau informasi sensitif.
2. Endpoint publik sekali jalan `POST /api/v1/users/bootstrap` untuk membuat akun Pemilik pertama dengan `username`, `full_name`, dan `initial_pin`.
3. Role akun ditetapkan secara otomatis oleh server sebagai `owner`; request dan UI tidak menyediakan pilihan role `cashier`.
4. Penyimpanan atomik dalam satu transaksi database menggunakan tabel `users` dan tabel status singleton `owner_bootstrap_state` (`CHECK (id = 1)`) untuk mencegah dua akun Pemilik awal dibuat secara bersamaan.
5. Penonaktifan permanen operasi bootstrap begitu akun Pemilik pertama berhasil dibuat; pemanggilan ulang ditolak dengan `409 Conflict` (`BOOTSTRAP_ALREADY_COMPLETED`) tanpa mengubah data.
6. Hashing `initial_pin` menggunakan **Argon2id** (minimum 19 MiB, 2 iterasi, paralelisme 1 sesuai Decision Log #13); PIN teks biasa tidak pernah disimpan atau ditulis ke log (`CON-11`).
7. Wizard frontend di `/setup` (dengan pemeriksaan status setup pada alur masuk awal) untuk mengisi `username`, `full_name`, `initial_pin`, dan konfirmasi PIN, menampilkan konfirmasi berhasil, lalu mengarahkan pengguna ke halaman login AUTH (`/login`).

### Di luar cakupan
- Administrasi akun setelah setup awal (`GET/POST /users`, `GET/PATCH /users/{id}`, `PUT /users/{id}/pin`).
- Login, pengelolaan sesi, unlock online, dan logout (ditangani AUTH, Issue #1).
- Unlock offline dan sinkronisasi outbox (ditangani SYNC).

## 3. Aturan Bisnis dan Validasi

1. `username`: wajib diisi, panjang 3–50 karakter, hanya huruf ASCII, angka, titik (`.`), garis bawah (`_`), atau tanda hubung (`-`), unik secara case-insensitive (`LOWER(username)`).
2. `full_name`: wajib diisi setelah trim, panjang 1–100 karakter.
3. `initial_pin`: wajib diisi, tepat 4–8 digit angka (`^[0-9]{4,8}$`).
4. `role`: tidak diterima dari payload; selalu ditetapkan sebagai `owner` oleh domain USR.
5. `is_active`: otomatis `true` pada akun Pemilik awal.
6. Atomisitas & concurrency (`CON-03`):
   - Pembuatan akun Pemilik dan penandaan selesai di `owner_bootstrap_state` berjalan dalam satu transaksi database.
   - Constraint database `PRIMARY KEY` dengan `CHECK (id = 1)` pada `owner_bootstrap_state` menjamin hanya satu proses bootstrap yang dapat commit meskipun beberapa permintaan masuk bersamaan.
   - Kegagalan validasi atau kegagalan penyimpanan membatalkan seluruh transaksi (rollback) tanpa meninggalkan record parsial, sehingga setup tetap dapat dicoba kembali selama belum berhasil.
7. Keamanan (`CON-10`, `CON-11`):
   - Endpoint `/users/bootstrap/status` dan `/users/bootstrap` dapat diakses publik hanya untuk tujuan bootstrap satu kali. Endpoint `/users/**` lainnya tetap mensyaratkan autentikasi di server.
   - Nilai `initial_pin` dan `pin_hash` tidak pernah dikembalikan pada response API dan tidak pernah ditulis ke log aplikasi atau console browser.

## 4. Kontrak API

Mengikuti `contracts/openapi.yaml`, `contracts/paths/users.yaml`, dan `contracts/schemas/users.yaml` (`CON-07`, ADR-0008, ADR-0009):

| Endpoint | Metode | Akses | Respons Sukses | Respons Error |
| --- | --- | --- | --- | --- |
| `/api/v1/users/bootstrap/status` | `GET` | Publik | `200 { data: { bootstrap_required: boolean } }` | — |
| `/api/v1/users/bootstrap` | `POST` | Publik (sekali jalan) | `201 { data: User }` | `422 VALIDATION_ERROR`, `409 BOOTSTRAP_ALREADY_COMPLETED` |

## 5. Acceptance Criteria

| ID | Kriteria Penerimaan | Acuan |
| --- | --- | --- |
| `AC-USR-B01` | Status setup (`GET /api/v1/users/bootstrap/status`) mengembalikan `bootstrap_required: true` sebelum akun ada dan `false` setelah setup selesai, tanpa menyertakan data akun atau informasi sensitif. | `REQ-F-USR-001`, `CON-10` |
| `AC-USR-B02` | `POST /api/v1/users/bootstrap` hanya berhasil sebelum akun Pemilik pertama ada dan selalu menetapkan role `owner`; payload tidak dapat menentukan role `cashier`. | `REQ-F-USR-001`, `REQ-F-USR-003`, `REQ-NFR-SEC-04`, `AC-USR-001`, `AC-USR-002`, `CON-10` |
| `AC-USR-B03` | Pembuatan akun berjalan atomik; permintaan bersamaan hanya meloloskan tepat satu akun Pemilik dan menolak lainnya dengan `409` tanpa meninggalkan data parsial. | `REQ-F-USR-001`, `REQ-F-USR-003`, `CON-03` |
| `AC-USR-B04` | Setelah bootstrap berhasil, pemanggilan ulang `POST /api/v1/users/bootstrap` ditolak permanen (`409 BOOTSTRAP_ALREADY_COMPLETED`) tanpa mengubah data yang ada. | `REQ-F-USR-001`, `REQ-F-USR-003`, `CON-10` |
| `AC-USR-B05` | Kegagalan validasi (`422`) atau kegagalan penyimpanan tidak meninggalkan akun parsial, dan setup tetap dapat dicoba kembali hingga berhasil. | `REQ-F-USR-003`, `CON-03` |
| `AC-USR-B06` | `initial_pin` disimpan sebagai hash Argon2id (minimum 19 MiB, 2 iterasi, paralelisme 1), bukan teks biasa, dan tidak pernah ditulis ke log atau respons. | `REQ-NFR-SEC-01`, `AC-USR-002`, `CON-11`, Decision Log #13 |
| `AC-USR-B07` | Wizard UI hanya meminta identitas (`username`), nama lengkap (`full_name`), dan PIN awal (tanpa pilihan role `cashier`), menampilkan konfirmasi sukses, dan mengarahkan pengguna ke halaman login AUTH (`/login`). | `REQ-F-USR-001`, `REQ-F-USR-003`, `REQ-NFR-SEC-04` |
| `AC-USR-B08` | Pengujian backend dan frontend mencantumkan `REQ-ID` yang diuji dan mencakup alur sukses, validasi/retry, duplikasi, concurrency, serta kegagalan atomik. | `CON-15` |
