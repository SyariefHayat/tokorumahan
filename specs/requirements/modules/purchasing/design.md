# Purchasing (PUR) — Design

> Rancangan teknis pembelian/kulakan, rincian pembelian, dan koordinasi penerimaan barang.

## Tanggung jawab dan batas modul

PUR mencatat pembelian per unit usaha, rincian produk/satuan/harga, dan riwayat pembelian. PUR memvalidasi data melalui PRD, lalu meminta INV menerima barang. PUR tidak membuat atau mengubah saldo stok secara langsung, tidak memiliki batch, dan tidak mengakses tabel INV.

| Kolaborator | Tanggung jawab yang dipakai PUR                                                             |
| ----------- | ------------------------------------------------------------------------------------------- |
| AUTH / USR  | Identitas aktor dan otorisasi Pemilik pada setiap operasi tulis.                            |
| PRD         | Validasi produk, unit usaha, satuan dasar/alternatif, faktor konversi, serta harga katalog. |
| INV         | Menerima barang, membuat batch, menambah saldo, dan mencatat stock movement masuk.          |
| FIN         | Mencatat pengeluaran kas hanya ketika pembayaran pembelian benar-benar dilakukan.           |
| AUD         | Mencatat pembelian dan perubahan penting dengan aktor serta waktu.                          |
| RPT         | Membaca riwayat pembelian dan agregasi pembelian sesuai cakupan laporan.                    |

PUR bergantung pada PRD, INV, FIN, dan AUD melalui antarmuka publik. INV tidak memanggil PUR. Referensi foreign key lintas tabel tidak menjadi dependensi kode.

## Model data logis

| Entitas                | Tanggung jawab dan aturan                                                                                                                            |
| ---------------------- | ---------------------------------------------------------------------------------------------------------------------------------------------------- |
| `stock_purchases`      | Header pembelian per `business_unit_id`, tanggal, aktor, total, dan status pembayaran. Nilai uang berupa Rupiah utuh.                                |
| `stock_purchase_items` | Baris produk dengan kuantitas dan satuan pembelian, faktor konversi yang dipakai, harga modal, serta harga jual yang diminta untuk batch penerimaan. |

Setiap pembelian memiliki unit usaha yang valid. Produk dan satuan yang dipakai harus cocok dengan unit/katalog PRD. Nilai pembelian dicatat sebagai perolehan persediaan, bukan sebagai HPP. Schema final dan constraint dikelola dengan migration Flyway (`CON-14`).

## Alur pembelian dan penerimaan

1. Pemilik memilih unit usaha, tanggal, produk, kuantitas, satuan pembelian, harga modal, dan harga jual untuk batch baru.
2. PUR memeriksa aktor, unit usaha, produk dan satuan melalui kontrak PRD. Faktor konversi untuk beras 50 kg ke kilogram berasal dari definisi satuan produk.
3. PUR menyimpan header dan baris pembelian, lalu meminta INV menerima rincian barang dalam satuan dasar.
4. INV membuat batch dan stock movement masuk. Pembelian dan dampak penerimaan harus berhasil atau dibatalkan seluruhnya dalam satu transaksi (`CON-03`).
5. PUR menyimpan referensi penerimaan INV agar riwayat pembelian dapat ditelusuri ke stok yang terbentuk.
6. Jika pembelian belum dibayar, penerimaan tetap menambah stok tanpa mengurangi kas. Ketika pembayaran dilakukan, PUR/FIN mencatat dampak kas sesuai unit pembelian.

## Riwayat dan hak akses

- Riwayat pembelian per produk menyajikan tanggal, unit usaha, kuantitas, satuan, dan harga modal yang tercatat.
- Hanya Pemilik yang dapat membuat atau mengubah pencatatan pembelian. Kasir ditolak di backend (`CON-10`).
- Pembelian, penerimaan, dan perubahan penting menyimpan pelaku dan waktu server serta dapat ditelusuri melalui AUD (`CON-12`).
- Koreksi tidak menghapus histori pembelian/penerimaan; koreksi dilakukan sebagai catatan baru yang merujuk data asal sesuai aturan audit.

## Pembayaran kulakan

Pembelian dapat tercatat sebelum dibayar. Barang yang diterima menambah persediaan ketika INV memproses penerimaan; kas tidak berkurang sampai pembayaran benar-benar dicatat. FIN membukukan arus kas pada unit asal pembelian. Pembelian tetap dikategorikan sebagai perolehan persediaan dan HPP baru diakui ketika stok terjual (`CON-06`, Decision Log #9).

## API dan edge cases

Ringkasan SDD mencakup `GET/POST /stock-purchases`, `GET /stock-purchases/{id}`, serta pembacaan riwayat pembelian produk pada area katalog. Rute, skema request/response, otorisasi, dan status HTTP mengikuti kontrak OpenAPI (`CON-07`); dokumen ini bukan kontrak API alternatif.

| Kondisi                                                        | Perilaku                                                                                                                    |
| -------------------------------------------------------------- | --------------------------------------------------------------------------------------------------------------------------- |
| Unit usaha tidak dikenal atau produk bukan milik unit tersebut | Tolak pembelian sebelum menyimpan rincian atau meminta penerimaan stok.                                                     |
| Produk/satuan alternatif tidak valid                           | Tolak pembelian; konversi yang tidak terdaftar tidak dilakukan otomatis.                                                    |
| Faktor konversi nol atau negatif                               | Tolak baris pembelian dan jangan mengubah stok.                                                                             |
| Kasir mencatat pembelian                                       | Tolak di backend tanpa data pembelian atau penerimaan.                                                                      |
| INV gagal menerima satu atau lebih baris                       | Rollback pembelian dan penerimaan terkait agar tidak ada data parsial (`CON-03`).                                           |
| Pembelian belum dibayar                                        | Simpan status belum dibayar; jangan mengirim pengeluaran kas sebelum pembayaran dicatat.                                    |
| Harga modal berbeda dari penerimaan sebelumnya                 | Simpan nilai pada pembelian/batch baru; jangan mengubah batch atau histori lama.                                            |
| Retry perintah penerimaan                                      | Pemanggil mengirim identitas idempoten yang sama; hasil yang sudah diproses tidak membuat pembelian/batch ganda (`CON-08`). |

## Integrasi dan konsistensi

PUR bertanggung jawab atas informasi pembelian; INV menjadi sumber kebenaran batch dan saldo. Penerimaan tidak boleh hanya tersimpan di salah satu modul. FIN bertanggung jawab atas ledger kas, dan hanya mencatat pembayaran yang benar-benar terjadi. RPT membaca pembelian dan data keuangan terpisah agar pembelian, kas keluar, dan HPP tidak tercampur.
