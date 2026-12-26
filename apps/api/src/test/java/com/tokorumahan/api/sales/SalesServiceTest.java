package com.tokorumahan.api.sales;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.tokorumahan.api.audit.AuditApi;
import com.tokorumahan.api.auth.AuthenticatedSession;
import com.tokorumahan.api.inventory.AllocateStockCommand;
import com.tokorumahan.api.inventory.BatchAllocation;
import com.tokorumahan.api.inventory.InventoryApi;
import com.tokorumahan.api.inventory.ReverseSaleAllocationCommand;
import com.tokorumahan.api.master.MasterApi;
import com.tokorumahan.api.products.ProductApi;
import com.tokorumahan.api.products.ProductSummary;
import com.tokorumahan.api.sales.application.SalesService;
import com.tokorumahan.api.sales.domain.CreateSaleResult;
import com.tokorumahan.api.sales.domain.InvalidSaleInputException;
import com.tokorumahan.api.sales.domain.Sale;
import com.tokorumahan.api.sales.domain.SaleConflictException;
import com.tokorumahan.api.sales.domain.SaleCorrection;
import com.tokorumahan.api.sales.domain.SaleItem;
import com.tokorumahan.api.sales.domain.SaleItemAllocation;
import com.tokorumahan.api.sales.domain.SalePayment;
import com.tokorumahan.api.sales.domain.SaleRepository;
import com.tokorumahan.api.sales.domain.SalesForbiddenException;
import com.tokorumahan.api.users.UserApi;
import com.tokorumahan.api.users.UserAuthRecord;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;

class SalesServiceTest {

    private static final UUID SEMBAKO_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final Instant NOW = Instant.parse("2026-12-27T03:00:00Z"); // 10:00 WIB

    private SaleRepository repository;
    private MasterApi masterApi;
    private ProductApi productApi;
    private InventoryApi inventoryApi;
    private UserApi userApi;
    private AuditApi auditApi;
    private ApplicationEventPublisher eventPublisher;
    private SalesService service;

    private final AuthenticatedSession owner =
            new AuthenticatedSession(10L, 1L, "pemilik", "Ibu Sari", "owner", true, false);
    private final AuthenticatedSession cashier1 =
            new AuthenticatedSession(20L, 2L, "kasir1", "Mbak Ani", "cashier", true, false);
    private final AuthenticatedSession cashier2 =
            new AuthenticatedSession(30L, 3L, "kasir2", "Mas Budi", "cashier", true, false);

    private final ProductSummary beras = new ProductSummary(
            1L, SEMBAKO_ID, null, "BRS", "899001", "Beras Ramos", "kg",
            new BigDecimal("10.000"), 12_000L, 14_500L, true, List.of());

    @BeforeEach
    void setUp() {
        repository = mock(SaleRepository.class);
        masterApi = mock(MasterApi.class);
        productApi = mock(ProductApi.class);
        inventoryApi = mock(InventoryApi.class);
        userApi = mock(UserApi.class);
        auditApi = mock(AuditApi.class);
        eventPublisher = mock(ApplicationEventPublisher.class);
        service = new SalesService(
                repository,
                masterApi,
                productApi,
                inventoryApi,
                userApi,
                auditApi,
                eventPublisher,
                Clock.fixed(NOW, ZoneOffset.UTC));

        when(userApi.findAuthRecordById(2L))
                .thenReturn(Optional.of(new UserAuthRecord(2L, "kasir1", "Mbak Ani", "cashier", "hash", true, 0, null)));
        when(userApi.findAuthRecordById(1L))
                .thenReturn(Optional.of(new UserAuthRecord(1L, "pemilik", "Ibu Sari", "owner", "hash", true, 0, null)));
        when(productApi.requireProductInBusinessUnit(SEMBAKO_ID, 1L)).thenReturn(beras);
    }

    @Test
    @Tag("REQ-F-SAL-006")
    @Tag("REQ-F-SAL-008")
    @Tag("REQ-F-SAL-009")
    @Tag("REQ-F-SAL-010")
    @Tag("REQ-F-SAL-012")
    @Tag("REQ-F-SAL-013")
    @Tag("REQ-F-SAL-018")
    @Tag("REQ-F-SAL-019")
    void calculatesMultiBatchTotalChangeBonAndPublishesCompletedEvent() {
        UUID clientUuid = UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa");
        when(repository.findByClientUuid(clientUuid)).thenReturn(Optional.empty());
        when(repository.createHeader(anyString(), eq(clientUuid), anyString(), eq(SEMBAKO_ID), eq(2L),
                eq("Mbak Ani"), eq(101L), eq("Bu Rina"), eq(NOW), eq("hp-kasir"), eq("Titip bon"), eq(NOW)))
                .thenAnswer(inv -> headerShell(50L, "SAL-20261227-000050", clientUuid, inv.getArgument(2), 2L, 101L, "Bu Rina"));

        // 2 kg @ Rp14.000 (batch 1) + 1 kg @ Rp15.000 (batch 2) = Rp43.000
        when(inventoryApi.allocateStock(any(AllocateStockCommand.class))).thenReturn(List.of(
                new BatchAllocation(10L, new BigDecimal("2.000"), new BigDecimal("12000.00"), 14_000L, false),
                new BatchAllocation(11L, new BigDecimal("1.000"), new BigDecimal("13000.00"), 15_000L, false)));

        when(repository.finalizeCreation(eq(50L), eq(43_000L), eq(false), any(), any(), eq(NOW)))
                .thenAnswer(inv -> buildFullSale(
                        50L, "SAL-20261227-000050", clientUuid, "hash", 2L, 101L, "Bu Rina",
                        43_000L, "completed", inv.getArgument(3), inv.getArgument(4), List.of()));

        CreateSaleResult result = service.createSale(
                cashier1,
                clientUuid,
                SEMBAKO_ID,
                "hp-kasir",
                "Titip bon",
                List.of(new SalesService.CartItemInput(1L, new BigDecimal("3"), null)),
                new SalesService.PaymentInput(30_000L, 50_000L, 101L, "Bu Rina"));

        assertThat(result.idempotentReplay()).isFalse();
        assertThat(result.sale().totalAmount()).isEqualTo(43_000L);
        assertThat(result.sale().payment().cashAmount()).isEqualTo(30_000L);
        assertThat(result.sale().payment().cashReceived()).isEqualTo(50_000L);
        assertThat(result.sale().payment().changeAmount()).isEqualTo(20_000L);
        assertThat(result.sale().payment().bonAmount()).isEqualTo(13_000L);
        assertThat(result.sale().cashierId()).isEqualTo(2L);

        ArgumentCaptor<SaleCompletedEvent> eventCaptor = ArgumentCaptor.forClass(SaleCompletedEvent.class);
        verify(eventPublisher).publishEvent(eventCaptor.capture());
        assertThat(eventCaptor.getValue().cashAmount()).isEqualTo(30_000L);
        assertThat(eventCaptor.getValue().bonAmount()).isEqualTo(13_000L);
        assertThat(eventCaptor.getValue().customerId()).isEqualTo(101L);
        verify(auditApi).record(any());
    }

    @Test
    @Tag("REQ-F-SAL-009")
    @Tag("REQ-F-SAL-011")
    void rejectsInsufficientCashOrBonWithoutCustomer() {
        UUID uuid1 = UUID.fromString("bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb");
        when(repository.findByClientUuid(any())).thenReturn(Optional.empty());
        when(repository.createHeader(anyString(), any(), anyString(), any(), anyLong(),
                anyString(), any(), any(), any(), any(), any(), any()))
                .thenAnswer(inv -> headerShell(51L, "SAL-20261227-000051", inv.getArgument(1), inv.getArgument(2), 2L, null, null));
        when(inventoryApi.allocateStock(any())).thenReturn(List.of(
                new BatchAllocation(10L, new BigDecimal("1.000"), new BigDecimal("12000.00"), 14_000L, false)));

        // Uang tunai kurang (bayar 14.000 tapi diterima 10.000)
        assertThatThrownBy(() -> service.createSale(
                cashier1, uuid1, SEMBAKO_ID, null, null,
                List.of(new SalesService.CartItemInput(1L, BigDecimal.ONE, null)),
                new SalesService.PaymentInput(14_000L, 10_000L, null, null)))
                .isInstanceOf(InvalidSaleInputException.class);

        // Bon tanpa customer_id
        UUID uuid2 = UUID.fromString("cccccccc-cccc-cccc-cccc-cccccccccccc");
        assertThatThrownBy(() -> service.createSale(
                cashier1, uuid2, SEMBAKO_ID, null, null,
                List.of(new SalesService.CartItemInput(1L, BigDecimal.ONE, null)),
                new SalesService.PaymentInput(0L, 0L, null, null)))
                .isInstanceOf(InvalidSaleInputException.class);
    }

    @Test
    @Tag("REQ-F-SAL-014")
    void handlesIdempotentReplayAndRejectsConflictingPayloadForSameClientUuid() {
        UUID clientUuid = UUID.fromString("dddddddd-dddd-dddd-dddd-dddddddddddd");
        when(repository.findByClientUuid(clientUuid)).thenReturn(Optional.empty());
        final String[] capturedHash = new String[1];
        when(repository.createHeader(anyString(), eq(clientUuid), anyString(), eq(SEMBAKO_ID), eq(2L),
                anyString(), any(), any(), any(), any(), any(), any()))
                .thenAnswer(inv -> {
                    capturedHash[0] = inv.getArgument(2);
                    return headerShell(60L, "SAL-20261227-000060", clientUuid, capturedHash[0], 2L, null, null);
                });
        when(inventoryApi.allocateStock(any())).thenReturn(List.of(
                new BatchAllocation(10L, new BigDecimal("1.000"), new BigDecimal("12000.00"), 14_000L, false)));
        when(repository.finalizeCreation(eq(60L), eq(14_000L), eq(false), any(), any(), eq(NOW)))
                .thenAnswer(inv -> buildFullSale(
                        60L, "SAL-20261227-000060", clientUuid, capturedHash[0], 2L, null, null,
                        14_000L, "completed", inv.getArgument(3), inv.getArgument(4), List.of()));

        CreateSaleResult first = service.createSale(
                cashier1, clientUuid, SEMBAKO_ID, null, null,
                List.of(new SalesService.CartItemInput(1L, BigDecimal.ONE, null)),
                new SalesService.PaymentInput(14_000L, 14_000L, null, null));

        // Simulasikan transaksi sudah tersimpan di DB
        when(repository.findByClientUuid(clientUuid)).thenReturn(Optional.of(first.sale()));

        // Retry payload identik -> idempotentReplay = true, allocateStock tidak dipanggil ulang
        CreateSaleResult replay = service.createSale(
                cashier1, clientUuid, SEMBAKO_ID, null, null,
                List.of(new SalesService.CartItemInput(1L, BigDecimal.ONE, null)),
                new SalesService.PaymentInput(14_000L, 14_000L, null, null));
        assertThat(replay.idempotentReplay()).isTrue();
        assertThat(replay.sale().id()).isEqualTo(60L);
        verify(inventoryApi, times(1)).allocateStock(any());

        // UUID sama dengan payload berbeda -> 409 IDEMPOTENCY_CONFLICT
        assertThatThrownBy(() -> service.createSale(
                cashier1, clientUuid, SEMBAKO_ID, null, null,
                List.of(new SalesService.CartItemInput(1L, new BigDecimal("2"), null)),
                new SalesService.PaymentInput(28_000L, 28_000L, null, null)))
                .isInstanceOf(SaleConflictException.class)
                .extracting(ex -> ((SaleConflictException) ex).errorCode())
                .isEqualTo("IDEMPOTENCY_CONFLICT");
    }

    @Test
    @Tag("REQ-F-SAL-016")
    @Tag("REQ-F-SAL-017")
    void enforcesOwnerOnlyCancellationReversesStockAndPreventsDoubleCancel() {
        Sale existing = sampleCompletedSale(70L, 2L, NOW);
        when(repository.findById(70L)).thenReturn(Optional.of(existing));

        // Kasir dilarang membatalkan
        assertThatThrownBy(() -> service.cancelSale(cashier1, 70L, "Salah input"))
                .isInstanceOf(SalesForbiddenException.class);
        verify(inventoryApi, never()).reverseSaleAllocation(any());

        // Pemilik berhasil membatalkan
        Sale cancelled = buildFullSale(
                70L, existing.saleNumber(), existing.clientUuid(), existing.requestHash(), 2L, null, null,
                14_000L, "cancelled", existing.items(), existing.payment(), List.of());
        when(repository.recordCancellation(eq(70L), eq("Salah barang"), eq(1L), eq(NOW))).thenReturn(cancelled);

        Sale result = service.cancelSale(owner, 70L, "Salah barang");
        assertThat(result.status()).isEqualTo("cancelled");
        verify(inventoryApi).reverseSaleAllocation(any(ReverseSaleAllocationCommand.class));
        verify(eventPublisher).publishEvent(any(SaleCancelledEvent.class));

        // Pembatalan ulang ditolak 409 CANNOT_CANCEL
        when(repository.findById(70L)).thenReturn(Optional.of(cancelled));
        assertThatThrownBy(() -> service.cancelSale(owner, 70L, "Batal lagi"))
                .isInstanceOf(SaleConflictException.class)
                .extracting(ex -> ((SaleConflictException) ex).errorCode())
                .isEqualTo("CANNOT_CANCEL");
    }

    @Test
    @Tag("REQ-F-SAL-020")
    void allowsSameDaySelfCorrectionForCashierAndRestrictsCrossCashierOrPreviousDay() {
        Sale todayOwnSale = sampleCompletedSale(80L, 2L, NOW.minusSeconds(600));
        Sale yesterdayOwnSale = sampleCompletedSale(81L, 2L, NOW.minusSeconds(90_000));
        when(repository.findById(80L)).thenReturn(Optional.of(todayOwnSale));
        when(repository.findById(81L)).thenReturn(Optional.of(yesterdayOwnSale));

        // Kasir 2 tidak boleh koreksi transaksi Kasir 1
        assertThatThrownBy(() -> service.correctSale(
                cashier2, 80L, "Koreksi",
                List.of(new SalesService.CartItemInput(1L, BigDecimal.ONE, null)),
                new SalesService.PaymentInput(14_000L, 14_000L, null, null)))
                .isInstanceOf(SalesForbiddenException.class);

        // Kasir 1 tidak boleh koreksi transaksi hari sebelumnya (Decision Log #12)
        assertThatThrownBy(() -> service.correctSale(
                cashier1, 81L, "Koreksi kemarin",
                List.of(new SalesService.CartItemInput(1L, BigDecimal.ONE, null)),
                new SalesService.PaymentInput(14_000L, 14_000L, null, null)))
                .isInstanceOf(SalesForbiddenException.class);

        // Kasir 1 boleh koreksi transaksinya sendiri hari ini
        when(inventoryApi.allocateStock(any())).thenReturn(List.of(
                new BatchAllocation(10L, new BigDecimal("2.000"), new BigDecimal("12000.00"), 14_000L, false)));
        when(repository.recordCorrection(
                eq(80L), eq(2), eq(28_000L), any(), any(), anyBoolean(), any(), any(),
                eq("Tambah 1 kg"), anyString(), anyString(), eq(2L), eq(NOW)))
                .thenAnswer(inv -> buildFullSale(
                        80L, todayOwnSale.saleNumber(), todayOwnSale.clientUuid(), todayOwnSale.requestHash(), 2L,
                        null, null, 28_000L, "completed", inv.getArgument(6), inv.getArgument(7),
                        List.of(new SaleCorrection(1L, 80L, "Tambah 1 kg", inv.getArgument(9), inv.getArgument(10), 2L, NOW))));

        Sale corrected = service.correctSale(
                cashier1, 80L, "Tambah 1 kg",
                List.of(new SalesService.CartItemInput(1L, new BigDecimal("2"), null)),
                new SalesService.PaymentInput(28_000L, 30_000L, null, null));

        assertThat(corrected.totalAmount()).isEqualTo(28_000L);
        assertThat(corrected.corrections()).hasSize(1);
        verify(inventoryApi).reverseSaleAllocation(any(ReverseSaleAllocationCommand.class));
        verify(eventPublisher).publishEvent(any(SaleCorrectedEvent.class));
        verify(auditApi).record(any());
    }

    private static Sale headerShell(
            long id, String number, UUID clientUuid, String hash, long cashierId, Long customerId, String customerName) {
        return new Sale(
                id, number, clientUuid, hash, SEMBAKO_ID, cashierId, "Mbak Ani",
                customerId, customerName, NOW, null, 0L, "completed", 1, null, false, null,
                List.of(), new SalePayment(0L, 0L, 0L, 0L, customerId), null, null, null, List.of());
    }

    private static Sale sampleCompletedSale(long id, long cashierId, Instant soldAt) {
        SaleItemAllocation alloc = new SaleItemAllocation(
                1L, 10L, new BigDecimal("1.000"), 14_000L, 14_000L, new BigDecimal("12000.00"), false);
        SaleItem item = new SaleItem(1L, 1L, "Beras Ramos", new BigDecimal("1.000"), 14_000L, List.of(alloc));
        return new Sale(
                id, "SAL-20261227-0000" + id, UUID.randomUUID(), "hash", SEMBAKO_ID, cashierId, "Mbak Ani",
                null, null, soldAt, null, 14_000L, "completed", 1, null, false, null,
                List.of(item), new SalePayment(14_000L, 15_000L, 1_000L, 0L, null), null, null, null, List.of());
    }

    private static Sale buildFullSale(
            long id,
            String number,
            UUID clientUuid,
            String hash,
            long cashierId,
            Long customerId,
            String customerName,
            long totalAmount,
            String status,
            List<SaleItem> items,
            SalePayment payment,
            List<SaleCorrection> corrections) {
        return new Sale(
                id, number, clientUuid, hash, SEMBAKO_ID, cashierId, "Mbak Ani",
                customerId, customerName, NOW, null, totalAmount, status, 1, null, false, null,
                items, payment, null, null, null, corrections);
    }
}
