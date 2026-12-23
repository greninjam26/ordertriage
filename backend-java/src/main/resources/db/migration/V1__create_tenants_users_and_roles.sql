CREATE TABLE business.tenants (
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name       TEXT NOT NULL UNIQUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE business.users (
    id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    tenant_id     BIGINT NOT NULL REFERENCES business.tenants (id),
    email         TEXT NOT NULL,
    password_hash TEXT NOT NULL,
    display_name  TEXT NOT NULL,
    enabled       BOOLEAN NOT NULL DEFAULT TRUE,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE UNIQUE INDEX users_email_unique ON business.users (lower(email));
CREATE INDEX users_tenant_id_idx ON business.users (tenant_id);

CREATE TABLE business.roles (
    id   BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name TEXT NOT NULL UNIQUE
);

CREATE TABLE business.user_roles (
    user_id BIGINT NOT NULL REFERENCES business.users (id),
    role_id BIGINT NOT NULL REFERENCES business.roles (id),
    PRIMARY KEY (user_id, role_id)
);

INSERT INTO business.roles (name)
VALUES ('OPERATOR'), ('APPROVER'), ('ADMIN');