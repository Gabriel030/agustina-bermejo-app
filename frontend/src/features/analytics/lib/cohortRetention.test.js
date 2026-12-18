import { describe, expect, it } from 'vitest';
import { cohortRetentionItem } from '@/test/fixtures/cohortRetention';
import {
  cohortOutcomeRows,
  cohortRetentionQuery,
  cohortRetentionRows,
  cohortRetentionTotals,
  formatRetention,
} from './cohortRetention';

describe('cohortRetention', () => {
  it('buildsTheQueryOnlyWithAProgram', () => {
    expect(cohortRetentionQuery({})).toBe('');
    expect(cohortRetentionQuery({ programId: '7' })).toBe('programId=7');
  });

  it('putsTheOldestCohortFirstInTheCharts', () => {
    const cohorts = [cohortRetentionItem({ cohortCode: '2026-1C' }), cohortRetentionItem({ cohortCode: '2025-1C', retentionPercent: 75 })];

    expect(cohortRetentionRows(cohorts).map((row) => row.label)).toEqual(['2025-1C', '2026-1C']);
    expect(cohortOutcomeRows(cohorts)[0]).toMatchObject({ label: '2025-1C', droppedOut: 5, active: 33 });
  });

  it('weightsTheTotalRetentionByCohortSize', () => {
    const totals = cohortRetentionTotals([
      cohortRetentionItem({ enrolled: 40, droppedOut: 4, graduated: 10 }),
      cohortRetentionItem({ enrolled: 10, droppedOut: 5, graduated: 0 }),
    ]);

    expect(totals).toEqual({ enrolled: 50, droppedOut: 9, graduated: 10, retention: 82 });
  });

  it('hasNoRetentionWithoutEnrollments', () => {
    expect(cohortRetentionTotals([]).retention).toBeNull();
    expect(formatRetention(null)).toBe('–');
    expect(formatRetention(87.5)).toBe('87,5 %');
  });
});
