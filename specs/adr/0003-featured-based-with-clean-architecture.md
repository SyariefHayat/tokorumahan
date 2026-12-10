# ADR-0003: Feature-Based Architecture dengan Clean Architecture

## Status

Diterima — 2026-12-09

## Konteks

- Frontend dan backend memiliki kapabilitas bisnis yang beragam sehingga kode perlu dikelompokkan berdasarkan fitur atau modul.
- Aturan bisnis backend perlu dipisahkan dari framework, database, dan detail teknis agar mudah diuji dan dipelihara (CON-03, CON-15).

## Keputusan

- Frontend dan backend menggunakan **Feature-Based Architecture**: kode dikelompokkan berdasarkan fitur atau kapabilitas bisnis, bukan berdasarkan jenis file secara global.
- Backend menerapkan **Clean Architecture** di dalam setiap modul dengan empat layer: `domain/`, `application/`, `adapters/`, dan `infrastructure/`.
- Arah dependensi backend mengarah ke dalam; domain tidak bergantung pada framework maupun infrastruktur.
- Frontend mengelompokkan komponen, hooks, dan logika spesifik fitur di dalam `features/`. Kode yang digunakan lintas fitur ditempatkan pada direktori bersama.
- Fitur atau modul CRUD sederhana boleh menggunakan struktur lebih ringkas tanpa menghilangkan pemisahan tanggung jawab.

## Konsekuensi

- (+) Kode frontend dan backend terorganisasi berdasarkan kapabilitas bisnis; aturan bisnis backend independen dari detail implementasi dan mudah diuji.
- (−) Membutuhkan disiplin dalam menjaga batas fitur, tanggung jawab layer, dan arah dependensi.
