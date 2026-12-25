import { describe, expect, it } from 'vitest';
import { applyReportFilterChanges, cohortsOfPlan } from '@/features/reports/lib/reportFilters';
import { countActiveStatusMatrixFilters, readStatusMatrixFilters, statusMatrixSearchParams } from '@/features/reports/lib/statusMatrix';

describe('statusMatrix filters', () => {
  it('reads an empty URL as the default filters with name order', () => {
    expect(readStatusMatrixFilters(new URLSearchParams())).toEqual({
      planId: '',
      programId: '',
      cohortId: '',
      entryYear: '',
      cell: '',
      sort: 'NAME',
      remainingSubjects: false,
      pendingFinals: false,
      retakes: false,
    });
  });

  it('removes a filter from the URL when it goes back to its empty value', () => {
    const current = new URLSearchParams('planId=12&pendingFinals=true&cell=RETAKE');

    const next = applyReportFilterChanges(current, { pendingFinals: false, cell: '' });

    expect(next.toString()).toBe('planId=12');
    expect(current.get('pendingFinals')).toBe('true');
  });

  it('sends only the active filters to the server and omits empty ones', () => {
    const filters = readStatusMatrixFilters(new URLSearchParams('planId=12&retakes=true&entryYear=2024'));

    expect(statusMatrixSearchParams(filters, '  Acosta ').toString()).toBe('planId=12&q=Acosta&entryYear=2024&sort=NAME&retakes=true');
  });

  it('counts the active filters and the search text together', () => {
    const filters = readStatusMatrixFilters(new URLSearchParams('planId=12&remainingSubjects=true&cohortId=5'));

    expect(countActiveStatusMatrixFilters(filters, 'Lucía')).toBe(3);
    expect(countActiveStatusMatrixFilters(filters, '   ')).toBe(2);
  });

  it('offers only the cohorts of the selected plan', () => {
    const cohorts = [
      { id: 5, code: '2024-A', planId: 12 },
      { id: 6, code: '2025-B', planId: 13 },
    ];

    expect(cohortsOfPlan(cohorts, '12')).toEqual([{ id: 5, code: '2024-A', planId: 12 }]);
    expect(cohortsOfPlan(cohorts, '')).toEqual([]);
  });
});
