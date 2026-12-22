package com.tokorumahan.api.users;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.tokorumahan.api.users.application.OwnerBootstrapService;
import com.tokorumahan.api.users.domain.BootstrapAlreadyCompletedException;
import com.tokorumahan.api.users.domain.BootstrapCommand;
import com.tokorumahan.api.users.domain.InvalidBootstrapInputException;
import com.tokorumahan.api.users.domain.UserAccount;
import com.tokorumahan.api.users.domain.UserRepository;
import com.tokorumahan.api.users.domain.UserRole;
import com.tokorumahan.api.users.infrastructure.Argon2PinHasher;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;

class OwnerBootstrapServiceTest {

    private InMemoryUserRepository repository;
    private Argon2PinHasher pinHasher;
    private OwnerBootstrapService service;

    @BeforeEach
    void setUp() {
        repository = new InMemoryUserRepository();
        pinHasher = new Argon2PinHasher();
        service = new OwnerBootstrapService(repository, pinHasher);
    }

    @Test
    @Tag("REQ-F-USR-001")
    @Tag("REQ-F-USR-003")
    @Tag("REQ-NFR-SEC-01")
    @Tag("REQ-NFR-SEC-04")
    void createsInitialOwnerWithArgon2idHashAndDisablesBootstrapPermanently() {
        assertThat(service.isOwnerBootstrapRequired()).isTrue();

        UserAccount created = service.bootstrapOwner(" pemilik.toko ", " Ibu Sari ", "123456");

        assertThat(created.id()).isEqualTo(1L);
        assertThat(created.username()).isEqualTo("pemilik.toko");
        assertThat(created.fullName()).isEqualTo("Ibu Sari");
        assertThat(created.role()).isEqualTo(UserRole.OWNER);
        assertThat(created.active()).isTrue();

        // Decision Log #13: Argon2id min 19 MiB (19456 KiB), 2 iterations, parallelism 1
        assertThat(created.pinHash()).startsWith("$argon2id$v=19$m=19456,t=2,p=1$");
        assertThat(created.pinHash()).doesNotContain("123456");
        assertThat(pinHasher.matches("123456", created.pinHash())).isTrue();
        assertThat(pinHasher.matches("654321", created.pinHash())).isFalse();

        // CON-11: toString tidak membocorkan PIN atau hash PIN
        assertThat(created.toString()).doesNotContain(created.pinHash());
        assertThat(BootstrapCommand.of("pemilik", "Ibu Sari", "123456").toString())
                .doesNotContain("123456");

        assertThat(service.isOwnerBootstrapRequired()).isFalse();

        assertThatThrownBy(() -> service.bootstrapOwner("pemilik2", "Pak Budi", "654321"))
                .isInstanceOf(BootstrapAlreadyCompletedException.class);
        assertThat(repository.savedUsers).hasSize(1);
    }

    @Test
    @Tag("REQ-F-USR-003")
    void rejectsInvalidInputWithoutPersistingAndAllowsRetryUntilSuccess() {
        assertThatThrownBy(() -> service.bootstrapOwner("ab", "", "12ab"))
                .isInstanceOf(InvalidBootstrapInputException.class)
                .satisfies(ex -> {
                    InvalidBootstrapInputException invalid = (InvalidBootstrapInputException) ex;
                    assertThat(invalid.fieldErrors()).containsKeys("username", "full_name", "initial_pin");
                });

        assertThat(repository.savedUsers).isEmpty();
        assertThat(service.isOwnerBootstrapRequired()).isTrue();

        UserAccount created = service.bootstrapOwner("pemilik1", "Ibu Sari", "4321");
        assertThat(created.role()).isEqualTo(UserRole.OWNER);
        assertThat(service.isOwnerBootstrapRequired()).isFalse();
    }

    @Test
    @Tag("REQ-F-USR-003")
    void leavesNoPartialStateOnAtomicPersistenceFailureAndAllowsRetry() {
        repository.failNextSaveWithRuntimeError.set(true);

        assertThatThrownBy(() -> service.bootstrapOwner("pemilik1", "Ibu Sari", "123456"))
                .isInstanceOf(IllegalStateException.class);

        assertThat(repository.savedUsers).isEmpty();
        assertThat(service.isOwnerBootstrapRequired()).isTrue();

        UserAccount created = service.bootstrapOwner("pemilik1", "Ibu Sari", "123456");
        assertThat(created.username()).isEqualTo("pemilik1");
        assertThat(service.isOwnerBootstrapRequired()).isFalse();
    }

    @Test
    @Tag("REQ-F-USR-001")
    @Tag("REQ-F-USR-003")
    void translatesConcurrentConstraintViolationIntoBootstrapAlreadyCompleted() {
        repository.simulateConcurrentWinnerOnNextSave.set(true);

        assertThatThrownBy(() -> service.bootstrapOwner("pemilik.race", "Pemilik Kedua", "9999"))
                .isInstanceOf(BootstrapAlreadyCompletedException.class);

        assertThat(service.isOwnerBootstrapRequired()).isFalse();
    }

    private static final class InMemoryUserRepository implements UserRepository {

        private final List<UserAccount> savedUsers = new ArrayList<>();
        private final AtomicLong idSeq = new AtomicLong(0);
        private final AtomicBoolean bootstrapCompleted = new AtomicBoolean(false);
        private final AtomicBoolean failNextSaveWithRuntimeError = new AtomicBoolean(false);
        private final AtomicBoolean simulateConcurrentWinnerOnNextSave = new AtomicBoolean(false);

        @Override
        public boolean isBootstrapCompleted() {
            return bootstrapCompleted.get();
        }

        @Override
        public boolean existsAnyUser() {
            return !savedUsers.isEmpty();
        }

        @Override
        public UserAccount saveInitialOwnerAtomically(UserAccount owner) {
            if (failNextSaveWithRuntimeError.compareAndSet(true, false)) {
                throw new IllegalStateException("Simulasi kegagalan transaksi database");
            }
            if (simulateConcurrentWinnerOnNextSave.compareAndSet(true, false)) {
                bootstrapCompleted.set(true);
                throw new DataIntegrityViolationException("duplicate key value violates unique constraint owner_bootstrap_state_pkey");
            }
            if (bootstrapCompleted.get() || !savedUsers.isEmpty()) {
                throw new BootstrapAlreadyCompletedException();
            }
            UserAccount persisted = UserAccount.restore(
                    idSeq.incrementAndGet(),
                    owner.username(),
                    owner.fullName(),
                    owner.role(),
                    owner.pinHash(),
                    owner.active());
            savedUsers.add(persisted);
            bootstrapCompleted.set(true);
            return persisted;
        }

        @Override
        public Optional<UserAuthRecord> findAuthRecordByUsername(String username) {
            return Optional.empty();
        }

        @Override
        public Optional<UserAuthRecord> findAuthRecordById(long userId) {
            return Optional.empty();
        }

        @Override
        public FailedLoginResult recordFailedLogin(long userId, Instant now, int maxFailures, Duration lockDuration) {
            return new FailedLoginResult(0, null);
        }

        @Override
        public void resetLoginFailures(long userId, Instant now) {
        }
    }
}
