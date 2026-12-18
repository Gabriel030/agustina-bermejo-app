import { gradeColumnLabel } from './gradeGrid';

export function slotId(row) {
  return `${row.sectionKind}-${row.sectionId}-${row.gradeType}-${row.sequenceNumber}`;
}

export function evaluationLabel(row) {
  return gradeColumnLabel({ type: row.gradeType, sequenceNumber: row.sequenceNumber });
}

export function rowTitle(row) {
  return `${evaluationLabel(row)} · ${row.subjectName}`;
}

export function sectionKindFilterLabel(value) {
  if (value === 'PROGRAM') return 'Solo carreras';
  if (value === 'COURSE') return 'Solo cursos';
  return 'Carreras y cursos';
}

export function summarizeAuthorization({ slotCount, gradeCount }) {
  const slots = slotCount === 1 ? '1 evaluación publicada' : `${slotCount} evaluaciones publicadas`;
  return `${slots} (${gradeCount === 1 ? '1 nota' : `${gradeCount} notas`})`;
}

export function uniqueOptions(rows, idKey, labelKey) {
  const seen = new Map();
  rows.forEach((row) => {
    if (row[idKey] != null && !seen.has(row[idKey])) seen.set(row[idKey], row[labelKey]);
  });
  return [...seen.entries()].map(([id, label]) => ({ id: String(id), label })).sort((a, b) => a.label.localeCompare(b.label, 'es'));
}

export const HISTORY_ACTION_LABEL = {
  SUBMITTED: 'Enviada a autorización',
  RETURNED: 'Devuelta al docente',
  PUBLISHED: 'Publicada',
};
