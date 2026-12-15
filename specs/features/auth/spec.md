# Feature Spec: AUTH — Login dan Manajemen Sesi

- **Modul**: Authentication (`AUTH`)
- **Issue**: #1
- **Kebutuhan terkait**: `REQ-F-USR-002`, `REQ-F-USR-006`, `REQ-F-USR-007`, `REQ-NFR-SEC-01`, `REQ-NFR-SEC-03`, `REQ-NFR-SEC-05`
- **Acceptance Criteria modul**: `AC-AUTH-001`–`AC-AUTH-003`
- **Constitution**: `CON-07`, `CON-10`, `CON-11`, `CON-13`, `CON-14`, `CON-15`
- **Decision Log**: `#13` (Argon2id, 5 kegagalan/15 menit, token memori, multi-perangkat), `#15` (batas USR vs AUTH)

## 1. Ringkasan

Sebagai Pemilik atau Kasir, saya ingin masuk menggunakan identitas (`username`) dan PIN agar dapat menggunakan aplikasi sesuai hak akses saya, dengan sesi server yang otomatis terkunci setelah 5 menit tidak aktif, dapat dibuka kembali secara online (unlock), dan dapat diakhiri melalui logout.

Sesuai Decision Log #15, USR memiliki akun dan hash PIN, sedangkan AUTH bertanggung jawab atas verifikasi kredensial, pembatasan percobaan login, manajemen sesi server, penguncian otomatis, unlock online, dan logout.

## 2. Cakupan

### Termasuk
1. `POST /api/v1/auth/login` (publik):
   - Verifikasi `username` (case-insensitive) dan `pin` (4–8 digit angka) melalui Argon2id (Decision Log #13) dengan integrasi ke API publik modul USR.
   - Menolak PIN salah, identitas tidak terdaftar, atau akun nonaktif dengan status `401 UNAUTHENTICATED` dan pesan generik Bahasa Indonesia tanpa mengungkap keberadaan akun.
   - Pembatasan percobaan login: 5 kegagalan berturut-turut per akun memicu penguncian sementara selama 15 menit (`users.locked_until`) dengan respons `429 TOO_MANY_ATTEMPTS`; login berhasil mengatur ulang penghitung ke 0.
   - Menerbitkan token Bearer acak 256-bit (disimpan di server sebagai hash SHA-256 pada tabel `user_sessions`), mendukung sesi bersamaan di beberapa perangkat (`device_id`, `device_label`).
2. `GET /api/v1/auth/me`:
   - Mengembalikan profil pengguna aktif (`id`, `username`, `full_name`, `role`, `is_active`) dan memperbarui waktu aktivitas terakhir sesi (`last_activity_at`).
3. Penguncian sesi otomatis setelah 5 menit (300 detik) tidak aktif:
   - Server menegakkan status terkunci berdasarkan `last_activity_at` (UTC, `CON-13`).
   - Saat sesi terkunci, seluruh endpoint kecuali `POST /api/v1/auth/unlock` dan `POST /api/v1/auth/logout` ditolak dengan HTTP `423 SESSION_LOCKED`.
4. `POST /api/v1/auth/unlock`:
   - Memverifikasi PIN akun pemilik sesi secara online melalui Argon2id.
   - PIN benar membuka sesi kembali, merotasi token sesi, memperbarui `last_activity_at`, dan mengembalikan token baru (`200`).
   - PIN salah tidak membuka sesi (`401 UNAUTHENTICATED`) dan tetap menghitung kegagalan percobaan.
5. `POST /api/v1/auth/logout`:
   - Diizinkan baik saat sesi aktif maupun terkunci; mencabut sesi di server (`revoked_at`) dan mengembalikan `204 No Content`.
6. Frontend (`apps/web`):
   - Token Bearer hanya disimpan di memori (Zustand store tanpa persistensi Web Storage/IndexedDB, Decision Log #13).
   - Halaman `/login` (terintegrasi dengan `BootstrapGate`), layar `/unlock` saat sesi terkunci, auto-lock timer 5 menit, tombol logout, dan pesan error Bahasa Indonesia untuk `401`, `403`, `422`, `423`, `429`.
   - PIN dan token tidak pernah ditulis ke log server maupun console browser (`CON-11`).

### Di luar cakupan
- Bootstrap akun Pemilik pertama (Issue #2, modul USR).
- Pengelolaan akun Kasir, perubahan peran, dan reset PIN (modul USR).
- Unlock offline (PBKDF2 lokal) dan sinkronisasi outbox (modul SYNC).

## 3. Acceptance Criteria

| ID | Kriteria Penerimaan | Acuan |
| --- | --- | --- |
| `AC-AUTH-S01` | Login valid dengan akun aktif membuka sesi baru di `user_sessions` (token disimpan sebagai hash), mengembalikan `token`, `expires_in`, `idle_lock_seconds: 300`, dan objek `user`. | `REQ-F-USR-002`, `REQ-NFR-SEC-01`, `AC-AUTH-001`, `CON-11` |
| `AC-AUTH-S02` | PIN salah, username tidak terdaftar, atau akun nonaktif ditolak `401 UNAUTHENTICATED` dengan pesan identik tanpa mengungkap apakah identitas terdaftar. | `REQ-F-USR-002`, `AC-AUTH-001`, `CON-10`, `CON-11` |
| `AC-AUTH-S03` | Lima kegagalan login berturut-turut memicu jeda 15 menit (`429 TOO_MANY_ATTEMPTS`); login berhasil (sebelum batas atau setelah jeda 15 menit berakhir) mengatur ulang penghitung ke 0. | `REQ-F-USR-002`, `AC-AUTH-001`, `CON-11`, Decision Log #13 |
| `AC-AUTH-S04` | Sesi yang tidak aktif selama 5 menit berstatus terkunci; panggilan ke `GET /api/v1/auth/me` dan endpoint lain selain unlock/logout ditolak `423 SESSION_LOCKED`. | `REQ-F-USR-006`, `REQ-NFR-SEC-03`, `AC-AUTH-002`, `CON-10`, `CON-11` |
| `AC-AUTH-S05` | `POST /api/v1/auth/unlock` dengan PIN benar membuka sesi kembali dan merotasi token; PIN salah ditolak `401` dan sesi tetap terkunci. | `REQ-F-USR-007`, `REQ-NFR-SEC-03`, `AC-AUTH-003` |
| `AC-AUTH-S06` | `POST /api/v1/auth/logout` (baik dari sesi aktif maupun terkunci) mencabut sesi (`204`) sehingga token tersebut langsung ditolak `401`. | `REQ-F-USR-002`, `AC-AUTH-002`, `CON-10` |
| `AC-AUTH-S07` | PIN dan token tidak pernah ditulis ke log; di frontend token hanya disimpan di memori (tidak di `localStorage`/`sessionStorage`). | `REQ-NFR-SEC-01`, `REQ-NFR-SEC-05`, `CON-11`, Decision Log #13 |
| `AC-AUTH-S08` | UI menampilkan halaman login, layar sesi terkunci (hanya unlock & logout), tombol logout, serta pesan error Bahasa Indonesia untuk `401`, `422`, `423`, `429`. | `REQ-F-USR-002`, `REQ-F-USR-006`, `REQ-F-USR-007`, `AC-AUTH-001`–`AC-AUTH-003` |
