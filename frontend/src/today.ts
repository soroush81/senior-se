import { PROGRAM_DAYS } from './content';

export interface CurriculumDay {
  status: 'NO_START_DATE' | 'NOT_STARTED' | 'ACTIVE' | 'FINISHED';
  /** Today's date in the learner's time zone (YYYY-MM-DD). */
  localDate: string;
  dayNo: number | null;
  weekNo: number | null;
  dayOfWeek: number | null;
}

/** The calendar date (YYYY-MM-DD) of `now` in `timeZone`. */
export function localDate(now: Date, timeZone: string): string {
  // en-CA formats as YYYY-MM-DD.
  return new Intl.DateTimeFormat('en-CA', { timeZone, year: 'numeric', month: '2-digit', day: '2-digit' }).format(now);
}

const toUtcDays = (isoDate: string) => {
  const [y, m, d] = isoDate.split('-').map(Number);
  return Date.UTC(y, m - 1, d) / 86_400_000;
};

/**
 * Position in the 364-day programme: day 1 is the start date, counted in the learner's time zone (AC-4.1).
 * Plain calendar days; skipped sessions are handled by the daily engine later.
 */
export function curriculumDay(now: Date, timeZone: string, startDate: string | null): CurriculumDay {
  const today = localDate(now, timeZone);
  if (!startDate) return { status: 'NO_START_DATE', localDate: today, dayNo: null, weekNo: null, dayOfWeek: null };
  const day = toUtcDays(today) - toUtcDays(startDate) + 1;
  if (day < 1) return { status: 'NOT_STARTED', localDate: today, dayNo: null, weekNo: null, dayOfWeek: null };
  if (day > PROGRAM_DAYS) return { status: 'FINISHED', localDate: today, dayNo: null, weekNo: null, dayOfWeek: null };
  return { status: 'ACTIVE', localDate: today, dayNo: day, weekNo: Math.floor((day - 1) / 7) + 1, dayOfWeek: ((day - 1) % 7) + 1 };
}
