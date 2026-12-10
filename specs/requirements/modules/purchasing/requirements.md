# Purchasing (PUR) — Requirements

> Kebutuhan pencatatan pembelian/kulakan dan penerimaan barang. ID kebutuhan tetap mengikuti SRS, yang mengelompokkan kebutuhan persediaan di bawah `REQ-F-INV-*`.

## Cakupan dan aktor

PUR mencatat pembelian/kulakan beserta rincian barang, harga modal, status pembayaran, dan riwayat pembelian. Pemilik melakukan pembelian. PUR meminta INV menerima barang dan membentuk stok; PUR tidak memiliki batch atau saldo stok. Pemilik dan Kasir dapat melihat produk/stok sesuai hak akses, tetapi operasi pembelian hanya untuk Pemilik.

Harga dan satuan produk disediakan PRD. Penerimaan barang dan stock movement dimiliki INV. Pembayaran pembelian yang benar-benar dibayar dicatat melalui FIN. PUR tidak memperlakukan nilai pembelian sebagai HPP sampai barang terjual.

## Kebutuhan fungsional

| ID SRS          | Pernyataan kebutuhan                                                                                                                         | Prioritas |
| --------------- | -------------------------------------------------------------------------------------------------------------------------------------------- | --------- |
| `REQ-F-INV-002` | Sistem **HARUS** mengizinkan Pemilik mencatat pembelian/kulakan yang memuat tanggal, produk, kuantitas, satuan, harga modal, dan unit usaha. | Wajib     |
| `REQ-F-INV-003` | Sistem **HARUS** menambah stok ketika pembelian/kulakan disimpan dan mencatat pergerakan stok masuk.                                         | Wajib     |
| `REQ-F-INV-014` | Sistem **HARUS** menyediakan riwayat pembelian dan riwayat perubahan harga modal per produk.                                                 | Wajib     |

## Kebutuhan lintas modul

| ID                               | Dampak pada PUR                                                                                                                                                    |
| -------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------ |
| `REQ-F-PRD-005`, `REQ-F-PRD-006` | Satuan pembelian alternatif dikonversi ke satuan dasar menggunakan faktor konversi produk; data beras 50 kg ke kilogram mengikuti keputusan yang telah ditetapkan. |
| `REQ-F-INV-004`, `REQ-F-INV-006` | INV membuat batch penerimaan dengan harga modal dan harga jual saat penerimaan, tanpa mengubah batch lama.                                                         |
| `REQ-F-INV-015`                  | Hanya Pemilik yang dapat mencatat atau mengubah pembelian dan harga kulakan; pemeriksaan dilakukan backend.                                                        |
| `REQ-F-FIN-008`                  | Pembelian persediaan dibedakan dari pengeluaran operasional dan penarikan rumah tangga.                                                                            |
| `REQ-NFR-CON-01`, `CON-02`       | Pembelian dan penerimaan stok terikat pada unit usaha yang sama.                                                                                                   |
| `CON-03`, `CON-06`, `CON-14`     | Pembelian dan penerimaan stok terkait konsisten; pembelian bukan HPP; perubahan skema dikelola melalui Flyway.                                                     |

## Acceptance Criteria

| ID           | Kriteria penerimaan                                                                                                                                                                                                                                                                                                                                                              |
| ------------ | -------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `AC-PUR-001` | **Given** Pemilik mencatat pembelian, **when** tanggal, produk, kuantitas, satuan, harga modal, dan unit usaha valid dimasukkan, **then** pembelian dan rinciannya tersimpan dengan seluruh nilai tersebut. (`REQ-F-INV-002`, `CON-02`)                                                                                                                                          |
| `AC-PUR-002` | **Given** rincian pembelian menggunakan satuan alternatif yang valid, **when** barang diterima, **then** PUR memakai faktor konversi PRD dan meminta INV menambah kuantitas dalam satuan dasar serta mencatat pergerakan masuk. Produk/unit tidak cocok atau konversi tidak valid ditolak tanpa perubahan parsial. (`REQ-F-INV-002`, `REQ-F-INV-003`, `REQ-F-PRD-005`, `CON-03`) |
| `AC-PUR-003` | **Given** produk memiliki pembelian atau perubahan harga modal pada penerimaan, **when** Pemilik melihat riwayat produk, **then** tanggal, kuantitas, satuan, dan harga modal pembelian dapat ditelusuri. (`REQ-F-INV-014`)                                                                                                                                                      |
| `AC-PUR-004` | **Given** pembelian dicatat sebelum dibayar, **when** barang diterima, **then** stok bertambah tetapi kas tidak berkurang; kas unit berkurang hanya saat pembayaran pembelian benar-benar dicatat melalui FIN. Pembelian tetap dibedakan dari HPP. (`CON-03`, `CON-06`, Decision Log #9)                                                                                         |
| `AC-PUR-005` | **Given** Kasir mencoba mencatat atau mengubah pembelian/kulakan, **when** permintaan mencapai backend, **then** backend menolaknya tanpa perubahan; Pemilik dapat menjalankan operasi tersebut. (`REQ-F-INV-015`, `CON-10`)                                                                                                                                                     |
| `AC-PUR-006` | **Given** satu penerimaan pembelian berhasil, **when** INV membuat batch, **then** batch mencatat produk, unit, kuantitas dasar, harga modal, harga jual batch, dan waktu penerimaan; kegagalan pada salah satu bagian membatalkan operasi terkait. (`REQ-F-INV-003`, `REQ-F-INV-004`, `CON-03`, `CON-05`)                                                                       |

## Aturan yang telah diputuskan

- Pembelian persediaan boleh dicatat belum dibayar. Stok bertambah saat barang diterima; kas unit berkurang hanya ketika pembayaran benar-benar dicatat ([Decision Log #9](../../decision-log.md)).
- Konversi pembelian mengikuti satuan alternatif produk di PRD; untuk data awal, hanya beras satu karung 50 kg ke kilogram yang dikonversi ([Decision Log #4](../../decision-log.md)).
- Harga modal dan harga jual pada penerimaan disimpan pada batch yang dibuat INV. Batch lama mempertahankan nilai asalnya ([Decision Log #5](../../decision-log.md)).
- Pembelian persediaan tidak langsung dihitung sebagai beban HPP (`CON-06`).

## Batas modul

- PUR memiliki header pembelian, rincian pembelian, serta status/riwayat pembayarannya.
- PRD memiliki produk dan definisi satuan; PUR tidak mengubah harga produk secara langsung.
- INV memiliki batch, saldo stok, dan stock movement. PUR menggunakan antarmuka penerimaan INV; INV tidak bergantung pada PUR.
- FIN memiliki ledger kas dan mencatat dampak pembayaran pembelian yang benar-benar dilakukan.
