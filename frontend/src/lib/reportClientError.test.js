import { afterEach, describe, expect, it, vi } from 'vitest';
import { reportClientError } from './reportClientError';
import { snapshotRecentErrors } from './monitoring/recentClientErrors';

describe('reportClientError recent errors', () => {
  afterEach(() => {
    vi.restoreAllMocks();
  });

  it('worksWithoutSentry', () => {
    vi.spyOn(console, 'error').mockImplementation(() => {});

    reportClientError(new TypeError("Cannot read properties of undefined (reading 'name')"), { scope: 'screen' });

    expect(snapshotRecentErrors().at(-1)).toMatchObject({
      name: 'TypeError',
      scope: 'screen',
      message: "Cannot read properties of undefined (reading 'name')",
    });
  });
});
