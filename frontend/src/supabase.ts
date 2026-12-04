import { createClient } from '@supabase/supabase-js';

// The project URL and publishable (anon) key are public by design: Supabase protects data with Row Level
// Security (supabase/schema.sql), not by hiding this key. They come from Vercel environment variables.
const url = import.meta.env.VITE_SUPABASE_URL as string | undefined;
const key = import.meta.env.VITE_SUPABASE_PUBLISHABLE_KEY as string | undefined;

export const supabaseConfigured = Boolean(url && key);

export const supabase = createClient(url || 'http://localhost:54321', key || 'not-configured', {
  auth: { persistSession: true, autoRefreshToken: true },
});
