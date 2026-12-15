package com.tokorumahan.api.users.application;

import com.tokorumahan.api.users.UserApi;
import com.tokorumahan.api.users.domain.BootstrapAlreadyCompletedException;
import com.tokorumahan.api.users.domain.BootstrapCommand;
import com.tokorumahan.api.users.domain.PinHasher;
import com.tokorumahan.api.users.domain.UserAccount;
import com.tokorumahan.api.users.domain.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Orkestrasi bootstrap akun Pemilik pertama satu kali (Decision Log #15).
 */
@Service
public class OwnerBootstrapService implements UserApi {

    private static final Logger log = LoggerFactory.getLogger(OwnerBootstrapService.class);

    private final UserRepository userRepository;
    private final PinHasher pinHasher;

    public OwnerBootstrapService(UserRepository userRepository, PinHasher pinHasher) {
        this.userRepository = userRepository;
        this.pinHasher = pinHasher;
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isOwnerBootstrapRequired() {
        return !userRepository.isBootstrapCompleted() && !userRepository.existsAnyUser();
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
