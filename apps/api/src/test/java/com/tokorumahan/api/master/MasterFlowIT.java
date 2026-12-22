package com.tokorumahan.api.master;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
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
class MasterFlowIT {

    private static final UUID SEMBAKO_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final UUID GALON_ID = UUID.fromString("00000000-0000-0000-0000-000000000002");

    @Autowired
    MockMvc mockMvc;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    PinHasher pinHasher;

    @Autowired
    MasterApi masterApi;

    private String ownerToken;
    private String cashierToken;

    @BeforeEach
    void setUpUsersAndSessions() throws Exception {
        jdbc.execute("TRUNCATE TABLE audit_logs, categories, user_sessions, owner_bootstrap_state, users RESTART IDENTITY CASCADE");
        jdbc.update("UPDATE business_units SET name = 'Toko Sembako', is_active = TRUE, updated_by = NULL WHERE code = 'SEMBAKO'");

        // Bootstrap Pemilik pertama via USR (#2)
        mockMvc.perform(post("/api/v1/users/bootstrap")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"pemilik.mst","full_name":"Ibu Sari","initial_pin":"123456"}
                                """))
                .andExpect(status().isCreated());

        // Tambah akun Kasir untuk uji otorisasi RBAC (CON-10)
        jdbc.update(
                "INSERT INTO users (username, full_name, role, pin_hash, is_active) VALUES (?, ?, 'cashier', ?, TRUE)",
                "kasir.mst",
                "Mbak Ani",
                pinHasher.hash("654321"));

        ownerToken = loginAndExtractToken("pemilik.mst", "123456", "owner-dev");
        cashierToken = loginAndExtractToken("kasir.mst", "654321", "cashier-dev");
    }

    @Test
    @Tag("REQ-F-PRD-001")
    @Tag("REQ-F-PRD-007")
    @Tag("REQ-F-SAL-001")
    @Tag("REQ-NFR-CON-01")
    void enforcesBusinessUnitsCategoryRbacAuditAndUnitBinding() throws Exception {
        // 1. Unauthenticated ditolak 401
        mockMvc.perform(get("/api/v1/business-units"))
                .andExpect(status().isUnauthorized());

        // 2. Pemilik dan Kasir dapat membaca tiga unit usaha tetap (AC-MST-001, AC-MST-002)
        mockMvc.perform(get("/api/v1/business-units")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cashierToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(3))
                .andExpect(jsonPath("$.data[0].id").value(SEMBAKO_ID.toString()))
                .andExpect(jsonPath("$.data[0].code").value("SEMBAKO"))
                .andExpect(jsonPath("$.data[1].code").value("GALON"))
                .andExpect(jsonPath("$.data[2].code").value("LPG"));

        // 3. Kasir dilarang menambah kategori -> 403 FORBIDDEN (CON-10)
        mockMvc.perform(post("/api/v1/categories")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cashierToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"business_unit_id":"00000000-0000-0000-0000-000000000001","name":"Beras"}
                                """))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error.code").value("FORBIDDEN"));

        assertThat(jdbc.queryForObject("SELECT count(*) FROM categories", Integer.class)).isZero();

        // 4. Pemilik menambah kategori di SEMBAKO -> 201 + audit log (AC-MST-003, CON-12)
        MvcResult createdResult = mockMvc.perform(post("/api/v1/categories")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"business_unit_id":"00000000-0000-0000-0000-000000000001","name":"Beras"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.id").value(1))
                .andExpect(jsonPath("$.data.business_unit_id").value(SEMBAKO_ID.toString()))
                .andExpect(jsonPath("$.data.name").value("Beras"))
                .andExpect(jsonPath("$.data.is_active").value(true))
                .andReturn();

        assertThat(createdResult.getResponse().getStatus()).isEqualTo(201);
        Integer auditCountAfterCreate = jdbc.queryForObject(
                "SELECT count(*) FROM audit_logs WHERE action = 'CATEGORY_CREATED' AND entity_type = 'category' AND entity_id = '1'",
                Integer.class);
        assertThat(auditCountAfterCreate).isEqualTo(1);

        // Duplikat nama pada unit yang sama -> 409 DUPLICATE_CATEGORY
        mockMvc.perform(post("/api/v1/categories")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"business_unit_id":"00000000-0000-0000-0000-000000000001","name":"beras"}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("DUPLICATE_CATEGORY"));

        // Unit usaha tidak dikenal -> 404 (AC-MST-005)
        mockMvc.perform(post("/api/v1/categories")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"business_unit_id":"00000000-0000-0000-0000-999999999999","name":"Lainnya"}
                                """))
                .andExpect(status().isNotFound());

        // 5. Validasi keterikatan kategori-unit melalui MasterApi (AC-MST-004)
        CategorySummary validRef = masterApi.requireActiveCategoryInBusinessUnit(SEMBAKO_ID, 1L);
        assertThat(validRef.name()).isEqualTo("Beras");

        assertThatThrownBy(() -> masterApi.requireActiveCategoryInBusinessUnit(GALON_ID, 1L))
                .isInstanceOf(InvalidCategoryReferenceException.class);

        // 6. Pemilik menonaktifkan kategori -> unit asal tetap SEMBAKO + audit tercatat
        mockMvc.perform(patch("/api/v1/categories/1")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Beras Kemasan","is_active":false}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.business_unit_id").value(SEMBAKO_ID.toString()))
                .andExpect(jsonPath("$.data.name").value("Beras Kemasan"))
                .andExpect(jsonPath("$.data.is_active").value(false));

        // Kategori nonaktif tidak muncul saat active_only=true dan ditolak MasterApi
        mockMvc.perform(get("/api/v1/categories")
                        .param("business_unit_id", SEMBAKO_ID.toString())
                        .param("active_only", "true")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cashierToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(0));

        assertThatThrownBy(() -> masterApi.requireActiveCategoryInBusinessUnit(SEMBAKO_ID, 1L))
                .isInstanceOf(InvalidCategoryReferenceException.class);

        // Kasir dilarang mengubah kategori -> 403
        mockMvc.perform(patch("/api/v1/categories/1")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + cashierToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"is_active\":true}"))
                .andExpect(status().isForbidden());

        // 7. Pemilik ubah nama tampilan unit usaha tanpa mengganti UUID/code + audit tercatat
        mockMvc.perform(patch("/api/v1/business-units/" + SEMBAKO_ID)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Toko Sembako Keluarga\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(SEMBAKO_ID.toString()))
                .andExpect(jsonPath("$.data.code").value("SEMBAKO"))
                .andExpect(jsonPath("$.data.name").value("Toko Sembako Keluarga"));

        Integer unitAuditCount = jdbc.queryForObject(
                "SELECT count(*) FROM audit_logs WHERE action = 'BUSINESS_UNIT_UPDATED'",
                Integer.class);
        assertThat(unitAuditCount).isEqualTo(1);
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
