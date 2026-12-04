// @vitest-environment node
import { beforeEach, describe, expect, it, vi } from 'vitest';

// A small fake of the parts of supabase-js that api.ts uses.
const state = vi.hoisted(() => ({
  session: null as null | { user: { id: string; email: string } },
  row: null as null | Record<string, unknown>,
  signIn: [] as { email: string; password: string }[],
  signInError: null as null | { status: number; message: string },
  updatedPassword: null as null | string,
  updates: [] as Record<string, unknown>[],
}));

vi.mock('./supabase', () => {
  const table = {
    select: () => table,
    eq: () => table,
    maybeSingle: async () => ({ data: state.row, error: null }),
    single: async () => ({ data: state.row, error: null }),
    insert: (values: Record<string, unknown>) => {
      state.row = {
        display_name: '', locale: 'fa', calendar: 'jalali', theme: 'auto', curriculum_start_date: null,
        daily_minutes: 60, ...values,
      };
      return table;
    },
    update: (values: Record<string, unknown>) => {
      state.updates.push(values);
      state.row = { ...state.row, ...values };
      return { eq: async () => ({ error: null }) };
    },
  };
  return {
    supabaseConfigured: true,
    supabase: {
      auth: {
        getSession: async () => ({ data: { session: state.session } }),
        signInWithPassword: async (creds: { email: string; password: string }) => {
          state.signIn.push(creds);
          return { error: state.signInError };
        },
        updateUser: async ({ password }: { password: string }) => {
          state.updatedPassword = password;
          return { error: null };
        },
        signOut: async () => ({ error: null }),
      },
      from: () => table,
    },
  };
});

const { ApiError, changePassword, fetchMe, login, updateMe } = await import('./api');

beforeEach(() => {
  state.session = { user: { id: 'u1', email: 'owner@example.test' } };
  state.row = null;
  state.signIn = [];
  state.signInError = null;
  state.updatedPassword = null;
  state.updates = [];
});

describe('api (Supabase)', () => {
  it('returns null when signed out', async () => {
    state.session = null;
    expect(await fetchMe()).toBeNull();
  });

  it('creates preferences on first sign-in', async () => {
    const me = await fetchMe();
    expect(me).toMatchObject({ id: 'u1', email: 'owner@example.test', displayName: 'owner', preferences: { dailyMinutes: 60 } });
    expect(state.row).toMatchObject({ user_id: 'u1' });
  });

  it('maps settings to columns', async () => {
    await fetchMe();
    const me = await updateMe({ displayName: ' Soroush ', curriculumStartDate: '2026-12-05', timezone: 'Europe/Amsterdam' });
    expect(state.updates[0]).toMatchObject({ display_name: 'Soroush', curriculum_start_date: '2026-12-05', timezone: 'Europe/Amsterdam' });
    expect(me.displayName).toBe('Soroush');
    expect(me.preferences.curriculumStartDate).toBe('2026-12-05');
  });

  it('maps login errors to 401 and 429', async () => {
    state.signInError = { status: 400, message: 'Invalid login credentials' };
    await expect(login('a@b.c', 'x')).rejects.toMatchObject({ status: 401 });
    state.signInError = { status: 429, message: 'Too many requests' };
    await expect(login('a@b.c', 'x')).rejects.toMatchObject({ status: 429 });
  });

  it('changes the password only after checking the current one', async () => {
    state.signInError = { status: 400, message: 'Invalid login credentials' };
    await expect(changePassword('wrong', 'a-new-long-password')).rejects.toBeInstanceOf(ApiError);
    expect(state.updatedPassword).toBeNull();

    state.signInError = null;
    await changePassword('right-password', 'a-new-long-password');
    expect(state.signIn.at(-1)).toEqual({ email: 'owner@example.test', password: 'right-password' });
    expect(state.updatedPassword).toBe('a-new-long-password');
  });
});
