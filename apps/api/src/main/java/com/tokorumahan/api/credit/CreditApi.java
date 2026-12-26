package com.tokorumahan.api.credit;

import java.util.UUID;

/** API publik modul Credit (CRD) untuk pelaporan dan integrasi lintas modul (RPT, FIN). */
public interface CreditApi {

    /** Total sisa piutang terbuka (open/partial) untuk satu unit usaha (atau semua unit jika null). */
    long sumOpenReceivables(UUID businessUnitId);
}
