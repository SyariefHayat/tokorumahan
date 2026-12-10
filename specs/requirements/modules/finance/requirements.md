# Finance (FIN) — Requirements

> Kebutuhan pencatatan kas, penerimaan, pengeluaran, penarikan, dan transfer antarunit usaha. Pembukaan serta penutupan operasional harian dimiliki OPS.

## Cakupan dan aktor

FIN mencatat setiap pergerakan uang per unit usaha, menyediakan saldo dan riwayat kas, serta menjaga agar arus kas tidak disamakan dengan penjualan, pembelian persediaan, piutang, atau laba. Pemilik dan Kasir dapat mencatat pengeluaran operasional. Hanya Pemilik yang dapat mencatat penarikan rumah tangga atau transfer antarunit.

FIN bekerja sama dengan SAL untuk penerimaan tunai penjualan, CRD untuk pembayaran piutang, PUR untuk pembayaran pembelian persediaan, OPS untuk saldo awal dan rekonsiliasi harian, AUD untuk jejak aktivitas, NTF untuk notifikasi pengeluaran, serta RPT untuk laporan.

## Kebutuhan fungsional

| ID              | Pernyataan kebutuhan                                                                                                                                   | Prioritas |
| --------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------ | --------- |
| `REQ-F-FIN-001` | Sistem **HARUS** menyediakan saldo kas terpisah untuk setiap unit usaha.                                                                               | Wajib     |
| `REQ-F-FIN-002` | Sistem **HARUS** mengizinkan Pemilik memasukkan saldo awal operasional setiap unit usaha; nilai saldo awal dapat berbeda setiap hari.                  | Wajib     |
| `REQ-F-FIN-003` | Sistem **HARUS** memperhitungkan saldo kas sebelumnya sebagai dana tersedia, sedangkan nilai saldo awal hari berjalan ditetapkan oleh Pemilik.         | Wajib     |
| `REQ-F-FIN-004` | Sistem **HARUS** mencatat penerimaan uang tunai dari penjualan ke kas unit usaha yang sesuai.                                                          | Wajib     |
| `REQ-F-FIN-005` | Sistem **HARUS** mencatat pembayaran bon sebagai penerimaan kas/piutang pada unit usaha asal bon.                                                      | Wajib     |
| `REQ-F-FIN-006` | Sistem **HARUS** mengizinkan Pemilik dan Kasir mencatat pengeluaran operasional dengan jumlah, tanggal, unit usaha, dan alasan/keterangan bebas.       | Wajib     |
| `REQ-F-FIN-007` | Sistem **HARUS** menyediakan pencatatan penarikan uang untuk kebutuhan rumah tangga dengan jumlah, tanggal, dan unit usaha asal.                       | Wajib     |
| `REQ-F-FIN-008` | Sistem **HARUS** membedakan pengeluaran operasional, penarikan rumah tangga, dan pembelian persediaan agar laporan keuangan tidak mencampur ketiganya. | Wajib     |
| `REQ-F-FIN-009` | Sistem **HARUS** menyediakan pencatatan transfer dana antarunit usaha dengan unit asal, unit tujuan, jumlah, tanggal, dan keterangan.                  | Wajib     |
| `REQ-F-FIN-010` | Sistem **HARUS** memperlakukan transfer internal sebagai perpindahan saldo, bukan pendapatan atau pengeluaran gabungan usaha.                          | Wajib     |
| `REQ-F-FIN-011` | Sistem **HARUS** mengizinkan pencatatan selisih kas dengan alasan/keterangan tanpa otomatis menggolongkannya sebagai pengeluaran operasional.          | Wajib     |
| `REQ-F-FIN-012` | Sistem **HARUS** menampilkan saldo kas sistem, penerimaan, pengeluaran, penarikan rumah tangga, transfer, dan selisih kas per unit usaha.              | Wajib     |
| `REQ-F-FIN-013` | Sistem **HARUS** mencatat setiap transaksi keuangan dengan pengguna, waktu, unit usaha, dan jenis aktivitas.                                           | Wajib     |
| `REQ-F-FIN-014` | Sistem **HARUS** memberikan notifikasi ketika pengeluaran baru dicatat.                                                                                | Wajib     |
| `REQ-F-FIN-015` | Sistem **HARUS** memastikan penjualan bon tidak dihitung sebagai penerimaan kas sampai pelanggan melakukan pembayaran.                                 | Wajib     |

## Kebutuhan lintas modul

| ID                                                   | Dampak pada Finance                                                                                                                      |
| ---------------------------------------------------- | ---------------------------------------------------------------------------------------------------------------------------------------- |
| `REQ-F-OPS-002`, `REQ-F-OPS-004`–`REQ-F-OPS-008`     | OPS memakai saldo awal, pergerakan kas, dan data rekonsiliasi FIN untuk menghitung serta menyimpan penutupan per unit usaha.             |
| `REQ-F-PRD-007`                                      | Produk dan pergerakan kas terkait harus berada pada unit usaha yang benar.                                                               |
| `REQ-F-RPT-008`, `REQ-F-RPT-012`, `REQ-F-RPT-013`    | RPT menyajikan ringkasan kas dengan akses laporan lengkap hanya untuk Pemilik dan membatasi Kasir pada data operasional yang diperlukan. |
| `REQ-NFR-CON-01`, `REQ-NFR-CON-03`, `REQ-NFR-CON-04` | Unit usaha, pembayaran piutang, dan transfer antarunit harus menjaga konsistensi saldo.                                                  |

## Acceptance Criteria

| ID           | Kriteria penerimaan                                                                                                                                                                                                                                                                                                                                |
| ------------ | -------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `AC-FIN-001` | **Given** terdapat aktivitas kas pada beberapa unit usaha, **when** saldo atau riwayat dilihat, **then** penerimaan, pengeluaran, dan saldo tiap unit ditampilkan terpisah. (`REQ-F-FIN-001`, `REQ-NFR-CON-01`, `CON-02`)                                                                                                                          |
| `AC-FIN-002` | **Given** Pemilik membuka operasional suatu unit, **when** saldo awal hari itu dimasukkan, **then** nilai tersebut disimpan untuk unit dan hari terkait serta tersedia bagi proses OPS. (`REQ-F-FIN-002`, `REQ-F-OPS-002`)                                                                                                                         |
| `AC-FIN-003` | **Given** ada saldo kas sebelumnya dan Pemilik menetapkan saldo awal hari berjalan, **when** dana tersedia dihitung, **then** saldo sebelumnya tetap diperhitungkan tanpa menggandakan saldo yang sama. (`REQ-F-FIN-003`)                                                                                                                          |
| `AC-FIN-004` | **Given** penjualan memiliki pembayaran tunai, **when** penjualan berhasil disimpan, **then** penerimaan kas tercatat pada unit usaha transaksi dan terkait ke penjualan yang sama. (`REQ-F-FIN-004`, `CON-03`)                                                                                                                                    |
| `AC-FIN-005` | **Given** pelanggan membayar piutang, **when** pembayaran berhasil dicatat, **then** kas bertambah dan piutang berkurang pada unit asal bon tanpa menambah nilai penjualan. (`REQ-F-FIN-005`, `REQ-F-FIN-015`, `REQ-NFR-CON-03`, `CON-06`)                                                                                                         |
| `AC-FIN-006` | **Given** Pemilik atau Kasir mencatat pengeluaran operasional, **when** jumlah, tanggal, unit usaha, dan keterangan dimasukkan, **then** pengeluaran tersimpan sebagai pergerakan kas keluar dan notifikasi dalam aplikasi dibuat; Kasir tidak dapat memakai fungsi keuangan terbatas lain. (`REQ-F-FIN-006`, `REQ-F-FIN-014`, `CON-10`)           |
| `AC-FIN-007` | **Given** Kasir mencoba mencatat penarikan rumah tangga, **when** permintaan mencapai backend, **then** backend menolak; Pemilik dapat mencatat jumlah, tanggal, dan unit asal. (`REQ-F-FIN-007`, `CON-10`)                                                                                                                                        |
| `AC-FIN-008` | **Given** pembelian persediaan, pengeluaran operasional, dan penarikan rumah tangga tercatat, **when** data kas ditampilkan, **then** ketiganya tetap memiliki jenis aktivitas berbeda dan tidak saling diklasifikasikan ulang. (`REQ-F-FIN-008`, `CON-06`)                                                                                        |
| `AC-FIN-009` | **Given** Pemilik mencatat transfer antarunit, **when** unit asal, unit tujuan, jumlah, tanggal, dan keterangan valid, **then** debit dan kredit bernilai sama dicatat sebagai satu transfer yang dapat ditelusuri; permintaan Kasir ditolak. (`REQ-F-FIN-009`, `REQ-NFR-CON-04`, `CON-03`, `CON-10`)                                              |
| `AC-FIN-010` | **Given** laporan gabungan menampilkan arus kas unit-unit, **when** transfer internal dihitung, **then** transfer hanya mengurangi saldo unit asal dan menambah saldo unit tujuan, tanpa dihitung sebagai pendapatan atau beban gabungan. (`REQ-F-FIN-010`, `REQ-NFR-CON-04`, `CON-06`)                                                            |
| `AC-FIN-011` | **Given** Pemilik mencatat selisih kas, **when** jumlah dan keterangan disimpan, **then** selisih memiliki jenis aktivitas tersendiri dan tidak otomatis menjadi pengeluaran operasional. (`REQ-F-FIN-011`)                                                                                                                                        |
| `AC-FIN-012` | **Given** Pemilik memeriksa ringkasan kas suatu unit dan rentang operasional, **when** ringkasan ditampilkan, **then** saldo sistem, penerimaan, pengeluaran, penarikan, transfer, dan selisih dapat dibedakan; Kasir tidak dapat membaca laporan keuangan lengkap. (`REQ-F-FIN-012`, `REQ-F-RPT-008`, `REQ-F-RPT-012`, `REQ-F-RPT-013`, `CON-10`) |
| `AC-FIN-013` | **Given** pergerakan kas tercatat, **when** detail atau audit ditinjau, **then** pengguna, waktu server, unit usaha, jenis aktivitas, dan referensi sumber tersedia. (`REQ-F-FIN-013`, `CON-12`)                                                                                                                                                   |
| `AC-FIN-014` | **Given** pengeluaran baru berhasil dicatat, **when** notifikasi diproses, **then** Pemilik menerima notifikasi dalam aplikasi yang merujuk pengeluaran tersebut. (`REQ-F-FIN-014`)                                                                                                                                                                |
| `AC-FIN-015` | **Given** penjualan dibuat sebagian atau seluruhnya sebagai bon, **when** penjualan disimpan sebelum pembayaran pelanggan, **then** bagian bon tidak menambah saldo kas; kas bertambah hanya saat pembayaran dicatat. (`REQ-F-FIN-015`, `CON-06`)                                                                                                  |

## Batas modul

- Pembukaan/penutupan, saldo fisik, dan perhitungan selisih saat penutupan dimiliki OPS; Pemilik dapat menutup kapan saja setelah rekap selesai dan ditinjau ([Decision Log #6](../../decision-log.md)). FIN menyediakan ledger dan ringkasan pergerakan yang dibutuhkan.
- Pembayaran kulakan mengikuti status pembelian di PUR: penerimaan menambah stok, tetapi kas berkurang hanya ketika pembayaran benar-benar dicatat.
- Pembayaran piutang dan alokasinya dimiliki CRD; pembayaran dialokasikan ke bon pilihan, lalu kelebihannya ke bon belum lunas tertua ([Decision Log #1](../../decision-log.md)).
- Notifikasi pengeluaran hanya ditampilkan di dalam aplikasi sesuai [Decision Log #7](../../decision-log.md).
- Koreksi historis tidak menghapus transaksi kas; koreksi harus beralasan, merujuk aktivitas asal, dan dapat diaudit.
