export const API_BASE = 'http://localhost:8080';

export const CURRENT_RESOLUTION = {
  id: 3,
  number: '1010/22',
  issuer: 'Dirección de Educación Superior',
  issuedOn: '2022-06-01',
  effectiveFrom: '2022-07-01',
  status: 'CURRENT',
  notes: null,
  transitionClause: null,
  supersedesResolutionId: null,
  rectifiesResolutionId: null,
  dataPending: false,
  plans: [],
};

export const DRAFT_RESOLUTION = {
  id: 7,
  number: '2020/25',
  issuer: 'Dirección de Educación Superior',
  issuedOn: '2025-03-01',
  effectiveFrom: '2025-03-01',
  status: 'DRAFT',
  notes: null,
  transitionClause: 'Finalizarán sus estudios por el diseño anterior.',
  supersedesResolutionId: 3,
  rectifiesResolutionId: null,
  dataPending: false,
  plans: [],
};

export function planFixture(overrides = {}) {
  return {
    id: 21,
    programId: 9,
    versionNumber: 2,
    name: 'Plan 2025',
    status: 'DRAFT',
    validFrom: '2025-03-01',
    validUntil: null,
    graduationDeadline: '2030-12-31',
    totalYears: 3,
    totalCreditsRequired: 200,
    usesCredits: true,
    totalHoursRequired: 600,
    locked: false,
    enrolledStudentCount: 0,
    subjectCount: 4,
    resolution: { id: 0, number: 'SIN-DATOS', issuer: 'SIN DATOS', dataPending: true },
    ...overrides,
  };
}

export function precheckFixture(overrides = {}) {
  return {
    planId: 21,
    previousPlanId: 20,
    blocked: false,
    usesCredits: true,
    availableCredits: 200,
    requiredCredits: 200,
    missingCredits: 0,
    totalsDefined: true,
    warnings: [],
    ...overrides,
  };
}

export function mappingItemFixture(overrides = {}) {
  return {
    kind: 'SAME',
    fromSubjectId: 1,
    fromSubjectName: 'Matemática I',
    toSubjectId: 1,
    toSubjectName: 'Matemática I',
    approvalTransfer: null,
    approvedStudentCount: 0,
    carryRegularity: true,
    changes: [],
    mergeRule: null,
    notes: null,
    proposed: false,
    regularStudentCount: 0,
    ...overrides,
  };
}

export const MAPPING_ITEMS = [
  mappingItemFixture(),
  mappingItemFixture({
    kind: 'REPLACED',
    fromSubjectId: 3,
    fromSubjectName: 'Física',
    toSubjectId: 4,
    toSubjectName: 'Física General',
    approvalTransfer: true,
    carryRegularity: false,
  }),
  mappingItemFixture({
    kind: 'REMOVED',
    fromSubjectId: 5,
    fromSubjectName: 'Dibujo',
    toSubjectId: null,
    toSubjectName: null,
    carryRegularity: false,
  }),
  mappingItemFixture({
    kind: 'ADDED',
    fromSubjectId: null,
    fromSubjectName: null,
    toSubjectId: 6,
    toSubjectName: 'Programación',
    carryRegularity: false,
  }),
];

export function mappingFixture(overrides = {}) {
  return {
    id: 40,
    fromPlanId: 20,
    toPlanId: 21,
    version: 1,
    status: 'DRAFT',
    createdAt: '2026-12-01T10:00:00',
    publishedAt: null,
    publishedById: null,
    submittedById: null,
    submittedAt: null,
    returnedById: null,
    returnedAt: null,
    returnedNotes: null,
    validationSnapshot: null,
    outdated: false,
    fromPlan: { id: 20, name: 'Plan 2022', resolutionNumber: '1010/22', versionNumber: 1 },
    toPlan: { id: 21, name: 'Plan 2025', resolutionNumber: '2020/25', versionNumber: 2 },
    items: MAPPING_ITEMS,
    validation: { errors: [], publishable: true, warnings: [] },
    ...overrides,
  };
}

export function mappingSummaryFixture(overrides = {}) {
  return {
    id: 40,
    fromPlanId: 20,
    toPlanId: 21,
    version: 1,
    status: 'DRAFT',
    createdAt: '2026-12-01T10:00:00',
    publishedAt: null,
    ...overrides,
  };
}

export const PERMISSIONS_ALL = [
  'academicstructure.resolution_view',
  'academicstructure.resolution_manage',
  'academicstructure.resolution_map',
  'academicstructure.resolution_apply',
];
