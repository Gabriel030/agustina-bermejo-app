const TIMESTAMP = '2026-12-12T10:00:00';

export function gradingRuleFixture(overrides = {}) {
  return {
    name: 'Trabajo práctico desaprobado',
    outcome: 'FAILED',
    connector: 'OR',
    conditions: [{ instance: { kind: 'COURSEWORK', number: 1 }, operator: 'LESS', threshold: 4 }],
    finalGradeFrom: [],
    otherwise: false,
    position: 1,
    ...overrides,
  };
}

export function gradingRuleSetVersionFixture(number, rules, state = 'PUBLISHED') {
  return {
    number,
    state,
    publishedAt: state === 'PUBLISHED' ? TIMESTAMP : null,
    publishedById: state === 'PUBLISHED' ? 3 : null,
    validFromCycleId: null,
    rules,
  };
}

export function accreditationRulesFixture() {
  return [
    gradingRuleFixture({ position: 1 }),
    gradingRuleFixture({
      name: 'Promociona con todos los parciales',
      outcome: 'PROMOTES',
      connector: 'AND',
      conditions: [
        { instance: { kind: 'EXAM', number: 1 }, operator: 'GREATER_OR_EQUAL', threshold: 7 },
        { instance: { kind: 'EXAM', number: 2 }, operator: 'GREATER_OR_EQUAL', threshold: 7 },
      ],
      finalGradeFrom: [{ kind: 'EXAMS_AVERAGE', number: 0 }],
      position: 2,
    }),
    gradingRuleFixture({
      name: 'Parcial desaprobado',
      outcome: 'FAILED',
      connector: 'OR',
      conditions: [
        { instance: { kind: 'EXAM', number: 1 }, operator: 'LESS', threshold: 4 },
        { instance: { kind: 'EXAM', number: 2 }, operator: 'LESS', threshold: 4 },
      ],
      position: 3,
    }),
    gradingRuleFixture({
      name: 'Regular, va a final',
      outcome: 'GOES_TO_FINAL',
      connector: 'AND',
      conditions: [],
      otherwise: true,
      position: 4,
    }),
  ];
}

export function gradingRuleSetDetailFixture(overrides = {}) {
  return {
    id: 2,
    name: 'Materias con final y 2 parciales',
    family: 'GRADES',
    status: 'ACTIVE',
    revision: 7,
    createdAt: TIMESTAMP,
    createdById: 3,
    updatedAt: TIMESTAMP,
    updatedById: 3,
    publishedVersion: gradingRuleSetVersionFixture(3, accreditationRulesFixture()),
    draftVersion: null,
    ...overrides,
  };
}

export function gradingRuleSetSummaryFixtures() {
  return [
    {
      id: null,
      name: 'Plantilla por defecto del sistema',
      systemDefault: true,
      status: 'ACTIVE',
      publishedVersionNumber: 1,
      draftVersionNumber: null,
      updatedAt: null,
      updatedById: null,
      family: 'GRADES',
    },
    {
      id: 2,
      name: 'Materias con final y 2 parciales',
      systemDefault: false,
      status: 'ACTIVE',
      publishedVersionNumber: 3,
      draftVersionNumber: null,
      updatedAt: TIMESTAMP,
      updatedById: 3,
      family: 'GRADES',
    },
    {
      id: 5,
      name: 'Talleres sin final',
      systemDefault: false,
      status: 'DRAFT',
      publishedVersionNumber: null,
      draftVersionNumber: 1,
      updatedAt: '2026-12-20T09:00:00',
      updatedById: 3,
      family: 'GRADES',
    },
    {
      id: 6,
      name: 'Régimen 2024 con promoción al 8',
      systemDefault: false,
      status: 'RETIRED',
      publishedVersionNumber: 2,
      draftVersionNumber: null,
      updatedAt: '2026-03-03T11:00:00',
      updatedById: 4,
      family: 'GRADES',
    },
  ];
}

export function gradingRuleSetDraftDetailFixture(overrides = {}) {
  return gradingRuleSetDetailFixture({
    status: 'DRAFT',
    revision: 1,
    publishedVersion: null,
    draftVersion: gradingRuleSetVersionFixture(1, accreditationRulesFixture(), 'DRAFT'),
    ...overrides,
  });
}
