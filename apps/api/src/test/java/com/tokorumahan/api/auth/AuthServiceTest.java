package com.tokorumahan.api.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.tokorumahan.api.auth.application.AuthService;
import com.tokorumahan.api.auth.domain.InvalidCredentialsException;
import com.tokorumahan.api.auth.domain.LoginResult;
import com.tokorumahan.api.auth.domain.SessionLockedException;
import com.tokorumahan.api.auth.domain.SessionRepository;
import com.tokorumahan.api.auth.domain.TooManyLoginAttemptsException;
import com.tokorumahan.api.auth.domain.UserSession;
import com.tokorumahan.api.auth.infrastructure.SecureSessionTokenGenerator;
import com.tokorumahan.api.users.FailedLoginResult;
import com.tokorumahan.api.users.UserApi;
import com.tokorumahan.api.users.UserAuthRecord;
import com.tokorumahan.api.users.infrastructure.Argon2PinHasher;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

class AuthServiceTest {

    private MutableClock clock;
    private FakeUserApi userApi;
    private InMemorySessionRepository sessionRepository;
    private SecureSessionTokenGenerator tokenGenerator;
    private AuthService authService;

    @BeforeEach
    void setUp() {
        clock = new MutableClock(Instant.parse("2026-12-15T08:00:00Z"));
        Argon2PinHasher hasher = new Argon2PinHasher();
        userApi = new FakeUserApi(hasher);
        userApi.addUser(1L, "pemilik", "Ibu Sari", "owner", "123456", true);
        userApi.addUser(2L, "kasir.nonaktif", "Kasir Lama", "cashier", "654321", false);
        sessionRepository = new InMemorySessionRepository();
        tokenGenerator = new SecureSessionTokenGenerator();
        authService = new AuthService(userApi, sessionRepository, tokenGenerator, clock);
    }

    @Test
    @Tag("REQ-F-USR-002")
    @Tag("REQ-NFR-SEC-01")
    void loginCreatesHashedSessionAndDoesNotLeakTokenInToString() {
        LoginResult result = authService.login("PEMILIK", "123456", "device-1", "Android Kasir");

        assertThat(result.token()).isNotBlank();
        assertThat(result.idleLockSeconds()).isEqualTo(300);
        assertThat(result.username()).isEqualTo("pemilik");
        assertThat(result.role()).isEqualTo("owner");
        assertThat(result.toString()).doesNotContain(result.token());

        // Token disimpan sebagai hash SHA-256, bukan raw token
        UserSession stored = sessionRepository.sessionsById.values().iterator().next();
        assertThat(stored.tokenHash()).isEqualTo(tokenGenerator.hashToken(result.token()));
        assertThat(stored.tokenHash()).isNotEqualTo(result.token());
        assertThat(stored.toString()).doesNotContain(stored.tokenHash());
    }

    @Test
    @Tag("REQ-F-USR-002")
    void rejectsWrongPinUnknownUserAndInactiveUserWithIdenticalMessage() {
        Throwable wrongPin = org.assertj.core.api.Assertions.catchThrowable(
                () -> authService.login("pemilik", "999999", "dev-1", null));
        Throwable unknownUser = org.assertj.core.api.Assertions.catchThrowable(
                () -> authService.login("tidak.ada", "123456", "dev-1", null));
        Throwable inactiveUser = org.assertj.core.api.Assertions.catchThrowable(
                () -> authService.login("kasir.nonaktif", "654321", "dev-1", null));

        assertThat(wrongPin).isInstanceOf(InvalidCredentialsException.class);
        assertThat(unknownUser).isInstanceOf(InvalidCredentialsException.class);
        assertThat(inactiveUser).isInstanceOf(InvalidCredentialsException.class);
        assertThat(wrongPin.getMessage())
                .isEqualTo(unknownUser.getMessage())
                .isEqualTo(inactiveUser.getMessage());
    }

    @Test
    @Tag("REQ-F-USR-002")
    @Tag("REQ-NFR-SEC-01")
    void locksAccountFor15MinutesAfter5ConsecutiveFailuresAndResetsOnSuccess() {
        for (int i = 0; i < 4; i++) {
            assertThatThrownBy(() -> authService.login("pemilik", "000000", "dev-1", null))
                    .isInstanceOf(InvalidCredentialsException.class);
        }

        // Kegagalan ke-5 memicu jeda 15 menit
        assertThatThrownBy(() -> authService.login("pemilik", "000000", "dev-1", null))
                .isInstanceOf(TooManyLoginAttemptsException.class);

        // Selama 15 menit, PIN benar pun tetap ditolak 429
        clock.advance(Duration.ofMinutes(10));
        assertThatThrownBy(() -> authService.login("pemilik", "123456", "dev-1", null))
                .isInstanceOf(TooManyLoginAttemptsException.class);

        // Setelah jeda 15 menit berlalu, login valid berhasil dan mereset counter
        clock.advance(Duration.ofMinutes(5).plusSeconds(1));
        LoginResult success = authService.login("pemilik", "123456", "dev-1", null);
        assertThat(success.token()).isNotBlank();
        assertThat(userApi.findAuthRecordByUsername("pemilik").orElseThrow().failedLoginCount()).isZero();
    }

    @Test
    @Tag("REQ-F-USR-006")
    @Tag("REQ-F-USR-007")
    @Tag("REQ-NFR-SEC-03")
    void locksSessionAfter5MinutesIdleAllowsOnlineUnlockAndRevokesOnLogout() {
        LoginResult login = authService.login("pemilik", "123456", "dev-1", null);
        AuthenticatedSession active = authService.resolveSession(login.token()).orElseThrow();
        assertThat(active.locked()).isFalse();

        // Majukan 5 menit tanpa aktivitas -> sesi terkunci
        clock.advance(Duration.ofMinutes(5));
        AuthenticatedSession locked = authService.resolveSession(login.token()).orElseThrow();
        assertThat(locked.locked()).isTrue();
        assertThatThrownBy(() -> authService.getCurrentUser(locked))
                .isInstanceOf(SessionLockedException.class);

        // PIN salah saat unlock tidak membuka sesi
        assertThatThrownBy(() -> authService.unlock(locked, "999999"))
                .isInstanceOf(InvalidCredentialsException.class);
        assertThat(authService.resolveSession(login.token()).orElseThrow().locked()).isTrue();

        // PIN benar membuka sesi kembali dan merotasi token
        String rotatedToken = authService.unlock(locked, "123456");
        assertThat(rotatedToken).isNotEqualTo(login.token());
        assertThat(authService.resolveSession(login.token())).isEmpty();
        AuthenticatedSession unlocked = authService.resolveSession(rotatedToken).orElseThrow();
        assertThat(unlocked.locked()).isFalse();

        // Logout mengakhiri sesi
        authService.logout(unlocked);
        assertThat(authService.resolveSession(rotatedToken)).isEmpty();
    }

    private static final class MutableClock extends Clock {
        private Instant current;

        MutableClock(Instant initial) {
            this.current = initial;
        }

        void advance(Duration duration) {
            this.current = this.current.plus(duration);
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
            return current;
        }
    }

    private static final class FakeUserApi implements UserApi {
        private final Argon2PinHasher hasher;
        private final Map<Long, UserAuthRecord> usersById = new HashMap<>();
        private final String dummyHash;

        FakeUserApi(Argon2PinHasher hasher) {
            this.hasher = hasher;
            this.dummyHash = hasher.hash("000000");
        }

        void addUser(long id, String username, String fullName, String role, String rawPin, boolean active) {
            usersById.put(id, new UserAuthRecord(
                    id, username, fullName, role, hasher.hash(rawPin), active, 0, null));
        }

        @Override
        public boolean isOwnerBootstrapRequired() {
            return usersById.isEmpty();
        }

        @Override
        public Optional<UserAuthRecord> findAuthRecordByUsername(String username) {
            return usersById.values().stream()
                    .filter(u -> u.username().equalsIgnoreCase(username))
                    .findFirst();
        }

        @Override
        public Optional<UserAuthRecord> findAuthRecordById(long userId) {
            return Optional.ofNullable(usersById.get(userId));
        }

        @Override
        public boolean verifyPin(String rawPin, String encodedPinHash) {
            return hasher.matches(rawPin, encodedPinHash);
        }

        @Override
        public void runDummyPinCheck(String rawPin) {
            hasher.matches(rawPin, dummyHash);
        }

        @Override
        public FailedLoginResult recordFailedLogin(long userId, Instant now, int maxFailures, Duration lockDuration) {
            UserAuthRecord current = usersById.get(userId);
            int baseCount = (current.lockedUntil() != null && !current.lockedUntil().isAfter(now))
                    ? 0
                    : current.failedLoginCount();
            int nextCount = baseCount + 1;
            Instant lockedUntil = nextCount >= maxFailures ? now.plus(lockDuration) : null;
            usersById.put(userId, new UserAuthRecord(
                    current.id(),
                    current.username(),
                    current.fullName(),
                    current.role(),
                    current.pinHash(),
                    current.active(),
                    nextCount,
                    lockedUntil));
            return new FailedLoginResult(nextCount, lockedUntil);
        }

        @Override
        public void resetLoginFailures(long userId, Instant now) {
            UserAuthRecord current = usersById.get(userId);
            usersById.put(userId, new UserAuthRecord(
                    current.id(),
                    current.username(),
                    current.fullName(),
                    current.role(),
                    current.pinHash(),
                    current.active(),
                    0,
                    null));
        }
    }

    private static final class InMemorySessionRepository implements SessionRepository {
        private final AtomicLong idSeq = new AtomicLong(0);
        private final Map<Long, UserSession> sessionsById = new HashMap<>();

        @Override
        public UserSession createSession(UserSession session) {
            long id = idSeq.incrementAndGet();
            UserSession saved = new UserSession(
                    id,
                    session.userId(),
                    session.tokenHash(),
                    session.deviceId(),
                    session.deviceLabel(),
                    session.lastActivityAt(),
                    session.expiresAt(),
                    session.revokedAt(),
                    session.createdAt());
            sessionsById.put(id, saved);
            return saved;
        }

        @Override
        public Optional<UserSession> findByTokenHash(String tokenHash) {
            return sessionsById.values().stream()
                    .filter(s -> s.tokenHash().equals(tokenHash))
                    .findFirst();
        }

        @Override
        public void touchLastActivity(long sessionId, Instant now) {
            UserSession s = sessionsById.get(sessionId);
            if (s != null) {
                sessionsById.put(sessionId, new UserSession(
                        s.id(), s.userId(), s.tokenHash(), s.deviceId(), s.deviceLabel(),
                        now, s.expiresAt(), s.revokedAt(), s.createdAt()));
            }
        }

        @Override
        public void rotateTokenAndUnlock(long sessionId, String newTokenHash, Instant now, Instant newExpiresAt) {
            UserSession s = sessionsById.get(sessionId);
            sessionsById.put(sessionId, new UserSession(
                    s.id(), s.userId(), newTokenHash, s.deviceId(), s.deviceLabel(),
                    now, newExpiresAt, s.revokedAt(), s.createdAt()));
        }

        @Override
        public void revokeSession(long sessionId, Instant revokedAt) {
            UserSession s = sessionsById.get(sessionId);
            if (s != null) {
                sessionsById.put(sessionId, new UserSession(
                        s.id(), s.userId(), s.tokenHash(), s.deviceId(), s.deviceLabel(),
                        s.lastActivityAt(), s.expiresAt(), revokedAt, s.createdAt()));
            }
        }

        @Override
        public void revokeAllActiveByUserId(long userId, Instant revokedAt) {
            sessionsById.replaceAll((id, s) -> s.userId() == userId && !s.isRevoked()
                    ? new UserSession(
                            s.id(), s.userId(), s.tokenHash(), s.deviceId(), s.deviceLabel(),
                            s.lastActivityAt(), s.expiresAt(), revokedAt, s.createdAt())
                    : s);
        }
    }
}
