# Lesson format (M3)

A lesson is `curriculum/lessons/<mNN>/<wNN>/<dNN-slug>.md`, linked from its session in `syllabus/mNN.yaml`
(`lesson: m01/w01/d03-latency-throughput`). Decision: ADR-0010. Checked by `frontend/curriculum/validate.ts` (ADR-0011) on every build; any problem fails the build.

## Front matter
```yaml
---
id: m01-w01-d03            # = first 11 chars of the ref, "/" -> "-"
title: "Day 3 — ..."        # quote titles (commas/colons)
kind: CORE                 # = the session's kind
status: VALIDATED          # DRAFT | VALIDATED | REVIEWED (shown on the lesson page)
statusNote: "..."          # required unless DRAFT: what was checked and what was not
difficulty: 3              # 1..5
minutes: 60                # 15..240
topics: [sd.latency-throughput]     # exactly the session's topics
code: []                   # always empty: lessons have no code (system-design track)
references:                # https, host listed in curriculum/sources.yaml
  - {title: "SRE book: Service Level Objectives", url: https://sre.google/sre-book/service-level-objectives/}
---
```

## Body
- Starts with `# <title>`.
- **CORE** lessons have the 13 parts, once each, in order: `## ۱.` … `## ۱۳.` (Persian digits).
  `## ۰.` (review) and `## ۱۴.` (journal) are allowed. At least 2 references unless DRAFT, and every reference
  appears in part ۱۲ (sources).
- Every URL in the body is a declared reference, and every reference is used in the body.
- Part ۶ is a design walkthrough on paper. No code files and no `](code/` links (the validator rejects them).
- Diagrams: ```` ```mermaid ```` blocks; the first word must be a mermaid diagram type (`flowchart`, `sequenceDiagram`, …).
- Raw HTML: only what GitHub allows (e.g. `<details><summary>` for hidden answers); anything else is stripped.

## Status meaning
| status | meaning |
|---|---|
| DRAFT | written, not checked; shown with a warning |
| VALIDATED | sources were read in the writing session, claims match them |
| REVIEWED | the owner reviewed it |

## Changing a lesson
Edit the file, bump `version` in `curriculum/curriculum.yaml`, run `cd frontend && npm run curriculum:check && npm test`.
Merging to the deployed branch makes Vercel rebuild; the site then serves the new version.
