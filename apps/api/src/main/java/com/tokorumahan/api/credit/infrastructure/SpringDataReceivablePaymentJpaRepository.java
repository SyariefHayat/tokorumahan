package com.tokorumahan.api.credit.infrastructure;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface SpringDataReceivablePaymentJpaRepository
        extends JpaRepository<ReceivablePaymentEntity, Long>, JpaSpecificationExecutor<ReceivablePaymentEntity> {

    List<ReceivablePaymentEntity> findByClientUuidOrderByIdAsc(UUID clientUuid);
}
