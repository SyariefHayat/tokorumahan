package com.tokorumahan.api.operations;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.tokorumahan.api.TestDatabaseCleaner;
import com.tokorumahan.api.TestcontainersConfiguration;
import com.tokorumahan.api.users.domain.PinHasher;
import java.time.LocalDate;
import java.time.ZoneId;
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
class OperationsFlowIT {

    private static final String SEMBAKO_ID = "00000000-0000-0000-0000-000000000001";
    private static final String GALON_ID = "00000000-0000-0000-0000-000000000002";

    @Autowired
    MockMvc mockMvc;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    PinHasher pinHasher;

    private String ownerToken;
    private String cashierToken;
    private LocalDate todayWib;

    @BeforeEach
    void setUp() throws Exception {
        TestDatabaseCleaner.reset(jdbc);
        todayWib = LocalDate.now(ZoneId.of("Asia/Jakarta"));

        mockMvc.perform(post("/api/v1/users/bootstrap")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"pemilik.ops","full_name":"Ibu Sari","initial_pin":"123456"}
                                """))
                .andExpect(status().isCreated());

        jdbc.update(
                "INSERT INTO users (username, full_name, role, pin_hash, is_active) VALUES (?, ?, 'cashier', ?, TRUE)",
                "kasir.ops",
                "Mbak Ani",
                pinHasher.hash("654321"));

        ownerToken = loginAndExtractToken("pemilik.ops", "123456", "owner-ops");
        cashierToken = loginAndExtractToken("kasir.ops", "654321", "cashier-ops");
    }

    @Test
    @Tag("REQ-F-OPS-001")
    @Tag("REQ-F-OPS-002")
    @Tag("REQ-F-OPS-003")
    @Tag("REQ-F-OPS-004")
    @Tag("REQ-F-OPS-005")
    @Tag("REQ-F-OPS-006")
    @Tag("REQ-F-OPS-007")
    @Tag("REQ-F-OPS-008")
    @Tag("REQ-F-OPS-009")
    @Tag("REQ-F-OPS-010")
    @Tag("REQ-F-OPS-011")
    @Tag("REQ-F-OPS-012")
    void runsCompleteDailyOperationLifecycleWithReconciliationAndOwnerCorrection() throws Exception {
        // 1. Pemilik buka SEMBAKO (saldo awal Rp200.000) & tandai GALON tidak beroperasi pada hari yang sama
        mockMvc.perform(post("/api/v1/daily-operations/open")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"business_unit_id":"%s","operation_date":"%s","opening_balance":200000,"note":"Uang receh pagi"}
                                """.formatted(SEMBAKO_ID, todayWib)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.id").value(1))
                .andExpect(jsonPath("$.data.status").value("open"))
                .andExpect(jsonPath("$.data.opening_balance").value(200000));

        // Duplikat buka di unit & tanggal yang sama -> 409 ALREADY_OPEN
        mockMvc.perform(post("/api/v1/daily-operations/open")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"business_unit_id":"%s","operation_date":"%s","opening_balance":50000}
                                """.formatted(SEMBAKO_ID, todayWib)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("ALREADY_OPEN"));

        // Unit berbeda (GALON) dapat ditandai tidak beroperasi secara independen
        mockMvc.perform(post("/api/v1/daily-operations/non-operational")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"business_unit_id":"%s","operation_date":"%s","note":"Suplai galon libur"}
                                """.formatted(GALON_ID, todayWib)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status").value("non_operational"));

        // Kasir boleh membaca status operasional, tetapi ditolak (403) pada aksi operasional Pemilik
        mockMvc.perform(get("/api/v1/daily-operations")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cashierToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(2));

        mockMvc.perform(get("/api/v1/daily-operations/1/closing-summary")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cashierToken))
                .andExpect(status().isForbidden());

        // 2. Aktivitas harian pada SEMBAKO: produk + kulakan (tidak dari kas) + penjualan tunai Rp40.000 + pengeluaran Rp15.000
        mockMvc.perform(post("/api/v1/products")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"business_unit_id":"%s","name":"Gula Pasir","base_unit":"kg","min_stock":5,"cost_price":14000,"selling_price":20000}
                                """.formatted(SEMBAKO_ID)))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/stock-purchases")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"business_unit_id":"%s","purchase_date":"%s","paid_from_cash":false,"items":[{"product_id":1,"quantity_purchased":6,"line_cost":84000,"selling_price":20000}]}
                                """.formatted(SEMBAKO_ID, todayWib)))
                .andExpect(status().isCreated());

        // Penjualan 2 kg = Rp40.000 tunai -> sisa stok 4 kg (<= min_stock 5 -> low_or_empty_stock_count = 1)
        mockMvc.perform(post("/api/v1/sales")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cashierToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"client_uuid":"11111111-1111-1111-1111-111111111111","business_unit_id":"%s","items":[{"product_id":1,"quantity":2}],"payment":{"cash_amount":40000,"cash_received":50000}}
                                """.formatted(SEMBAKO_ID)))
                .andExpect(status().isCreated());

        // Pengeluaran operasional Rp15.000
        mockMvc.perform(post("/api/v1/expenses")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cashierToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"client_uuid":"22222222-2222-2222-2222-222222222222","business_unit_id":"%s","amount":15000,"expense_date":"%s","description":"Plastik kresek"}
                                """.formatted(SEMBAKO_ID, todayWib)))
                .andExpect(status().isCreated());

        // 3. Ringkasan penutupan: expected_cash = 200.000 + 40.000 - 15.000 = 225.000 (tidak double-count saldo awal)
        mockMvc.perform(get("/api/v1/daily-operations/1/closing-summary")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.opening_balance").value(200000))
                .andExpect(jsonPath("$.data.transaction_count").value(1))
                .andExpect(jsonPath("$.data.total_sales").value(40000))
                .andExpect(jsonPath("$.data.cash_received").value(40000))
                .andExpect(jsonPath("$.data.expenses").value(15000))
                .andExpect(jsonPath("$.data.expected_cash").value(225000))
                .andExpect(jsonPath("$.data.low_or_empty_stock_count").value(1))
                .andExpect(jsonPath("$.data.pending_sync_count").value(0));

        // 4. Tutup hari dengan selisih -Rp5.000 tanpa alasan -> 422
        mockMvc.perform(post("/api/v1/daily-operations/1/close")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"physical_cash":220000}
                                """))
                .andExpect(status().isUnprocessableEntity());

        // Tutup hari dengan alasan -> 200 & catat cash_difference di ledger FIN (bukan expense)
        mockMvc.perform(post("/api/v1/daily-operations/1/close")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"physical_cash":220000,"difference_reason":"Salah kembalian Rp5.000"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("closed"))
                .andExpect(jsonPath("$.data.expected_cash").value(225000))
                .andExpect(jsonPath("$.data.physical_cash").value(220000))
                .andExpect(jsonPath("$.data.cash_difference").value(-5000));

        Integer diffRows = jdbc.queryForObject(
                "SELECT COUNT(*) FROM cash_transactions WHERE txn_type = 'cash_difference' AND amount = -5000",
                Integer.class);
        Integer expenseRows = jdbc.queryForObject(
                "SELECT COUNT(*) FROM cash_transactions WHERE txn_type = 'expense'",
                Integer.class);
        assertThat(diffRows).isEqualTo(1);
        assertThat(expenseRows).isEqualTo(1); // hanya plastik kresek, selisih tidak masuk expense

        // 5. Koreksi hari yang sudah ditutup oleh Pemilik -> status tetap closed, catat before/after + ledger delta
        mockMvc.perform(post("/api/v1/daily-operations/1/corrections")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"reason":"Uang Rp5.000 ditemukan di bawah laci","physical_cash":225000}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("closed"))
                .andExpect(jsonPath("$.data.physical_cash").value(225000))
                .andExpect(jsonPath("$.data.cash_difference").value(0))
                .andExpect(jsonPath("$.data.corrections.length()").value(1));

        Integer corrCount = jdbc.queryForObject(
                "SELECT COUNT(*) FROM daily_operation_corrections WHERE daily_operation_id = 1",
                Integer.class);
        Long netCashDiff = jdbc.queryForObject(
                "SELECT COALESCE(SUM(amount), 0) FROM cash_transactions WHERE txn_type = 'cash_difference'",
                Long.class);
        assertThat(corrCount).isEqualTo(1);
        assertThat(netCashDiff).isZero();
    }

    private String loginAndExtractToken(String username, String pin, String deviceId) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"%s","pin":"%s","device_id":"%s"}
                                """.formatted(username, pin, deviceId)))
                .andExpect(status().isOk())
                .andReturn();
        String body = result.getResponse().getContentAsString();
        int idx = body.indexOf("\"access_token\":\"");
        int start = idx + "\"access_token\":\"".length();
        int end = body.indexOf('"', start);
        return body.substring(start, end);
    }
}
