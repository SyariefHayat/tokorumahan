package com.tokorumahan.api.operations.infrastructure;

import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SpringDataDailyOperationCorrectionJpaRepository
        extends JpaRepository<DailyOperationCorrectionEntity, Long> {

    List<DailyOperationCorrectionEntity> findByDailyOperationIdOrderByIdAsc(long dailyOperationId);

    List<DailyOperationCorrectionEntity> findByDailyOperationIdInOrderByDailyOperationIdAscIdAsc(
            Collection<Long> dailyOperationIds);
}
