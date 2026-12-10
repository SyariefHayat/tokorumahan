# ADR-0006: Supabase Hanya sebagai PostgreSQL Terkelola

## Status

Diterima — 2026-12-09

## Konteks

- Keputusan penggunaan Supabase sebagai penyedia PostgreSQL terkelola ini dirinci pada SDD AD-04.
- Supabase menyediakan PostgreSQL terkelola serta Data API yang dapat mengekspos tabel melalui endpoint REST/GraphQL.
- Aplikasi menetapkan backend sebagai satu-satunya jalur akses data; frontend tidak boleh mengakses database langsung.
- Otorisasi wajib dilakukan di server dan Kasir tidak boleh memperoleh harga modal atau data keuangan terbatas, termasuk melalui pemanggilan API langsung (CON-10).

## Keputusan

- Supabase digunakan hanya untuk menyediakan PostgreSQL terkelola. Aplikasi frontend tidak menggunakan SDK atau kredensial Supabase dan tidak mengakses Data API.
- Data API dinonaktifkan untuk setiap proyek Supabase aplikasi. Jika Data API tidak dapat dinonaktifkan, akses tabel melalui role Data API (`anon` dan `authenticated`) harus dicabut dan RLS diaktifkan tanpa policy untuk role tersebut pada semua tabel yang dapat terekspos.
- Backend terhubung melalui koneksi PostgreSQL dari lingkungan server tepercaya. Kredensial database tidak boleh dikirim ke frontend atau dicatat ke log.
- Koneksi backend harus menggunakan role khusus dengan hak minimum yang diperlukan. Jika RLS diaktifkan, akses role backend harus diuji dan diatur secara eksplisit; jangan mengandalkan asumsi bahwa RLS tanpa policy akan mengizinkan koneksi JDBC.

## Konsekuensi

- (+) Backend tetap menjadi satu-satunya jalur aplikasi untuk menerapkan otorisasi, aturan bisnis, dan audit.
- (+) Data API tidak menjadi jalur alternatif yang dapat melewati pemeriksaan akses backend.
- (−) Supabase Auth, Realtime, dan Storage melalui klien tidak digunakan oleh aplikasi.
- (−) Koneksi langsung dari backend memerlukan pengelolaan kredensial, izin database, koneksi jaringan, dan pool koneksi.

- Tindak lanjut: verifikasi pengaturan Data API pada setiap proyek; pastikan role JDBC backend dapat menjalankan operasi yang diperlukan dengan hak minimum; ulangi pemeriksaan saat proyek atau skema baru dibuat.
