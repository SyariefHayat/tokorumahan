package com.tokorumahan.api.purchasing;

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
import com.tokorumahan.api.products.infrastructure.JsonNullableJacksonConfig;
import com.tokorumahan.api.purchasing.adapters.PurchasingController;
import com.tokorumahan.api.purchasing.adapters.PurchasingExceptionHandler;
import com.tokorumahan.api.purchasing.application.PurchasingService;
import com.tokorumahan.api.purchasing.domain.CreatePurchaseResult;
import com.tokorumahan.api.purchasing.domain.StockPurchase;
import com.tokorumahan.api.purchasing.domain.StockPurchaseItem;
import java.math.BigDecimal;
import java.time.LocalDate;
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

@WebMvcTest(controllers = PurchasingController.class)
@Import({SecurityConfiguration.class, PurchasingExceptionHandler.class, JsonNullableJacksonConfig.class})
class PurchasingControllerWebMvcTest {

    private static final UUID SEMBAKO_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    PurchasingService purchasingService;

    private static Authentication ownerAuth() {
        AuthenticatedSession session = new AuthenticatedSession(1L, 10L, "pemilik", "Ibu Sari", "owner", true, false);
        return new UsernamePasswordAuthenticationToken(
                session, null, List.of(new SimpleGrantedAuthority("ROLE_OWNER")));
    }

    private static Authentication cashierAuth() {
        AuthenticatedSession session = new AuthenticatedSession(2L, 20L, "kasir", "Mbak Ani", "cashier", true, false);
        return new UsernamePasswordAuthenticationToken(
                session, null, List.of(new SimpleGrantedAuthority("ROLE_CASHIER")));
    }

    @Test
    @Tag("REQ-F-INV-002")
    @Tag("REQ-F-INV-015")
    void enforcesOwnerOnlyRbacAndReturns201Or200ForIdempotentReplay() throws Exception {
        // Kasir dilarang mengakses semua endpoint PUR (AC-PUR-005, CON-10)
        mockMvc.perform(get("/api/v1/stock-purchases").with(authentication(cashierAuth())))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/products/1/purchase-history").with(authentication(cashierAuth())))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/v1/stock-purchases")
                        .with(authentication(cashierAuth()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "business_unit_id": "00000000-0000-0000-0000-000000000001",
                                  "purchase_date": "2026-12-23",
                                  "items": [{"product_id": 1, "quantity_purchased": 1, "line_cost": 600000, "selling_price": 14500}]
                                }
                                """))
                .andExpect(status().isForbidden());

        StockPurchase sample = new StockPurchase(
                10L, SEMBAKO_ID, UUID.fromString("11111111-1111-1111-1111-111111111111"),
                LocalDate.of(2026, 12, 23), 600_000L, true, "paid", "Agen beras",
                List.of(new StockPurchaseItem(
                        1L, 10L, SEMBAKO_ID, 1L, "Beras Ramos", BigDecimal.ONE, "karung",
                        new BigDecimal("50.000"), new BigDecimal("50.000"), 600_000L,
                        new BigDecimal("12000.00"), 14_500L, 100L, LocalDate.of(2026, 12, 23))),
                1L);

        when(purchasingService.createStockPurchase(any(), eq(SEMBAKO_ID), any(), any(), any(), any(), any()))
                .thenReturn(new CreatePurchaseResult(sample, false))
                .thenReturn(new CreatePurchaseResult(sample, true));

        String payload = """
                {
                  "business_unit_id": "00000000-0000-0000-0000-000000000001",
                  "client_uuid": "11111111-1111-1111-1111-111111111111",
                  "purchase_date": "2026-12-23",
                  "paid_from_cash": true,
                  "note": "Agen beras",
                  "items": [{"product_id": 1, "unit_name": "karung", "quantity_purchased": 1, "line_cost": 600000, "selling_price": 14500}]
                }
                """;

        mockMvc.perform(post("/api/v1/stock-purchases")
                        .with(authentication(ownerAuth()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.id").value(10))
                .andExpect(jsonPath("$.data.total_cost").value(600000))
                .andExpect(jsonPath("$.data.payment_status").value("paid"))
                .andExpect(jsonPath("$.data.items[0].batch_id").value(100));

        // Replay idempoten mengembalikan 200 OK
        mockMvc.perform(post("/api/v1/stock-purchases")
                        .with(authentication(ownerAuth()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(10));
    }
}
