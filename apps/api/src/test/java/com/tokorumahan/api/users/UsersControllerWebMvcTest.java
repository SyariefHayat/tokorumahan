package com.tokorumahan.api.users;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.tokorumahan.api.users.adapters.UsersController;
import com.tokorumahan.api.users.adapters.UsersExceptionHandler;
import com.tokorumahan.api.users.application.OwnerBootstrapService;
import com.tokorumahan.api.users.domain.BootstrapAlreadyCompletedException;
import com.tokorumahan.api.users.domain.UserAccount;
import com.tokorumahan.api.users.domain.UserRole;
import com.tokorumahan.api.users.infrastructure.SecurityConfiguration;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@WebMvcTest(controllers = UsersController.class)
@Import({SecurityConfiguration.class, UsersExceptionHandler.class})
class UsersControllerWebMvcTest {

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    OwnerBootstrapService ownerBootstrapService;

    @Test
    @Tag("REQ-F-USR-001")
    void exposesPublicBootstrapStatusWithoutSensitiveDataAndProtectsOtherUserEndpoints() throws Exception {
        when(ownerBootstrapService.isOwnerBootstrapRequired()).thenReturn(true);

        mockMvc.perform(get("/api/v1/users/bootstrap/status"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.bootstrap_required").value(true))
                .andExpect(jsonPath("$.data.username").doesNotExist());

        // Endpoint USR selain bootstrap wajib terautentikasi (CON-10)
        mockMvc.perform(get("/api/v1/users"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("UNAUTHENTICATED"));
    }

    @Test
    @Tag("REQ-F-USR-001")
    @Tag("REQ-F-USR-003")
    @Tag("REQ-NFR-SEC-01")
    @Tag("REQ-NFR-SEC-04")
    void createsOwnerAccountAndNeverExposesPinOrAllowsCashierRole() throws Exception {
        UserAccount created = UserAccount.restore(
                1L,
                "pemilik.utama",
                "Ibu Sari",
                UserRole.OWNER,
                "$argon2id$v=19$m=19456,t=2,p=1$fakehash",
                true);
        when(ownerBootstrapService.bootstrapOwner("pemilik.utama", "Ibu Sari", "123456"))
                .thenReturn(created);

        MvcResult result = mockMvc.perform(post("/api/v1/users/bootstrap")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "username": "pemilik.utama",
                                  "full_name": "Ibu Sari",
                                  "initial_pin": "123456",
                                  "role": "cashier"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.id").value(1))
                .andExpect(jsonPath("$.data.username").value("pemilik.utama"))
                .andExpect(jsonPath("$.data.full_name").value("Ibu Sari"))
                .andExpect(jsonPath("$.data.role").value("owner"))
                .andExpect(jsonPath("$.data.is_active").value(true))
                .andExpect(jsonPath("$.data.pin_hash").doesNotExist())
                .andReturn();

        assertThat(result.getResponse().getContentAsString())
                .doesNotContain("123456")
                .doesNotContain("fakehash");
        verify(ownerBootstrapService).bootstrapOwner(eq("pemilik.utama"), eq("Ibu Sari"), eq("123456"));
    }

    @Test
    @Tag("REQ-F-USR-003")
    void returns422WithoutEchoingPinOnValidationFailure() throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/users/bootstrap")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "username": "x",
                                  "full_name": "",
                                  "initial_pin": "99ab"
                                }
                                """))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.error.details.fields.username").exists())
                .andExpect(jsonPath("$.error.details.fields.initial_pin").exists())
                .andReturn();

        assertThat(result.getResponse().getContentAsString()).doesNotContain("99ab");
    }

    @Test
    @Tag("REQ-F-USR-001")
    @Tag("REQ-F-USR-003")
    void returns409WhenBootstrapIsAlreadyCompleted() throws Exception {
        when(ownerBootstrapService.bootstrapOwner("pemilik2", "Pak Budi", "654321"))
                .thenThrow(new BootstrapAlreadyCompletedException());

        mockMvc.perform(post("/api/v1/users/bootstrap")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "username": "pemilik2",
                                  "full_name": "Pak Budi",
                                  "initial_pin": "654321"
                                }
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("BOOTSTRAP_ALREADY_COMPLETED"));
    }
}
