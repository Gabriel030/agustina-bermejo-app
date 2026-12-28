import { formatDecimal } from '@/lib/formatNumber';

export const EXAM_COUNT_OPTIONS = [1, 2, 3, 4];
export const COURSEWORK_COUNT_OPTIONS = [0, 1, 2, 3];

export const INITIAL_GRADING_RULE_FORM = {
  hasFinal: true,
  examCount: 2,
  courseworkCount: 1,
  minRegularGrade: '4',
  minApprovalGrade: '7',
  promotionMinGrade: '7',
  examGrades: ['8', '9', '', ''],
  courseworkGrades: ['5', '', ''],
  overdueDebt: false,
  documentsIncomplete: false,
  freeByAbsences: false,
};

const RULES_WITH_FINAL = [
  { name: 'Trabajo práctico desaprobado', description: 'Algún trabajo práctico queda por debajo de la nota para regularizar.', outcome: 'Desaprobado', tone: 'danger' },
  { name: 'Promociona con todos los parciales', description: 'Todos los parciales llegan a la nota para promocionar. Nota final: promedio de parciales.', outcome: 'Promociona', tone: 'success' },
  { name: 'Parcial desaprobado', description: 'Algún parcial queda por debajo de la nota para regularizar.', outcome: 'Desaprobado', tone: 'danger' },
  { name: 'Regular, va a final', description: 'En cualquier otro caso.', outcome: 'Va a final', tone: 'accent' },
];

const RULES_WITHOUT_FINAL = [
  { name: 'Trabajo práctico desaprobado', description: 'Algún trabajo práctico queda por debajo de la nota para regularizar.', outcome: 'Desaprobado', tone: 'danger' },
  { name: 'Aprueba por promedio total', description: 'Todos los parciales llegan a la nota para aprobar y el promedio total también.', outcome: 'Promociona', tone: 'success' },
  { name: 'No alcanza la nota de aprobación', description: 'En cualquier otro caso.', outcome: 'Desaprobado', tone: 'danger' },
];

const CONDITION_PRESENTATION = {
  PROMOTES: { label: 'Promociona', tone: 'success' },
  PROMOTION_CONDITIONAL: { label: 'Promoción condicionada', tone: 'warning' },
  GOES_TO_FINAL: { label: 'Va a final', tone: 'accent' },
  FREE: { label: 'Libre por inasistencias', tone: 'neutral' },
  FAILED: { label: 'Desaprobado', tone: 'danger' },
};

const IN_PROGRESS_PRESENTATION = { label: 'En curso', tone: 'neutral' };

function gradeOf(text) {
  return text === '' ? null : Number(text);
}

function gradesOf(texts, count) {
  return texts.slice(0, count).map(gradeOf);
}

function thresholdsOf(form) {
  const thresholds = {
    minRegularGrade: gradeOf(form.minRegularGrade),
    minApprovalGrade: gradeOf(form.minApprovalGrade),
    promotionMinGrade: gradeOf(form.promotionMinGrade),
  };
  return Object.fromEntries(Object.entries(thresholds).filter(([, grade]) => grade !== null));
}

export function buildSimulationRequest(form) {
  return {
    ...thresholdsOf(form),
    examCountExpected: form.examCount,
    courseworkCountExpected: form.courseworkCount,
    hasFinal: form.hasFinal,
    examGrades: gradesOf(form.examGrades, form.examCount),
    courseworkGrades: gradesOf(form.courseworkGrades, form.courseworkCount),
    overdueDebt: form.overdueDebt,
    documentsComplete: !form.documentsIncomplete,
    requirementsPending: false,
    freeByAbsences: form.freeByAbsences,
  };
}

export function examSlotsOf(form) {
  return Array.from({ length: form.examCount }, (_, index) => ({
    id: `grading-rule-exam-${index}`,
    label: `Parcial ${index + 1}`,
    text: form.examGrades[index],
    index,
  }));
}

export function courseworkSlotsOf(form) {
  return Array.from({ length: form.courseworkCount }, (_, index) => ({
    id: `grading-rule-coursework-${index}`,
    label: `Trabajo práctico ${index + 1}`,
    text: form.courseworkGrades[index],
    index,
  }));
}

export function hasAnyGrade(form) {
  return [...examSlotsOf(form), ...courseworkSlotsOf(form)].some((slot) => slot.text !== '');
}

export function fieldIdForMissingLabel(form, label) {
  const slot = [...examSlotsOf(form), ...courseworkSlotsOf(form)].find((candidate) => candidate.label === label);
  return slot?.id ?? null;
}

export function gradingRulesFor(hasFinal) {
  return hasFinal ? RULES_WITH_FINAL : RULES_WITHOUT_FINAL;
}

export function conditionPresentationOf(simulation) {
  if (!simulation.condition) return IN_PROGRESS_PRESENTATION;
  return CONDITION_PRESENTATION[simulation.condition];
}

export function formatFinalGrade(grade) {
  return formatDecimal(grade, { minimumFractionDigits: 2, maximumFractionDigits: 2 });
}

export function resultViewOf({ hasGrades, isPending, isError, error, simulation }) {
  if (!hasGrades) return { kind: 'empty' };
  if (isError) return { kind: error?.status === 403 ? 'forbidden' : 'error' };
  if (isPending || !simulation) return { kind: 'loading' };
  if (simulation.pending) return { kind: 'pending', missing: simulation.missing };
  return { kind: 'result', simulation };
}
