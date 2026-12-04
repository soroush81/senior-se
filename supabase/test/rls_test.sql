-- Checks schema.sql's Row Level Security on plain PostgreSQL with a minimal stand-in for Supabase's
-- auth schema and roles. Run: supabase/test/run.sh (needs Docker). Fails with an exception on any violation.
\set ON_ERROR_STOP on
create role anon nologin;
create role authenticated nologin;
create schema auth;
create table auth.users (id uuid primary key);
create function auth.uid() returns uuid language sql stable as
  $$ select nullif(current_setting('request.jwt.claim.sub', true), '')::uuid $$;
grant usage on schema auth to anon, authenticated;
grant usage on schema public to anon, authenticated;
insert into auth.users values ('11111111-1111-1111-1111-111111111111'), ('22222222-2222-2222-2222-222222222222');

\i /schema.sql
\i /schema.sql

-- User 1 creates and updates their own row.
set role authenticated;
set request.jwt.claim.sub = '11111111-1111-1111-1111-111111111111';
insert into public.preferences (display_name) values ('one');
update public.preferences set curriculum_start_date = '2026-12-05', timezone = 'Asia/Tehran';
do $$ begin
  if (select count(*) from public.preferences) <> 1 then raise exception 'user 1 should see exactly one row'; end if;
end $$;

-- User 2 cannot see, change or forge user 1's row.
set request.jwt.claim.sub = '22222222-2222-2222-2222-222222222222';
do $$ begin
  if (select count(*) from public.preferences) <> 0 then raise exception 'user 2 must not see user 1'; end if;
end $$;
update public.preferences set display_name = 'hacked';
do $$ begin
  begin
    insert into public.preferences (user_id, display_name) values ('11111111-1111-1111-1111-111111111111', 'forged');
    raise exception 'forged insert was allowed';
  exception when insufficient_privilege or unique_violation then null;
  end;
end $$;

-- Anonymous visitors get nothing.
set role anon;
do $$ begin
  begin
    perform 1 from public.preferences;
    raise exception 'anon could read preferences';
  exception when insufficient_privilege then null;
  end;
end $$;

-- Invalid values are rejected.
set role authenticated;
set request.jwt.claim.sub = '11111111-1111-1111-1111-111111111111';
do $$ begin
  begin
    update public.preferences set daily_minutes = 5;
    raise exception 'daily_minutes 5 was accepted';
  exception when check_violation then null;
  end;
end $$;

reset role;
do $$ begin
  if (select display_name from public.preferences where user_id = '11111111-1111-1111-1111-111111111111') <> 'one'
  then raise exception 'user 1 row was changed by user 2'; end if;
end $$;
select 'RLS checks passed' as result;
