import { describe, expect, it } from 'vitest';
import { describeSection } from './describeSection';

describe('describeSection', () => {
  it('includesTheSectionCodeAfterTheName', () => {
    const label = describeSection({ subjectName: 'Pedagogía', name: 'Comisión A', code: 'PE11-2026A-01', slots: [], instructors: [] });
    expect(label).toBe('Pedagogía · Comisión A · PE11-2026A-01');
  });

  it('omitsTheCodeWhenTheSectionHasNone', () => {
    expect(describeSection({ subjectName: 'Pedagogía', name: 'Comisión A', code: null })).toBe('Pedagogía · Comisión A');
  });
});
