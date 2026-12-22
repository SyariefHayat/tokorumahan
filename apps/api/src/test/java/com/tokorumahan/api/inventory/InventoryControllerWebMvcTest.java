package com.tokorumahan.api.inventory;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.tokorumahan.api.auth.AuthenticatedSession;
import com.tokorumahan.api.auth.infrastructure.SecurityConfiguration;
import com.tokorumahan.api.inventory.adapters.InventoryController;
import com.tokorumahan.api.inventory.adapters.InventoryExceptionHandler;
import com.tokorumahan.api.inventory.application.InventoryService;
import com.tokorumahan.api.inventory.domain.InsufficientStockException;
import com.tokorumahan.api.inventory.domain.InventoryPage;
import com.tokorumahan.api.inventory.domain.StockAdjustment;
import com.tokorumahan.api.inventory.domain.StockLevelView;
import com.tokorumahan.api.inventory.domain.StockStatus;
import com.tokorumahan.api.products.infrastructure.JsonNullableJacksonConfig;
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

@WebMvcTest(controllers = InventoryController.class)
@Import({SecurityConfiguration.class, InventoryExceptionHandler.class, JsonNullableJacksonConfig.class})
class InventoryControllerWebMvcTest {

    private static final UUID SEMBAKO_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    InventoryService inventoryService;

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
    @Tag("REQ-F-INV-001")
    @Tag("REQ-F-INV-015")
    void allowsCashierToReadStockLevelsButForbidsOwnerOnlyInventoryEndpoints() throws Exception {
        when(inventoryService.listStockLevels(eq(SEMBAKO_ID), isNull(), eq(1), eq(25)))
                .thenReturn(new InventoryPage<>(
                        List.of(new StockLevelView(
                                1L, SEMBAKO_ID, "Beras Ramos", "kg",
                                new BigDecimal("10.000"), new BigDecimal("25.000"), StockStatus.AMAN)),
                        1, 25, 1));

        mockMvc.perform(get("/api/v1/inventory/stock")
                        .param("business_unit_id", SEMBAKO_ID.toString())
                        .with(authentication(cashierAuth())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].product_id").value(1))
                .andExpect(jsonPath("$.data[0].stock_status").value("aman"));

        // Kasir dilarang pada endpoint khusus Pemilik (CON-10)
        mockMvc.perform(get("/api/v1/inventory/low-stock").with(authentication(cashierAuth())))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/inventory/movements").with(authentication(cashierAuth())))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/products/1/batches").with(authentication(cashierAuth())))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/v1/stock-adjustments")
                        .with(authentication(cashierAuth()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"business_unit_id":"00000000-0000-0000-0000-000000000001","product_id":1,"adjustment_type":"damaged","quantity_change":-1,"reason":"Rusak"}
                                """))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/shopping-list").with(authentication(cashierAuth())))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/stock-review-flags").with(authentication(cashierAuth())))
                .andExpect(status().isForbidden());
    }

    @Test
    @Tag("REQ-F-INV-007")
    @Tag("REQ-F-INV-008")
    void createsStockAdjustmentAndMapsInsufficientStockTo409() throws Exception {
        when(inventoryService.createStockAdjustment(
                any(), eq(SEMBAKO_ID), eq(1L), isNull(), eq("correction"),
                eq(new BigDecimal("10")), eq(new BigDecimal("12000")), eq(14500L), eq("Stok awal")))
                .thenReturn(new StockAdjustment(
                        1L, SEMBAKO_ID, 1L, 5L, "correction",
                        new BigDecimal("10.000"), new BigDecimal("12000.00"), "Stok awal",
                        1L, Instant.parse("2026-12-23T05:00:00Z")));

        mockMvc.perform(post("/api/v1/stock-adjustments")
                        .with(authentication(ownerAuth()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "business_unit_id": "00000000-0000-0000-0000-000000000001",
                                  "product_id": 1,
                                  "adjustment_type": "correction",
                                  "quantity_change": 10,
                                  "unit_cost": 12000,
                                  "selling_price": 14500,
                                  "reason": "Stok awal"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.id").value(1))
                .andExpect(jsonPath("$.data.batch_id").value(5))
                .andExpect(jsonPath("$.data.unit_cost").value(12000.00));

        when(inventoryService.createStockAdjustment(
                any(), eq(SEMBAKO_ID), eq(1L), isNull(), eq("damaged"),
                eq(new BigDecimal("-99")), isNull(), isNull(), eq("Rusak parah")))
                .thenThrow(new InsufficientStockException("Stok tidak mencukupi."));

        mockMvc.perform(post("/api/v1/stock-adjustments")
                        .with(authentication(ownerAuth()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "business_unit_id": "00000000-0000-0000-0000-000000000001",
                                  "product_id": 1,
                                  "adjustment_type": "damaged",
                                  "quantity_change": -99,
                                  "reason": "Rusak parah"
                                }
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("INSUFFICIENT_STOCK"));
    }
}
