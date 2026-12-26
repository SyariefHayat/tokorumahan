package com.tokorumahan.api.finance;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.tokorumahan.api.audit.AuditApi;
import com.tokorumahan.api.auth.AuthenticatedSession;
import com.tokorumahan.api.credit.ReceivablePaymentRecordedEvent;
import com.tokorumahan.api.finance.application.FinanceService;
import com.tokorumahan.api.finance.domain.CashTransaction;
import com.tokorumahan.api.finance.domain.CashTransfer;
import com.tokorumahan.api.finance.domain.Expense;
import com.tokorumahan.api.finance.domain.FinanceForbiddenException;
import com.tokorumahan.api.finance.domain.FinanceRepository;
import com.tokorumahan.api.finance.domain.IdempotentResult;
import com.tokorumahan.api.finance.domain.InvalidFinanceInputException;
import com.tokorumahan.api.master.BusinessUnitSummary;
import com.tokorumahan.api.master.MasterApi;
import com.tokorumahan.api.purchasing.StockPurchasePaidEvent;
import com.tokorumahan.api.sales.SaleCompletedEvent;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;

class FinanceServiceTest {

    private static final UUID SEMBAKO_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final UUID GALON_ID = UUID.fromString("00000000-0000-0000-0000-000000000002");
    private static final Instant NOW = Instant.parse("2026-12-27T05:00:00Z");
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 27);

    private FinanceRepository repository;
    private MasterApi masterApi;
    private AuditApi auditApi;
    private ApplicationEventPublisher eventPublisher;
    private FinanceService service;

    private final AuthenticatedSession owner =
            new AuthenticatedSession(10L, 1L, "pemilik", "Ibu Sari", "owner", true, false);
    private final AuthenticatedSession cashier =
            new AuthenticatedSession(20L, 2L, "kasir", "Mbak Ani", "cashier", true, false);

    private final BusinessUnitSummary sembako = new BusinessUnitSummary(SEMBAKO_ID, "SEMBAKO", "Toko Sembako", true);
    private final BusinessUnitSummary galon = new BusinessUnitSummary(GALON_ID, "GALON", "Air Galon", true);

    @BeforeEach
    void setUp() {
        repository = mock(FinanceRepository.class);
        masterApi = mock(MasterApi.class);
        auditApi = mock(AuditApi.class);
        eventPublisher = mock(ApplicationEventPublisher.class);
        service = new FinanceService(
                repository, masterApi, auditApi, eventPublisher, Clock.fixed(NOW, ZoneOffset.UTC));

        when(masterApi.requireBusinessUnit(SEMBAKO_ID)).thenReturn(sembako);
        when(masterApi.requireBusinessUnit(GALON_ID)).thenReturn(galon);
        when(masterApi.listBusinessUnits()).thenReturn(List.of(sembako, galon));
    }

    @Test
    @Tag("REQ-F-FIN-004")
    @Tag("REQ-F-FIN-005")
    @Tag("REQ-F-FIN-008")
    @Tag("REQ-F-FIN-015")
    void recordsOnlyCashPortionFromSaleAndSeparatesReceivablePaymentAndStockPurchase() {
        // Penjualan bon penuh (cashAmount = 0) TIDAK boleh mencatat kas masuk (AC-FIN-015)
        service.handleSaleCompleted(new SaleCompletedEvent(
                1L, "SAL-001", SEMBAKO_ID, 1L, "Bu Rina", 20_000L, 0L, 20_000L, NOW, 2L, null));
        verify(repository, never()).appendTransaction(any(), any());

        // Penjualan campuran (tunai 30.000, bon 13.000) -> hanya +30.000 masuk ledger
        service.handleSaleCompleted(new SaleCompletedEvent(
                2L, "SAL-002", SEMBAKO_ID, 1L, "Bu Rina", 43_000L, 30_000L, 13_000L, NOW, 2L, null));

        // Pembayaran bon Rp13.000 -> +13.000 bertipe receivable_payment
        service.handleReceivablePaymentRecorded(new ReceivablePaymentRecordedEvent(
                10L, UUID.randomUUID(), SEMBAKO_ID, 1L, "Bu Rina", 13_000L, NOW, 2L, null));

        // Pembayaran kulakan Rp100.000 -> -100.000 bertipe stock_purchase (terpisah dari expense/HPP)
        service.handleStockPurchasePaid(new StockPurchasePaidEvent(
                5L, SEMBAKO_ID, 100_000L, TODAY, 1L, NOW, "Kulakan beras"));

        ArgumentCaptor<CashTransaction> captor = ArgumentCaptor.forClass(CashTransaction.class);
        verify(repository, times(3)).appendTransaction(captor.capture(), eq(NOW));
        assertThat(captor.getAllValues())
                .extracting(CashTransaction::txnType, CashTransaction::amount)
                .containsExactly(
                        org.assertj.core.groups.Tuple.tuple("sale_cash", 30_000L),
                        org.assertj.core.groups.Tuple.tuple("receivable_payment", 13_000L),
                        org.assertj.core.groups.Tuple.tuple("stock_purchase", -100_000L));
    }

    @Test
    @Tag("REQ-F-FIN-006")
    @Tag("REQ-F-FIN-014")
    void allowsCashierToRecordOperationalExpensePublishesNotificationEventAndHandlesIdempotency() {
        UUID uuid = UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa");
        when(repository.findExpenseByClientUuid(uuid)).thenReturn(Optional.empty());
        when(repository.saveExpense(any(), eq(NOW))).thenAnswer(inv -> {
            Expense e = inv.getArgument(0);
            return new Expense(1L, e.clientUuid(), e.requestHash(), e.businessUnitId(),
                    e.amount(), e.expenseDate(), e.description(), e.recordedBy());
        });

        IdempotentResult<Expense> created = service.recordExpense(
                cashier, uuid, SEMBAKO_ID, 25_000L, TODAY, "Beli plastik kresek");

        assertThat(created.idempotentReplay()).isFalse();
        assertThat(created.value().amount()).isEqualTo(25_000L);
        verify(repository).appendTransaction(any(), eq(NOW));
        verify(eventPublisher).publishEvent(any(ExpenseRecordedEvent.class));
        verify(auditApi).record(any());

        // Replay dengan UUID & isi sama -> idempotentReplay = true
        when(repository.findExpenseByClientUuid(uuid)).thenReturn(Optional.of(created.value()));
        IdempotentResult<Expense> replay = service.recordExpense(
                cashier, uuid, SEMBAKO_ID, 25_000L, TODAY, "Beli plastik kresek");
        assertThat(replay.idempotentReplay()).isTrue();
    }

    @Test
    @Tag("REQ-F-FIN-007")
    @Tag("REQ-F-FIN-009")
    @Tag("REQ-F-FIN-010")
    void restrictsWithdrawalsAndTransfersToOwnerAndCreatesAtomicTransferPair() {
        UUID uuid = UUID.fromString("bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb");
        // Kasir ditolak penarikan & transfer (AC-FIN-007, AC-FIN-009)
        assertThatThrownBy(() -> service.recordWithdrawal(cashier, uuid, SEMBAKO_ID, 50_000L, TODAY, "Belanja dapur"))
                .isInstanceOf(FinanceForbiddenException.class);
        assertThatThrownBy(() -> service.recordTransfer(cashier, uuid, SEMBAKO_ID, GALON_ID, 50_000L, TODAY, "Modal"))
                .isInstanceOf(FinanceForbiddenException.class);

        // Transfer ke unit yang sama ditolak 422
        assertThatThrownBy(() -> service.recordTransfer(owner, uuid, SEMBAKO_ID, SEMBAKO_ID, 50_000L, TODAY, "Sama"))
                .isInstanceOf(InvalidFinanceInputException.class);

        // Pemilik transfer SEMBAKO -> GALON Rp50.000 -> pasangan transfer_out (-50.000) & transfer_in (+50.000)
        when(repository.findTransferByClientUuid(uuid)).thenReturn(Optional.empty());
        when(repository.saveTransfer(any(), eq(NOW))).thenAnswer(inv -> {
            CashTransfer t = inv.getArgument(0);
            return new CashTransfer(9L, t.clientUuid(), t.requestHash(), t.fromBusinessUnitId(),
                    t.toBusinessUnitId(), t.amount(), t.transferDate(), t.note(), t.recordedBy());
        });

        IdempotentResult<CashTransfer> transfer = service.recordTransfer(
                owner, uuid, SEMBAKO_ID, GALON_ID, 50_000L, TODAY, "Tambah modal galon");
        assertThat(transfer.value().id()).isEqualTo(9L);

        ArgumentCaptor<CashTransaction> captor = ArgumentCaptor.forClass(CashTransaction.class);
        verify(repository, times(2)).appendTransaction(captor.capture(), eq(NOW));
        assertThat(captor.getAllValues())
                .extracting(CashTransaction::businessUnitId, CashTransaction::txnType, CashTransaction::amount)
                .containsExactly(
                        org.assertj.core.groups.Tuple.tuple(SEMBAKO_ID, "transfer_out", -50_000L),
                        org.assertj.core.groups.Tuple.tuple(GALON_ID, "transfer_in", 50_000L));
    }

    @Test
    @Tag("REQ-F-FIN-001")
    @Tag("REQ-F-FIN-011")
    @Tag("REQ-F-FIN-012")
    void reconcilesBalanceSeparatelyPerUnitWithoutMixingCategories() {
        when(repository.sumAmountsByUnitAndType(null, null, null)).thenReturn(Map.of(
                SEMBAKO_ID, Map.of(
                        "opening_balance", 100_000L,
                        "sale_cash", 200_000L,
                        "receivable_payment", 50_000L,
                        "expense", -20_000L,
                        "owner_withdrawal", -30_000L,
                        "transfer_out", -40_000L,
                        "stock_purchase", -60_000L,
                        "cash_difference", -5_000L),
                GALON_ID, Map.of("transfer_in", 40_000L)));

        List<UnitCashSummary> balances = service.listCashBalances(owner, null, null);
        assertThat(balances).hasSize(2);

        UnitCashSummary s = balances.get(0);
        // 100k + 200k + 50k - 20k - 30k - 40k - 60k - 5k = 195k
        assertThat(s.balance()).isEqualTo(195_000L);
        assertThat(s.expenses()).isEqualTo(20_000L);
        assertThat(s.ownerWithdrawals()).isEqualTo(30_000L);
        assertThat(s.stockPurchases()).isEqualTo(60_000L);
        assertThat(s.cashDifference()).isEqualTo(-5_000L);

        UnitCashSummary g = balances.get(1);
        assertThat(g.transfersIn()).isEqualTo(40_000L);
        assertThat(g.balance()).isEqualTo(40_000L);
    }
}
