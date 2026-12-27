import { describe, expect, it } from 'vitest';
import { createRecentClientErrorBuffer } from './recentClientErrors';

describe('recent client errors buffer', () => {
  it('keepsOnlyTheLastFive', () => {
    const buffer = createRecentClientErrorBuffer(5);
    for (let index = 1; index <= 6; index += 1) {
      buffer.remember({ name: 'TypeError', message: `Cannot read properties of undefined (reading 'field${index}')` }, { scope: 'screen' });
    }

    expect(buffer.snapshot().map((entry) => entry.message)).toEqual([
      "Cannot read properties of undefined (reading 'field2')",
      "Cannot read properties of undefined (reading 'field3')",
      "Cannot read properties of undefined (reading 'field4')",
      "Cannot read properties of undefined (reading 'field5')",
      "Cannot read properties of undefined (reading 'field6')",
    ]);
  });

  it('masksUnknownMessages', () => {
    const buffer = createRecentClientErrorBuffer(5);
    buffer.remember({ name: 'Error', message: 'No se encontró el alumno juan.perez@mail.com' }, { scope: 'screen' });
    buffer.remember({ name: 'TypeError', message: 'Failed to fetch' }, { scope: 'screen' });

    expect(buffer.snapshot().map((entry) => entry.message)).toEqual(['[mensaje omitido]', 'Failed to fetch']);
  });

  it('neverStoresStack', () => {
    const buffer = createRecentClientErrorBuffer(5);
    buffer.remember(
      { name: 'TypeError', message: 'Failed to fetch', stack: 'TypeError: Failed to fetch\n    at https://app.test/app.js?token=abc:1:2' },
      { scope: 'window-error' },
    );

    const [entry] = buffer.snapshot();
    expect(entry).not.toHaveProperty('stack');
    expect(JSON.stringify(buffer.snapshot())).not.toContain('app.js');
  });

  it('keepsOnlyTheDepuratedFields', () => {
    const buffer = createRecentClientErrorBuffer(5);
    buffer.remember(
      { name: 'ApiError', message: 'ApiError status=409 code=CONFLICTO', status: 409, code: 'CONFLICTO', requestId: '0b1c2d3e-4f50-4a61-8b72-9c83d4e5f601' },
      { scope: 'screen' },
    );

    const [entry] = buffer.snapshot();
    expect(Object.keys(entry).sort()).toEqual(['at', 'code', 'message', 'name', 'requestId', 'scope', 'status']);
    expect(entry).toMatchObject({ name: 'ApiError', status: 409, code: 'CONFLICTO', requestId: '0b1c2d3e-4f50-4a61-8b72-9c83d4e5f601', scope: 'screen' });
  });
});
