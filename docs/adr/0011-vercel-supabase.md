# ADR-0011: Static web app on Vercel + Supabase (no own server)
Status: Accepted (owner approved in chat, 2026-12-04). Supersedes the stack parts of ADR-0002, ADR-0007
(session auth) and the server parts of ADR-0010. ADR-0001 (modular monolith) no longer applies to running code.

## Context
The owner has no server and does not want to give a card to a cloud provider. Their other app already runs on
Vercel (free) with Supabase (free) for login and data. The curriculum changed to system design only, so lessons
have no code to compile. One user; the data per user is a few settings.

## Decision
- **Web app:** Vite + React + TypeScript SPA, built and served by Vercel as static files (`vercel.json`).
- **Curriculum:** built at deploy time from `curriculum/` into static JSON (`public/data/curriculum.json`,
  `public/data/lessons/<day>.json`) by `frontend/curriculum/build.ts`. The validator (`frontend/curriculum/validate.ts`,
  a port of the Java `CurriculumValidator` + `LessonValidator`) runs first; any problem fails the build, so a broken
  curriculum is never deployed. `npm run curriculum:check` runs it alone (also in CI).
- **Login:** Supabase Auth (email + password). Sign-ups are turned off in the Supabase dashboard; the owner adds
  their user by hand. Password change checks the current password first. Rate limiting is Supabase's.
- **Data:** Supabase Postgres, table `preferences` (`supabase/schema.sql`), protected by Row Level Security: a user
  reads and writes only their own row; `anon` has no access. Tested on plain Postgres with a stub `auth` schema
  (`supabase/test/run.sh`).
- **"Today":** computed in the browser in the user's timezone from the start date (AC-4.1).
- **Config:** `VITE_SUPABASE_URL` and `VITE_SUPABASE_PUBLISHABLE_KEY` in Vercel. The publishable key is public by
  design (it ends up in the browser); security comes from RLS. No secret key is used anywhere.

## Consequences
- Cost $0 on free tiers, nothing to patch or back up ourselves. Supabase pauses free projects after a period without
  activity; logging in regularly avoids it (check the current rule in the Supabase dashboard).
- Lesson content is public (static files, and the repository is public). Accepted: it is not secret.
- Server-only features in the design (Telegram bot, scheduled reminders, audit log, server-side curriculum import)
  need Supabase Edge Functions or another host later; each will need its own decision.
- The Java backend, Docker and Oracle deploy files were removed; they remain in git history.
