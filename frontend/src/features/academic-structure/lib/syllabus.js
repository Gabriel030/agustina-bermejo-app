export const SYLLABUS_OWNERS = {
  subject: {
    kind: 'subject',
    apiPath: '/subjects',
    queryKey: 'subjects',
    permission: 'academicstructure.manage_subjects',
    ownerLabel: 'Materia',
    fieldsProfile: 'full',
  },
  'course-subject': {
    kind: 'course-subject',
    apiPath: '/course-subjects',
    queryKey: 'course-subjects',
    permission: 'academicstructure.manage_courses',
    ownerLabel: 'Módulo del curso',
    fieldsProfile: 'course',
  },
};

export const SYLLABUS_RELATION_LABELS = {
  OWN: 'Propio',
  ASSOCIATED: 'Asociado',
};

export const SYLLABUS_VERSION_STATUS_LABELS = {
  DRAFT: 'Borrador',
  PUBLISHED: 'Publicada',
};

export const SYLLABUS_REFERENCE_KINDS = {
  BASIC: 'BASIC',
  COMPLEMENTARY: 'COMPLEMENTARY',
};

export function syllabusOwner(kind, id) {
  return { kind, id: Number(id), ...SYLLABUS_OWNERS[kind] };
}

export function syllabusApiPath(owner) {
  return `${SYLLABUS_OWNERS[owner.kind].apiPath}/${owner.id}/syllabus`;
}

export function syllabusQueryKey(owner) {
  return ['syllabus', owner.kind, owner.id];
}

export function emptySyllabusValues() {
  return {
    formationGroup: '',
    formationOrder: '0',
    introduction: '',
    learningOutcomes: '',
    units: [],
    evaluationReferences: '',
    bibliographyBasic: '',
    bibliographyComplementary: '',
    professionalPractice: '',
    learningEnvironment: '',
    teachingProfile: '',
    resolutionHours: '',
    weeklyModules: '',
  };
}

export function syllabusValuesFromVersion(version) {
  if (!version) return emptySyllabusValues();
  return {
    formationGroup: version.formationGroup ?? '',
    formationOrder: String(version.formationOrder ?? 0),
    introduction: version.introduction ?? '',
    learningOutcomes: version.learningOutcomes.join('\n'),
    units: version.units.map((unit) => ({ title: unit.title, content: unit.content ?? '', topics: unit.topics.join('\n') })),
    evaluationReferences: version.evaluationReferences ?? '',
    bibliographyBasic: referenceTextsOf(version.references, SYLLABUS_REFERENCE_KINDS.BASIC),
    bibliographyComplementary: referenceTextsOf(version.references, SYLLABUS_REFERENCE_KINDS.COMPLEMENTARY),
    professionalPractice: version.professionalPractice ?? '',
    learningEnvironment: version.learningEnvironment ?? '',
    teachingProfile: version.teachingProfile ?? '',
    resolutionHours: version.resolutionHours ? String(version.resolutionHours) : '',
    weeklyModules: version.weeklyModules ? String(version.weeklyModules) : '',
  };
}

function referenceTextsOf(references, kind) {
  return references
    .filter((reference) => reference.kind === kind)
    .map((reference) => reference.text)
    .join('\n');
}

export function splitLines(text) {
  return text
    .split('\n')
    .map((line) => line.trim())
    .filter((line) => line.length > 0);
}

function integerFromField(value) {
  return Math.trunc(Number(value)) || 0;
}

function textFromField(value) {
  return value.trim();
}

function referencesFrom(values) {
  return [
    ...splitLines(values.bibliographyBasic).map((text) => ({ kind: SYLLABUS_REFERENCE_KINDS.BASIC, text })),
    ...splitLines(values.bibliographyComplementary).map((text) => ({ kind: SYLLABUS_REFERENCE_KINDS.COMPLEMENTARY, text })),
  ];
}

function unitRequestFrom(unit) {
  return { title: textFromField(unit.title), content: textFromField(unit.content), topics: splitLines(unit.topics) };
}

export function syllabusDraftRequest(values) {
  return {
    formationGroup: textFromField(values.formationGroup),
    formationOrder: integerFromField(values.formationOrder),
    introduction: textFromField(values.introduction),
    learningOutcomes: splitLines(values.learningOutcomes),
    units: values.units.map(unitRequestFrom),
    evaluationReferences: textFromField(values.evaluationReferences),
    references: referencesFrom(values),
    professionalPractice: textFromField(values.professionalPractice),
    learningEnvironment: textFromField(values.learningEnvironment),
    teachingProfile: textFromField(values.teachingProfile),
    resolutionHours: integerFromField(values.resolutionHours),
    weeklyModules: integerFromField(values.weeklyModules),
  };
}

export function unitsWithoutTitleCount(units) {
  return units.filter((unit) => unit.title.trim().length === 0).length;
}

export function syllabusCandidates(owner, sources) {
  return sources
    .filter((source) => source.id !== owner.id && source.syllabus !== null && source.syllabus !== undefined)
    .map((source) => ({ id: source.id, name: source.name, context: source.context ?? '' }))
    .sort((first, second) => first.name.localeCompare(second.name, 'es'));
}

export function syllabusFilterCandidates(candidates, search) {
  const term = search.trim().toLowerCase();
  if (term.length === 0) return candidates;
  return candidates.filter((candidate) => `${candidate.name} ${candidate.context}`.toLowerCase().includes(term));
}

export function formatSyllabusDate(isoDate) {
  if (!isoDate) return '—';
  return new Intl.DateTimeFormat('es-AR', { day: 'numeric', month: 'short', year: 'numeric' }).format(new Date(isoDate));
}

export function syllabusPublishBlockedReason({ hasDraft, isDirty, untitledUnits }) {
  if (!hasDraft) return 'Todavía no hay un borrador para publicar.';
  if (isDirty) return 'Guardá el borrador antes de publicar.';
  if (untitledUnits > 0) return `Falta el título de ${untitledUnits === 1 ? 'una unidad' : `${untitledUnits} unidades`}.`;
  return '';
}
