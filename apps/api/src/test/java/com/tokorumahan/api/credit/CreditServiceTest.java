package com.tokorumahan.api.credit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.tokorumahan.api.audit.AuditApi;
import com.tokorumahan.api.auth.AuthenticatedSession;
import com.tokorumahan.api.credit.application.CreditService;
import com.tokorumahan.api.credit.domain.CreatePaymentResult;
import com.tokorumahan.api.credit.domain.CreditForbiddenException;
import com.tokorumahan.api.credit.domain.CreditRepository;
import com.tokorumahan.api.credit.domain.Customer;
import com.tokorumahan.api.credit.domain.Receivable;
import com.tokorumahan.api.credit.domain.ReceivablePayment;
import com.tokorumahan.api.master.MasterApi;
import com.tokorumahan.api.sales.SaleCompletedEvent;
import com.tokorumahan.api.sales.SalesApi;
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

class CreditServiceTest {

    private static final UUID SEMBAKO_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final UUID GALON_ID = UUID.fromString("00000000-0000-0000-0000-000000000002");
    private static final Instant NOW = Instant.parse("2026-12-27T04:00:00Z");

    private CreditRepository repository;
    private MasterApi masterApi;
    private SalesApi salesApi;
    private AuditApi auditApi;
    private ApplicationEventPublisher eventPublisher;
    private CreditService service;

    private final AuthenticatedSession owner =
            new AuthenticatedSession(10L, 1L, "pemilik", "Ibu Sari", "owner", true, false);
    private final AuthenticatedSession cashier =
            new AuthenticatedSession(20L, 2L, "kasir", "Mbak Ani", "cashier", true, false);

    private final Customer buRina = new Customer(1L, "Bu Rina", "08123", "RT 01", null, true, List.of());

    @BeforeEach
    void setUp() {
        repository = mock(CreditRepository.class);
        masterApi = mock(MasterApi.class);
        salesApi = mock(SalesApi.class);
        auditApi = mock(AuditApi.class);
        eventPublisher = mock(ApplicationEventPublisher.class);
        service = new CreditService(
                repository,
                masterApi,
                salesApi,
                auditApi,
                eventPublisher,
                Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    @Tag("REQ-F-CRD-006")
    @Tag("REQ-F-CRD-011")
    @Tag("REQ-F-CRD-012")
    void allocatesPreferredReceivableFirstThenOldestAcrossUnitsAndPublishesEventPerUnit() {
        // Decision Log #1 + AC-CRD-011 + AC-CRD-013:
        // Bon #1 (lama, SEMBAKO, sisa 20.000), Bon #2 (lebih baru, GALON, sisa 15.000).
        // Pelanggan memilih bayar Bon #2 dulu sebesar Rp25.000 -> 15.000 ke Bon #2 (GALON), sisa 10.000 ke Bon #1 (SEMBAKO)!
        Receivable bon1Sembako = new Receivable(
                1L, SEMBAKO_ID, 1L, "Bu Rina", 10L, "SAL-001", 20_000L, 0L, 20_000L,
                "open", NOW.minusSeconds(7200), List.of());
        Receivable bon2Galon = new Receivable(
                2L, GALON_ID, 1L, "Bu Rina", 11L, "SAL-002", 15_000L, 0L, 15_000L,
                "open", NOW.minusSeconds(3600), List.of());

        UUID clientUuid = UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa");
        when(repository.findPaymentGroupByClientUuid(clientUuid)).thenReturn(Optional.empty());
        when(repository.findCustomerById(1L)).thenReturn(Optional.of(buRina));
        when(repository.findOpenReceivablesByCustomerOldestFirst(1L))
                .thenReturn(List.of(bon1Sembako, bon2Galon));
        when(repository.findReceivableById(2L)).thenReturn(Optional.of(bon2Galon));

        when(repository.recordPaymentBatch(
                eq(clientUuid), anyString(), eq(1L), eq("Bu Rina"), eq(NOW), eq(2L), any(), anyList(), eq(NOW)))
                .thenAnswer(inv -> {
                    @SuppressWarnings("unchecked")
                    List<CreditRepository.UnitAllocationGroup> groups = inv.getArgument(7);
                    assertThat(groups).hasSize(2);
                    assertThat(groups.get(0).businessUnitId()).isEqualTo(GALON_ID);
                    assertThat(groups.get(0).unitAmount()).isEqualTo(15_000L);
                    assertThat(groups.get(1).businessUnitId()).isEqualTo(SEMBAKO_ID);
                    assertThat(groups.get(1).unitAmount()).isEqualTo(10_000L);

                    ReceivablePayment combined = new ReceivablePayment(
                            100L, clientUuid, inv.getArgument(1), GALON_ID, 1L, "Bu Rina", 25_000L, NOW, 2L, null,
                            List.of(
                                    new ReceivablePayment.AllocationDetail(2L, GALON_ID, 15_000L),
                                    new ReceivablePayment.AllocationDetail(1L, SEMBAKO_ID, 10_000L)),
                            List.of(
                                    new ReceivablePayment.UnitBreakdown(GALON_ID, 15_000L),
                                    new ReceivablePayment.UnitBreakdown(SEMBAKO_ID, 10_000L)),
                            10_000L);
                    return new CreditRepository.RecordedPaymentBatch(
                            combined,
                            List.of(
                                    new CreditRepository.RecordedUnitPayment(100L, GALON_ID, 15_000L),
                                    new CreditRepository.RecordedUnitPayment(101L, SEMBAKO_ID, 10_000L)));
                });

        CreatePaymentResult result = service.recordPayment(
                cashier, clientUuid, null, 1L, 25_000L, 2L, List.of(), "Bayar galon + sisa sembako");

        assertThat(result.idempotentReplay()).isFalse();
        assertThat(result.payment().amount()).isEqualTo(25_000L);
        assertThat(result.payment().remainingCustomerTotal()).isEqualTo(10_000L);
        assertThat(result.payment().unitBreakdown()).hasSize(2);

        // Event kas diterbitkan TERPISAH per unit usaha asal bon (AC-CRD-011)
        ArgumentCaptor<ReceivablePaymentRecordedEvent> captor =
                ArgumentCaptor.forClass(ReceivablePaymentRecordedEvent.class);
        verify(eventPublisher, times(2)).publishEvent(captor.capture());
        assertThat(captor.getAllValues())
                .extracting(ReceivablePaymentRecordedEvent::businessUnitId, ReceivablePaymentRecordedEvent::amount)
                .containsExactly(
                        org.assertj.core.groups.Tuple.tuple(GALON_ID, 15_000L),
                        org.assertj.core.groups.Tuple.tuple(SEMBAKO_ID, 10_000L));
    }

    @Test
    @Tag("REQ-F-CRD-006")
    void rejectsOverPaymentExceedingTotalOpenReceivables() {
        Receivable bon1 = new Receivable(
                1L, SEMBAKO_ID, 1L, "Bu Rina", 10L, "SAL-001", 12_000L, 0L, 12_000L,
                "open", NOW, List.of());

        UUID clientUuid = UUID.fromString("bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb");
        when(repository.findPaymentGroupByClientUuid(clientUuid)).thenReturn(Optional.empty());
        when(repository.findCustomerById(1L)).thenReturn(Optional.of(buRina));
        when(repository.findOpenReceivablesByCustomerOldestFirst(1L)).thenReturn(List.of(bon1));

        assertThatThrownBy(() -> service.recordPayment(
                cashier, clientUuid, SEMBAKO_ID, 1L, 50_000L, null, List.of(), null))
                .isInstanceOf(CreditConflictException.class)
                .extracting(ex -> ((CreditConflictException) ex).errorCode())
                .isEqualTo("OVER_PAYMENT");
    }

    @Test
    @Tag("REQ-F-CRD-001")
    void restrictsCustomerUpdateToOwnerOnly() {
        assertThatThrownBy(() -> service.updateCustomer(cashier, 1L, "Baru", null, null, null, null))
                .isInstanceOf(CreditForbiddenException.class);

        when(repository.findCustomerById(1L)).thenReturn(Optional.of(buRina));
        when(repository.updateCustomer(eq(1L), eq("Bu Rina Baru"), eq("08123"), eq("RT 01"), any(), eq(false), eq(1L), eq(NOW)))
                .thenReturn(new Customer(1L, "Bu Rina Baru", "08123", "RT 01", null, false, List.of()));

        Customer updated = service.updateCustomer(owner, 1L, "Bu Rina Baru", null, null, null, false);
        assertThat(updated.name()).isEqualTo("Bu Rina Baru");
        assertThat(updated.active()).isFalse();
    }

    @Test
    @Tag("REQ-F-CRD-005")
    @Tag("REQ-F-CRD-011")
    void createsReceivableAndAttachesIdWhenSaleCompletedHasBonAmount() {
        when(repository.findCustomerById(1L)).thenReturn(Optional.of(buRina));
        when(repository.createReceivable(SEMBAKO_ID, 1L, 77L, "SAL-077", 13_000L, NOW))
                .thenReturn(new Receivable(
                        5L, SEMBAKO_ID, 1L, "Bu Rina", 77L, "SAL-077", 13_000L, 0L, 13_000L,
                        "open", NOW, List.of()));

        service.handleSaleCompleted(new SaleCompletedEvent(
                77L, "SAL-077", SEMBAKO_ID, 1L, "Bu Rina", 43_000L, 30_000L, 13_000L, NOW, 2L, null));

        verify(repository).createReceivable(SEMBAKO_ID, 1L, 77L, "SAL-077", 13_000L, NOW);
        verify(salesApi).attachReceivableId(77L, 5L);
    }

    @Test
    @Tag("REQ-F-CRD-008")
    void returnsIdempotentReplayWithoutDoubleRecordingAndRejectsConflictingClientUuid() {
        UUID clientUuid = UUID.fromString("cccccccc-cccc-cccc-cccc-cccccccccccc");
        Receivable bon1 = new Receivable(
                1L, SEMBAKO_ID, 1L, "Bu Rina", 10L, "SAL-001", 20_000L, 0L, 20_000L,
                "open", NOW, List.of());

        when(repository.findPaymentGroupByClientUuid(clientUuid)).thenReturn(Optional.empty());
        when(repository.findCustomerById(1L)).thenReturn(Optional.of(buRina));
        when(repository.findOpenReceivablesByCustomerOldestFirst(1L)).thenReturn(List.of(bon1));
        final String[] capturedHash = new String[1];
        when(repository.recordPaymentBatch(eq(clientUuid), anyString(), eq(1L), eq("Bu Rina"), eq(NOW), eq(2L), any(), anyList(), eq(NOW)))
                .thenAnswer(inv -> {
                    capturedHash[0] = inv.getArgument(1);
                    ReceivablePayment pay = new ReceivablePayment(
                            200L, clientUuid, capturedHash[0], SEMBAKO_ID, 1L, "Bu Rina", 10_000L, NOW, 2L, null,
                            List.of(new ReceivablePayment.AllocationDetail(1L, SEMBAKO_ID, 10_000L)),
                            List.of(new ReceivablePayment.UnitBreakdown(SEMBAKO_ID, 10_000L)),
                            10_000L);
                    return new CreditRepository.RecordedPaymentBatch(
                            pay, List.of(new CreditRepository.RecordedUnitPayment(200L, SEMBAKO_ID, 10_000L)));
                });

        CreatePaymentResult first = service.recordPayment(
                cashier, clientUuid, SEMBAKO_ID, 1L, 10_000L, null, List.of(), null);
        when(repository.findPaymentGroupByClientUuid(clientUuid)).thenReturn(Optional.of(first.payment()));

        CreatePaymentResult replay = service.recordPayment(
                cashier, clientUuid, SEMBAKO_ID, 1L, 10_000L, null, List.of(), null);
        assertThat(replay.idempotentReplay()).isTrue();
        verify(repository, times(1)).recordPaymentBatch(any(), anyString(), anyLong(), anyString(), any(), anyLong(), any(), anyList(), any());

        assertThatThrownBy(() -> service.recordPayment(
                cashier, clientUuid, SEMBAKO_ID, 1L, 15_000L, null, List.of(), null))
                .isInstanceOf(CreditConflictException.class)
                .extracting(ex -> ((CreditConflictException) ex).errorCode())
                .isEqualTo("IDEMPOTENCY_CONFLICT");
    }
}
