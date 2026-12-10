# Credit (CRD) — Requirements

> Kebutuhan pelanggan, piutang bon, pembayaran, dan alokasi pelunasan. Aturan lintas modul mengikuti Constitution.

## Cakupan dan aktor

CRD mengelola direktori pelanggan bersama lintas unit usaha, piutang yang timbul dari bagian bon suatu penjualan, pembayaran piutang, dan alokasi pembayaran ke bon. Pemilik dan Kasir dapat mencari pelanggan, melihat piutang yang diperlukan, serta mencatat pembayaran sesuai hak akses. CRD tidak membuat penjualan ketika pembayaran bon diterima.

Pelanggan adalah data global; piutang dan pembayaran operasional tetap terikat pada unit usaha asal bon. SAL membuat piutang ketika penjualan bon dikonfirmasi. FIN mencatat penerimaan kas untuk pembayaran yang dialokasikan. RPT membaca ringkasan lintas modul.

## Kebutuhan fungsional

| ID              | Pernyataan kebutuhan                                                                                                                                           | Prioritas |
| --------------- | -------------------------------------------------------------------------------------------------------------------------------------------------------------- | --------- |
| `REQ-F-CRD-001` | Sistem **HARUS** menyediakan data pelanggan bon yang sekurang-kurangnya memuat nama pelanggan dan dapat memuat nomor telepon serta alamat/keterangan tambahan. | Wajib     |
| `REQ-F-CRD-002` | Sistem **HARUS** mengizinkan Kasir mencari pelanggan bon sebelum menambahkan bon baru.                                                                         | Wajib     |
| `REQ-F-CRD-003` | Sistem **HARUS** menampilkan total piutang dan riwayat bon pelanggan sebelum Kasir menyelesaikan transaksi bon baru.                                           | Wajib     |
| `REQ-F-CRD-004` | Sistem **HARUS** mengizinkan satu pelanggan memiliki lebih dari satu transaksi bon yang belum lunas.                                                           | Wajib     |
| `REQ-F-CRD-005` | Sistem **HARUS** menyimpan transaksi bon per transaksi penjualan, bukan menggabungkan seluruh bon menjadi satu catatan tanpa rincian.                          | Wajib     |
| `REQ-F-CRD-006` | Sistem **HARUS** menghitung sisa bon secara otomatis setelah pembayaran sebagian atau pelunasan.                                                               | Wajib     |
| `REQ-F-CRD-007` | Sistem **HARUS** mengizinkan pelanggan membayar bon sebagian maupun lunas tanpa mewajibkan tanggal jatuh tempo tetap.                                          | Wajib     |
| `REQ-F-CRD-008` | Sistem **HARUS** mencatat pembayaran bon sebagai penerimaan piutang dan bukan sebagai penjualan baru.                                                          | Wajib     |
| `REQ-F-CRD-009` | Sistem **HARUS** mengizinkan pembayaran bon lama dicatat terpisah dari transaksi pembelian baru yang dilakukan pelanggan pada kunjungan yang sama.             | Wajib     |
| `REQ-F-CRD-010` | Sistem **HARUS** menampilkan daftar piutang keseluruhan dan daftar piutang per pelanggan untuk unit usaha terkait.                                             | Wajib     |
| `REQ-F-CRD-011` | Sistem **HARUS** mengikat bon ke unit usaha asal sehingga pembayaran bon masuk ke kas unit usaha yang benar.                                                   | Wajib     |
| `REQ-F-CRD-012` | Sistem **HARUS** menyediakan riwayat perubahan saldo piutang dan pembayaran yang dapat ditelusuri.                                                             | Wajib     |

## Kebutuhan lintas modul

| ID                                                 | Dampak pada CRD                                                                                                                          |
| -------------------------------------------------- | ---------------------------------------------------------------------------------------------------------------------------------------- |
| `REQ-F-SAL-009`, `REQ-F-SAL-013`                   | Bagian bon dari penjualan membuat piutang pelanggan dan mengurangi stok melalui proses SAL/INV; bagian bon belum menjadi penerimaan kas. |
| `REQ-F-FIN-005`, `REQ-F-FIN-015`, `REQ-NFR-CON-03` | Pembayaran piutang menambah kas unit asal piutang, mengurangi saldo piutang, dan tidak menambah penjualan.                               |
| `REQ-F-RPT-003`, `REQ-F-RPT-007`                   | RPT membedakan penjualan dari penerimaan pembayaran piutang serta menyajikan daftar pelanggan dan saldo bon.                             |
| `REQ-NFR-CON-01`, `CON-02`                         | Setiap piutang terikat pada unit usaha asal; direktori pelanggan bersama boleh bersifat global.                                          |
| `CON-03`, `CON-04`, `CON-06`, `CON-12`             | Pembayaran dan alokasi konsisten secara atomik; riwayat tidak dihapus; pembayaran bukan penjualan; aktivitas penting dapat diaudit.      |

## Acceptance Criteria

| ID           | Kriteria penerimaan                                                                                                                                                                                                                                                                                                                                                      |
| ------------ | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------ |
| `AC-CRD-001` | **Given** pengguna membuat atau mencari pelanggan bon, **when** nama diberikan dan detail tambahan tersedia, **then** data pelanggan dapat disimpan dan ditemukan lintas unit tanpa menduplikasi direktori per unit. (`REQ-F-CRD-001`, `CON-02`)                                                                                                                         |
| `AC-CRD-002` | **Given** Kasir menyiapkan transaksi bon, **when** ia mencari pelanggan, **then** backend mengembalikan pelanggan yang cocok untuk dipilih sebelum bagian bon disimpan. (`REQ-F-CRD-002`, `CON-10`)                                                                                                                                                                      |
| `AC-CRD-003` | **Given** pelanggan dipilih untuk transaksi bon baru, **when** Kasir meninjau transaksi sebelum konfirmasi, **then** sistem menampilkan total piutang dan riwayat bon pelanggan dalam konteks unit yang dipilih. (`REQ-F-CRD-003`, `CON-02`)                                                                                                                             |
| `AC-CRD-004` | **Given** pelanggan memiliki satu bon yang belum lunas, **when** penjualan bon baru dikonfirmasi, **then** piutang baru dibuat sebagai record terpisah dan pelanggan dapat memiliki beberapa bon terbuka. (`REQ-F-CRD-004`, `REQ-F-CRD-005`, `CON-03`)                                                                                                                   |
| `AC-CRD-005` | **Given** penjualan berisi bagian bon, **when** SAL mengonfirmasi penjualan, **then** CRD menyimpan piutang terpisah yang merujuk penjualan, pelanggan, dan unit usaha asal; nilai piutang sama dengan bagian bon. (`REQ-F-CRD-005`, `REQ-F-CRD-011`, `CON-02`, `CON-03`)                                                                                                |
| `AC-CRD-006` | **Given** suatu bon menerima pembayaran sebagian atau lunas, **when** pembayaran berhasil dialokasikan, **then** sisa piutang dihitung dari nilai asal dikurangi total alokasi dan tidak pernah negatif. (`REQ-F-CRD-006`, `CON-03`)                                                                                                                                     |
| `AC-CRD-007` | **Given** pelanggan membayar sebagian atau seluruh bon, **when** pembayaran dicatat, **then** sistem menerima kedua bentuk pembayaran tanpa mensyaratkan tanggal jatuh tempo tetap. (`REQ-F-CRD-007`)                                                                                                                                                                    |
| `AC-CRD-008` | **Given** pembayaran bon berhasil dicatat, **when** laporan penjualan dan kas diperbarui, **then** pembayaran mengurangi piutang dan menambah kas unit asal tanpa membuat penjualan baru atau menambah total penjualan. (`REQ-F-CRD-008`, `REQ-F-FIN-005`, `REQ-NFR-CON-03`, `CON-06`)                                                                                   |
| `AC-CRD-009` | **Given** pelanggan melunasi bon saat membeli barang lagi, **when** kedua aktivitas dicatat, **then** pembayaran piutang dan penjualan baru tersimpan sebagai aktivitas terpisah dengan dampak kas masing-masing. (`REQ-F-CRD-009`, `CON-06`)                                                                                                                            |
| `AC-CRD-010` | **Given** Pemilik atau Kasir melihat daftar bon, **when** unit usaha atau pelanggan dipilih, **then** sistem dapat menampilkan seluruh piutang unit tersebut dan rincian piutang per pelanggan tanpa mencampur unit lain. (`REQ-F-CRD-010`, `CON-02`)                                                                                                                    |
| `AC-CRD-011` | **Given** pembayaran dialokasikan pada bon pelanggan, **when** pembayaran disimpan, **then** penerimaan kas dicatat pada unit usaha asal masing-masing bon yang menerima alokasi; pembayaran lintas unit direkam sebagai dampak kas terpisah per unit dalam satu proses atomik. (`REQ-F-CRD-011`, `REQ-F-FIN-005`, `CON-02`, `CON-03`)                                   |
| `AC-CRD-012` | **Given** saldo piutang berubah akibat pembayaran, **when** riwayat ditinjau, **then** nilai awal, pembayaran, alokasi, saldo tersisa, waktu, pelaku, dan referensi bon dapat ditelusuri tanpa mengubah catatan terdahulu. (`REQ-F-CRD-012`, `CON-04`, `CON-12`)                                                                                                         |
| `AC-CRD-013` | **Given** pelanggan mempunyai beberapa bon belum lunas, **when** pembayaran dicatat, **then** pembayaran dialokasikan lebih dahulu ke bon yang dipilih; kelebihan pembayaran dialokasikan ke bon belum lunas pelanggan yang paling lama, termasuk lintas unit usaha. Alokasi tidak boleh melebihi saldo tiap bon. (`REQ-F-CRD-006`, `CON-02`, `CON-03`, Decision Log #1) |

## Aturan yang telah diputuskan

- Pembayaran bon merupakan aktivitas terpisah dari penjualan barang, termasuk bila keduanya terjadi pada kunjungan yang sama.
- Pengguna memilih bon yang dibayar terlebih dahulu. Jika nilai pembayaran melebihi sisa bon itu, kelebihannya dialokasikan ke bon pelanggan yang belum lunas paling lama ([Decision Log #1](../../decision-log.md)).
- Piutang disimpan per transaksi penjualan dan mempertahankan unit usaha asal; pembayaran dialirkan ke kas unit asal bon yang menerima alokasi.
- Pelanggan tidak diwajibkan memiliki tanggal jatuh tempo tetap.

## Batas modul

- SAL memiliki penjualan dan meminta CRD membentuk piutang untuk bagian bon.
- CRD memiliki pelanggan, piutang, pembayaran, dan alokasi pembayaran.
- FIN memiliki ledger kas; CRD meminta FIN mencatat penerimaan untuk pembayaran yang berhasil.
- RPT memiliki agregasi laporan, bukan saldo sumber piutang.
- Direktori pelanggan bersifat global; relasi piutang, pembayaran, dan kas tetap terikat unit usaha.
