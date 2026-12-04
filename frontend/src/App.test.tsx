import { fireEvent, render, screen, waitFor } from '@testing-library/react';
import { DirectionProvider, MantineProvider } from '@mantine/core';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { MemoryRouter } from 'react-router';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { App } from './App';
import type { Me } from './api';

const me: Me = {
  id: '00000000-0000-0000-0000-000000000001',
  email: 'admin@example.test',
  displayName: 'Admin',
  role: 'ADMIN',
  mustChangePassword: false,
  preferences: {
    timezone: 'Europe/Amsterdam',
    locale: 'fa',
    calendar: 'jalali',
    theme: 'auto',
    curriculumStartDate: '2026-12-05',
    dailyMinutes: 60,
  },
};

const systemInfo = {
  name: 'Engineering Growth Academy',
  version: '0.1.0',
  serverTimeUtc: '2026-12-05T07:00:00Z',
  defaultTimezone: 'Europe/Amsterdam',
  localTimeInDefaultZone: '2026-12-05T08:00:00',
  aiProvider: 'none',
};

type Handler = (init: RequestInit | undefined) => Response | Promise<Response>;
const json = (body: unknown, status = 200) =>
  new Response(JSON.stringify(body), { status, headers: { 'Content-Type': 'application/json' } });

/** Routes fetch calls by "METHOD path" to handlers; records every call. */
function mockApi(routes: Record<string, Handler>) {
  const calls: { key: string; init?: RequestInit }[] = [];
  vi.stubGlobal(
    'fetch',
    vi.fn(async (url: string, init?: RequestInit) => {
      const key = `${init?.method ?? 'GET'} ${url}`;
      calls.push({ key, init });
      const handler = routes[key];
      return handler ? handler(init) : new Response('', { status: 404 });
    }),
  );
  return calls;
}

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
  document.cookie = 'XSRF-TOKEN=test-csrf-token';
});
afterEach(() => vi.unstubAllGlobals());

describe('authentication', () => {
  it('shows the login form when not logged in, then the app after login', async () => {
    let loggedIn = false;
    const calls = mockApi({
      'GET /api/v1/me': () => (loggedIn ? json(me) : new Response('', { status: 401 })),
      'POST /api/v1/auth/login': () => {
        loggedIn = true;
        return new Response(null, { status: 204 });
      },
      'GET /api/v1/system/info': () => json(systemInfo),
    });
    renderAt('/');
    fireEvent.change(await screen.findByLabelText(/ایمیل/), { target: { value: 'admin@example.test' } });
    fireEvent.change(screen.getByLabelText(/رمز عبور/), { target: { value: 'secret-password' } });
    fireEvent.click(screen.getByRole('button', { name: 'ورود' }));

    expect(await screen.findByText('سلام Admin')).toBeInTheDocument();
    const login = calls.find((c) => c.key === 'POST /api/v1/auth/login');
    expect(new Headers(login?.init?.headers).get('X-XSRF-TOKEN')).toBe('test-csrf-token');
  });

  it('explains the 15-minute lock after too many failures', async () => {
    mockApi({
      'GET /api/v1/me': () => new Response('', { status: 401 }),
      'POST /api/v1/auth/login': () => json({ status: 429, detail: 'Too many' }, 429),
    });
    renderAt('/');
    fireEvent.change(await screen.findByLabelText(/ایمیل/), { target: { value: 'a@b.test' } });
    fireEvent.change(screen.getByLabelText(/رمز عبور/), { target: { value: 'x' } });
    fireEvent.click(screen.getByRole('button', { name: 'ورود' }));
    expect(await screen.findByText(/۱۵ دقیقه/)).toBeInTheDocument();
  });

  it('forces a password change on first login', async () => {
    mockApi({ 'GET /api/v1/me': () => json({ ...me, mustChangePassword: true }) });
    renderAt('/');
    expect(await screen.findByText('تغییر رمز اولیه')).toBeInTheDocument();
    expect(screen.queryByRole('navigation', { name: 'بخش‌ها' })).not.toBeInTheDocument();
  });

  it('rejects a short new password before calling the server', async () => {
    const calls = mockApi({ 'GET /api/v1/me': () => json({ ...me, mustChangePassword: true }) });
    renderAt('/');
    fireEvent.change(await screen.findByLabelText(/رمز فعلی/), { target: { value: 'initial-pass-123' } });
    fireEvent.change(screen.getByLabelText(/^رمز جدید/), { target: { value: 'short' } });
    fireEvent.change(screen.getByLabelText(/تکرار رمز جدید/), { target: { value: 'short' } });
    fireEvent.click(screen.getByRole('button', { name: 'تغییر رمز' }));
    expect(await screen.findByText(/رمز جدید باید حداقل/)).toBeInTheDocument();
    expect(calls.some((c) => c.key === 'POST /api/v1/me/password')).toBe(false);
  });
});

describe('app shell (logged in)', () => {
  it('shows all 14 sections and the backend status', async () => {
    mockApi({ 'GET /api/v1/me': () => json(me), 'GET /api/v1/system/info': () => json(systemInfo) });
    renderAt('/');
    const nav = await screen.findByRole('navigation', { name: 'بخش‌ها' });
    expect(nav.querySelectorAll('a')).toHaveLength(14);
    expect(await screen.findByText('Backend UP')).toBeInTheDocument();
    expect(screen.getByText('2026-12-05 08:00')).toBeInTheDocument();
  });

  it('shows an error when the backend info call fails', async () => {
    mockApi({ 'GET /api/v1/me': () => json(me), 'GET /api/v1/system/info': () => new Response('', { status: 503 }) });
    renderAt('/');
    expect(await screen.findByText('Backend در دسترس نیست')).toBeInTheDocument();
  });

  it('renders a placeholder with the milestone for unbuilt sections', async () => {
    mockApi({ 'GET /api/v1/me': () => json(me) });
    renderAt('/mentor');
    expect(await screen.findByRole('heading', { name: 'منتور' })).toBeInTheDocument();
    expect(screen.getByText('M6')).toBeInTheDocument();
  });

  it('saves settings with a PATCH that carries the CSRF header', async () => {
    const calls = mockApi({
      'GET /api/v1/me': () => json(me),
      'PATCH /api/v1/me': (init) => json({ ...me, ...JSON.parse(String(init?.body)), preferences: me.preferences }),
    });
    renderAt('/settings');
    fireEvent.change(await screen.findByLabelText('نام نمایشی'), { target: { value: 'Soroush' } });
    fireEvent.click(screen.getByRole('button', { name: 'ذخیره' }));
    expect(await screen.findByText('ذخیره شد.')).toBeInTheDocument();
    const patch = calls.find((c) => c.key === 'PATCH /api/v1/me');
    expect(JSON.parse(String(patch?.init?.body))).toMatchObject({ displayName: 'Soroush', curriculumStartDate: '2026-12-05' });
    expect(new Headers(patch?.init?.headers).get('X-XSRF-TOKEN')).toBe('test-csrf-token');
  });

  it('logs out and returns to the login form', async () => {
    let loggedIn = true;
    mockApi({
      'GET /api/v1/me': () => (loggedIn ? json(me) : new Response('', { status: 401 })),
      'GET /api/v1/system/info': () => json(systemInfo),
      'POST /api/v1/auth/logout': () => {
        loggedIn = false;
        return new Response(null, { status: 204 });
      },
    });
    renderAt('/');
    fireEvent.click(await screen.findByRole('button', { name: 'خروج' }));
    await waitFor(() => expect(screen.getByRole('button', { name: 'ورود' })).toBeInTheDocument());
  });
});
