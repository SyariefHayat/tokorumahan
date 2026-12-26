package com.tokorumahan.api.finance;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.tokorumahan.api.TestDatabaseCleaner;
import com.tokorumahan.api.TestcontainersConfiguration;
import com.tokorumahan.api.users.domain.PinHasher;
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
class FinanceFlowIT {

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
        TestDatabaseCleaner.reset(jdbc);

        mockMvc.perform(post("/api/v1/users/bootstrap")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"pemilik.fin","full_name":"Ibu Sari","initial_pin":"123456"}
                                """))
                .andExpect(status().isCreated());

        jdbc.update(
                "INSERT INTO users (username, full_name, role, pin_hash, is_active) VALUES (?, ?, 'cashier', ?, TRUE)",
                "kasir.fin",
                "Mbak Ani",
                pinHasher.hash("654321"));

        ownerToken = loginAndExtractToken("pemilik.fin", "123456", "owner-fin");
        cashierToken = loginAndExtractToken("kasir.fin", "654321", "cashier-fin");
    }

    @Test
    @Tag("REQ-F-FIN-001")
    @Tag("REQ-F-FIN-004")
    @Tag("REQ-F-FIN-005")
    @Tag("REQ-F-FIN-006")
    @Tag("REQ-F-FIN-007")
    @Tag("REQ-F-FIN-008")
    @Tag("REQ-F-FIN-009")
    @Tag("REQ-F-FIN-010")
    @Tag("REQ-F-FIN-012")
    @Tag("REQ-F-FIN-013")
    @Tag("REQ-F-FIN-015")
    void reconcilesCashLedgerAcrossSalesReceivablesPurchasesExpensesWithdrawalsAndTransfers() throws Exception {
        // 1. Setup pelanggan + produk SEMBAKO + kulakan dibayar tunai dari kas Rp120.000
        mockMvc.perform(post("/api/v1/customers")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Bu Rina"}
                                """))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/products")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"business_unit_id":"00000000-0000-0000-0000-000000000001","name":"Beras","base_unit":"kg","min_stock":1,"cost_price":12000,"selling_price":20000}
                                """))
                .andExpect(status().isCreated());

        // Kulakan dibayar dari kas (paid_from_cash=true) -> kas SEMBAKO -120.000 (stock_purchase)
        mockMvc.perform(post("/api/v1/stock-purchases")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"business_unit_id":"00000000-0000-0000-0000-000000000001","purchase_date":"2026-12-27","paid_from_cash":true,"items":[{"product_id":1,"quantity_purchased":10,"line_cost":120000,"selling_price":20000}]}
                                """))
                .andExpect(status().isCreated());

        // 2. Penjualan campuran oleh Kasir: 5 kg = Rp100.000 -> tunai Rp60.000 + bon Rp40.000
        // Hanya Rp60.000 masuk kas (sale_cash); Rp40.000 bon BELUM masuk kas (AC-FIN-015)
        mockMvc.perform(post("/api/v1/sales")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cashierToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"client_uuid":"11111111-1111-1111-1111-111111111111","business_unit_id":"00000000-0000-0000-0000-000000000001","items":[{"product_id":1,"quantity":5}],"payment":{"cash_amount":60000,"cash_received":60000,"customer_id":1,"customer_name":"Bu Rina"}}
                                """))
                .andExpect(status().isCreated());

        // 3. Pembayaran bon Rp25.000 oleh Bu Rina -> kas SEMBAKO +25.000 (receivable_payment)
        mockMvc.perform(post("/api/v1/receivable-payments")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cashierToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"client_uuid":"22222222-2222-2222-2222-222222222222","customer_id":1,"amount":25000}
                                """))
                .andExpect(status().isCreated());

        // 4. Pengeluaran operasional Rp10.000 oleh Kasir -> kas SEMBAKO -10.000 (expense)
        mockMvc.perform(post("/api/v1/expenses")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cashierToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"client_uuid":"33333333-3333-3333-3333-333333333333","business_unit_id":"00000000-0000-0000-0000-000000000001","amount":10000,"expense_date":"2026-12-27","description":"Beli kantong plastik"}
                                """))
                .andExpect(status().isCreated());

        // 5. Penarikan rumah tangga Rp15.000 oleh Pemilik -> kas SEMBAKO -15.000 (owner_withdrawal)
        mockMvc.perform(post("/api/v1/owner-withdrawals")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"client_uuid":"44444444-4444-4444-4444-444444444444","business_unit_id":"00000000-0000-0000-0000-000000000001","amount":15000,"withdrawal_date":"2026-12-27","note":"Belanja dapur"}
                                """))
                .andExpect(status().isCreated());

        // 6. Transfer kas Rp20.000 dari SEMBAKO ke GALON -> SEMBAKO -20.000 (transfer_out), GALON +20.000 (transfer_in)
        mockMvc.perform(post("/api/v1/cash-transfers")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"client_uuid":"55555555-5555-5555-5555-555555555555","from_business_unit_id":"00000000-0000-0000-0000-000000000001","to_business_unit_id":"00000000-0000-0000-0000-000000000002","amount":20000,"transfer_date":"2026-12-27","note":"Modal kembalian galon"}
                                """))
                .andExpect(status().isCreated());

        // 7. Rekonsiliasi saldo kas per unit via GET /api/v1/cash/balances (khusus Pemilik)
        // SEMBAKO: +60.000 (sale) +25.000 (bon) -120.000 (kulakan) -10.000 (expense) -15.000 (withdrawal) -20.000 (transfer_out) = -80.000
        // GALON: +20.000 (transfer_in) = +20.000
        mockMvc.perform(get("/api/v1/cash/balances").header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(3))
                .andExpect(jsonPath("$.data[0].business_unit_code").value("SEMBAKO"))
                .andExpect(jsonPath("$.data[0].cash_sales").value(60000))
                .andExpect(jsonPath("$.data[0].receivable_payments").value(25000))
                .andExpect(jsonPath("$.data[0].stock_purchases").value(120000))
                .andExpect(jsonPath("$.data[0].expenses").value(10000))
                .andExpect(jsonPath("$.data[0].owner_withdrawals").value(15000))
                .andExpect(jsonPath("$.data[0].transfers_out").value(20000))
                .andExpect(jsonPath("$.data[0].balance").value(-80000))
                .andExpect(jsonPath("$.data[1].business_unit_code").value("GALON"))
                .andExpect(jsonPath("$.data[1].transfers_in").value(20000))
                .andExpect(jsonPath("$.data[1].balance").value(20000));

        // 8. Total baris ledger append-only = 7 (1 kulakan + 1 sale_cash + 1 receivable_payment + 1 expense + 1 withdrawal + 2 transfer)
        assertThat(jdbc.queryForObject("SELECT count(*) FROM cash_transactions", Integer.class)).isEqualTo(7);

        // 9. Kasir ditolak baca saldo kas & buku kas (403), tetapi boleh baca pengeluarannya sendiri (1 baris)
        mockMvc.perform(get("/api/v1/cash/balances").header(HttpHeaders.AUTHORIZATION, "Bearer " + cashierToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/expenses").header(HttpHeaders.AUTHORIZATION, "Bearer " + cashierToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1));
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
