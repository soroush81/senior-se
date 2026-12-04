# ADR-0009: Zero runtime LLM cost — AI work runs in Claude Code sessions
Status: Accepted (owner decision 2026-12-04: "I have this monthly claude I don't want to pay anything else as budget")
Supersedes: the "runtime provider = Anthropic API" default in ADR-0004 and AI_INTEGRATION_DESIGN §1.

## Context
The owner has a Claude subscription and a budget of $0 for anything else. A subscription does **not** give an
application API access, and the app must never reuse subscription credentials. A live, in-app AI Mentor would need
a paid API key.

## Decision
1. **No LLM calls from the running application by default.** `ega.ai.provider=none`. The `LlmGateway` port and
   the Anthropic adapter stay in the design (disabled), so a key can be added later with no redesign.
2. **AI work happens in Claude Code sessions** (covered by the subscription), through a narrow, authenticated
   **Agent Bridge API** on the app:
   - `GET /api/v1/agent/inbox`: pending open answers, exercise/lab/project submissions, mentor questions,
     content flags, plus a learner context snapshot (levels, gaps, recent evidence, current lesson).
   - `POST /api/v1/agent/results`: structured reviews (same JSON schemas as before). The server validates,
     clamps and gates them. The agent can never set a score directly.
   - Auth: personal access token with scope `agent`, stored hashed, revocable, rate-limited, audited.
3. **Repo commands for sessions** (`.claude/commands/`): `/mentor-inbox` (grade and answer pending items),
   `/generate-month N` (lessons for a month through the validation pipeline), `/weekly-review`, `/monthly-report`.
4. **Lesson content** is written in Claude Code sessions as curriculum-as-code files (ADR-0005), one month ahead,
   reviewed through a pull request. Cost $0. Each month takes subscription usage across several sessions.
5. **Mentor becomes asynchronous.** In the web app and on Telegram (`/mentor <question>`) questions are queued and
   answered when a session processes the inbox. The answer is delivered to the web app and Telegram.
   Optional: a daily scheduled Claude Code task processes the inbox automatically (it uses subscription usage and
   needs the server host allowed in the Claude environment).
6. **Live chat when needed:** the "Ask in Claude" button copies a context pack (learner snapshot + current lesson
   + question) to paste into the claude.ai app. The answer is not saved automatically; the owner can save the key
   point as a note.

## Consequences
+ $0 runtime AI cost; nothing paid beyond the subscription and the server.
+ All competency safeguards stay: evidence, gates, server-held reference solutions (the bridge never returns a
  reference solution before its unlock state).
− Feedback on open answers arrives hours later, not seconds. Deterministic MCQ grading stays instant.
− The Socratic, step-by-step lab interviewer becomes turn-based. Each lab step is submitted and then reviewed in a
  session, or the lab is done live in a Claude Code session that reads the lab and writes results through the bridge.
− Subscription usage limits apply; large batches (a month of lessons) are spread over several sessions.
