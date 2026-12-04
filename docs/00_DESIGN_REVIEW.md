# Engineering Growth Academy — Design Review (for approval)

Status: **Owner answers received 2026-12-04 (see §6). ADR-0009 changes the AI approach: $0 runtime LLM cost.**
Date: 2026-12-04

This is the entry point for review. Each section links to the detailed document.

| # | Task from the master prompt | Where |
|---|---|---|
| 1 | Analyze the specification | §1 below, [PRD](product/PRD.md), [REQUIREMENTS](product/REQUIREMENTS.md) |
| 2 | Architectural risks and missing requirements | §2, §3 below |
| 3 | Application architecture | [ARCHITECTURE](architecture/ARCHITECTURE.md), [SYSTEM_DESIGN](architecture/SYSTEM_DESIGN.md) |
| 4 | Database schema | [DATABASE_DESIGN](architecture/DATABASE_DESIGN.md) |
| 5 | AI learning architecture | [AI_INTEGRATION_DESIGN](architecture/AI_INTEGRATION_DESIGN.md) |
| 6 | Adaptive learning engine | [ADAPTIVE_LEARNING_DESIGN](architecture/ADAPTIVE_LEARNING_DESIGN.md) |
| 7 | 12-month roadmap | [ROADMAP_12_MONTHS](curriculum/ROADMAP_12_MONTHS.md) (Persian) |
| 8 | Implementation milestones + estimates | [IMPLEMENTATION_PLAN](plan/IMPLEMENTATION_PLAN.md) |
| 9 | Technical dependencies, external services, costs | [DEPENDENCIES_AND_COSTS](plan/DEPENDENCIES_AND_COSTS.md) |
| 10 | Telegram integration | [TELEGRAM_INTEGRATION_DESIGN](architecture/TELEGRAM_INTEGRATION_DESIGN.md) |
| 11 | MVP acceptance criteria | [ACCEPTANCE_CRITERIA](product/ACCEPTANCE_CRITERIA.md) |
| — | Also | [USER_FLOWS](product/USER_FLOWS.md), [API_SPECIFICATION](architecture/API_SPECIFICATION.md), [SECURITY_DESIGN](architecture/SECURITY_DESIGN.md), [ADRs](adr/) |

---

## 1. Specification analysis — what this product really is

Stripped down, the product is three engines around one learner record:

1. **Content engine** — a versioned, validated curriculum (≈312 lesson sessions + reviews) that is mostly
   produced *ahead of time*, not generated live. Quality > quantity.
2. **Evidence engine** — every quiz answer, exercise, design-lab step and review becomes an *evidence record*.
   Competency scores are computed from evidence, never typed in or inflated.
3. **Interaction engine** — the AI Mentor and the Labs, which are *stateful, server-enforced workflows*
   (the server, not the prompt, decides when a reference solution may be revealed).

Telegram and the Radar are **delivery/ingestion adapters** around these engines. This framing drives the
modular-monolith module boundaries.

The spec is internally consistent and unusually complete. The open points below are the ones that change
architecture or cost.

## 2. Key architectural risks (and the proposed mitigation)

| # | Risk | Why it matters | Mitigation in this design |
|---|---|---|---|
| R1 | **Lesson quality at scale.** 312 deep lessons can't be hand-written, and LLM-generated lessons can contain wrong facts. The learner can't validate content they are still learning. | Core value of the product. | *Curriculum-as-code*: the syllabus (topics, objectives, prerequisites, competency mapping, reference URLs) is authored and versioned in Git. Lessons are generated **offline** in batches against that skeleton, then pass a validation pipeline (schema check, reference URL check against an allowlist, second-pass "critic" review, claim/citation check). Each lesson carries a visible status: `GENERATED` → `VALIDATED` → `REVIEWED`. Learner can flag errors in one click; flagged lessons are re-reviewed. See AI_INTEGRATION_DESIGN §5. |
| R2 | **Prompt-only rules leak.** "Don't reveal the answer" in a prompt is not enforcement. | Labs lose their value. | Lab sessions are server-side state machines. Reference solutions are stored server-side and are **never** in the mentor's context until the step that unlocks them is reached. |
| R3 | **LLM grading is noisy.** A single generous LLM grade could push competency up. | "Do not inflate scores." | Competency uses multiple evidence types with **gates** (e.g., level 3 requires a passed practical exercise; level 4 requires a design-lab score ≥ 70 and retention ≥ 2 reviews; level 5 requires a quarterly simulation). LLM grades carry a confidence and a lower weight than deterministic checks. See ADAPTIVE_LEARNING_DESIGN. |
| R4 | **Curriculum overload.** Month 6 lists ~28 topics + 15 full case studies in ~26 sessions; month 8 (DevOps) is similarly dense. 1 hour/day makes that unrealistic. | Burnout, shallow learning. | Roadmap spreads System Design across the whole year: a weekly *System Design practice session* from month 1, and 6 of the 15 case studies moved to months 7–12. Each week = 5 core sessions + 1 lab/practice session + 1 review/buffer day. |
| R5 | **System Design is priority #1 but appears in month 6.** | Mismatch with stated priorities. | Same fix as R4: estimation drills and small designs start in week 1. |
| R6 | **Telegram webhooks need a public HTTPS endpoint.** | Local-only run can't receive webhooks. | Telegram adapter supports **long polling** (local/dev, no public URL) and **webhook** (deployed), switchable by config. Platform works fully without Telegram (ADR-0006). |
| R7 | **Notification exactly-once is impossible with the Telegram API** (no idempotency key; a timeout can mean "delivered" or "not"). | Spec asks to prevent duplicates *and* retry. | DB unique key per (user, type, local date) + state machine. Retries only on failures that prove non-delivery (connect errors, 429, 5xx before response); ambiguous timeouts are *not* retried for daily notices. A documented trade-off — and a nice real case study for Month 5. |
| R8 | **LLM cost creep** (mentor chats with large context). | Paid API. | Token/cost tracking per call, monthly budget with soft/hard caps, prompt caching of the stable system prompt + curriculum context, context builder with token budgets. |
| R9 | **Radar sources**: ACM/IEEE are paywalled; some blogs have no RSS; spec forbids fabrication. | Trust. | RSS/Atom only from an allowlisted source registry; no scraping behind bot protection; metadata-only for paywalled sources; every item stores original URL + published date or "date unknown". |
| R10 | **Persian RTL + English code/terms** (bidi bugs in mixed text, code blocks). | UX quality. | RTL layout, code blocks forced LTR, `dir="auto"` for inline mixed text, Vazirmatn (OFL) + a monospace font; visual regression checks on lesson pages. |
| R11 | **Single person is both author-reviewer and learner.** | Bias in self-assessment. | Self-assessment is one low-weight signal; mentor compares it with measured evidence and flags over/under-confidence. |
| R12 | **Scope**: the full spec is many person-months. | "Working product over impressive prototype." | Strict MVP (spec §22) first; each later milestone is independently shippable. |

## 3. Missing requirements / clarification questions

Only questions not answered by the master prompt:

1. **Deployment target.** Local only (Docker Compose on your laptop) or a small server (VPS/cloud) so Telegram
   webhooks and 08:00 notifications work while your laptop is off? *Recommendation:* develop locally with
   long polling; deploy to one small VPS (~$5–10/month) at the Telegram milestone.
2. **Users.** Single user (you) or multi-user later? *Recommendation:* single-tenant deployment, but every table
   keyed by `user_id` so multi-user is possible; public registration disabled (admin bootstrap user).
3. **LLM budget.** What monthly cap is acceptable? Estimate: **~$25–40/month** for mentor + grading + radar on
   `claude-opus-5-5`, plus **~$65–125 one-time** for generating and validating all lessons (see
   DEPENDENCIES_AND_COSTS). Cheaper models can be configured per task if you want — your call.
4. **Start date & timezone.** Curriculum Day 1 date, and your default timezone (the system will not assume one).
5. **Lesson generation timing.** Generate one month ahead (recommended: lets the curriculum adapt) or all 12
   months upfront?
6. **Week structure.** OK with 6 learning days + 1 review/buffer day per week (= 312 sessions + 52 review days)?

## 4. Decisions that need your approval (ADRs)

| ADR | Decision |
|---|---|
| [0001](adr/0001-modular-monolith.md) | Modular monolith (Spring Modulith), not microservices |
| [0002](adr/0002-tech-stack.md) | Java 25 LTS, Spring Boot (latest GA, pinned at M0), PostgreSQL, Flyway; React + TypeScript + Vite + Mantine |
| [0003](adr/0003-no-redis-in-mvp.md) | No Redis in the MVP; PostgreSQL for jobs/outbox/rate-limit state; add Redis when a measured need appears |
| [0004](adr/0004-llm-provider-port.md) | Own `LlmGateway` port + Anthropic Java SDK adapter (not Spring AI) |
| [0005](adr/0005-curriculum-as-code.md) | Curriculum-as-code + offline lesson generation with validation pipeline |
| [0006](adr/0006-telegram-as-adapter.md) | Telegram as an isolated adapter module; polling and webhook modes |
| [0007](adr/0007-session-auth.md) | Server-side session auth (HttpOnly cookie + CSRF), not JWT in browser storage |
| [0008](adr/0008-evidence-based-competency.md) | Evidence-based competency model with gates + FSRS spaced repetition |
| [0009](adr/0009-zero-runtime-llm-cost.md) | **No runtime LLM calls; AI work in Claude Code sessions via the Agent Bridge API** (owner decision) |

## 5. What happens after approval

Milestone M0 (project foundation) → M1…M7 = MVP. Each milestone ends with tests green, docs updated, a short
report, and a push. Nothing is reported as done unless it ran and was verified. See IMPLEMENTATION_PLAN.

## 6. Owner answers (2026-12-04)
Quoted: "small server, only me user, I have this monthly claude I don't want to pay anything else as budget.
starting tomorroe one month ahead yes 5+1+1 is okay"

| Question | Answer | Effect |
|---|---|---|
| Deployment | Small server | VPS at milestone M14 (Telegram webhook, 24/7 notices). Cost and provider still open, see §7 |
| Users | Only the owner | Single-tenant; public sign-up disabled |
| LLM budget | $0 beyond the existing Claude subscription | **ADR-0009**: no API key; AI work runs in Claude Code sessions; mentor is asynchronous |
| Start | 2026-12-05 (tomorrow) | The app won't exist yet, so Week 1 lessons are delivered as files/pages first |
| Generation | One month ahead | `/generate-month` each month |
| Week | 5 + 1 + 1 | As in the roadmap |

## 7. Owner answers, round 2 (2026-12-04)
Quoted: "netherland/ free option"

| Question | Answer | Effect |
|---|---|---|
| Timezone | Netherlands | Default `Europe/Amsterdam` (configurable in preferences; DST handled by the IANA rules) |
| Server | Free option | Plan: Oracle Cloud Always Free VM (Amsterdam region if capacity allows). Free capacity is not guaranteed; fallback is any always-on machine with Telegram polling. Set up at M14; nothing is paid |
| Sources | Environment "Engineering Growth Academy" created with official doc hosts allowed | Lessons cite only sources read in-session |

Learning started 2026-12-05 with Day 1. Lessons are delivered as rendered pages until the app exists.
