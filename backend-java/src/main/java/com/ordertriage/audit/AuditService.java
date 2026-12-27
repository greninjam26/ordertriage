package com.ordertriage.audit;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import com.ordertriage.auth.AppUser;
import com.ordertriage.tenant.CurrentTenant;

@Service
public class AuditService {

    private static final Sort NEWEST_FIRST = Sort.by("createdAt", "id").descending();

    private final AuditLogRepository auditLogs;
    private final CurrentTenant currentTenant;

    public AuditService(AuditLogRepository auditLogs, CurrentTenant currentTenant) {
        this.auditLogs = auditLogs;
        this.currentTenant = currentTenant;
    }

    public void add(AppUser user, AuditAction action, boolean success) {
        auditLogs.save(new AuditLog(user, action, success));
    }

    public Page<AuditLogSummary> list(int page, int size) {
        return auditLogs.findByTenantId(currentTenant.id(), PageRequest.of(page, size, NEWEST_FIRST))
                .map(AuditLogSummary::from);
    }
}