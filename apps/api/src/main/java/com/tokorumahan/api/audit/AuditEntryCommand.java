package com.tokorumahan.api.audit;

import java.util.UUID;

/** Perintah pencatatan jejak audit append-only lintas modul (CON-04, CON-12). */
public record AuditEntryCommand(
        long actorUserId,
        UUID businessUnitId,
        String action,
        String entityType,
        String entityId,
        String beforeState,
        String afterState,
        String reason) {
}
