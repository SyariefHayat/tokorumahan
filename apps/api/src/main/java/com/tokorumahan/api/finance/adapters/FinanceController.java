package com.tokorumahan.api.finance.adapters;

import com.tokorumahan.api.auth.AuthenticatedSession;
import com.tokorumahan.api.finance.UnitCashSummary;
import com.tokorumahan.api.finance.application.FinanceService;
import com.tokorumahan.api.finance.domain.CashTransaction;
import com.tokorumahan.api.finance.domain.CashTransfer;
import com.tokorumahan.api.finance.domain.Expense;
import com.tokorumahan.api.finance.domain.FinancePage;
import com.tokorumahan.api.finance.domain.IdempotentResult;
import com.tokorumahan.api.finance.domain.OwnerWithdrawal;
import com.tokorumahan.contract.api.KeuanganApi;
import com.tokorumahan.contract.model.CreateCashTransfer201Response;
import com.tokorumahan.contract.model.CreateCashTransferRequest;
import com.tokorumahan.contract.model.CreateExpense201Response;
import com.tokorumahan.contract.model.CreateExpenseRequest;
import com.tokorumahan.contract.model.CreateOwnerWithdrawal201Response;
import com.tokorumahan.contract.model.CreateOwnerWithdrawalRequest;
import com.tokorumahan.contract.model.ListCashBalances200Response;
import com.tokorumahan.contract.model.ListCashBalances200ResponseDataInner;
import com.tokorumahan.contract.model.ListCashTransactions200Response;
import com.tokorumahan.contract.model.ListCashTransactions200ResponseDataInner;
import com.tokorumahan.contract.model.ListCashTransfers200Response;
import com.tokorumahan.contract.model.ListCashTransfers200ResponseDataInner;
import com.tokorumahan.contract.model.ListExpenses200Response;
import com.tokorumahan.contract.model.ListExpenses200ResponseDataInner;
import com.tokorumahan.contract.model.ListOwnerWithdrawals200Response;
import com.tokorumahan.contract.model.ListOwnerWithdrawals200ResponseDataInner;
import com.tokorumahan.contract.model.UsersGet200ResponseMeta;
import java.time.LocalDate;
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
public class FinanceController implements KeuanganApi {

    private final FinanceService financeService;

    public FinanceController(FinanceService financeService) {
        this.financeService = financeService;
    }

    @Override
    public ResponseEntity<ListCashBalances200Response> listCashBalances(LocalDate from, LocalDate to) {
        List<UnitCashSummary> balances = financeService.listCashBalances(currentSession(), from, to);
        List<ListCashBalances200ResponseDataInner> dtos = balances.stream()
                .map(FinanceController::toBalanceDto)
                .toList();
        UsersGet200ResponseMeta meta = new UsersGet200ResponseMeta(1, dtos.size(), dtos.size());
        return ResponseEntity.ok(new ListCashBalances200Response(dtos, meta));
    }

    @Override
    public ResponseEntity<ListCashTransactions200Response> listCashTransactions(
            UUID businessUnitId, String txnType, LocalDate from, LocalDate to, Integer page, Integer perPage) {
        int safePage = page == null ? 1 : page;
        int safePerPage = perPage == null ? 25 : perPage;
        FinancePage<CashTransaction> result = financeService.listCashTransactions(
                currentSession(), businessUnitId, txnType, from, to, safePage, safePerPage);
        List<ListCashTransactions200ResponseDataInner> dtos = result.items().stream()
                .map(FinanceController::toTxnDto)
                .toList();
        UsersGet200ResponseMeta meta = new UsersGet200ResponseMeta(
                result.page(), result.perPage(), Math.toIntExact(result.total()));
        return ResponseEntity.ok(new ListCashTransactions200Response(dtos, meta));
    }

    @Override
    public ResponseEntity<CreateExpense201Response> createExpense(CreateExpenseRequest request) {
        IdempotentResult<Expense> result = financeService.recordExpense(
                currentSession(),
                request.getClientUuid(),
                request.getBusinessUnitId(),
                request.getAmount(),
                request.getExpenseDate(),
                request.getDescription());
        HttpStatus status = result.idempotentReplay() ? HttpStatus.OK : HttpStatus.CREATED;
        return ResponseEntity.status(status)
                .body(new CreateExpense201Response(toExpenseDto(result.value())));
    }

    @Override
    public ResponseEntity<ListExpenses200Response> listExpenses(
            UUID businessUnitId, LocalDate from, LocalDate to, Integer page, Integer perPage) {
        int safePage = page == null ? 1 : page;
        int safePerPage = perPage == null ? 25 : perPage;
        FinancePage<Expense> result = financeService.listExpenses(
                currentSession(), businessUnitId, from, to, safePage, safePerPage);
        List<ListExpenses200ResponseDataInner> dtos = result.items().stream()
                .map(FinanceController::toExpenseDto)
                .toList();
        UsersGet200ResponseMeta meta = new UsersGet200ResponseMeta(
                result.page(), result.perPage(), Math.toIntExact(result.total()));
        return ResponseEntity.ok(new ListExpenses200Response(dtos, meta));
    }

    @Override
    public ResponseEntity<CreateOwnerWithdrawal201Response> createOwnerWithdrawal(
            CreateOwnerWithdrawalRequest request) {
        IdempotentResult<OwnerWithdrawal> result = financeService.recordWithdrawal(
                currentSession(),
                request.getClientUuid(),
                request.getBusinessUnitId(),
                request.getAmount(),
                request.getWithdrawalDate(),
                unwrap(request.getNote()));
        HttpStatus status = result.idempotentReplay() ? HttpStatus.OK : HttpStatus.CREATED;
        return ResponseEntity.status(status)
                .body(new CreateOwnerWithdrawal201Response(toWithdrawalDto(result.value())));
    }

    @Override
    public ResponseEntity<ListOwnerWithdrawals200Response> listOwnerWithdrawals(
            UUID businessUnitId, LocalDate from, LocalDate to, Integer page, Integer perPage) {
        int safePage = page == null ? 1 : page;
        int safePerPage = perPage == null ? 25 : perPage;
        FinancePage<OwnerWithdrawal> result = financeService.listWithdrawals(
                currentSession(), businessUnitId, from, to, safePage, safePerPage);
        List<ListOwnerWithdrawals200ResponseDataInner> dtos = result.items().stream()
                .map(FinanceController::toWithdrawalDto)
                .toList();
        UsersGet200ResponseMeta meta = new UsersGet200ResponseMeta(
                result.page(), result.perPage(), Math.toIntExact(result.total()));
        return ResponseEntity.ok(new ListOwnerWithdrawals200Response(dtos, meta));
    }

    @Override
    public ResponseEntity<CreateCashTransfer201Response> createCashTransfer(CreateCashTransferRequest request) {
        IdempotentResult<CashTransfer> result = financeService.recordTransfer(
                currentSession(),
                unwrap(request.getClientUuid()),
                request.getFromBusinessUnitId(),
                request.getToBusinessUnitId(),
                request.getAmount(),
                request.getTransferDate(),
                unwrap(request.getNote()));
        HttpStatus status = result.idempotentReplay() ? HttpStatus.OK : HttpStatus.CREATED;
        return ResponseEntity.status(status)
                .body(new CreateCashTransfer201Response(toTransferDto(result.value())));
    }

    @Override
    public ResponseEntity<ListCashTransfers200Response> listCashTransfers(
            LocalDate from, LocalDate to, Integer page, Integer perPage) {
        int safePage = page == null ? 1 : page;
        int safePerPage = perPage == null ? 25 : perPage;
        FinancePage<CashTransfer> result = financeService.listTransfers(
                currentSession(), from, to, safePage, safePerPage);
        List<ListCashTransfers200ResponseDataInner> dtos = result.items().stream()
                .map(FinanceController::toTransferDto)
                .toList();
        UsersGet200ResponseMeta meta = new UsersGet200ResponseMeta(
                result.page(), result.perPage(), Math.toIntExact(result.total()));
        return ResponseEntity.ok(new ListCashTransfers200Response(dtos, meta));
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

    private static ListCashBalances200ResponseDataInner toBalanceDto(UnitCashSummary b) {
        return new ListCashBalances200ResponseDataInner(
                b.businessUnitId(),
                b.businessUnitCode(),
                b.businessUnitName(),
                b.openingBalance(),
                b.balance(),
                b.cashSales(),
                b.receivablePayments(),
                b.expenses(),
                b.ownerWithdrawals(),
                b.transfersIn(),
                b.transfersOut(),
                b.stockPurchases(),
                b.cashDifference());
    }

    private static ListCashTransactions200ResponseDataInner toTxnDto(CashTransaction t) {
        ListCashTransactions200ResponseDataInner dto = new ListCashTransactions200ResponseDataInner(
                t.id(),
                t.businessUnitId(),
                t.txnType(),
                t.amount(),
                t.operationDate(),
                t.occurredAt().atOffset(ZoneOffset.UTC),
                t.createdBy());
        dto.setSourceType(JsonNullable.of(t.sourceType()));
        dto.setSourceId(JsonNullable.of(t.sourceId()));
        dto.setNote(JsonNullable.of(t.note()));
        return dto;
    }

    private static ListExpenses200ResponseDataInner toExpenseDto(Expense e) {
        return new ListExpenses200ResponseDataInner(
                e.id(),
                e.clientUuid(),
                e.businessUnitId(),
                e.amount(),
                e.expenseDate(),
                e.description(),
                e.recordedBy());
    }

    private static ListOwnerWithdrawals200ResponseDataInner toWithdrawalDto(OwnerWithdrawal w) {
        ListOwnerWithdrawals200ResponseDataInner dto = new ListOwnerWithdrawals200ResponseDataInner(
                w.id(),
                w.clientUuid(),
                w.businessUnitId(),
                w.amount(),
                w.withdrawalDate(),
                w.recordedBy());
        dto.setNote(JsonNullable.of(w.note()));
        return dto;
    }

    private static ListCashTransfers200ResponseDataInner toTransferDto(CashTransfer t) {
        ListCashTransfers200ResponseDataInner dto = new ListCashTransfers200ResponseDataInner(
                t.id(),
                t.fromBusinessUnitId(),
                t.toBusinessUnitId(),
                t.amount(),
                t.transferDate(),
                t.recordedBy());
        dto.setClientUuid(JsonNullable.of(t.clientUuid()));
        dto.setNote(JsonNullable.of(t.note()));
        return dto;
    }
}
