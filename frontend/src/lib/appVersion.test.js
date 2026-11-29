import { describe, expect, it } from 'vitest';
import { formatVersionLabel } from '@/lib/appVersion';

describe('formatVersionLabel', () => {
  it('joins version, sha and build date', () => {
    expect(formatVersionLabel('v1.4.0', 'abc1234', '2026-11-28T10:00:00Z')).toBe('Versión v1.4.0 · abc1234 · 2026-11-28');
  });

  it('omits what is missing', () => {
    expect(formatVersionLabel('v1.4.0', '', '')).toBe('Versión v1.4.0');
  });

  it('is empty without a version', () => {
    expect(formatVersionLabel('', 'abc1234', '2026-11-28')).toBe('');
  });
});
