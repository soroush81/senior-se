import { render, screen, within } from '@testing-library/react';
import { DirectionProvider, MantineProvider } from '@mantine/core';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { MemoryRouter } from 'react-router';
import { afterEach, describe, expect, it, vi } from 'vitest';
import type { Curriculum, CurriculumPhase, Me } from '../api';

let current: Curriculum;
vi.mock('../api', async (importOriginal) => ({
  ...(await importOriginal<typeof import('../api')>()),
  curriculumQuery: () => ({ queryKey: ['curriculum'], queryFn: async () => current }),
}));
const { RoadmapPage } = await import('./RoadmapPage');

const me = {
  id: 'u1', email: 'owner@example.test', displayName: 'Owner',
  preferences: { timezone: 'Europe/Amsterdam', locale: 'fa', calendar: 'jalali', theme: 'auto', curriculumStartDate: null, dailyMinutes: 60 },
} satisfies Me;

function phase(month: number, firstWeek: number, weeks: number): CurriculumPhase {
  return {
    month,
    slug: `m${month}`,
    title: `Month ${month}`,
    titleFa: `ماه نمونه ${month}`,
    difficulty: 3,
    objectives: [`هدف ${month}`],
    targets: { CS: 2.5 },
    project: null,
    weeks: Array.from({ length: weeks }, (_, i) => {
      const week = firstWeek + i;
      return {
        week,
        theme: `Theme ${week}`,
        sessions: Array.from({ length: 7 }, (_, d) => ({
          dayNo: (week - 1) * 7 + d + 1,
          dayOfWeek: d + 1,
          kind: d === 5 ? ('LAB' as const) : d === 6 ? ('REVIEW' as const) : ('CORE' as const),
          title: `Session ${(week - 1) * 7 + d + 1}`,
          estMinutes: 60,
          difficulty: 3,
          lessonRef: null,
          contentStatus: week === 1 ? ('VALIDATED' as const) : ('SYLLABUS' as const),
          topics: [],
        })),
      };
    }),
  };
}

function curriculum(today: Curriculum['today']): Curriculum {
  return { version: '2026.12.1', today, phases: [phase(1, 1, 4), phase(2, 5, 5)] };
}

function renderWith(data: Curriculum) {
  current = data;
  const client = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  render(
    <DirectionProvider initialDirection="rtl">
      <MantineProvider>
        <QueryClientProvider client={client}>
          <MemoryRouter>
            <RoadmapPage me={me} />
          </MemoryRouter>
        </QueryClientProvider>
      </MantineProvider>
    </DirectionProvider>,
  );
}

afterEach(() => vi.unstubAllGlobals());

describe('RoadmapPage', () => {
  it('opens the current month and week and marks today', async () => {
    renderWith(curriculum({ status: 'ACTIVE', localDate: '2026-12-13', dayNo: 9, weekNo: 2, dayOfWeek: 2 }));
    expect(await screen.findByText(/امروز: روز ۹ از ۳۶۴/)).toBeInTheDocument();
    const today = screen.getByTestId('session-9');
    expect(today).toHaveAttribute('aria-current', 'date');
    expect(within(today).getByText('Session 9')).toBeInTheDocument();
    expect(within(today).getByText('امروز')).toBeInTheDocument();
    expect(screen.getByText(/ماه ۱ — ماه نمونه 1/)).toBeInTheDocument();
    expect(screen.getByText(/ماه ۲ — ماه نمونه 2/)).toBeInTheDocument();
  });

  it('asks for a start date when none is set', async () => {
    renderWith(curriculum({ status: 'NO_START_DATE', localDate: '2026-12-04', dayNo: null, weekNo: null, dayOfWeek: null }));
    expect(await screen.findByText('تاریخ شروع تنظیم نشده')).toBeInTheDocument();
    expect(screen.queryByText('امروز')).not.toBeInTheDocument();
  });

  it('labels session kinds and ready content', async () => {
    renderWith(curriculum({ status: 'ACTIVE', localDate: '2026-12-05', dayNo: 1, weekNo: 1, dayOfWeek: 1 }));
    const day6 = await screen.findByTestId('session-6');
    expect(within(day6).getByText('آزمایشگاه')).toBeInTheDocument();
    expect(within(day6).getByText('محتوا آماده')).toBeInTheDocument();
    expect(within(day6).getByRole('link', { name: 'Session 6' })).toHaveAttribute('href', '/lessons/6');
  });
});
