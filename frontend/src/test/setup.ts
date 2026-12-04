import '@testing-library/jest-dom/vitest';
import { cleanup } from '@testing-library/react';
import { afterEach } from 'vitest';

// Node-environment tests (curriculum/*.test.ts) share this setup but have no DOM.
if (typeof window !== 'undefined') {
  // No vitest globals, so Testing Library cannot register its automatic cleanup.
  afterEach(() => {
    cleanup();
  });

  // jsdom lacks matchMedia, which Mantine uses for color scheme and responsive hooks.
  Object.defineProperty(window, 'matchMedia', {
    writable: true,
    value: (query: string) => ({
      matches: false,
      media: query,
      onchange: null,
      addEventListener: () => {},
      removeEventListener: () => {},
      addListener: () => {},
      removeListener: () => {},
      dispatchEvent: () => false,
    }),
  });

  class ResizeObserverStub {
    observe() {}
    unobserve() {}
    disconnect() {}
  }
  window.ResizeObserver = ResizeObserverStub as unknown as typeof ResizeObserver;
}
