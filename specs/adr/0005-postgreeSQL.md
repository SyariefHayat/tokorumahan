# ADR-0005: PostgreSQL sebagai Database Utama

## Status

Diterima — 2026-12-09

## Konteks

- Keputusan pemilihan DBMS ini dirinci pada SDD AD-04.
- Sistem membutuhkan database relasional yang mampu menjaga integritas dan konsistensi data pada proses penjualan, persediaan, dan piutang (CON-03, CON-05).
- Sistem membutuhkan dukungan transaksi atomik, relasi antartabel, serta query kompleks untuk kebutuhan operasional dan pelaporan.

## Keputusan

- Menggunakan **PostgreSQL** sebagai DBMS utama.
- Memanfaatkan transaksi ACID dan constraint untuk menjaga konsistensi serta integritas data.
- Menggunakan foreign key untuk menjaga hubungan antarentitas.
- Mengelola perubahan skema database menggunakan migration.

## Konsekuensi

- (+) Mendukung transaksi kompleks dengan konsistensi data yang kuat.
- (+) Menyediakan fitur relasional dan indexing untuk kebutuhan operasional serta pelaporan.
- (+) Bersifat open-source dan memiliki ekosistem yang matang.
- (−) Membutuhkan pengelolaan konfigurasi dan pemeliharaan database.
- (−) Optimasi query dan indexing perlu diperhatikan seiring pertumbuhan data.
