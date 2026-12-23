CREATE TABLE business.orders (
    id                BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    tenant_id         BIGINT NOT NULL REFERENCES business.tenants (id),
    customer_id       BIGINT NOT NULL,
    source            TEXT NOT NULL,
    external_order_id TEXT NOT NULL,
    status            TEXT NOT NULL CHECK (status IN (
        'CREATED', 'PAID', 'PROCESSING', 'ON_HOLD', 'SHIPPED', 'DELIVERED', 'CANCELLED'
    )),
    hold_reason       TEXT,
    placed_at         TIMESTAMPTZ NOT NULL,
    updated_at        TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (tenant_id, id),
    UNIQUE (tenant_id, source, external_order_id),
    FOREIGN KEY (tenant_id, customer_id) REFERENCES business.customers (tenant_id, id)
);

CREATE INDEX orders_tenant_status_idx ON business.orders (tenant_id, status);
CREATE INDEX orders_tenant_customer_idx ON business.orders (tenant_id, customer_id);

CREATE TABLE business.order_items (
    id                 BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    tenant_id          BIGINT NOT NULL REFERENCES business.tenants (id),
    order_id           BIGINT NOT NULL,
    product_id         BIGINT NOT NULL,
    quantity           INTEGER NOT NULL CHECK (quantity > 0),
    unit_price         NUMERIC(12, 2) NOT NULL CHECK (unit_price >= 0),
    reserved_warehouse TEXT,
    FOREIGN KEY (tenant_id, order_id) REFERENCES business.orders (tenant_id, id),
    FOREIGN KEY (tenant_id, product_id) REFERENCES business.products (tenant_id, id)
);

CREATE INDEX order_items_tenant_order_idx ON business.order_items (tenant_id, order_id);
CREATE INDEX order_items_tenant_product_idx ON business.order_items (tenant_id, product_id);