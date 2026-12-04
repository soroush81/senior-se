# Adaptive Learning Engine

## 1. Knowledge model
- **Domains (11)**: Java, Spring Boot, CS, Databases, Architecture, Distributed Systems, System Design,
  Infrastructure, Performance, Security, Technical Leadership.
- **Topics (~250)**: fine-grained (e.g., `db.isolation-levels`, `dist.idempotency`), each in one domain,
  with a prerequisite graph (DAG) and a `level_hint` (which domain level it supports: 2, 3, 4 or 5).
- **Evidence**: append-only facts: `(topic, source_type, score 0–1, difficulty 1–5, confidence, occurred_at)`.

## 2. Topic mastery
Per (user, topic) a mastery value `m ∈ [0,1]` updated from evidence with an exponentially-weighted,
difficulty-aware rule:
```
w = typeWeight(source) × confidence × difficultyFactor(d)
m ← m + α·w·(score − m)            α = 0.3 (tunable)
```
Type weights (initial, tunable after month 1 with real data):

| Source | Weight | Rationale |
|---|---|---|
| Lesson read | 0 (only "exposure" flag) | reading ≠ competency |
| Self-assessment | 0.1 | biased |
| Daily MCQ | 0.4 | recall, shallow |
| Open answer (LLM-graded) | 0.6 × confidence | reasoning |
| Spaced review recall | 0.5 | retention |
| Exercise / code review | 0.8 | application |
| Lab (SD/Arch) step & final | 1.0 | synthesis |
| Project milestone | 1.0 | real work |
| Exam / quarterly simulation | 1.2 | under pressure, broad |

Retention decay: when a topic's review cards are overdue, displayed mastery decays with FSRS retrievability
(we don't delete evidence, we discount stale knowledge).

## 3. Domain level 0–5 with gates
`raw = Σ(mastery × topicImportance) / Σ(topicImportance)` over topics in the domain *covered so far*, mapped
to 0–5, then **capped by gates**:

| Level | Gate (all required) |
|---|---|
| 1 Basic awareness | exposure to ≥ 1 lesson in domain |
| 2 Foundational | ≥ 60% MCQ/open-answer average on level-2 topics, ≥ 10 evidence items |
| 3 Practical | gate 2 + ≥ 2 passed exercises/code reviews (score ≥ 0.7) in domain |
| 4 Advanced | gate 3 + lab or project score ≥ 0.7 involving the domain + retention ≥ 85% on its reviews over 30 days |
| 5 Senior mastery | gate 4 + quarterly/final simulation score ≥ 0.8 in domain + no open gap on level-4/5 topics |

`level = min(mapped(raw), highestPassedGate)`. Shown with one decimal and the failing gate ("Level 3.0 —
for 4 you need: a lab score ≥ 0.7"). No manual override in UI. Fully unit-tested with fixtures.

## 4. Spaced repetition & active recall
- Cards come from each lesson's key takeaways + interview questions (generated with the lesson, validated).
- Scheduler: **FSRS** (open-spaced-repetition algorithm, default parameters; personalised fitting later once
  ≥ 1,000 reviews exist). SM-2 kept as fallback implementation behind the same interface.
- Daily review block ≤ 5 min (≈ 8–12 cards); overflow → buffer day.
- Answers are typed or self-rated (Again/Hard/Good/Easy); typed answers for "core" cards are LLM-checked.

## 5. Gap detection
Gap opened when any of: two failures on a topic within 14 days; mentor review returns a misconception;
recall lapse twice; self-rating ≫ measured (over-confidence flag). Each gap stores the misconception text.

## 6. Repeated-failure protocol (spec §7)
State machine per gap:
```
OPEN → DIAGNOSE (mentor asks 1–2 probing questions → identifies misconception)
     → PREREQUISITE (check prerequisite topics' mastery; if < 0.5 → explain that prerequisite)
     → REMEDIAL (insert 15-min remedial block into next session; plan_adjustments row)
     → SIMPLER_EXERCISE (difficulty −1)
     → REASSESS (new question, unseen)
     → RAMP (difficulty back to target over 2 attempts) → CLOSED
```
Any failure in REASSESS loops back to DIAGNOSE (max 2 loops, then flagged on dashboard for a dedicated
review day).

## 7. Adaptive difficulty & schedule
- Question difficulty chosen at `target = round(1 + 4·m)` ± 1 for the topic.
- Session timeline scaling: difficulty 4–5 lessons → lesson 25 / practice 15 / exercise 10 / quiz 5 / review 3 / journal 2; remedial insertions take from the practice block; review overflow moves to buffer day. Total stays 60 min.
- Strong performance (mastery ≥ 0.85 on all lesson topics before the lesson — e.g., from diagnostic) → lesson offered as "fast track" (quiz-first; if passed, session shortened and time given to labs).

## 8. Recommendations (MVP = rules, later = ranking)
Candidates: overdue reviews, open gaps in REMEDIATING, weakest domain vs. phase expectation, unfinished
project milestone, System Design practice if SD < expected. Score = urgency × importance × (priority boost
for SD/Architecture per spec). Show top 3 with the reason.

## 9. Expected trajectory (for honest reporting)
Each phase defines expected domain levels at its end (e.g., after M4: Architecture ≥ 3). Monthly report compares
actual vs expected and says so plainly when behind.
