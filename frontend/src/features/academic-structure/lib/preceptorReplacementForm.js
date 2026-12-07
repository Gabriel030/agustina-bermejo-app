import { daysBetween, formatIsoDate } from '@/features/academic-structure/lib/preceptorReplacement';
import { pluralize } from '@/features/academic-structure/lib/preceptorCoverage';

export const REPLACEMENT_FORM_STEPS = [
  { key: 'changes', label: 'Cambios' },
  { key: 'confirm', label: 'Confirmar' },
];

export const EMPTY_REPLACEMENT_DRAFT = {
  holderPersonId: '',
  replacementPersonId: '',
  assignmentKeys: [],
  startsOn: '',
  endsOn: '',
};

const ASSIGNMENT_GROUPS = [
  { kind: 'SUBJECT_SECTION', source: 'subjectSections', label: 'Comisiones de carrera' },
  { kind: 'COURSE_SECTION', source: 'courseSections', label: 'Comisiones de curso' },
  { kind: 'PROGRAM_COHORT', source: 'programCohorts', label: 'Cohortes' },
];

const DRAFT_FIELD_ORDER = ['holderPersonId', 'assignmentKeys', 'replacementPersonId', 'startsOn', 'endsOn'];

export const NO_ASSIGNMENTS_MESSAGE = 'El titular no tiene comisiones ni cohortes asignadas.';

const SERVER_FAILURE_FIELDS = {
  PRECEPTOR_COVERAGE_HOLDER_NOT_ACTIVE: 'holderPersonId',
  PRECEPTOR_COVERAGE_REPLACEMENT_NOT_ACTIVE: 'replacementPersonId',
  PRECEPTOR_COVERAGE_SAME_PERSON: 'replacementPersonId',
  PRECEPTOR_COVERAGE_TARGETS_REQUIRED: 'assignmentKeys',
  PRECEPTOR_COVERAGE_TARGET_NOT_ASSIGNED_TO_HOLDER: 'assignmentKeys',
  PRECEPTOR_COVERAGE_OVERLAP: 'assignmentKeys',
  PRECEPTOR_COVERAGE_DATES_INVALID: 'endsOn',
  PRECEPTOR_COVERAGE_START_IN_PAST: 'startsOn',
};

export function assignmentKey(kind, id) {
  return `${kind}:${id}`;
}

export function assignmentGroups(holderAssignments) {
  return ASSIGNMENT_GROUPS.map((group) => ({
    kind: group.kind,
    label: group.label,
    items: (holderAssignments?.[group.source] ?? []).map((target) => ({
      key: assignmentKey(group.kind, target.id),
      name: target.name,
      context: target.context,
    })),
  }));
}

export function assignmentCount(holderAssignments) {
  return ASSIGNMENT_GROUPS.reduce((total, group) => total + (holderAssignments?.[group.source]?.length ?? 0), 0);
}

export function toggleKey(keys, key) {
  return keys.includes(key) ? keys.filter((item) => item !== key) : [...keys, key];
}

function selectedAssignmentNames(holderAssignments, keys) {
  return assignmentGroups(holderAssignments)
    .flatMap((group) => group.items)
    .filter((item) => keys.includes(item.key))
    .map((item) => item.name);
}

function idsOfKind(keys, kind) {
  const prefix = `${kind}:`;
  return keys.filter((key) => key.startsWith(prefix)).map((key) => Number(key.slice(prefix.length)));
}

export function replacementRequestFrom(draft) {
  return {
    holderPersonId: Number(draft.holderPersonId),
    replacementPersonId: Number(draft.replacementPersonId),
    startsOn: draft.startsOn,
    endsOn: draft.endsOn,
    subjectSectionIds: idsOfKind(draft.assignmentKeys, 'SUBJECT_SECTION'),
    courseSectionIds: idsOfKind(draft.assignmentKeys, 'COURSE_SECTION'),
    programCohortIds: idsOfKind(draft.assignmentKeys, 'PROGRAM_COHORT'),
  };
}

export function draftIssues(draft, { today, holderAssignments }) {
  const issues = {};
  if (!draft.holderPersonId) issues.holderPersonId = 'Elegí el titular.';
  if (!draft.replacementPersonId) issues.replacementPersonId = 'Elegí el reemplazante.';
  else if (draft.replacementPersonId === draft.holderPersonId) {
    issues.replacementPersonId = 'El titular y el reemplazante deben ser personas distintas.';
  }
  if (draft.holderPersonId && holderAssignments && assignmentCount(holderAssignments) === 0) {
    issues.assignmentKeys = NO_ASSIGNMENTS_MESSAGE;
  } else if (!draft.assignmentKeys.length) {
    issues.assignmentKeys = 'Elegí al menos una comisión o cohorte.';
  }
  if (!draft.startsOn) issues.startsOn = 'Elegí la fecha de inicio.';
  else if (draft.startsOn < today) issues.startsOn = 'La fecha de inicio no puede ser anterior a hoy.';
  if (!draft.endsOn) issues.endsOn = 'Elegí la fecha de fin.';
  else if (draft.startsOn && draft.endsOn < draft.startsOn) issues.endsOn = 'La fecha de fin no puede ser anterior a la de inicio.';
  return issues;
}

export function firstDraftIssue(issues) {
  return DRAFT_FIELD_ORDER.map((field) => issues[field]).find(Boolean) ?? null;
}

export function visibleDraftIssues(issues, touched) {
  return Object.fromEntries(
    Object.entries(issues).filter(([field, message]) => touched[field] || message === NO_ASSIGNMENTS_MESSAGE),
  );
}

export function serverFailureField(code) {
  return SERVER_FAILURE_FIELDS[code] ?? null;
}

export function replacementChangeRows({ holderName, replacementName, holderAssignments, draft, today }) {
  const assignmentNames = selectedAssignmentNames(holderAssignments, draft.assignmentKeys);
  const assignmentTotal = assignmentNames.length;
  const days = daysBetween(draft.startsOn, draft.endsOn) + 1;
  const untilStart = daysBetween(today, draft.startsOn);
  return [
    { key: 'coverer', label: 'Quién cubre', today: holderName, next: replacementName, difference: 'Reemplazo nuevo' },
    {
      key: 'assignments',
      label: 'Comisiones',
      today: 'Sin reemplazo',
      next: assignmentNames.join(', '),
      difference: `${assignmentTotal} ${pluralize(assignmentTotal, 'comisión', 'comisiones')}`,
    },
    {
      key: 'from',
      label: 'Desde',
      today: null,
      next: formatIsoDate(draft.startsOn),
      difference: untilStart > 0 ? `Empieza en ${untilStart} ${pluralize(untilStart, 'día', 'días')}` : 'Empieza hoy',
    },
    { key: 'until', label: 'Hasta', today: null, next: formatIsoDate(draft.endsOn), difference: `${days} ${pluralize(days, 'día', 'días')}` },
    {
      key: 'pending',
      label: 'Solicitudes pendientes',
      today: 'En la comisión',
      next: 'En la comisión',
      difference: 'No se mueven',
      unchanged: true,
    },
  ];
}

export function replacementCreatedMessage(coverage) {
  return `Reemplazo creado. ${coverage.replacementName} ve las comisiones de ${coverage.holderName} desde el ${formatIsoDate(coverage.startsOn)}.`;
}
