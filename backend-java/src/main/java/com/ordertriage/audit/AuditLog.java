package com.ordertriage.audit;

import java.time.Instant;

import com.ordertriage.auth.AppUser;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "audit_logs")
public class AuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long tenantId;

    @ManyToOne(fetch = FetchType.LAZY)
    private AppUser user;

    @Enumerated(EnumType.STRING)
    private AuditAction action;

    private boolean success;
    private Instant createdAt;

    protected AuditLog() {
    }

    public AuditLog(AppUser user, AuditAction action, boolean success) {
        this.tenantId = user.getTenantId();
        this.user = user;
        this.action = action;
        this.success = success;
        this.createdAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public AppUser getUser() {
        return user;
    }

    public AuditAction getAction() {
        return action;
    }

    public boolean isSuccess() {
        return success;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

}