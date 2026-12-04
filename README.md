# Engineering Growth Academy

A personal, AI-assisted engineering academy that takes a mid-level Java/Spring Boot engineer to strong
Senior level (and toward Tech Lead) in 12 months at 1 hour/day. Web app (primary) + Telegram bot
(secondary), one backend and one learner record.

**Status:** M0 (foundation), M1 (login, sessions, CSRF, rate limit, audit log, settings) and M2 (12-month
syllabus as code, versioned import, roadmap page) and M3 infrastructure (validated lessons, lesson page in the app)
done. Lessons written so far are in [curriculum/lessons/m01/w01](curriculum/lessons/m01/w01); format:
[docs/curriculum/LESSON_FORMAT.md](docs/curriculum/LESSON_FORMAT.md). Design: [docs/00_DESIGN_REVIEW.md](docs/00_DESIGN_REVIEW.md).

| Area | Document |
|---|---|
| Product | [PRD](docs/product/PRD.md) · [Requirements](docs/product/REQUIREMENTS.md) · [User flows](docs/product/USER_FLOWS.md) · [MVP acceptance](docs/product/ACCEPTANCE_CRITERIA.md) |
| Architecture | [Architecture](docs/architecture/ARCHITECTURE.md) · [System design](docs/architecture/SYSTEM_DESIGN.md) · [Database](docs/architecture/DATABASE_DESIGN.md) · [API](docs/architecture/API_SPECIFICATION.md) · [AI](docs/architecture/AI_INTEGRATION_DESIGN.md) · [Adaptive learning](docs/architecture/ADAPTIVE_LEARNING_DESIGN.md) · [Telegram](docs/architecture/TELEGRAM_INTEGRATION_DESIGN.md) · [Security](docs/architecture/SECURITY_DESIGN.md) · [ADRs](docs/adr/) |
| Curriculum | [12-month roadmap (Persian)](docs/curriculum/ROADMAP_12_MONTHS.md) |
| Plan | [Implementation plan](docs/plan/IMPLEMENTATION_PLAN.md) · [Dependencies & costs](docs/plan/DEPENDENCIES_AND_COSTS.md) |

## Run it

**Free server, step by step:** [docs/DEPLOY.md](docs/DEPLOY.md) (Oracle Cloud Always Free + `deploy/install.sh`, HTTPS included).

**Server (Docker Compose, PostgreSQL + app):**

```bash
cp deploy/.env.example deploy/.env   # set DB_PASSWORD, EGA_ADMIN_EMAIL, EGA_ADMIN_INITIAL_PASSWORD
docker compose -f deploy/docker-compose.yml --env-file deploy/.env up -d --build
```

Open http://localhost:8080 and log in with the admin email and initial password; you must change the password
at first login. Then remove the two `EGA_ADMIN_*` lines from `.env`. The session cookie is `Secure` by default
(HTTPS only; browsers allow it on `localhost`). The port is bound to localhost only; use a TLS reverse proxy
for remote access.

**Development:**

- Backend: Java 25 + Docker (tests use Testcontainers). `cd backend && mvn verify`.
  Run locally with `DB_URL`, `DB_USER`, `DB_PASSWORD` set: `mvn spring-boot:run`.
- Frontend: Node 24. `cd frontend && npm ci && npm run dev` (proxies `/api` to :8080). `npm test`, `npm run build`.

**Cost:** the app makes no paid API calls (`EGA_AI_PROVIDER=none`, ADR-0009).
