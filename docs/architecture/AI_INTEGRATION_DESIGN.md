# AI Integration Design

> **Operating mode (ADR-0009, owner decision): `provider=none`.** The running app makes no LLM calls.
> Grading, mentor answers, lab feedback, radar summaries, reports and lesson generation are done in Claude Code
> sessions through the Agent Bridge API and repo commands. The sections below describe the same schemas, rules and
> safeguards; the "model" columns apply only if an API key is ever configured.

> Claude Code is the **development agent** only. The running application calls an LLM API with its own
> API key (`ANTHROPIC_API_KEY`), billed to that account. Nothing here is free.

## 1. Uses of the LLM
| Feature | Mode | Latency | Default model (configurable) |
|---|---|---|---|
| Mentor chat / review / interviews (web) | streaming | interactive | `claude-opus-5-5` |
| Mentor via Telegram | non-streaming | interactive | `claude-opus-5-5` |
| Open-answer grading | structured output | seconds, async OK | `claude-opus-5-5` |
| Lab step feedback + final scoring | structured output | interactive | `claude-opus-5-5` |
| Lesson generation + critic validation | batch (Message Batches API, 50% price) | offline | `claude-opus-5-5` |
| Radar relevance + Persian summary | structured output, async | offline | `claude-opus-5-5` |
| Monthly report narrative | structured output | offline | `claude-opus-5-5` |

Model per feature is a config property (`ega.ai.features.<feature>.model`, `.effort`). Choosing cheaper
models for high-volume tasks (e.g., Radar) is the owner's decision; costs for each option are in
DEPENDENCIES_AND_COSTS.md.

## 2. Provider abstraction (ADR-0004)
```java
public interface LlmGateway {
  LlmResponse complete(LlmRequest request);                       // sync
  Flux<LlmStreamEvent> stream(LlmRequest request);                // or a callback/Publisher; SSE bridge
  <T> Structured<T> structured(LlmRequest request, Class<T> schemaType); // JSON-schema constrained output
}
record LlmRequest(Feature feature, String model, String effort, List<SystemBlock> system,
                  List<Message> messages, int maxTokens, CachePolicy cache, UUID userId) {}
```
- **AnthropicLlmGateway**: official Anthropic Java SDK (`com.anthropic`), adaptive thinking, `output_config.effort`,
  structured outputs (`output_config.format`), prompt caching (stable system + curriculum context cached),
  streaming, refusal handling (`stop_reason == refusal` → user-friendly message; server-side fallbacks enabled
  where supported), typed error handling (rate limit, overloaded, auth) — exact SDK bindings verified at
  implementation time against the SDK docs, not guessed.
- **OpenAiCompatibleGateway** (later, optional) for other providers.
- **FakeLlmGateway** for tests and for running without a key (returns canned responses, clearly labeled).
- Decorators: `MeteringGateway` (writes `llm_usage` with tokens + cost from a price table in config),
  `BudgetGuardGateway` (soft limit → warning banner, hard limit → `BudgetExceededException`),
  `RedactingLoggingGateway` (logs metadata only, never prompts with personal data at INFO).

## 3. Mentor
### 3.1 Persona & rules (system prompt, versioned in repo `prompts/mentor/*.md`)
Staff-engineer reviewer; Persian prose with English technical terms; challenges weak assumptions; asks
before telling (Socratic first turn for exercises); never claims facts without saying when unsure; separates
"established principle" from "my recommendation"; suggests professional resources by name only from the
reference allowlist.

### 3.2 Context builder (token-budgeted, ~6–10k tokens)
Order (stable → volatile, for cache hits):
1. Frozen system prompt (cached).
2. Curriculum outline of the current phase (cached per phase).
3. Learner snapshot: domain levels + gates, top open gaps (misconceptions), last 5 evidence items, due reviews, current lesson/project/lab step. 
4. Conversation summary (rolling, regenerated every N messages) + last K messages.
5. User message.
A `context_manifests` row records which items were included (ids + token counts) for debuggability.
Retrieval: PostgreSQL full-text search over lessons/notes for "what did we cover about X" — no vector DB in
MVP (pgvector is an easy later addition if FTS proves insufficient).

### 3.3 Review mode (structured output)
```json
{ "correct": [], "incorrect": [], "missing": [], "questionableAssumptions": [],
  "seniorView": "", "staffView": "", "productionImplications": [], "howToImprove": [],
  "score": 0.0, "confidence": 0.0, "misconceptions": [{"topic": "slug", "description": ""}],
  "followUpQuestion": "" }
```
Misconceptions feed `knowledge_gaps` (validated: topic slug must exist).

### 3.4 Anti-spoiler enforcement
Labs and exercises store reference solutions server-side. The context builder includes them **only** when
the session state is `REFERENCE_UNLOCKED`. Prompt also instructs not to solve; a cheap output check flags
responses that contain large code blocks for an exercise not yet attempted.

### 3.5 Prompt injection
Learner-submitted code/text is placed in clearly delimited user content; the mentor has **no tools with side
effects** (it cannot change scores or data). Scores are computed by code from structured outputs, clamped and
gated.

## 4. Grading
- MCQ: deterministic.
- Open answers: rubric (per question) + reference answer → structured `{score 0–1, rubricHits[], confidence, misconceptions[]}`.
- Low confidence (< 0.6) → evidence weight halved and question flagged for re-ask later.
- Calibration set: 20 hand-labelled answers per domain (written during month 1–2) used as an eval for the grader prompt; re-run when prompt/model changes.

## 5. Lesson generation & validation pipeline (ADR-0005)
```mermaid
flowchart LR
  S[Syllabus YAML\nobjectives, topics,\nrequired refs] --> G[Generate\nstructured lesson JSON]
  G --> V1[Schema validation\n13 parts, lengths, Persian/English term check]
  V1 --> V2[Reference check\nURL on allowlisted domain,\nHTTP 200, title match]
  V2 --> V3[Critic pass\nseparate prompt: factual errors,\nunsupported claims, missing trade-offs]
  V3 -->|issues| G
  V3 -->|clean| P[VALIDATED]
  P --> R[Owner/peer spot review\n→ REVIEWED]
```
Rules: lessons may cite only references listed in the syllabus or from allowlisted official domains; any
claim the critic marks "unsupported" must be removed or sourced; code examples compiled in CI (Java snippets
extracted into a test module and compiled with `javac`). Generated text is stored with model id, prompt
version and date. Generated one phase ahead so content adapts to measured gaps.

## 6. Radar summarization
Input: title + feed summary/abstract (+ article text only where the site permits fetching without bypassing
protections). Output: relevance factors (technical significance, adoption, source reliability from registry —
not from the LLM —, Java/Spring, System Design, Architecture relevance), category, Persian summary, why it
matters, implications, recommendation. If the article body couldn't be read: summary marked "based on feed
abstract only".

## 7. Cost controls
Prompt caching on stable prefixes; rolling summaries instead of full history; batch API for offline jobs;
per-feature monthly budget; dashboard shows spend by feature. Usage figures come from API responses, never estimated after the fact.
