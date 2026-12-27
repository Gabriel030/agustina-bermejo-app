export function assignmentItemFixture(overrides = {}) {
  return {
    subjectId: 1,
    subjectCode: 'MAT101',
    subjectName: 'Matemática I',
    previousEvaluationSchemeId: null,
    status: 'ASSIGNABLE',
    reason: null,
    hasLoadedGrades: false,
    loadedExamCount: 0,
    loadedCourseworkCount: 0,
    finalGradeLoaded: false,
    ...overrides,
  };
}

export function assignmentResponseFixture({ evaluationSchemeId = 10, items = [] } = {}) {
  const acceptedCount = items.filter((item) => item.status === 'ASSIGNABLE' || item.status === 'ASSIGNED').length;
  return {
    evaluationSchemeId,
    acceptedCount,
    blockedCount: items.length - acceptedCount,
    items,
  };
}

export function evaluationSchemeFixture(overrides = {}) {
  return {
    id: 10,
    name: 'Promocional · 2 parciales',
    examCountExpected: 2,
    tpCountExpected: 1,
    hasFinal: false,
    promotionMinGrade: 7,
    minRegularGrade: 4,
    minApprovalGrade: 6,
    recoveryQuota: 1,
    aggregationMethod: 'AVERAGE',
    finalWeight: null,
    inUse: true,
    notes: null,
    ...overrides,
  };
}
