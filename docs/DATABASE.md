# Database

The backend's tables are in the `business` schema. Every table except `roles` and `user_roles` is tied to a tenant.

```mermaid
erDiagram
    tenants ||--o{ users : has
    users ||--o{ user_roles : has
    roles ||--o{ user_roles : "given through"
    tenants ||--o{ customers : has
    tenants ||--o{ products : has
    customers ||--o{ orders : places
    orders ||--o{ order_items : contains
    products ||--o{ order_items : "ordered as"
    products ||--o{ inventory : "stocked as"
    users ||--o{ audit_logs : "recorded for"

    orders {
        bigint id PK
        bigint tenant_id FK
        bigint customer_id FK
        text source
        text external_order_id
        text status
        text hold_reason
    }
    order_items {
        bigint id PK
        bigint order_id FK
        bigint product_id FK
        int quantity
        numeric unit_price
        text reserved_warehouse
    }
    inventory {
        bigint id PK
        bigint product_id FK
        text warehouse
        int on_hand
        int reserved
    }
    audit_logs {
        bigint id PK
        bigint tenant_id FK
        bigint user_id FK
        text action
        boolean success
        timestamptz created_at
    }
```

`inventory`, `orders` and `order_items` also have a `tenant_id`. Their foreign keys include it, so an order can't use another tenant's customer or products.
