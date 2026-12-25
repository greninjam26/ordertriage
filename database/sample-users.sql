-- Made-up users for local testing only. Run after sample-data.sql.
-- They all share one demo password, stored as a BCrypt hash.

INSERT INTO business.users (tenant_id, email, password_hash, display_name, enabled)
SELECT t.id, v.email, '$2y$10$gmk4IWW2/z/Jb.CywQfzIehJWset63ylIlwsTxGuAtPd/vVGxbEia', v.display_name, v.enabled
FROM (VALUES
    ('Card Store',   'olivia@cards.example',  'Olivia', TRUE),
    ('Card Store',   'alex@cards.example',    'Alex',   TRUE),
    ('Card Store',   'ada@cards.example',     'Ada',    TRUE),
    ('Card Store',   'dan@cards.example',     'Dan',    FALSE),
    ('Sneaker Shop', 'omar@sneakers.example', 'Omar',   TRUE),
    ('Sneaker Shop', 'anna@sneakers.example', 'Anna',   TRUE)
) AS v (store, email, display_name, enabled)
JOIN business.tenants t ON t.name = v.store;

INSERT INTO business.user_roles (user_id, role_id)
SELECT u.id, r.id
FROM (VALUES
    ('olivia@cards.example',  'OPERATOR'),
    ('alex@cards.example',    'APPROVER'),
    ('ada@cards.example',     'ADMIN'),
    ('dan@cards.example',     'OPERATOR'),
    ('omar@sneakers.example', 'OPERATOR'),
    ('anna@sneakers.example', 'APPROVER')
) AS v (email, role)
JOIN business.users u ON u.email = v.email
JOIN business.roles r ON r.name = v.role;