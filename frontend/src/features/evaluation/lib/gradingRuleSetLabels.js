import { formatDecimal } from '@/lib/formatNumber';

export const OUTCOME_OPTIONS = [
  { value: 'PROMOTES', label: 'Promociona' },
  { value: 'GOES_TO_FINAL', label: 'Va a final' },
  { value: 'FAILED', label: 'Desaprobado' },
];

export const OUTCOME_LABELS = {
  PROMOTES: 'Promociona',
  GOES_TO_FINAL: 'Va a final',
  FAILED: 'Desaprobado',
  IN_PROGRESS: 'En curso',
};

export const OUTCOME_TONES = {
  PROMOTES: 'success',
  GOES_TO_FINAL: 'accent',
  FAILED: 'danger',
  IN_PROGRESS: 'neutral',
};

export const CONNECTOR_OPTIONS = [
  { value: 'AND', label: 'todas las condiciones' },
  { value: 'OR', label: 'alguna de las condiciones' },
];

export const OPERATOR_OPTIONS = [
  { value: 'GREATER_OR_EQUAL', label: 'es mayor o igual a' },
  { value: 'GREATER', label: 'es mayor que' },
  { value: 'LESS_OR_EQUAL', label: 'es menor o igual a' },
  { value: 'LESS', label: 'es menor que' },
  { value: 'EQUAL', label: 'es igual a' },
];

export const STATUS_PRESENTATION = {
  SYSTEM: { label: 'Del sistema', tone: 'neutral' },
  ACTIVE: { label: 'Activo', tone: 'success' },
  DRAFT: { label: 'Borrador', tone: 'warning' },
  RETIRED: { label: 'Dado de baja', tone: 'neutral' },
};

export const BASE_INSTANCE_OPTIONS = [
  { value: 'EXAM:1', kind: 'EXAM', number: 1 },
  { value: 'EXAM:2', kind: 'EXAM', number: 2 },
  { value: 'COURSEWORK:1', kind: 'COURSEWORK', number: 1 },
  { value: 'EXAMS_AVERAGE:0', kind: 'EXAMS_AVERAGE', number: 0 },
  { value: 'TOTAL_AVERAGE:0', kind: 'TOTAL_AVERAGE', number: 0 },
];

export function instanceValueOf(kind, number) {
  return `${kind}:${number}`;
}

export function instanceLabelOf(kind, number) {
  switch (kind) {
    case 'EXAM':
      return `Parcial ${number}`;
    case 'COURSEWORK':
      return `Trabajo práctico ${number}`;
    case 'EXAMS_AVERAGE':
      return 'Promedio de parciales';
    case 'TOTAL_AVERAGE':
      return 'Promedio total';
    default:
      return kind;
  }
}

export function instanceLabelOfValue(value) {
  const [kind, number] = value.split(':');
  return instanceLabelOf(kind, Number(number));
}

export function parseInstanceValue(value) {
  const [kind, number] = value.split(':');
  return { kind, number: Number(number) };
}

export function operatorLabelOf(operator) {
  return OPERATOR_OPTIONS.find((option) => option.value === operator)?.label ?? operator;
}

export function outcomeLabelOf(outcome) {
  return OUTCOME_LABELS[outcome] ?? '';
}

export function formatThreshold(text) {
  const grade = Number(String(text).replace(',', '.'));
  return formatDecimal(grade, { minimumFractionDigits: 2, maximumFractionDigits: 2 });
}

export function statusPresentationOf(ruleSet) {
  if (ruleSet.systemDefault) return STATUS_PRESENTATION.SYSTEM;
  return STATUS_PRESENTATION[ruleSet.status];
}

export function versionNumberOf(ruleSet) {
  return ruleSet.publishedVersionNumber ?? ruleSet.draftVersionNumber ?? '—';
}
