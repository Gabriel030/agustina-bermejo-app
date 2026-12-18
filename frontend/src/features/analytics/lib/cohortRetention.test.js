import { describe, expect, it } from 'vitest';
import { cohortRetentionItem } from '@/test/fixtures/cohortRetention';
import {
  averageMonthsToGraduation,
  cohortGraduationTimeRows,
  cohortOutcomeRows,
  cohortRetentionQuery,
  cohortRetentionRows,
  cohortRetentionTotals,
  formatMonths,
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

  it('averagesTheTimeToGraduationWeightedByGraduates', () => {
    const cohorts = [
      cohortRetentionItem({ graduated: 10, averageMonthsToGraduation: 30 }),
      cohortRetentionItem({ graduated: 30, averageMonthsToGraduation: 34 }),
      cohortRetentionItem({ graduated: 0 }),
    ];

    expect(averageMonthsToGraduation(cohorts)).toBe(33);
    expect(averageMonthsToGraduation([cohortRetentionItem()])).toBeNull();
  });

  it('listsOnlyTheCohortsWithGraduatesInTheTimeChart', () => {
    const cohorts = [cohortRetentionItem({ cohortCode: '2026-1C' }), cohortRetentionItem({ cohortCode: '2024-1C', graduated: 5, averageMonthsToGraduation: 34.5 })];

    expect(cohortGraduationTimeRows(cohorts)).toEqual([{ label: '2024-1C', months: 34.5 }]);
    expect(formatMonths(34.5)).toBe('34,5 meses');
    expect(formatMonths(null)).toBe('–');
  });
});
