package com.tokorumahan.api.purchasing;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.tokorumahan.api.TestcontainersConfiguration;
import com.tokorumahan.api.users.domain.PinHasher;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class PurchasingFlowIT {

    private static final UUID SEMBAKO_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");

    @Autowired
    MockMvc mockMvc;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    PinHasher pinHasher;

    private String ownerToken;
    private String cashierToken;

    @BeforeEach
    void setUp() throws Exception {
        jdbc.execute(
                "TRUNCATE TABLE audit_logs, stock_purchase_items, stock_purchases, stock_review_flags, shopping_list_items, stock_adjustments, stock_movements, inventory_batches, product_price_history, product_units, products, categories, user_sessions, owner_bootstrap_state, users RESTART IDENTITY CASCADE");

        mockMvc.perform(post("/api/v1/users/bootstrap")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"pemilik.pur","full_name":"Ibu Sari","initial_pin":"123456"}
                                """))
                .andExpect(status().isCreated());

        jdbc.update(
                "INSERT INTO users (username, full_name, role, pin_hash, is_active) VALUES (?, ?, 'cashier', ?, TRUE)",
                "kasir.pur",
                "Mbak Ani",
                pinHasher.hash("654321"));

        ownerToken = loginAndExtractToken("pemilik.pur", "123456", "owner-pur");
        cashierToken = loginAndExtractToken("kasir.pur", "654321", "cashier-pur");
    }

    @Test
    @Tag("REQ-F-INV-002")
    @Tag("REQ-F-INV-003")
    @Tag("REQ-F-INV-004")
    @Tag("REQ-F-INV-014")
    @Tag("REQ-F-INV-015")
    void recordsPurchaseAtomicallyConvertsKarungCreatesInvBatchAndTracksProductHistory() throws Exception {
        // 1. Buat produk Beras Ramos dengan satuan karung = 50 kg
        mockMvc.perform(post("/api/v1/products")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "business_unit_id": "00000000-0000-0000-0000-000000000001",
                                  "name": "Beras Ramos",
                                  "base_unit": "kg",
                                  "min_stock": 10,
                                  "cost_price": 12000,
                                  "selling_price": 14500,
                                  "units": [{"unit_name": "karung", "factor_to_base": 50}]
                                }
                                """))
                .andExpect(status().isCreated());

        // 2. Kasir dilarang mencatat kulakan -> 403
        mockMvc.perform(post("/api/v1/stock-purchases")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cashierToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "business_unit_id": "00000000-0000-0000-0000-000000000001",
                                  "purchase_date": "2026-12-23",
                                  "items": [{"product_id": 1, "unit_name": "karung", "quantity_purchased": 1, "line_cost": 600000, "selling_price": 14500}]
                                }
                                """))
                .andExpect(status().isForbidden());

        // 3. Pemilik mencatat kulakan 2 karung beras (belum dibayar -> stok tetap masuk 100 kg)
        String payload = """
                {
                  "business_unit_id": "00000000-0000-0000-0000-000000000001",
                  "client_uuid": "22222222-2222-2222-2222-222222222222",
                  "purchase_date": "2026-12-23",
                  "paid_from_cash": false,
                  "note": "Agen Pasar Induk",
                  "items": [{"product_id": 1, "unit_name": "karung", "quantity_purchased": 2, "line_cost": 1200000, "selling_price": 15000}]
                }
                """;

        mockMvc.perform(post("/api/v1/stock-purchases")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.total_cost").value(1200000))
                .andExpect(jsonPath("$.data.payment_status").value("unpaid"))
                .andExpect(jsonPath("$.data.items[0].quantity_base").value(100.0))
                .andExpect(jsonPath("$.data.items[0].unit_cost").value(12000.0))
                .andExpect(jsonPath("$.data.items[0].batch_id").value(1));

        // Retry dengan client_uuid yang sama -> 200 OK tanpa batch ganda
        mockMvc.perform(post("/api/v1/stock-purchases")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(1));

        // 4. Verifikasi stok di INV bertambah 100 kg dan 1 batch + 1 stock_movement tercatat
        mockMvc.perform(get("/api/v1/inventory/stock")
                        .param("business_unit_id", SEMBAKO_ID.toString())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].stock_qty").value(100.0))
                .andExpect(jsonPath("$.data[0].stock_status").value("aman"));

        assertThat(jdbc.queryForObject("SELECT count(*) FROM inventory_batches", Integer.class)).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM stock_movements WHERE movement_type = 'purchase'", Integer.class))
                .isEqualTo(1);

        // 5. Riwayat kulakan produk dapat ditelusuri
        mockMvc.perform(get("/api/v1/products/1/purchase-history")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].unit_name").value("karung"))
                .andExpect(jsonPath("$.data[0].unit_cost").value(12000.0));
    }

    private String loginAndExtractToken(String username, String pin, String deviceId) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"%s","pin":"%s","device_id":"%s"}
                                """.formatted(username, pin, deviceId)))
                .andExpect(status().isOk())
                .andReturn();
        String json = result.getResponse().getContentAsString();
        String marker = "\"token\":\"";
        int start = json.indexOf(marker) + marker.length();
        return json.substring(start, json.indexOf('"', start));
    }
}
