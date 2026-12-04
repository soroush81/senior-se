# Technical Dependencies, External Services and Costs

> **Note (2026-12-04, ADR-0011):** the running system is now a static app on Vercel + Supabase. Parts of this
> document that describe the Spring Boot server describe the earlier design, kept for reference.

Nothing below is assumed to work until it has been configured and tested. Prices: Anthropic first-party
list prices as of the design date (Nov 2026 snapshot) — **verify on the pricing page before approving spend**.

## 1. External services
| Service | Needed for | Credential | Cost | When |
|---|---|---|---|---|
| ~~Anthropic Claude API~~ | Not used (ADR-0009) | none | **$0** | optional later |
| Claude subscription (Claude Code) | Lesson writing, grading, mentor answers, reports, through repo commands + Agent Bridge | owner's existing plan | $0 extra (uses plan limits) | from M3 |
| **Telegram Bot API** | Bot | `TELEGRAM_BOT_TOKEN` from @BotFather | Free | M7 |
| **Public HTTPS host** | Webhook mode + 24/7 notifications | SSH key to server; domain optional | ~$5–10/month small VPS (+ ~$10/yr domain, optional) | M7/M14 (local polling works without it) |
| **GitHub** (repo + Actions) | CI | existing | Free tier minutes for private repos (limited; enough for this project if builds are cached) | M0 |
| RSS/Atom feeds of allowlisted sources | Radar | none | Free | M11 |
| Off-box backup storage | Backups | e.g., S3-compatible bucket | ~$0–1/month | M13 |

Not needed: Redis service, Kafka, Kubernetes, paid IdP, email provider.

## 2. Libraries (open source)
Spring Boot, Spring Security, Spring Data JPA, Spring Session JDBC, Spring Modulith, Flyway, PostgreSQL JDBC,
Anthropic Java SDK, Bucket4j, ShedLock, Caffeine, Rome (RSS parsing), springdoc-openapi, Micrometer,
Testcontainers, WireMock, JUnit 5, Mockito, AssertJ, JMH (learning projects);
React, TypeScript, Vite, Mantine, React Router, TanStack Query, react-markdown, Shiki, Mermaid, Vitest,
Testing Library, Playwright; fonts Vazirmatn + JetBrains Mono (OFL).

## 3. LLM API cost estimate (NOT USED: kept for reference if an API key is ever added) (all on `claude-opus-5-5`: $4 / 1M input, $20 / 1M output; cache reads $0.20 / 1M; batch −50%)
| Feature | Assumption | ≈ Cost |
|---|---|---|
| Mentor chat | 10 msgs/day × (8k input, ~50% cached; 800 output) | ~$10–15 / month |
| Grading (open answers, exercises) | 5/day × (4k in, 1.5k out) | ~$7 / month |
| Lab feedback (weekly labs, multi-step) | ~4 labs/month × 12 steps × (10k in, 1.5k out) | ~$3–4 / month |
| Radar | 5 items/day × (3k in, 600 out) | ~$4 / month |
| Monthly report | 1/month | < $1 |
| **Running total** | | **≈ $25–40 / month** |
| Lesson generation (one-time, 312 lessons) | generate (10k in, 12k out) + critic (15k in, 3k out), ~1.5 iterations, batch −50% | **≈ $65–125 total** (≈ $6–10 per month of content) |

Options you can choose (your decision, not applied by default): a cheaper model for Radar and grading
(e.g., `claude-sonnet-5-5` at $2/$10 would roughly halve those lines). Budgets are enforced in-app
(soft warning + hard cap), and actual usage from API responses is shown on the dashboard.

## 4. Things I cannot do from here (owner actions)
1. Create the Anthropic Console account / API key and add credits.
2. Create the bot with @BotFather and provide the token as an env var / secret (never in chat).
3. Choose and pay for a VPS if you want 24/7 Telegram notifications.
4. Approve each paid batch (lesson generation) after seeing its estimate.
