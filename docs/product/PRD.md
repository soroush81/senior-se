# PRD — Engineering Growth Academy

## 1. Problem
A mid-level Java/Spring Boot engineer wants to reach strong Senior level (then Tech Lead) in 12 months with
1 hour/day. Courses are generic, don't adapt, don't measure real competency, and don't push back.
General chatbots forget context and agree too easily.

## 2. Product
A personal engineering academy: a web app (primary workspace) and a Telegram bot (daily assistant) on one
backend, one database and one learner record.

## 3. Target user
One learner (the owner). Persian as learning language, English technical terms. Desktop for study,
phone for reminders/short quizzes.

## 4. Goals and success metrics
| Goal | Metric |
|---|---|
| Consistent daily study | ≥ 80% of planned sessions completed per month; streak & weekly consistency visible |
| Real competency growth | Every domain score backed by evidence; System Design + Architecture reach ≥ 4 by month 12 (measured, not assumed) |
| Retention | Spaced-repetition recall rate ≥ 85% on due reviews |
| Honest readiness | Final evaluation report with evidence per competency, including "not yet ready" verdicts |
| Cost under control | LLM spend within the configured monthly budget; spend visible per feature |

## 5. Non-goals (for now)
Multi-tenant SaaS, payments, social features, mobile native apps, live video, auto-grading by running
untrusted user code on the server (exercises are done in the learner's own IDE/repo; submissions are code
text/links reviewed by the mentor + checklists).

## 6. Capabilities (spec §3) and release
| Capability | Release |
|---|---|
| Auth, Dashboard, 12-month Roadmap, Daily Lessons, completion tracking | MVP |
| Quizzes, Competency tracking, basic recommendations | MVP |
| AI Mentor (chat with learner context) | MVP |
| Telegram linking, 08:00 lesson notice, 20:00 reminder | MVP |
| Spaced repetition / flashcards (`/review`) | MVP+ (M8) |
| System Design Lab, Architecture Lab | v1 |
| Engineering Radar | v1 |
| Projects, Assessments (weekly/monthly/quarterly), Analytics reports | v1 |
| Final evaluation (Senior / Tech Lead simulation) | v1 (needed by month 12) |

## 7. Principles
Spec §23 applies verbatim. In addition: *the server enforces pedagogy* (gating, reveal rules, score gates);
the LLM proposes, deterministic code decides.

## 8. Constraints
1 h/day; Persian RTL; no hardcoded secrets; runnable locally with Docker Compose; LLM is a paid external
API (Claude Code, the development agent, is not the runtime provider).
