# Requirements

IDs are referenced by ACCEPTANCE_CRITERIA and tests. MVP items are marked **[MVP]**.

## Functional

### Identity (ID)
- **ID-1 [MVP]** Login with email + password; Argon2id hashing; logout; session expiry (idle 8 h, absolute 14 d).
- **ID-2 [MVP]** Admin bootstrap user created from env on first start; public sign-up disabled by default.
- **ID-3 [MVP]** Profile: display name, timezone (IANA, required at onboarding), curriculum start date, locale.

### Curriculum (CU)
- **CU-1 [MVP]** Curriculum hierarchy: Program → Phase (month) → Week → Session (day) → Lesson → Sections.
- **CU-2 [MVP]** Curriculum loaded from versioned files in the repo (`curriculum/`) via an import command; idempotent.
- **CU-3 [MVP]** Each lesson has: objectives, why-it-matters, fundamentals, advanced, real-world example,
  Java/Spring example, diagram (Mermaid), common mistakes, trade-offs, exercise, interview questions,
  references, key takeaways, estimated duration, difficulty, competency mapping, prerequisites.
- **CU-4 [MVP]** Lesson status: DRAFT / GENERATED / VALIDATED / REVIEWED / PUBLISHED; only VALIDATED+ shown,
  status visible on the page.
- **CU-5** Learner can flag a section as wrong/unclear; flag enters a review queue.

### Daily learning (DL)
- **DL-1 [MVP]** "Today" = next incomplete session per the learner's plan and timezone.
- **DL-2 [MVP]** Session timeline (review 5 / lesson 20 / practice 15 / exercise 10 / quiz 5 / journal 5),
  scaled by lesson difficulty and by remedial insertions.
- **DL-3 [MVP]** Session states: NOT_STARTED, IN_PROGRESS, COMPLETED, SKIPPED; completion requires quiz
  attempted + journal entry (not just "page opened").
- **DL-4 [MVP]** Time tracking per session (active time, capped to avoid idle inflation).
- **DL-5 [MVP]** Learning journal (markdown) per session.

### Assessment (AS)
- **AS-1 [MVP]** Daily quiz: MCQ (deterministic grading) + 1 short open question (LLM-graded with rubric).
- **AS-2** Weekly / monthly / quarterly / final assessments (spec §17).
- **AS-3** Every graded item produces an evidence record (see ADAPTIVE_LEARNING_DESIGN).

### Competency & adaptivity (CA)
- **CA-1 [MVP]** 11 domains, scale 0–5; score computed from evidence with gates; evidence list visible.
- **CA-2 [MVP]** Basic recommendations: weakest domain, overdue reviews, failed topics.
- **CA-3** Spaced repetition (FSRS) for flashcards/active recall; review queue.
- **CA-4** Repeated-failure protocol (spec §7: diagnose → prerequisite → remedial → simpler → reassess → ramp).
- **CA-5** Self-assessment input (low weight).

### AI Mentor (AM)
- **AM-1 [MVP]** Asynchronous mentor threads (web + Telegram), answered through the Agent Bridge in Claude Code sessions (ADR-0009); history persisted.
- **AM-2 [MVP]** Context: current phase/lesson, completed lessons, competency snapshot, gaps, recent results,
  upcoming reviews, active project.
- **AM-3 [MVP]** Review mode with the 8-question rubric (correct / incorrect / missing / assumptions /
  senior view / staff view / production / improvement).
- **AM-4** Interview modes (Senior, Tech Lead), architecture-review simulation.
- **AM-5** If an API provider is ever enabled: token usage + cost per call, monthly budget with hard stop. Default provider `none` = $0.

### Labs (LB)
- **LB-1** System Design Lab: 11-step state machine, weighted score (spec §8), reference solution unlocked only after attempt.
- **LB-2** Architecture Lab: 8-step assignment flow, changing requirements injection, ADR editor, Mermaid diagrams.

### Radar (RA)
- **RA-1** Source registry (allowlist) with RSS/Atom URLs; scheduled fetch; dedupe (URL canonical + content hash).
- **RA-2** Relevance scoring + 4 categories; Persian summary; "why it matters"; curriculum links.
- **RA-3** Never fabricate: every item has original URL; date or "unknown"; LLM summaries marked as such.

### Telegram (TG)
- **TG-1 [MVP]** Account linking via single-use, expiring token (deep link `/start <token>`).
- **TG-2 [MVP]** 08:00 local daily lesson notice with authenticated deep link to the lesson.
- **TG-3 [MVP]** 20:00 local reminder only if today's session is incomplete.
- **TG-4 [MVP]** Commands `/start /today /progress /help /settings`; `/mentor` (MVP), `/roadmap /review /quiz /news` (later).
- **TG-5 [MVP]** Preferences: times, timezone, quiet hours, per-type toggles, reminder frequency.
- **TG-6 [MVP]** Idempotent delivery, delivery log, retry policy, platform works when Telegram is down.

### Projects (PR), Analytics (AN), Knowledge base (KB)
- **PR-1** Project catalog with milestones, checklists, submission (repo URL + notes), mentor code review.
- **AN-1** Monthly Persian report answering the 6 questions in spec §18, with evidence links.
- **KB-1** Searchable knowledge base of published lessons, notes, saved articles, ADRs (PostgreSQL FTS).

### Data (DA)
- **DA-1** Backup (scheduled `pg_dump` + JSON export of learner data) and restore procedure, tested.

## Non-functional
- **NF-1 Security** — see SECURITY_DESIGN (OWASP ASVS L2 as target checklist).
- **NF-2 Performance** — p95 < 300 ms for non-AI pages on the reference machine; mentor first token < 3 s typical.
- **NF-3 Availability** — single instance; restart-safe jobs; Telegram/LLM outages degrade gracefully.
- **NF-4 Accessibility** — WCAG 2.2 AA target: keyboard nav, contrast, focus states, ARIA on custom widgets.
- **NF-5 i18n** — Persian UI, RTL; code + terms LTR; dates shown in Jalali *and* Gregorian (configurable).
- **NF-6 Observability** — structured JSON logs (no secrets/PII), Actuator health, Micrometer metrics.
- **NF-7 Testability** — unit + integration (Testcontainers) + API + frontend tests; CI on every push.
- **NF-8 Portability** — `docker compose up` runs everything locally.
