import { render, screen } from '@testing-library/react';
import { DirectionProvider, MantineProvider } from '@mantine/core';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { MemoryRouter } from 'react-router';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { App } from './App';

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

afterEach(() => vi.unstubAllGlobals());

describe('App shell', () => {
  it('shows all 14 sections in the navigation', () => {
    vi.stubGlobal('fetch', vi.fn(() => new Promise(() => {})));
    renderAt('/');
    const nav = screen.getByRole('navigation', { name: 'بخش‌ها' });
    expect(nav.querySelectorAll('a')).toHaveLength(14);
  });

  it('shows backend status from /api/v1/system/info', async () => {
    vi.stubGlobal(
      'fetch',
      vi.fn(async () =>
        new Response(
          JSON.stringify({
            name: 'Engineering Growth Academy',
            version: '0.1.0',
            serverTimeUtc: '2026-12-05T07:00:00Z',
            defaultTimezone: 'Europe/Amsterdam',
            localTimeInDefaultZone: '2026-12-05T08:00:00',
            aiProvider: 'none',
          }),
          { status: 200, headers: { 'Content-Type': 'application/json' } },
        ),
      ),
    );
    renderAt('/');
    expect(await screen.findByText('Backend UP')).toBeInTheDocument();
    expect(screen.getByText('Europe/Amsterdam')).toBeInTheDocument();
    expect(screen.getByText('2026-12-05 08:00')).toBeInTheDocument();
  });

  it('shows an error when the backend is down', async () => {
    vi.stubGlobal('fetch', vi.fn(async () => new Response('', { status: 503 })));
    renderAt('/');
    expect(await screen.findByText('Backend در دسترس نیست')).toBeInTheDocument();
  });

  it('renders a placeholder with the milestone for unbuilt sections', () => {
    vi.stubGlobal('fetch', vi.fn(() => new Promise(() => {})));
    renderAt('/mentor');
    expect(screen.getByRole('heading', { name: 'منتور' })).toBeInTheDocument();
    expect(screen.getByText('M6')).toBeInTheDocument();
  });
});
