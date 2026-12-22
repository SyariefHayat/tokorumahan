package com.tokorumahan.api.auth.application;

import com.tokorumahan.api.auth.AuthApi;
import com.tokorumahan.api.auth.AuthenticatedSession;
import com.tokorumahan.api.auth.domain.AuthPolicy;
import com.tokorumahan.api.auth.domain.InvalidAuthInputException;
import com.tokorumahan.api.auth.domain.InvalidCredentialsException;
import com.tokorumahan.api.auth.domain.LoginResult;
import com.tokorumahan.api.auth.domain.SessionLockedException;
import com.tokorumahan.api.auth.domain.SessionRepository;
import com.tokorumahan.api.auth.domain.SessionTokenGenerator;
import com.tokorumahan.api.auth.domain.TooManyLoginAttemptsException;
import com.tokorumahan.api.auth.domain.UserSession;
import com.tokorumahan.api.users.FailedLoginResult;
import com.tokorumahan.api.users.UserApi;
import com.tokorumahan.api.users.UserAuthRecord;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Orkestrasi login PIN, manajemen sesi server, penguncian otomatis 5 menit,
 * unlock online, dan logout (Decision Log #13 & #15, CON-10, CON-11).
 */
@Service
public class AuthService implements AuthApi {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);
    private static final Pattern PIN_PATTERN = Pattern.compile("^[0-9]{4,8}$");
    private static final String GENERIC_LOGIN_ERROR = "Username atau PIN salah.";

    private final UserApi userApi;
    private final SessionRepository sessionRepository;
    private final SessionTokenGenerator tokenGenerator;
    private final Clock clock;

    public AuthService(
            UserApi userApi,
            SessionRepository sessionRepository,
            SessionTokenGenerator tokenGenerator,
            Clock clock) {
        this.userApi = userApi;
        this.sessionRepository = sessionRepository;
        this.tokenGenerator = tokenGenerator;
        this.clock = clock;
    }

    public LoginResult login(
            String rawUsername,
            String rawPin,
            String rawDeviceId,
            String rawDeviceLabel) {
        Map<String, String> fieldErrors = new LinkedHashMap<>();
        String username = rawUsername == null ? "" : rawUsername.trim();
        String deviceId = rawDeviceId == null ? "" : rawDeviceId.trim();
        String deviceLabel = rawDeviceLabel == null || rawDeviceLabel.isBlank() ? null : rawDeviceLabel.trim();

        if (username.isEmpty()) {
            fieldErrors.put("username", "Username wajib diisi.");
        }
        if (rawPin == null || !PIN_PATTERN.matcher(rawPin).matches()) {
            fieldErrors.put("pin", "PIN wajib berupa 4 sampai 8 digit angka.");
        }
        if (deviceId.isEmpty() || deviceId.length() > 100) {
            fieldErrors.put("device_id", "Identitas perangkat wajib diisi (maksimal 100 karakter).");
        }
        if (deviceLabel != null && deviceLabel.length() > 100) {
            fieldErrors.put("device_label", "Label perangkat maksimal 100 karakter.");
        }
        if (!fieldErrors.isEmpty()) {
            throw new InvalidAuthInputException(
                    "Data login tidak valid. Periksa kembali masukan Anda.",
                    fieldErrors);
        }

        Instant now = clock.instant();
        Optional<UserAuthRecord> maybeUser = userApi.findAuthRecordByUsername(username);
        if (maybeUser.isEmpty()) {
            userApi.runDummyPinCheck(rawPin);
            throw new InvalidCredentialsException(GENERIC_LOGIN_ERROR);
        }

        UserAuthRecord user = maybeUser.get();
        if (!user.active()) {
            userApi.runDummyPinCheck(rawPin);
            throw new InvalidCredentialsException(GENERIC_LOGIN_ERROR);
        }

        if (user.lockedUntil() != null && user.lockedUntil().isAfter(now)) {
            long retryAfter = Math.max(1L, Duration.between(now, user.lockedUntil()).toSeconds());
            throw new TooManyLoginAttemptsException(retryAfter);
        }

        if (!userApi.verifyPin(rawPin, user.pinHash())) {
            FailedLoginResult failure = userApi.recordFailedLogin(
                    user.id(),
                    now,
                    AuthPolicy.MAX_CONSECUTIVE_FAILURES,
                    AuthPolicy.LOGIN_LOCKOUT_DURATION);
            if (failure.isLockedAt(now)) {
                long retryAfter = Math.max(1L, Duration.between(now, failure.lockedUntil()).toSeconds());
                log.warn("Akun terkunci sementara karena batas gagal login tercapai: userId={}", user.id());
                throw new TooManyLoginAttemptsException(retryAfter);
            }
            throw new InvalidCredentialsException(GENERIC_LOGIN_ERROR);
        }

        userApi.resetLoginFailures(user.id(), now);

        String rawToken = tokenGenerator.generateRawToken();
        String tokenHash = tokenGenerator.hashToken(rawToken);
        Instant expiresAt = now.plus(AuthPolicy.SESSION_TTL);

        UserSession saved = sessionRepository.createSession(new UserSession(
                null,
                user.id(),
                tokenHash,
                deviceId,
                deviceLabel,
                now,
                expiresAt,
                null,
                now));

        log.info(
                "Login berhasil: userId={}, username={}, role={}, sessionId={}",
                user.id(),
                user.username(),
                user.role(),
                saved.id());

        return new LoginResult(
                rawToken,
                (int) AuthPolicy.SESSION_TTL.toSeconds(),
                (int) AuthPolicy.IDLE_LOCK_DURATION.toSeconds(),
                user.id(),
                user.username(),
                user.fullName(),
                user.role(),
                user.active());
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<AuthenticatedSession> resolveSession(String rawBearerToken) {
        if (rawBearerToken == null || rawBearerToken.isBlank()) {
            return Optional.empty();
        }

        String tokenHash = tokenGenerator.hashToken(rawBearerToken.trim());
        Optional<UserSession> maybeSession = sessionRepository.findByTokenHash(tokenHash);
        if (maybeSession.isEmpty()) {
            return Optional.empty();
        }

        Instant now = clock.instant();
        UserSession session = maybeSession.get();
        if (session.isRevoked() || session.isExpiredAt(now)) {
            return Optional.empty();
        }

        Optional<UserAuthRecord> maybeUser = userApi.findAuthRecordById(session.userId());
        if (maybeUser.isEmpty() || !maybeUser.get().active()) {
            return Optional.empty();
        }

        UserAuthRecord user = maybeUser.get();
        boolean locked = session.isIdleLockedAt(now, AuthPolicy.IDLE_LOCK_DURATION);
        return Optional.of(new AuthenticatedSession(
                session.id(),
                user.id(),
                user.username(),
                user.fullName(),
                user.role(),
                user.active(),
                locked));
    }

    @Transactional
    public void touchActiveSession(long sessionId) {
        sessionRepository.touchLastActivity(sessionId, clock.instant());
    }

    @Transactional(readOnly = true)
    public UserAuthRecord getCurrentUser(AuthenticatedSession session) {
        if (session == null) {
            throw new InvalidCredentialsException("Silakan masuk dengan PIN Anda.");
        }
        if (session.locked()) {
            throw new SessionLockedException();
        }
        return userApi.findAuthRecordById(session.userId())
                .filter(UserAuthRecord::active)
                .orElseThrow(() -> new InvalidCredentialsException("Silakan masuk dengan PIN Anda."));
    }

    public String unlock(AuthenticatedSession session, String rawPin) {
        if (session == null) {
            throw new InvalidCredentialsException("Silakan masuk dengan PIN Anda.");
        }
        if (rawPin == null || !PIN_PATTERN.matcher(rawPin).matches()) {
            throw new InvalidAuthInputException(
                    "PIN tidak valid.",
                    Map.of("pin", "PIN wajib berupa 4 sampai 8 digit angka."));
        }

        Instant now = clock.instant();
        UserAuthRecord user = userApi.findAuthRecordById(session.userId())
                .filter(UserAuthRecord::active)
                .orElseThrow(() -> new InvalidCredentialsException("Silakan masuk dengan PIN Anda."));

        if (user.lockedUntil() != null && user.lockedUntil().isAfter(now)) {
            long retryAfter = Math.max(1L, Duration.between(now, user.lockedUntil()).toSeconds());
            throw new TooManyLoginAttemptsException(retryAfter);
        }

        if (!userApi.verifyPin(rawPin, user.pinHash())) {
            FailedLoginResult failure = userApi.recordFailedLogin(
                    user.id(),
                    now,
                    AuthPolicy.MAX_CONSECUTIVE_FAILURES,
                    AuthPolicy.LOGIN_LOCKOUT_DURATION);
            if (failure.isLockedAt(now)) {
                long retryAfter = Math.max(1L, Duration.between(now, failure.lockedUntil()).toSeconds());
                throw new TooManyLoginAttemptsException(retryAfter);
            }
            throw new InvalidCredentialsException("PIN salah. Sesi tetap terkunci.");
        }

        userApi.resetLoginFailures(user.id(), now);

        String newRawToken = tokenGenerator.generateRawToken();
        String newTokenHash = tokenGenerator.hashToken(newRawToken);
        sessionRepository.rotateTokenAndUnlock(
                session.sessionId(),
                newTokenHash,
                now,
                now.plus(AuthPolicy.SESSION_TTL));

        log.info("Sesi dibuka kembali (unlock): userId={}, sessionId={}", user.id(), session.sessionId());
        return newRawToken;
    }

    @Transactional
    public void logout(AuthenticatedSession session) {
        if (session == null) {
            throw new InvalidCredentialsException("Silakan masuk dengan PIN Anda.");
        }
        sessionRepository.revokeSession(session.sessionId(), clock.instant());
        log.info("Logout berhasil: userId={}, sessionId={}", session.userId(), session.sessionId());
    }

    @Override
    @Transactional
    public void revokeAllSessionsForUser(long userId) {
        sessionRepository.revokeAllActiveByUserId(userId, clock.instant());
    }
}
