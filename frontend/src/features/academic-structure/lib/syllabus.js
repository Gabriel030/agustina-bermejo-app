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

export const SYLLABUS_REFERENCE_KINDS = {
  BASIC: 'BASIC',
  COMPLEMENTARY: 'COMPLEMENTARY',
};

const CHANGED_FIELD_LABELS = [
  ['formationGroup', 'Agrupador de formación'],
  ['resolutionHours', 'Carga horaria'],
  ['introduction', 'Síntesis introductoria'],
  ['evaluationReferences', 'Referenciales de evaluación'],
  ['professionalPractice', 'Prácticas profesionalizantes'],
  ['learningEnvironment', 'Entorno de aprendizaje'],
  ['teachingProfile', 'Perfil docente'],
  ['bibliographyBasic', 'Bibliografía básica'],
  ['bibliographyComplementary', 'Bibliografía complementaria'],
];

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
    learningOutcomes: [],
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
    learningOutcomes: version.learningOutcomes.map((text) => ({ text })),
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

function outcomesRequestFrom(outcomes) {
  return outcomes.map((outcome) => textFromField(outcome.text)).filter((text) => text.length > 0);
}

export function syllabusDraftRequest(values) {
  return {
    formationGroup: textFromField(values.formationGroup),
    formationOrder: integerFromField(values.formationOrder),
    introduction: textFromField(values.introduction),
    learningOutcomes: outcomesRequestFrom(values.learningOutcomes),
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

export function syllabusOriginPhrase(kind) {
  return kind === 'course-subject' ? 'el módulo de origen' : 'la materia de origen';
}

export function syllabusNounFor(kind) {
  return kind === 'course-subject' ? 'módulo' : 'materia';
}

export function syllabusSharingLabel(kind, count) {
  const noun = kind === 'course-subject' ? (count === 1 ? 'módulo' : 'módulos') : count === 1 ? 'materia' : 'materias';
  return `${count} ${noun}`;
}

function countLabel(count, singular, plural) {
  return `${count} ${count === 1 ? singular : plural}`;
}

function sameUnit(first, second) {
  return first.content === second.content && first.topics === second.topics;
}

function unitsChangeLine(baselineUnits, draftUnits) {
  const baselineTitles = baselineUnits.map((unit) => unit.title);
  const draftTitles = draftUnits.map((unit) => unit.title);
  const added = draftUnits.filter((unit) => !baselineTitles.includes(unit.title)).length;
  const removed = baselineUnits.filter((unit) => !draftTitles.includes(unit.title)).length;
  const edited = draftUnits.filter((unit) => {
    if (!baselineTitles.includes(unit.title)) return false;
    return !sameUnit(unit, baselineUnits[baselineTitles.indexOf(unit.title)]);
  }).length;
  return `Unidades: ${countLabel(added, 'agregada', 'agregadas')}, ${countLabel(removed, 'quitada', 'quitadas')}, ${countLabel(edited, 'editada', 'editadas')}.`;
}

function outcomesChangeLine(baselineOutcomes, draftOutcomes) {
  const difference = draftOutcomes.length - baselineOutcomes.length;
  if (difference === 0) return null;
  const change = difference > 0 ? countLabel(difference, 'agregado', 'agregados') : countLabel(-difference, 'quitado', 'quitados');
  return `Resultados de aprendizaje: ${change}.`;
}

export function syllabusChanges(baselineValues, draftValues) {
  const baseline = baselineValues ?? emptySyllabusValues();
  const fieldLines = CHANGED_FIELD_LABELS.filter(([key]) => baseline[key] !== draftValues[key]).map(([, label]) => `${label}: editada.`);
  return [
    unitsChangeLine(baseline.units, draftValues.units),
    outcomesChangeLine(baseline.learningOutcomes, draftValues.learningOutcomes),
    ...fieldLines,
  ].filter(Boolean);
}

export function syllabusVersionRows({ syllabus, isEditing, isDirty, selectedNumber }) {
  const currentNumber = syllabus.current?.number ?? null;
  const draftRow = isEditing && syllabus.draft ? [draftVersionRow(syllabus.draft, isDirty)] : [];
  const publishedRows = syllabus.versions
    .filter((version) => version.status !== 'DRAFT')
    .map((version) => publishedVersionRow(version, currentNumber, selectedNumber));
  return [...draftRow, ...publishedRows];
}

function draftVersionRow(draft, isDirty) {
  return {
    key: `draft-${draft.number}`,
    label: `Versión ${draft.number}`,
    sub: isDirty ? 'En edición · con cambios sin guardar' : `Borrador guardado el ${formatSyllabusDate(draft.updatedAt)}`,
    tag: 'Borrador',
    tone: 'warning',
    viewNumber: undefined,
  };
}

function publishedVersionRow(version, currentNumber, selectedNumber) {
  const isCurrent = version.number === currentNumber;
  const isShown = selectedNumber === null ? isCurrent : selectedNumber === version.number;
  return {
    key: `version-${version.number}`,
    label: `Versión ${version.number}`,
    sub: formatSyllabusDate(version.publishedAt),
    tag: isCurrent ? 'Vigente' : 'Histórica',
    tone: isCurrent ? 'success' : 'neutral',
    viewNumber: isShown ? undefined : isCurrent ? null : version.number,
    isShown,
  };
}
