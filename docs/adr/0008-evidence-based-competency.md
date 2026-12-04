# ADR-0008: Evidence-based competency model with gates; FSRS for spaced repetition
Status: Proposed · Date: 2026-12-04

## Decision
Competency = f(append-only evidence) with type weights, LLM confidence weighting, retention decay and hard gates per level (see ADAPTIVE_LEARNING_DESIGN). No manual override. Spaced repetition uses FSRS (open algorithm) with default parameters; SM-2 fallback behind the same interface.

## Alternatives
Simple percentage of completed lessons (inflates, rewards reading); Bayesian Knowledge Tracing / IRT (better statistically but needs data we don't have yet — possible later).

## Consequences
+ Scores are explainable ("why am I a 3?") and hard to inflate. − Weights are initial guesses → tuned after month 1 with real data; changes recorded as ADR updates.
