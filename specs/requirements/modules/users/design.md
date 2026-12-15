# User (USR) — Design

> Rancangan akun pengguna, peran, status, dan administrasi PIN.

## Tanggung jawab dan batas modul

USR memiliki profil akun dan menyediakan data identitas/peran bagi AUTH serta modul bisnis. USR membuat/menonaktifkan akun, mengatur peran, dan menetapkan atau mereset PIN dalam bentuk hash. AUTH menangani validasi kredensial dan sesi; USR tidak membuat token atau mengelola timeout sesi.

| Kolaborator | Tanggung jawab yang dipakai USR |
| --- | --- |
| AUTH | Memverifikasi hash PIN/status akun dan mencabut sesi saat PIN direset atau akun dinonaktifkan. |
| AUD | Mencatat perubahan akun/PIN dan menyediakan riwayat aktivitas yang boleh dibaca Pemilik. |
| Semua modul domain | Menggunakan aktor dan peran dari konteks autentikasi untuk menegakkan izin di backend. |
| SYNC | Menggunakan status akun saat menilai transaksi yang dibuat pada unlock offline. |

## Model data logis

| Entitas | Tanggung jawab |
| --- | --- |
| `users` | Identitas login unik, peran (`owner`/`cashier`), hash PIN, status aktif/nonaktif, dan metadata perubahan akun/kredensial. |
| `owner_bootstrap_state` | Penanda singleton (`id = 1`) yang merekam selesainya bootstrap akun Pemilik pertama secara atomik di tingkat database (`CON-03`). |

Akun bersifat global dan tidak membawa `business_unit_id`. PIN tidak pernah disimpan dalam teks biasa atau ditulis ke log. Server memakai Argon2id minimum 19 MiB, 2 iterasi, paralelisme 1; parameter akhir ditinjau melalui benchmark deployment (Decision Log #13). Skema diubah melalui migration Flyway (`CON-14`).

## Pembuatan dan perubahan akun

### Bootstrap akun Pemilik pertama (Decision Log #15)
1. Sebelum ada akun Pemilik pertama, UI memeriksa `GET /users/bootstrap/status` (publik, hanya mengembalikan boolean `bootstrap_required`).
2. Calon Pemilik mengirim `username`, `full_name`, dan `initial_pin` melalui `POST /users/bootstrap` (publik sekali jalan).
3. USR menetapkan role secara tetap sebagai `owner` (tidak menerima pilihan role dari klien), melakukan hash PIN dengan Argon2id (Decision Log #13), menyimpan akun ke `users`, dan mencatat penanda selesai di `owner_bootstrap_state` (`id = 1`) dalam satu transaksi atomik (`CON-03`).
4. Setelah berhasil, bootstrap dinonaktifkan permanen; permintaan ulang atau permintaan bersamaan lainnya ditolak dengan `409 Conflict` tanpa mengubah data. Pengguna kemudian masuk melalui AUTH.

### Administrasi akun setelah setup awal
1. Pemilik memberikan identitas login, peran, dan PIN awal.
2. USR memvalidasi identitas unik dan masukan sesuai kebijakan kredensial.
3. USR menghasilkan hash Argon2id dan menyimpan akun tanpa menyimpan PIN teks biasa.
4. Reset PIN oleh Pemilik memperbarui hash, menulis jejak audit, dan meminta AUTH mencabut semua sesi server akun.
5. Perubahan peran/status hanya dilakukan Pemilik dan dicatat melalui AUD.

## Peran dan otorisasi

- Peran yang tersedia hanya `owner` dan `cashier`.
- USR menyediakan peran dan status akun; AUTH menyediakan bukti sesi/aktor.
- Setiap endpoint/operasi bisnis memeriksa haknya di backend. USR tidak menggantikan pemeriksaan izin milik modul domain (`CON-10`).
- Kasir tidak dapat mengelola akun/PIN, melihat laporan keuangan lengkap, atau membaca audit log lengkap.
- Identitas aktor pada transaksi adalah pengguna terautentikasi, bukan device ID saja.

## Integrasi audit dan sesi

Perubahan identitas, peran, status, dan PIN menghasilkan catatan audit dengan aktor, waktu server, tindakan, objek, dan perubahan relevan. AUD tetap menjadi pemilik log append-only. Ketika PIN direset atau akun dinonaktifkan, AUTH mencabut sesi; ketika perangkat kembali online, SYNC menilai transaksi offline terkait sesuai kebijakan.

## API dan edge cases

Operasi USR pada SDD mencakup `GET /users/bootstrap/status`, `POST /users/bootstrap` (bootstrap satu kali, Decision Log #15), serta administrasi akun `GET/POST /users`, `GET/PATCH /users/{id}`, dan `PUT /users/{id}/pin`. Route, skema, status HTTP, serta `x-roles` mengikuti OpenAPI (`CON-07`).

| Kondisi | Perilaku |
| --- | --- |
| Identitas login duplikat | Tolak pembuatan akun tanpa membuat record kedua. |
| Kasir membuat/mengubah akun atau reset PIN | Tolak di backend tanpa mengubah data. |
| PIN baru ditetapkan/reset | Simpan hash aman saja; minta AUTH mencabut sesi lama. |
| Akun dinonaktifkan | AUTH menolak login/permintaan berikutnya dan mencabut sesi; perubahan diaudit. |
| Perubahan peran/status | Hanya Pemilik yang dapat melakukannya; semua modul memakai nilai terbaru dari server. |
| Kasir meminta riwayat audit lengkap | Tolak; akses baca log ditentukan AUD dan Pemilik. |

## Konsistensi dan keamanan

Hash kredensial, status akun, dan peran merupakan sumber data server. Perubahan akun harus atomik dengan catatan audit yang diwajibkan; PIN/plaintext dan token tidak ditulis ke log. USR tidak menyimpan token sesi, verifier offline, atau data antrean transaksi.
