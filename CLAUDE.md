# CLAUDE.md — Engineering Growth Academy (senior-se)

Read `docs/00_DESIGN_REVIEW.md` and `docs/plan/IMPLEMENTATION_PLAN.md` first. The owner writes in English or
Persian; answer in the language used. Keep replies short; the owner often reads on a phone.

## Rules
- Design is PROPOSED until the owner approves; don't start implementation or change ADRs without approval.
- Learning content: Persian prose, English technical terms (never translate established terms).
- Never invent technical facts, sources, URLs, dates or articles. Cite primary/official sources.
- No paid API call (LLM lesson generation, etc.) without showing the estimated cost and getting explicit approval.
- Secrets only from env/secret store; never in code, logs, frontend or commits.
- Claude Code is the dev agent, not the runtime LLM provider.
- Don't claim a feature is done unless it is implemented and verified (test or recorded manual check).
- Stack (ADR-0011): static React app on Vercel + Supabase (Auth + Postgres with RLS). No own server.
- Before pushing: `cd frontend && npm run lint && npm run curriculum:check && npm test && npm run build`.
- Commit and push to the working branch after each milestone; report done / verified / remaining.
