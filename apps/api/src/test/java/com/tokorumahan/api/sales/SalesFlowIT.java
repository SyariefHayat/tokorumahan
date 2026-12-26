package com.tokorumahan.api.sales;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.tokorumahan.api.TestDatabaseCleaner;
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
class SalesFlowIT {

    private static final UUID SEMBAKO_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");

    @Autowired
    MockMvc mockMvc;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    PinHasher pinHasher;

    private String ownerToken;
    private String cashier1Token;
    private String cashier2Token;

    @BeforeEach
    void setUp() throws Exception {
        TestDatabaseCleaner.reset(jdbc);

        mockMvc.perform(post("/api/v1/users/bootstrap")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"pemilik.sal","full_name":"Ibu Sari","initial_pin":"123456"}
                                """))
                .andExpect(status().isCreated());

        jdbc.update(
                "INSERT INTO users (username, full_name, role, pin_hash, is_active) VALUES (?, ?, 'cashier', ?, TRUE)",
                "kasir1.sal",
                "Mbak Ani",
                pinHasher.hash("654321"));
        jdbc.update(
                "INSERT INTO users (username, full_name, role, pin_hash, is_active) VALUES (?, ?, 'cashier', ?, TRUE)",
                "kasir2.sal",
                "Mas Budi",
                pinHasher.hash("112233"));

        ownerToken = loginAndExtractToken("pemilik.sal", "123456", "owner-sal");
        cashier1Token = loginAndExtractToken("kasir1.sal", "654321", "cashier1-sal");
        cashier2Token = loginAndExtractToken("kasir2.sal", "112233", "cashier2-sal");
    }

    @Test
    @Tag("REQ-F-SAL-001")
    @Tag("REQ-F-SAL-004")
    @Tag("REQ-F-SAL-006")
    @Tag("REQ-F-SAL-008")
    @Tag("REQ-F-SAL-009")
    @Tag("REQ-F-SAL-010")
    @Tag("REQ-F-SAL-011")
    @Tag("REQ-F-SAL-012")
    @Tag("REQ-F-SAL-013")
    @Tag("REQ-F-SAL-014")
    @Tag("REQ-F-SAL-015")
    @Tag("REQ-F-SAL-016")
    @Tag("REQ-F-SAL-017")
    @Tag("REQ-F-SAL-018")
    @Tag("REQ-F-SAL-019")
    @Tag("REQ-F-SAL-020")
    void enforcesEndToEndSaleAtomicityMultiBatchPricingIdempotencyCorrectionCancellationAndRbac() throws Exception {
        // 1. Pemilik buat produk Beras Ramos (id=1) dan 2 batch berbeda harga jual & modal
        mockMvc.perform(post("/api/v1/products")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "business_unit_id": "00000000-0000-0000-0000-000000000001",
                                  "name": "Beras Ramos",
                                  "base_unit": "kg",
                                  "min_stock": 2,
                                  "cost_price": 12000,
                                  "selling_price": 14000
                                }
                                """))
                .andExpect(status().isCreated());

        // Batch 1: 2 kg @ jual 14.000, modal 12.000
        mockMvc.perform(post("/api/v1/stock-purchases")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "business_unit_id": "00000000-0000-0000-0000-000000000001",
                                  "purchase_date": "2026-12-26",
                                  "paid_from_cash": false,
                                  "items": [{"product_id": 1, "quantity_purchased": 2, "line_cost": 24000, "selling_price": 14000}]
                                }
                                """))
                .andExpect(status().isCreated());

        // Batch 2: 3 kg @ jual 15.000, modal 13.000 (total stok 5 kg)
        mockMvc.perform(post("/api/v1/stock-purchases")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "business_unit_id": "00000000-0000-0000-0000-000000000001",
                                  "purchase_date": "2026-12-27",
                                  "paid_from_cash": false,
                                  "items": [{"product_id": 1, "quantity_purchased": 3, "line_cost": 39000, "selling_price": 15000}]
                                }
                                """))
                .andExpect(status().isCreated());

        // Daftarkan pelanggan bon terlebih dahulu di CRD (id=1)
        mockMvc.perform(post("/api/v1/customers")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cashier1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Bu Rina", "phone": "08123456789"}
                                """))
                .andExpect(status().isCreated());

        // 2. Kasir 1 menjual 3 kg dengan kombinasi tunai Rp30.000 (diterima Rp50.000) + bon Rp13.000
        String salePayload = """
                {
                  "client_uuid": "11111111-1111-1111-1111-111111111111",
                  "business_unit_id": "00000000-0000-0000-0000-000000000001",
                  "device_id": "hp-bersama",
                  "items": [{"product_id": 1, "quantity": 3}],
                  "payment": {
                    "cash_amount": 30000,
                    "cash_received": 50000,
                    "customer_id": 1,
                    "customer_name": "Bu Rina"
                  },
                  "note": "Sebagian bon"
                }
                """;

        mockMvc.perform(post("/api/v1/sales")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cashier1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(salePayload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.id").value(1))
                .andExpect(jsonPath("$.data.cashier.name").value("Mbak Ani"))
                .andExpect(jsonPath("$.data.total_amount").value(43000))
                .andExpect(jsonPath("$.data.payment.cash_amount").value(30000))
                .andExpect(jsonPath("$.data.payment.cash_received").value(50000))
                .andExpect(jsonPath("$.data.payment.change_amount").value(20000))
                .andExpect(jsonPath("$.data.payment.bon_amount").value(13000))
                .andExpect(jsonPath("$.data.items[0].allocations.length()").value(2))
                .andExpect(jsonPath("$.data.items[0].allocations[0].unit_price").value(14000))
                .andExpect(jsonPath("$.data.items[0].allocations[1].unit_price").value(15000))
                .andExpect(jsonPath("$.data.items[0].allocations[0].unit_cost").value(nullValue()));

        // Pemilik membaca transaksi sama -> unit_cost terlihat (CON-10)
        mockMvc.perform(get("/api/v1/sales/1").header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items[0].allocations[0].unit_cost").value(12000.0))
                .andExpect(jsonPath("$.data.items[0].allocations[1].unit_cost").value(13000.0));

        assertThat(remainingStockKg()).isEqualByComparingTo("2.000");

        // 3. Idempotensi retry: payload sama -> 200 OK tanpa pengurangan stok ulang; payload beda -> 409
        mockMvc.perform(post("/api/v1/sales")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cashier1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(salePayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(1));
        assertThat(remainingStockKg()).isEqualByComparingTo("2.000");

        mockMvc.perform(post("/api/v1/sales")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cashier1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "client_uuid": "11111111-1111-1111-1111-111111111111",
                                  "business_unit_id": "00000000-0000-0000-0000-000000000001",
                                  "items": [{"product_id": 1, "quantity": 1}],
                                  "payment": {"cash_amount": 15000, "cash_received": 15000}
                                }
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("IDEMPOTENCY_CONFLICT"));

        // 4. Atomisitas gagal: stok kurang -> 409; uang kurang -> 422; bon tanpa pelanggan -> 422 (tanpa data parsial)
        mockMvc.perform(post("/api/v1/sales")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cashier1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "client_uuid": "22222222-2222-2222-2222-222222222222",
                                  "business_unit_id": "00000000-0000-0000-0000-000000000001",
                                  "items": [{"product_id": 1, "quantity": 5}],
                                  "payment": {"cash_amount": 75000, "cash_received": 75000}
                                }
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("INSUFFICIENT_STOCK"));

        mockMvc.perform(post("/api/v1/sales")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cashier1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "client_uuid": "33333333-3333-3333-3333-333333333333",
                                  "business_unit_id": "00000000-0000-0000-0000-000000000001",
                                  "items": [{"product_id": 1, "quantity": 1}],
                                  "payment": {"cash_amount": 15000, "cash_received": 10000}
                                }
                                """))
                .andExpect(status().isUnprocessableEntity());

        mockMvc.perform(post("/api/v1/sales")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cashier1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "client_uuid": "44444444-4444-4444-4444-444444444444",
                                  "business_unit_id": "00000000-0000-0000-0000-000000000001",
                                  "items": [{"product_id": 1, "quantity": 1}],
                                  "payment": {"cash_amount": 0, "cash_received": 0}
                                }
                                """))
                .andExpect(status().isUnprocessableEntity());

        assertThat(jdbc.queryForObject("SELECT count(*) FROM sales", Integer.class)).isEqualTo(1);
        assertThat(remainingStockKg()).isEqualByComparingTo("2.000");

        // 5. Isolasi Kasir: Kasir 2 tidak melihat transaksi Kasir 1
        mockMvc.perform(get("/api/v1/sales").header(HttpHeaders.AUTHORIZATION, "Bearer " + cashier2Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(0));
        mockMvc.perform(get("/api/v1/sales/1").header(HttpHeaders.AUTHORIZATION, "Bearer " + cashier2Token))
                .andExpect(status().isForbidden());

        // 6. Koreksi beralasan oleh Kasir 1 di hari yang sama -> ubah ke 1 kg tunai Rp14.000
        mockMvc.perform(post("/api/v1/sales/1/corrections")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cashier1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "reason": "Pelanggan jadi beli 1 kg saja",
                                  "items": [{"product_id": 1, "quantity": 1}],
                                  "payment": {"cash_amount": 14000, "cash_received": 15000}
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total_amount").value(14000))
                .andExpect(jsonPath("$.data.payment.change_amount").value(1000))
                .andExpect(jsonPath("$.data.payment.bon_amount").value(0))
                .andExpect(jsonPath("$.data.corrections.length()").value(1))
                .andExpect(jsonPath("$.data.corrections[0].reason").value("Pelanggan jadi beli 1 kg saja"));

        assertThat(remainingStockKg()).isEqualByComparingTo("4.000");
        // Append-only: baris sale_items revisi 1 tetap tersimpan dengan is_current = false (CON-04)
        assertThat(jdbc.queryForObject("SELECT count(*) FROM sale_items WHERE sale_id = 1", Integer.class))
                .isEqualTo(2);

        // 7. Pembatalan: Kasir ditolak (403), Pemilik berhasil -> stok kembali penuh 5 kg, riwayat tetap ada
        mockMvc.perform(post("/api/v1/sales/1/cancel")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cashier1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"reason": "Coba batal"}
                                """))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/sales/1/cancel")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"reason": "Pelanggan membatalkan pembelian"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("cancelled"))
                .andExpect(jsonPath("$.data.cancellation_reason").value("Pelanggan membatalkan pembelian"));

        assertThat(remainingStockKg()).isEqualByComparingTo("5.000");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM sale_cancellations WHERE sale_id = 1", Integer.class))
                .isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM audit_logs WHERE entity_type = 'sale'", Integer.class))
                .isEqualTo(3); // SALE_CREATED, SALE_CORRECTED, SALE_CANCELLED
    }

    private BigDecimal remainingStockKg() {
        return jdbc.queryForObject(
                "SELECT COALESCE(SUM(remaining_qty), 0) FROM inventory_batches WHERE product_id = 1",
                BigDecimal.class);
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
