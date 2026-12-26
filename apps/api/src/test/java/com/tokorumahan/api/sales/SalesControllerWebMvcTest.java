package com.tokorumahan.api.sales;

import static org.hamcrest.Matchers.nullValue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.tokorumahan.api.auth.AuthenticatedSession;
import com.tokorumahan.api.auth.infrastructure.SecurityConfiguration;
import com.tokorumahan.api.inventory.InsufficientStockException;
import com.tokorumahan.api.products.infrastructure.JsonNullableJacksonConfig;
import com.tokorumahan.api.sales.adapters.SalesController;
import com.tokorumahan.api.sales.adapters.SalesExceptionHandler;
import com.tokorumahan.api.sales.application.SalesService;
import com.tokorumahan.api.sales.domain.CreateSaleResult;
import com.tokorumahan.api.sales.domain.Sale;
import com.tokorumahan.api.sales.domain.SaleItem;
import com.tokorumahan.api.sales.domain.SaleItemAllocation;
import com.tokorumahan.api.sales.domain.SalePayment;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(controllers = SalesController.class)
@Import({SecurityConfiguration.class, SalesExceptionHandler.class, JsonNullableJacksonConfig.class})
class SalesControllerWebMvcTest {

    private static final UUID SEMBAKO_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final UUID CLIENT_UUID = UUID.fromString("11111111-1111-1111-1111-111111111111");

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    SalesService salesService;

    private static Authentication ownerAuth() {
        AuthenticatedSession session = new AuthenticatedSession(10L, 1L, "pemilik", "Ibu Sari", "owner", true, false);
        return new UsernamePasswordAuthenticationToken(
                session, null, List.of(new SimpleGrantedAuthority("ROLE_OWNER")));
    }

    private static Authentication cashierAuth() {
        AuthenticatedSession session = new AuthenticatedSession(20L, 2L, "kasir", "Mbak Ani", "cashier", true, false);
        return new UsernamePasswordAuthenticationToken(
                session, null, List.of(new SimpleGrantedAuthority("ROLE_CASHIER")));
    }

    @Test
    @Tag("REQ-F-SAL-014")
    @Tag("REQ-F-SAL-015")
    @Tag("REQ-F-SAL-016")
    void masksUnitCostForCashierEnforcesOwnerOnlyCancelAndMapsConflicts() throws Exception {
        Sale sample = new Sale(
                10L,
                "SAL-20261227-000010",
                CLIENT_UUID,
                "hash",
                SEMBAKO_ID,
                2L,
                "Mbak Ani",
                null,
                null,
                Instant.parse("2026-12-27T03:00:00Z"),
                "hp-1",
                29_000L,
                "completed",
                1,
                null,
                false,
                null,
                List.of(new SaleItem(
                        1L,
                        1L,
                        "Beras Ramos",
                        new BigDecimal("2.000"),
                        29_000L,
                        List.of(new SaleItemAllocation(
                                1L, 5L, new BigDecimal("2.000"), 14_500L, 29_000L, new BigDecimal("12000.00"), false)))),
                new SalePayment(29_000L, 30_000L, 1_000L, 0L, null),
                null,
                null,
                null,
                List.of());

        when(salesService.createSale(any(), eq(CLIENT_UUID), eq(SEMBAKO_ID), any(), any(), any(), any()))
                .thenReturn(new CreateSaleResult(sample, false))
                .thenReturn(new CreateSaleResult(sample, true));

        String payload = """
                {
                  "client_uuid": "11111111-1111-1111-1111-111111111111",
                  "business_unit_id": "00000000-0000-0000-0000-000000000001",
                  "items": [{"product_id": 1, "quantity": 2}],
                  "payment": {"cash_amount": 29000, "cash_received": 30000}
                }
                """;

        // Kasir membuat penjualan -> 201 Created, unit_cost WAJIB null (CON-10)
        mockMvc.perform(post("/api/v1/sales")
                        .with(authentication(cashierAuth()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.sale_number").value("SAL-20261227-000010"))
                .andExpect(jsonPath("$.data.payment.change_amount").value(1000))
                .andExpect(jsonPath("$.data.items[0].allocations[0].unit_cost").value(nullValue()));

        // Replay idempoten -> 200 OK
        mockMvc.perform(post("/api/v1/sales")
                        .with(authentication(cashierAuth()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(10));

        // Pemilik membaca detail -> unit_cost terlihat
        when(salesService.getSaleById(any(), eq(10L))).thenReturn(sample);
        mockMvc.perform(get("/api/v1/sales/10").with(authentication(ownerAuth())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items[0].allocations[0].unit_cost").value(12000.0));

        // Kasir ditolak membatalkan transaksi di layer security (403 FORBIDDEN, AC-SAL-016)
        mockMvc.perform(post("/api/v1/sales/10/cancel")
                        .with(authentication(cashierAuth()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"reason": "Salah tekan"}
                                """))
                .andExpect(status().isForbidden());

        // Stok kurang -> 409 INSUFFICIENT_STOCK
        when(salesService.createSale(any(), any(), any(), any(), any(), any(), any()))
                .thenThrow(new InsufficientStockException("Stok Beras tidak cukup."));
        mockMvc.perform(post("/api/v1/sales")
                        .with(authentication(cashierAuth()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("INSUFFICIENT_STOCK"));
    }
}
