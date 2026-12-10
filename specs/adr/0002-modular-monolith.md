# ADR-0002: Modular Monolith

## Status

Diterima — 2026-12-09

## Konteks

- Skala usaha keluarga cukup dilayani satu backend dan satu database; microservices tidak diperlukan (SDD AD-01).
- Penjualan, stok, dan piutang memiliki aturan bisnis kompleks yang harus konsisten dan mudah diuji (CON-03, CON-05).

## Keputusan

- Backend berupa modular monolith: satu deployment, modul per kapabilitas bisnis, antarmodul hanya lewat interface publik (mis. `InventoryApi`).
- Agregat inti `Sale`, `StockBatch`, dan `Receivable` memakai hexagonal (ports and adapters: `domain`, `application`, `adapters`, `infrastructure`) dengan domain murni tanpa Spring/JPA. Modul CRUD sederhana boleh lebih ringkas.

## Konsekuensi

- (+) Aturan bisnis inti dapat diuji tanpa database atau framework; modul dapat dipisah kelak bila skala menuntut.
- (−) Lebih banyak kelas (port, adapter, mapper) pada agregat inti; batas modul perlu dijaga dengan pengujian dependensi otomatis.
