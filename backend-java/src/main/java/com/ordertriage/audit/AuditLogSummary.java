package com.ordertriage.audit;

import java.time.Instant;

public record AuditLogSummary(
        Long id,
        String userEmail,
        AuditAction action,
        boolean success,
        Instant createdAt) {
    static AuditLogSummary from(AuditLog auditLog) {
        return new AuditLogSummary(
                auditLog.getId(),
                auditLog.getUser().getEmail(),
                auditLog.getAction(),
                auditLog.isSuccess(),
                auditLog.getCreatedAt());
    }
}
