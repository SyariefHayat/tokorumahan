# Authentication (AUTH) — Requirements

> Kebutuhan login PIN, sesi, penguncian, dan unlock online/offline.

## Cakupan dan aktor

AUTH memverifikasi kredensial akun melalui USR, menerbitkan dan memvalidasi konteks sesi, mengunci sesi setelah tidak aktif, menyediakan unlock dan logout. AUTH tidak membuat akun, menetapkan peran, atau mereset PIN.

Pemilik dan Kasir menggunakan akun masing-masing. Unlock offline hanya membuka fungsi lokal yang didukung; autentikasi offline tidak menerbitkan token server.

## Kebutuhan terkait

SRS memberi kode `REQ-F-USR-*` untuk login dan sesi serta `REQ-F-OFF-*` untuk kemampuan offline. Kode tersebut dipertahankan agar keterlacakan ke SRS tidak berubah.

| ID | Pernyataan kebutuhan | Prioritas |
| --- | --- | --- |
| `REQ-F-USR-002` | Sistem **HARUS** mengautentikasi pengguna menggunakan identitas pengguna dan PIN pribadi. | Wajib |
| `REQ-F-USR-006` | Sistem **HARUS** mengunci sesi pengguna secara otomatis setelah 5 menit tanpa aktivitas. | Wajib |
| `REQ-F-USR-007` | Sistem **HARUS** meminta autentikasi ulang setelah sesi terkunci. Saat offline, unlock memakai verifier lokal sesuai keputusan #11. | Wajib |
| `REQ-NFR-SEC-01` | Sistem **HARUS** menyimpan PIN/kredensial dalam bentuk hash yang aman dan **TIDAK BOLEH** menyimpannya sebagai teks biasa. | Wajib |
| `REQ-NFR-SEC-03` | Sistem **HARUS** mengunci sesi setelah 5 menit tidak aktif dan meminta pengguna melakukan autentikasi ulang. | Wajib |
| `REQ-NFR-SEC-05` | Komunikasi antara perangkat dan server **HARUS** dienkripsi menggunakan HTTPS/TLS. | Wajib |
| `REQ-F-OFF-001`–`REQ-F-OFF-003` | Aplikasi **HARUS** mendukung pencatatan penjualan offline dan mempertahankan data lokal setelah aplikasi/perangkat ditutup. AUTH menyediakan unlock lokal terbatas agar Kasir dapat melanjutkan fungsi offline. | Wajib |

## Kebutuhan lintas modul

| ID | Dampak pada AUTH |
| --- | --- |
| `REQ-F-USR-001`, `REQ-F-USR-003`, `REQ-F-USR-004` | USR adalah sumber akun, PIN hash, peran, dan status yang digunakan saat autentikasi. |
| `REQ-F-USR-008` | AUTH memberi konteks pengguna terautentikasi agar modul pemanggil mencatat aktor manusia, bukan hanya perangkat. |
| `REQ-F-USR-009` | Satu akun dapat membuat sesi dari perangkat berbeda; sinkronisasi data lintas perangkat dimiliki SYNC. |
| `REQ-F-OFF-004`–`REQ-F-OFF-011` | Pengiriman antrean, idempotensi, konflik, dan status sinkronisasi dimiliki SYNC; AUTH hanya menyediakan autentikasi sesi yang diperlukan. |
| `CON-10`, `CON-11` | Server memvalidasi autentikasi/sesi dan tidak mencatat PIN atau token ke log. |

## Acceptance Criteria

| ID | Kriteria penerimaan |
| --- | --- |
| `AC-AUTH-001` | **Given** pengguna mengirim identitas dan PIN melalui koneksi terlindungi untuk akun aktif, **when** kredensial valid, **then** AUTH membuka sesi untuk akun itu; PIN tidak ditulis ke log dan verifikasi memakai hash yang aman. Login online dibatasi lima kegagalan berturut-turut per akun dengan jeda 15 menit; login berhasil mengatur ulang penghitung. (`REQ-F-USR-002`, `REQ-NFR-SEC-01`, `REQ-NFR-SEC-05`, `CON-11`, Decision Log #13) |
| `AC-AUTH-002` | **Given** sesi aktif tidak menerima aktivitas selama lima menit, **when** batas waktu tercapai, **then** sesi terkunci; hanya unlock dan logout yang boleh dilakukan sampai autentikasi ulang berhasil. (`REQ-F-USR-006`, `REQ-NFR-SEC-03`) |
| `AC-AUTH-003` | **Given** sesi terkunci dan koneksi tersedia, **when** pengguna memberi PIN yang valid, **then** sesi terbuka kembali dan verifier lokal diperbarui sesuai kebijakan keamanan. (`REQ-F-USR-007`, `REQ-NFR-SEC-03`, Decision Log #11, #13) |
| `AC-AUTH-004` | **Given** sesi terkunci tanpa koneksi, **when** PIN diverifikasi lokal, **then** unlock hanya berhasil pada perangkat/akun yang memiliki verifier PBKDF2-HMAC-SHA256 valid, paling lama tujuh hari dari autentikasi online terakhir, dan sebelum lima percobaan PIN salah berturut-turut; unlock tidak menerbitkan token server dan hanya membuka fungsi offline yang diizinkan. (`REQ-F-USR-007`, `REQ-F-OFF-001`–`REQ-F-OFF-003`, `REQ-NFR-SEC-03`, Decision Log #11, #13) |
| `AC-AUTH-005` | **Given** transaksi dibuat setelah unlock offline, **when** koneksi pulih, **then** autentikasi online diperlukan sebelum antrean dikirim; bila akun nonaktif atau PIN telah direset, SYNC menandai transaksi untuk ditinjau dan tidak menerima atau membuangnya diam-diam. (`REQ-F-OFF-001`–`REQ-F-OFF-003`, `CON-09`, `CON-10`, Decision Log #11, #13) |

## Batas modul

- AUTH memvalidasi kredensial yang dikelola USR; pembuatan akun, perubahan peran/status, dan reset PIN tetap milik USR.
- AUTH memvalidasi sesi server dan mengelola login, unlock online, logout, serta batas waktu sesi.
- Verifier unlock offline berada di perangkat. Pencatatan/pengiriman transaksi dan peninjauan akun saat sinkronisasi dimiliki SYNC.
- Setiap modul bisnis tetap menegakkan otorisasi operasi berdasarkan konteks aktor (`CON-10`).
