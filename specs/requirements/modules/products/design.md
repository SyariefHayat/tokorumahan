# Product (PRD) — Design

> Rancangan teknis katalog produk, satuan, harga, dan batas data lintas modul.

## Tanggung jawab dan batas modul

PRD menyediakan katalog produk per unit usaha, detail dan status produk, satuan dasar/alternatif, harga produk, serta riwayat perubahan harga. PRD tidak memiliki kategori, stok, batch, pembelian, atau transaksi penjualan.

| Kolaborator | Tanggung jawab yang dipakai PRD                                                                      |
| ----------- | ---------------------------------------------------------------------------------------------------- |
| MST         | Validasi unit usaha dan kategori aktif pada unit yang sama.                                          |
| AUTH / USR  | Identitas aktor dan pemeriksaan peran Pemilik/Kasir.                                                 |
| INV / PUR   | Konsumsi produk, satuan, batas stok minimum, serta pencatatan harga dan satuan pada batch/pembelian. |
| SAL         | Pencarian katalog aktif dan representasi harga jual yang aman untuk Kasir.                           |
| AUD         | Pencatatan perubahan penting produk dan harga.                                                       |

Dependensi mengikuti batas modul publik. PRD tidak membaca atau mengubah tabel milik modul lain secara langsung.

## Model data logis

| Entitas                 | Tanggung jawab dan aturan                                                                                                                                                    |
| ----------------------- | ---------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `products`              | Identitas produk, `business_unit_id`, kategori, nama, kode/barcode opsional, satuan dasar, batas stok minimum, status aktif, dan nilai harga produk yang diperlukan katalog. |
| `product_units`         | Satuan pembelian alternatif per produk, satuan dasar tujuan, faktor konversi positif, dan status penggunaannya.                                                              |
| `product_price_history` | Riwayat append-only perubahan harga modal/harga jual, nilai sebelum/sesudah, aktor, waktu, serta referensi produk.                                                           |

Harga disimpan sebagai Rupiah utuh (`BIGINT`). Faktor konversi disimpan secara eksplisit agar pembelian dapat dikonversi ke satuan dasar secara konsisten. Constraint dan migration final tetap menjadi tanggung jawab skema bersama melalui Flyway (`CON-14`).

Kode dan nama yang digunakan sebagai identifikasi harus unik dalam konteks unit usaha. Barcode opsional mengikuti aturan identifikasi yang sama bila digunakan. Validasi aplikasi memberi pesan yang jelas, dan constraint database menegakkan keunikan yang dapat ditegakkan tanpa mengabaikan produk nonaktif yang masih dirujuk historis.

## Harga dan riwayat

- Perubahan harga modal atau harga jual hanya dapat dilakukan Pemilik.
- Setiap perubahan harga menyimpan nilai sebelum/sesudah, pelaku, dan waktu UTC, serta menghasilkan catatan AUD.
- Riwayat harga tidak dihapus atau ditulis ulang. Koreksi dilakukan sebagai perubahan baru yang dapat ditelusuri.
- Nilai harga pada produk membantu pengelolaan katalog, tetapi INV menyimpan harga modal dan harga jual yang berlaku pada setiap batch penerimaan. Penjualan mengambil harga dan HPP dari batch yang benar-benar dikeluarkan; perubahan harga produk tidak mengubah batch lama atau transaksi historis (`CON-05`, Decision Log #5).
- Respons untuk Kasir hanya menyertakan informasi yang diperlukan untuk menjual; harga modal dan data laba tidak diberikan (`CON-10`).

## Satuan dan konversi

Satuan dasar produk menjadi satuan pencatatan kuantitas persediaan. Satuan pembelian alternatif menyimpan faktor konversi ke satuan dasar. Untuk data awal yang diputuskan, satu karung beras bernilai 50 kg dan stok bertambah sesuai jumlah kilogram hasil konversi (Decision Log #4). PUR memakai faktor tersebut saat mencatat pembelian dan meminta INV menerima stok; PRD menyediakan definisi satuannya dan tidak menghitung saldo stok.

Sistem tidak menggeneralisasi konversi antarsatuan yang belum disepakati. Penambahan produk lain yang memerlukan konversi menunggu keputusan bisnis dan data konfigurasi yang sesuai.

## Alur pengelolaan produk

1. Pemilik memilih unit usaha dan kategori yang tersedia pada unit itu.
2. Backend memvalidasi unit melalui MST serta memastikan kategori aktif berasal dari unit yang sama.
3. Backend memvalidasi atribut produk, nama/kode/barcode identifikasi, satuan dasar, faktor konversi, batas stok, dan harga.
4. Produk disimpan aktif. Perubahan penting menghasilkan catatan AUD dengan aktor dan waktu.
5. Untuk perubahan harga, PRD menambah rekaman riwayat dengan nilai sebelum/sesudah dalam transaksi yang sama dengan perubahan produk.
6. SAL meminta katalog produk aktif sesuai unit. Representasi Kasir memuat harga jual untuk transaksi tetapi tidak mengandung harga modal.
7. PUR/INV menggunakan ID produk dan satuan melalui kontrak publik, lalu menyimpan harga aktual pada catatan pembelian atau batch yang dimiliki modul tersebut.

## Hak akses dan privasi

- Pemilik dapat membuat dan memperbarui produk, mengubah harga, mengatur satuan, serta menonaktifkan produk.
- Pemilik dan Kasir dapat membaca katalog yang dibutuhkan, dengan respons berbeda sesuai hak akses.
- Backend memeriksa peran pada setiap operasi tulis; pembatasan UI saja tidak cukup (`CON-10`).
- Kasir tidak menerima harga modal, riwayat harga modal, atau data laba.
- Perubahan yang relevan diaudit melalui AUD (`CON-12`).

## API dan edge cases

Endpoint yang diringkas SDD meliputi `GET/POST /products`, `GET/PATCH /products/{id}`, `GET/POST /products/{id}/units`, `GET /products/{id}/price-history`, serta pembacaan batch dan riwayat pembelian melalui batas modul terkait. Jalur, skema, peran, dan status HTTP harus mengikuti kontrak OpenAPI yang berlaku (`CON-07`); dokumen ini tidak mendefinisikan kontrak alternatif.

| Kondisi                                                     | Perilaku                                                                      |
| ----------------------------------------------------------- | ----------------------------------------------------------------------------- |
| Unit usaha tidak dikenal atau tidak diizinkan               | Tolak operasi dan jangan membuat produk tanpa unit yang valid.                |
| Kategori tidak aktif atau berasal dari unit lain            | Tolak pembuatan/perubahan produk.                                             |
| Nama/kode/barcode identifikasi duplikat pada unit yang sama | Tolak operasi dengan kesalahan validasi yang dapat dipahami.                  |
| Kasir mengubah produk atau harga                            | Tolak di backend tanpa perubahan data.                                        |
| Faktor konversi nol atau negatif                            | Tolak satuan alternatif.                                                      |
| Produk tidak aktif dicari untuk transaksi baru              | Jangan tawarkan sebagai produk yang dapat dijual; histori tetap dapat dibaca. |
| Produk historis diminta dihapus                             | Tolak penghapusan permanen; gunakan penonaktifan.                             |
| Harga katalog berubah setelah batch diterima                | Pertahankan harga batch lama dan harga pada transaksi historis.               |
| Respons katalog untuk Kasir                                 | Jangan sertakan harga modal atau laba.                                        |

## Konsistensi dan integrasi

Pembuatan/perubahan produk dan pencatatan harga yang terkait harus atomik. Pencatatan AUD untuk perubahan penting harus konsisten dengan perubahan sumber. Produk selalu terikat ke unit yang stabil; perubahan nama tampilan unit melalui SET tidak mengganti ID unit. PRD menyediakan metadata, sedangkan PUR/INV dan SAL tetap memvalidasi referensi produk/unit saat menerima operasi mereka.
