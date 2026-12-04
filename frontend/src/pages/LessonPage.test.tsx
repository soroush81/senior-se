import { render, screen } from '@testing-library/react';
import { DirectionProvider, MantineProvider } from '@mantine/core';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { MemoryRouter, Route, Routes } from 'react-router';
import { afterEach, describe, expect, it, vi } from 'vitest';
import type { LessonDay } from '../api';
import { LessonPage } from './LessonPage';

vi.mock('mermaid', () => ({
  default: {
    initialize: vi.fn(),
    render: vi.fn(async () => ({ svg: '<svg data-testid="mermaid-svg"></svg>' })),
  },
}));

const body = [
  '# Day 3 — GC',
  '',
  'متن درس با [کد](code/GcDemo.java) و [منبع](https://openjdk.org/jeps/439).',
  '',
  '<details><summary>پاسخ</summary>جواب مخفی</details>',
  '',
  '<script>window.hacked = true</script><img src=x onerror="window.hacked = true">',
  '',
  '```mermaid',
  'flowchart LR',
  '  A --> B',
  '```',
  '',
  '| ستون | value |',
  '|---|---|',
  '| a | b |',
].join('\n');

const day: LessonDay = {
  dayNo: 3,
  weekNo: 1,
  dayOfWeek: 3,
  kind: 'CORE',
  sessionTitle: 'GC session',
  topics: ['java.garbage-collection'],
  lesson: {
    ref: 'm01/w01/d03-garbage-collection',
    title: 'Day 3 — Garbage Collection',
    status: 'VALIDATED',
    statusNote: 'منابع خوانده شده؛ هنوز بازبینی انسانی نشده',
    difficulty: 3,
    minutes: 60,
    bodyMd: body,
    references: [{ title: 'JEP 439: Generational ZGC', url: 'https://openjdk.org/jeps/439' }],
    code: { 'code/GcDemo.java': 'public class GcDemo {}\n' },
  },
  previousDay: 2,
  nextDay: 4,
};

function renderAt(path: string, response: { status: number; body?: unknown }) {
  vi.stubGlobal(
    'fetch',
    vi.fn(async () => new Response(response.body ? JSON.stringify(response.body) : null, {
      status: response.status,
      headers: { 'Content-Type': 'application/json' },
    })),
  );
  const client = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  render(
    <DirectionProvider initialDirection="rtl">
      <MantineProvider>
        <QueryClientProvider client={client}>
          <MemoryRouter initialEntries={[path]}>
            <Routes>
              <Route path="/lessons/:dayNo" element={<LessonPage />} />
            </Routes>
          </MemoryRouter>
        </QueryClientProvider>
      </MantineProvider>
    </DirectionProvider>,
  );
}

describe('LessonPage', () => {
  afterEach(() => {
    vi.unstubAllGlobals();
    delete (window as { hacked?: boolean }).hacked;
  });

  it('shows the lesson with its quality status, references, code and diagram', async () => {
    renderAt('/lessons/3', { status: 200, body: day });

    expect(await screen.findByRole('heading', { level: 2, name: 'Day 3 — Garbage Collection' })).toBeInTheDocument();
    expect(screen.getByText('اعتبارسنجی‌شده')).toBeInTheDocument();
    expect(screen.getByText(/هنوز بازبینی انسانی نشده/)).toBeInTheDocument();

    expect(screen.getByRole('link', { name: 'JEP 439: Generational ZGC' })).toHaveAttribute('href', 'https://openjdk.org/jeps/439');
    expect(screen.getByRole('link', { name: 'منبع' })).toHaveAttribute('rel', 'noopener noreferrer');

    const codeLink = screen.getByRole('link', { name: 'کد' });
    expect(codeLink).toHaveAttribute('href', '#lesson-code-GcDemo-java');
    expect(document.getElementById('lesson-code-GcDemo-java')).toHaveTextContent('public class GcDemo');

    expect(screen.getByText('پاسخ').tagName).toBe('SUMMARY');
    expect(screen.getByRole('table')).toBeInTheDocument();
    expect(await screen.findByTestId('mermaid-svg')).toBeInTheDocument();

    expect(screen.getAllByRole('link', { name: /روز ۲/ })[0]).toHaveAttribute('href', '/lessons/2');
    expect(screen.getAllByRole('link', { name: /روز ۴/ })[0]).toHaveAttribute('href', '/lessons/4');
  });

  it('strips scripts and event handlers from lesson HTML', async () => {
    renderAt('/lessons/3', { status: 200, body: day });
    await screen.findByRole('heading', { level: 2 });
    expect(document.querySelector('script')).toBeNull();
    expect(document.querySelector('[onerror]')).toBeNull();
    expect((window as { hacked?: boolean }).hacked).toBeUndefined();
  });

  it('explains a session whose content is not written yet', async () => {
    renderAt('/lessons/300', {
      status: 200,
      body: { ...day, dayNo: 300, lesson: null, sessionTitle: 'Later session', topics: ['arch.ddd'] },
    });
    expect(await screen.findByText('محتوای این جلسه هنوز آماده نشده')).toBeInTheDocument();
    expect(screen.getByRole('heading', { level: 2, name: 'Later session' })).toBeInTheDocument();
  });

  it('rejects days outside the programme', async () => {
    renderAt('/lessons/999', { status: 404 });
    expect(await screen.findByText('این روز در برنامه وجود ندارد.')).toBeInTheDocument();
  });
});
