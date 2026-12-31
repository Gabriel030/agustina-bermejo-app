import '@testing-library/jest-dom/vitest';
import { afterAll, afterEach, beforeAll, beforeEach, expect, vi } from 'vitest';
import * as axeMatchers from 'vitest-axe/matchers';
import { cleanup, configure } from '@testing-library/react';
import { toast } from '../components/ui/toast-store';
import { server } from './mocks/server';
import { recordUnhandledRequest, takeUnhandledExcess } from './unhandledRequests';
import { resetCircuits, setCircuitOptions, setRetrySleep } from '../api/client';
import { warmUpContract } from './contract/validateAgainstContract';
import { formatContractDeviations, takeContractDeviations } from './contract/withContract';

vi.mock('@/features/release-notes/lib/releaseNotesSource', () => ({ RELEASES: [], CURRENT_RELEASE: null }));

configure({ asyncUtilTimeout: 10000 });
vi.setConfig({ testTimeout: 20000 });
expect.extend(axeMatchers);

// El localStorage de jsdom en este entorno queda como un objeto sin sus
// métodos (Storage sin prototype) — se reemplaza por un polyfill en memoria
// simple y determinístico, en vez de depender del storage real de jsdom.
class MemoryStorage {
  #store = new Map();
  getItem(key) {
    return this.#store.has(key) ? this.#store.get(key) : null;
  }
  setItem(key, value) {
    this.#store.set(key, String(value));
  }
  removeItem(key) {
    this.#store.delete(key);
  }
  clear() {
    this.#store.clear();
  }
}

Object.defineProperty(window, 'localStorage', { value: new MemoryStorage(), writable: true });
globalThis.localStorage = window.localStorage;

// jsdom no implementa matchMedia — ThemeContext lo usa para la preferencia de
// sistema (prefers-color-scheme) cuando no hay nada guardado en localStorage.
window.matchMedia =
  window.matchMedia ||
  function matchMedia() {
    return { matches: false, addEventListener() {}, removeEventListener() {} };
  };

// jsdom no implementa la Pointer Events API ni scrollIntoView, y el Select de
// Radix los usa al abrirse: sin esto, cualquier test que despliegue un Select
// revienta con "target.hasPointerCapture is not a function".
if (!Element.prototype.hasPointerCapture) {
  Element.prototype.hasPointerCapture = () => false;
  Element.prototype.setPointerCapture = () => {};
  Element.prototype.releasePointerCapture = () => {};
}
if (!Element.prototype.scrollIntoView) {
  Element.prototype.scrollIntoView = () => {};
}

globalThis.ResizeObserver =
  globalThis.ResizeObserver ||
  class ResizeObserver {
    observe() {}
    unobserve() {}
    disconnect() {}
  };

// MSW intercepta a nivel de red (fetch real) — nunca se mockea apiFetch ni los
// hooks directamente, ver docs/context/testing.md.
beforeAll(() => {
  warmUpContract();
  server.listen({
    onUnhandledFrame: ({ frame }) => {
      const key = recordUnhandledRequest(frame.data.request);
      throw new Error(`Request without a matching handler: ${key}`);
    },
  });
  setRetrySleep(() => Promise.resolve());
  setCircuitOptions({ threshold: Number.POSITIVE_INFINITY });
});
beforeEach(() => {
  sessionStorage.removeItem('activeRole.tab');
  sessionStorage.setItem('primeros-pasos.shown', '1');
});
afterEach(() => {
  cleanup();
  toast.dismiss();
  server.resetHandlers();
  resetCircuits();
  localStorage.clear();
  const deviations = takeContractDeviations();
  if (deviations.length > 0) {
    throw new Error(`Mocks deviate from contracts/openapi.json:\n${formatContractDeviations(deviations)}`);
  }
});
afterAll(() => {
  server.close();
  const excess = takeUnhandledExcess(expect.getState().testPath ?? '');
  if (excess.length > 0) {
    throw new Error(`Requests without a handler outside src/test/unhandled-baseline.json:\n${excess.join('\n')}`);
  }
});
