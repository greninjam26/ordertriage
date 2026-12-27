-- Lets audit_logs check that the user and the tenant belong together.
ALTER TABLE business.users ADD UNIQUE (tenant_id, id);

CREATE TABLE business.audit_logs (
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    tenant_id  BIGINT NOT NULL REFERENCES business.tenants (id),
    user_id    BIGINT NOT NULL,
    action     TEXT NOT NULL,
    success    BOOLEAN NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    FOREIGN KEY (tenant_id, user_id) REFERENCES business.users (tenant_id, id)
);

CREATE INDEX audit_logs_tenant_created_idx ON business.audit_logs (tenant_id, created_at);