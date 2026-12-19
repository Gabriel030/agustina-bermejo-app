import { describe, expect, it } from 'vitest';
import {
  combinedRiskQuery,
  combinedRiskSignalLabel,
  combinedRiskStudentLabel,
  readCombinedRiskPage,
  writeCombinedRiskPage,
} from './combinedRisk';

describe('combinedRisk', () => {
  it('buildsTheQueryWithAZeroBasedPage', () => {
    expect(combinedRiskQuery({ programId: '7', page: 3 })).toBe('programId=7&page=2&size=20');
    expect(combinedRiskQuery({})).toBe('page=0&size=20');
  });

  it('labelsEverySignalInSpanish', () => {
    expect(combinedRiskSignalLabel('ATTENDANCE')).toBe('Inasistencias');
    expect(combinedRiskSignalLabel('OVERDUE_DEBT')).toBe('Cuotas vencidas');
  });

  it('formatsTheStudentAsLastNameFirst', () => {
    expect(combinedRiskStudentLabel({ firstName: 'Ana', lastName: 'Pérez' })).toBe('Pérez, Ana');
  });

  it('readsAndWritesTheFiltersFromTheUrl', () => {
    expect(readCombinedRiskPage(new URLSearchParams('programId=7&page=2'))).toEqual({ programId: '7', page: 2 });
    expect(readCombinedRiskPage(new URLSearchParams('page=-4'))).toEqual({ programId: '', page: 1 });
    expect(writeCombinedRiskPage({ programId: '7', page: 1 }).toString()).toBe('programId=7');
  });
});
