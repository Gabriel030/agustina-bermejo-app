export function syllabusVersionFixture(overrides = {}) {
  return {
    id: 101,
    number: 1,
    status: 'PUBLISHED',
    publishedAt: '2026-11-20T12:00:00Z',
    updatedAt: '2026-11-20T12:00:00Z',
    formationGroup: 'Formación general',
    formationOrder: 1,
    introduction: 'Introduce los contenidos básicos de la materia.',
    learningOutcomes: ['Reconoce los conceptos básicos'],
    units: [{ title: 'Unidad 1', content: 'Contenidos introductorios', topics: ['Tema A'] }],
    references: [{ kind: 'BASIC', text: 'Libro básico' }],
    evaluationReferences: 'Parcial escrito',
    professionalPractice: null,
    learningEnvironment: null,
    teachingProfile: null,
    resolutionHours: 64,
    weeklyModules: 4,
    ...overrides,
  };
}

export function syllabusViewFixture(overrides = {}) {
  return {
    current: null,
    draft: null,
    origin: null,
    relation: null,
    sharedByCount: 0,
    syllabusId: null,
    versions: [],
    ...overrides,
  };
}

export function syllabusVersionSummaryFixture(version) {
  return { number: version.number, publishedAt: version.publishedAt, status: version.status };
}
