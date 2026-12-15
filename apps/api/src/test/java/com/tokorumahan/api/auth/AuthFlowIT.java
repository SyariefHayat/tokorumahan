package com.tokorumahan.api.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.tokorumahan.api.TestcontainersConfiguration;
import com.tokorumahan.api.auth.domain.SessionTokenGenerator;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, AuthFlowIT.TestClockConfig.class})
class AuthFlowIT {

    @TestConfiguration(proxyBeanMethods = false)
    static class TestClockConfig {
        @Bean
        @Primary
        AdjustableClock adjustableClock() {
            return new AdjustableClock(Instant.parse("2026-12-15T08:00:00Z"));
        }
    }

    static final class AdjustableClock extends Clock {
        private final AtomicReference<Instant> now;

        AdjustableClock(Instant initial) {
            this.now = new AtomicReference<>(initial);
        }

        void reset(Instant instant) {
            this.now.set(instant);
        }

        void advance(Duration duration) {
            this.now.updateAndGet(t -> t.plus(duration));
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return now.get();
        }
    }

    @Autowired
    MockMvc mockMvc;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    SessionTokenGenerator tokenGenerator;

    @Autowired
    AdjustableClock clock;

    @BeforeEach
    void setUpDatabaseWithBootstrappedOwner() throws Exception {
        clock.reset(Instant.parse("2026-12-15T08:00:00Z"));
        jdbc.execute("TRUNCATE TABLE user_sessions, owner_bootstrap_state, users RESTART IDENTITY CASCADE");

        // Alur end-to-end dengan USR bootstrap (#2)
        mockMvc.perform(post("/api/v1/users/bootstrap")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "username": "pemilik.utama",
                                  "full_name": "Ibu Sari",
                                  "initial_pin": "123456"
                                }
                                """))
                .andExpect(status().isCreated());
    }

    @Test
    @Tag("REQ-F-USR-002")
    @Tag("REQ-F-USR-006")
    @Tag("REQ-F-USR-007")
    @Tag("REQ-NFR-SEC-01")
    @Tag("REQ-NFR-SEC-03")
    void executesFullLoginIdleLockUnlockAndLogoutLifecycle() throws Exception {
        // 1. Login valid
        MvcResult loginResult = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "username": "pemilik.utama",
                                  "pin": "123456",
                                  "device_id": "android-pos-1",
                                  "device_label": "HP Kasir"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.idle_lock_seconds").value(300))
                .andExpect(jsonPath("$.user.username").value("pemilik.utama"))
                .andExpect(jsonPath("$.user.role").value("owner"))
                .andReturn();

        String rawToken = extractJsonString(loginResult.getResponse().getContentAsString(), "token");

        // Token di DB harus berupa hash SHA-256, bukan raw token (CON-11)
        String storedHash = jdbc.queryForObject("SELECT token_hash FROM user_sessions LIMIT 1", String.class);
        assertThat(storedHash).isEqualTo(tokenGenerator.hashToken(rawToken));
        assertThat(storedHash).isNotEqualTo(rawToken);

        // 2. GET /api/v1/auth/me berhasil saat sesi aktif
        mockMvc.perform(get("/api/v1/auth/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + rawToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.username").value("pemilik.utama"))
                .andExpect(jsonPath("$.data.role").value("owner"));

        // 3. Setelah 5 menit tanpa aktivitas, sesi terkunci (HTTP 423)
        clock.advance(Duration.ofMinutes(5));

        mockMvc.perform(get("/api/v1/auth/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + rawToken))
                .andExpect(status().isLocked())
                .andExpect(jsonPath("$.error.code").value("SESSION_LOCKED"));

        mockMvc.perform(get("/api/v1/users")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + rawToken))
                .andExpect(status().isLocked())
                .andExpect(jsonPath("$.error.code").value("SESSION_LOCKED"));

        // 4. Unlock dengan PIN salah ditolak 401 dan sesi tetap terkunci
        mockMvc.perform(post("/api/v1/auth/unlock")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + rawToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"pin\":\"999999\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("UNAUTHENTICATED"));

        mockMvc.perform(get("/api/v1/auth/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + rawToken))
                .andExpect(status().isLocked());

        // 5. Unlock dengan PIN benar membuka sesi dan merotasi token
        MvcResult unlockResult = mockMvc.perform(post("/api/v1/auth/unlock")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + rawToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"pin\":\"123456\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andReturn();

        String rotatedToken = extractJsonString(unlockResult.getResponse().getContentAsString(), "token");
        assertThat(rotatedToken).isNotEqualTo(rawToken);

        // Token lama tidak berlaku lagi; token baru aktif
        mockMvc.perform(get("/api/v1/auth/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + rawToken))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/v1/auth/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + rotatedToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.username").value("pemilik.utama"));

        // 6. Logout tetap diizinkan meskipun sesi dalam kondisi terkunci
        clock.advance(Duration.ofMinutes(5));
        mockMvc.perform(post("/api/v1/auth/logout")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + rotatedToken))
                .andExpect(status().isNoContent());

        // Setelah logout, token langsung ditolak 401
        mockMvc.perform(get("/api/v1/auth/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + rotatedToken))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @Tag("REQ-F-USR-002")
    @Tag("REQ-NFR-SEC-01")
    void enforces5FailedAttempts15MinuteLockoutAndHidesAccountExistence() throws Exception {
        // Username tidak terdaftar vs PIN salah mengembalikan respons 401 identik
        MvcResult unknownRes = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"bukan.siapa","pin":"123456","device_id":"dev-1"}
                                """))
                .andExpect(status().isUnauthorized())
                .andReturn();

        MvcResult wrongPinRes = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"pemilik.utama","pin":"000000","device_id":"dev-1"}
                                """))
                .andExpect(status().isUnauthorized())
                .andReturn();

        assertThat(unknownRes.getResponse().getContentAsString())
                .isEqualTo(wrongPinRes.getResponse().getContentAsString());

        // Kegagalan 2, 3, 4 tetap 401
        for (int i = 0; i < 3; i++) {
            mockMvc.perform(post("/api/v1/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"username":"pemilik.utama","pin":"000000","device_id":"dev-1"}
                                    """))
                    .andExpect(status().isUnauthorized());
        }

        // Kegagalan ke-5 memicu 429 dengan jeda 15 menit
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"pemilik.utama","pin":"000000","device_id":"dev-1"}
                                """))
                .andExpect(status().isTooManyRequests())
                .andExpect(header().exists(HttpHeaders.RETRY_AFTER))
                .andExpect(jsonPath("$.error.code").value("TOO_MANY_ATTEMPTS"));

        // Dalam 15 menit, PIN benar tetap ditolak 429
        clock.advance(Duration.ofMinutes(14));
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"pemilik.utama","pin":"123456","device_id":"dev-1"}
                                """))
                .andExpect(status().isTooManyRequests());

        // Setelah 15 menit berakhir, login valid berhasil dan mereset counter
        clock.advance(Duration.ofMinutes(1).plusSeconds(1));
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"pemilik.utama","pin":"123456","device_id":"dev-1"}
                                """))
                .andExpect(status().isOk());

        Integer failedCount = jdbc.queryForObject(
                "SELECT failed_login_count FROM users WHERE username = 'pemilik.utama'",
                Integer.class);
        assertThat(failedCount).isZero();

        // Akun nonaktif ditolak 401 dengan pesan identik
        jdbc.update("UPDATE users SET is_active = FALSE WHERE username = 'pemilik.utama'");
        MvcResult inactiveRes = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"pemilik.utama","pin":"123456","device_id":"dev-1"}
                                """))
                .andExpect(status().isUnauthorized())
                .andReturn();

        assertThat(inactiveRes.getResponse().getContentAsString())
                .isEqualTo(unknownRes.getResponse().getContentAsString());
    }

    private static String extractJsonString(String json, String key) {
        String marker = "\"" + key + "\":\"";
        int start = json.indexOf(marker);
        assertThat(start).isGreaterThanOrEqualTo(0);
        int valueStart = start + marker.length();
        int valueEnd = json.indexOf('"', valueStart);
        return json.substring(valueStart, valueEnd);
    }
}
