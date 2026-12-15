package com.tokorumahan.api.users;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.tokorumahan.api.TestcontainersConfiguration;
import com.tokorumahan.api.users.domain.PinHasher;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class OwnerBootstrapIT {

    @Autowired
    MockMvc mockMvc;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    PinHasher pinHasher;

    @BeforeEach
    void cleanUsersTables() {
        jdbc.execute("TRUNCATE TABLE owner_bootstrap_state, users RESTART IDENTITY CASCADE");
    }

    @Test
    @Tag("REQ-F-USR-001")
    @Tag("REQ-F-USR-003")
    @Tag("REQ-NFR-SEC-01")
    @Tag("REQ-NFR-SEC-04")
    void bootstrapsFirstOwnerOnceWithArgon2idAndLocksOutSubsequentAttempts() throws Exception {
        // Status awal sebelum akun ada: hanya menampilkan bootstrap_required tanpa data sensitif
        mockMvc.perform(get("/api/v1/users/bootstrap/status"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.bootstrap_required").value(true))
                .andExpect(jsonPath("$.data.username").doesNotExist())
                .andExpect(jsonPath("$.data.pin_hash").doesNotExist());

        // Endpoint manajemen user lainnya tetap terlindungi autentikasi di server (CON-10)
        mockMvc.perform(get("/api/v1/users"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("UNAUTHENTICATED"));

        // Payload mencoba mengirim role cashier tetap menghasilkan role owner (tidak dapat memilih cashier)
        MvcResult createResult = mockMvc.perform(post("/api/v1/users/bootstrap")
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

        assertThat(createResult.getResponse().getContentAsString()).doesNotContain("123456");

        // Verifikasi hash Argon2id tersimpan di PostgreSQL (Decision Log #13, CON-11)
        String storedPinHash = jdbc.queryForObject(
                "SELECT pin_hash FROM users WHERE username = 'pemilik.utama'",
                String.class);
        assertThat(storedPinHash).startsWith("$argon2id$v=19$m=19456,t=2,p=1$");
        assertThat(pinHasher.matches("123456", storedPinHash)).isTrue();

        // Status berubah menjadi tidak diperlukan lagi
        mockMvc.perform(get("/api/v1/users/bootstrap/status"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.bootstrap_required").value(false));

        // Pemanggilan ulang ditolak permanen tanpa mengubah data
        mockMvc.perform(post("/api/v1/users/bootstrap")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "username": "pemilik.kedua",
                                  "full_name": "Pak Budi",
                                  "initial_pin": "654321"
                                }
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("BOOTSTRAP_ALREADY_COMPLETED"));

        Integer userCount = jdbc.queryForObject("SELECT count(*) FROM users", Integer.class);
        assertThat(userCount).isEqualTo(1);
    }

    @Test
    @Tag("REQ-F-USR-003")
    void rejectsInvalidBootstrapInputWithoutPartialDataAndAllowsRetry() throws Exception {
        MvcResult invalidResult = mockMvc.perform(post("/api/v1/users/bootstrap")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "username": "a",
                                  "full_name": "   ",
                                  "initial_pin": "abcd"
                                }
                                """))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"))
                .andReturn();

        assertThat(invalidResult.getResponse().getContentAsString()).doesNotContain("abcd");

        assertThat(jdbc.queryForObject("SELECT count(*) FROM users", Integer.class)).isZero();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM owner_bootstrap_state", Integer.class)).isZero();

        mockMvc.perform(get("/api/v1/users/bootstrap/status"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.bootstrap_required").value(true));

        // Retry dengan data valid berhasil
        mockMvc.perform(post("/api/v1/users/bootstrap")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "username": "pemilik.retry",
                                  "full_name": "Ibu Sari",
                                  "initial_pin": "2468"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.role").value("owner"));
    }

    @Test
    @Tag("REQ-F-USR-001")
    @Tag("REQ-F-USR-003")
    void allowsOnlyOneInitialOwnerUnderConcurrentRequestsWithoutPartialRows() throws Exception {
        int concurrentRequests = 5;
        ExecutorService pool = Executors.newFixedThreadPool(concurrentRequests);
        CountDownLatch ready = new CountDownLatch(concurrentRequests);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<Integer>> futures = new ArrayList<>();

        try {
            for (int i = 0; i < concurrentRequests; i++) {
                final int index = i;
                Callable<Integer> task = () -> {
                    ready.countDown();
                    start.await();
                    MvcResult result = mockMvc.perform(post("/api/v1/users/bootstrap")
                                    .contentType(MediaType.APPLICATION_JSON)
                                    .content("""
                                            {
                                              "username": "pemilik_%d",
                                              "full_name": "Pemilik %d",
                                              "initial_pin": "123456"
                                            }
                                            """.formatted(index, index)))
                            .andReturn();
                    return result.getResponse().getStatus();
                };
                futures.add(pool.submit(task));
            }

            ready.await();
            start.countDown();

            List<Integer> statuses = new ArrayList<>();
            for (Future<Integer> future : futures) {
                statuses.add(future.get());
            }

            long createdCount = statuses.stream().filter(s -> s == 201).count();
            long conflictCount = statuses.stream().filter(s -> s == 409).count();

            assertThat(createdCount).isEqualTo(1);
            assertThat(conflictCount).isEqualTo(concurrentRequests - 1);
            assertThat(jdbc.queryForObject("SELECT count(*) FROM users", Integer.class)).isEqualTo(1);
            assertThat(jdbc.queryForObject("SELECT count(*) FROM owner_bootstrap_state", Integer.class))
                    .isEqualTo(1);
        } finally {
            pool.shutdownNow();
        }
    }
}
