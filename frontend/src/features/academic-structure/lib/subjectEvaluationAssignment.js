import { pluralize } from '@/features/academic-structure/lib/preceptorCoverage';

export const ASSIGN_SUBJECT_EVALUATION_SCHEME_PERMISSION = 'academicstructure.assign_subject_evaluation_scheme';

export const MAX_SUBJECTS_PER_ASSIGNMENT = 200;

const BLOCKED_STATUS = 'BLOCKED';

const DEFAULT_BLOCK_REASON = {
  tone: 'neutral',
  label: 'Sin cambios',
  text: () => 'La materia no se puede modificar.',
};

const BLOCK_REASONS = {
  SECTIONS_CLOSED: {
    tone: 'neutral',
    label: 'Cursada cerrada',
    text: () => 'La cursada de este período está cerrada.',
  },
  INCOMPATIBLE_GRADES: {
    tone: 'danger',
    label: 'Notas incompatibles',
    text: (item, newScheme) =>
      `Tiene ${partialsLoadedText(item.loadedExamCount)} y el esquema nuevo admite ${newScheme?.examCountExpected ?? '—'}.`,
  },
  SUBJECT_UNDER_REVIEW: {
    tone: 'warning',
    label: 'En revisión',
    text: () => 'La materia está en revisión y no se puede modificar.',
  },
  SCHEME_ALREADY_ASSIGNED: {
    tone: 'neutral',
    label: 'Ya tiene este esquema',
    text: () => 'La materia ya usa este esquema de evaluación.',
  },
  SUBJECT_NOT_FOUND: {
    tone: 'danger',
    label: 'No encontrada',
    text: () => 'La materia ya no existe.',
  },
};

function partialsLoadedText(count) {
  return `${count} ${pluralize(count, 'parcial cargado', 'parciales cargados')}`;
}

function partialsText(count) {
  return `${count} ${pluralize(count, 'parcial', 'parciales')}`;
}

function isBlockedItem(item) {
  return item.status === BLOCKED_STATUS;
}

export function parseSelectedSubjectIds(rawSelection) {
  if (!rawSelection) return [];
  const ids = rawSelection
    .split(',')
    .map(Number)
    .filter((id) => Number.isInteger(id) && id > 0);
  return [...new Set(ids)];
}

export function serializeSelectedSubjectIds(subjectIds) {
  return subjectIds.join(',');
}

export function assignmentItemsOf(response) {
  return response?.items ?? [];
}

export function splitAssignmentItems(items) {
  return {
    assignable: items.filter((item) => !isBlockedItem(item)),
    blocked: items.filter(isBlockedItem),
  };
}

export function blockReasonOf(item, newScheme) {
  const view = BLOCK_REASONS[item.reason] ?? DEFAULT_BLOCK_REASON;
  return { tone: view.tone, label: view.label, text: view.text(item, newScheme) };
}

export function changeTextOf(item, { previousScheme, nextScheme }) {
  const nextText = partialsText(nextScheme.examCountExpected);
  if (item.previousEvaluationSchemeId == null) return `Sin evaluación → ${nextText}`;
  if (!previousScheme) return `Cambia a ${nextScheme.name}`;
  return `${previousScheme.examCountExpected} → ${nextText}`;
}

export function gradesSummaryOf(item) {
  if (!item.hasLoadedGrades) return '';
  const parts = [
    item.loadedExamCount > 0 ? partialsText(item.loadedExamCount) : null,
    item.loadedCourseworkCount > 0 ? `${item.loadedCourseworkCount} ${pluralize(item.loadedCourseworkCount, 'TP', 'TPs')}` : null,
    item.finalGradeLoaded ? 'final cargado' : null,
  ];
  return parts.filter(Boolean).join(' · ');
}

export function toggleSubjectIds(selectedIds, subjectIds) {
  const everySelected = subjectIds.every((subjectId) => selectedIds.includes(subjectId));
  if (everySelected) return selectedIds.filter((subjectId) => !subjectIds.includes(subjectId));
  return [...selectedIds, ...subjectIds.filter((subjectId) => !selectedIds.includes(subjectId))];
}
