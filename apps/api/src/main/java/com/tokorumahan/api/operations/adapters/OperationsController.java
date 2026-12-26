package com.tokorumahan.api.operations.adapters;

import com.tokorumahan.api.auth.AuthenticatedSession;
import com.tokorumahan.api.operations.application.OperationsService;
import com.tokorumahan.api.operations.domain.ClosingSummary;
import com.tokorumahan.api.operations.domain.DailyOperation;
import com.tokorumahan.api.operations.domain.DailyOperationCorrection;
import com.tokorumahan.api.operations.domain.OperationsPage;
import com.tokorumahan.contract.api.OperasionalHarianApi;
import com.tokorumahan.contract.model.CloseDailyOperationRequest;
import com.tokorumahan.contract.model.CorrectDailyOperationRequest;
import com.tokorumahan.contract.model.CreateSale201ResponseDataCorrectionsInner;
import com.tokorumahan.contract.model.GetClosingSummary200Response;
import com.tokorumahan.contract.model.GetClosingSummary200ResponseData;
import com.tokorumahan.contract.model.ListDailyOperations200Response;
import com.tokorumahan.contract.model.ListDailyOperations200ResponseDataInner;
import com.tokorumahan.contract.model.MarkNonOperationalRequest;
import com.tokorumahan.contract.model.OpenDailyOperation201Response;
import com.tokorumahan.contract.model.OpenDailyOperationRequest;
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
public class OperationsController implements OperasionalHarianApi {

    private final OperationsService operationsService;

    public OperationsController(OperationsService operationsService) {
        this.operationsService = operationsService;
    }

    @Override
    public ResponseEntity<ListDailyOperations200Response> listDailyOperations(
            UUID businessUnitId, LocalDate from, LocalDate to, Integer page, Integer perPage) {
        int safePage = page == null ? 1 : page;
        int safePerPage = perPage == null ? 25 : perPage;
        OperationsPage<DailyOperation> result = operationsService.listDailyOperations(
                currentSession(), businessUnitId, from, to, safePage, safePerPage);
        List<ListDailyOperations200ResponseDataInner> dtos = result.items().stream()
                .map(OperationsController::toDto)
                .toList();
        UsersGet200ResponseMeta meta = new UsersGet200ResponseMeta(
                result.page(), result.perPage(), Math.toIntExact(result.total()));
        return ResponseEntity.ok(new ListDailyOperations200Response(dtos, meta));
    }

    @Override
    public ResponseEntity<OpenDailyOperation201Response> openDailyOperation(OpenDailyOperationRequest request) {
        DailyOperation opened = operationsService.openDailyOperation(
                currentSession(),
                request.getBusinessUnitId(),
                request.getOperationDate(),
                request.getOpeningBalance(),
                unwrap(request.getNote()));
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new OpenDailyOperation201Response(toDto(opened)));
    }

    @Override
    public ResponseEntity<OpenDailyOperation201Response> markNonOperational(MarkNonOperationalRequest request) {
        DailyOperation marked = operationsService.markNonOperational(
                currentSession(),
                request.getBusinessUnitId(),
                request.getOperationDate(),
                unwrap(request.getNote()));
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new OpenDailyOperation201Response(toDto(marked)));
    }

    @Override
    public ResponseEntity<GetClosingSummary200Response> getClosingSummary(Long id) {
        ClosingSummary summary = operationsService.getClosingSummary(currentSession(), id);
        GetClosingSummary200ResponseData data = new GetClosingSummary200ResponseData(
                summary.dailyOperationId(),
                summary.businessUnitId(),
                summary.operationDate(),
                summary.openingBalance(),
                summary.transactionCount(),
                summary.totalSales(),
                summary.cashReceived(),
                summary.receivablePayments(),
                summary.bonCreated(),
                summary.expenses(),
                summary.ownerWithdrawals(),
                summary.stockPurchases(),
                summary.transfersNet(),
                summary.expectedCash(),
                summary.lowOrEmptyStockCount(),
                summary.pendingSyncCount());
        return ResponseEntity.ok(new GetClosingSummary200Response(data));
    }

    @Override
    public ResponseEntity<OpenDailyOperation201Response> closeDailyOperation(
            Long id, CloseDailyOperationRequest request) {
        DailyOperation closed = operationsService.closeDailyOperation(
                currentSession(),
                id,
                request.getPhysicalCash(),
                unwrap(request.getDifferenceReason()),
                request.getConfirmPendingSync());
        return ResponseEntity.ok(new OpenDailyOperation201Response(toDto(closed)));
    }

    @Override
    public ResponseEntity<OpenDailyOperation201Response> correctDailyOperation(
            Long id, CorrectDailyOperationRequest request) {
        DailyOperation corrected = operationsService.correctDailyOperation(
                currentSession(),
                id,
                request.getReason(),
                unwrap(request.getOpeningBalance()),
                unwrap(request.getPhysicalCash()),
                unwrap(request.getDifferenceReason()));
        return ResponseEntity.ok(new OpenDailyOperation201Response(toDto(corrected)));
    }

    private static ListDailyOperations200ResponseDataInner toDto(DailyOperation op) {
        List<CreateSale201ResponseDataCorrectionsInner> corrections = op.corrections().stream()
                .map(OperationsController::toCorrectionDto)
                .toList();
        ListDailyOperations200ResponseDataInner dto = new ListDailyOperations200ResponseDataInner(
                op.id(),
                op.businessUnitId(),
                op.operationDate(),
                ListDailyOperations200ResponseDataInner.StatusEnum.fromValue(op.status()),
                op.openingBalance(),
                op.openedBy(),
                toOffset(op.openedAt()),
                corrections);
        dto.setExpectedCash(JsonNullable.of(op.expectedCash()));
        dto.setPhysicalCash(JsonNullable.of(op.physicalCash()));
        dto.setCashDifference(JsonNullable.of(op.cashDifference()));
        dto.setDifferenceReason(JsonNullable.of(op.differenceReason()));
        dto.setNote(JsonNullable.of(op.note()));
        dto.setClosedBy(JsonNullable.of(op.closedBy()));
        dto.setClosedAt(JsonNullable.of(op.closedAt() == null ? null : toOffset(op.closedAt())));
        return dto;
    }

    private static CreateSale201ResponseDataCorrectionsInner toCorrectionDto(DailyOperationCorrection c) {
        return new CreateSale201ResponseDataCorrectionsInner(
                c.id(),
                c.reason(),
                c.beforeState(),
                c.afterState(),
                c.correctedBy(),
                toOffset(c.correctedAt()));
    }

    private static OffsetDateTime toOffset(Instant instant) {
        return instant.atOffset(ZoneOffset.UTC);
    }

    private static <T> T unwrap(JsonNullable<T> nullable) {
        return nullable != null && nullable.isPresent() ? nullable.get() : null;
    }

    private static AuthenticatedSession currentSession() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof AuthenticatedSession session) {
            return session;
        }
        return null;
    }
}
