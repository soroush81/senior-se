# Lesson format (M3)

A lesson is `curriculum/lessons/<mNN>/<wNN>/<dNN-slug>.md`, linked from its session in `syllabus/mNN.yaml`
(`lesson: m01/w01/d03-garbage-collection`). Decision: ADR-0010. Checked by `LessonValidator` on every import.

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
topics: [java.garbage-collection]   # exactly the session's topics
code: []                   # lessons have no code (system-design track); if ever used: .java files, compiled in a test
references:                # https, host listed in curriculum/sources.yaml
  - {title: "JEP 439: Generational ZGC", url: https://openjdk.org/jeps/439}
---
```

## Body
- Starts with `# <title>`.
- **CORE** lessons have the 13 parts, once each, in order: `## ۱.` … `## ۱۳.` (Persian digits).
  `## ۰.` (review) and `## ۱۴.` (journal) are allowed. At least 2 references unless DRAFT, and every reference
  appears in part ۱۲ (sources).
- Every URL in the body is a declared reference, and every reference is used in the body.
- Part ۶ is a design walkthrough (no code). Code links `](code/X.java)` are still supported but not used.
- Diagrams: ```` ```mermaid ```` blocks; the first word must be a mermaid diagram type (`flowchart`, `sequenceDiagram`, …).
- Raw HTML: only what GitHub allows (e.g. `<details><summary>` for hidden answers); anything else is stripped.

## Status meaning
| status | meaning |
|---|---|
| DRAFT | written, not checked; shown with a warning |
| VALIDATED | sources were read in the writing session, claims match them, code compiled/ran where noted |
| REVIEWED | the owner reviewed it |

## Changing a lesson
Edit the file, bump `version` in `curriculum/curriculum.yaml`, run `mvn verify` (validator + code compile).
The next start (or `POST /api/v1/admin/curriculum/import`) imports the new version.
