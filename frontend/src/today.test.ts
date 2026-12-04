// @vitest-environment node
import { describe, expect, it } from 'vitest';
import { curriculumDay, localDate } from './today';

describe('curriculumDay', () => {
  // 2026-12-05 21:00 UTC: already Dec 6 in Tehran (UTC+3:30), still Dec 5 in New York (UTC−5).
  const instant = new Date('2026-12-05T21:00:00Z');

  it('counts "today" in the learner time zone (AC-4.1)', () => {
    expect(localDate(instant, 'Asia/Tehran')).toBe('2026-12-06');
    expect(localDate(instant, 'America/New_York')).toBe('2026-12-05');
    expect(curriculumDay(instant, 'Asia/Tehran', '2026-12-05')).toMatchObject({ status: 'ACTIVE', dayNo: 2 });
    expect(curriculumDay(instant, 'America/New_York', '2026-12-05')).toMatchObject({ status: 'ACTIVE', dayNo: 1 });
  });

  it('maps day numbers to weeks and days of the week', () => {
    expect(curriculumDay(new Date('2026-12-12T12:00:00Z'), 'Europe/Amsterdam', '2026-12-05'))
      .toMatchObject({ dayNo: 8, weekNo: 2, dayOfWeek: 1 });
  });

  it('handles no start date, not started and finished', () => {
    expect(curriculumDay(instant, 'Europe/Amsterdam', null).status).toBe('NO_START_DATE');
    expect(curriculumDay(instant, 'Europe/Amsterdam', '2026-12-10').status).toBe('NOT_STARTED');
    expect(curriculumDay(instant, 'Europe/Amsterdam', '2025-12-01').status).toBe('FINISHED');
    expect(curriculumDay(new Date('2027-12-03T12:00:00Z'), 'Europe/Amsterdam', '2026-12-05'))
      .toMatchObject({ status: 'ACTIVE', dayNo: 364, weekNo: 52, dayOfWeek: 7 });
  });

  it('is not shifted by daylight saving time', () => {
    // Europe/Amsterdam changes to summer time on 2027-03-28.
    expect(curriculumDay(new Date('2027-03-29T08:00:00Z'), 'Europe/Amsterdam', '2027-03-27').dayNo).toBe(3);
  });
});
