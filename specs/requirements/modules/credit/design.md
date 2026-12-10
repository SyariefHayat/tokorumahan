# Credit (CRD) — Design

> Rancangan teknis direktori pelanggan, piutang per transaksi bon, pembayaran, dan alokasi.

## Tanggung jawab dan batas modul

CRD mengelola identitas pelanggan, piutang yang dibuat dari penjualan bon, penerimaan pembayaran piutang, alokasi pembayaran ke satu atau beberapa piutang, serta riwayat saldo. Pembayaran harus merujuk piutang pelanggan yang sama. CRD tidak memiliki transaksi penjualan atau ledger kas.

| Kolaborator | Tanggung jawab yang dipakai CRD                                                                                                  |
| ----------- | -------------------------------------------------------------------------------------------------------------------------------- |
| AUTH / USR  | Aktor terautentikasi dan pemeriksaan hak akses Pemilik/Kasir.                                                                    |
| SAL         | Meminta pembentukan piutang setelah penjualan bon dikonfirmasi; menyediakan referensi pelanggan, penjualan, unit, dan nilai bon. |
| FIN         | Mencatat penerimaan kas untuk nilai pembayaran yang telah berhasil diproses, pada unit asal piutang yang dialokasikan.           |
| AUD         | Menyimpan jejak perubahan pelanggan dan aktivitas pembayaran penting.                                                            |
| RPT         | Membaca agregat saldo, pembayaran, dan daftar piutang melalui kontrak baca.                                                      |

SAL bergantung pada CRD untuk piutang, dan CRD bergantung pada FIN untuk penerimaan kas. CRD tidak memanggil SAL untuk membentuk transaksi penjualan. Interaksi mengikuti kontrak publik modul, tidak mengakses tabel modul lain secara langsung.

## Model data logis

| Entitas                          | Tanggung jawab dan aturan                                                                                                                                                                |
| -------------------------------- | ---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `customers`                      | Direktori bersama lintas unit usaha; nama wajib, nomor telepon dan alamat/keterangan opsional. Tidak membawa `business_unit_id`.                                                         |
| `receivables`                    | Satu record untuk bagian bon pada satu transaksi penjualan; merujuk pelanggan, penjualan sumber, unit usaha asal, nilai awal, dan waktu pencatatan.                                      |
| `receivable_payments`            | Penerimaan pembayaran per unit usaha asal piutang yang dibayar, aktor, waktu server, dan jumlah pembayaran. Bukan record penjualan.                                                      |
| `receivable_payment_allocations` | Rincian jumlah yang dialokasikan dari penerimaan pembayaran ke piutang tertentu pada unit yang sama. Jumlah alokasi per unit harus sama dengan penerimaan pembayaran pada unit tersebut. |

Uang disimpan sebagai Rupiah utuh (`BIGINT`). Piutang, pembayaran, alokasi, dan pergerakan kas wajib membawa `business_unit_id`. Constraint memastikan nilai positif, alokasi tidak melebihi sisa piutang, dan pembayaran hanya dialokasikan pada piutang milik pelanggan yang sama serta unit yang sama. Skema final dikelola melalui migration Flyway (`CON-14`).

Saldo piutang diturunkan dari nilai bon awal dikurangi jumlah alokasi pembayaran. Saldo tidak boleh negatif. Piutang yang lunas tetap tersimpan sebagai riwayat dan tidak dihapus.

## Alur pembentukan piutang

1. SAL mengirim permintaan internal CRD saat penjualan dengan bagian bon diproses.
2. CRD memvalidasi pelanggan, unit usaha, referensi penjualan, dan jumlah bon.
3. CRD membuat satu piutang untuk bagian bon pada penjualan tersebut; transaksi tanpa bagian bon tidak membuat piutang.
4. Perubahan penjualan, stok, pembayaran penjualan, dan piutang berada dalam transaksi atomik yang dikoordinasikan alur bisnis sesuai `CON-03`.
5. Piutang dapat ditampilkan bersama total dan riwayat pelanggan sebelum Kasir mengonfirmasi bon berikutnya.

## Alur pembayaran dan alokasi

1. Pemilik atau Kasir mencari pelanggan dan memilih piutang terbuka yang hendak dibayar.
2. Sistem menampilkan nilai awal, pembayaran terdahulu, dan saldo berjalan untuk piutang terpilih.
3. Pengguna memasukkan jumlah pembayaran. Tanggal jatuh tempo tidak diwajibkan.
4. CRD mengalokasikan nilai terlebih dahulu ke piutang yang dipilih. Bila masih ada kelebihan, CRD mengalokasikan sisanya ke piutang terbuka pelanggan yang paling lama, berurutan sampai jumlah pembayaran habis.
5. Setiap alokasi terikat pada piutang dan unit asalnya. Nilai alokasi tidak boleh melampaui saldo bon terkait.
6. CRD mencatat pembayaran dan seluruh alokasi secara atomik; jumlah alokasi per unit harus sama dengan penerimaan pembayaran per unit, dan jumlah seluruh penerimaan per unit harus sama dengan nilai yang disetor pelanggan. Validasi atau penyimpanan yang gagal tidak meninggalkan alokasi parsial.
7. Jika alokasi pembayaran menjangkau beberapa unit, CRD membagi penerimaan pembayaran menjadi catatan per unit asal piutang dan mengaitkannya dengan satu identitas perintah pembayaran. CRD meminta FIN mencatat kas per unit yang sama. Pembayaran tidak membuat penjualan baru.
8. Riwayat pembayaran dan alokasi tersedia untuk pemeriksaan. Koreksi tidak menghapus pembayaran lama, melainkan dicatat sebagai tindakan baru yang tertaut dan beralasan sesuai aturan lintas sistem.

Kebijakan pemilihan bon mengikuti [Decision Log #1](../../decision-log.md): bon yang dipilih dibayar lebih dahulu, kelebihan dialokasikan ke bon pelanggan belum lunas paling lama.

## Hak akses dan privasi

- Pemilik dan Kasir dapat mencari pelanggan, melihat informasi piutang operasional yang diperlukan, dan mencatat pembayaran sesuai SRS.
- Backend memeriksa peran pada setiap permintaan. Tampilan frontend bukan batas otorisasi (`CON-10`).
- Data pelanggan global dapat dipakai lintas unit; saldo piutang tetap difilter menurut unit usaha dan hak akses konteks.
- Riwayat pembayaran menyimpan aktor dan waktu server; data historis tidak dihapus (`CON-04`, `CON-12`).

## API dan edge cases

Ringkasan SDD mencakup `GET/POST /customers`, `GET/PATCH /customers/{id}`, `GET /receivables`, `GET /receivables/summary`, `GET /receivables/{id}`, dan `GET/POST /receivable-payments`. Rute rinci, skema request/response, peran, serta status HTTP harus mengikuti kontrak OpenAPI yang berlaku (`CON-07`); ringkasan ini bukan kontrak API alternatif.

| Kondisi                                            | Perilaku                                                                                                                                                         |
| -------------------------------------------------- | ---------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| Pembayaran tanpa pelanggan atau bon yang valid     | Tolak pembayaran tanpa membuat record parsial.                                                                                                                   |
| Pembayaran melebihi saldo bon terpilih             | Terapkan alokasi ke bon terpilih lalu ke bon terbuka pelanggan paling lama sesuai Decision Log #1.                                                               |
| Nilai pembayaran melebihi seluruh piutang terbuka  | Tolak kelebihan yang tidak dapat dialokasikan; jangan menciptakan saldo piutang negatif atau penerimaan tanpa alokasi.                                           |
| Alokasi merujuk pelanggan berbeda                  | Tolak seluruh pembayaran.                                                                                                                                        |
| Alokasi pembayaran melintasi unit usaha            | Buat catatan penerimaan pembayaran dan kas per unit asal bon yang menerima alokasi; satu perintah pembayaran menautkan seluruh catatan dalam satu proses atomik. |
| Retry permintaan yang sama                         | Hindari pembayaran ganda sesuai identitas perintah/idempotensi pada alur pemanggil (`CON-08`).                                                                   |
| Pembayaran dicatat bersamaan dengan penjualan baru | Simpan sebagai dua aktivitas terpisah; pembayaran tidak mengubah total penjualan.                                                                                |
| FIN gagal mencatat penerimaan                      | Batalkan transaksi pembayaran dan alokasi terkait agar hasil tetap atomik (`CON-03`).                                                                            |

## Integrasi laporan dan konsistensi

RPT membaca daftar dan saldo dari CRD, tetapi tidak menjadi sumber saldo. FIN mencatat penerimaan kas dari pembayaran. Semua efek yang bergantung pada satu pembayaran harus berhasil atau dibatalkan seluruhnya; riwayat yang telah tersimpan tidak dihapus. Referensi sumber pada FIN dan AUD menjaga pembayaran dapat ditelusuri kembali ke pelanggan, pembayaran, alokasi, piutang, dan unit asal.
