// Data access for the web app (ADR-0011): user data in Supabase (protected by Row Level Security),
// curriculum and lessons as static JSON built from curriculum/ at deploy time.
import type { CurriculumData, LessonDay } from './content';
import { supabase } from './supabase';
import { curriculumDay, type CurriculumDay } from './today';

export type { ContentStatus, CurriculumPhase, CurriculumSession, CurriculumWeek, Lesson, LessonDay, LessonReference, SessionKind } from './content';
export type { CurriculumDay } from './today';

export interface Preferences {
  timezone: string;
  locale: string;
  calendar: 'jalali' | 'gregorian';
  theme: 'auto' | 'light' | 'dark';
  curriculumStartDate: string | null;
  dailyMinutes: number;
}

export interface Me {
  id: string;
  email: string;
  displayName: string;
  preferences: Preferences;
}

export type MeUpdate = Partial<Omit<Preferences, 'curriculumStartDate'>> & {
  displayName?: string;
  curriculumStartDate?: string | null;
};

/** Error with an HTTP-like status (401 bad login, 404 not found, 429 rate limited) and a message to show. */
export class ApiError extends Error {
  readonly status: number;

  constructor(status: number, message: string) {
    super(message);
    this.status = status;
  }
}

interface PreferencesRow {
  user_id: string;
  display_name: string;
  timezone: string;
  locale: string;
  calendar: 'jalali' | 'gregorian';
  theme: 'auto' | 'light' | 'dark';
  curriculum_start_date: string | null;
  daily_minutes: number;
}

const browserTimeZone = () => {
  try {
    return Intl.DateTimeFormat().resolvedOptions().timeZone || 'Europe/Amsterdam';
  } catch {
    return 'Europe/Amsterdam';
  }
};

/** The signed-in user with their preferences (created on first sign-in), or null when signed out. */
export async function fetchMe(): Promise<Me | null> {
  const { data: { session } } = await supabase.auth.getSession();
  if (!session) return null;
  const { data, error } = await supabase.from('preferences').select('*').eq('user_id', session.user.id).maybeSingle();
  if (error) throw new ApiError(500, error.message);
  let row = data as PreferencesRow | null;
  if (!row) {
    const created = await supabase.from('preferences')
      .insert({ user_id: session.user.id, timezone: browserTimeZone() }).select('*').single();
    if (created.error) throw new ApiError(500, created.error.message);
    row = created.data as PreferencesRow;
  }
  const email = session.user.email ?? '';
  return {
    id: session.user.id,
    email,
    displayName: row.display_name || email.split('@')[0],
    preferences: {
      timezone: row.timezone,
      locale: row.locale,
      calendar: row.calendar,
      theme: row.theme,
      curriculumStartDate: row.curriculum_start_date,
      dailyMinutes: row.daily_minutes,
    },
  };
}

export async function login(email: string, password: string): Promise<void> {
  const { error } = await supabase.auth.signInWithPassword({ email, password });
  if (error) {
    const status = error.status === 429 ? 429 : error.status === 400 ? 401 : error.status ?? 0;
    throw new ApiError(status, error.message);
  }
}

export async function logout(): Promise<void> {
  await supabase.auth.signOut();
}

export async function updateMe(update: MeUpdate): Promise<Me> {
  const { data: { session } } = await supabase.auth.getSession();
  if (!session) throw new ApiError(401, 'دوباره وارد شو.');
  const row: Partial<PreferencesRow> & { updated_at: string } = { updated_at: new Date().toISOString() };
  if (update.displayName !== undefined) row.display_name = update.displayName.trim();
  if (update.timezone !== undefined) row.timezone = update.timezone;
  if (update.locale !== undefined) row.locale = update.locale;
  if (update.calendar !== undefined) row.calendar = update.calendar;
  if (update.theme !== undefined) row.theme = update.theme;
  if (update.curriculumStartDate !== undefined) row.curriculum_start_date = update.curriculumStartDate || null;
  if (update.dailyMinutes !== undefined) row.daily_minutes = update.dailyMinutes;
  const { error } = await supabase.from('preferences').update(row).eq('user_id', session.user.id);
  if (error) throw new ApiError(400, error.message);
  const me = await fetchMe();
  if (!me) throw new ApiError(401, 'دوباره وارد شو.');
  return me;
}

/** Checks the current password by signing in with it, then sets the new one. */
export async function changePassword(currentPassword: string, newPassword: string): Promise<void> {
  const { data: { session } } = await supabase.auth.getSession();
  const email = session?.user.email;
  if (!email) throw new ApiError(401, 'دوباره وارد شو.');
  const check = await supabase.auth.signInWithPassword({ email, password: currentPassword });
  if (check.error) throw new ApiError(400, 'رمز فعلی درست نیست.');
  const { error } = await supabase.auth.updateUser({ password: newPassword });
  if (error) throw new ApiError(400, error.message);
}

async function getJson<T>(path: string): Promise<T> {
  const response = await fetch(path, { headers: { Accept: 'application/json' } });
  const type = response.headers.get('Content-Type') ?? '';
  if (response.status === 404 || (response.ok && !type.includes('json'))) throw new ApiError(404, 'پیدا نشد.');
  if (!response.ok) throw new ApiError(response.status, `HTTP ${response.status}`);
  return (await response.json()) as T;
}

export interface Curriculum extends CurriculumData {
  today: CurriculumDay;
}

/** The roadmap plus where "today" is, computed in the learner's time zone. */
export async function fetchCurriculum(prefs: Preferences, now: Date = new Date()): Promise<Curriculum> {
  const data = await getJson<CurriculumData>('/data/curriculum.json');
  return { ...data, today: curriculumDay(now, prefs.timezone, prefs.curriculumStartDate) };
}

export const curriculumQuery = (prefs: Preferences) => ({
  queryKey: ['curriculum', prefs.timezone, prefs.curriculumStartDate],
  queryFn: () => fetchCurriculum(prefs),
  staleTime: 5 * 60_000,
});

export const fetchLesson = (dayNo: number) => getJson<LessonDay>(`/data/lessons/${dayNo}.json`);
