package com.tokorumahan.api.sales.infrastructure;

import com.tokorumahan.api.sales.DailySalesSummary;
import com.tokorumahan.api.sales.domain.Sale;
import com.tokorumahan.api.sales.domain.SaleCorrection;
import com.tokorumahan.api.sales.domain.SaleItem;
import com.tokorumahan.api.sales.domain.SaleItemAllocation;
import com.tokorumahan.api.sales.domain.SaleNotFoundException;
import com.tokorumahan.api.sales.domain.SalePage;
import com.tokorumahan.api.sales.domain.SalePayment;
import com.tokorumahan.api.sales.domain.SaleRepository;
import com.tokorumahan.api.sales.domain.SaleSearchFilter;
import com.tokorumahan.api.sales.domain.SaleSummaryView;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Repository;

@Repository
public class JpaSaleRepositoryAdapter implements SaleRepository {

    private final SpringDataSaleJpaRepository saleRepo;
    private final SpringDataSaleItemJpaRepository itemRepo;
    private final SpringDataSaleItemAllocationJpaRepository allocationRepo;
    private final SpringDataSalePaymentJpaRepository paymentRepo;
    private final SpringDataSaleCancellationJpaRepository cancellationRepo;
    private final SpringDataSaleCorrectionJpaRepository correctionRepo;

    public JpaSaleRepositoryAdapter(
            SpringDataSaleJpaRepository saleRepo,
            SpringDataSaleItemJpaRepository itemRepo,
            SpringDataSaleItemAllocationJpaRepository allocationRepo,
            SpringDataSalePaymentJpaRepository paymentRepo,
            SpringDataSaleCancellationJpaRepository cancellationRepo,
            SpringDataSaleCorrectionJpaRepository correctionRepo) {
        this.saleRepo = saleRepo;
        this.itemRepo = itemRepo;
        this.allocationRepo = allocationRepo;
        this.paymentRepo = paymentRepo;
        this.cancellationRepo = cancellationRepo;
        this.correctionRepo = correctionRepo;
    }

    @Override
    public Optional<Sale> findByClientUuid(UUID clientUuid) {
        return saleRepo.findByClientUuid(clientUuid).map(this::toFullSale);
    }

    @Override
    public Optional<Sale> findById(long saleId) {
        return saleRepo.findById(saleId).map(this::toFullSale);
    }

    @Override
    public SalePage<SaleSummaryView> search(SaleSearchFilter filter) {
        Specification<SaleEntity> spec = (root, cq, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (filter.businessUnitId() != null) {
                predicates.add(cb.equal(root.get("businessUnitId"), filter.businessUnitId()));
            }
            if (filter.fromInclusive() != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("soldAt"), filter.fromInclusive()));
            }
            if (filter.toExclusive() != null) {
                predicates.add(cb.lessThan(root.get("soldAt"), filter.toExclusive()));
            }
            if (filter.saleNumber() != null && !filter.saleNumber().isBlank()) {
                String pattern = "%" + filter.saleNumber().trim().toLowerCase(Locale.ROOT) + "%";
                predicates.add(cb.like(cb.lower(root.get("saleNumber")), pattern));
            }
            if (filter.customerId() != null) {
                predicates.add(cb.equal(root.get("customerId"), filter.customerId()));
            }
            if (filter.cashierId() != null) {
                predicates.add(cb.equal(root.get("cashierId"), filter.cashierId()));
            }
            if (filter.status() != null && !filter.status().isBlank()) {
                predicates.add(cb.equal(root.get("status"), filter.status()));
            }
            if (filter.productId() != null && cq != null) {
                Subquery<Long> sub = cq.subquery(Long.class);
                Root<SaleItemEntity> itemRoot = sub.from(SaleItemEntity.class);
                sub.select(itemRoot.get("saleId"))
                        .where(
                                cb.equal(itemRoot.get("saleId"), root.get("id")),
                                cb.isTrue(itemRoot.get("current")),
                                cb.equal(itemRoot.get("productId"), filter.productId()));
                predicates.add(cb.exists(sub));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };

        PageRequest pageable = PageRequest.of(
                filter.page() - 1,
                filter.perPage(),
                Sort.by(Sort.Order.desc("soldAt"), Sort.Order.desc("id")));

        Page<SaleEntity> page = saleRepo.findAll(spec, pageable);
        List<SaleEntity> headers = page.getContent();
        if (headers.isEmpty()) {
            return new SalePage<>(List.of(), filter.page(), filter.perPage(), page.getTotalElements());
        }

        List<Long> ids = headers.stream().map(SaleEntity::getId).toList();
        Map<Long, SalePaymentEntity> paymentsBySale = new HashMap<>();
        for (SalePaymentEntity p : paymentRepo.findBySaleIdIn(ids)) {
            paymentsBySale.put(p.getSaleId(), p);
        }

        Map<Long, Integer> correctionCounts = new HashMap<>();
        for (Object[] row : correctionRepo.countBySaleIdIn(ids)) {
            correctionCounts.put(((Number) row[0]).longValue(), ((Number) row[1]).intValue());
        }

        List<SaleSummaryView> summaries = headers.stream()
                .map(h -> {
                    SalePaymentEntity pay = paymentsBySale.get(h.getId());
                    return new SaleSummaryView(
                            h.getId(),
                            h.getSaleNumber(),
                            h.getBusinessUnitId(),
                            h.getCashierId(),
                            h.getCashierName(),
                            h.getCustomerId(),
                            h.getCustomerName(),
                            h.getSoldAt(),
                            h.getTotalAmount(),
                            pay == null ? 0L : pay.getCashAmount(),
                            pay == null ? 0L : pay.getBonAmount(),
                            h.getStatus(),
                            correctionCounts.getOrDefault(h.getId(), 0));
                })
                .toList();

        return new SalePage<>(summaries, filter.page(), filter.perPage(), page.getTotalElements());
    }

    @Override
    public Sale createHeader(
            String saleNumberPrefix,
            UUID clientUuid,
            String requestHash,
            UUID businessUnitId,
            long cashierId,
            String cashierName,
            Long customerId,
            String customerName,
            Instant soldAt,
            String deviceId,
            String note,
            Instant now) {
        SaleEntity entity = new SaleEntity(
                "TMP-" + clientUuid,
                clientUuid,
                requestHash,
                businessUnitId,
                cashierId,
                cashierName,
                customerId,
                customerName,
                soldAt,
                deviceId,
                note,
                now);
        SaleEntity saved = saleRepo.saveAndFlush(entity);
        saved.assignSaleNumber(String.format("%s-%06d", saleNumberPrefix, saved.getId()));
        saved = saleRepo.saveAndFlush(saved);
        return new Sale(
                saved.getId(),
                saved.getSaleNumber(),
                saved.getClientUuid(),
                saved.getRequestHash(),
                saved.getBusinessUnitId(),
                saved.getCashierId(),
                saved.getCashierName(),
                saved.getCustomerId(),
                saved.getCustomerName(),
                saved.getSoldAt(),
                saved.getDeviceId(),
                saved.getTotalAmount(),
                saved.getStatus(),
                saved.getCurrentRevision(),
                saved.getReceivableId(),
                saved.isStockReviewFlagged(),
                saved.getNote(),
                List.of(),
                new SalePayment(0L, 0L, 0L, 0L, customerId),
                null,
                null,
                null,
                List.of());
    }

    @Override
    public Sale finalizeCreation(
            long saleId,
            long totalAmount,
            boolean stockReviewFlagged,
            List<SaleItem> items,
            SalePayment payment,
            Instant now) {
        SaleEntity sale = saleRepo.findById(saleId)
                .orElseThrow(() -> new SaleNotFoundException(saleId));
        sale.finalizeTotals(totalAmount, stockReviewFlagged, now);
        saleRepo.saveAndFlush(sale);

        saveItemsWithAllocations(saleId, sale.getCurrentRevision(), items, now);
        paymentRepo.saveAndFlush(new SalePaymentEntity(
                saleId,
                payment.cashAmount(),
                payment.cashReceived(),
                payment.changeAmount(),
                payment.bonAmount(),
                payment.customerId(),
                now));

        return toFullSale(sale);
    }

    @Override
    public Sale recordCancellation(long saleId, String reason, long cancelledBy, Instant cancelledAt) {
        SaleEntity sale = saleRepo.findById(saleId)
                .orElseThrow(() -> new SaleNotFoundException(saleId));
        sale.markCancelled(cancelledAt);
        saleRepo.saveAndFlush(sale);

        cancellationRepo.saveAndFlush(new SaleCancellationEntity(saleId, reason, cancelledBy, cancelledAt));
        return toFullSale(sale);
    }

    @Override
    public Sale recordCorrection(
            long saleId,
            int newRevision,
            long newTotalAmount,
            Long newCustomerId,
            String newCustomerName,
            boolean stockReviewFlagged,
            List<SaleItem> newItems,
            SalePayment newPayment,
            String reason,
            String beforeState,
            String afterState,
            long correctedBy,
            Instant correctedAt) {
        SaleEntity sale = saleRepo.findById(saleId)
                .orElseThrow(() -> new SaleNotFoundException(saleId));

        // Append-only (CON-04): tandai item lama sebagai tidak aktif tanpa menghapus baris historis.
        List<SaleItemEntity> oldItems = itemRepo.findBySaleIdAndCurrentTrueOrderByIdAsc(saleId);
        for (SaleItemEntity oldItem : oldItems) {
            oldItem.markSuperseded();
        }
        itemRepo.saveAllAndFlush(oldItems);

        sale.applyCorrection(newRevision, newTotalAmount, newCustomerId, newCustomerName, stockReviewFlagged, correctedAt);
        saleRepo.saveAndFlush(sale);

        saveItemsWithAllocations(saleId, newRevision, newItems, correctedAt);

        SalePaymentEntity paymentEntity = paymentRepo.findBySaleId(saleId)
                .orElseThrow(() -> new SaleNotFoundException(saleId));
        paymentEntity.updatePayment(
                newPayment.cashAmount(),
                newPayment.cashReceived(),
                newPayment.changeAmount(),
                newPayment.bonAmount(),
                newPayment.customerId(),
                correctedAt);
        paymentRepo.saveAndFlush(paymentEntity);

        correctionRepo.saveAndFlush(new SaleCorrectionEntity(
                saleId, reason, beforeState, afterState, correctedBy, correctedAt));

        return toFullSale(sale);
    }

    @Override
    public void attachReceivableId(long saleId, long receivableId, Instant now) {
        SaleEntity sale = saleRepo.findById(saleId)
                .orElseThrow(() -> new SaleNotFoundException(saleId));
        sale.attachReceivableId(receivableId, now);
        saleRepo.saveAndFlush(sale);
    }

    @Override
    public DailySalesSummary summarizeDailyCompletedSales(
            UUID businessUnitId, Instant fromInclusive, Instant toExclusive) {
        Specification<SaleEntity> spec = (root, cq, cb) -> cb.and(
                cb.equal(root.get("businessUnitId"), businessUnitId),
                cb.equal(root.get("status"), "completed"),
                cb.greaterThanOrEqualTo(root.get("soldAt"), fromInclusive),
                cb.lessThan(root.get("soldAt"), toExclusive));
        List<SaleEntity> completedSales = saleRepo.findAll(spec);
        if (completedSales.isEmpty()) {
            return DailySalesSummary.empty();
        }
        List<Long> ids = completedSales.stream().map(SaleEntity::getId).toList();
        long totalSales = completedSales.stream().mapToLong(SaleEntity::getTotalAmount).sum();
        long cashSales = 0L;
        long bonCreated = 0L;
        for (SalePaymentEntity payment : paymentRepo.findBySaleIdIn(ids)) {
            cashSales += payment.getCashAmount();
            bonCreated += payment.getBonAmount();
        }
        return new DailySalesSummary(completedSales.size(), totalSales, cashSales, bonCreated);
    }

    private void saveItemsWithAllocations(long saleId, int revision, List<SaleItem> items, Instant now) {
        for (SaleItem item : items) {
            SaleItemEntity savedItem = itemRepo.saveAndFlush(new SaleItemEntity(
                    saleId,
                    revision,
                    true,
                    item.productId(),
                    item.productName(),
                    item.quantity(),
                    item.subtotal(),
                    now));
            List<SaleItemAllocationEntity> allocEntities = item.allocations().stream()
                    .map(a -> new SaleItemAllocationEntity(
                            savedItem.getId(),
                            a.batchId(),
                            a.quantity(),
                            a.unitPrice(),
                            a.lineTotal(),
                            a.unitCost(),
                            a.deficit(),
                            now))
                    .toList();
            allocationRepo.saveAllAndFlush(allocEntities);
        }
    }

    private Sale toFullSale(SaleEntity entity) {
        List<SaleItemEntity> itemEntities = itemRepo.findBySaleIdAndCurrentTrueOrderByIdAsc(entity.getId());
        List<Long> itemIds = itemEntities.stream().map(SaleItemEntity::getId).toList();
        Map<Long, List<SaleItemAllocation>> allocsByItem = new HashMap<>();
        if (!itemIds.isEmpty()) {
            for (SaleItemAllocationEntity a : allocationRepo.findBySaleItemIdInOrderBySaleItemIdAscIdAsc(itemIds)) {
                allocsByItem.computeIfAbsent(a.getSaleItemId(), k -> new ArrayList<>())
                        .add(new SaleItemAllocation(
                                a.getId(),
                                a.getBatchId(),
                                a.getQuantity(),
                                a.getUnitPrice(),
                                a.getLineTotal(),
                                a.getUnitCost(),
                                a.isDeficit()));
            }
        }

        List<SaleItem> items = itemEntities.stream()
                .map(i -> new SaleItem(
                        i.getId(),
                        i.getProductId(),
                        i.getProductName(),
                        i.getQuantity(),
                        i.getSubtotal(),
                        allocsByItem.getOrDefault(i.getId(), List.of())))
                .toList();

        SalePayment payment = paymentRepo.findBySaleId(entity.getId())
                .map(p -> new SalePayment(
                        p.getCashAmount(),
                        p.getCashReceived(),
                        p.getChangeAmount(),
                        p.getBonAmount(),
                        p.getCustomerId()))
                .orElse(new SalePayment(0L, 0L, 0L, 0L, entity.getCustomerId()));

        Optional<SaleCancellationEntity> cancellation = cancellationRepo.findBySaleId(entity.getId());
        List<SaleCorrection> corrections = correctionRepo.findBySaleIdOrderByIdAsc(entity.getId()).stream()
                .map(c -> new SaleCorrection(
                        c.getId(),
                        c.getSaleId(),
                        c.getReason(),
                        c.getBeforeState(),
                        c.getAfterState(),
                        c.getCorrectedBy(),
                        c.getCorrectedAt()))
                .toList();

        return new Sale(
                entity.getId(),
                entity.getSaleNumber(),
                entity.getClientUuid(),
                entity.getRequestHash(),
                entity.getBusinessUnitId(),
                entity.getCashierId(),
                entity.getCashierName(),
                entity.getCustomerId(),
                entity.getCustomerName(),
                entity.getSoldAt(),
                entity.getDeviceId(),
                entity.getTotalAmount(),
                entity.getStatus(),
                entity.getCurrentRevision(),
                entity.getReceivableId(),
                entity.isStockReviewFlagged(),
                entity.getNote(),
                items,
                payment,
                cancellation.map(SaleCancellationEntity::getReason).orElse(null),
                cancellation.map(SaleCancellationEntity::getCancelledBy).orElse(null),
                cancellation.map(SaleCancellationEntity::getCancelledAt).orElse(null),
                corrections);
    }
}
