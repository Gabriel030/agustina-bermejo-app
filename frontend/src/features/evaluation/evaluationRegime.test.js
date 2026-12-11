import { describe, expect, it } from 'vitest';
import {
  REGIMES,
  defaultEvaluation,
  evaluationFromScheme,
  evaluationProblems,
  evaluationSchemePayload,
  findMatchingScheme,
} from './evaluationRegime';

const promotionalScheme = {
  id: 1,
  examCountExpected: 2,
  tpCountExpected: 2,
  hasFinal: true,
  minRegularGrade: 4,
  minApprovalGrade: 6,
  promotionMinGrade: 7,
  recoveryQuota: 1,
};

describe('evaluationRegime', () => {
  it('derives promotional regime from a scheme with promotion grade', () => {
    expect(evaluationFromScheme(promotionalScheme).regime).toBe(REGIMES.PROMOTIONAL);
  });

  it('derives mandatory final regime when there is a final and no promotion grade', () => {
    const form = evaluationFromScheme({ ...promotionalScheme, promotionMinGrade: null });
    expect(form.regime).toBe(REGIMES.MANDATORY_FINAL);
  });

  it('derives no final regime when the scheme has no final', () => {
    expect(evaluationFromScheme({ ...promotionalScheme, hasFinal: false, promotionMinGrade: null }).regime).toBe(REGIMES.NO_FINAL);
  });

  it('builds a payload without final and with a single minimum for no final regime', () => {
    const payload = evaluationSchemePayload({ ...defaultEvaluation(), regime: REGIMES.NO_FINAL, minApprovalGrade: '6' });
    expect(payload).toMatchObject({ hasFinal: false, minRegularGrade: 6, minApprovalGrade: 6, promotionMinGrade: null });
  });

  it('builds a payload without promotion grade for mandatory final regime', () => {
    const payload = evaluationSchemePayload({ ...defaultEvaluation(), regime: REGIMES.MANDATORY_FINAL });
    expect(payload).toMatchObject({ hasFinal: true, promotionMinGrade: null });
  });

  it('reuses an identical scheme and ignores a different one', () => {
    const form = evaluationFromScheme(promotionalScheme);
    expect(findMatchingScheme([promotionalScheme], form)).toBe(promotionalScheme);
    expect(findMatchingScheme([promotionalScheme], { ...form, recoveryQuota: '2' })).toBeNull();
  });

  it('rejects a promotion grade lower than the approval grade', () => {
    const problems = evaluationProblems({ ...defaultEvaluation(), promotionMinGrade: '5', minApprovalGrade: '6' });
    expect(problems.promotionMinGrade).toMatch(/promocionar/);
  });

  it('rejects empty grades and recovery quota out of range', () => {
    const problems = evaluationProblems({ ...defaultEvaluation(), minRegularGrade: '', recoveryQuota: '11' });
    expect(problems.minRegularGrade).toBe('Ingresá una nota del 1 al 10.');
    expect(problems.recoveryQuota).toBe('El máximo de recuperatorios va de 0 a 10.');
  });

  it('accepts the default evaluation', () => {
    expect(evaluationProblems(defaultEvaluation())).toEqual({});
  });
});
