package com.tokorumahan.api.master.infrastructure;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SpringDataBusinessUnitJpaRepository extends JpaRepository<BusinessUnitEntity, UUID> {

    List<BusinessUnitEntity> findAllByOrderByIdAsc();
}
