# System Design

## 1. Capacity (single learner — numbers are small on purpose)
| Item | Estimate |
|---|---|
| Users | 1 (design allows ~100 without changes) |
| Requests | < 2,000/day; peak < 5 rps |
| Lessons | ~312 × ~25 KB JSON ≈ 8 MB |
| Evidence records | ~30/day → ~11k/year |
| Mentor messages | ~20/day → ~7k/year, avg 2 KB → 15 MB |
| Radar articles | ~50 fetched/day, ~5 kept → ~20k rows/year with dedupe |
| Total DB after 1 year | < 1 GB |
| LLM calls | ~30–60/day |

Conclusion: one PostgreSQL instance, no cache layer, no queue broker. The interesting engineering is
correctness (time zones, idempotency, gating, evidence), not scale.

## 2. Key data flows

### 2.1 Quiz → evidence → competency
```mermaid
sequenceDiagram
  participant SPA
  participant AS as assessment
  participant AI as ai (LlmGateway)
  participant CO as competency
  participant RV as review
  SPA->>AS: POST /attempts {answers}
  AS->>AS: grade MCQ deterministically
  AS->>AI: grade open answer (structured output, rubric)
  AI-->>AS: {score, confidence, misconceptions[]}
  AS->>AS: persist attempt + EvidenceRecorded (same tx, outbox)
  AS-->>SPA: result + explanation
  AS--)CO: EvidenceRecorded (async after commit)
  CO->>CO: recompute topic mastery + domain level (gates)
  CO--)RV: schedule/adjust recall cards for weak topics
```
If the LLM is down: open answer stored as `PENDING_GRADING`; job retries later; session may still complete.

### 2.2 Daily notification
```mermaid
sequenceDiagram
  participant SCH as scheduler (every minute)
  participant NO as notification
  participant DB
  participant TG as telegram adapter
  SCH->>NO: tick(now)
  NO->>DB: users whose local time ≥ notify time and no intent for (user,DAILY_LESSON,localDate)
  NO->>DB: INSERT intent ON CONFLICT DO NOTHING (unique user,type,local_date)
  NO->>DB: SELECT due intents FOR UPDATE SKIP LOCKED
  NO->>TG: send(intent)
  TG-->>NO: OK | RETRYABLE | PERMANENT | UNKNOWN
  NO->>DB: update status + delivery_attempt row
```

### 2.3 Mentor message
SPA → `POST /mentor/conversations/{id}/messages` → context builder (token-budgeted) → `LlmGateway.stream()`
→ SSE tokens to SPA → final message + usage persisted. Telegram path is identical but non-streaming.

## 3. Failure scenarios
| Failure | Behaviour |
|---|---|
| LLM API down / 429 / budget exhausted | Mentor shows clear message; grading queued; lessons unaffected (pre-generated). |
| Telegram API down | Intents retried with exponential backoff + jitter up to a deadline (e.g., daily notice expires after 3 h); web unaffected. |
| Backend restart mid-send | Intent in `SENDING` older than lease → marked `UNKNOWN` (not resent) for notices; reminders follow same rule. |
| Scheduler runs twice | Unique key prevents duplicate intents; SKIP LOCKED prevents double processing. |
| DST / timezone change | Local times recomputed from IANA zone each tick; a skipped local time (DST gap) fires at next valid minute; repeated hour fires once (unique key per local date). |
| Bad generated lesson | Not published unless validation passes; learner flag → hidden-pending-review option. |
| DB loss | Nightly `pg_dump` + weekly restore test script. |

## 4. Scalability path (if ever needed)
Multi-user → add Redis for rate limiting/session store, extract `radar` worker, read replicas for analytics.
Not built now; documented so the evolution is deliberate (spec: evolutionary architecture).

## 5. Security summary
See SECURITY_DESIGN.md.
