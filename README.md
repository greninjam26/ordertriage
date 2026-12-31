# OrderTriage

**Find out why orders are stuck, and fix them with approval.**

OrderTriage is a multi-tenant web app for operations teams. An AI agent investigates delayed orders using live order and inventory data and the company's procedures, then recommends a fix. A person approves every change, and the backend checks it again before carrying it out.

> **Status:** In development. The Java backend works, with login, orders, inventory and an audit log. The Python AI service can send questions to an AI model and store company procedures, but its answers don't use orders or procedures yet. v1.0.0 is planned for April 2027.

## How it will work

1. An operator asks a question, such as _"Why hasn't order ORD-10025 shipped?"_
2. The agent looks up the order and its inventory.
3. It searches the company's standard operating procedures (SOPs).
4. It explains the cause, cites the procedure it used and recommends a fix.
5. If the fix changes anything, the agent creates an approval request.
6. An approver reviews the request.
7. Once it's approved, the backend re-checks it, applies the fix and records it in the audit log.

## What works now

- Sign in with a password and a short-lived token
- Search orders by status, order number or customer
- See the items in an order and the stock in each warehouse
- Each store sees only its own data
- Only admins can see their store's users and audit log
- Sign-ins and failed sign-ins are recorded in the audit log
- The AI service accepts the backend's login tokens and rejects invalid ones
- Ask an AI model a question, with a timeout, retries and a checked answer format
- Import SOPs, shared or for one store, and store them with embeddings for search
- The AI service has its own database user, which can't read business tables
- Record each model call in Langfuse, with its time, tokens and any error (optional)

## Planned features

- AI answers based on live data, with cited SOPs
- Human approval for every change to business data
- Fixes that take effect only once, even if executed twice
- An audit log of business changes

## Architecture

| Component        | Technology                              |
| ---------------- | --------------------------------------- |
| Frontend         | React, TypeScript, Vite, Tailwind CSS   |
| Business backend | Java 21, Spring Boot 4, Spring Security |
| AI service       | Python, FastAPI, LangGraph              |
| AI model         | Gemini, or Ollama on your own computer  |
| AI tracing       | Langfuse (optional)                     |
| Data             | PostgreSQL with pgvector                |
| Background jobs  | RabbitMQ                                |
| Delivery         | Docker Compose, GitHub Actions          |

The Java backend owns all business data and rules. The Python AI service can read data through the backend's API, but it can't change orders or inventory.

The backend signs login tokens with a private key. The AI service has only the public key, so it can check tokens but can't create them.

## Documentation

- [Project plan](docs/PROJECT_PLAN.md): scope, requirements, architecture, business rules and milestones
- [Database](docs/DATABASE.md): tables and how they are connected

## Run it locally

You need Java 21, Docker, OpenSSL and [uv](https://docs.astral.sh/uv/), which installs Python for you. These commands are for macOS and Linux.

**1. Create your settings file**

```bash
cp .env.example .env
```

In `.env`, change `POSTGRES_PASSWORD`. Then create a key for signing login tokens and paste it after `JWT_PRIVATE_KEY=`:

```bash
openssl genpkey -algorithm RSA -pkeyopt rsa_keygen_bits:2048 | grep -v -- '-----' | tr -d '\n'
```

Create a password for the AI service's database user and paste it after `AI_DB_PASSWORD=`:

```bash
openssl rand -hex 24
```

The backend creates that user the first time it starts, so changing this password later doesn't change it in the database.

**2. Start the database**

```bash
docker compose up -d --wait
```

**3. Start the backend**, which also creates the tables

```bash
cd backend-java
./mvnw spring-boot:run
```

**4. Load the sample data** once, from the main folder in a second terminal

```bash
docker compose exec -T postgres sh -c 'psql -U "$POSTGRES_USER" -d "$POSTGRES_DB"' < database/sample-data.sql
docker compose exec -T postgres sh -c 'psql -U "$POSTGRES_USER" -d "$POSTGRES_DB"' < database/sample-users.sql
```

**5. Try the backend** at <http://localhost:8080/swagger-ui.html>

Sign in with `POST /api/auth/login`, then paste the token into **Authorize**. Every demo user's password is `123`:

| Email                   | Store        | Role     |
| ----------------------- | ------------ | -------- |
| `olivia@cards.example`  | Card Store   | Operator |
| `alex@cards.example`    | Card Store   | Approver |
| `ada@cards.example`     | Card Store   | Admin    |
| `omar@sneakers.example` | Sneaker Shop | Operator |
| `anna@sneakers.example` | Sneaker Shop | Approver |

**6. Create the AI service's settings file**, from the main folder

```bash
cp ai-python/.env.example ai-python/.env
```

Work out the public key from your private key, and paste it after `JWT_PUBLIC_KEY=`. If you change the private key, do this again:

```bash
grep '^JWT_PRIVATE_KEY=' .env | cut -d= -f2- | base64 -d | openssl pkey -inform DER -pubout | grep -v -- '-----' | tr -d '\n'
```

Copy the `AI_DB_PASSWORD` value from the main `.env` into `ai-python/.env`.

Then create a free key in [Google AI Studio](https://aistudio.google.com/apikey) and paste it after `LLM_API_KEY=`. You don't need to turn on billing. Google may use what you send on the free tier to improve its products, so only use made-up data.

<details>
<summary>Use a local Ollama model instead</summary>

This needs no key and works offline. Install [Ollama](https://ollama.com), run `ollama pull qwen2.5:7b`, and use these settings in `ai-python/.env`:

```text
LLM_API_KEY=ollama
LLM_BASE_URL=http://localhost:11434/v1/
LLM_MODEL=qwen2.5:7b
LLM_TIMEOUT_SECONDS=90
```

This covers chat only. Importing SOPs uses a Gemini embedding model, so step 7 needs the Gemini settings.

</details>

<details>
<summary>Record model calls in Langfuse (optional)</summary>

Without these keys, nothing is sent to Langfuse. The app also works without it.

1. Create a free account and a project at [langfuse.com](https://langfuse.com).
2. Create an API key with the **Application** permission.
3. Paste the keys after `LANGFUSE_PUBLIC_KEY=` and `LANGFUSE_SECRET_KEY=` in `ai-python/.env`.
4. If your project isn't in the US region, also add its address, such as `LANGFUSE_BASE_URL=https://cloud.langfuse.com` for the EU.

Langfuse stores the full questions and answers, so only use made-up data.

</details>

**7. Import the sample SOPs**, from the main folder. First, find each store's ID:

```bash
docker compose exec -T postgres sh -c 'psql -U "$POSTGRES_USER" -d "$POSTGRES_DB" -c "SELECT id, name FROM business.tenants"'
```

Then import the shared SOPs and each store's own. If your IDs aren't 1 and 2, change them here:

```bash
cd ai-python
uv run python -m app.import_sops sample-sops/shared --shared
uv run python -m app.import_sops sample-sops/card-store --tenant-id 1
uv run python -m app.import_sops sample-sops/sneaker-shop --tenant-id 2
```

If you change an SOP, import its folder again. SOPs whose files were removed are archived.

**8. Start the AI service**, from the `ai-python` folder

```bash
uv run uvicorn app.main:app --reload --port 8000
```

Open <http://localhost:8000/docs>, paste the token from step 5 into **Authorize** and ask something with `POST /ai/chat`. `GET /ai/me` shows who is signed in.

## Run the tests

Run each command from the main folder.

**Backend:** Docker must be running. The tests create their own database, so they don't touch your local data.

```bash
(cd backend-java && ./mvnw test)
```

**AI service:** Docker must be running here too. The tests create their own database and keys and use a fake model, so they're free and don't need a settings file.

```bash
(cd ai-python && uv run pytest)
```
