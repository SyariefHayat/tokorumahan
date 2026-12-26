package com.tokorumahan.api.credit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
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
class CreditFlowIT {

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
                                {"username":"pemilik.crd","full_name":"Ibu Sari","initial_pin":"123456"}
                                """))
                .andExpect(status().isCreated());

        jdbc.update(
                "INSERT INTO users (username, full_name, role, pin_hash, is_active) VALUES (?, ?, 'cashier', ?, TRUE)",
                "kasir.crd",
                "Mbak Ani",
                pinHasher.hash("654321"));

        ownerToken = loginAndExtractToken("pemilik.crd", "123456", "owner-crd");
        cashierToken = loginAndExtractToken("kasir.crd", "654321", "cashier-crd");
    }

    @Test
    @Tag("REQ-F-CRD-001")
    @Tag("REQ-F-CRD-002")
    @Tag("REQ-F-CRD-003")
    @Tag("REQ-F-CRD-004")
    @Tag("REQ-F-CRD-005")
    @Tag("REQ-F-CRD-006")
    @Tag("REQ-F-CRD-007")
    @Tag("REQ-F-CRD-008")
    @Tag("REQ-F-CRD-009")
    @Tag("REQ-F-CRD-010")
    @Tag("REQ-F-CRD-011")
    @Tag("REQ-F-CRD-012")
    void enforcesGlobalCustomerMultiUnitReceivablesDecisionLog1AllocationIdempotencyAndNoFakeSale() throws Exception {
        // 1. Tambah pelanggan global Bu Rina (id=1) oleh Kasir
        mockMvc.perform(post("/api/v1/customers")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cashierToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Bu Rina","phone":"08123456789","address":"Gang Mawar"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.id").value(1));

        // Kasir dilarang ubah data pelanggan -> 403; Pemilik boleh -> 200
        mockMvc.perform(patch("/api/v1/customers/1")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cashierToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"note":"Langganan"}
                                """))
                .andExpect(status().isForbidden());
        mockMvc.perform(patch("/api/v1/customers/1")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"note":"Langganan tetap"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.note").value("Langganan tetap"));

        // 2. Buat 2 produk & stok pada 2 unit usaha berbeda: SEMBAKO (id=1) dan GALON (id=2)
        mockMvc.perform(post("/api/v1/products")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"business_unit_id":"00000000-0000-0000-0000-000000000001","name":"Beras","base_unit":"kg","min_stock":1,"cost_price":12000,"selling_price":20000}
                                """))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/api/v1/products")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"business_unit_id":"00000000-0000-0000-0000-000000000002","name":"Galon Isi Ulang","base_unit":"galon","min_stock":1,"cost_price":5000,"selling_price":15000}
                                """))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/stock-purchases")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"business_unit_id":"00000000-0000-0000-0000-000000000001","purchase_date":"2026-12-27","paid_from_cash":false,"items":[{"product_id":1,"quantity_purchased":10,"line_cost":120000,"selling_price":20000}]}
                                """))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/api/v1/stock-purchases")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"business_unit_id":"00000000-0000-0000-0000-000000000002","purchase_date":"2026-12-27","paid_from_cash":false,"items":[{"product_id":2,"quantity_purchased":10,"line_cost":50000,"selling_price":15000}]}
                                """))
                .andExpect(status().isCreated());

        // 3. Dua penjualan bon terpisah untuk Bu Rina:
        // Bon #1 (lebih lama, SEMBAKO): Rp20.000
        mockMvc.perform(post("/api/v1/sales")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cashierToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"client_uuid":"11111111-1111-1111-1111-111111111111","business_unit_id":"00000000-0000-0000-0000-000000000001","items":[{"product_id":1,"quantity":1}],"payment":{"cash_amount":0,"cash_received":0,"customer_id":1,"customer_name":"Bu Rina"}}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.receivable_id").value(1));

        // Bon #2 (lebih baru, GALON): Rp15.000
        mockMvc.perform(post("/api/v1/sales")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cashierToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"client_uuid":"22222222-2222-2222-2222-222222222222","business_unit_id":"00000000-0000-0000-0000-000000000002","items":[{"product_id":2,"quantity":1}],"payment":{"cash_amount":0,"cash_received":0,"customer_id":1,"customer_name":"Bu Rina"}}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.receivable_id").value(2));

        // Verifikasi profil pelanggan menampilkan saldo terpisah untuk 2 unit
        mockMvc.perform(get("/api/v1/customers/1").header(HttpHeaders.AUTHORIZATION, "Bearer " + cashierToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total_receivable_by_unit.length()").value(2));

        // 4. Pembayaran bon Rp25.000 dengan memilih Bon #2 (GALON) terlebih dahulu (Decision Log #1):
        // -> Rp15.000 melunasi Bon #2 (GALON), sisa Rp10.000 otomatis mengurangi Bon #1 (SEMBAKO) menjadi partial sisa Rp10.000!
        String payBody = """
                {
                  "client_uuid": "33333333-3333-3333-3333-333333333333",
                  "customer_id": 1,
                  "amount": 25000,
                  "preferred_receivable_id": 2,
                  "note": "Bayar galon + cicil beras"
                }
                """;
        mockMvc.perform(post("/api/v1/receivable-payments")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cashierToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.amount").value(25000))
                .andExpect(jsonPath("$.data.remaining_customer_total").value(10000))
                .andExpect(jsonPath("$.data.allocations.length()").value(2))
                .andExpect(jsonPath("$.data.allocations[0].receivable_id").value(2))
                .andExpect(jsonPath("$.data.allocations[0].amount").value(15000))
                .andExpect(jsonPath("$.data.allocations[1].receivable_id").value(1))
                .andExpect(jsonPath("$.data.allocations[1].amount").value(10000))
                .andExpect(jsonPath("$.data.unit_breakdown.length()").value(2));

        // Replay idempoten -> 200 OK tanpa membuat baris pembayaran ganda
        mockMvc.perform(post("/api/v1/receivable-payments")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cashierToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payBody))
                .andExpect(status().isOk());

        // AC-CRD-011: 2 baris receivable_payments tercatat terpisah per unit (GALON & SEMBAKO)
        assertThat(jdbc.queryForObject("SELECT count(*) FROM receivable_payments", Integer.class)).isEqualTo(2);
        // AC-CRD-008: pembayaran bon TIDAK membuat transaksi penjualan baru (tetap 2 penjualan)
        assertThat(jdbc.queryForObject("SELECT count(*) FROM sales", Integer.class)).isEqualTo(2);

        // Bon #2 berstatus paid (sisa 0), Bon #1 berstatus partial (sisa 10.000)
        mockMvc.perform(get("/api/v1/receivables/2").header(HttpHeaders.AUTHORIZATION, "Bearer " + cashierToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("paid"))
                .andExpect(jsonPath("$.data.remaining_amount").value(0));
        mockMvc.perform(get("/api/v1/receivables/1").header(HttpHeaders.AUTHORIZATION, "Bearer " + cashierToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("partial"))
                .andExpect(jsonPath("$.data.remaining_amount").value(10000))
                .andExpect(jsonPath("$.data.payments.length()").value(1));

        // 5. Overpayment ditolak 409 OVER_PAYMENT (sisa hanya Rp10.000, bayar Rp50.000)
        mockMvc.perform(post("/api/v1/receivable-payments")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cashierToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"client_uuid":"44444444-4444-4444-4444-444444444444","customer_id":1,"amount":50000}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("OVER_PAYMENT"));

        // 6. Ringkasan piutang per unit hanya menampilkan unit dengan sisa terbuka (SEMBAKO Rp10.000)
        mockMvc.perform(get("/api/v1/receivables/summary")
                        .param("business_unit_id", "00000000-0000-0000-0000-000000000001")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].total_remaining").value(10000));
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
