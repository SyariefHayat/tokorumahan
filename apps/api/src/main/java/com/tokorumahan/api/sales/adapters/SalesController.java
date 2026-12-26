package com.tokorumahan.api.sales.adapters;

import com.tokorumahan.api.auth.AuthenticatedSession;
import com.tokorumahan.api.sales.application.SalesService;
import com.tokorumahan.api.sales.domain.CreateSaleResult;
import com.tokorumahan.api.sales.domain.Sale;
import com.tokorumahan.api.sales.domain.SaleCorrection;
import com.tokorumahan.api.sales.domain.SaleItem;
import com.tokorumahan.api.sales.domain.SaleItemAllocation;
import com.tokorumahan.api.sales.domain.SalePage;
import com.tokorumahan.api.sales.domain.SaleSummaryView;
import com.tokorumahan.contract.api.PenjualanApi;
import com.tokorumahan.contract.model.CancelSaleRequest;
import com.tokorumahan.contract.model.CorrectSaleRequest;
import com.tokorumahan.contract.model.CreateSale201Response;
import com.tokorumahan.contract.model.CreateSale201ResponseData;
import com.tokorumahan.contract.model.CreateSale201ResponseDataCashier;
import com.tokorumahan.contract.model.CreateSale201ResponseDataCorrectionsInner;
import com.tokorumahan.contract.model.CreateSale201ResponseDataItemsInner;
import com.tokorumahan.contract.model.CreateSale201ResponseDataItemsInnerAllocationsInner;
import com.tokorumahan.contract.model.CreateSale201ResponseDataPayment;
import com.tokorumahan.contract.model.CreateSaleRequest;
import com.tokorumahan.contract.model.CreateSaleRequestItemsInner;
import com.tokorumahan.contract.model.CreateSaleRequestPayment;
import com.tokorumahan.contract.model.ListSales200Response;
import com.tokorumahan.contract.model.ListSales200ResponseDataInner;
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
public class SalesController implements PenjualanApi {

    private final SalesService salesService;

    public SalesController(SalesService salesService) {
        this.salesService = salesService;
    }

    @Override
    public ResponseEntity<CreateSale201Response> createSale(CreateSaleRequest request) {
        AuthenticatedSession session = currentSession();
        List<SalesService.CartItemInput> items = request.getItems() == null
                ? List.of()
                : request.getItems().stream().map(SalesController::toCartItem).toList();
        SalesService.PaymentInput payment = toPaymentInput(request.getPayment());

        CreateSaleResult result = salesService.createSale(
                session,
                request.getClientUuid(),
                request.getBusinessUnitId(),
                unwrap(request.getDeviceId()),
                unwrap(request.getNote()),
                items,
                payment);

        HttpStatus status = result.idempotentReplay() ? HttpStatus.OK : HttpStatus.CREATED;
        boolean includeCost = session != null && session.isOwner();
        return ResponseEntity.status(status)
                .body(new CreateSale201Response(toSaleDto(result.sale(), includeCost)));
    }

    @Override
    public ResponseEntity<ListSales200Response> listSales(
            UUID businessUnitId,
            LocalDate from,
            LocalDate to,
            String saleNumber,
            Long productId,
            Long customerId,
            Long cashierId,
            String status,
            Integer page,
            Integer perPage) {
        int safePage = page == null ? 1 : page;
        int safePerPage = perPage == null ? 25 : perPage;
        SalePage<SaleSummaryView> result = salesService.listSales(
                currentSession(),
                businessUnitId,
                from,
                to,
                saleNumber,
                productId,
                customerId,
                cashierId,
                status,
                safePage,
                safePerPage);

        List<ListSales200ResponseDataInner> dtos = result.items().stream()
                .map(SalesController::toSummaryDto)
                .toList();
        UsersGet200ResponseMeta meta = new UsersGet200ResponseMeta(
                result.page(), result.perPage(), Math.toIntExact(result.total()));
        return ResponseEntity.ok(new ListSales200Response(dtos, meta));
    }

    @Override
    public ResponseEntity<CreateSale201Response> getSaleById(Long id) {
        AuthenticatedSession session = currentSession();
        Sale sale = salesService.getSaleById(session, id);
        boolean includeCost = session != null && session.isOwner();
        return ResponseEntity.ok(new CreateSale201Response(toSaleDto(sale, includeCost)));
    }

    @Override
    public ResponseEntity<CreateSale201Response> cancelSale(Long id, CancelSaleRequest cancelSaleRequest) {
        AuthenticatedSession session = currentSession();
        Sale sale = salesService.cancelSale(session, id, cancelSaleRequest.getReason());
        boolean includeCost = session != null && session.isOwner();
        return ResponseEntity.ok(new CreateSale201Response(toSaleDto(sale, includeCost)));
    }

    @Override
    public ResponseEntity<CreateSale201Response> correctSale(Long id, CorrectSaleRequest correctSaleRequest) {
        AuthenticatedSession session = currentSession();
        List<SalesService.CartItemInput> items = correctSaleRequest.getItems() == null
                ? List.of()
                : correctSaleRequest.getItems().stream().map(SalesController::toCartItem).toList();
        SalesService.PaymentInput payment = toPaymentInput(correctSaleRequest.getPayment());

        Sale sale = salesService.correctSale(session, id, correctSaleRequest.getReason(), items, payment);
        boolean includeCost = session != null && session.isOwner();
        return ResponseEntity.ok(new CreateSale201Response(toSaleDto(sale, includeCost)));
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

    private static SalesService.CartItemInput toCartItem(CreateSaleRequestItemsInner raw) {
        return new SalesService.CartItemInput(
                raw.getProductId() == null ? 0L : raw.getProductId(),
                raw.getQuantity(),
                unwrap(raw.getPreferredBatchId()));
    }

    private static SalesService.PaymentInput toPaymentInput(CreateSaleRequestPayment raw) {
        if (raw == null) {
            return null;
        }
        return new SalesService.PaymentInput(
                raw.getCashAmount(),
                unwrap(raw.getCashReceived()),
                unwrap(raw.getCustomerId()),
                unwrap(raw.getCustomerName()));
    }

    private static OffsetDateTime toOffset(Instant instant) {
        return instant == null ? null : instant.atOffset(ZoneOffset.UTC);
    }

    private static ListSales200ResponseDataInner toSummaryDto(SaleSummaryView s) {
        ListSales200ResponseDataInner dto = new ListSales200ResponseDataInner(
                s.id(),
                s.saleNumber(),
                s.businessUnitId(),
                s.cashierId(),
                s.cashierName(),
                toOffset(s.soldAt()),
                s.totalAmount(),
                s.cashAmount(),
                s.bonAmount(),
                ListSales200ResponseDataInner.StatusEnum.fromValue(s.status()),
                s.correctionCount());
        dto.setCustomerId(JsonNullable.of(s.customerId()));
        dto.setCustomerName(JsonNullable.of(s.customerName()));
        return dto;
    }

    private static CreateSale201ResponseData toSaleDto(Sale s, boolean includeCost) {
        CreateSale201ResponseDataCashier cashier =
                new CreateSale201ResponseDataCashier(s.cashierId(), s.cashierName());
        List<CreateSale201ResponseDataItemsInner> items = s.items().stream()
                .map(i -> toItemDto(i, includeCost))
                .toList();
        CreateSale201ResponseDataPayment payment = new CreateSale201ResponseDataPayment(
                s.payment().cashAmount(),
                s.payment().cashReceived(),
                s.payment().changeAmount(),
                s.payment().bonAmount());
        List<CreateSale201ResponseDataCorrectionsInner> corrections = s.corrections().stream()
                .map(SalesController::toCorrectionDto)
                .toList();

        CreateSale201ResponseData dto = new CreateSale201ResponseData(
                s.id(),
                s.saleNumber(),
                s.clientUuid(),
                s.businessUnitId(),
                toOffset(s.soldAt()),
                cashier,
                s.totalAmount(),
                CreateSale201ResponseData.StatusEnum.fromValue(s.status()),
                items,
                payment,
                s.stockReviewFlagged(),
                corrections);
        dto.setDeviceId(JsonNullable.of(s.deviceId()));
        dto.setNote(JsonNullable.of(s.note()));
        dto.setCustomerId(JsonNullable.of(s.customerId()));
        dto.setCustomerName(JsonNullable.of(s.customerName()));
        dto.setReceivableId(JsonNullable.of(s.receivableId()));
        dto.setCancellationReason(JsonNullable.of(s.cancellationReason()));
        dto.setCancelledBy(JsonNullable.of(s.cancelledBy()));
        dto.setCancelledAt(JsonNullable.of(toOffset(s.cancelledAt())));
        return dto;
    }

    private static CreateSale201ResponseDataItemsInner toItemDto(SaleItem item, boolean includeCost) {
        List<CreateSale201ResponseDataItemsInnerAllocationsInner> allocs = item.allocations().stream()
                .map(a -> toAllocationDto(a, includeCost))
                .toList();
        return new CreateSale201ResponseDataItemsInner(
                item.productId(),
                item.productName(),
                item.quantity(),
                item.subtotal(),
                allocs);
    }

    private static CreateSale201ResponseDataItemsInnerAllocationsInner toAllocationDto(
            SaleItemAllocation alloc,
            boolean includeCost) {
        CreateSale201ResponseDataItemsInnerAllocationsInner dto =
                new CreateSale201ResponseDataItemsInnerAllocationsInner(
                        alloc.batchId(),
                        alloc.quantity(),
                        alloc.unitPrice(),
                        alloc.lineTotal());
        // CON-10: harga modal hanya boleh dilihat Pemilik; selalu null untuk Kasir.
        dto.setUnitCost(JsonNullable.of(includeCost ? alloc.unitCost() : null));
        return dto;
    }

    private static CreateSale201ResponseDataCorrectionsInner toCorrectionDto(SaleCorrection c) {
        return new CreateSale201ResponseDataCorrectionsInner(
                c.id(),
                c.reason(),
                c.beforeState(),
                c.afterState(),
                c.correctedBy(),
                toOffset(c.correctedAt()));
    }
}
