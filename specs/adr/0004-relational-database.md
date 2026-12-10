# ADR-0004: Relational Database (SQL)

## Status

Diterima — 2026-12-09

## Konteks

Keputusan ini mendasari SDD AD-04. Sistem memiliki hubungan data yang saling berkaitan, terutama pada proses penjualan, persediaan, dan piutang. Konsistensi data harus dijaga ketika beberapa perubahan terjadi dalam satu transaksi (CON-03, CON-05).

## Keputusan

- Menggunakan **Relational Database (SQL)** sebagai database utama.
- Menggunakan relasi antartabel dan foreign key untuk menjaga integritas data.
- Memanfaatkan transaksi database untuk memastikan operasi bisnis berjalan secara atomik.
- Menggunakan migration untuk mengelola perubahan skema database secara terstruktur.

## Konsekuensi

- (+) Integritas dan konsistensi data lebih terjamin.
- (+) Mendukung transaksi kompleks yang melibatkan beberapa entitas.
- (+) Mendukung query relasional untuk kebutuhan laporan.
- (−) Perubahan struktur data perlu dikelola melalui migration.
- (−) Desain skema dan relasi perlu direncanakan dengan baik.
