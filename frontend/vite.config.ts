import { defineConfig } from 'vitest/config';
import react from '@vitejs/plugin-react';

// Static SPA (ADR-0011): user data comes from Supabase, curriculum data from public/data (built by curriculum/build.ts).
export default defineConfig({
  plugins: [react()],
  test: {
    environment: 'jsdom',
    setupFiles: ['./src/test/setup.ts'],
    css: false,
  },
});
