# Peta Dokumen Requirements

Dokumen ini menavigasikan kebutuhan dan desain per modul. File modul menjadi acuan kebutuhan dan desain untuk cakupannya.

## Dokumen lintas sistem

- [Overview](00-overview.md) — konteks, prinsip lintas modul, dan glosarium ringkas.
- [Decision Log](decision-log.md) — status keputusan dan default sementara.
- [RTM](traceability/RTM.md) — cakupan keterlacakan modul yang sudah dipecah.

## Modul

| Modul               | Requirements + acceptance criteria                   | Desain                                   |
| ------------------- | ---------------------------------------------------- | ---------------------------------------- |
| Sales (SAL)         | [requirements.md](modules/sales/requirements.md)     | [design.md](modules/sales/design.md)     |
| Inventory (INV/PUR) | [requirements.md](modules/inventory/requirements.md) | [design.md](modules/inventory/design.md) |
| Sync                | Belum dipecah                                        | Belum dipecah                            |

Inventory menggabungkan kapabilitas persediaan dan kulakan; desain mempertahankan batas teknis PUR dan INV. Modul berikutnya akan ditambahkan setelah pecahan ini ditinjau.
