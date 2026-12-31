# Database

One PostgreSQL database has two schemas: `business` for the Java backend and `ai` for the Python AI service. Flyway creates both when the backend starts.

## Business tables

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

## AI tables

The `ai` schema holds the SOPs that the AI service searches.

```mermaid
erDiagram
    tenants |o--o{ knowledge_documents : "has its own"
    knowledge_documents ||--o{ document_chunks : "split into"

    knowledge_documents {
        bigint id PK
        bigint tenant_id FK "empty when shared"
        text title
        text status "ACTIVE or ARCHIVED"
        timestamptz updated_at
    }
    document_chunks {
        bigint id PK
        bigint document_id FK
        int position
        text content
        vector embedding "768 numbers"
    }
```

- Each SOP is one document, and each of its `##` sections is one chunk.
- An embedding is a list of numbers that represents a text's meaning. Search compares embeddings to find the closest sections.
- Importing an SOP again replaces its chunks. SOPs whose files were removed from the folder are archived.
- Embeddings from different models can't be compared, so changing the model means importing every SOP again. A model with a different embedding size also needs a new migration.

## Database users

| User             | Used by           | Can do                                                                |
| ---------------- | ----------------- | --------------------------------------------------------------------- |
| `POSTGRES_USER`  | Java backend      | Owns the database and runs the migrations                             |
| `ordertriage_ai` | Python AI service | Read and change data in the `ai` tables, with no access to `business` |

PostgreSQL enforces this, so a mistake in the AI service can't expose or change orders.
