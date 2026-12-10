# Master (MST) — Design

> Rancangan identitas unit usaha, kategori per unit, serta batas data master bersama.

## Tanggung jawab dan batas modul

MST menyediakan pilihan unit usaha dan kategori produk yang dipakai modul lain. MST tidak mengelola data produk atau transaksi. Pengelolaan nilai tampilan identitas unit (nama, alamat, dan nomor kontak) dilakukan melalui Settings, sedangkan ID unit dipertahankan sebagai referensi stabil.

| Entitas/kapabilitas | Tanggung jawab                                                                                                            |
| ------------------- | ------------------------------------------------------------------------------------------------------------------------- |
| Unit usaha          | Menyediakan identitas tetap untuk Sembako, Air Galon, dan LPG. Menjadi referensi unit bagi kategori dan data operasional. |
| Kategori            | Menyimpan kategori produk yang terikat pada satu unit; Pemilik mengelola kategori aktif/nonaktif.                         |
| Validasi unit       | Memastikan modul pemanggil memakai unit yang ada dan tidak mencampur referensi antarunit.                                 |

## Model data logis

| Entitas          | Relasi dan aturan                                                                                            |
| ---------------- | ------------------------------------------------------------------------------------------------------------ |
| `business_units` | Satu record untuk tiap unit usaha awal. ID tetap; nilai identitas tampilan dapat dikelola melalui Settings.  |
| `categories`     | Tiap kategori terhubung ke satu `business_unit_id`. Produk hanya dapat memakai kategori dari unit yang sama. |

Kategori, produk, dan data operasional yang dimiliki unit membawa `business_unit_id`. Data bersama yang benar-benar global tidak diberi `business_unit_id`; cakupannya harus dinyatakan jelas (`CON-02`). Constraint database harus membantu mencegah penggunaan kategori lintas unit.

## Data awal

| Kode unit | Nama tampilan awal |
| --------- | ------------------ |
| `SEMBAKO` | Toko Sembako       |
| `GALON`   | Air Galon          |
| `LPG`     | LPG 3 kg           |

Identitas teknis tidak berubah ketika Pemilik mengganti nama tampilan unit. Unit tidak dapat dibuat atau dihapus melalui alur operasional yang tercakup di sini.

## Alur kategori

1. Pemilik memilih unit usaha yang valid.
2. Saat membaca kategori, sistem mengembalikan kategori untuk unit terpilih; kategori nonaktif tidak ditawarkan untuk produk baru.
3. Saat kategori dibuat, diperbarui, atau dinonaktifkan, backend memeriksa peran Pemilik dan mempertahankan hubungan kategorinya dengan unit asal.
4. PRD menerima referensi kategori dan unit. Backend menolak kombinasi jika keduanya berbeda atau unit tidak aktif/valid.
5. Perubahan kategori penting dicatat melalui AUD dengan aktor dan waktu.

Modul Sales dapat meminta daftar unit dan kategori yang sesuai konteks untuk pencarian. Keputusan unit pada transaksi selanjutnya dimiliki Sales dan setiap modul operasional yang menerima perintah tetap memvalidasi referensinya di backend.

## Hak akses dan privasi

- Backend menyediakan daftar unit dan kategori yang diperlukan untuk tugas Pemilik/Kasir.
- Hanya Pemilik yang dapat membuat, memperbarui, atau menonaktifkan kategori. Pemeriksaan dilakukan di backend, bukan hanya dengan menyembunyikan kontrol UI (`CON-10`).
- Perubahan data master yang penting mencatat aktor dan waktu melalui AUD (`CON-12`).
- Respons kategori dibatasi pada unit yang diminta agar data master tidak mencampur konteks unit.

## API dan edge cases

Operasi master yang diperlukan adalah membaca daftar unit, memperbarui identitas melalui Settings, serta membaca/membuat/memperbarui/menonaktifkan kategori. Jalur, bentuk request/response, dan metadata peran harus mengikuti kontrak OpenAPI yang berlaku; desain ini tidak menetapkan kontrak alternatif.

| Kondisi                                     | Perilaku                                                                     |
| ------------------------------------------- | ---------------------------------------------------------------------------- |
| Unit usaha tidak dikenal                    | Tolak operasi yang mensyaratkan unit; jangan membuat data tanpa unit.        |
| Kategori tidak berasal dari unit terpilih   | Tolak pemakaian kategori tersebut.                                           |
| Kategori nonaktif dipakai untuk produk baru | Tolak; produk historis yang telah merujuk kategori tetap dapat ditelusuri.   |
| Kasir mencoba menulis kategori              | Tolak di backend dan jangan mengubah data.                                   |
| Nama tampilan unit berubah                  | Pertahankan ID unit dan seluruh referensi transaksi, stok, kas, dan laporan. |

## Integrasi lintas modul

- Settings mengubah identitas tampilan unit tanpa mengganti ID unit.
- PRD mengelola produk dan memeriksa hubungan produk-kategori-unit.
- SAL memakai pilihan unit saat memulai transaksi; SYNC dan modul domain memvalidasi ulang identitas unit saat menerima perintah.
- FIN, INV, CRD, OPS, dan RPT menggunakan unit sebagai batas kepemilikan data mereka; MST tidak menggabungkan atau memindahkan data operasional.
