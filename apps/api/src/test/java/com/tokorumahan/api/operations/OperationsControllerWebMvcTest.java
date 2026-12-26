package com.tokorumahan.api.operations;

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
import com.tokorumahan.api.operations.adapters.OperationsController;
import com.tokorumahan.api.operations.adapters.OperationsExceptionHandler;
import com.tokorumahan.api.operations.application.OperationsService;
import com.tokorumahan.api.operations.domain.DailyOperation;
import com.tokorumahan.api.operations.domain.OperationsPage;
import com.tokorumahan.api.products.infrastructure.JsonNullableJacksonConfig;
import java.time.Instant;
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

@WebMvcTest(controllers = OperationsController.class)
@Import({SecurityConfiguration.class, OperationsExceptionHandler.class, JsonNullableJacksonConfig.class})
class OperationsControllerWebMvcTest {

    private static final UUID SEMBAKO_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final LocalDate OP_DATE = LocalDate.of(2026, 12, 27);
    private static final Instant NOW = Instant.parse("2026-12-27T01:00:00Z");

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    OperationsService operationsService;

    private static Authentication ownerAuth() {
        AuthenticatedSession session = new AuthenticatedSession(10L, 1L, "pemilik", "Ibu Sari", "owner", true, false);
        return new UsernamePasswordAuthenticationToken(
                session, null, List.of(new SimpleGrantedAuthority("ROLE_OWNER")));
    }

    private static Authentication cashierAuth() {
        AuthenticatedSession session = new AuthenticatedSession(20L, 2L, "kasir", "Mbak Ani", "cashier", true, false);
        return new UsernamePasswordAuthenticationToken(
                session, null, List.of(new SimpleGrantedAuthority("ROLE_CASHIER")));
    }

    @Test
    @Tag("REQ-F-OPS-001")
    @Tag("REQ-F-OPS-010")
    @Tag("REQ-F-OPS-011")
    void enforcesOwnerOnlyOperationsMutationsWhileAllowingCashierStatusRead() throws Exception {
        DailyOperation op = new DailyOperation(
                1L, SEMBAKO_ID, OP_DATE, "open", 200_000L, null, null, null, null, "Laci pagi",
                1L, NOW, null, null, List.of());
        when(operationsService.listDailyOperations(any(), any(), any(), any(), eq(1), eq(25)))
                .thenReturn(new OperationsPage<>(List.of(op), 1, 25, 1));

        // Kasir boleh melihat daftar status operasional
        mockMvc.perform(get("/api/v1/daily-operations").with(authentication(cashierAuth())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].status").value("open"))
                .andExpect(jsonPath("$.data[0].opening_balance").value(200000));

        // Kasir dilarang membuka, menandai tidak beroperasi, melihat ringkasan penutupan, menutup, atau mengoreksi hari
        mockMvc.perform(post("/api/v1/daily-operations/open")
                        .with(authentication(cashierAuth()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"business_unit_id":"00000000-0000-0000-0000-000000000001","operation_date":"2026-12-27","opening_balance":200000}
                                """))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/v1/daily-operations/non-operational")
                        .with(authentication(cashierAuth()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"business_unit_id":"00000000-0000-0000-0000-000000000001","operation_date":"2026-12-27"}
                                """))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/daily-operations/1/closing-summary").with(authentication(cashierAuth())))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/v1/daily-operations/1/close")
                        .with(authentication(cashierAuth()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"physical_cash":200000}
                                """))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/v1/daily-operations/1/corrections")
                        .with(authentication(cashierAuth()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"reason":"Koreksi kasir","physical_cash":200000}
                                """))
                .andExpect(status().isForbidden());

        // Pemilik berhasil membuka hari -> 201
        when(operationsService.openDailyOperation(any(), eq(SEMBAKO_ID), eq(OP_DATE), eq(200_000L), eq("Laci pagi")))
                .thenReturn(op);
        mockMvc.perform(post("/api/v1/daily-operations/open")
                        .with(authentication(ownerAuth()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"business_unit_id":"00000000-0000-0000-0000-000000000001","operation_date":"2026-12-27","opening_balance":200000,"note":"Laci pagi"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.id").value(1))
                .andExpect(jsonPath("$.data.status").value("open"));
    }
}
