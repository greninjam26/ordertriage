# OrderTriage Project Plan

|                    |                                     |
| ------------------ | ----------------------------------- |
| **Status**         | Planning                            |
| **Timeline**       | December 21, 2026 to April 10, 2027 |
| **Target release** | v1.0.0                              |

## Contents

1. [Overview](#1-overview)
2. [Goals and scope](#2-goals-and-scope)
3. [Users and permissions](#3-users-and-permissions)
4. [Requirements](#4-requirements)
5. [Architecture](#5-architecture)
6. [Business rules](#6-business-rules)
7. [Security](#7-security)
8. [Milestones](#8-milestones)
9. [Testing](#9-testing)
10. [Risks](#10-risks)
11. [Release criteria](#11-release-criteria)
12. [Open decisions](#12-open-decisions)

## 1. Overview

OrderTriage is a multi-tenant web app that helps operations teams find out why orders are stuck and fix them.

### Problem

When an order is delayed, staff often have to check the order system, look up stock, find the right company procedure, decide on a fix and get it approved. These steps are spread across different tools, and the reasons behind a decision are easily lost.

### Solution

An employee asks a question in plain language, such as _"Why hasn't order ORD-10025 shipped?"_ An AI agent gathers the order and stock data, searches the company's standard operating procedures (SOPs), explains the cause and recommends a fix.

The AI cannot change business data. Any fix needs human approval, and the backend checks it again before carrying it out.

```mermaid
flowchart LR
    A[Ask about an order] --> B[Gather order and stock data]
    B --> C[Search SOPs]
    C --> D[Explain cause and recommend fix]
    D --> E{Change needed?}
    E -- No --> F[Show answer]
    E -- Yes --> G[Request approval]
    G --> H{Approved?}
    H -- No --> I[Close request]
    H -- Yes --> J[Re-check and execute]
    J --> K[Write audit log]
```

## 2. Goals and scope

### Goals

- Explain order problems using live data and cited company procedures.
- Keep people in control of every change to business data.
- Keep each company's data fully separate.
- Make every business change traceable.
- Handle failures without losing or duplicating work.

### Out of scope

- Storefront, cart, checkout, payments and refunds
- Company sign-up, subscriptions and billing
- Kafka, Kubernetes and multi-agent systems
- Integrations with live commerce platforms. The data model allows for them later.

The project uses fictional companies and sample data.

## 3. Users and permissions

Each user belongs to one company, called a tenant. Roles apply only within that tenant.

| Permission                           | Operator | Approver | Admin |
| ------------------------------------ | :------: | :------: | :---: |
| View orders and inventory            |    ✓     |    ✓     |   ✓   |
| Ask the AI agent                     |    ✓     |    ✓     |   ✓   |
| Create approval requests             |    ✓     |    ✓     |       |
| Approve, reject and execute requests |          |    ✓     |       |
| View the audit log                   |          |          |   ✓   |
| Manage the tenant's users            |          |          |   ✓   |

### Rules

- Users cannot approve or execute their own requests, even if they hold more than one role.
- Any other Approver in the same tenant can approve and execute a request.
- The person who created a pending request can cancel it.
- The AI agent acts with the permissions of the person asking. It cannot do anything that person could not do.

## 4. Requirements

**Must** items are required for v1.0.0. **Should** items follow once the main flow works. **Could** items depend on available time.

| ID  | Requirement                                                     | Priority |
| --- | --------------------------------------------------------------- | -------- |
| R1  | Users can log in, and access depends on their role              | Must     |
| R2  | Users can access only their own tenant's data                   | Must     |
| R3  | Users can search, filter and view orders and inventory          | Must     |
| R4  | The agent answers questions using order, inventory and SOP data | Must     |
| R5  | Answers cite the SOPs they rely on                              | Must     |
| R6  | The agent says so when evidence is missing or SOPs conflict     | Must     |
| R7  | The agent can request approval for a recommended fix            | Must     |
| R8  | Approvers can approve, reject and execute requests              | Must     |
| R9  | Each approved request takes effect at most once                 | Must     |
| R10 | Business changes are recorded in an audit log                   | Must     |
| R11 | Orders and approvals keep working when the AI service is down   | Must     |
| R12 | The full system starts with Docker Compose                      | Must     |
| R13 | Batch order analysis runs in the background                     | Should   |
| R14 | AI quality is measured with a repeatable test set               | Should   |
| R15 | AI calls are traced, including latency, token use and errors    | Should   |
| R16 | Admins can view the audit log in the app                        | Should   |
| R17 | Users can view their past AI conversations                      | Should   |
| R18 | Admins can manage users in the app                              | Could    |
| R19 | Admins can upload SOPs in the app                               | Could    |
| R20 | Frequent lookups are cached and API requests are rate limited   | Could    |
| R21 | Users can see fulfillment and stock shortage rates              | Could    |

## 5. Architecture

```mermaid
flowchart TB
    UI[React frontend]
    API[Java backend]
    AI[Python AI service]
    W[Python worker]
    MQ[[RabbitMQ]]
    LLM[AI model]
    subgraph DB[PostgreSQL]
        BIZ[(business schema)]
        KB[(ai schema with pgvector)]
    end

    UI -->|orders and approvals| API
    UI -->|questions| AI
    AI -->|controlled tools| API
    AI --> LLM
    AI --> KB
    API --> BIZ
    API -->|batch jobs| MQ
    MQ --> W
    W -->|reads and results| API
    W --> KB
    W --> LLM
```

| Component             | Responsibility                                                        |
| --------------------- | --------------------------------------------------------------------- |
| **React frontend**    | Order dashboard, AI chat, approval center and audit log               |
| **Java backend**      | Login, permissions, business rules, approvals, execution and auditing |
| **Python AI service** | Agent workflow, SOP search, model calls and AI evaluation             |
| **Python worker**     | Background order analysis                                             |
| **PostgreSQL**        | Business data and searchable SOP content, in separate schemas         |
| **RabbitMQ**          | Delivery of background jobs                                           |

### Technology

| Area               | Technology                                                       |
| ------------------ | ---------------------------------------------------------------- |
| Frontend           | React, TypeScript, Vite, TanStack Query, Tailwind CSS, shadcn/ui |
| Backend            | Java 21, Spring Boot 4, Spring Security, Spring Data JPA, Flyway |
| AI service         | Python, FastAPI, Pydantic, LangGraph                             |
| AI model           | Gemini, with Ollama as a local backup                            |
| Data and messaging | PostgreSQL, pgvector, RabbitMQ                                   |
| AI tracing         | Langfuse                                                         |
| Testing            | JUnit, Mockito, Testcontainers, Pytest                           |
| Delivery           | Docker Compose, GitHub Actions                                   |

### Key design decisions

| Decision                                              | Reason                                                                              |
| ----------------------------------------------------- | ----------------------------------------------------------------------------------- |
| Separate Java and Python services                     | Keeps business rules and write access away from the AI code                         |
| One PostgreSQL server with separate schemas and users | Simple to run, while the database itself blocks the AI service from business tables |
| One shared table structure with `tenant_id`           | Supports many companies without a separate schema for each                          |
| A single agent                                        | One agent with a few tools covers the workflow                                      |
| pgvector for SOP search                               | Avoids running a separate vector database                                           |
| `gemini-embedding-2` with 768 numbers per embedding   | Free, uses the same API as the chat model, and a smaller size saves space           |

### Agent tools

| Tool                      | Purpose                                      | Changes data?          |
| ------------------------- | -------------------------------------------- | ---------------------- |
| `get_order_details`       | Get an order from the Java API               | No                     |
| `get_inventory_status`    | Get stock for an order from the Java API     | No                     |
| `search_sop`              | Search the tenant's SOPs                     | No                     |
| `create_approval_request` | Ask the Java API to create a pending request | Creates a request only |

### Agent limits

The model only asks for a tool. The AI service decides whether to run it, using these limits:

- **Allowed tools only:** the agent can use the tools listed above and nothing else.
- **Checked inputs and outputs:** every tool has a fixed schema, and data that doesn't match it is rejected.
- **Step limit:** the agent stops after a set number of steps, so it can't loop forever.
- **Timeouts:** a slow tool or model call is stopped.
- **Error handling:** when a tool fails, the agent says what it couldn't check instead of guessing.
- **Trace:** each tool call is recorded with its result, time taken and any error.

## 6. Business rules

### Data model

| Area                   | Tables                                                                      |
| ---------------------- | --------------------------------------------------------------------------- |
| Tenants and users      | `tenants`, `users`, `roles`, `user_roles`                                   |
| Orders                 | `customers`, `products`, `orders`, `order_items`                            |
| Inventory              | `inventory`                                                                 |
| Approvals and auditing | `approval_requests`, `audit_logs`                                           |
| Background jobs        | `analysis_tasks`                                                            |
| AI (separate schema)   | `knowledge_documents`, `document_chunks`, `ai_conversations`, `ai_messages` |

- Every tenant-owned table has a `tenant_id`. SOPs with no tenant are shared by all tenants.
- Inventory is tracked per product and warehouse, as stock on hand and stock reserved for orders.
- Orders record their `source` and `external_order_id`, so orders from another system can be imported later without duplicates.
- SOPs are either active or archived. Search uses only active SOPs.

### Order statuses

Orders move through their normal statuses in the sample data. OrderTriage changes an order only through one of the [supported actions](#supported-actions), after approval.

```mermaid
stateDiagram-v2
    [*] --> CREATED
    CREATED --> PAID
    CREATED --> CANCELLED
    PAID --> PROCESSING
    PAID --> ON_HOLD
    PAID --> CANCELLED
    PROCESSING --> SHIPPED
    PROCESSING --> ON_HOLD
    PROCESSING --> CANCELLED
    ON_HOLD --> PROCESSING
    ON_HOLD --> CANCELLED
    SHIPPED --> DELIVERED
    DELIVERED --> [*]
    CANCELLED --> [*]
```

### Business metrics

These follow once the main flow works. The Java backend calculates the numbers, and the AI only explains them.

| Metric              | Calculation                                                                                                 |
| ------------------- | ----------------------------------------------------------------------------------------------------------- |
| Fulfillment rate    | `SHIPPED` and `DELIVERED` orders, divided by all orders except `CREATED` and `CANCELLED`                    |
| Stock shortage rate | Open orders with an unreserved item that no warehouse has enough free stock for, divided by all open orders |

Open orders are `PAID`, `PROCESSING` or `ON_HOLD`. On-time delivery isn't included, because orders don't store promised or actual delivery dates.

### Approval statuses

A request expires if it is not approved or executed within a set time.

```mermaid
stateDiagram-v2
    [*] --> PENDING
    PENDING --> APPROVED
    PENDING --> REJECTED
    PENDING --> EXPIRED
    PENDING --> CANCELLED
    APPROVED --> EXECUTING
    APPROVED --> EXPIRED
    EXECUTING --> EXECUTED
    EXECUTING --> FAILED
    REJECTED --> [*]
    EXPIRED --> [*]
    CANCELLED --> [*]
    EXECUTED --> [*]
    FAILED --> [*]
```

### Supported actions

| Action                 | Conditions                              | Result                                            | Priority |
| ---------------------- | --------------------------------------- | ------------------------------------------------- | -------- |
| `RELEASE_HOLD`         | Order is on hold and stock is available | Order moves to `PROCESSING`                       | Must     |
| `CANCEL_ORDER`         | Order has not shipped                   | Order is cancelled and reserved stock is released | Must     |
| `REALLOCATE_INVENTORY` | Another warehouse has enough free stock | The reservation moves to that warehouse           | Should   |

Cancelling an order does not issue a refund.

### Execution

1. The backend checks the user's role and tenant, then the approval and order statuses.
2. It claims the request with a single conditional update, so only one attempt can succeed.
3. The claim, business change, final status and audit entry are saved in one transaction.
4. If anything fails, the whole transaction is rolled back. The failure is then recorded separately.

### Audit log

The audit log records who did what, when, in which tenant and with what result. It covers:

- Sign-ins and failed sign-ins
- Approval requests being created, approved, rejected, cancelled or expired
- Executions, whether they succeed or fail
- Changes to orders and inventory
- Changes to users and roles

Audit entries cannot be edited or deleted through the app.

### Sample data

The project uses two fictional companies: a trading card store and a sneaker shop. The data includes:

- Orders delayed by low stock, missing payment and a hold
- An order with a missing inventory record
- Two SOPs that conflict
- A problem that no SOP covers
- The same order number in both companies, to test tenant separation

## 7. Security

| Risk                                    | Protection                                                                                      |
| --------------------------------------- | ----------------------------------------------------------------------------------------------- |
| One tenant accessing another's data     | The tenant comes from the verified login, and every query is limited to it                      |
| The AI making unauthorized changes      | The agent has no tool that changes orders or inventory, and no database access to business data |
| Prompt injection in questions or SOPs   | Permissions are enforced by the backend, not by the prompt                                      |
| Stolen or forged login tokens           | Short-lived tokens, signed by the backend and verified by each service                          |
| Misuse of internal APIs                 | Service credentials, plus the user's token when acting for a user                               |
| Leaked passwords                        | Passwords are stored as BCrypt hashes                                                           |
| Leaked keys                             | Secrets stay out of the repository, with GitHub secret scanning enabled                         |
| Sensitive data sent to outside services | Only fictional sample data is used. The model can run locally, and Langfuse is optional         |

## 8. Milestones

| Milestone                 | Target       | Outcome                                         |
| ------------------------- | ------------ | ----------------------------------------------- |
| **M1: Business backend**  | Jan 6, 2027  | Secure, multi-tenant order and inventory API    |
| **M2: AI service**        | Feb 6, 2027  | Answers based on live order data and cited SOPs |
| **M3: Approval workflow** | Mar 6, 2027  | Main flow works from question to executed fix   |
| **M4: v1.0.0**            | Apr 10, 2027 | Complete, tested and documented release         |

### M1: Business backend

- [x] Spring Boot project, PostgreSQL and database migrations
- [x] [Sample data](#sample-data) for two fictional companies
- [x] Order and inventory APIs with search, filters and pagination
- [x] Login, roles and tenant separation
- [x] Order status rules and audit logging
- [x] Automated tests in GitHub Actions and API documentation

**Done when:** users can log in and view only their own tenant's orders, and automated tests confirm it.

### M2: AI service

- [x] FastAPI service with token verification
- [x] Model access with timeouts, retries and structured output
- [x] Model calls recorded in Langfuse
- [x] SOP import and search, filtered by tenant
- [x] Citations, and clear responses when evidence is missing
- [ ] Order and inventory lookups through the Java API
- [ ] First version of the AI test set, with 20 questions

**Done when:** the service answers a question about a sample order using its live data and the correct SOP.

### M3: Approval workflow

- [ ] LangGraph agent with its four tools and [limits](#agent-limits)
- [ ] 5 to 10 agent questions added to the AI test set
- [ ] Approval APIs and status rules
- [ ] Safe execution of `RELEASE_HOLD` and `CANCEL_ORDER`
- [ ] Basic frontend for orders, chat and approvals

**Done when:** the main flow works in the browser, and simultaneous execution attempts apply a fix only once.

### M4: v1.0.0

- [ ] Complete order dashboard, AI chat and approval center
- [ ] Audit log page and chat history
- [ ] Background batch analysis with RabbitMQ
- [ ] Full Docker Compose setup
- [ ] Security and failure testing
- [ ] Setup guide, architecture documentation and demo video

**Done when:** the [release criteria](#11-release-criteria) are met.

## 9. Testing

| Type              | Covers                                                          |
| ----------------- | --------------------------------------------------------------- |
| **Unit**          | Status changes, business rules and agent routing                |
| **Integration**   | APIs and queries against a real PostgreSQL database             |
| **Security**      | Tenant separation, roles, invalid tokens and prompt injection   |
| **Concurrency**   | Simultaneous execution of the same approval                     |
| **Failure**       | AI service outages, model timeouts and crashed background jobs  |
| **AI evaluation** | Tool use, SOP search, citations, multi-step questions, refusals |
| **End to end**    | The main flow from question to audit log                        |

Unit and integration tests run on every pull request. AI evaluation runs separately, because it depends on an external model and results can vary.

The AI test set runs again after every important change to the prompts, model, search or tools. Each run saves the share of correct answers, citations and tool calls, plus response time and token use, so versions can be compared.

## 10. Risks

| Risk                                                | Response                                                                     |
| --------------------------------------------------- | ---------------------------------------------------------------------------- |
| The scope is too large for the timeline             | Finish Must items first, then cut Could items, then Should items             |
| The AI gives wrong or unsupported answers           | Require citations, test against a fixed question set and keep human approval |
| Model limits, pricing or availability change        | Keep model calls behind one module so the provider can be replaced           |
| Services become hard to integrate                   | Connect a basic frontend during M3 instead of waiting for M4                 |
| Sample data makes the system look better than it is | Include missing records, conflicting SOPs and problems no SOP covers         |

## 11. Release criteria

Version 1.0.0 is ready when:

- [ ] All Must requirements are complete.
- [ ] The main flow works from login to audit log.
- [ ] Tests confirm that tenants cannot access each other's data.
- [ ] The AI service's database user cannot access business tables.
- [ ] Simultaneous execution attempts apply a fix only once.
- [ ] A failed execution leaves business data unchanged and records the reason.
- [ ] Orders and approvals keep working when the AI service is down.
- [ ] The setup guide works on a fresh copy of the repository.
- [ ] Known limitations are documented.

Any Should item that is not finished will be listed as future work.

## 12. Open decisions

| Decision                      | Needed by     |
| ----------------------------- | ------------- |
| How long approvals stay valid | Start of M3   |
| Project licence               | Before v1.0.0 |
