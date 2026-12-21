# OrderTriage

**Find out why orders are stuck, and fix them with approval.**

OrderTriage is a multi-tenant web app for operations teams. An AI agent investigates delayed orders using live order and inventory data and the company's procedures, then recommends a fix. A person approves every change, and the backend checks it again before carrying it out.

> **Status:** In planning. Development starts December 21, 2026, and v1.0.0 is planned for April 2027.

## How it works

1. An operator asks a question, such as _"Why hasn't order ORD-10025 shipped?"_
2. The agent looks up the order and its inventory.
3. It searches the company's standard operating procedures (SOPs).
4. It explains the cause, cites the procedure it used and recommends a fix.
5. If the fix changes anything, the agent creates an approval request.
6. An approver reviews the request.
7. Once it's approved, the backend re-checks it, applies the fix and records it in the audit log.

## Planned features

- Order and inventory search for operations staff
- AI answers based on live data, with cited SOPs
- Human approval for every change to business data
- Fixes that take effect only once, even if executed twice
- Separate data for each company
- Role-based access for operators, approvers and admins
- An audit log of business changes

## Architecture

| Component        | Technology                              |
| ---------------- | --------------------------------------- |
| Frontend         | React, TypeScript, Vite, Tailwind CSS   |
| Business backend | Java 21, Spring Boot 4, Spring Security |
| AI service       | Python, FastAPI, LangGraph              |
| Data             | PostgreSQL with pgvector                |
| Background jobs  | RabbitMQ                                |
| Delivery         | Docker Compose, GitHub Actions          |

The Java backend owns all business data and rules. The Python AI service can read data through the backend's API, but it can't change orders or inventory.

## Documentation

- [Project plan](docs/PROJECT_PLAN.md): scope, requirements, architecture, business rules and milestones

Setup instructions will be added once the first service is ready.
