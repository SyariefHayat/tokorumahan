package com.tokorumahan.api.products;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.tokorumahan.api.TestcontainersConfiguration;
import com.tokorumahan.api.users.domain.PinHasher;
import java.math.BigDecimal;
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
class ProductFlowIT {

    private static final UUID SEMBAKO_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final UUID GALON_ID = UUID.fromString("00000000-0000-0000-0000-000000000002");

    @Autowired
    MockMvc mockMvc;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    PinHasher pinHasher;

    @Autowired
    ProductApi productApi;

    private String ownerToken;
    private String cashierToken;

    @BeforeEach
    void setUp() throws Exception {
        jdbc.execute(
                "TRUNCATE TABLE audit_logs, product_price_history, product_units, products, categories, user_sessions, owner_bootstrap_state, users RESTART IDENTITY CASCADE");

        mockMvc.perform(post("/api/v1/users/bootstrap")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"pemilik.prd","full_name":"Ibu Sari","initial_pin":"123456"}
                                """))
                .andExpect(status().isCreated());

        jdbc.update(
                "INSERT INTO users (username, full_name, role, pin_hash, is_active) VALUES (?, ?, 'cashier', ?, TRUE)",
                "kasir.prd",
                "Mbak Ani",
                pinHasher.hash("654321"));

        ownerToken = loginAndExtractToken("pemilik.prd", "123456", "owner-prd");
        cashierToken = loginAndExtractToken("kasir.prd", "654321", "cashier-prd");
    }

    @Test
    @Tag("REQ-F-PRD-001")
    @Tag("REQ-F-PRD-002")
    @Tag("REQ-F-PRD-003")
    @Tag("REQ-F-PRD-004")
    @Tag("REQ-F-PRD-005")
    @Tag("REQ-F-PRD-006")
    @Tag("REQ-F-PRD-008")
    @Tag("REQ-F-PRD-009")
    @Tag("REQ-F-PRD-010")
    @Tag("REQ-F-SAL-002")
    @Tag("REQ-F-SAL-003")
    void enforcesCatalogLifecycleUnitsPriceHistoryAuditAndCashierPrivacy() throws Exception {
        // 1. Buat kategori di SEMBAKO (id=1) dan GALON (id=2)
        mockMvc.perform(post("/api/v1/categories")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"business_unit_id":"00000000-0000-0000-0000-000000000001","name":"Beras"}
                                """))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/api/v1/categories")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"business_unit_id":"00000000-0000-0000-0000-000000000002","name":"Air Mineral"}
                                """))
                .andExpect(status().isCreated());

        // 2. Kategori lintas unit ditolak 422 (AC-PRD-001, CON-02)
        mockMvc.perform(post("/api/v1/products")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "business_unit_id": "00000000-0000-0000-0000-000000000001",
                                  "category_id": 2,
                                  "name": "Beras Salah Unit",
                                  "base_unit": "kg",
                                  "selling_price": 14000
                                }
                                """))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.error.code").value("INVALID_CATEGORY_REFERENCE"));

        // 3. Pemilik membuat produk Beras dengan satuan alternatif 1 karung = 50 kg
        mockMvc.perform(post("/api/v1/products")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "business_unit_id": "00000000-0000-0000-0000-000000000001",
                                  "category_id": 1,
                                  "code": "BRS-01",
                                  "barcode": "8991234567890",
                                  "name": "Beras Ramos",
                                  "base_unit": "kg",
                                  "min_stock": 10,
                                  "cost_price": 12000,
                                  "selling_price": 14500,
                                  "units": [{"unit_name": "karung", "factor_to_base": 50}]
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.id").value(1))
                .andExpect(jsonPath("$.data.current_cost_price").value(12000))
                .andExpect(jsonPath("$.data.current_selling_price").value(14500))
                .andExpect(jsonPath("$.data.units[0].unit_name").value("karung"));

        // Konversi melalui ProductApi: 1 karung -> 50.000 kg
        assertThat(productApi.convertToBaseUnit(1L, "karung", BigDecimal.ONE))
                .isEqualByComparingTo("50.000");

        // 4. Duplikat nama/kode/barcode pada unit sama -> 409 DUPLICATE_PRODUCT
        mockMvc.perform(post("/api/v1/products")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "business_unit_id": "00000000-0000-0000-0000-000000000001",
                                  "category_id": 1,
                                  "name": "beras ramos",
                                  "base_unit": "kg",
                                  "selling_price": 15000
                                }
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("DUPLICATE_PRODUCT"));

        // 5. Kasir mencari produk -> hanya ProductPublic tanpa current_cost_price (CON-10)
        MvcResult cashierRes = mockMvc.perform(get("/api/v1/products")
                        .param("business_unit_id", SEMBAKO_ID.toString())
                        .param("barcode", "8991234567890")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cashierToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].sale_price").value(14500))
                .andExpect(jsonPath("$.data[0].current_cost_price").doesNotExist())
                .andReturn();
        assertThat(cashierRes.getResponse().getContentAsString())
                .doesNotContain("current_cost_price")
                .doesNotContain("12000");

        // Kasir ditolak 403 pada riwayat harga & operasi tulis
        mockMvc.perform(get("/api/v1/products/1/price-history")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cashierToken))
                .andExpect(status().isForbidden());

        // 6. Pemilik memperbarui harga -> product_price_history bertambah append-only + audit log
        mockMvc.perform(patch("/api/v1/products/1")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"current_cost_price": 12500, "current_selling_price": 15000}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.current_cost_price").value(12500))
                .andExpect(jsonPath("$.data.current_selling_price").value(15000));

        mockMvc.perform(get("/api/v1/products/1/price-history")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(2))
                .andExpect(jsonPath("$.data[0].old_selling_price").value(14500))
                .andExpect(jsonPath("$.data[0].new_selling_price").value(15000));

        // 7. Pemilik memperbarui satuan konversi via PUT /units
        mockMvc.perform(put("/api/v1/products/1/units")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                [{"unit_name":"karung","factor_to_base":50},{"unit_name":"sak","factor_to_base":25}]
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(2));

        // 8. Pemilik menonaktifkan produk -> Kasir default tidak lagi melihatnya (CON-04, AC-PRD-009)
        mockMvc.perform(patch("/api/v1/products/1")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"is_active\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.is_active").value(false));

        mockMvc.perform(get("/api/v1/products")
                        .param("business_unit_id", SEMBAKO_ID.toString())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cashierToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(0));

        // Audit logs tercatat untuk create, price update, units update, dan deactivate
        Integer auditCount = jdbc.queryForObject(
                "SELECT count(*) FROM audit_logs WHERE entity_type = 'product' AND entity_id = '1'",
                Integer.class);
        assertThat(auditCount).isEqualTo(4);

        // Isolasi unit: produk SEMBAKO tidak muncul pada unit GALON
        mockMvc.perform(get("/api/v1/products")
                        .param("business_unit_id", GALON_ID.toString())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(0));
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
