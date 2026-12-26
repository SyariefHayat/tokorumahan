package com.tokorumahan.api.credit;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.tokorumahan.api.auth.AuthenticatedSession;
import com.tokorumahan.api.auth.infrastructure.SecurityConfiguration;
import com.tokorumahan.api.credit.adapters.CreditController;
import com.tokorumahan.api.credit.adapters.CreditExceptionHandler;
import com.tokorumahan.api.credit.application.CreditService;
import com.tokorumahan.api.credit.domain.CreatePaymentResult;
import com.tokorumahan.api.credit.domain.ReceivablePayment;
import com.tokorumahan.api.products.infrastructure.JsonNullableJacksonConfig;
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

@WebMvcTest(controllers = CreditController.class)
@Import({SecurityConfiguration.class, CreditExceptionHandler.class, JsonNullableJacksonConfig.class})
class CreditControllerWebMvcTest {

    private static final UUID SEMBAKO_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final UUID CLIENT_UUID = UUID.fromString("11111111-1111-1111-1111-111111111111");

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    CreditService creditService;

    private static Authentication cashierAuth() {
        AuthenticatedSession session = new AuthenticatedSession(20L, 2L, "kasir", "Mbak Ani", "cashier", true, false);
        return new UsernamePasswordAuthenticationToken(
                session, null, List.of(new SimpleGrantedAuthority("ROLE_CASHIER")));
    }

    @Test
    @Tag("REQ-F-CRD-001")
    @Tag("REQ-F-CRD-006")
    @Tag("REQ-F-CRD-008")
    void enforcesOwnerOnlyCustomerPatchHandlesIdempotentPaymentAndMapsOverPayment409() throws Exception {
        // Kasir dilarang mengubah data pelanggan (PATCH /customers/{id} -> 403)
        mockMvc.perform(patch("/api/v1/customers/1")
                        .with(authentication(cashierAuth()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Diubah Kasir"}
                                """))
                .andExpect(status().isForbidden());

        ReceivablePayment payment = new ReceivablePayment(
                10L, CLIENT_UUID, "hash", SEMBAKO_ID, 1L, "Bu Rina", 15_000L,
                Instant.parse("2026-12-27T04:00:00Z"), 2L, "Cicil",
                List.of(new ReceivablePayment.AllocationDetail(1L, SEMBAKO_ID, 15_000L)),
                List.of(new ReceivablePayment.UnitBreakdown(SEMBAKO_ID, 15_000L)),
                5_000L);

        when(creditService.recordPayment(any(), eq(CLIENT_UUID), any(), eq(1L), eq(15_000L), any(), any(), any()))
                .thenReturn(new CreatePaymentResult(payment, false))
                .thenReturn(new CreatePaymentResult(payment, true));

        String body = """
                {
                  "client_uuid": "11111111-1111-1111-1111-111111111111",
                  "customer_id": 1,
                  "amount": 15000
                }
                """;

        mockMvc.perform(post("/api/v1/receivable-payments")
                        .with(authentication(cashierAuth()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.amount").value(15000))
                .andExpect(jsonPath("$.data.remaining_customer_total").value(5000));

        // Replay idempoten -> 200 OK
        mockMvc.perform(post("/api/v1/receivable-payments")
                        .with(authentication(cashierAuth()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(10));

        // Kelebihan bayar -> 409 OVER_PAYMENT
        when(creditService.recordPayment(any(), any(), any(), any(), any(), any(), any(), any()))
                .thenThrow(new CreditConflictException("OVER_PAYMENT", "Pembayaran melebihi sisa bon."));

        mockMvc.perform(post("/api/v1/receivable-payments")
                        .with(authentication(cashierAuth()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("OVER_PAYMENT"));
    }
}
