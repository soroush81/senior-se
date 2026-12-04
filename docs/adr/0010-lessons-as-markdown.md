# ADR-0010: Lessons are Markdown files with YAML front matter (not lesson JSON)
Status: Accepted (M3, 2026-12-04). Refines ADR-0005 and the M3 row of the implementation plan. Amended by ADR-0011: no code files; validated at build time by `frontend/curriculum/validate.ts`, served as static JSON.

## Context
The plan described a "lesson JSON schema". Lessons are long Persian prose with English terms, tables, code and
diagrams. They are written in Claude Code sessions and reviewed by the owner in pull requests on a phone.
Escaped Markdown inside JSON is hard to write and almost impossible to review in a diff.

## Decision
- One lesson = `curriculum/lessons/<month>/<week>/<dNN-slug>.md`: YAML front matter (metadata) + Markdown body.
  Code files sit next to it under `code/` and are listed in the front matter.
- The format is checked by `LessonValidator` when the curriculum is loaded (startup and admin import). Any problem
  stops the import; the active version stays in place. Rules: `docs/curriculum/LESSON_FORMAT.md`.
- The server stores the validated Markdown per curriculum version (`curriculum.lessons`) and serves it as is;
  the web app renders it (sanitized). The checksum covers lessons and code, so any change needs a version bump.
- All lesson Java files are compiled by a test (`LessonCodeCompilesTest`); they are never run by the app.
- Reference URLs are restricted to hosts in `curriculum/sources.yaml`. The app does not fetch them (no network at
  import). That a source was actually read is checked when the lesson is written (`/generate-month`), and recorded in
  the lesson's `status`/`statusNote`.

## Consequences
- Easy to write and review; diffs are readable. Same file renders on GitHub, in the app and offline
  (`tools/render_lesson.py`).
- Structure is enforced by code, not by a JSON schema; the rules live in one class with tests.
