CREATE EXTENSION IF NOT EXISTS vector SCHEMA public;

CREATE SCHEMA ai;

CREATE TABLE ai.knowledge_documents (
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    -- Empty when every store shares the document.
    tenant_id  BIGINT REFERENCES business.tenants (id),
    title      TEXT NOT NULL,
    status     TEXT NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'ARCHIVED')),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE NULLS NOT DISTINCT (tenant_id, title)
);

CREATE TABLE ai.document_chunks (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    document_id BIGINT NOT NULL REFERENCES ai.knowledge_documents (id) ON DELETE CASCADE,
    position    INTEGER NOT NULL,
    content     TEXT NOT NULL,
    -- The size must match the embedding model's output.
    embedding   public.vector(768) NOT NULL,
    UNIQUE (document_id, position)
);

-- The AI service signs in as this user, so the database itself blocks it from the business tables.
CREATE ROLE ordertriage_ai LOGIN PASSWORD '${ai_db_password}';
GRANT USAGE ON SCHEMA ai TO ordertriage_ai;
GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA ai TO ordertriage_ai;