# Implementation Plan

Each milestone is small, independently testable, ends with: tests green in CI → docs updated → short report
(done / verified how / remaining) → commit + push. Effort is given in *focused build sessions* (one Claude
Code session of a few hours including tests) — a rough sizing, not a promise.

## MVP track
| M | Milestone | Scope | Acceptance (summary) | Size |
|---|---|---|---|---|
| M0 | Foundation | Maven project, module packages + Modulith verify test, React/Vite/Mantine RTL shell, Docker Compose (db + app), Flyway baseline, profiles, `.env.example`, GitHub Actions (build, test, gitleaks), README | `docker compose up` shows RTL shell + `/actuator/health` UP; CI green | 1–2 |
| M1 | Identity & security | users, bootstrap admin, login/logout, sessions JDBC, CSRF, rate limit, audit log, preferences (timezone, start date) | AC-1.x | 1–2 |
| M2 | Curriculum model & import | curriculum schema, YAML format, importer (idempotent, versioned), topics/domains seed, syllabus for all 12 months | AC-3.x | 1–2 |
| M3 | Lesson format + validator + Month 1 content | lesson format (Markdown + front matter, ADR-0010), validator on import (structure, allowlisted refs, code compiles in a test), `/generate-month` command; Month 1 written in sessions (ADR-0009) | AC-4.2/4.3; Month 1 lessons VALIDATED | 2–3 (no API cost) |
| M4 | Dashboard, roadmap, daily engine | today calc (timezone), session steps, heartbeat time tracking, journal, completion rules, dashboard read model | AC-2.x, AC-4.1, AC-5.x | 2 |
| M5 | Quizzes, evidence, competency | quiz/attempt/answer, deterministic grading + open answers queued for the Agent Bridge, evidence, topic mastery, gates, recommendations v0 | AC-6.x, AC-7.x, AC-9.1 | 2–3 |
| M6 | Async Mentor + Agent Bridge | mentor threads, agent tokens, `/agent/inbox` + `/agent/results`, `/mentor-inbox` command, "Ask in Claude" context pack; `LlmGateway` port with provider `none` | AC-8.x | 2 |
| M7 | Telegram MVP | linking, polling/webhook, notification pipeline, 08:00 notice, 20:00 reminder, quiet hours, `/start /today /progress /settings /help /mentor` | AC-10–12.x; real bot E2E | 2–3 |
| — | **MVP acceptance** | full checklist in ACCEPTANCE_CRITERIA.md, Playwright smoke, verification log | all ACs | 1 |

MVP ≈ **15–21 build sessions**. Because the learner starts 2026-12-05, **Week 1–2 lessons are delivered first as
standalone pages/files** (same content later imported into the app), in parallel with M0–M2. The learner moves into the app once M5 is done (lessons + quizzes + tracking); the mentor
and Telegram follow shortly after.

## Post-MVP track (v1)
| M | Milestone | Notes |
|---|---|---|
| M8 | Spaced repetition (FSRS) + gap protocol + `/review` | needed by end of month 1 of learning |
| M9 | System Design Lab | 11-step state machine, rubric scoring, reference lock; needed before week 13 |
| M10 | Architecture Lab + ADR editor + diagrams | needed before month 4 |
| M11 | Engineering Radar | source registry, RSS fetch, dedupe, scoring, summaries, `/news` |
| M12 | Projects + weekly/monthly/quarterly assessments | needed by end of month 1 (monthly exam) — may be pulled earlier |
| M13 | Analytics, monthly Persian report, backup/restore tested | |
| M14 | UX refinement, accessibility audit, VPS deployment (Caddy, webhook mode) | |
| Ongoing | Content: generate & validate each phase ~2 weeks before it starts | |

Ordering follows spec §21; M8/M12 are scheduled "just in time" relative to the learner's calendar.

## Definition of done (every milestone)
Code + tests (unit/integration as applicable) · CI green · migrations forward-only · docs updated ·
no secrets in repo · feature verified by test or recorded manual check · remaining work listed honestly.

## Repository layout (proposed)
```
senior-se/
  backend/            Spring Boot app (com.ega.<module>)
  frontend/           React + TS + Vite
  curriculum/         syllabus YAML + generated lessons JSON (versioned)
  prompts/            versioned prompt templates
  deploy/             docker-compose.yml, Caddyfile, backup scripts
  docs/               product, architecture, adr, curriculum, plan
  .github/workflows/  CI
```
