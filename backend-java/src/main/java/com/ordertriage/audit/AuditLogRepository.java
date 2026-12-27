package com.ordertriage.audit;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.repository.Repository;

// Not a JpaRepository, because that would also add methods to delete entries.
public interface AuditLogRepository extends Repository<AuditLog, Long> {

    AuditLog save(AuditLog entry);

    @EntityGraph(attributePaths = "user")
    Page<AuditLog> findByTenantId(Long tenantId, Pageable page);
}