package com.tokorumahan.api.audit.infrastructure;

import org.springframework.data.jpa.repository.JpaRepository;

public interface SpringDataAuditLogJpaRepository extends JpaRepository<AuditLogEntity, Long> {
}
