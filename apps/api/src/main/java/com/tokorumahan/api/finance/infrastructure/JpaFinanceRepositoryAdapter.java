package com.tokorumahan.api.finance.infrastructure;

import com.tokorumahan.api.finance.domain.CashTransaction;
import com.tokorumahan.api.finance.domain.CashTransfer;
import com.tokorumahan.api.finance.domain.Expense;
import com.tokorumahan.api.finance.domain.FinancePage;
import com.tokorumahan.api.finance.domain.FinanceRepository;
import com.tokorumahan.api.finance.domain.OwnerWithdrawal;
import jakarta.persistence.EntityManager;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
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
public class JpaFinanceRepositoryAdapter implements FinanceRepository {

    private final SpringDataCashTransactionJpaRepository txnRepo;
    private final SpringDataExpenseJpaRepository expenseRepo;
    private final SpringDataOwnerWithdrawalJpaRepository withdrawalRepo;
    private final SpringDataCashTransferJpaRepository transferRepo;
    private final EntityManager entityManager;

    public JpaFinanceRepositoryAdapter(
            SpringDataCashTransactionJpaRepository txnRepo,
            SpringDataExpenseJpaRepository expenseRepo,
            SpringDataOwnerWithdrawalJpaRepository withdrawalRepo,
            SpringDataCashTransferJpaRepository transferRepo,
            EntityManager entityManager) {
        this.txnRepo = txnRepo;
        this.expenseRepo = expenseRepo;
        this.withdrawalRepo = withdrawalRepo;
        this.transferRepo = transferRepo;
        this.entityManager = entityManager;
    }

    @Override
    public CashTransaction appendTransaction(CashTransaction txn, Instant now) {
        CashTransactionEntity saved = txnRepo.saveAndFlush(new CashTransactionEntity(
                txn.businessUnitId(),
                txn.txnType(),
                txn.amount(),
                txn.operationDate(),
                txn.occurredAt(),
                txn.sourceType(),
                txn.sourceId(),
                txn.createdBy(),
                txn.note(),
                now));
        return toTxn(saved);
    }

    @Override
    public FinancePage<CashTransaction> searchTransactions(
            UUID businessUnitId, String txnType, LocalDate from, LocalDate to, int page, int perPage) {
        Specification<CashTransactionEntity> spec = (root, cq, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (businessUnitId != null) {
                predicates.add(cb.equal(root.get("businessUnitId"), businessUnitId));
            }
            if (txnType != null && !txnType.isBlank()) {
                predicates.add(cb.equal(root.get("txnType"), txnType));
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
                Sort.by(Sort.Order.desc("operationDate"), Sort.Order.desc("occurredAt"), Sort.Order.desc("id")));
        Page<CashTransactionEntity> result = txnRepo.findAll(spec, pageable);
        List<CashTransaction> items = result.getContent().stream().map(JpaFinanceRepositoryAdapter::toTxn).toList();
        return new FinancePage<>(items, page, perPage, result.getTotalElements());
    }

    @Override
    public Map<UUID, Map<String, Long>> sumAmountsByUnitAndType(UUID businessUnitId, LocalDate from, LocalDate to) {
        CriteriaBuilder cb = entityManager.getCriteriaBuilder();
        CriteriaQuery<Object[]> cq = cb.createQuery(Object[].class);
        Root<CashTransactionEntity> root = cq.from(CashTransactionEntity.class);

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

        cq.multiselect(root.get("businessUnitId"), root.get("txnType"), cb.sum(root.<Long>get("amount")));
        if (!predicates.isEmpty()) {
            cq.where(cb.and(predicates.toArray(new Predicate[0])));
        }
        cq.groupBy(root.get("businessUnitId"), root.get("txnType"));

        Map<UUID, Map<String, Long>> result = new HashMap<>();
        for (Object[] row : entityManager.createQuery(cq).getResultList()) {
            UUID unitId = (UUID) row[0];
            String type = (String) row[1];
            long sum = row[2] == null ? 0L : ((Number) row[2]).longValue();
            result.computeIfAbsent(unitId, k -> new HashMap<>()).put(type, sum);
        }
        return result;
    }

    @Override
    public Optional<Expense> findExpenseByClientUuid(UUID clientUuid) {
        return expenseRepo.findByClientUuid(clientUuid).map(JpaFinanceRepositoryAdapter::toExpense);
    }

    @Override
    public Expense saveExpense(Expense expense, Instant now) {
        ExpenseEntity saved = expenseRepo.saveAndFlush(new ExpenseEntity(
                expense.clientUuid(),
                expense.requestHash(),
                expense.businessUnitId(),
                expense.amount(),
                expense.expenseDate(),
                expense.description(),
                expense.recordedBy(),
                now));
        return toExpense(saved);
    }

    @Override
    public FinancePage<Expense> searchExpenses(
            UUID businessUnitId, Long recordedBy, LocalDate from, LocalDate to, int page, int perPage) {
        Specification<ExpenseEntity> spec = (root, cq, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (businessUnitId != null) {
                predicates.add(cb.equal(root.get("businessUnitId"), businessUnitId));
            }
            if (recordedBy != null) {
                predicates.add(cb.equal(root.get("recordedBy"), recordedBy));
            }
            if (from != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("expenseDate"), from));
            }
            if (to != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("expenseDate"), to));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        PageRequest pageable = PageRequest.of(
                page - 1, perPage, Sort.by(Sort.Order.desc("expenseDate"), Sort.Order.desc("id")));
        Page<ExpenseEntity> result = expenseRepo.findAll(spec, pageable);
        List<Expense> items = result.getContent().stream().map(JpaFinanceRepositoryAdapter::toExpense).toList();
        return new FinancePage<>(items, page, perPage, result.getTotalElements());
    }

    @Override
    public Optional<OwnerWithdrawal> findWithdrawalByClientUuid(UUID clientUuid) {
        return withdrawalRepo.findByClientUuid(clientUuid).map(JpaFinanceRepositoryAdapter::toWithdrawal);
    }

    @Override
    public OwnerWithdrawal saveWithdrawal(OwnerWithdrawal withdrawal, Instant now) {
        OwnerWithdrawalEntity saved = withdrawalRepo.saveAndFlush(new OwnerWithdrawalEntity(
                withdrawal.clientUuid(),
                withdrawal.requestHash(),
                withdrawal.businessUnitId(),
                withdrawal.amount(),
                withdrawal.withdrawalDate(),
                withdrawal.note(),
                withdrawal.recordedBy(),
                now));
        return toWithdrawal(saved);
    }

    @Override
    public FinancePage<OwnerWithdrawal> searchWithdrawals(
            UUID businessUnitId, LocalDate from, LocalDate to, int page, int perPage) {
        Specification<OwnerWithdrawalEntity> spec = (root, cq, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (businessUnitId != null) {
                predicates.add(cb.equal(root.get("businessUnitId"), businessUnitId));
            }
            if (from != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("withdrawalDate"), from));
            }
            if (to != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("withdrawalDate"), to));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        PageRequest pageable = PageRequest.of(
                page - 1, perPage, Sort.by(Sort.Order.desc("withdrawalDate"), Sort.Order.desc("id")));
        Page<OwnerWithdrawalEntity> result = withdrawalRepo.findAll(spec, pageable);
        List<OwnerWithdrawal> items =
                result.getContent().stream().map(JpaFinanceRepositoryAdapter::toWithdrawal).toList();
        return new FinancePage<>(items, page, perPage, result.getTotalElements());
    }

    @Override
    public Optional<CashTransfer> findTransferByClientUuid(UUID clientUuid) {
        return transferRepo.findByClientUuid(clientUuid).map(JpaFinanceRepositoryAdapter::toTransfer);
    }

    @Override
    public CashTransfer saveTransfer(CashTransfer transfer, Instant now) {
        CashTransferEntity saved = transferRepo.saveAndFlush(new CashTransferEntity(
                transfer.clientUuid(),
                transfer.requestHash(),
                transfer.fromBusinessUnitId(),
                transfer.toBusinessUnitId(),
                transfer.amount(),
                transfer.transferDate(),
                transfer.note(),
                transfer.recordedBy(),
                now));
        return toTransfer(saved);
    }

    @Override
    public FinancePage<CashTransfer> searchTransfers(LocalDate from, LocalDate to, int page, int perPage) {
        Specification<CashTransferEntity> spec = (root, cq, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (from != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("transferDate"), from));
            }
            if (to != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("transferDate"), to));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        PageRequest pageable = PageRequest.of(
                page - 1, perPage, Sort.by(Sort.Order.desc("transferDate"), Sort.Order.desc("id")));
        Page<CashTransferEntity> result = transferRepo.findAll(spec, pageable);
        List<CashTransfer> items = result.getContent().stream().map(JpaFinanceRepositoryAdapter::toTransfer).toList();
        return new FinancePage<>(items, page, perPage, result.getTotalElements());
    }

    private static CashTransaction toTxn(CashTransactionEntity e) {
        return new CashTransaction(
                e.getId(),
                e.getBusinessUnitId(),
                e.getTxnType(),
                e.getAmount(),
                e.getOperationDate(),
                e.getOccurredAt(),
                e.getSourceType(),
                e.getSourceId(),
                e.getCreatedBy(),
                e.getNote());
    }

    private static Expense toExpense(ExpenseEntity e) {
        return new Expense(
                e.getId(),
                e.getClientUuid(),
                e.getRequestHash(),
                e.getBusinessUnitId(),
                e.getAmount(),
                e.getExpenseDate(),
                e.getDescription(),
                e.getRecordedBy());
    }

    private static OwnerWithdrawal toWithdrawal(OwnerWithdrawalEntity e) {
        return new OwnerWithdrawal(
                e.getId(),
                e.getClientUuid(),
                e.getRequestHash(),
                e.getBusinessUnitId(),
                e.getAmount(),
                e.getWithdrawalDate(),
                e.getNote(),
                e.getRecordedBy());
    }

    private static CashTransfer toTransfer(CashTransferEntity e) {
        return new CashTransfer(
                e.getId(),
                e.getClientUuid(),
                e.getRequestHash(),
                e.getFromBusinessUnitId(),
                e.getToBusinessUnitId(),
                e.getAmount(),
                e.getTransferDate(),
                e.getNote(),
                e.getRecordedBy());
    }
}
