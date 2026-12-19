export function subjectFixture(overrides = {}) {
  return {
    id: 1,
    code: 'S001',
    name: 'Materia',
    status: 'ACTIVE',
    gradeMode: 'NUMERIC',
    description: null,
    rejectionReason: null,
    maxFinalExamAttempts: 3,
    weeklyHours: 4,
    weeklyHoursLab: null,
    evaluationSchemeId: null,
    periodType: null,
    gradePublicationCircuit: 'DIRECT',
    regularityValidityYears: null,
    lateExamAllowed: true,
    enrollmentDebtBlock: { mode: 'GENERAL', cap: null },
    finalDebtBlock: { mode: 'GENERAL', cap: null },
    programNames: [],
    activeSectionCount: 0,
    ...overrides,
  };
}
