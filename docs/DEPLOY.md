# Put the academy online (Vercel + Supabase, free, from a phone)

Cost: $0, no card. Time: about 20 minutes. Same setup as your English-lesson app.
Status: the app was tested in a browser against a local stand-in for Supabase, and the database rules were tested on
plain Postgres. **This guide has not been run on real Supabase/Vercel yet.** The screens below are described from
memory (supabase.com was not reachable from my environment), so names may differ slightly. If a step looks
different, send a screenshot.

## 0. Merge the pull request
GitHub → soroush81/senior-se → Pull requests → #1 → **Merge** (only when the checks are green).
Vercel deploys the `main` branch.

## 1. Create the Supabase project (~5 min)
1. supabase.com → sign in (GitHub login is fine) → **New project**.
2. Name: `ega`. Database password: press **Generate**; you don't need to remember it.
   Region: a European one (e.g. Frankfurt or Ireland). Plan: Free. → **Create**.
3. Wait until the project is ready (1–2 min).

## 2. Create the table (~2 min)
1. Left menu → **SQL Editor** → **New query**.
2. Open [supabase/schema.sql](../supabase/schema.sql) on GitHub → copy all → paste → **Run**.
   You should see "Success. No rows returned". Running it twice is safe.

## 3. Login: only you (~3 min)
1. **Authentication → Sign In / Providers** (or **Settings**): turn **off** "Allow new users to sign up".
   Email provider stays on.
2. **Authentication → Users → Add user → Create new user**: your email + a long password (12+ characters),
   tick **Auto Confirm User** → Create.

## 4. Copy two values (~1 min)
**Project Settings → API** (may be called **Data API** / **API Keys**):
- **Project URL**, like `https://abcd1234.supabase.co`
- **Publishable key** (`sb_publishable_...`; on older projects: the **anon public** key)

Never use the **secret** / **service_role** key here.

## 5. Vercel (~5 min)
1. vercel.com → **Add New → Project** → import `soroush81/senior-se`.
2. Framework: leave as is; Root Directory: leave empty (the repo's `vercel.json` handles the build).
3. **Environment Variables**, before pressing Deploy:
   - `VITE_SUPABASE_URL` = the Project URL
   - `VITE_SUPABASE_PUBLISHABLE_KEY` = the publishable key
4. **Deploy**. Wait ~1–2 min. Copy your address, like `https://senior-se.vercel.app`.

If you added the variables after the first deploy: Deployments → ⋯ → **Redeploy**.

## 6. Tell Supabase your address (~1 min)
Supabase → **Authentication → URL Configuration** → Site URL = your Vercel address → Save.

## 7. First login (~2 min)
1. Open the Vercel address on your phone → log in with the email and password from step 3.
2. **Settings** (تنظیمات): start date **2026-12-05**, timezone **Europe/Amsterdam** → Save.
3. Home shows "today's lesson". Tip: Share → **Add to Home Screen**.

## Good to know
- Updating lessons: I push to the branch, you merge the PR, Vercel rebuilds by itself. A broken lesson fails the
  build, so the old site stays online.
- Free Supabase projects are paused after some time without use (about a week, from memory). Using the app
  regularly avoids it; a paused project can be restored from the dashboard.
- The lesson pages are public files (the repository is public too). Your settings are private (database rules).
- Forgot the password: Supabase → Authentication → Users → your user → set a new password.
