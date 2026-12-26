package com.tokorumahan.api.credit.domain;

import java.util.List;
import java.util.UUID;

/** Entitas domain pelanggan global lintas unit usaha beserta ringkasan sisa piutang per unit (CON-02). */
public record Customer(
        Long id,
        String name,
        String phone,
        String address,
        String note,
        boolean active,
        List<UnitReceivableBalance> totalReceivableByUnit) {

    public record UnitReceivableBalance(UUID businessUnitId, long remaining) {}
}
