export interface SystemInfo {
  name: string;
  version: string;
  serverTimeUtc: string;
  defaultTimezone: string;
  localTimeInDefaultZone: string;
  aiProvider: string;
}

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
  role: 'ADMIN' | 'LEARNER';
  mustChangePassword: boolean;
  preferences: Preferences;
}

export type MeUpdate = Partial<Omit<Preferences, 'curriculumStartDate'>> & {
  displayName?: string;
  curriculumStartDate?: string;
};

/** Error with the HTTP status and the RFC 9457 problem `detail`, if any. */
export class ApiError extends Error {
  readonly status: number;

  constructor(status: number, message: string) {
    super(message);
    this.status = status;
  }
}

function readCookie(name: string): string | undefined {
  return document.cookie
    .split('; ')
    .find((c) => c.startsWith(`${name}=`))
    ?.slice(name.length + 1);
}

/** Makes sure the XSRF-TOKEN cookie exists (Spring Security sets it on this call). */
async function ensureCsrf(): Promise<string> {
  let token = readCookie('XSRF-TOKEN');
  if (!token) {
    await fetch('/api/v1/auth/csrf', { credentials: 'same-origin' });
    token = readCookie('XSRF-TOKEN');
  }
  return token ? decodeURIComponent(token) : '';
}

async function request<T>(method: string, path: string, body?: unknown): Promise<T> {
  const headers: Record<string, string> = { Accept: 'application/json' };
  if (method !== 'GET') {
    headers['X-XSRF-TOKEN'] = await ensureCsrf();
  }
  if (body !== undefined) {
    headers['Content-Type'] = 'application/json';
  }
  const response = await fetch(path, {
    method,
    headers,
    credentials: 'same-origin',
    body: body === undefined ? undefined : JSON.stringify(body),
  });
  if (!response.ok) {
    let detail = `HTTP ${response.status}`;
    try {
      const problem = (await response.json()) as { detail?: string; title?: string };
      detail = problem.detail ?? problem.title ?? detail;
    } catch {
      // no JSON body
    }
    throw new ApiError(response.status, detail);
  }
  if (response.status === 204) {
    return undefined as T;
  }
  return (await response.json()) as T;
}

export const fetchSystemInfo = () => request<SystemInfo>('GET', '/api/v1/system/info');

/** Returns null when not logged in. */
export async function fetchMe(): Promise<Me | null> {
  try {
    return await request<Me>('GET', '/api/v1/me');
  } catch (e) {
    if (e instanceof ApiError && e.status === 401) {
      return null;
    }
    throw e;
  }
}

export async function login(email: string, password: string): Promise<void> {
  await request<void>('POST', '/api/v1/auth/login', { email, password });
}

export const logout = () => request<void>('POST', '/api/v1/auth/logout');

export const updateMe = (update: MeUpdate) => request<Me>('PATCH', '/api/v1/me', update);

export const changePassword = (currentPassword: string, newPassword: string) =>
  request<void>('POST', '/api/v1/me/password', { currentPassword, newPassword });

export type SessionKind = 'CORE' | 'LAB' | 'REVIEW' | 'EXAM' | 'PROJECT';
export type ContentStatus = 'SYLLABUS' | 'DRAFT' | 'VALIDATED' | 'REVIEWED';

export interface CurriculumSession {
  dayNo: number;
  dayOfWeek: number;
  kind: SessionKind;
  title: string;
  estMinutes: number;
  difficulty: number;
  lessonRef: string | null;
  contentStatus: ContentStatus;
  topics: string[];
}

export interface CurriculumWeek {
  week: number;
  theme: string;
  sessions: CurriculumSession[];
}

export interface CurriculumPhase {
  month: number;
  slug: string;
  title: string;
  titleFa: string;
  difficulty: number;
  objectives: string[];
  targets: Record<string, number>;
  project: string | null;
  weeks: CurriculumWeek[];
}

export interface CurriculumDay {
  status: 'NO_START_DATE' | 'NOT_STARTED' | 'ACTIVE' | 'FINISHED';
  localDate: string;
  dayNo: number | null;
  weekNo: number | null;
  dayOfWeek: number | null;
}

export interface Curriculum {
  version: string;
  today: CurriculumDay;
  phases: CurriculumPhase[];
}

export const fetchCurriculum = () => request<Curriculum>('GET', '/api/v1/curriculum');

export interface LessonReference {
  title: string;
  url: string;
}

export interface Lesson {
  ref: string;
  title: string;
  status: Exclude<ContentStatus, 'SYLLABUS'>;
  statusNote: string | null;
  difficulty: number;
  minutes: number;
  bodyMd: string;
  references: LessonReference[];
  /** Lesson code files by their path in the lesson (e.g. `code/GcDemo.java`). */
  code: Record<string, string>;
}

export interface LessonDay {
  dayNo: number;
  weekNo: number;
  dayOfWeek: number;
  kind: SessionKind;
  sessionTitle: string;
  topics: string[];
  lesson: Lesson | null;
  previousDay: number | null;
  nextDay: number | null;
}

export const fetchLesson = (dayNo: number) => request<LessonDay>('GET', `/api/v1/lessons/${dayNo}`);
