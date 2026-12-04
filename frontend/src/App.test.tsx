import { fireEvent, render, screen, waitFor } from '@testing-library/react';
import { DirectionProvider, MantineProvider } from '@mantine/core';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { MemoryRouter } from 'react-router';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import type { Curriculum, Me } from './api';

const me: Me = {
  id: '00000000-0000-0000-0000-000000000001',
  email: 'owner@example.test',
  displayName: 'Owner',
  preferences: {
    timezone: 'Europe/Amsterdam',
    locale: 'fa',
    calendar: 'jalali',
    theme: 'auto',
    curriculumStartDate: '2026-12-05',
    dailyMinutes: 60,
  },
};

const curriculum: Curriculum = {
  version: '2026.12.3',
  today: { status: 'ACTIVE', localDate: '2026-12-05', dayNo: 1, weekNo: 1, dayOfWeek: 1 },
  phases: [{
    month: 1, slug: 'sd', title: 'SD', titleFa: 'مبانی', difficulty: 2, objectives: [], targets: {}, project: null,
    weeks: [{
      week: 1, theme: 'Thinking in Systems',
      sessions: [{
        dayNo: 1, dayOfWeek: 1, kind: 'CORE', title: 'What system design is', estMinutes: 60, difficulty: 2,
        lessonRef: 'm01/w01/d01-x', contentStatus: 'VALIDATED', topics: ['sd.process'],
      }],
    }],
  }],
};

const api = vi.hoisted(() => ({
  fetchMe: vi.fn(),
  login: vi.fn(),
  logout: vi.fn(),
  updateMe: vi.fn(),
  changePassword: vi.fn(),
}));

vi.mock('./supabase', () => ({ supabaseConfigured: true, supabase: {} }));
vi.mock('./api', async (importOriginal) => ({
  ...(await importOriginal<typeof import('./api')>()),
  ...api,
  curriculumQuery: () => ({ queryKey: ['curriculum'], queryFn: async () => curriculum }),
}));

const { App } = await import('./App');
const { ApiError } = await import('./api');

function renderAt(path: string) {
  const client = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  return render(
    <DirectionProvider initialDirection="rtl">
      <MantineProvider>
        <QueryClientProvider client={client}>
          <MemoryRouter initialEntries={[path]}>
            <App />
          </MemoryRouter>
        </QueryClientProvider>
      </MantineProvider>
    </DirectionProvider>,
  );
}

beforeEach(() => {
  Object.values(api).forEach((f) => f.mockReset());
});

describe('authentication', () => {
  it('shows the login form when signed out, then the app after login', async () => {
    let signedIn = false;
    api.fetchMe.mockImplementation(async () => (signedIn ? me : null));
    api.login.mockImplementation(async () => {
      signedIn = true;
    });
    renderAt('/');
    fireEvent.change(await screen.findByLabelText(/ایمیل/), { target: { value: 'owner@example.test' } });
    fireEvent.change(screen.getByLabelText(/رمز عبور/), { target: { value: 'correct-horse-battery' } });
    fireEvent.click(screen.getByRole('button', { name: 'ورود' }));
    expect(await screen.findByRole('heading', { name: 'سلام Owner' })).toBeInTheDocument();
    expect(api.login).toHaveBeenCalledWith('owner@example.test', 'correct-horse-battery');
  });

  it('explains wrong credentials and rate limiting', async () => {
    api.fetchMe.mockResolvedValue(null);
    api.login.mockRejectedValueOnce(new ApiError(401, 'Invalid login credentials'));
    renderAt('/');
    fireEvent.change(await screen.findByLabelText(/ایمیل/), { target: { value: 'owner@example.test' } });
    fireEvent.change(screen.getByLabelText(/رمز عبور/), { target: { value: 'wrong-password' } });
    fireEvent.click(screen.getByRole('button', { name: 'ورود' }));
    expect(await screen.findByText('ایمیل یا رمز عبور درست نیست.')).toBeInTheDocument();

    api.login.mockRejectedValueOnce(new ApiError(429, 'rate limited'));
    fireEvent.click(screen.getByRole('button', { name: 'ورود' }));
    expect(await screen.findByText(/تلاش‌های ناموفق زیاد بود/)).toBeInTheDocument();
  });

  it('logs out and returns to the login form', async () => {
    let signedIn = true;
    api.fetchMe.mockImplementation(async () => (signedIn ? me : null));
    api.logout.mockImplementation(async () => {
      signedIn = false;
    });
    renderAt('/');
    fireEvent.click(await screen.findByRole('button', { name: 'خروج' }));
    await waitFor(() => expect(screen.getByRole('button', { name: 'ورود' })).toBeInTheDocument());
  });
});

describe('app shell (signed in)', () => {
  beforeEach(() => api.fetchMe.mockResolvedValue(me));

  it('shows all 14 sections and today\'s lesson', async () => {
    renderAt('/');
    const nav = await screen.findByRole('navigation', { name: 'بخش‌ها' });
    expect(nav.querySelectorAll('a')).toHaveLength(14);
    expect(await screen.findByText('What system design is')).toBeInTheDocument();
    expect(screen.getByRole('link', { name: 'شروع درس امروز' })).toHaveAttribute('href', '/lessons/1');
  });

  it('renders a placeholder with the milestone for unbuilt sections', async () => {
    renderAt('/mentor');
    expect(await screen.findByRole('heading', { name: 'منتور' })).toBeInTheDocument();
    expect(screen.getByText('M6')).toBeInTheDocument();
  });

  it('saves settings', async () => {
    api.updateMe.mockImplementation(async (u) => ({ ...me, displayName: u.displayName }));
    renderAt('/settings');
    fireEvent.change(await screen.findByLabelText('نام نمایشی'), { target: { value: 'Soroush' } });
    fireEvent.click(screen.getByRole('button', { name: 'ذخیره' }));
    expect(await screen.findByText('ذخیره شد.')).toBeInTheDocument();
    expect(api.updateMe.mock.calls[0][0]).toMatchObject({ displayName: 'Soroush', curriculumStartDate: '2026-12-05' });
  });

  it('rejects a short new password before calling Supabase', async () => {
    renderAt('/settings');
    fireEvent.change(await screen.findByLabelText(/رمز فعلی/), { target: { value: 'current-pass-123' } });
    fireEvent.change(screen.getByLabelText(/^رمز جدید/), { target: { value: 'short' } });
    fireEvent.change(screen.getByLabelText(/تکرار رمز جدید/), { target: { value: 'short' } });
    fireEvent.click(screen.getByRole('button', { name: 'تغییر رمز' }));
    expect(await screen.findByText(/رمز جدید باید حداقل/)).toBeInTheDocument();
    expect(api.changePassword).not.toHaveBeenCalled();
  });
});
