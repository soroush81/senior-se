import { defineConfig } from 'vitest/config';
import react from '@vitejs/plugin-react';

// Dev: the SPA runs on :5173 and proxies API calls to the Spring Boot backend on :8080 (same-origin in prod).
export default defineConfig({
  plugins: [react()],
  server: {
    proxy: {
      '/api': 'http://localhost:8080',
      '/actuator': 'http://localhost:8080',
    },
  },
  test: {
    environment: 'jsdom',
    setupFiles: ['./src/test/setup.ts'],
    css: false,
  },
});
