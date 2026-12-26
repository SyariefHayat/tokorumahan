package com.tokorumahan.api.credit.domain;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Port persistensi modul Credit (tanpa ketergantungan Spring/JPA). */
public interface CreditRepository {

    CreditPage<Customer> searchCustomers(String query, Boolean active, int page, int perPage);

    Optional<Customer> findCustomerById(long customerId);

    Customer createCustomer(String name, String phone, String address, String note, long actorUserId, Instant now);

    Customer updateCustomer(
            long customerId,
            String name,
            String phone,
            String address,
            String note,
            Boolean active,
            long actorUserId,
            Instant now);

    Optional<Receivable> findReceivableById(long receivableId);

    Optional<Receivable> findReceivableBySaleId(long saleId);

    List<Receivable> findOpenReceivablesByCustomerOldestFirst(long customerId);

    CreditPage<Receivable> searchReceivables(
            UUID businessUnitId, Long customerId, String status, int page, int perPage);

    CreditPage<CustomerReceivableSummaryView> summarizeOpenReceivables(
            UUID businessUnitId, int page, int perPage);

    long sumOpenReceivablesByCustomer(long customerId);

    long sumOpenReceivables(UUID businessUnitId);

    Receivable createReceivable(
            UUID businessUnitId,
            long customerId,
            long saleId,
            String saleNumber,
            long originalAmount,
            Instant createdAt);

    Receivable updateReceivableForSaleCorrection(
            long receivableId, long newOriginalAmount, long newCustomerId, Instant now);

    Receivable markReceivableCancelled(long receivableId, Instant now);

    Optional<ReceivablePayment> findPaymentGroupByClientUuid(UUID clientUuid);

    CreditPage<ReceivablePayment> searchPayments(
            UUID businessUnitId,
            Long customerId,
            Instant fromInclusive,
            Instant toExclusive,
            int page,
            int perPage);

    /**
     * Menyimpan baris penerimaan per unit usaha asal bon beserta seluruh alokasi dan memperbarui
     * saldo piutang terdampak secara atomik. Mengembalikan hasil gabungan plus daftar paymentId per unit.
     */
    RecordedPaymentBatch recordPaymentBatch(
            UUID clientUuid,
            String requestHash,
            long customerId,
            String customerName,
            Instant paidAt,
            long receivedBy,
            String note,
            List<UnitAllocationGroup> unitGroups,
            Instant now);

    record UnitAllocationGroup(
            UUID businessUnitId,
            long unitAmount,
            List<ReceivablePayment.AllocationDetail> allocations) {}

    record RecordedUnitPayment(long paymentId, UUID businessUnitId, long amount) {}

    record RecordedPaymentBatch(
            ReceivablePayment responsePayment,
            List<RecordedUnitPayment> recordedUnitPayments) {}
}
