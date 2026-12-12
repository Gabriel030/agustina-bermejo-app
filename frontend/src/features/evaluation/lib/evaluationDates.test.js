import { describe, expect, it } from 'vitest';
import { describeEvaluationDates } from '@/features/evaluation/lib/evaluationDates';

const TODAY = '2027-04-11';

function item(overrides) {
  return { kind: 'EXAM', sequence: 1, label: 'Parcial 1', date: '2027-04-30', ...overrides };
}

describe('describeEvaluationDates', () => {
  it('marksPastAsDoneAndOnlyTheFirstUpcomingAsNext', () => {
    const rows = describeEvaluationDates([
      item({ date: '2027-03-26' }),
      item({ sequence: 2, date: '2027-04-16' }),
      item({ sequence: 3, date: '2027-04-30' }),
    ], TODAY);
    expect(rows.map((row) => row.state)).toEqual(['DONE', 'NEXT', 'PENDING']);
    expect(rows[1].until).toBe('en 5 días');
  });

  it('describesTodayAndTomorrowInWords', () => {
    expect(describeEvaluationDates([item({ date: TODAY })], TODAY)[0].until).toBe('hoy');
    expect(describeEvaluationDates([item({ date: '2027-04-12' })], TODAY)[0].until).toBe('mañana');
  });

  it('keepsUndatedEvaluationsAsToConfirm', () => {
    const [row] = describeEvaluationDates([item({ date: null })], TODAY);
    expect(row.state).toBe('TO_CONFIRM');
  });

  it('addsTheYearOnlyWhenItIsNotTheCurrentOne', () => {
    const rows = describeEvaluationDates([item({ date: '2027-07-02' }), item({ sequence: 2, date: '2028-02-01' })], TODAY);
    expect(rows[0].year).toBeNull();
    expect(rows[1].year).toBe('2028');
  });

  it('labelsTheKindOfEachEvaluation', () => {
    const rows = describeEvaluationDates([item({ kind: 'TP' }), item({ kind: 'FINAL' })], TODAY);
    expect(rows.map((row) => row.kindLabel)).toEqual(['Entrega', 'Mesa de examen']);
  });
});
