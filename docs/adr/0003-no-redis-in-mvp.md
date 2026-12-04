# ADR-0003: No Redis in the MVP
Status: Proposed · Date: 2026-12-04

## Context
Spec lists Redis "where useful". Candidate uses: cache, rate limiting, sessions, job queue.

## Decision
Not in MVP. Sessions → Spring Session JDBC; jobs/outbox → PostgreSQL with SKIP LOCKED; rate limiting → Bucket4j in-memory (single instance); caching → Caffeine in-process for curriculum read models.

## Consequences
+ One less stateful component to run, back up and secure. − Multi-instance would need shared rate-limit/session store → revisit (add Redis) when there is a measured need, recorded as a new ADR. Redis is still taught (Month 3, Month 7 project).
