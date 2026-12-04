# ADR-0005: Curriculum-as-code and offline lesson generation
Status: Proposed · Date: 2026-12-04

## Context
~312 deep lessons; quality > quantity; no invented facts; learner can't validate unknown material.

## Decision
- Syllabus (phases, weeks, sessions, objectives, topics, prerequisites, required references) in versioned YAML under `curriculum/`, reviewed via Git PRs.
- Lessons generated offline by a CLI (batch API), validated by a pipeline (schema → references → critic → compile code snippets), stored as structured JSON with status and provenance; published only when VALIDATED.
- Generated one phase ahead so content adapts to measured gaps.

## Alternatives
- Live generation per day: cheaper upfront, but unvalidated content and inconsistent quality.
- Fully hand-written: highest quality, infeasible for one person.

## Consequences
+ Reproducible, reviewable, diffable content; cost known in advance. − Upfront generation cost and a review workload; an error can still slip through → flagging + re-review loop.
