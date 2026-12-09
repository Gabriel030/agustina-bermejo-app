import { describe, expect, it } from 'vitest';
import packageJson from '../../package.json';

const sources = import.meta.glob('/src/**/*.{js,jsx}', { query: '?raw', import: 'default', eager: true });

const GUARD_PATH = '/src/test/toastGuards.test.js';
const SONNER_IMPORT = /['"]sonner['"]/;

describe('toast without third-party style injection', () => {
  it('no source file imports or mocks sonner', () => {
    const offenders = Object.entries(sources)
      .filter(([path, text]) => path !== GUARD_PATH && SONNER_IMPORT.test(text))
      .map(([path]) => path);

    expect(offenders).toEqual([]);
  });

  it('sonner is not a dependency of the frontend', () => {
    expect(packageJson.dependencies).not.toHaveProperty('sonner');
    expect(packageJson.devDependencies).not.toHaveProperty('sonner');
  });
});
