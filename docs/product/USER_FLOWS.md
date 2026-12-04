# User Flows

## F1 — First run (onboarding)
1. Owner starts stack with `ADMIN_EMAIL` / `ADMIN_PASSWORD` env → admin user created (password must be changed on first login).
2. Login → onboarding: timezone (no default assumed), start date, notification times, self-assessment (0–5 per domain, low weight).
3. Optional **diagnostic quiz** (~30 min, can be split): sets starting evidence so Month 1 can skip/accelerate known material.
4. Dashboard shows Day 1.

## F2 — Daily session (web, ~60 min)
1. 08:00 Telegram notice → tap link → (session valid) lesson page opens; (no session) login → redirect back.
2. **Review (5)**: due flashcards / recall questions.
3. **Lesson (20)**: sections; progress auto-saved; "flag this" on any section.
4. **Practice (15)**: code example / walkthrough; learner codes in own IDE.
5. **Exercise (10)**: answer submitted → mentor review (rubric) → evidence.
6. **Quiz (5)**: MCQ + 1 open question → graded → evidence.
7. **Journal (5)**: "what I learned / what is unclear" → session COMPLETED.
8. Engine updates competency, schedules reviews, picks tomorrow's adjustments (e.g., inserts remedial block).

## F3 — Missed day
- 20:00 reminder (if enabled and not in quiet hours). Next day "Today" still points to the missed session;
  plan shifts; buffer day absorbs it. No guilt-tripping UI; consistency shown honestly.

## F4 — Repeated failure on a topic
Two failed attempts on the same competency topic within a window → mentor diagnosis (which misconception) →
prerequisite explanation → remedial mini-lesson inserted → simpler exercise → reassessment → difficulty ramps back.

## F5 — Mentor chat
Web: `/mentor` page, streaming, can attach current lesson/exercise as context. Telegram: `/mentor <question>`
or reply in mentor mode → same conversation store → long answers truncated with "continue on web" link.

## F6 — Telegram linking
Web → Telegram settings → "Link" → server creates single-use token (10 min) → deep link
`https://t.me/<bot>?start=<token>` → user taps Start → bot verifies token, binds chat id → web shows linked;
bot confirms. Unlink from either side.

## F7 — System Design Lab session (v1)
Pick problem → step 1 statement → learner answers each step (requirements, NFRs, estimation, API, data, HLD,
components) → mentor asks follow-ups, never gives the answer → failure injection → optimization →
scored evaluation per rubric → reference solution unlocked → comparison + evidence.

## F8 — Architecture Lab (v1)
Business context + constraints → proposal (text + Mermaid/C4) → justification → changing requirement injected
→ revision → flexibility + trade-off review → reference solution → ADR saved to knowledge base.

## F9 — Radar (v1)
Nightly fetch → dedupe → score → top N items → dashboard widget; "Must Read" also to Telegram (if enabled) →
"read / save / dismiss" → saved items in knowledge base, linked to curriculum topics.

## F10 — Monthly report (v1)
Last day of phase → monthly exam + project review → report generated (Persian) with evidence links →
owner reads, can comment/disagree → next month focus adjusted.
