# API Specification (v1, REST + SSE)

> **Note (2026-12-04, ADR-0011):** the running system is now a static app on Vercel + Supabase. Parts of this
> document that describe the Spring Boot server describe the earlier design, kept for reference.

Base path `/api/v1`. JSON. Auth: session cookie + `X-XSRF-TOKEN` header on state-changing requests.
Errors: RFC 9457 Problem Details. The authoritative spec is generated OpenAPI 3.1 (`/v3/api-docs`, auth
required) from springdoc; this file is the design contract.

## Auth & profile
| Method | Path | Notes |
|---|---|---|
| POST | `/auth/login` | {email, password} → 204 + cookie; rate-limited |
| POST | `/auth/logout` | 204 |
| GET | `/auth/csrf` | returns CSRF token cookie |
| GET/PATCH | `/me` | profile + preferences (timezone, start date, theme, calendar) |
| POST | `/me/password` | change password |

## Dashboard & curriculum
| GET | `/dashboard` | aggregate read model (phase, week, today, hours, streak, scores, gaps, reviews due, recommendations) |
|---|---|---|
| GET | `/roadmap` | phases → weeks → sessions with status |
| GET | `/sessions/today` | today's session plan + learning session state |
| GET | `/lessons/{publicId}` | structured lesson (sections, references, status) |
| POST | `/lessons/{publicId}/flags` | flag a section |

## Learning
| POST | `/learning-sessions` | start {sessionPlanId} (idempotent) |
|---|---|---|
| PATCH | `/learning-sessions/{id}/steps/{step}` | mark step done |
| POST | `/learning-sessions/{id}/heartbeat` | active-time tracking (every 60 s while visible) |
| PUT | `/learning-sessions/{id}/journal` | journal entry |
| POST | `/learning-sessions/{id}/complete` | 409 if quiz/journal missing |
| GET/POST/PUT/DELETE | `/notes` | learning notes |

## Assessment & competency
| GET | `/quizzes/{id}` | questions without answers |
|---|---|---|
| POST | `/quizzes/{id}/attempts` | submit → graded result (open answers may be `PENDING_GRADING`) |
| GET | `/attempts/{id}` | result + feedback |
| GET | `/competencies` | 11 domains with level, gates, trend |
| GET | `/competencies/{domain}/evidence` | paginated evidence list |
| GET | `/recommendations` | ≤ 3 with reasons |
| GET | `/reviews/due` · POST `/reviews/{cardId}` | spaced repetition (rating 1–4) |

## Mentor
| POST | `/mentor/conversations` | {mode, contextRef?} |
|---|---|---|
| GET | `/mentor/conversations` · `/mentor/conversations/{id}` | list / history |
| POST | `/mentor/conversations/{id}/messages` | returns `text/event-stream`: `token`, `structured`, `done{usage}`, `error` events |
| POST | `/mentor/review` | structured 8-part review of {question, answer} |
| GET | `/ai/usage?month=` | spend by feature, budget status |

## Labs, projects, radar, analytics (v1)
`/labs/problems`, `/labs/sessions`, `/labs/sessions/{id}/steps/{n}` (POST submission → feedback; reference
only via `GET /labs/sessions/{id}/reference` after final step, else 403);
`/projects`, `/projects/{id}/milestones`, `/projects/{id}/submissions`;
`/radar/articles?category=`, `/radar/articles/{id}/state`;
`/analytics/summary`, `/analytics/reports/{yyyy-mm}`.

## Telegram & notifications
| POST | `/telegram/link-tokens` | → {deepLink, expiresAt} |
|---|---|---|
| DELETE | `/telegram/link` | unlink |
| GET | `/telegram/status` | linked?, username |
| GET/PUT | `/notifications/preferences` | per-type times, quiet hours, toggles |
| GET | `/notifications/deliveries` | delivery log (last 30 days) |
| POST | `/telegram/webhook/{pathSecret}` | **public**, validated by `X-Telegram-Bot-Api-Secret-Token`; not under session auth |

## Admin / ops
`/admin/backup` (trigger export), `/admin/content/flags`, `/actuator/health` (public, minimal),
`/actuator/prometheus` (protected).

## Conventions
Pagination `?page=&size=` (max 100); ISO-8601 timestamps with offset; local dates as `YYYY-MM-DD`;
idempotency key header `Idempotency-Key` accepted on POSTs that create attempts/submissions.
