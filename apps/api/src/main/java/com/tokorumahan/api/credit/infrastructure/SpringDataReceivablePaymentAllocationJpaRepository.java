package com.tokorumahan.api.credit.infrastructure;

import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SpringDataReceivablePaymentAllocationJpaRepository
        extends JpaRepository<ReceivablePaymentAllocationEntity, Long> {

    List<ReceivablePaymentAllocationEntity> findByPaymentIdInOrderByPaymentIdAscIdAsc(Collection<Long> paymentIds);

    List<ReceivablePaymentAllocationEntity> findByReceivableIdInOrderByReceivableIdAscIdAsc(
            Collection<Long> receivableIds);
}
