import { describe, expect, it } from 'vitest';
import { categorySummaryOf, isReportReady, reportStatusOf } from '@/features/reports/lib/reportCatalog';
import { reportCatalog } from '@/test/fixtures/reports';

describe('reportCatalog', () => {
  it('shows a report as available once the backend enables it and the frontend has its screen', () => {
    const statusMatrix = { type: 'STATUS_MATRIX', label: 'Matriz de estados por materia', available: true };
    expect(isReportReady(statusMatrix)).toBe(true);
    expect(reportStatusOf(statusMatrix)).toEqual({ label: 'Disponible', tone: 'success' });
  });

  it('keeps a report unavailable while the frontend has no screen for it', () => {
    const studentRoster = { type: 'STUDENT_ROSTER', label: 'Nómina de alumnos', available: true };
    expect(isReportReady(studentRoster)).toBe(false);
    expect(reportStatusOf(studentRoster)).toEqual({ label: 'Próximamente', tone: 'neutral' });
  });

  it('counts the ready reports of a category against all of them', () => {
    const [students] = reportCatalog().categories;
    expect(categorySummaryOf(students)).toBe('1 de 4 disponibles');
  });
});
