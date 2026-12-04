# Architecture

> **Note (2026-12-04, ADR-0011):** the running system is now a static app on Vercel + Supabase. Parts of this
> document that describe the Spring Boot server describe the earlier design, kept for reference.

## 1. Style
**Modular monolith** (one Spring Boot deployable, one PostgreSQL database) with module boundaries enforced by
Spring Modulith tests, hexagonal ports/adapters for external systems (LLM, Telegram, RSS). See ADR-0001.

Why: one developer, one user, strongly related data (every feature reads the learner record), and a need for
transactional consistency between progress, evidence and notifications. Microservices would add network
failure modes and ops cost with no benefit. Module boundaries keep the option to extract e.g. `radar` or
`telegram` later.

## 2. C4 — Level 1: System Context
```mermaid
C4Context
  title Engineering Growth Academy — System Context
  Person(learner, "Learner", "Senior-track engineer, studies 1h/day")
  System(ega, "Engineering Growth Academy", "Web app + Telegram bot on one backend")
  System_Ext(llm, "LLM Provider", "Anthropic Claude API (configurable)")
  System_Ext(tg, "Telegram Bot API", "api.telegram.org")
  System_Ext(rss, "Engineering sources", "RSS/Atom feeds of allowlisted blogs/docs")
  Rel(learner, ega, "Studies, practices, chats", "HTTPS")
  Rel(learner, tg, "Receives notices, short quizzes, mentor")
  Rel(ega, llm, "Mentor, grading, lesson generation, summaries", "HTTPS")
  Rel(ega, tg, "sendMessage / getUpdates or webhook", "HTTPS")
  Rel(ega, rss, "Fetch feeds", "HTTPS")
```

## 3. C4 — Level 2: Containers
```mermaid
C4Container
  title Containers
  Person(learner, "Learner")
  System_Boundary(ega, "Engineering Growth Academy") {
    Container(spa, "Web SPA", "React, TypeScript, Vite, Mantine", "RTL learning workspace")
    Container(api, "Backend", "Java 25, Spring Boot", "REST + SSE, scheduler, modules")
    ContainerDb(db, "PostgreSQL 17", "Relational", "All state: users, curriculum, evidence, chats, outbox")
    Container(cli, "Content tools", "Spring Boot CLI profile", "Curriculum import, lesson generation & validation")
  }
  System_Ext(llm, "LLM API")
  System_Ext(tg, "Telegram Bot API")
  Rel(learner, spa, "HTTPS")
  Rel(spa, api, "JSON/REST, SSE", "same origin, session cookie")
  Rel(api, db, "JDBC")
  Rel(cli, db, "JDBC")
  Rel(api, llm, "HTTPS")
  Rel(cli, llm, "HTTPS (batch)")
  Rel(api, tg, "HTTPS")
```
The SPA is built and served as static files by the backend (or by Nginx in compose) on the **same origin**,
which keeps cookies simple and avoids CORS. Redis is intentionally absent from the MVP (ADR-0003).

## 4. C4 — Level 3: Backend modules
```mermaid
flowchart LR
  subgraph Core
    identity
    curriculum
    learning
    assessment
    competency
    review[review / spaced repetition]
  end
  subgraph Intelligence
    ai[ai - LlmGateway port]
    mentor
    labs[labs - system design + architecture]
  end
  subgraph Delivery
    notification
    telegram
    radar
  end
  analytics
  projects
  shared[shared kernel: ids, time, events, errors]

  learning --> curriculum
  assessment --> curriculum
  competency -->|listens to EvidenceRecorded| assessment
  review --> competency
  mentor --> ai
  mentor -->|read models| learning & competency & curriculum
  labs --> ai
  labs --> competency
  notification -->|listens to events, schedules| learning
  telegram -->|implements NotificationChannel| notification
  telegram --> mentor
  radar --> ai
  analytics -->|read-only| learning & competency & assessment
```

| Module | Owns | Publishes events |
|---|---|---|
| `identity` | users, credentials, sessions, preferences, audit log | `UserRegistered` |
| `curriculum` | program/phase/week/session/lesson/sections, references, lesson status, import | `CurriculumImported`, `LessonPublished` |
| `learning` | learning sessions, step progress, time tracking, journal, "today" calculation | `SessionStarted`, `SessionCompleted` |
| `assessment` | quizzes, questions, attempts, grading (deterministic + LLM), exams | `EvidenceRecorded` |
| `competency` | domains, topics, evidence, scores, gaps, recommendations | `CompetencyChanged`, `GapDetected` |
| `review` | flashcards, FSRS state, review log, queue | `ReviewDue` |
| `ai` | `LlmGateway` port, provider adapters, usage/cost ledger, budgets, prompt templates | — |
| `mentor` | conversations, messages, context builder, review/interview modes | — |
| `labs` | system-design and architecture sessions (state machines), rubrics, reference solutions, ADR docs | `EvidenceRecorded` |
| `projects` | projects, milestones, submissions, checklists | `EvidenceRecorded` |
| `radar` | sources, articles, dedupe, scoring, summaries | `MustReadArticle` |
| `notification` | notification intents, preferences, scheduling, outbox, delivery log (channel-agnostic) | — |
| `telegram` | bot adapter (polling/webhook), account linking, commands, `NotificationChannel` impl | — |
| `analytics` | read models, monthly reports | — |

Rules: modules talk via public APIs (`*.api` packages) or domain events (Spring Modulith event publication
registry = transactional outbox for in-process events). No module reads another module's tables.

## 5. Inside a module (hexagonal-lite)
```
com.ega.<module>
  api/            public interfaces + DTOs other modules may use
  domain/         entities, value objects, domain services (no Spring web)
  application/    use cases, transactions
  infrastructure/ JPA repositories, external adapters
  web/            REST controllers
```
Full hexagonal layering is applied where there is real external variability (`ai`, `telegram`, `radar`);
simpler CRUD modules use a lighter layering. (Teaching point: *don't use Hexagonal everywhere*.)

## 6. Cross-cutting
- **Time**: everything stored in UTC (`timestamptz`); "local day" computed from user timezone via `java.time`; a `Clock` bean injected everywhere (testable).
- **Scheduling**: Spring `@Scheduled` tick every minute → finds due notification intents via SQL; ShedLock (JDBC) guards against double execution if ever >1 instance.
- **Background work**: DB-backed job table + `SELECT … FOR UPDATE SKIP LOCKED` worker (LLM grading queue, radar fetch, report generation).
- **Errors**: RFC 9457 Problem Details for all API errors.
- **Config**: Spring profiles `local`, `test`, `prod`; all secrets via env.
- **Observability**: JSON logs (logback), correlation id per request, Micrometer + Actuator (`/actuator/health`, `/actuator/prometheus` protected).
- **Virtual threads** enabled for request handling and LLM/Telegram I/O (Java 25).

## 7. Frontend architecture
React 19 + TypeScript + Vite; Mantine (built-in RTL + dark mode) ; React Router; TanStack Query (server state);
react-markdown + Shiki (code) + Mermaid (diagrams); Vazirmatn + JetBrains Mono (OFL) self-hosted;
SSE for mentor streaming; OpenAPI-generated TypeScript client from the backend spec.
Pages = spec §13 sections. Lesson renderer is a component tree from structured lesson JSON (not raw HTML →
no XSS from generated content).

## 8. Deployment
- **Local**: `docker compose up` → `db`, `app` (backend serving SPA). Telegram in polling mode.
- **Prod (proposed)**: same compose on one small VPS behind Caddy (automatic TLS) → Telegram webhook mode; nightly `pg_dump` to off-box storage.
- Kubernetes is *not* used for the platform itself (overkill); it is used in the learner's Month 8 project.

See SYSTEM_DESIGN.md for capacity, failure modes and data flows.
