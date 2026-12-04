-- Engineering Growth Academy: Supabase schema (ADR-0011). Paste into Supabase → SQL Editor → Run.
-- Safe to run again. Lesson content is not stored here: it is built from curriculum/ into static files.
-- Security: Row Level Security; a signed-in user can only read and write their own rows. Nothing is open to anon.

create table if not exists public.preferences (
  user_id               uuid primary key default auth.uid() references auth.users (id) on delete cascade,
  display_name          text not null default '' check (char_length(display_name) <= 80),
  timezone              text not null default 'Europe/Amsterdam' check (char_length(timezone) between 1 and 64),
  locale                text not null default 'fa' check (locale in ('fa', 'en')),
  calendar              text not null default 'jalali' check (calendar in ('jalali', 'gregorian')),
  theme                 text not null default 'auto' check (theme in ('auto', 'light', 'dark')),
  curriculum_start_date date,
  daily_minutes         integer not null default 60 check (daily_minutes between 15 and 240),
  updated_at            timestamptz not null default now()
);

alter table public.preferences enable row level security;

drop policy if exists "read own preferences" on public.preferences;
create policy "read own preferences" on public.preferences
  for select to authenticated using ((select auth.uid()) = user_id);

drop policy if exists "insert own preferences" on public.preferences;
create policy "insert own preferences" on public.preferences
  for insert to authenticated with check ((select auth.uid()) = user_id);

drop policy if exists "update own preferences" on public.preferences;
create policy "update own preferences" on public.preferences
  for update to authenticated using ((select auth.uid()) = user_id) with check ((select auth.uid()) = user_id);

revoke all on public.preferences from anon;
grant select, insert, update on public.preferences to authenticated;
