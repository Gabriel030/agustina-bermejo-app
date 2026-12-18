import { describe, expect, it } from 'vitest';
import { requestAge } from './requestAge';

const now = new Date(2026, 9, 20, 15, 0);

describe('requestAge', () => {
  it('names today and yesterday', () => {
    expect(requestAge('2026-10-20T08:00:00', now)).toEqual({ days: 0, label: 'Hoy', delayed: false });
    expect(requestAge('2026-10-19', now)).toEqual({ days: 1, label: 'Ayer', delayed: false });
  });

  it('counts the days and flags a delay after three days', () => {
    expect(requestAge('2026-10-17', now)).toEqual({ days: 3, label: 'Hace 3 días', delayed: false });
    expect(requestAge('2026-10-16', now)).toEqual({ days: 4, label: 'Hace 4 días', delayed: true });
  });

  it('is absent without a date', () => {
    expect(requestAge(null, now)).toBeNull();
  });
});
