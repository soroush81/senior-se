# Database Design (PostgreSQL 17, Flyway)

> **Note (2026-12-04, ADR-0011):** the running system is now a static app on Vercel + Supabase. Parts of this
> document that describe the Spring Boot server describe the earlier design, kept for reference.

Conventions: `bigint generated always as identity` PKs (internal), `uuid` public ids where exposed in URLs;
`timestamptz` UTC; `created_at`/`updated_at` on every table; `version int` for optimistic locking on
mutable aggregates; enums as `text` + `CHECK` (easier migrations than PG enums); JSONB only for
genuinely document-shaped data (lesson section bodies, LLM structured outputs, rubric results).
Tables are prefixed by owning module schema (`identity.users`, …) — one PostgreSQL schema per module
reinforces boundaries.

## 1. ERD (core)
```mermaid
erDiagram
  USERS ||--|| USER_PREFERENCES : has
  USERS ||--o{ LEARNING_SESSIONS : studies
  CURRICULUM_VERSIONS ||--o{ PHASES : contains
  PHASES ||--o{ WEEKS : contains
  WEEKS ||--o{ SESSION_PLANS : contains
  SESSION_PLANS ||--o{ LESSONS : teaches
  LESSONS ||--o{ LESSON_SECTIONS : has
  LESSONS ||--o{ LESSON_REFERENCES : cites
  LESSONS }o--o{ TOPICS : maps_to
  TOPICS }o--|| COMPETENCY_DOMAINS : belongs_to
  TOPICS }o--o{ TOPICS : prerequisite_of
  SESSION_PLANS ||--o{ LEARNING_SESSIONS : instantiated_as
  LEARNING_SESSIONS ||--o{ SESSION_STEPS : tracks
  LEARNING_SESSIONS ||--o| JOURNAL_ENTRIES : ends_with
  QUIZZES ||--o{ QUESTIONS : has
  QUESTIONS }o--o{ TOPICS : assesses
  USERS ||--o{ QUIZ_ATTEMPTS : takes
  QUIZ_ATTEMPTS ||--o{ ANSWERS : contains
  USERS ||--o{ EVIDENCE : earns
  EVIDENCE }o--|| TOPICS : about
  USERS ||--o{ TOPIC_MASTERY : has
  USERS ||--o{ COMPETENCY_SCORES : has
  USERS ||--o{ REVIEW_CARDS : reviews
  REVIEW_CARDS ||--o{ REVIEW_LOGS : logs
  USERS ||--o{ AI_CONVERSATIONS : chats
  AI_CONVERSATIONS ||--o{ AI_MESSAGES : contains
  AI_MESSAGES ||--o| LLM_USAGE : costs
  USERS ||--o| TELEGRAM_ACCOUNTS : links
  USERS ||--o{ NOTIFICATION_INTENTS : receives
  NOTIFICATION_INTENTS ||--o{ DELIVERY_ATTEMPTS : tried
```

## 2. Tables by module

### identity
| Table | Key columns |
|---|---|
| `users` | id, public_id uuid UNIQUE, email citext UNIQUE, password_hash, display_name, role, status, must_change_password |
| `user_preferences` | user_id PK/FK, timezone text NOT NULL, locale, calendar ('jalali'/'gregorian'), theme, curriculum_start_date date, daily_minutes int default 60 |
| `audit_log` | id, user_id, action, target_type, target_id, ip_hash, user_agent_hash, created_at, details jsonb (no secrets) |
| `spring_session*` | Spring Session JDBC tables |

### curriculum
| Table | Key columns |
|---|---|
| `curriculum_versions` | id, version text UNIQUE, checksum, imported_at, active bool |
| `phases` | id, version_id, month_no 1–12, slug, title_fa, objectives jsonb, project_slug |
| `weeks` | id, phase_id, week_no 1–52, theme_fa |
| `session_plans` | id, week_id, day_no 1–364, kind ('CORE','LAB','REVIEW','EXAM','PROJECT'), title, est_minutes, difficulty 1–5, UNIQUE(version_id, day_no) |
| `lessons` | id, public_id, session_plan_id, slug UNIQUE, title, status, difficulty, est_minutes, content_version int, generated_by (model id), validated_at, reviewed_at, body jsonb (structured lesson), search_tsv tsvector |
| `lesson_sections` | id, lesson_id, ordinal, kind (OBJECTIVES, WHY, FUNDAMENTALS, ADVANCED, EXAMPLE, CODE, DIAGRAM, MISTAKES, TRADEOFFS, EXERCISE, INTERVIEW, REFERENCES, TAKEAWAYS), body_md, UNIQUE(lesson_id, ordinal) |
| `lesson_references` | id, lesson_id, url, title, source_id FK→radar.sources (allowlist), kind ('OFFICIAL_DOC','PAPER','BOOK','BLOG'), last_checked_at, http_status |
| `topics` | id, slug UNIQUE, domain_id, title, level_hint |
| `topic_prerequisites` | topic_id, prerequisite_topic_id, PK(both) |
| `lesson_topics` | lesson_id, topic_id, weight |
| `content_flags` | id, user_id, lesson_id, section_id, reason, comment, status, resolved_at |

### learning
| Table | Key columns |
|---|---|
| `learning_sessions` | id, user_id, session_plan_id, local_date date, status, started_at, completed_at, active_seconds, UNIQUE(user_id, session_plan_id) |
| `session_steps` | id, learning_session_id, step ('REVIEW','LESSON','PRACTICE','EXERCISE','QUIZ','JOURNAL'), planned_minutes, status, completed_at |
| `journal_entries` | id, learning_session_id UNIQUE, learned_md, unclear_md, self_rating 1–5 |
| `learning_notes` | id, user_id, lesson_id NULL, title, body_md, search_tsv |
| `plan_adjustments` | id, user_id, kind ('REMEDIAL_INSERT','SHIFT','SKIP'), session_plan_id, reason, created_at |

### assessment
| Table | Key columns |
|---|---|
| `quizzes` | id, kind ('DAILY','WEEKLY','MONTHLY','QUARTERLY','FINAL','DIAGNOSTIC'), lesson_id NULL, phase_id NULL |
| `questions` | id, quiz_id, type ('MCQ','MULTI','OPEN','CODE_REVIEW','DESIGN'), prompt_md, options jsonb, correct jsonb (never sent to client before submit), rubric jsonb, difficulty |
| `question_topics` | question_id, topic_id |
| `quiz_attempts` | id, user_id, quiz_id, started_at, submitted_at, score numeric, status |
| `answers` | id, attempt_id, question_id, response jsonb, grading_status ('GRADED','PENDING_GRADING','FAILED'), score numeric(5,2), confidence numeric(3,2), grader ('DETERMINISTIC','LLM','MANUAL'), feedback jsonb |
| `exercises` / `exercise_submissions` | prompt, rubric / user_id, exercise_id, body_md, repo_url, review jsonb, score |

### competency
| Table | Key columns |
|---|---|
| `competency_domains` | id, code ('JAVA','SPRING','CS','DB','ARCH','DIST','SD','INFRA','PERF','SEC','LEAD'), title — *M2: created in the `curriculum` schema (code is the PK) because topics reference it; the competency module reads it there.* |
| `evidence` | id, user_id, topic_id, source_type ('QUIZ','EXERCISE','LAB','PROJECT','REVIEW','EXAM','SELF','CODE_REVIEW'), source_id, score 0–1, difficulty 1–5, confidence 0–1, weight, occurred_at — append-only |
| `topic_mastery` | user_id, topic_id, mastery 0–1, attempts, failures_recent, last_evidence_at, PK(user_id, topic_id) |
| `competency_scores` | id, user_id, domain_id, level numeric(2,1) 0–5, gate_status jsonb, computed_at, evidence_count — history kept (one row per recomputation per day) |
| `knowledge_gaps` | id, user_id, topic_id, misconception text, detected_from, status ('OPEN','REMEDIATING','CLOSED') |

### review
| Table | Key columns |
|---|---|
| `review_cards` | id, user_id, topic_id, front_md, back_md, source_lesson_id, fsrs_stability, fsrs_difficulty, due_at, state, reps, lapses |
| `review_logs` | id, card_id, rating 1–4, reviewed_at, elapsed_days, scheduled_days |

### ai / mentor
| Table | Key columns |
|---|---|
| `ai_conversations` | id, public_id, user_id, mode ('CHAT','REVIEW','INTERVIEW_SENIOR','INTERVIEW_TL','ARCH_REVIEW','LAB'), title, context_ref jsonb, channel_origin ('WEB','TELEGRAM'), summary_md |
| `ai_messages` | id, conversation_id, role, content_md, structured jsonb, channel ('WEB','TELEGRAM'), created_at |
| `llm_usage` | id, user_id, feature ('MENTOR','GRADING','LESSON_GEN','RADAR','REPORT'), provider, model, input_tokens, output_tokens, cache_read_tokens, cache_write_tokens, cost_usd numeric(10,6), latency_ms, request_id, created_at |
| `llm_budgets` | user_id, month date, soft_limit_usd, hard_limit_usd |
| `context_manifests` | message_id, items jsonb (ids + token counts of what was included — for auditing context, not raw prompt) |

### labs / projects
| Table | Key columns |
|---|---|
| `lab_problems` | id, kind ('SYSTEM_DESIGN','ARCHITECTURE'), slug, statement_md, constraints jsonb, rubric jsonb, reference_solution_md (server-only), change_requests jsonb |
| `lab_sessions` | id, user_id, problem_id, current_step, status, final_score, reference_unlocked_at |
| `lab_step_submissions` | id, lab_session_id, step, answer_md, diagram_src, feedback jsonb, score |
| `adr_documents` | id, user_id, lab_session_id NULL, project_id NULL, number, title, status, context_md, decision_md, consequences_md |
| `projects`, `project_milestones`, `project_submissions` | catalog / milestones with checklist jsonb / user submissions with review jsonb, score |

### radar
| Table | Key columns |
|---|---|
| `sources` | id, name, homepage_url, feed_url, kind, reliability 1–5, enabled, last_fetched_at, etag, last_modified |
| `articles` | id, source_id, url_canonical UNIQUE, title, published_at NULL, date_verified bool, content_hash, fetched_at |
| `article_assessments` | article_id, user_id, relevance numeric, category, summary_fa, why_matters_fa, implications_fa, recommendation, topics jsonb, llm_generated bool |
| `saved_articles` | user_id, article_id, status ('SAVED','READ','DISMISSED') |

### notification / telegram
| Table | Key columns |
|---|---|
| `notification_preferences` | user_id, type ('DAILY_LESSON','COMPLETION_REMINDER','WEEKLY_REPORT','RADAR','REVIEW_DUE','PROJECT_MILESTONE','QUIZ'), enabled, local_time time, frequency, channel, PK(user_id,type) |
| `quiet_hours` | user_id, start_local time, end_local time |
| `notification_intents` | id, user_id, type, local_date date, dedupe_key text UNIQUE, payload jsonb, status ('PENDING','SENDING','SENT','FAILED','UNKNOWN','CANCELLED','EXPIRED'), next_attempt_at, expires_at, attempts, lease_until |
| `delivery_attempts` | id, intent_id, channel, attempted_at, outcome, http_status, error_code, provider_message_id |
| `telegram_accounts` | id, user_id UNIQUE, chat_id bigint UNIQUE, tg_user_id bigint UNIQUE, username, linked_at, status |
| `telegram_link_tokens` | id, user_id, token_hash UNIQUE, expires_at, used_at, created_ip_hash |
| `telegram_updates` | update_id PK (dedupe of inbound updates), received_at |

### platform
`jobs` (id, type, payload, status, run_at, attempts, locked_until), `shedlock`, Spring Modulith `event_publication`.

## 3. Indexing strategy
- FK columns indexed where queried by parent (`lesson_sections(lesson_id)`, `answers(attempt_id)`…).
- `learning_sessions (user_id, local_date)`; `evidence (user_id, topic_id, occurred_at DESC)`.
- `review_cards (user_id, due_at)` partial `WHERE state <> 'SUSPENDED'`.
- `notification_intents (status, next_attempt_at)` partial `WHERE status IN ('PENDING')` — worker poll.
- `ai_messages (conversation_id, created_at)`; `llm_usage (user_id, created_at)`.
- GIN on `lessons.search_tsv`, `learning_notes.search_tsv` (simple config; Persian has no built-in stemmer — use `simple` + trigram `pg_trgm` for fuzzy match).
- Each index justified by a query in code; reviewed with `EXPLAIN ANALYZE` in tests for the hot paths (nice dogfooding of Month 3).

## 4. Data retention
| Data | Retention |
|---|---|
| Evidence, scores, sessions, journals, notes, chats | Kept for the program (learning record); user export/delete available |
| `delivery_attempts`, `telegram_updates` | 90 days |
| `llm_usage` | 2 years (cost history), aggregated monthly after 6 months |
| Radar articles not saved | 180 days |
| `audit_log` | 1 year |
| Link tokens | deleted 24 h after expiry/use |
Cleanup via a nightly job.

## 5. Audit requirements
Audited: login success/failure, password change, Telegram link/unlink, preference changes, budget changes,
data export/restore, curriculum import, manual score override (if ever allowed — default: not allowed).
Audit rows never contain secrets, tokens or message content.

## 6. Migrations
Flyway `V1__identity.sql`, `V2__curriculum.sql`, … one migration set per module, forward-only, tested by
Testcontainers on every CI run. Seed data (domains, topics, sources, curriculum) imported by the content
tool, not by migrations (content changes more often than schema).
