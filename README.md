# Engineering Growth Academy

A personal, AI-assisted engineering academy that takes a mid-level Java/Spring Boot engineer to strong
Senior level (and toward Tech Lead) in 12 months at 1 hour/day, focused on system design. Web app on
Vercel + Supabase (ADR-0011).

**Status:** Login and settings (Supabase), 12-month system-design syllabus as code, roadmap and lesson pages done. Lessons written so far are in [curriculum/lessons/m01/w01](curriculum/lessons/m01/w01); format:
[docs/curriculum/LESSON_FORMAT.md](docs/curriculum/LESSON_FORMAT.md). Design: [docs/00_DESIGN_REVIEW.md](docs/00_DESIGN_REVIEW.md).

| Area | Document |
|---|---|
| Product | [PRD](docs/product/PRD.md) · [Requirements](docs/product/REQUIREMENTS.md) · [User flows](docs/product/USER_FLOWS.md) · [MVP acceptance](docs/product/ACCEPTANCE_CRITERIA.md) |
| Architecture | [Architecture](docs/architecture/ARCHITECTURE.md) · [System design](docs/architecture/SYSTEM_DESIGN.md) · [Database](docs/architecture/DATABASE_DESIGN.md) · [API](docs/architecture/API_SPECIFICATION.md) · [AI](docs/architecture/AI_INTEGRATION_DESIGN.md) · [Adaptive learning](docs/architecture/ADAPTIVE_LEARNING_DESIGN.md) · [Telegram](docs/architecture/TELEGRAM_INTEGRATION_DESIGN.md) · [Security](docs/architecture/SECURITY_DESIGN.md) · [ADRs](docs/adr/) |
| Curriculum | [12-month roadmap (Persian)](docs/curriculum/ROADMAP_12_MONTHS.md) |
| Plan | [Implementation plan](docs/plan/IMPLEMENTATION_PLAN.md) · [Dependencies & costs](docs/plan/DEPENDENCIES_AND_COSTS.md) |

## Run it

**Online (free, no server, no card):** Vercel + Supabase, step by step from a phone: [docs/DEPLOY.md](docs/DEPLOY.md).
Decision: [ADR-0011](docs/adr/0011-vercel-supabase.md).

**Development:** Node 24 (≥ 22.18).

```bash
cd frontend && npm ci
npm run curriculum:check   # validate curriculum + lessons
npm test && npm run lint
VITE_SUPABASE_URL=... VITE_SUPABASE_PUBLISHABLE_KEY=... npm run dev
```

Database schema and Row Level Security: [supabase/schema.sql](supabase/schema.sql); RLS test (Docker):
`supabase/test/run.sh`.

**Cost:** $0 (free tiers). The app makes no paid API calls (ADR-0009).
