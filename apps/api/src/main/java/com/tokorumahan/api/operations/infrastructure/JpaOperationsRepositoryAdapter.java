package com.tokorumahan.api.operations.infrastructure;

import com.tokorumahan.api.operations.domain.DailyOperation;
import com.tokorumahan.api.operations.domain.DailyOperationCorrection;
import com.tokorumahan.api.operations.domain.DailyOperationNotFoundException;
import com.tokorumahan.api.operations.domain.OperationsPage;
import com.tokorumahan.api.operations.domain.OperationsRepository;
import jakarta.persistence.criteria.Predicate;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Repository;

@Repository
public class JpaOperationsRepositoryAdapter implements OperationsRepository {

    private final SpringDataDailyOperationJpaRepository operationRepo;
    private final SpringDataDailyOperationCorrectionJpaRepository correctionRepo;

    public JpaOperationsRepositoryAdapter(
            SpringDataDailyOperationJpaRepository operationRepo,
            SpringDataDailyOperationCorrectionJpaRepository correctionRepo) {
        this.operationRepo = operationRepo;
        this.correctionRepo = correctionRepo;
    }

    @Override
    public Optional<DailyOperation> findById(long id) {
        return operationRepo.findById(id).map(this::toDomainWithCorrections);
    }

    @Override
    public Optional<DailyOperation> findByUnitAndDate(UUID businessUnitId, LocalDate operationDate) {
        return operationRepo.findByBusinessUnitIdAndOperationDate(businessUnitId, operationDate)
                .map(this::toDomainWithCorrections);
    }

    @Override
    public OperationsPage<DailyOperation> search(
            UUID businessUnitId, LocalDate from, LocalDate to, int page, int perPage) {
        Specification<DailyOperationEntity> spec = (root, cq, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (businessUnitId != null) {
                predicates.add(cb.equal(root.get("businessUnitId"), businessUnitId));
            }
            if (from != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("operationDate"), from));
            }
            if (to != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("operationDate"), to));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };

        PageRequest pageable = PageRequest.of(
                page - 1,
                perPage,
                Sort.by(Sort.Order.desc("operationDate"), Sort.Order.desc("id")));

        Page<DailyOperationEntity> result = operationRepo.findAll(spec, pageable);
        List<DailyOperationEntity> rows = result.getContent();
        if (rows.isEmpty()) {
            return new OperationsPage<>(List.of(), page, perPage, result.getTotalElements());
        }

        List<Long> ids = rows.stream().map(DailyOperationEntity::getId).toList();
        Map<Long, List<DailyOperationCorrection>> correctionsByOp = new HashMap<>();
        for (DailyOperationCorrectionEntity c :
                correctionRepo.findByDailyOperationIdInOrderByDailyOperationIdAscIdAsc(ids)) {
            correctionsByOp.computeIfAbsent(c.getDailyOperationId(), k -> new ArrayList<>())
                    .add(toCorrectionDomain(c));
        }

        List<DailyOperation> items = rows.stream()
                .map(e -> toDomain(e, correctionsByOp.getOrDefault(e.getId(), List.of())))
                .toList();
        return new OperationsPage<>(items, page, perPage, result.getTotalElements());
    }

    @Override
    public DailyOperation create(DailyOperation operation, Instant now) {
        DailyOperationEntity entity = new DailyOperationEntity(
                operation.businessUnitId(),
                operation.operationDate(),
                operation.status(),
                operation.openingBalance(),
                operation.note(),
                operation.openedBy(),
                operation.openedAt(),
                operation.closedBy(),
                operation.closedAt(),
                now);
        DailyOperationEntity saved = operationRepo.saveAndFlush(entity);
        return toDomain(saved, List.of());
    }

    @Override
    public DailyOperation saveClosing(
            long id,
            long expectedCash,
            long physicalCash,
            long cashDifference,
            String differenceReason,
            long closedBy,
            Instant closedAt) {
        DailyOperationEntity entity = operationRepo.findById(id)
                .orElseThrow(() -> new DailyOperationNotFoundException(id));
        entity.applyClosing(expectedCash, physicalCash, cashDifference, differenceReason, closedBy, closedAt);
        DailyOperationEntity saved = operationRepo.saveAndFlush(entity);
        return toDomainWithCorrections(saved);
    }

    @Override
    public DailyOperation saveCorrection(
            long id,
            long newOpeningBalance,
            long newExpectedCash,
            long newPhysicalCash,
            long newCashDifference,
            String newDifferenceReason,
            String reason,
            String beforeState,
            String afterState,
            long correctedBy,
            Instant correctedAt) {
        DailyOperationEntity entity = operationRepo.findById(id)
                .orElseThrow(() -> new DailyOperationNotFoundException(id));
        entity.applyCorrection(
                newOpeningBalance,
                newExpectedCash,
                newPhysicalCash,
                newCashDifference,
                newDifferenceReason,
                correctedAt);
        operationRepo.saveAndFlush(entity);

        correctionRepo.saveAndFlush(new DailyOperationCorrectionEntity(
                id, reason, beforeState, afterState, correctedBy, correctedAt));

        return toDomainWithCorrections(entity);
    }

    private DailyOperation toDomainWithCorrections(DailyOperationEntity entity) {
        List<DailyOperationCorrection> corrections =
                correctionRepo.findByDailyOperationIdOrderByIdAsc(entity.getId()).stream()
                        .map(JpaOperationsRepositoryAdapter::toCorrectionDomain)
                        .toList();
        return toDomain(entity, corrections);
    }

    private static DailyOperation toDomain(DailyOperationEntity e, List<DailyOperationCorrection> corrections) {
        return new DailyOperation(
                e.getId(),
                e.getBusinessUnitId(),
                e.getOperationDate(),
                e.getStatus(),
                e.getOpeningBalance(),
                e.getExpectedCash(),
                e.getPhysicalCash(),
                e.getCashDifference(),
                e.getDifferenceReason(),
                e.getNote(),
                e.getOpenedBy(),
                e.getOpenedAt(),
                e.getClosedBy(),
                e.getClosedAt(),
                corrections);
    }

    private static DailyOperationCorrection toCorrectionDomain(DailyOperationCorrectionEntity c) {
        return new DailyOperationCorrection(
                c.getId(),
                c.getDailyOperationId(),
                c.getReason(),
                c.getBeforeState(),
                c.getAfterState(),
                c.getCorrectedBy(),
                c.getCorrectedAt());
    }
}
