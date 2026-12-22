package com.tokorumahan.api.inventory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.tokorumahan.api.TestcontainersConfiguration;
import com.tokorumahan.api.users.domain.PinHasher;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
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
class InventoryFlowIT {

    private static final UUID SEMBAKO_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final UUID GALON_ID = UUID.fromString("00000000-0000-0000-0000-000000000002");

    @Autowired
    MockMvc mockMvc;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    PinHasher pinHasher;

    @Autowired
    InventoryApi inventoryApi;

    private String ownerToken;
    private String cashierToken;

    @BeforeEach
    void setUp() throws Exception {
        jdbc.execute(
                "TRUNCATE TABLE audit_logs, stock_review_flags, shopping_list_items, stock_adjustments, stock_movements, inventory_batches, product_price_history, product_units, products, categories, user_sessions, owner_bootstrap_state, users RESTART IDENTITY CASCADE");

        mockMvc.perform(post("/api/v1/users/bootstrap")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"pemilik.inv","full_name":"Ibu Sari","initial_pin":"123456"}
                                """))
                .andExpect(status().isCreated());

        jdbc.update(
                "INSERT INTO users (username, full_name, role, pin_hash, is_active) VALUES (?, ?, 'cashier', ?, TRUE)",
                "kasir.inv",
                "Mbak Ani",
                pinHasher.hash("654321"));

        ownerToken = loginAndExtractToken("pemilik.inv", "123456", "owner-inv");
        cashierToken = loginAndExtractToken("kasir.inv", "654321", "cashier-inv");
    }

    @Test
    @Tag("REQ-F-INV-001")
    @Tag("REQ-F-INV-004")
    @Tag("REQ-F-INV-005")
    @Tag("REQ-F-INV-006")
    @Tag("REQ-F-INV-007")
    @Tag("REQ-F-INV-008")
    @Tag("REQ-F-INV-009")
    @Tag("REQ-F-INV-010")
    @Tag("REQ-F-INV-011")
    @Tag("REQ-F-INV-012")
    @Tag("REQ-F-INV-015")
    @Tag("REQ-F-INV-017")
    void enforcesEndToEndBatchesMovementsAdjustmentsShoppingListAndReviewFlags() throws Exception {
        // 1. Buat produk di SEMBAKO (id=1) dan GALON (id=2)
        mockMvc.perform(post("/api/v1/products")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"business_unit_id":"00000000-0000-0000-0000-000000000001","name":"Beras Ramos","base_unit":"kg","min_stock":10,"cost_price":12000,"selling_price":14500}
                                """))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/api/v1/products")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"business_unit_id":"00000000-0000-0000-0000-000000000002","name":"Air Galon","base_unit":"galon","min_stock":5,"cost_price":4000,"selling_price":6000}
                                """))
                .andExpect(status().isCreated());

        // 2. Penerimaan 2 batch via InventoryApi (harga berbeda antar batch)
        InventoryBatchSummary batch1 = inventoryApi.receiveStock(new ReceiveStockCommand(
                SEMBAKO_ID, 1L, new BigDecimal("20"), new BigDecimal("12000"), 14_000L,
                "purchase", 10L, Instant.parse("2026-12-20T02:00:00Z"), 1L, "Kulakan #10"));
        InventoryBatchSummary batch2 = inventoryApi.receiveStock(new ReceiveStockCommand(
                SEMBAKO_ID, 1L, new BigDecimal("15"), new BigDecimal("13000"), 15_500L,
                "purchase", 11L, Instant.parse("2026-12-22T02:00:00Z"), 1L, "Kulakan #11"));

        // 3. Pemilik melihat batch produk #1 -> 2 batch dengan harga masing-masing
        mockMvc.perform(get("/api/v1/products/1/batches")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(2))
                .andExpect(jsonPath("$.data[0].selling_price").value(14000))
                .andExpect(jsonPath("$.data[1].selling_price").value(15500));

        // 4. Penyesuaian barang rusak memilih batch fisik #2 (-5 kg) + alasan wajib
        mockMvc.perform(post("/api/v1/stock-adjustments")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "business_unit_id": "00000000-0000-0000-0000-000000000001",
                                  "product_id": 1,
                                  "batch_id": %d,
                                  "adjustment_type": "damaged",
                                  "quantity_change": -5,
                                  "reason": "Karung robek di gudang"
                                }
                                """.formatted(batch2.id())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.batch_id").value(batch2.id()));

        // Kasir melihat stok SEMBAKO terpisah (30 kg = aman), GALON terpisah (0 = habis)
        mockMvc.perform(get("/api/v1/inventory/stock")
                        .param("business_unit_id", SEMBAKO_ID.toString())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cashierToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].stock_qty").value(30.0))
                .andExpect(jsonPath("$.data[0].stock_status").value("aman"));

        mockMvc.perform(get("/api/v1/inventory/stock")
                        .param("business_unit_id", GALON_ID.toString())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cashierToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].stock_status").value("habis"));

        // 5. Daftar kulakan manual tidak menambah stok otomatis
        mockMvc.perform(post("/api/v1/shopping-list")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"business_unit_id":"00000000-0000-0000-0000-000000000002","product_id":2,"planned_qty":10,"unit_label":"galon","note":"Pesan pagi"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status").value("pending"));

        mockMvc.perform(patch("/api/v1/shopping-list/1")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"purchased\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("purchased"));

        // 6. Konflik stok offline -> open review flag -> Pemilik tutup dengan catatan
        List<BatchAllocation> deficit = inventoryApi.allocateStock(new AllocateStockCommand(
                GALON_ID, 2L, null, new BigDecimal("2"),
                "sale", "sale", 999L, true, Instant.parse("2026-12-23T05:00:00Z"), 2L, "Offline sale #999"));
        assertThat(deficit.getFirst().deficit()).isTrue();

        mockMvc.perform(get("/api/v1/stock-review-flags")
                        .param("business_unit_id", GALON_ID.toString())
                        .param("status", "open")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1));

        mockMvc.perform(post("/api/v1/stock-review-flags/1/resolve")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"resolution_note\":\"Sudah hitung fisik dan rekonsiliasi\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("resolved"));

        // 7. Pastikan ledger stock_movements mencatat seluruh kejadian (2 purchase + 1 damaged + 1 offline sale)
        Integer movementCount = jdbc.queryForObject("SELECT count(*) FROM stock_movements", Integer.class);
        assertThat(movementCount).isEqualTo(4);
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
