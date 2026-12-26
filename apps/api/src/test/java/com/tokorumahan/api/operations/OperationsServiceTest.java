package com.tokorumahan.api.operations;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.tokorumahan.api.audit.AuditApi;
import com.tokorumahan.api.auth.AuthenticatedSession;
import com.tokorumahan.api.finance.FinanceApi;
import com.tokorumahan.api.finance.UnitCashSummary;
import com.tokorumahan.api.inventory.InventoryApi;
import com.tokorumahan.api.master.BusinessUnitSummary;
import com.tokorumahan.api.master.MasterApi;
import com.tokorumahan.api.operations.application.OperationsService;
import com.tokorumahan.api.operations.domain.ClosingSummary;
import com.tokorumahan.api.operations.domain.DailyOperation;
import com.tokorumahan.api.operations.domain.DailyOperationCorrection;
import com.tokorumahan.api.operations.domain.InvalidOperationsInputException;
import com.tokorumahan.api.operations.domain.OperationsConflictException;
import com.tokorumahan.api.operations.domain.OperationsForbiddenException;
import com.tokorumahan.api.operations.domain.OperationsPage;
import com.tokorumahan.api.operations.domain.OperationsRepository;
import com.tokorumahan.api.sales.DailySalesSummary;
import com.tokorumahan.api.sales.SalesApi;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

class OperationsServiceTest {

    private static final UUID SEMBAKO_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final LocalDate OP_DATE = LocalDate.of(2026, 12, 27);
    private static final Instant FIXED_NOW = Instant.parse("2026-12-27T01:00:00Z");

    private static final AuthenticatedSession OWNER =
            new AuthenticatedSession(10L, 1L, "pemilik", "Ibu Sari", "owner", true, false);
    private static final AuthenticatedSession CASHIER =
            new AuthenticatedSession(20L, 2L, "kasir", "Mbak Ani", "cashier", true, false);

    private OperationsRepository repository;
    private MasterApi masterApi;
    private SalesApi salesApi;
    private InventoryApi inventoryApi;
    private FinanceApi financeApi;
    private AuditApi auditApi;
    private OperationsService service;

    @BeforeEach
    void setUp() {
        repository = mock(OperationsRepository.class);
        masterApi = mock(MasterApi.class);
        salesApi = mock(SalesApi.class);
        inventoryApi = mock(InventoryApi.class);
        financeApi = mock(FinanceApi.class);
        auditApi = mock(AuditApi.class);
        service = new OperationsService(
                repository,
                masterApi,
                salesApi,
                inventoryApi,
                financeApi,
                auditApi,
                Clock.fixed(FIXED_NOW, ZoneOffset.UTC));

        when(masterApi.requireBusinessUnit(SEMBAKO_ID))
                .thenReturn(new BusinessUnitSummary(SEMBAKO_ID, "SEMBAKO", "Toko Sembako", true));
    }

    @Test
    @Tag("REQ-F-OPS-001")
    @Tag("REQ-F-OPS-002")
    @Tag("REQ-F-OPS-003")
    void opensDailyOperationRecordsOpeningBalanceAndBlocksDuplicate() {
        when(repository.findByUnitAndDate(SEMBAKO_ID, OP_DATE)).thenReturn(Optional.empty());
        when(repository.create(any(), eq(FIXED_NOW))).thenAnswer(inv -> {
            DailyOperation arg = inv.getArgument(0);
            return new DailyOperation(
                    1L,
                    arg.businessUnitId(),
                    arg.operationDate(),
                    arg.status(),
                    arg.openingBalance(),
                    null,
                    null,
                    null,
                    null,
                    arg.note(),
                    arg.openedBy(),
                    arg.openedAt(),
                    null,
                    null,
                    List.of());
        });

        DailyOperation opened = service.openDailyOperation(OWNER, SEMBAKO_ID, OP_DATE, 200_000L, "Uang laci pagi");

        assertThat(opened.id()).isEqualTo(1L);
        assertThat(opened.status()).isEqualTo("open");
        assertThat(opened.openingBalance()).isEqualTo(200_000L);
        verify(financeApi).recordOpeningBalance(SEMBAKO_ID, OP_DATE, 200_000L, 1L, 1L, "Uang laci pagi");
        verify(auditApi).record(any());

        when(repository.findByUnitAndDate(SEMBAKO_ID, OP_DATE)).thenReturn(Optional.of(opened));
        assertThatThrownBy(() -> service.openDailyOperation(OWNER, SEMBAKO_ID, OP_DATE, 100_000L, null))
                .isInstanceOf(OperationsConflictException.class)
                .extracting(e -> ((OperationsConflictException) e).errorCode())
                .isEqualTo("ALREADY_OPEN");
    }

    @Test
    @Tag("REQ-F-OPS-004")
    void marksNonOperationalWithoutWritingCashLedger() {
        when(repository.findByUnitAndDate(SEMBAKO_ID, OP_DATE)).thenReturn(Optional.empty());
        when(repository.create(any(), eq(FIXED_NOW))).thenAnswer(inv -> {
            DailyOperation arg = inv.getArgument(0);
            return new DailyOperation(
                    2L,
                    arg.businessUnitId(),
                    arg.operationDate(),
                    arg.status(),
                    0L,
                    null,
                    null,
                    null,
                    null,
                    arg.note(),
                    arg.openedBy(),
                    arg.openedAt(),
                    arg.closedBy(),
                    arg.closedAt(),
                    List.of());
        });

        DailyOperation marked = service.markNonOperational(OWNER, SEMBAKO_ID, OP_DATE, "Libur keluarga");

        assertThat(marked.status()).isEqualTo("non_operational");
        assertThat(marked.openingBalance()).isZero();
        verify(financeApi, never()).recordOpeningBalance(any(), any(), anyLong(), anyLong(), any(), any());
    }

    @Test
    @Tag("REQ-F-OPS-005")
    @Tag("REQ-F-OPS-006")
    @Tag("REQ-F-OPS-007")
    @Tag("REQ-F-OPS-008")
    @Tag("REQ-F-OPS-009")
    void computesClosingSummaryWithoutDoubleCountingAndRecordsCashDifferenceWhenNonZero() {
        DailyOperation openOp = new DailyOperation(
                5L, SEMBAKO_ID, OP_DATE, "open", 200_000L, null, null, null, null, null, 1L, FIXED_NOW, null, null,
                List.of());
        when(repository.findById(5L)).thenReturn(Optional.of(openOp));
        when(salesApi.summarizeDailySales(SEMBAKO_ID, OP_DATE))
                .thenReturn(new DailySalesSummary(3, 150_000L, 120_000L, 30_000L));
        // balance = 200_000 + 120_000 + 25_000 - 15_000 - 50_000 + 10_000 - 0 - 40_000 = 250_000
        when(financeApi.getUnitCashSummary(SEMBAKO_ID, OP_DATE, OP_DATE))
                .thenReturn(new UnitCashSummary(
                        SEMBAKO_ID, "SEMBAKO", "Toko Sembako",
                        200_000L, 250_000L, 120_000L, 25_000L, 15_000L, 50_000L, 10_000L, 0L, 40_000L, 0L));
        when(inventoryApi.countLowOrEmptyStock(SEMBAKO_ID)).thenReturn(2);

        ClosingSummary summary = service.getClosingSummary(OWNER, 5L);
        assertThat(summary.openingBalance()).isEqualTo(200_000L);
        assertThat(summary.transactionCount()).isEqualTo(3);
        assertThat(summary.totalSales()).isEqualTo(150_000L);
        assertThat(summary.bonCreated()).isEqualTo(30_000L);
        assertThat(summary.expectedCash()).isEqualTo(250_000L);
        assertThat(summary.lowOrEmptyStockCount()).isEqualTo(2);

        // Selisih tanpa alasan harus ditolak 422
        assertThatThrownBy(() -> service.closeDailyOperation(OWNER, 5L, 245_000L, "   ", false))
                .isInstanceOf(InvalidOperationsInputException.class);

        when(repository.saveClosing(5L, 250_000L, 245_000L, -5_000L, "Kembalian kurang", 1L, FIXED_NOW))
                .thenReturn(new DailyOperation(
                        5L, SEMBAKO_ID, OP_DATE, "closed", 200_000L, 250_000L, 245_000L, -5_000L,
                        "Kembalian kurang", null, 1L, FIXED_NOW, 1L, FIXED_NOW, List.of()));

        DailyOperation closed = service.closeDailyOperation(OWNER, 5L, 245_000L, "Kembalian kurang", false);
        assertThat(closed.status()).isEqualTo("closed");
        assertThat(closed.cashDifference()).isEqualTo(-5_000L);
        verify(financeApi).recordCashDifference(
                SEMBAKO_ID, OP_DATE, -5_000L, 1L, "daily_operation", 5L, "Kembalian kurang");
    }

    @Test
    @Tag("REQ-F-OPS-011")
    void correctsClosedDayWithBeforeAfterTrailAndAdjustsLedgerDeltas() {
        DailyOperation closedOp = new DailyOperation(
                7L, SEMBAKO_ID, OP_DATE, "closed", 200_000L, 250_000L, 245_000L, -5_000L,
                "Salah hitung", null, 1L, FIXED_NOW, 1L, FIXED_NOW, List.of());
        when(repository.findById(7L)).thenReturn(Optional.of(closedOp));
        when(repository.saveCorrection(
                        eq(7L), eq(210_000L), eq(260_000L), eq(260_000L), eq(0L), eq(null),
                        eq("Saldo awal & uang fisik ditemukan"), any(), any(), eq(1L), eq(FIXED_NOW)))
                .thenReturn(new DailyOperation(
                        7L, SEMBAKO_ID, OP_DATE, "closed", 210_000L, 260_000L, 260_000L, 0L,
                        null, null, 1L, FIXED_NOW, 1L, FIXED_NOW,
                        List.of(new DailyOperationCorrection(
                                1L, 7L, "Saldo awal & uang fisik ditemukan", "{}", "{}", 1L, FIXED_NOW))));

        DailyOperation corrected = service.correctDailyOperation(
                OWNER, 7L, "Saldo awal & uang fisik ditemukan", 210_000L, 260_000L, null);

        assertThat(corrected.status()).isEqualTo("closed");
        assertThat(corrected.openingBalance()).isEqualTo(210_000L);
        assertThat(corrected.expectedCash()).isEqualTo(260_000L);
        assertThat(corrected.cashDifference()).isZero();
        assertThat(corrected.corrections()).hasSize(1);
        verify(financeApi).recordOpeningBalance(
                eq(SEMBAKO_ID), eq(OP_DATE), eq(10_000L), eq(1L), eq(7L), any());
        verify(financeApi).recordCashDifference(
                eq(SEMBAKO_ID), eq(OP_DATE), eq(5_000L), eq(1L), eq("daily_operation_correction"), eq(7L), any());
    }

    @Test
    @Tag("REQ-F-OPS-010")
    @Tag("REQ-F-OPS-011")
    void allowsCashierToListStatusButForbidsMutationsAndClosingSummary() {
        when(repository.search(null, null, null, 1, 25))
                .thenReturn(new OperationsPage<>(List.of(), 1, 25, 0));

        assertThat(service.listDailyOperations(CASHIER, null, null, null, 1, 25).items()).isEmpty();
        assertThatThrownBy(() -> service.openDailyOperation(CASHIER, SEMBAKO_ID, OP_DATE, 100_000L, null))
                .isInstanceOf(OperationsForbiddenException.class);
        assertThatThrownBy(() -> service.markNonOperational(CASHIER, SEMBAKO_ID, OP_DATE, null))
                .isInstanceOf(OperationsForbiddenException.class);
        assertThatThrownBy(() -> service.getClosingSummary(CASHIER, 1L))
                .isInstanceOf(OperationsForbiddenException.class);
        assertThatThrownBy(() -> service.closeDailyOperation(CASHIER, 1L, 100_000L, null, false))
                .isInstanceOf(OperationsForbiddenException.class);
        assertThatThrownBy(() -> service.correctDailyOperation(CASHIER, 1L, "Test", 100_000L, null, null))
                .isInstanceOf(OperationsForbiddenException.class);
    }
}
