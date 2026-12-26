package com.tokorumahan.api.finance;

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
import com.tokorumahan.api.finance.adapters.FinanceController;
import com.tokorumahan.api.finance.adapters.FinanceExceptionHandler;
import com.tokorumahan.api.finance.application.FinanceService;
import com.tokorumahan.api.finance.domain.Expense;
import com.tokorumahan.api.finance.domain.IdempotentResult;
import com.tokorumahan.api.products.infrastructure.JsonNullableJacksonConfig;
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

@WebMvcTest(controllers = FinanceController.class)
@Import({SecurityConfiguration.class, FinanceExceptionHandler.class, JsonNullableJacksonConfig.class})
class FinanceControllerWebMvcTest {

    private static final UUID SEMBAKO_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final UUID CLIENT_UUID = UUID.fromString("11111111-1111-1111-1111-111111111111");

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    FinanceService financeService;

    private static Authentication cashierAuth() {
        AuthenticatedSession session = new AuthenticatedSession(20L, 2L, "kasir", "Mbak Ani", "cashier", true, false);
        return new UsernamePasswordAuthenticationToken(
                session, null, List.of(new SimpleGrantedAuthority("ROLE_CASHIER")));
    }

    @Test
    @Tag("REQ-F-FIN-006")
    @Tag("REQ-F-FIN-007")
    @Tag("REQ-F-FIN-009")
    @Tag("REQ-F-FIN-012")
    void enforcesOwnerOnlyFinancialEndpointsWhileAllowingCashierExpenses() throws Exception {
        // Kasir dilarang mengakses saldo kas, buku kas, penarikan rumah tangga, dan transfer kas (CON-10)
        mockMvc.perform(get("/api/v1/cash/balances").with(authentication(cashierAuth())))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/cash/transactions").with(authentication(cashierAuth())))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/v1/owner-withdrawals")
                        .with(authentication(cashierAuth()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"client_uuid":"11111111-1111-1111-1111-111111111111","business_unit_id":"00000000-0000-0000-0000-000000000001","amount":50000,"withdrawal_date":"2026-12-27"}
                                """))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/v1/cash-transfers")
                        .with(authentication(cashierAuth()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"from_business_unit_id":"00000000-0000-0000-0000-000000000001","to_business_unit_id":"00000000-0000-0000-0000-000000000002","amount":50000,"transfer_date":"2026-12-27"}
                                """))
                .andExpect(status().isForbidden());

        // Kasir BOLEH mencatat pengeluaran operasional (201 lalu 200 idempoten)
        Expense exp = new Expense(
                1L, CLIENT_UUID, "hash", SEMBAKO_ID, 15_000L, LocalDate.of(2026, 12, 27), "Beli plastik", 2L);
        when(financeService.recordExpense(any(), eq(CLIENT_UUID), eq(SEMBAKO_ID), eq(15_000L), any(), eq("Beli plastik")))
                .thenReturn(new IdempotentResult<>(exp, false))
                .thenReturn(new IdempotentResult<>(exp, true));

        String expenseBody = """
                {
                  "client_uuid": "11111111-1111-1111-1111-111111111111",
                  "business_unit_id": "00000000-0000-0000-0000-000000000001",
                  "amount": 15000,
                  "expense_date": "2026-12-27",
                  "description": "Beli plastik"
                }
                """;

        mockMvc.perform(post("/api/v1/expenses")
                        .with(authentication(cashierAuth()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(expenseBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.amount").value(15000));

        mockMvc.perform(post("/api/v1/expenses")
                        .with(authentication(cashierAuth()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(expenseBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(1));
    }
}
