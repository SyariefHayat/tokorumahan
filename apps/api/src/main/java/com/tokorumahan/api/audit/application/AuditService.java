package com.tokorumahan.api.audit.application;

import com.tokorumahan.api.audit.AuditApi;
import com.tokorumahan.api.audit.AuditEntryCommand;
import com.tokorumahan.api.audit.infrastructure.AuditLogEntity;
import com.tokorumahan.api.audit.infrastructure.SpringDataAuditLogJpaRepository;
import java.time.Instant;
import java.util.Objects;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuditService implements AuditApi {

    private final SpringDataAuditLogJpaRepository repository;

    public AuditService(SpringDataAuditLogJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    @Transactional
    public void record(AuditEntryCommand command) {
        Objects.requireNonNull(command, "command");
        AuditLogEntity entity = new AuditLogEntity(
                command.actorUserId(),
                command.businessUnitId(),
                command.action(),
                command.entityType(),
                command.entityId(),
                command.beforeState(),
                command.afterState(),
                command.reason(),
                Instant.now());
        repository.saveAndFlush(entity);
    }
}
