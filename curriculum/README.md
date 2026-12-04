# Curriculum (curriculum-as-code, ADR-0005)

- `curriculum.yaml` — manifest: `version`, month files, topic catalog. **Bump `version` on any change** to
  `syllabus/` or `topics.yaml`; the importer refuses changed content under an already-imported version.
- `syllabus/mNN.yaml` — one file per month: objectives, target domain levels, project, weeks, and 7 sessions
  per week (days 1–5 `CORE`/`PROJECT`/`EXAM`, day 6 `LAB`/`EXAM`, day 7 `REVIEW`/`EXAM`).
  Optional per session: `lesson` (path under `lessons/` without `.md`), `contentStatus`, `estMinutes`, `difficulty`.
- `topics.yaml` — topic catalog (slug, competency domain, level 1–5, prerequisites; must be a DAG).
  Quote titles: they are YAML flow maps, so a comma would otherwise split the value.
- `lessons/` — lesson files (Markdown + rendered HTML) and their code.

The app validates and imports this directory at startup (idempotent: an unchanged version is a no-op) and on
`POST /api/v1/admin/curriculum/import`. Validation rules: `CurriculumValidator`; tests run them against this
directory (`CurriculumValidatorTest`), so CI fails on a broken syllabus.
