# Operations (OPS) — Requirements

> Kebutuhan pembukaan dan penutupan operasional harian per unit usaha, termasuk rekonsiliasi kas fisik dan riwayat penutupan.

## Cakupan dan aktor

OPS mengelola status operasional per unit usaha dan tanggal bisnis, menyimpan saldo awal serta hasil penutupan, dan menyediakan ringkasan yang ditinjau Pemilik sebelum penutupan. Pemilik membuka, menutup, dan menandai hari non-operasional. FIN tetap menjadi pemilik ledger/pergerakan kas; OPS menggunakannya untuk rekap dan rekonsiliasi.

Tidak ada konsep shift kasir tetap. Operasional tiap unit dapat dikelola terpisah. Pemilik dapat menutup kapan saja setelah rekap selesai dan ditinjau ([Decision Log #6](../../decision-log.md)).

## Kebutuhan fungsional

| ID              | Pernyataan kebutuhan                                                                                                                                             | Prioritas |
| --------------- | ---------------------------------------------------------------------------------------------------------------------------------------------------------------- | --------- |
| `REQ-F-OPS-001` | Sistem **HARUS** mengizinkan Pemilik membuka operasional harian untuk masing-masing unit usaha.                                                                  | Wajib     |
| `REQ-F-OPS-002` | Sistem **HARUS** menyimpan waktu pembukaan, pengguna yang membuka, dan saldo awal setiap unit usaha.                                                             | Wajib     |
| `REQ-F-OPS-003` | Sistem **HARUS** mengizinkan Pemilik menutup operasional harian untuk masing-masing unit usaha.                                                                  | Wajib     |
| `REQ-F-OPS-004` | Sistem **HARUS** meminta penghitungan kas fisik secara terpisah untuk setiap unit usaha pada saat penutupan harian.                                              | Wajib     |
| `REQ-F-OPS-005` | Sistem **HARUS** menghitung kas yang seharusnya berdasarkan saldo awal, penerimaan tunai, pembayaran bon, pengeluaran, penarikan rumah tangga, dan transfer kas. | Wajib     |
| `REQ-F-OPS-006` | Sistem **HARUS** membandingkan kas fisik dengan kas yang seharusnya dan menyimpan nilai selisihnya.                                                              | Wajib     |
| `REQ-F-OPS-007` | Sistem **HARUS** meminta alasan ketika terdapat selisih kas dan menyimpan keterangan tersebut.                                                                   | Wajib     |
| `REQ-F-OPS-008` | Sistem **HARUS** menampilkan ringkasan transaksi, kas, bon, pengeluaran, dan stok sebelum Pemilik mengonfirmasi penutupan.                                       | Wajib     |
| `REQ-F-OPS-009` | Sistem **HARUS** mengizinkan Pemilik menandai hari tidak beroperasi tanpa membuat transaksi penjualan.                                                           | Wajib     |
| `REQ-F-OPS-010` | Sistem **HARUS** mempertahankan riwayat penutupan harian dan tidak menghapus data operasional yang telah ditutup.                                                | Wajib     |
| `REQ-F-OPS-011` | Sistem **HARUS** mengizinkan Pemilik mengoreksi data hari sebelumnya dengan menyimpan nilai lama, nilai baru, waktu, pengguna, dan alasan koreksi.               | Wajib     |
| `REQ-F-OPS-012` | Sistem **TIDAK BOLEH** menerapkan konsep shift kasir tetap karena anggota Rumahan melayani pelanggan secara bergantian tanpa jadwal shift formal.                | Wajib     |

## Kebutuhan lintas modul

| ID                                               | Dampak pada Operations                                                                                                                                  |
| ------------------------------------------------ | ------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `REQ-F-FIN-001`–`REQ-F-FIN-013`, `REQ-F-FIN-015` | OPS membaca saldo/pergerakan kas, penerimaan, pembayaran bon, pengeluaran, penarikan, dan transfer dari FIN untuk rekap unit serta tanggal operasional. |
| `REQ-F-INV-001`, `REQ-F-INV-009`                 | Ringkasan penutupan menampilkan kondisi dan aktivitas persediaan.                                                                                       |
| `REQ-F-SAL-001`–`REQ-F-SAL-020`                  | Ringkasan transaksi dan pembayaran mengacu pada transaksi bisnis; koreksi penutupan tidak menghapus transaksi asal.                                     |
| `REQ-F-AUD-001`–`REQ-F-AUD-003`, `CON-12`        | Pembukaan, penutupan, selisih, dan koreksi harus dapat ditelusuri; log audit tidak dapat diubah/dihapus melalui alur normal.                            |
| `REQ-F-OFF-006`, `REQ-F-OFF-010`                 | Jika ada transaksi tertunda, sistem memberi peringatan dan menampilkan jumlahnya saat penutupan ditinjau.                                               |
| `REQ-NFR-CON-01`, `CON-02`, `CON-13`             | Operasi terikat ke unit usaha dan tanggal bisnis; waktu pencatatan mengikuti waktu server dan zona bisnis.                                              |

## Acceptance Criteria

| ID           | Kriteria penerimaan                                                                                                                                                                                                                                                                                                                          |
| ------------ | -------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `AC-OPS-001` | **Given** Pemilik memilih unit usaha dan tanggal operasional, **when** ia membuka operasional, **then** OPS membuat status terbuka khusus untuk unit tersebut dan tidak mengubah status unit lain. (`REQ-F-OPS-001`, `CON-02`)                                                                                                               |
| `AC-OPS-002` | **Given** operasional dibuka, **when** pembukaan disimpan, **then** waktu server, identitas Pemilik, unit usaha, tanggal bisnis, dan saldo awal tercatat. (`REQ-F-OPS-002`, `CON-12`, `CON-13`)                                                                                                                                              |
| `AC-OPS-003` | **Given** rekap operasional telah selesai ditinjau Pemilik, **when** Pemilik meminta penutupan pada waktu yang dipilih, **then** operasional unit tersebut dapat ditutup tanpa menunggu jam tutup tertentu. (`REQ-F-OPS-003`, `Decision Log #6`)                                                                                             |
| `AC-OPS-004` | **Given** Pemilik meninjau penutupan, **when** kas fisik dimasukkan, **then** nilai dicatat untuk unit usaha yang dipilih dan tidak digabung dengan unit lain. (`REQ-F-OPS-004`, `CON-02`)                                                                                                                                                   |
| `AC-OPS-005` | **Given** pergerakan kas untuk satu unit dan tanggal operasional tersedia, **when** kas yang seharusnya dihitung, **then** perhitungan memakai saldo awal serta penerimaan tunai, pembayaran bon, pengeluaran, penarikan rumah tangga, dan transfer pada unit/tanggal yang tepat. (`REQ-F-OPS-005`, `REQ-F-FIN-001`–`REQ-F-FIN-013`)         |
| `AC-OPS-006` | **Given** kas fisik dan kas seharusnya sudah tersedia, **when** rekonsiliasi dijalankan, **then** sistem menyimpan nilai selisih bersama unit dan tanggal operasional terkait. (`REQ-F-OPS-006`)                                                                                                                                             |
| `AC-OPS-007` | **Given** terdapat selisih kas, **when** Pemilik mengonfirmasi penutupan, **then** sistem mewajibkan dan menyimpan alasan selisih; tanpa alasan penutupan tidak dapat dikonfirmasi. (`REQ-F-OPS-007`)                                                                                                                                        |
| `AC-OPS-008` | **Given** Pemilik belum mengonfirmasi penutupan, **when** ringkasan ditampilkan, **then** ringkasan memuat transaksi, kas, bon, pengeluaran, dan stok untuk unit/tanggal terkait agar dapat ditinjau. (`REQ-F-OPS-008`)                                                                                                                      |
| `AC-OPS-009` | **Given** suatu unit tidak beroperasi pada hari tertentu, **when** Pemilik menandai hari itu non-operasional, **then** status hari tersimpan tanpa membuat transaksi penjualan. (`REQ-F-OPS-009`)                                                                                                                                            |
| `AC-OPS-010` | **Given** penutupan telah disimpan, **when** riwayat operasional dibuka, **then** data penutupan tetap tersedia dan tidak dapat dihapus melalui alur aplikasi normal. (`REQ-F-OPS-010`, `CON-04`)                                                                                                                                            |
| `AC-OPS-011` | **Given** Pemilik mengoreksi data operasional hari sebelumnya, **when** koreksi dengan alasan dikirim, **then** nilai lama, nilai baru, waktu server, aktor, alasan, dan referensi data asal tersimpan sebagai riwayat baru; permintaan Kasir ditolak backend. (`REQ-F-OPS-011`, `CON-04`, `CON-10`, `CON-12`, `CON-13`, `Decision Log #12`) |
| `AC-OPS-012` | **Given** anggota Rumahan bergantian melayani pelanggan, **when** operasional dibuka atau ditutup, **then** sistem tidak mensyaratkan identitas shift atau jadwal shift tetap. (`REQ-F-OPS-012`)                                                                                                                                             |
| `AC-OPS-013` | **Given** terdapat transaksi yang belum tersinkron, **when** Pemilik meninjau ringkasan penutupan, **then** sistem memberi peringatan dan menampilkan jumlah transaksi tertunda tanpa menyatakannya telah tersinkron. (`REQ-F-OFF-006`, `REQ-F-OFF-010`, `CON-09`)                                                                           |

## Batas modul

- FIN memiliki ledger kas; OPS menggunakan pergerakan tersebut untuk saldo awal, rekap, dan rekonsiliasi. Transfer internal tetap pasangan debit/kredit yang dimiliki FIN.
- Pemilik boleh menutup kapan saja setelah rekap selesai dan ditinjau ([Decision Log #6](../../decision-log.md)). Perilaku saat transaksi masih tertunda mengikuti modul Sync; kebutuhan menyatakan peringatan dan jumlah, bukan kebijakan pemblokiran penutupan.
- Koreksi setelah penutupan mempertahankan snapshot nilai lama dan baru serta tidak menghapus catatan asal. Hanya Pemilik yang berwenang; backend menolak permintaan Kasir ([Decision Log #12](../../decision-log.md)).
