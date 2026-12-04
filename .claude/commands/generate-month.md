---
description: Write the lessons for a month (or week) of the curriculum, from sources actually read
argument-hint: <month number, e.g. 1> [week number]
---

Write the lessons for month $ARGUMENTS of the Engineering Growth Academy curriculum.

Rules (non-negotiable):
- Read `docs/curriculum/LESSON_FORMAT.md`, ADR-0005, ADR-0009, ADR-0010 and an existing lesson
  (e.g. `curriculum/lessons/m01/w01/d01-what-is-system-design.md`) first. Match their structure and tone:
  Persian prose, English technical terms, 60 minutes per day.
- Only cite sources you actually fetched and read in this session, on hosts in `curriculum/sources.yaml`.
  Never invent URLs, titles, numbers, quotes or benchmark results. If a source can't be read, leave the claim out
  and say so in `statusNote`. Adding a host to `sources.yaml` needs the owner's approval.
- No code lessons (owner decision 2026-12-04: system-design focus). Part ۶ is a design walkthrough on paper
  (diagram, numbers, trade-offs) with a worked answer in <details>. Label invented scenario numbers as assumptions.
- `status: VALIDATED` only when every claim was checked against a read source; otherwise `DRAFT`.
  Never `REVIEWED` (only the owner sets that).
- No paid API calls.

Steps, per week:
1. Take the sessions from `curriculum/syllabus/mNN.yaml`; add `lesson: mNN/wNN/dNN-slug` to each.
2. Read the sources, write the lesson files under `curriculum/lessons/mNN/wNN/`.
3. Bump `version` in `curriculum/curriculum.yaml`.
4. Run `cd backend && mvn -B verify` (validator, code compile, import test). Fix every problem.
5. Optionally render previews: `python3 tools/render_lesson.py curriculum/lessons/mNN/wNN/*.md`.
6. Commit per week and push to the working branch; tell the owner what was VALIDATED and what stayed DRAFT, and why.
