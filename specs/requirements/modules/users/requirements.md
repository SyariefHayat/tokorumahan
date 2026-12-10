# User (USR) — Requirements

> Kebutuhan akun, peran, status pengguna, dan sumber identitas aktor.

## Cakupan dan aktor

USR mengelola akun unik anggota Rumahan, identitas login, peran Pemilik/Kasir, status akun, dan PIN awal/reset. AUTH memverifikasi kredensial dan mengelola sesi. Modul bisnis menegakkan izin operasi di backend; USR menetapkan informasi peran yang menjadi dasar pemeriksaan tersebut.

Pemilik membuat dan mengelola akun. Setiap orang memakai identitas pribadi, termasuk pada perangkat yang digunakan bergantian. Akun dapat digunakan dari beberapa perangkat sesuai kebijakan sesi AUTH.

## Kebutuhan fungsional

| ID               | Pernyataan kebutuhan                                                                                                           | Prioritas |
| ---------------- | ------------------------------------------------------------------------------------------------------------------------------ | --------- |
| `REQ-F-USR-001`  | Sistem **HARUS** menyediakan akun unik untuk setiap anggota Rumahan yang menggunakan sistem.                                   | Wajib     |
| `REQ-F-USR-003`  | Sistem **HARUS** mengizinkan Pemilik membuat pengguna dan menetapkan PIN awal masing-masing pengguna.                          | Wajib     |
| `REQ-F-USR-004`  | Sistem **HARUS** membatasi pengaturan ulang PIN hanya kepada Pemilik.                                                          | Wajib     |
| `REQ-F-USR-005`  | Sistem **HARUS** menerapkan hak akses Pemilik dan Kasir sesuai matriks izin sistem.                                            | Wajib     |
| `REQ-F-USR-008`  | Sistem **HARUS** mencatat identitas pengguna pada transaksi dan aktivitas penting, bukan hanya identitas perangkat.            | Wajib     |
| `REQ-F-USR-009`  | Sistem **HARUS** mengizinkan pengguna masuk dari perangkat berbeda dengan akun yang sama dan menampilkan data yang tersinkron. | Wajib     |
| `REQ-F-USR-010`  | Sistem **HARUS** menyediakan riwayat aktivitas pengguna yang dapat diperiksa Pemilik.                                          | Wajib     |
| `REQ-F-USR-011`  | Sistem **HARUS** menolak akses ke fungsi yang tidak diizinkan dan menampilkan pesan yang dapat dipahami pengguna.              | Wajib     |
| `REQ-NFR-SEC-02` | Sistem **HARUS** menerapkan pemeriksaan hak akses pada setiap fungsi penting, bukan hanya menyembunyikan menu pada antarmuka.  | Wajib     |
| `REQ-NFR-SEC-04` | Sistem **HARUS** membatasi pengaturan ulang PIN kepada Pemilik.                                                                | Wajib     |

## Matriks izin

Matriks ini merangkum peran lintas modul. Setiap modul bisnis tetap menentukan dan menegakkan izin endpoint/operasinya masing-masing.

| Izin                                                                                    | Pemilik | Kasir |
| --------------------------------------------------------------------------------------- | :-----: | :---: |
| Melihat produk, harga jual, dan stok yang diperlukan untuk melayani penjualan           |   Ya    |  Ya   |
| Mengelola produk, harga, kulakan, batch, dan stok                                       |   Ya    | Tidak |
| Membuat transaksi penjualan, mencatat bon/pembayaran bon, dan melihat transaksi sendiri |   Ya    |  Ya   |
| Melihat semua transaksi                                                                 |   Ya    | Tidak |
| Mengoreksi transaksi dengan alasan dan jejak perubahan                                  |   Ya    |  Ya   |
| Membatalkan transaksi                                                                   |   Ya    | Tidak |
| Mencatat pengeluaran operasional                                                        |   Ya    |  Ya   |
| Mencatat penarikan rumah tangga atau transfer antarunit                                 |   Ya    | Tidak |
| Melihat laporan keuangan/keuntungan dan audit lengkap                                   |   Ya    | Tidak |
| Melihat dashboard operasional terbatas                                                  |   Ya    |  Ya   |
| Membuat pengguna dan mengatur ulang PIN                                                 |   Ya    | Tidak |
| Membuka/menutup operasional dan mengoreksi data hari sebelumnya                         |   Ya    | Tidak |

Koreksi data operasional hari sebelumnya hanya untuk Pemilik ([Decision Log #12](../../decision-log.md)). Hak koreksi transaksi penjualan mengikuti modul SAL.

## Kebutuhan lintas modul

| ID                                                | Dampak pada USR                                                                                              |
| ------------------------------------------------- | ------------------------------------------------------------------------------------------------------------ |
| `REQ-F-USR-002`, `REQ-F-USR-006`, `REQ-F-USR-007` | AUTH menggunakan kredensial, status, dan peran akun untuk login serta sesi.                                  |
| `REQ-NFR-SEC-01`                                  | PIN awal/reset disimpan sebagai hash aman; USR tidak menyimpan PIN teks biasa.                               |
| `REQ-NFR-SEC-02`                                  | USR menyediakan peran; AUTH dan setiap modul bisnis memeriksa izin di backend.                               |
| `REQ-NFR-SEC-04`                                  | Hanya Pemilik dapat mengatur ulang PIN.                                                                      |
| `REQ-F-AUD-001`, `REQ-F-AUD-002`, `REQ-F-AUD-003` | AUD mencatat aktor, perubahan akun, dan akses riwayat; log lengkap hanya dapat dibaca Pemilik.               |
| `REQ-F-OFF-001`–`REQ-F-OFF-003`                   | Status akun/pengguna saat server kembali terhubung membantu AUTH/SYNC menilai transaksi dari unlock offline. |

## Acceptance Criteria

| ID           | Kriteria penerimaan                                                                                                                                                                                                                                                        |
| ------------ | -------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `AC-USR-001` | **Given** Pemilik membuat akun anggota, **when** identitas login diberikan, **then** akun memiliki identitas unik dan duplikasi ditolak. (`REQ-F-USR-001`, `CON-10`)                                                                                                       |
| `AC-USR-002` | **Given** Pemilik membuat akun baru, **when** identitas, peran, dan PIN awal valid, **then** akun dibuat dan hanya hash PIN yang disimpan; permintaan Kasir ditolak. (`REQ-F-USR-003`, `REQ-NFR-SEC-01`, `CON-10`, `CON-11`)                                               |
| `AC-USR-003` | **Given** PIN perlu diatur ulang, **when** Pemilik melakukan reset, **then** hash PIN baru disimpan, PIN lama tidak berlaku, dan AUTH mencabut seluruh sesi server akun; permintaan Kasir ditolak. (`REQ-F-USR-004`, `REQ-NFR-SEC-01`, `REQ-NFR-SEC-04`, Decision Log #13) |
| `AC-USR-004` | **Given** akun memiliki peran Pemilik atau Kasir, **when** suatu modul memeriksa operasi backend, **then** izin sesuai matriks diterapkan dan operasi terlarang ditolak tanpa perubahan data. (`REQ-F-USR-005`, `REQ-NFR-SEC-02`, `CON-10`)                                |
| `AC-USR-005` | **Given** transaksi atau aktivitas penting disimpan, **when** aktor dicatat, **then** identitas pengguna yang terautentikasi tersedia; identitas perangkat saja tidak cukup. (`REQ-F-USR-008`, `REQ-F-AUD-001`, `REQ-F-AUD-002`, `CON-12`)                                 |
| `AC-USR-006` | **Given** pengguna memakai akun yang sama pada perangkat berbeda, **when** autentikasi berhasil pada masing-masing perangkat, **then** akun dapat digunakan dan data bersama yang tersinkron tersedia sesuai izin. (`REQ-F-USR-009`, `REQ-F-OFF-009`)                      |
| `AC-USR-007` | **Given** Pemilik meminta riwayat aktivitas pengguna, **when** permintaan diterima, **then** catatan yang diizinkan dapat diperiksa; Kasir tidak dapat membaca audit log lengkap. (`REQ-F-USR-010`, `REQ-F-AUD-003`, `REQ-NFR-SEC-07`)                                     |
| `AC-USR-008` | **Given** pengguna meminta fungsi yang dilarang oleh perannya, **when** backend memeriksa identitas/peran, **then** operasi ditolak dengan pesan yang jelas tanpa membocorkan data terlindungi. (`REQ-F-USR-011`, `REQ-NFR-SEC-02`, `CON-10`)                              |

## Batas modul

- USR memiliki akun, identitas login, peran, status, dan hash PIN.
- AUTH memiliki login, sesi, lock, unlock, logout, serta verifikasi kredensial.
- AUD menyimpan dan menyajikan riwayat aktivitas; USR tidak mengubah log audit.
- Modul domain menegakkan izin bisnis pada setiap operasi backend.
