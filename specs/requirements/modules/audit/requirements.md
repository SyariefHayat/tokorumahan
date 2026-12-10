# Audit (AUD) — Requirements

> Kebutuhan untuk pencatatan dan pemeriksaan jejak aktivitas penting. Pengaturan aplikasi dan batas stok minimum dikelola oleh modul lain.

## Cakupan dan aktor

AUD menyediakan riwayat aktivitas penting yang dibuat di server dan dapat diperiksa Pemilik. Modul bisnis mengirimkan informasi aktivitas yang terjadi; AUD menyimpan serta menyajikannya tanpa menyediakan alur untuk mengubah atau menghapus catatan.

Pemilik dapat memeriksa riwayat aktivitas. Kasir tidak memiliki akses untuk membaca seluruh log audit. Kebutuhan perubahan pengguna yang harus terlacak dicakup di sini; alur pengelolaan akun tetap pada AUTH/USR.

## Kebutuhan fungsional

| ID              | Pernyataan kebutuhan                                                                                                                                                                                           | Prioritas |
| --------------- | -------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | --------- |
| `REQ-F-AUD-001` | Sistem **HARUS** mengaudit perubahan harga dan stok, pembelian/kulakan, barang rusak atau hilang, koreksi atau pembatalan transaksi, pengeluaran, transfer internal, perubahan pengguna, dan penutupan harian. | Wajib     |
| `REQ-F-AUD-002` | Setiap log audit **HARUS** memuat pengguna, waktu, jenis aktivitas, data yang terdampak, serta nilai sebelum dan sesudah jika terjadi perubahan.                                                               | Wajib     |
| `REQ-F-AUD-003` | Pengguna biasa **TIDAK BOLEH** mengubah atau menghapus log audit.                                                                                                                                              | Wajib     |
| `REQ-F-USR-010` | Sistem **HARUS** menyediakan riwayat aktivitas pengguna yang dapat diperiksa Pemilik.                                                                                                                          | Wajib     |

## Kebutuhan lintas modul

| ID               | Dampak pada Audit                                                                 |
| ---------------- | --------------------------------------------------------------------------------- |
| `REQ-NFR-SEC-07` | Log audit dilindungi dari perubahan atau penghapusan oleh pengguna biasa.         |
| `REQ-NFR-MNT-01` | Perubahan data penting dan struktur penyimpanan harus dapat ditelusuri dan diuji. |

## Acceptance Criteria

| ID           | Kriteria penerimaan                                                                                                                                                                                                                                                                                                                                                                                                                                         |
| ------------ | ----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `AC-AUD-001` | **Given** terjadi perubahan harga atau stok, pembelian/kulakan, pencatatan barang rusak/hilang, koreksi/pembatalan transaksi, pengeluaran, transfer internal, perubahan pengguna, atau penutupan harian, **when** operasi berhasil, **then** server menyimpan log yang mengidentifikasi pengguna, waktu, jenis aktivitas, data terdampak, serta nilai sebelum dan sesudah jika ada perubahan. (`REQ-F-AUD-001`, `REQ-F-AUD-002`, `REQ-F-USR-010`, `CON-12`) |
| `AC-AUD-002` | **Given** suatu aktivitas penting dikoreksi atau dibatalkan, **when** koreksi/pembatalan berhasil, **then** aktivitas baru menyimpan alasan dan pelaku serta tetap dapat ditelusuri ke data asal tanpa mengubah atau menghilangkan riwayat asal. (`REQ-F-AUD-001`, `CON-04`, `CON-12`)                                                                                                                                                                      |
| `AC-AUD-003` | **Given** Kasir atau pengguna biasa mencoba membaca seluruh log, mengubah log, atau menghapus log melalui backend, **when** permintaan diperiksa, **then** backend menolak akses yang tidak diizinkan dan isi log tidak berubah. Pemilik dapat membaca riwayat aktivitas sesuai otorisasi. (`REQ-F-AUD-003`, `REQ-F-USR-010`, `REQ-NFR-SEC-07`, `CON-10`)                                                                                                   |
| `AC-AUD-004` | **Given** perubahan data penting atau struktur penyimpanan dilakukan, **when** perubahan ditinjau, **then** mekanisme dan perubahan tersebut dapat ditelusuri dan diuji; log audit sendiri tetap tidak dapat dimodifikasi melalui alur aplikasi biasa. (`REQ-NFR-MNT-01`, `REQ-NFR-SEC-07`, `CON-04`)                                                                                                                                                       |

## Batas modul

- Pengaturan identitas unit usaha (`REQ-F-AUD-004`) masuk modul Settings (SET).
- Pengaturan batas stok minimum (`REQ-F-AUD-005`) berada di Inventory.
- Format tampilan WIB dan Rupiah (`REQ-F-AUD-006`) merupakan aturan lintas sistem dan lapisan presentasi.
- Aturan append-only serta koreksi beralasan mengikuti Constitution.
