# MVP Acceptance Criteria

The MVP (spec §22) is accepted when **all** items pass on a fresh `docker compose up` with seed data, and the
automated test suite is green in CI. "Verified" = automated test and/or a recorded manual check in
`docs/plan/VERIFICATION_LOG.md`.

## 1. Authentication
- [x] AC-1.1 Admin bootstrap user is created from env only once; no default password exists in code.
- [x] AC-1.2 Wrong password ×5 → rate limited (429) for 15 min; login events audited.
- [x] AC-1.3 Session cookie is HttpOnly, Secure (in prod profile), SameSite=Lax; state-changing requests without CSRF token → 403. *(M1: `IdentityIT` + browser check of the prod container: httpOnly, secure, Lax.)*
- [ ] AC-1.4 Unauthenticated API calls → 401; another user's resource → 404 (no existence leak). *(401 part verified in M1 — `IdentityIT`; the 404 part needs user-owned resources and is tested from M4 on.)*

## 2. Dashboard
- [ ] AC-2.1 Shows: current phase/month/week, today's session + status, daily progress, total hours, weekly completion, 11 competency scores, weakest 3 domains, streak, monthly goals.
- [ ] AC-2.2 All numbers come from the database (no hardcoded demo values); empty states are explicit.
- [ ] AC-2.3 RTL renders correctly; code/terms LTR; light/dark themes; usable at 375 px width.

## 3. Roadmap
- [ ] AC-3.1 12 phases, 52 weeks, every session listed with status; month 1–2 sessions have full lesson content (VALIDATED+), later months show syllabus-level content until generated. *(M2: structure and statuses done and tested (`CurriculumIT`, Roadmap page); full content so far only for week 1 — months 1–2 are written ahead of the calendar in M3.)*
- [x] AC-3.2 Curriculum import is idempotent (running twice changes nothing) and versioned. *(M2: `CurriculumIT` — UNCHANGED on re-import with identical row counts, refusal of changed content without a version bump, new version activation and switch back; verified again on container restart.)*

## 4. Daily lessons
- [ ] AC-4.1 "Today" is computed in the user's timezone (test: user in UTC+3:30 vs UTC−5 at the same instant).
- [x] AC-4.2 Lesson page renders all 13 lesson parts; Mermaid diagrams and code highlighting work. *(M3: the 13 parts are enforced on import (`LessonValidator`, tests in `CurriculumValidatorTest`); `LessonPage.test.tsx`; checked in a phone-sized browser against the packaged app: mermaid SVG, highlighted Java, details/summary, code links.)*
- [x] AC-4.3 Lesson shows its quality status and references with URLs. *(M3: status badge + status note on every non-REVIEWED lesson, references list; `CurriculumIT.lessonApiServesContentReferencesAndCode`, `LessonPage.test.tsx`.)*

## 5. Completion tracking
- [ ] AC-5.1 Session can't be COMPLETED without quiz attempt + journal entry.
- [ ] AC-5.2 Active time recorded; idle > 5 min not counted.
- [ ] AC-5.3 Completion survives logout/restart; mentor and Telegram see the same state.

## 6. Quizzes
- [ ] AC-6.1 MCQ graded deterministically and instantly; open question stored as PENDING_GRADING and graded later through the Agent Bridge with rubric + confidence.
- [ ] AC-6.2 Each graded item writes an evidence record linked to competency topic(s).
- [ ] AC-6.3 Session can complete with open answers still pending; competency updates when grading arrives.

## 7. Competency tracking
- [ ] AC-7.1 Reading a lesson alone never raises a domain above level 1.
- [ ] AC-7.2 Level 3+ requires the gate evidence types (see ADAPTIVE_LEARNING_DESIGN); unit-tested with fixtures.
- [ ] AC-7.3 Clicking a score shows the evidence list that produced it.

## 8. AI Mentor
- [ ] AC-8.1 Mentor questions (web and Telegram) are queued; history persisted; answers appear in the web app and on Telegram.
- [ ] AC-8.2 `GET /agent/inbox` returns pending items + learner context snapshot; requires an `agent`-scoped token; never returns a locked reference solution.
- [ ] AC-8.3 `POST /agent/results` validates the 8-part review schema; invalid → 422; scores clamped; gates still apply.
- [ ] AC-8.4 `/mentor-inbox` command processes a real inbox end-to-end in a Claude Code session (recorded manual check).
- [ ] AC-8.5 The app makes no outbound LLM calls with `provider=none` (test asserts no HTTP to LLM hosts).
- [ ] AC-8.6 "Ask in Claude" copies a context pack without secrets or personal data.

## 9. Basic recommendations
- [ ] AC-9.1 Dashboard shows ≤ 3 recommendations with a reason each (e.g., "Isolation Levels: 2 failed attempts").

## 10–12. Telegram
- [ ] AC-10.1 Linking token: single use, expires in 10 min, bound to the issuing user; reuse/expired → rejected; tested.
- [ ] AC-10.2 Bot token only from env/secret; not in logs, not in frontend bundle (CI grep check).
- [ ] AC-11.1 Daily notice sent at the configured local time (±2 min), once per local day even after restart or two scheduler runs (unique-key test).
- [ ] AC-11.2 Lesson link opens the correct lesson page; if not logged in → login → back to lesson.
- [ ] AC-12.1 20:00 reminder sent only if today's session is incomplete; never in quiet hours.
- [ ] AC-12.2 Telegram 429/5xx → retried with backoff; ambiguous timeout → not retried, logged as UNKNOWN.
- [ ] AC-12.3 With Telegram unreachable, web app fully functional; failures visible in delivery log.
- [ ] AC-12.4 Verified end-to-end with a real bot in long-polling mode (manual check recorded).

## Quality gates
- [ ] Backend unit + integration tests (Testcontainers PostgreSQL) green; module-boundary test (Spring Modulith) green.
- [ ] Frontend unit tests + Playwright smoke test (login → today → complete session) green.
- [ ] `docker compose up` from clean clone works with only `.env` filled from `.env.example`.
- [ ] Docs updated; no feature marked done without verification evidence.
