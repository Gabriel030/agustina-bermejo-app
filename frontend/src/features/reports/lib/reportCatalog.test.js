import { describe, expect, it } from 'vitest';
import { isReportReady, sortedReportsOf } from '@/features/reports/lib/reportCatalog';
import { reportCatalog } from '@/test/fixtures/reports';

describe('reportCatalog', () => {
  it('shows a report as available once the backend enables it and the frontend has its screen', () => {
    const statusMatrix = { type: 'STATUS_MATRIX', label: 'Matriz de estados por materia', available: true };
    expect(isReportReady(statusMatrix)).toBe(true);
  });

  it('keeps a report unavailable while the frontend has no screen for it', () => {
    const approvedSubjects = { type: 'APPROVED_SUBJECTS', label: 'Materias aprobadas', available: true };
    expect(isReportReady(approvedSubjects)).toBe(false);
  });

  it('sorts the ready reports of a category first', () => {
    const [students] = reportCatalog().categories;
    const sorted = sortedReportsOf(students);
    expect(isReportReady(sorted[0])).toBe(true);
    expect(sorted).toHaveLength(students.reports.length);
  });
});
