package com.tokorumahan.api.credit.infrastructure;

import com.tokorumahan.api.credit.CustomerNotFoundException;
import com.tokorumahan.api.credit.domain.CreditPage;
import com.tokorumahan.api.credit.domain.CreditRepository;
import com.tokorumahan.api.credit.domain.Customer;
import com.tokorumahan.api.credit.domain.CustomerReceivableSummaryView;
import com.tokorumahan.api.credit.domain.Receivable;
import com.tokorumahan.api.credit.domain.ReceivableNotFoundException;
import com.tokorumahan.api.credit.domain.ReceivablePayment;
import jakarta.persistence.criteria.Predicate;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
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
public class JpaCreditRepositoryAdapter implements CreditRepository {

    private final SpringDataCustomerJpaRepository customerRepo;
    private final SpringDataReceivableJpaRepository receivableRepo;
    private final SpringDataReceivablePaymentJpaRepository paymentRepo;
    private final SpringDataReceivablePaymentAllocationJpaRepository allocationRepo;

    public JpaCreditRepositoryAdapter(
            SpringDataCustomerJpaRepository customerRepo,
            SpringDataReceivableJpaRepository receivableRepo,
            SpringDataReceivablePaymentJpaRepository paymentRepo,
            SpringDataReceivablePaymentAllocationJpaRepository allocationRepo) {
        this.customerRepo = customerRepo;
        this.receivableRepo = receivableRepo;
        this.paymentRepo = paymentRepo;
        this.allocationRepo = allocationRepo;
    }

    @Override
    public CreditPage<Customer> searchCustomers(String query, Boolean active, int page, int perPage) {
        Specification<CustomerEntity> spec = (root, cq, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (active != null) {
                predicates.add(cb.equal(root.get("active"), active));
            }
            if (query != null && !query.isBlank()) {
                String pattern = "%" + query.trim().toLowerCase(Locale.ROOT) + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("name")), pattern),
                        cb.like(cb.lower(cb.coalesce(root.<String>get("phone"), "")), pattern),
                        cb.like(cb.lower(cb.coalesce(root.<String>get("address"), "")), pattern)));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        PageRequest pageable = PageRequest.of(page - 1, perPage, Sort.by(Sort.Order.asc("name"), Sort.Order.asc("id")));
        Page<CustomerEntity> result = customerRepo.findAll(spec, pageable);
        List<CustomerEntity> entities = result.getContent();
        if (entities.isEmpty()) {
            return new CreditPage<>(List.of(), page, perPage, result.getTotalElements());
        }
        Map<Long, List<Customer.UnitReceivableBalance>> balances = loadBalancesByCustomer(
                entities.stream().map(CustomerEntity::getId).toList());
        List<Customer> items = entities.stream()
                .map(e -> toCustomer(e, balances.getOrDefault(e.getId(), List.of())))
                .toList();
        return new CreditPage<>(items, page, perPage, result.getTotalElements());
    }

    @Override
    public Optional<Customer> findCustomerById(long customerId) {
        return customerRepo.findById(customerId).map(e -> {
            Map<Long, List<Customer.UnitReceivableBalance>> balances = loadBalancesByCustomer(List.of(customerId));
            return toCustomer(e, balances.getOrDefault(customerId, List.of()));
        });
    }

    @Override
    public Customer createCustomer(
            String name, String phone, String address, String note, long actorUserId, Instant now) {
        CustomerEntity saved = customerRepo.saveAndFlush(
                new CustomerEntity(name, phone, address, note, actorUserId, now));
        return toCustomer(saved, List.of());
    }

    @Override
    public Customer updateCustomer(
            long customerId,
            String name,
            String phone,
            String address,
            String note,
            Boolean active,
            long actorUserId,
            Instant now) {
        CustomerEntity entity = customerRepo.findById(customerId)
                .orElseThrow(() -> new CustomerNotFoundException(customerId));
        entity.update(name, phone, address, note, active, actorUserId, now);
        CustomerEntity saved = customerRepo.saveAndFlush(entity);
        Map<Long, List<Customer.UnitReceivableBalance>> balances = loadBalancesByCustomer(List.of(customerId));
        return toCustomer(saved, balances.getOrDefault(customerId, List.of()));
    }

    @Override
    public Optional<Receivable> findReceivableById(long receivableId) {
        return receivableRepo.findById(receivableId).map(e -> toReceivables(List.of(e)).getFirst());
    }

    @Override
    public Optional<Receivable> findReceivableBySaleId(long saleId) {
        return receivableRepo.findBySaleId(saleId).map(e -> toReceivables(List.of(e)).getFirst());
    }

    @Override
    public List<Receivable> findOpenReceivablesByCustomerOldestFirst(long customerId) {
        return toReceivables(receivableRepo.findOpenByCustomerOldestFirst(customerId));
    }

    @Override
    public CreditPage<Receivable> searchReceivables(
            UUID businessUnitId, Long customerId, String status, int page, int perPage) {
        Specification<ReceivableEntity> spec = (root, cq, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (businessUnitId != null) {
                predicates.add(cb.equal(root.get("businessUnitId"), businessUnitId));
            }
            if (customerId != null) {
                predicates.add(cb.equal(root.get("customerId"), customerId));
            }
            if (status != null && !status.isBlank()) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        PageRequest pageable = PageRequest.of(
                page - 1, perPage, Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id")));
        Page<ReceivableEntity> result = receivableRepo.findAll(spec, pageable);
        List<Receivable> items = toReceivables(result.getContent());
        return new CreditPage<>(items, page, perPage, result.getTotalElements());
    }

    @Override
    public CreditPage<CustomerReceivableSummaryView> summarizeOpenReceivables(
            UUID businessUnitId, int page, int perPage) {
        List<Object[]> rows = businessUnitId == null
                ? receivableRepo.summarizeAllOpenGrouped()
                : receivableRepo.summarizeOpenByUnitGrouped(businessUnitId);
        if (rows.isEmpty()) {
            return new CreditPage<>(List.of(), page, perPage, 0L);
        }
        int total = rows.size();
        int from = Math.min((page - 1) * perPage, total);
        int to = Math.min(from + perPage, total);
        List<Object[]> slice = rows.subList(from, to);

        List<Long> customerIds = slice.stream().map(r -> ((Number) r[1]).longValue()).distinct().toList();
        Map<Long, String> names = loadCustomerNames(customerIds);

        List<CustomerReceivableSummaryView> views = slice.stream()
                .map(r -> {
                    UUID unitId = (UUID) r[0];
                    long custId = ((Number) r[1]).longValue();
                    int openCount = ((Number) r[2]).intValue();
                    long remaining = ((Number) r[3]).longValue();
                    return new CustomerReceivableSummaryView(
                            unitId, custId, names.getOrDefault(custId, "Pelanggan #" + custId), openCount, remaining);
                })
                .toList();
        return new CreditPage<>(views, page, perPage, total);
    }

    @Override
    public long sumOpenReceivablesByCustomer(long customerId) {
        return receivableRepo.sumOpenByCustomer(customerId);
    }

    @Override
    public long sumOpenReceivables(UUID businessUnitId) {
        return businessUnitId == null
                ? receivableRepo.sumAllOpen()
                : receivableRepo.sumOpenByBusinessUnit(businessUnitId);
    }

    @Override
    public Receivable createReceivable(
            UUID businessUnitId,
            long customerId,
            long saleId,
            String saleNumber,
            long originalAmount,
            Instant createdAt) {
        ReceivableEntity saved = receivableRepo.saveAndFlush(
                new ReceivableEntity(businessUnitId, customerId, saleId, saleNumber, originalAmount, createdAt));
        return toReceivables(List.of(saved)).getFirst();
    }

    @Override
    public Receivable updateReceivableForSaleCorrection(
            long receivableId, long newOriginalAmount, long newCustomerId, Instant now) {
        ReceivableEntity entity = receivableRepo.findById(receivableId)
                .orElseThrow(() -> new ReceivableNotFoundException(receivableId));
        entity.updateForSaleCorrection(newOriginalAmount, newCustomerId, now);
        ReceivableEntity saved = receivableRepo.saveAndFlush(entity);
        return toReceivables(List.of(saved)).getFirst();
    }

    @Override
    public Receivable markReceivableCancelled(long receivableId, Instant now) {
        ReceivableEntity entity = receivableRepo.findById(receivableId)
                .orElseThrow(() -> new ReceivableNotFoundException(receivableId));
        entity.markCancelled(now);
        ReceivableEntity saved = receivableRepo.saveAndFlush(entity);
        return toReceivables(List.of(saved)).getFirst();
    }

    @Override
    public Optional<ReceivablePayment> findPaymentGroupByClientUuid(UUID clientUuid) {
        List<ReceivablePaymentEntity> group = paymentRepo.findByClientUuidOrderByIdAsc(clientUuid);
        if (group.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(assembleGroupedPayment(group));
    }

    @Override
    public CreditPage<ReceivablePayment> searchPayments(
            UUID businessUnitId,
            Long customerId,
            Instant fromInclusive,
            Instant toExclusive,
            int page,
            int perPage) {
        Specification<ReceivablePaymentEntity> spec = (root, cq, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (businessUnitId != null) {
                predicates.add(cb.equal(root.get("businessUnitId"), businessUnitId));
            }
            if (customerId != null) {
                predicates.add(cb.equal(root.get("customerId"), customerId));
            }
            if (fromInclusive != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("paidAt"), fromInclusive));
            }
            if (toExclusive != null) {
                predicates.add(cb.lessThan(root.get("paidAt"), toExclusive));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        PageRequest pageable = PageRequest.of(
                page - 1, perPage, Sort.by(Sort.Order.desc("paidAt"), Sort.Order.desc("id")));
        Page<ReceivablePaymentEntity> result = paymentRepo.findAll(spec, pageable);
        List<ReceivablePaymentEntity> entities = result.getContent();
        if (entities.isEmpty()) {
            return new CreditPage<>(List.of(), page, perPage, result.getTotalElements());
        }

        List<Long> paymentIds = entities.stream().map(ReceivablePaymentEntity::getId).toList();
        List<Long> customerIds = entities.stream().map(ReceivablePaymentEntity::getCustomerId).distinct().toList();
        Map<Long, String> names = loadCustomerNames(customerIds);
        Map<Long, List<ReceivablePayment.AllocationDetail>> allocsByPayment = new HashMap<>();
        for (ReceivablePaymentAllocationEntity a : allocationRepo.findByPaymentIdInOrderByPaymentIdAscIdAsc(paymentIds)) {
            allocsByPayment.computeIfAbsent(a.getPaymentId(), k -> new ArrayList<>())
                    .add(new ReceivablePayment.AllocationDetail(
                            a.getReceivableId(), a.getBusinessUnitId(), a.getAmount()));
        }

        Map<Long, Long> openTotalByCustomer = new HashMap<>();
        for (Long cid : customerIds) {
            openTotalByCustomer.put(cid, receivableRepo.sumOpenByCustomer(cid));
        }

        List<ReceivablePayment> items = entities.stream()
                .map(p -> new ReceivablePayment(
                        p.getId(),
                        p.getClientUuid(),
                        p.getRequestHash(),
                        p.getBusinessUnitId(),
                        p.getCustomerId(),
                        names.getOrDefault(p.getCustomerId(), "Pelanggan #" + p.getCustomerId()),
                        p.getAmount(),
                        p.getPaidAt(),
                        p.getReceivedBy(),
                        p.getNote(),
                        allocsByPayment.getOrDefault(p.getId(), List.of()),
                        List.of(new ReceivablePayment.UnitBreakdown(p.getBusinessUnitId(), p.getAmount())),
                        openTotalByCustomer.getOrDefault(p.getCustomerId(), 0L)))
                .toList();

        return new CreditPage<>(items, page, perPage, result.getTotalElements());
    }

    @Override
    public RecordedPaymentBatch recordPaymentBatch(
            UUID clientUuid,
            String requestHash,
            long customerId,
            String customerName,
            Instant paidAt,
            long receivedBy,
            String note,
            List<UnitAllocationGroup> unitGroups,
            Instant now) {
        List<ReceivablePaymentEntity> savedPayments = new ArrayList<>();
        List<RecordedUnitPayment> unitRecords = new ArrayList<>();
        List<ReceivablePayment.AllocationDetail> allAllocations = new ArrayList<>();
        List<ReceivablePayment.UnitBreakdown> unitBreakdown = new ArrayList<>();
        long grandTotal = 0L;

        for (UnitAllocationGroup group : unitGroups) {
            ReceivablePaymentEntity savedPay = paymentRepo.saveAndFlush(new ReceivablePaymentEntity(
                    clientUuid,
                    requestHash,
                    group.businessUnitId(),
                    customerId,
                    group.unitAmount(),
                    paidAt,
                    receivedBy,
                    note,
                    now));
            savedPayments.add(savedPay);
            unitRecords.add(new RecordedUnitPayment(savedPay.getId(), group.businessUnitId(), group.unitAmount()));
            unitBreakdown.add(new ReceivablePayment.UnitBreakdown(group.businessUnitId(), group.unitAmount()));
            grandTotal = Math.addExact(grandTotal, group.unitAmount());

            List<ReceivablePaymentAllocationEntity> allocEntities = new ArrayList<>();
            for (ReceivablePayment.AllocationDetail detail : group.allocations()) {
                allocEntities.add(new ReceivablePaymentAllocationEntity(
                        savedPay.getId(),
                        detail.receivableId(),
                        detail.businessUnitId(),
                        detail.amount(),
                        now));
                ReceivableEntity rec = receivableRepo.findById(detail.receivableId())
                        .orElseThrow(() -> new ReceivableNotFoundException(detail.receivableId()));
                rec.applyPayment(detail.amount(), now);
                receivableRepo.saveAndFlush(rec);
                allAllocations.add(detail);
            }
            allocationRepo.saveAllAndFlush(allocEntities);
        }

        long remainingAfter = receivableRepo.sumOpenByCustomer(customerId);
        ReceivablePaymentEntity primary = savedPayments.getFirst();
        ReceivablePayment combined = new ReceivablePayment(
                primary.getId(),
                clientUuid,
                requestHash,
                primary.getBusinessUnitId(),
                customerId,
                customerName,
                grandTotal,
                paidAt,
                receivedBy,
                note,
                allAllocations,
                unitBreakdown,
                remainingAfter);

        return new RecordedPaymentBatch(combined, unitRecords);
    }

    private ReceivablePayment assembleGroupedPayment(List<ReceivablePaymentEntity> group) {
        ReceivablePaymentEntity primary = group.getFirst();
        List<Long> paymentIds = group.stream().map(ReceivablePaymentEntity::getId).toList();
        List<ReceivablePayment.AllocationDetail> allocations = allocationRepo
                .findByPaymentIdInOrderByPaymentIdAscIdAsc(paymentIds).stream()
                .map(a -> new ReceivablePayment.AllocationDetail(
                        a.getReceivableId(), a.getBusinessUnitId(), a.getAmount()))
                .toList();
        List<ReceivablePayment.UnitBreakdown> breakdown = group.stream()
                .map(p -> new ReceivablePayment.UnitBreakdown(p.getBusinessUnitId(), p.getAmount()))
                .toList();
        long total = group.stream().mapToLong(ReceivablePaymentEntity::getAmount).sum();
        String customerName = customerRepo.findById(primary.getCustomerId())
                .map(CustomerEntity::getName)
                .orElse("Pelanggan #" + primary.getCustomerId());
        long remainingAfter = receivableRepo.sumOpenByCustomer(primary.getCustomerId());

        return new ReceivablePayment(
                primary.getId(),
                primary.getClientUuid(),
                primary.getRequestHash(),
                primary.getBusinessUnitId(),
                primary.getCustomerId(),
                customerName,
                total,
                primary.getPaidAt(),
                primary.getReceivedBy(),
                primary.getNote(),
                allocations,
                breakdown,
                remainingAfter);
    }

    private List<Receivable> toReceivables(List<ReceivableEntity> entities) {
        if (entities.isEmpty()) {
            return List.of();
        }
        List<Long> recIds = entities.stream().map(ReceivableEntity::getId).toList();
        List<Long> custIds = entities.stream().map(ReceivableEntity::getCustomerId).distinct().toList();
        Map<Long, String> names = loadCustomerNames(custIds);

        List<ReceivablePaymentAllocationEntity> allocs =
                allocationRepo.findByReceivableIdInOrderByReceivableIdAscIdAsc(recIds);
        List<Long> paymentIds = allocs.stream().map(ReceivablePaymentAllocationEntity::getPaymentId).distinct().toList();
        Map<Long, Instant> paidAtByPayment = new HashMap<>();
        if (!paymentIds.isEmpty()) {
            paymentRepo.findAllById(paymentIds).forEach(p -> paidAtByPayment.put(p.getId(), p.getPaidAt()));
        }

        Map<Long, List<Receivable.PaymentEntry>> entriesByRec = new HashMap<>();
        for (ReceivablePaymentAllocationEntity a : allocs) {
            entriesByRec.computeIfAbsent(a.getReceivableId(), k -> new ArrayList<>())
                    .add(new Receivable.PaymentEntry(
                            a.getPaymentId(),
                            a.getAmount(),
                            paidAtByPayment.getOrDefault(a.getPaymentId(), a.getCreatedAt())));
        }

        return entities.stream()
                .map(e -> new Receivable(
                        e.getId(),
                        e.getBusinessUnitId(),
                        e.getCustomerId(),
                        names.getOrDefault(e.getCustomerId(), "Pelanggan #" + e.getCustomerId()),
                        e.getSaleId(),
                        e.getSaleNumber(),
                        e.getOriginalAmount(),
                        e.getPaidAmount(),
                        e.getRemainingAmount(),
                        e.getStatus(),
                        e.getCreatedAt(),
                        entriesByRec.getOrDefault(e.getId(), List.of())))
                .toList();
    }

    private Map<Long, List<Customer.UnitReceivableBalance>> loadBalancesByCustomer(Collection<Long> customerIds) {
        if (customerIds.isEmpty()) {
            return Map.of();
        }
        Map<Long, List<Customer.UnitReceivableBalance>> map = new HashMap<>();
        for (Object[] row : receivableRepo.sumOpenByCustomerIdsGroupedByUnit(customerIds)) {
            long custId = ((Number) row[0]).longValue();
            UUID unitId = (UUID) row[1];
            long remaining = ((Number) row[2]).longValue();
            map.computeIfAbsent(custId, k -> new ArrayList<>())
                    .add(new Customer.UnitReceivableBalance(unitId, remaining));
        }
        return map;
    }

    private Map<Long, String> loadCustomerNames(Collection<Long> customerIds) {
        if (customerIds.isEmpty()) {
            return Map.of();
        }
        Map<Long, String> map = new HashMap<>();
        customerRepo.findAllById(customerIds).forEach(c -> map.put(c.getId(), c.getName()));
        return map;
    }

    private static Customer toCustomer(CustomerEntity e, List<Customer.UnitReceivableBalance> balances) {
        return new Customer(
                e.getId(),
                e.getName(),
                e.getPhone(),
                e.getAddress(),
                e.getNote(),
                e.isActive(),
                balances);
    }
}
