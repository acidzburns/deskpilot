# DeskPilot

An **IT helpdesk with AI triage**. Staff raise support tickets, and DeskPilot automatically sorts each one into a **category**, sets a **priority** and drafts a **first reply** for the IT agent. Agents work through a queue, reply to requesters and track everything on a dashboard.

![Ticket detail with AI suggestion](docs/ticket-detail.png)

| Dashboard | Ticket queue |
|---|---|
| ![Dashboard](docs/dashboard.png) | ![Ticket queue](docs/ticket-queue.png) |

## Features

- **AI triage** on every new ticket: category, priority, a one-line summary and a suggested reply
  - **Pluggable provider**: a built-in rule-based engine (free, no API key), or any **OpenAI-compatible API** (OpenAI, Google Gemini, Groq, Ollama)
  - **Never blocks users**: if the AI is down or returns bad data, DeskPilot falls back to the rules and says so
  - Agents can **use the draft as a reply** in one click, edit it, or **run the AI again**
- **Ticket lifecycle** enforced in the domain model: `OPEN → IN_PROGRESS → RESOLVED → CLOSED`, with reopen. Invalid moves are refused with `409 Conflict`
- **Three roles** with JWT login:
  - **Requester**: raises tickets, sees only their own, replies, closes resolved tickets
  - **Agent / Admin**: sees the whole queue, assigns, changes status, priority and category
- **Queue filters**: status, priority, category, "assigned to me" and title search
- **Dashboard**: open, unassigned, in-progress and urgent counts, plus open tickets by category and priority
- **Interactive API docs** (Swagger UI) at `/swagger-ui.html`

## Tech stack

| Area | Technology |
|---|---|
| API | **Java 21**, **Spring Boot 3.5** (Web, Data JPA, Security, Validation) |
| Database | **PostgreSQL** (H2 in tests) |
| Auth | JWT bearer tokens (jjwt), BCrypt password hashing, role-based access |
| AI | Pluggable `TriageService`: rule-based engine or OpenAI-compatible chat completions via Spring `RestClient` |
| Frontend | **React 19 + TypeScript**, Vite, Tailwind CSS, React Router |
| Tests | **JUnit 5**, MockMvc, AssertJ (API); **Vitest** + Testing Library (frontend) |
| DevOps | **Docker** + Docker Compose, **GitHub Actions** CI |

## Architecture

```mermaid
flowchart LR
    UI[React app] -- JSON + JWT --> C[Controllers]
    C --> S[TicketService]
    S --> D[Domain model<br/>Ticket rules]
    S --> R[(PostgreSQL<br/>via JPA)]
    S --> T{TriageService}
    T --> M[Rule-based engine]
    T --> L[OpenAI-compatible LLM]
    L -. on failure .-> M
```

- **Domain** (`domain/`): `Ticket` protects its own rules. Status only changes through `changeStatus()`, which refuses invalid moves; tickets can only be assigned to agents.
- **AI** (`ai/`): `TriageService` is an interface with two implementations, chosen by configuration in `AiConfig`. The LLM version asks for strict JSON, validates it and falls back to the rules if anything goes wrong.
- **Security** (`security/`): a JWT filter puts the logged-in user into Spring Security; requesters can only see their own tickets (other ids return `404`, so ticket ids cannot be guessed).
- **Errors**: business errors become clean RFC 7807 problem details (`400`, `401`, `403`, `404`, `409`).

## Run it

### Option 1: Docker (easiest)

Needs [Docker Desktop](https://www.docker.com/products/docker-desktop/).

```bash
cp .env.example .env      # optional: add an AI API key here
docker compose up --build
```

Open **http://localhost:3000** and click a demo account.

### Option 2: Run each part yourself

Needs **Java 21**, **Maven**, **Node.js 22+** and **PostgreSQL**.

```bash
# 1. Create the database
createdb deskpilot

# 2. Start the API (port 8080). Set DB_USERNAME / DB_PASSWORD if yours differ from postgres/postgres.
cd api
mvn spring-boot:run

# 3. In a second terminal, start the frontend (port 5173)
cd web
npm install
npm run dev
```

Open **http://localhost:5173**. The API docs are at **http://localhost:8080/swagger-ui.html**.

### Demo accounts

Created automatically on first start:

| Role | Email | Password |
|---|---|---|
| Requester | user@deskpilot.dev | User@12345 |
| Agent | agent@deskpilot.dev | Agent@12345 |
| Admin | admin@deskpilot.dev | Admin@12345 |

## Use a real AI model

By default DeskPilot uses the free rule-based engine. To use a real model, set these environment variables (or put them in `.env` for Docker):

```bash
DESKPILOT_AI_PROVIDER=openai
DESKPILOT_AI_BASE_URL=https://generativelanguage.googleapis.com/v1beta/openai   # Google Gemini
DESKPILOT_AI_MODEL=gemini-2.5-flash
DESKPILOT_AI_API_KEY=your-key
```

Any OpenAI-compatible API works: change the base URL and model, for example `https://api.openai.com/v1` with `gpt-4o-mini`. Keep API keys in `.env` or environment variables only; `.env` is git-ignored.

## Tests

```bash
cd api && mvn test        # API: domain rules, triage engine, LLM parsing/fallback, full HTTP flows
cd web && npm test        # frontend: login, AI panel, formatting
```

API tests run against an in-memory H2 database, so no PostgreSQL server is needed.

## API overview

| Method | Path | Who | What |
|---|---|---|---|
| `POST` | `/api/auth/register` | anyone | Create a requester account |
| `POST` | `/api/auth/login` | anyone | Get a JWT |
| `GET` | `/api/tickets` | all | List tickets (requesters see their own) with filters |
| `POST` | `/api/tickets` | all | Create a ticket (AI triage runs automatically) |
| `GET` | `/api/tickets/{id}` | all | Ticket detail, comments and (for staff) the AI suggestion |
| `PATCH` | `/api/tickets/{id}` | staff | Change status, priority, category or assignee |
| `POST` | `/api/tickets/{id}/comments` | all | Reply on a ticket |
| `POST` | `/api/tickets/{id}/close` | requester | Close a resolved ticket |
| `POST` | `/api/tickets/{id}/retriage` | staff | Run the AI again |
| `GET` | `/api/dashboard` | staff | Ticket counts |

## Roadmap

- [x] Ticket API with lifecycle rules, JWT roles and tests
- [x] Pluggable AI triage with fallback
- [x] React frontend and dashboard
- [ ] Knowledge base articles the AI uses to answer (RAG)
- [ ] Email notifications when a ticket changes
- [ ] SLA timers and overdue alerts
- [ ] Deploy to the cloud
