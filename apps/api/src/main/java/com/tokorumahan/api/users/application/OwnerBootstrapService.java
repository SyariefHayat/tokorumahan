package com.tokorumahan.api.users.application;

import com.tokorumahan.api.users.FailedLoginResult;
import com.tokorumahan.api.users.UserApi;
import com.tokorumahan.api.users.UserAuthRecord;
import com.tokorumahan.api.users.domain.BootstrapAlreadyCompletedException;
import com.tokorumahan.api.users.domain.BootstrapCommand;
import com.tokorumahan.api.users.domain.PinHasher;
import com.tokorumahan.api.users.domain.UserAccount;
import com.tokorumahan.api.users.domain.UserRepository;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Orkestrasi bootstrap akun Pemilik pertama satu kali (Decision Log #15)
 * serta API publik modul USR untuk verifikasi kredensial oleh AUTH.
 */
@Service
public class OwnerBootstrapService implements UserApi {

    private static final Logger log = LoggerFactory.getLogger(OwnerBootstrapService.class);

    private final UserRepository userRepository;
    private final PinHasher pinHasher;
    private final String dummyPinHash;

    public OwnerBootstrapService(UserRepository userRepository, PinHasher pinHasher) {
        this.userRepository = userRepository;
        this.pinHasher = pinHasher;
        this.dummyPinHash = pinHasher.hash("000000");
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isOwnerBootstrapRequired() {
        return !userRepository.isBootstrapCompleted() && !userRepository.existsAnyUser();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<UserAuthRecord> findAuthRecordByUsername(String username) {
        if (username == null || username.isBlank()) {
            return Optional.empty();
        }
        return userRepository.findAuthRecordByUsername(username.trim());
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<UserAuthRecord> findAuthRecordById(long userId) {
        return userRepository.findAuthRecordById(userId);
    }

    @Override
    public boolean verifyPin(String rawPin, String encodedPinHash) {
        if (rawPin == null || encodedPinHash == null || encodedPinHash.isBlank()) {
            return false;
        }
        return pinHasher.matches(rawPin, encodedPinHash);
    }

    @Override
    public void runDummyPinCheck(String rawPin) {
        pinHasher.matches(rawPin == null ? "" : rawPin, dummyPinHash);
    }

    @Override
    public FailedLoginResult recordFailedLogin(long userId, Instant now, int maxFailures, Duration lockDuration) {
        return userRepository.recordFailedLogin(userId, now, maxFailures, lockDuration);
    }

    @Override
    public void resetLoginFailures(long userId, Instant now) {
        userRepository.resetLoginFailures(userId, now);
    }

    public UserAccount bootstrapOwner(String rawUsername, String rawFullName, String rawInitialPin) {
        if (!isOwnerBootstrapRequired()) {
            throw new BootstrapAlreadyCompletedException();
        }

        BootstrapCommand command = BootstrapCommand.of(rawUsername, rawFullName, rawInitialPin);
        String pinHash = pinHasher.hash(command.initialPin());
        UserAccount initialOwner = UserAccount.createInitialOwner(
                command.username(),
                command.fullName(),
                pinHash);

        try {
            UserAccount saved = userRepository.saveInitialOwnerAtomically(initialOwner);
            log.info(
                    "Bootstrap akun Pemilik pertama berhasil: userId={}, username={}, role={}",
                    saved.id(),
                    saved.username(),
                    saved.role().value());
            return saved;
        } catch (DataIntegrityViolationException ex) {
            if (!isOwnerBootstrapRequired()) {
                throw new BootstrapAlreadyCompletedException();
            }
            throw ex;
        }
    }
}
