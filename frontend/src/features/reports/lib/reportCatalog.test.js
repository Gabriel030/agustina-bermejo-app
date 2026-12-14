import { describe, expect, it } from 'vitest';
import { categorySummaryOf, isReportReady, reportStatusOf } from '@/features/reports/lib/reportCatalog';
import { reportCatalog } from '@/test/fixtures/reports';

describe('reportCatalog', () => {
  it('shows a report as unavailable while the frontend has no screen for it', () => {
    const statusMatrix = { type: 'STATUS_MATRIX', label: 'Matriz de estados por materia', available: true };
    expect(isReportReady(statusMatrix)).toBe(false);
    expect(reportStatusOf(statusMatrix)).toEqual({ label: 'Próximamente', tone: 'neutral' });
  });

  it('counts the ready reports of a category against all of them', () => {
    const [students] = reportCatalog().categories;
    expect(categorySummaryOf(students)).toBe('0 de 4 disponibles');
  });
});
