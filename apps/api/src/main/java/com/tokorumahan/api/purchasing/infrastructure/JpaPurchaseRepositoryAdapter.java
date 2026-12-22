package com.tokorumahan.api.purchasing.infrastructure;

import com.tokorumahan.api.purchasing.domain.PurchasePage;
import com.tokorumahan.api.purchasing.domain.PurchaseRepository;
import com.tokorumahan.api.purchasing.domain.StockPurchase;
import com.tokorumahan.api.purchasing.domain.StockPurchaseItem;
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
public class JpaPurchaseRepositoryAdapter implements PurchaseRepository {

    private final SpringDataStockPurchaseJpaRepository purchaseRepo;
    private final SpringDataStockPurchaseItemJpaRepository itemRepo;

    public JpaPurchaseRepositoryAdapter(
            SpringDataStockPurchaseJpaRepository purchaseRepo,
            SpringDataStockPurchaseItemJpaRepository itemRepo) {
        this.purchaseRepo = purchaseRepo;
        this.itemRepo = itemRepo;
    }

    @Override
    public Optional<StockPurchase> findByClientUuid(UUID clientUuid) {
        return purchaseRepo.findByClientUuid(clientUuid).map(this::toFullPurchase);
    }

    @Override
    public Optional<StockPurchase> findById(long purchaseId) {
        return purchaseRepo.findById(purchaseId).map(this::toFullPurchase);
    }

    @Override
    public StockPurchase createHeader(
            UUID businessUnitId,
            UUID clientUuid,
            LocalDate purchaseDate,
            long totalCost,
            boolean paidFromCash,
            String paymentStatus,
            String note,
            long createdBy,
            Instant now) {
        StockPurchaseEntity saved = purchaseRepo.saveAndFlush(new StockPurchaseEntity(
                businessUnitId,
                clientUuid,
                purchaseDate,
                totalCost,
                paidFromCash,
                paymentStatus,
                note,
                createdBy,
                now));
        return toPurchase(saved, List.of());
    }

    @Override
    public List<StockPurchaseItem> saveItems(long purchaseId, List<StockPurchaseItem> items, Instant now) {
        List<StockPurchaseItemEntity> entities = items.stream()
                .map(i -> new StockPurchaseItemEntity(
                        purchaseId,
                        i.businessUnitId(),
                        i.productId(),
                        i.productName(),
                        i.quantityPurchased(),
                        i.unitName(),
                        i.factorToBase(),
                        i.quantityBase(),
                        i.lineCost(),
                        i.unitCost(),
                        i.sellingPrice(),
                        i.batchId(),
                        now))
                .toList();
        List<StockPurchaseItemEntity> saved = itemRepo.saveAllAndFlush(entities);
        LocalDate date = items.isEmpty() ? null : items.getFirst().purchaseDate();
        return saved.stream().map(e -> toItem(e, date)).toList();
    }

    @Override
    public PurchasePage<StockPurchase> findPurchases(
            UUID businessUnitId,
            LocalDate from,
            LocalDate to,
            int page,
            int perPage) {
        Specification<StockPurchaseEntity> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (businessUnitId != null) {
                predicates.add(cb.equal(root.get("businessUnitId"), businessUnitId));
            }
            if (from != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("purchaseDate"), from));
            }
            if (to != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("purchaseDate"), to));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        PageRequest pageable = PageRequest.of(
                page - 1, perPage, Sort.by(Sort.Order.desc("purchaseDate"), Sort.Order.desc("id")));
        Page<StockPurchaseEntity> result = purchaseRepo.findAll(spec, pageable);
        List<StockPurchaseEntity> headers = result.getContent();
        if (headers.isEmpty()) {
            return new PurchasePage<>(List.of(), page, perPage, result.getTotalElements());
        }

        List<Long> ids = headers.stream().map(StockPurchaseEntity::getId).toList();
        Map<Long, LocalDate> dateByPurchase = new HashMap<>();
        headers.forEach(h -> dateByPurchase.put(h.getId(), h.getPurchaseDate()));

        Map<Long, List<StockPurchaseItem>> itemsByPurchase = new HashMap<>();
        for (StockPurchaseItemEntity e : itemRepo.findByPurchaseIdInOrderByPurchaseIdAscIdAsc(ids)) {
            itemsByPurchase.computeIfAbsent(e.getPurchaseId(), k -> new ArrayList<>())
                    .add(toItem(e, dateByPurchase.get(e.getPurchaseId())));
        }

        List<StockPurchase> purchases = headers.stream()
                .map(h -> toPurchase(h, itemsByPurchase.getOrDefault(h.getId(), List.of())))
                .toList();
        return new PurchasePage<>(purchases, page, perPage, result.getTotalElements());
    }

    @Override
    public PurchasePage<StockPurchaseItem> findProductPurchaseHistory(long productId, int page, int perPage) {
        PageRequest pageable = PageRequest.of(page - 1, perPage);
        Page<StockPurchaseItemEntity> result = itemRepo.findByProductIdOrderByIdDesc(productId, pageable);
        List<StockPurchaseItemEntity> content = result.getContent();
        if (content.isEmpty()) {
            return new PurchasePage<>(List.of(), page, perPage, result.getTotalElements());
        }

        List<Long> purchaseIds = content.stream().map(StockPurchaseItemEntity::getPurchaseId).distinct().toList();
        Map<Long, LocalDate> dateByPurchase = new HashMap<>();
        purchaseRepo.findAllById(purchaseIds).forEach(p -> dateByPurchase.put(p.getId(), p.getPurchaseDate()));

        List<StockPurchaseItem> items = content.stream()
                .map(e -> toItem(e, dateByPurchase.get(e.getPurchaseId())))
                .toList();
        return new PurchasePage<>(items, page, perPage, result.getTotalElements());
    }

    @Override
    public long sumTotalCost(UUID businessUnitId, LocalDate from, LocalDate to) {
        return purchaseRepo.sumTotalCost(businessUnitId, from, to);
    }

    private StockPurchase toFullPurchase(StockPurchaseEntity header) {
        List<StockPurchaseItem> items = itemRepo.findByPurchaseIdOrderByIdAsc(header.getId()).stream()
                .map(e -> toItem(e, header.getPurchaseDate()))
                .toList();
        return toPurchase(header, items);
    }

    private static StockPurchase toPurchase(StockPurchaseEntity h, List<StockPurchaseItem> items) {
        return new StockPurchase(
                h.getId(),
                h.getBusinessUnitId(),
                h.getClientUuid(),
                h.getPurchaseDate(),
                h.getTotalCost(),
                h.isPaidFromCash(),
                h.getPaymentStatus(),
                h.getNote(),
                items,
                h.getCreatedBy());
    }

    private static StockPurchaseItem toItem(StockPurchaseItemEntity e, LocalDate purchaseDate) {
        return new StockPurchaseItem(
                e.getId(),
                e.getPurchaseId(),
                e.getBusinessUnitId(),
                e.getProductId(),
                e.getProductName(),
                e.getQuantityPurchased(),
                e.getUnitName(),
                e.getFactorToBase(),
                e.getQuantityBase(),
                e.getLineCost(),
                e.getUnitCost(),
                e.getSellingPrice(),
                e.getInventoryBatchId(),
                purchaseDate);
    }
}
