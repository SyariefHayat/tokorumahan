package com.tokorumahan.api.users.infrastructure;

import org.springframework.data.jpa.repository.JpaRepository;

public interface SpringDataOwnerBootstrapStateJpaRepository
        extends JpaRepository<OwnerBootstrapStateEntity, Short> {
}
