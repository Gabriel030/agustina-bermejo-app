export function examBoardFixture(overrides = {}) {
  return {
    id: 1,
    subjectId: 3,
    subjectName: 'Didáctica',
    courseSubjectId: 4,
    courseSubjectName: 'Didáctica',
    termId: 1,
    examDate: '2026-12-01T09:00:00',
    classroom: null,
    registeredCount: null,
    capacity: null,
    status: 'SCHEDULED',
    registrationStart: '2026-11-01T09:00:00',
    registrationEnd: '2026-11-20T09:00:00',
    tribunal: [],
    tribunalInstructorIds: [],
    canceledAt: null,
    cancelReason: null,
    rescheduledFrom: null,
    bookNumber: null,
    folioNumber: null,
    presidentInstructorId: null,
    tribunalMembers: [],
    ...overrides,
  };
}

export function examBoardSubjectFixture(overrides = {}) {
  return {
    id: 3,
    code: 'DID-1',
    gradePublicationCircuit: 'DIRECT',
    regularityValidityYears: null,
    lateExamAllowed: true,
    excludedFromGraduation: false,
    excludedFromAverage: false,
    freeExamAllowed: false,
    name: 'Didáctica',
    description: null,
    gradeMode: 'NUMERIC',
    maxFinalExamAttempts: 3,
    rejectionReason: null,
    status: 'ACTIVE',
    weeklyHours: 4,
    weeklyHoursLab: 0,
    evaluationSchemeId: null,
    periodType: null,
    enrollmentDebtBlock: { mode: 'GENERAL', cap: null },
    finalDebtBlock: { mode: 'GENERAL', cap: null },
    ...overrides,
  };
}

export function examBoardTermFixture(overrides = {}) {
  return {
    id: 1,
    description: null,
    endDate: '2026-12-15T00:00:00Z',
    enrollmentEnd: '2026-03-15T00:00:00Z',
    enrollmentOpen: false,
    enrollmentStart: '2026-02-01T00:00:00Z',
    startDate: '2026-03-01T00:00:00Z',
    status: 'ACTIVE',
    type: 'FIRST_SEMESTER',
    year: 2026,
    ...overrides,
  };
}
