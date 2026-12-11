import { describe, expect, it } from 'vitest';
import { sectionLabelOf } from './attendanceRequests';

describe('sectionLabelOf', () => {
  it('appendsTheSectionCodeWhenPresent', () => {
    expect(sectionLabelOf({ subjectName: 'Bases de Datos', sectionName: 'Comisión B', code: 'AS21-2026A-02' })).toBe(
      'Bases de Datos · Comisión B · AS21-2026A-02',
    );
  });

  it('keepsTheOldLabelWithoutCode', () => {
    expect(sectionLabelOf({ subjectName: 'Bases de Datos', sectionName: 'Comisión B' })).toBe('Bases de Datos · Comisión B');
  });
});
