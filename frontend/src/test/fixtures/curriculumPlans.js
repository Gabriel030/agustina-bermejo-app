export function curriculumPlanFixture(overrides = {}) {
  return {
    id: 1,
    programId: 9,
    versionNumber: 1,
    name: 'Plan 2023',
    status: 'ACTIVE',
    validFrom: '2023-03-01',
    validUntil: null,
    graduationDeadline: null,
    totalYears: 3,
    totalCreditsRequired: 0,
    usesCredits: true,
    totalHoursRequired: null,
    locked: false,
    enrolledStudentCount: 0,
    subjectCount: 0,
    resolution: { id: 1, number: 'SIN-DATOS', issuer: 'SIN DATOS', dataPending: true },
    ...overrides,
  };
}

export const PLAN_VERSIONS = [
  curriculumPlanFixture({ id: 11, versionNumber: 1, name: 'Plan 2018', status: 'EXPIRED', validFrom: '2018-03-01', validUntil: '2023-02-28', graduationDeadline: '2026-12-31', locked: true, enrolledStudentCount: 9, subjectCount: 4 }),
  curriculumPlanFixture({ id: 12, versionNumber: 2, name: 'Plan 2023', status: 'ACTIVE', validFrom: '2023-03-01', locked: true, enrolledStudentCount: 124, subjectCount: 5 }),
  curriculumPlanFixture({ id: 13, versionNumber: 3, name: 'Plan 2099', status: 'DRAFT', validFrom: '2099-03-01', subjectCount: 12 }),
  curriculumPlanFixture({ id: 14, versionNumber: 4, name: 'Plan 2100', status: 'DRAFT', validFrom: '2100-03-01' }),
];
