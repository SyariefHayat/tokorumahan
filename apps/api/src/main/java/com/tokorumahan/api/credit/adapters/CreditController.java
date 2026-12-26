package com.tokorumahan.api.credit.adapters;

import com.tokorumahan.api.auth.AuthenticatedSession;
import com.tokorumahan.api.credit.application.CreditService;
import com.tokorumahan.api.credit.domain.CreatePaymentResult;
import com.tokorumahan.api.credit.domain.CreditPage;
import com.tokorumahan.api.credit.domain.Customer;
import com.tokorumahan.api.credit.domain.CustomerReceivableSummaryView;
import com.tokorumahan.api.credit.domain.Receivable;
import com.tokorumahan.api.credit.domain.ReceivablePayment;
import com.tokorumahan.contract.api.BonPiutangApi;
import com.tokorumahan.contract.api.PelangganApi;
import com.tokorumahan.contract.model.CreateCustomer201Response;
import com.tokorumahan.contract.model.CreateCustomerRequest;
import com.tokorumahan.contract.model.CreateReceivablePayment201Response;
import com.tokorumahan.contract.model.CreateReceivablePaymentRequest;
import com.tokorumahan.contract.model.CreateReceivablePaymentRequestAllocationsInner;
import com.tokorumahan.contract.model.GetReceivableById200Response;
import com.tokorumahan.contract.model.ListCustomers200Response;
import com.tokorumahan.contract.model.ListCustomers200ResponseDataInner;
import com.tokorumahan.contract.model.ListCustomers200ResponseDataInnerTotalReceivableByUnitInner;
import com.tokorumahan.contract.model.ListReceivablePayments200Response;
import com.tokorumahan.contract.model.ListReceivablePayments200ResponseDataInner;
import com.tokorumahan.contract.model.ListReceivablePayments200ResponseDataInnerAllocationsInner;
import com.tokorumahan.contract.model.ListReceivablePayments200ResponseDataInnerUnitBreakdownInner;
import com.tokorumahan.contract.model.ListReceivableSummary200Response;
import com.tokorumahan.contract.model.ListReceivableSummary200ResponseDataInner;
import com.tokorumahan.contract.model.ListReceivables200Response;
import com.tokorumahan.contract.model.ListReceivables200ResponseDataInner;
import com.tokorumahan.contract.model.ListReceivables200ResponseDataInnerPaymentsInner;
import com.tokorumahan.contract.model.UpdateCustomerRequest;
import com.tokorumahan.contract.model.UsersGet200ResponseMeta;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import org.openapitools.jackson.nullable.JsonNullable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class CreditController implements PelangganApi, BonPiutangApi {

    private final CreditService creditService;

    public CreditController(CreditService creditService) {
        this.creditService = creditService;
    }

    @Override
    public ResponseEntity<ListCustomers200Response> listCustomers(
            String q, Boolean isActive, Integer page, Integer perPage) {
        int safePage = page == null ? 1 : page;
        int safePerPage = perPage == null ? 25 : perPage;
        CreditPage<Customer> result = creditService.listCustomers(
                currentSession(), q, isActive, safePage, safePerPage);
        List<ListCustomers200ResponseDataInner> dtos = result.items().stream()
                .map(CreditController::toCustomerDto)
                .toList();
        UsersGet200ResponseMeta meta = new UsersGet200ResponseMeta(
                result.page(), result.perPage(), Math.toIntExact(result.total()));
        return ResponseEntity.ok(new ListCustomers200Response(dtos, meta));
    }

    @Override
    public ResponseEntity<CreateCustomer201Response> createCustomer(CreateCustomerRequest request) {
        Customer created = creditService.createCustomer(
                currentSession(),
                request.getName(),
                unwrap(request.getPhone()),
                unwrap(request.getAddress()),
                unwrap(request.getNote()));
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new CreateCustomer201Response(toCustomerDto(created)));
    }

    @Override
    public ResponseEntity<CreateCustomer201Response> getCustomerById(Long id) {
        Customer customer = creditService.getCustomerById(currentSession(), id);
        return ResponseEntity.ok(new CreateCustomer201Response(toCustomerDto(customer)));
    }

    @Override
    public ResponseEntity<CreateCustomer201Response> updateCustomer(Long id, UpdateCustomerRequest request) {
        Customer updated = creditService.updateCustomer(
                currentSession(),
                id,
                unwrap(request.getName()),
                unwrap(request.getPhone()),
                unwrap(request.getAddress()),
                unwrap(request.getNote()),
                unwrap(request.getIsActive()));
        return ResponseEntity.ok(new CreateCustomer201Response(toCustomerDto(updated)));
    }

    @Override
    public ResponseEntity<ListReceivables200Response> listReceivables(
            UUID businessUnitId, Long customerId, String status, Integer page, Integer perPage) {
        int safePage = page == null ? 1 : page;
        int safePerPage = perPage == null ? 25 : perPage;
        CreditPage<Receivable> result = creditService.listReceivables(
                currentSession(), businessUnitId, customerId, status, safePage, safePerPage);
        List<ListReceivables200ResponseDataInner> dtos = result.items().stream()
                .map(CreditController::toReceivableDto)
                .toList();
        UsersGet200ResponseMeta meta = new UsersGet200ResponseMeta(
                result.page(), result.perPage(), Math.toIntExact(result.total()));
        return ResponseEntity.ok(new ListReceivables200Response(dtos, meta));
    }

    @Override
    public ResponseEntity<ListReceivableSummary200Response> listReceivableSummary(
            UUID businessUnitId, Integer page, Integer perPage) {
        int safePage = page == null ? 1 : page;
        int safePerPage = perPage == null ? 25 : perPage;
        CreditPage<CustomerReceivableSummaryView> result = creditService.listReceivableSummary(
                currentSession(), businessUnitId, safePage, safePerPage);
        List<ListReceivableSummary200ResponseDataInner> dtos = result.items().stream()
                .map(s -> new ListReceivableSummary200ResponseDataInner(
                        s.businessUnitId(), s.customerId(), s.customerName(), s.openReceivables(), s.totalRemaining()))
                .toList();
        UsersGet200ResponseMeta meta = new UsersGet200ResponseMeta(
                result.page(), result.perPage(), Math.toIntExact(result.total()));
        return ResponseEntity.ok(new ListReceivableSummary200Response(dtos, meta));
    }

    @Override
    public ResponseEntity<GetReceivableById200Response> getReceivableById(Long id) {
        Receivable rec = creditService.getReceivableById(currentSession(), id);
        return ResponseEntity.ok(new GetReceivableById200Response(toReceivableDto(rec)));
    }

    @Override
    public ResponseEntity<CreateReceivablePayment201Response> createReceivablePayment(
            CreateReceivablePaymentRequest request) {
        List<CreditService.ManualAllocationInput> manual = request.getAllocations() == null
                ? List.of()
                : request.getAllocations().stream()
                        .map(CreditController::toManualAllocation)
                        .toList();

        CreatePaymentResult result = creditService.recordPayment(
                currentSession(),
                request.getClientUuid(),
                unwrap(request.getBusinessUnitId()),
                request.getCustomerId(),
                request.getAmount(),
                unwrap(request.getPreferredReceivableId()),
                manual,
                unwrap(request.getNote()));

        HttpStatus status = result.idempotentReplay() ? HttpStatus.OK : HttpStatus.CREATED;
        return ResponseEntity.status(status)
                .body(new CreateReceivablePayment201Response(toPaymentDto(result.payment())));
    }

    @Override
    public ResponseEntity<ListReceivablePayments200Response> listReceivablePayments(
            UUID businessUnitId, Long customerId, LocalDate from, LocalDate to, Integer page, Integer perPage) {
        int safePage = page == null ? 1 : page;
        int safePerPage = perPage == null ? 25 : perPage;
        CreditPage<ReceivablePayment> result = creditService.listPayments(
                currentSession(), businessUnitId, customerId, from, to, safePage, safePerPage);
        List<ListReceivablePayments200ResponseDataInner> dtos = result.items().stream()
                .map(CreditController::toPaymentDto)
                .toList();
        UsersGet200ResponseMeta meta = new UsersGet200ResponseMeta(
                result.page(), result.perPage(), Math.toIntExact(result.total()));
        return ResponseEntity.ok(new ListReceivablePayments200Response(dtos, meta));
    }

    private static AuthenticatedSession currentSession() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof AuthenticatedSession session) {
            return session;
        }
        return null;
    }

    private static <T> T unwrap(JsonNullable<T> nullable) {
        return (nullable != null && nullable.isPresent()) ? nullable.get() : null;
    }

    private static OffsetDateTime toOffset(Instant instant) {
        return instant == null ? null : instant.atOffset(ZoneOffset.UTC);
    }

    private static CreditService.ManualAllocationInput toManualAllocation(
            CreateReceivablePaymentRequestAllocationsInner raw) {
        return new CreditService.ManualAllocationInput(
                raw.getReceivableId() == null ? 0L : raw.getReceivableId(),
                raw.getAmount() == null ? 0L : raw.getAmount());
    }

    private static ListCustomers200ResponseDataInner toCustomerDto(Customer c) {
        List<ListCustomers200ResponseDataInnerTotalReceivableByUnitInner> balances = c.totalReceivableByUnit().stream()
                .map(b -> new ListCustomers200ResponseDataInnerTotalReceivableByUnitInner(
                        b.businessUnitId(), b.remaining()))
                .toList();
        ListCustomers200ResponseDataInner dto =
                new ListCustomers200ResponseDataInner(c.id(), c.name(), c.active(), balances);
        dto.setPhone(JsonNullable.of(c.phone()));
        dto.setAddress(JsonNullable.of(c.address()));
        dto.setNote(JsonNullable.of(c.note()));
        return dto;
    }

    private static ListReceivables200ResponseDataInner toReceivableDto(Receivable r) {
        List<ListReceivables200ResponseDataInnerPaymentsInner> payments = r.payments().stream()
                .map(p -> new ListReceivables200ResponseDataInnerPaymentsInner(
                        p.paymentId(), p.amount(), toOffset(p.paidAt())))
                .toList();
        return new ListReceivables200ResponseDataInner(
                r.id(),
                r.businessUnitId(),
                r.customerId(),
                r.customerName(),
                r.saleId(),
                r.saleNumber(),
                r.originalAmount(),
                r.paidAmount(),
                r.remainingAmount(),
                ListReceivables200ResponseDataInner.StatusEnum.fromValue(r.status()),
                toOffset(r.createdAt()),
                payments);
    }

    private static ListReceivablePayments200ResponseDataInner toPaymentDto(ReceivablePayment p) {
        List<ListReceivablePayments200ResponseDataInnerAllocationsInner> allocs = p.allocations().stream()
                .map(a -> new ListReceivablePayments200ResponseDataInnerAllocationsInner(
                        a.receivableId(), a.businessUnitId(), a.amount()))
                .toList();
        List<ListReceivablePayments200ResponseDataInnerUnitBreakdownInner> breakdown = p.unitBreakdown().stream()
                .map(u -> new ListReceivablePayments200ResponseDataInnerUnitBreakdownInner(
                        u.businessUnitId(), u.amount()))
                .toList();
        ListReceivablePayments200ResponseDataInner dto = new ListReceivablePayments200ResponseDataInner(
                p.id(),
                p.clientUuid(),
                p.businessUnitId(),
                p.customerId(),
                p.customerName(),
                p.amount(),
                toOffset(p.paidAt()),
                p.receivedBy(),
                allocs,
                breakdown,
                p.remainingCustomerTotal());
        dto.setNote(JsonNullable.of(p.note()));
        return dto;
    }
}
