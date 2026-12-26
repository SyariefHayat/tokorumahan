package com.tokorumahan.api.audit;

/** API publik modul Audit (AUD) untuk pencatatan aktivitas penting secara append-only (CON-04, CON-12). */
public interface AuditApi {

    void record(AuditEntryCommand command);
}
