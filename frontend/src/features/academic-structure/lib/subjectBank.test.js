import { describe, expect, it } from 'vitest';
import { buildSubjectBankRows, regimeOf, summarizeCohorts } from '@/features/academic-structure/lib/subjectBank';

describe('subjectBank', () => {
  it('classifies the regime from the evaluation scheme', () => {
    expect(regimeOf(null)).toBe('UNDEFINED');
    expect(regimeOf({ promotionMinGrade: 7, hasFinal: true })).toBe('PROMOTIONAL');
    expect(regimeOf({ promotionMinGrade: null, hasFinal: true })).toBe('FINAL_REQUIRED');
    expect(regimeOf({ promotionMinGrade: null, hasFinal: false })).toBe('NO_FINAL');
  });

  it('labels a subject without program as having no program and joins several programs', () => {
    const rows = buildSubjectBankRows({
      subjects: [
        { id: 1, code: 'A', name: 'A', status: 'ACTIVE', weeklyHours: 2, weeklyHoursLab: null },
        { id: 2, code: 'B', name: 'B', status: 'DRAFT', weeklyHours: 3, weeklyHoursLab: 1 },
      ],
      programs: [{ id: 5, name: 'Zeta' }, { id: 6, name: 'Alfa' }],
      programSubjectsByProgramId: { 5: [{ subjectId: 1 }], 6: [{ subjectId: 1 }] },
      activeSectionCounts: { 1: 4 },
      schemes: [],
    });

    expect(rows[0]).toMatchObject({ programLabel: 'Alfa, Zeta', hasProgram: true, sectionCount: 4, hours: 2 });
    expect(rows[1]).toMatchObject({ programLabel: 'Sin carrera', hasProgram: false, sectionCount: null, hours: 4, statusLabel: 'Borrador' });
  });

  it('summarizes cohorts with the earliest admission year', () => {
    expect(summarizeCohorts({ 1: [{ admissionStart: '2025-03-01' }], 2: [{ admissionStart: '2024-03-01' }] })).toEqual({ count: 2, sinceYear: 2024 });
    expect(summarizeCohorts({})).toEqual({ count: 0, sinceYear: null });
  });
});
