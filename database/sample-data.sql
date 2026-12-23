-- Made-up data for two fictional stores.

INSERT INTO business.tenants (name)
VALUES ('Card Store'), ('Sneaker Shop');

INSERT INTO business.customers (tenant_id, name, email)
SELECT t.id, v.name, v.email
FROM (VALUES
    ('Card Store',   'Leo',  'leo@example.com'),
    ('Card Store',   'Maya', 'maya@example.com'),
    ('Sneaker Shop', 'Sam',  'sam@example.com'),
    ('Sneaker Shop', 'Nina', 'nina@example.com')
) AS v (store, name, email)
JOIN business.tenants t ON t.name = v.store;

INSERT INTO business.products (tenant_id, sku, name)
SELECT t.id, v.sku, v.name
FROM (VALUES
    ('Card Store',   'BOX-1',    'Booster Box'),
    ('Card Store',   'DECK-1',   'Starter Deck'),
    ('Card Store',   'SLEEVE-1', 'Card Sleeves'),
    ('Card Store',   'BINDER-1', 'Card Binder'),
    ('Sneaker Shop', 'RUN-42',   'Runner, size 42'),
    ('Sneaker Shop', 'COURT-40', 'Court Shoe, size 40'),
    ('Sneaker Shop', 'TRAIL-43', 'Trail Shoe, size 43')
) AS v (store, sku, name)
JOIN business.tenants t ON t.name = v.store;

-- BINDER-1 has no inventory record on purpose.
INSERT INTO business.inventory (tenant_id, product_id, warehouse, on_hand, reserved)
SELECT p.tenant_id, p.id, v.warehouse, v.on_hand, v.reserved
FROM (VALUES
    ('BOX-1',    'Toronto',  5,   4),
    ('DECK-1',   'Toronto',  20,  2),
    ('SLEEVE-1', 'Toronto',  100, 0),
    ('RUN-42',   'Toronto',  6,   2),
    ('RUN-42',   'Montreal', 10,  0),
    ('COURT-40', 'Toronto',  4,   2),
    ('TRAIL-43', 'Toronto',  1,   0)
) AS v (sku, warehouse, on_hand, reserved)
JOIN business.products p ON p.sku = v.sku;

INSERT INTO business.orders
    (tenant_id, customer_id, source, external_order_id, status, hold_reason, placed_at, updated_at)
SELECT c.tenant_id, c.id, 'DEMO', v.order_no, v.status, v.hold_reason,
       now() - make_interval(days => v.days_ago), now() - make_interval(days => v.days_ago)
FROM (VALUES
    ('Card Store',   'Leo',  '1001', 'PAID',       NULL, 5),
    ('Card Store',   'Maya', '1002', 'CREATED',    NULL, 4),
    ('Card Store',   'Leo',  '1003', 'ON_HOLD',    'Shipping address needs to be checked', 3),
    ('Card Store',   'Maya', '1004', 'PAID',       NULL, 3),
    ('Card Store',   'Maya', '1005', 'PROCESSING', NULL, 1),
    ('Card Store',   'Leo',  '1006', 'SHIPPED',    NULL, 8),
    ('Card Store',   'Leo',  '1007', 'DELIVERED',  NULL, 20),
    ('Card Store',   'Maya', '1008', 'CANCELLED',  NULL, 12),
    ('Sneaker Shop', 'Sam',  '1001', 'ON_HOLD',    'Possible duplicate order', 2),
    ('Sneaker Shop', 'Nina', '1002', 'ON_HOLD',    'Toronto warehouse is closed for repairs', 4),
    ('Sneaker Shop', 'Sam',  '1003', 'CREATED',    NULL, 6),
    ('Sneaker Shop', 'Nina', '1004', 'PAID',       NULL, 3),
    ('Sneaker Shop', 'Sam',  '1005', 'ON_HOLD',    'Customer wants a different size for each foot', 1),
    ('Sneaker Shop', 'Nina', '1006', 'DELIVERED',  NULL, 15)
) AS v (store, customer, order_no, status, hold_reason, days_ago)
JOIN business.tenants t ON t.name = v.store
JOIN business.customers c ON c.tenant_id = t.id AND c.name = v.customer;

INSERT INTO business.order_items
    (tenant_id, order_id, product_id, quantity, unit_price, reserved_warehouse)
SELECT o.tenant_id, o.id, p.id, v.quantity, v.unit_price, v.reserved_warehouse
FROM (VALUES
    ('Card Store',   '1001', 'BOX-1',    3, 120.00, NULL),
    ('Card Store',   '1002', 'SLEEVE-1', 5, 8.50,   NULL),
    ('Card Store',   '1003', 'DECK-1',   2, 25.00,  'Toronto'),
    ('Card Store',   '1004', 'BINDER-1', 1, 30.00,  NULL),
    ('Card Store',   '1005', 'BOX-1',    4, 120.00, 'Toronto'),
    ('Card Store',   '1006', 'SLEEVE-1', 2, 8.50,   NULL),
    ('Card Store',   '1006', 'DECK-1',   1, 25.00,  NULL),
    ('Card Store',   '1007', 'DECK-1',   1, 25.00,  NULL),
    ('Card Store',   '1008', 'BOX-1',    1, 120.00, NULL),
    ('Sneaker Shop', '1001', 'COURT-40', 1, 95.00,  'Toronto'),
    ('Sneaker Shop', '1002', 'RUN-42',   2, 140.00, 'Toronto'),
    ('Sneaker Shop', '1003', 'RUN-42',   1, 140.00, NULL),
    ('Sneaker Shop', '1004', 'TRAIL-43', 2, 160.00, NULL),
    ('Sneaker Shop', '1005', 'COURT-40', 1, 95.00,  'Toronto'),
    ('Sneaker Shop', '1006', 'COURT-40', 1, 95.00,  NULL)
) AS v (store, order_no, sku, quantity, unit_price, reserved_warehouse)
JOIN business.tenants t ON t.name = v.store
JOIN business.orders o ON o.tenant_id = t.id AND o.external_order_id = v.order_no
JOIN business.products p ON p.tenant_id = t.id AND p.sku = v.sku;