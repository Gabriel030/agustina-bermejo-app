import { CircleCheck, CircleX, Loader, Lock, PencilLine, TriangleAlert, Undo2 } from 'lucide-react';

export const BATCH_STATUS_LABELS = {
  DRAFT: 'Borrador',
  FILES_UPLOADED: 'Borrador',
  VALIDATING: 'Revisando',
  VALIDATED: 'Listo para importar',
  VALIDATION_FAILED: 'Con errores',
  COMMITTING: 'Importando',
  COMMITTED: 'Importado',
  PARTIAL: 'Importada en parte',
  FAILED: 'Falló',
  SEALED: 'Cerrada',
  ROLLING_BACK: 'Deshaciendo',
  ROLLED_BACK: 'Deshecha',
};

export const BATCH_STATUS_TONES = {
  DRAFT: 'neutral',
  FILES_UPLOADED: 'neutral',
  VALIDATING: 'accent',
  VALIDATED: 'accent',
  VALIDATION_FAILED: 'danger',
  COMMITTING: 'accent',
  COMMITTED: 'success',
  PARTIAL: 'warning',
  FAILED: 'danger',
  SEALED: 'neutral',
  ROLLING_BACK: 'accent',
  ROLLED_BACK: 'neutral',
};

export const BATCH_STATUS_ICONS = {
  DRAFT: PencilLine,
  FILES_UPLOADED: PencilLine,
  VALIDATING: Loader,
  VALIDATED: CircleCheck,
  VALIDATION_FAILED: CircleX,
  COMMITTING: Loader,
  COMMITTED: CircleCheck,
  PARTIAL: TriangleAlert,
  FAILED: CircleX,
  SEALED: Lock,
  ROLLING_BACK: Undo2,
  ROLLED_BACK: Undo2,
};

export const ROW_STATUS_LABELS = {
  PENDING: 'Pendientes',
  VALID: 'Correctas',
  ERROR: 'Con error',
  UNCHANGED: 'Ya existían',
  CONFLICT: 'En conflicto',
  COMMITTED: 'Importadas',
  FAILED: 'Fallaron',
};

const REVIEW_STATUSES = ['VALIDATED', 'VALIDATION_FAILED'];
const PROGRESS_STATUSES = ['VALIDATING', 'COMMITTING', 'ROLLING_BACK'];
const REPORT_STATUSES = ['COMMITTED', 'PARTIAL', 'FAILED', 'SEALED', 'ROLLED_BACK'];

export function phaseOf(status) {
  if (REVIEW_STATUSES.includes(status)) return 'review';
  if (PROGRESS_STATUSES.includes(status)) return 'progress';
  if (REPORT_STATUSES.includes(status)) return 'report';
  return 'files';
}

export function countOf(counters, status) {
  return (counters ?? []).reduce((sum, block) => sum + (block.rowsByStatus?.[status] ?? 0), 0);
}

export function totalRows(block) {
  return Object.values(block.rowsByStatus ?? {}).reduce((sum, value) => sum + value, 0);
}

export const MAX_IMPORT_FILE_BYTES = 5 * 1024 * 1024;

export function blockProgress(block) {
  const rows = block.rowsByStatus ?? {};
  const total = totalRows(block) - (rows.UNCHANGED ?? 0) - (rows.ERROR ?? 0) - (rows.CONFLICT ?? 0);
  const done = (rows.COMMITTED ?? 0) + (rows.FAILED ?? 0);
  return total <= 0 ? 0 : Math.round((done / total) * 100);
}

const ERROR_ROW_STATUSES = ['ERROR', 'FAILED'];

export function batchTemplateLabels(batch) {
  const labels = (batch.files ?? []).map((file) => entityTypeLabel(file.entityType));
  return labels.length ? labels.join(', ') : null;
}

export function batchFileNames(batch) {
  const names = (batch.files ?? []).map((file) => file.originalName);
  if (names.length === 0) return null;
  return names.length === 1 ? names[0] : `${names[0]} +${names.length - 1}`;
}

export function batchRowCount(batch) {
  return (batch.files ?? []).reduce((sum, file) => sum + file.rowCount, 0);
}

export function batchErrorCount(batch) {
  if (!batch.counters?.length) return null;
  return ERROR_ROW_STATUSES.reduce((sum, status) => sum + countOf(batch.counters, status), 0);
}

export function formatSize(bytes) {
  if (bytes < 1024 * 1024) return `${Math.max(1, Math.round(bytes / 1024))} KB`;
  return `${(bytes / (1024 * 1024)).toFixed(1).replace('.', ',')} MB`;
}

export function toCsv(rows) {
  const escape = (value) => `"${String(value ?? '').replaceAll('"', '""')}"`;
  return rows.map((row) => row.map(escape).join(',')).join('\r\n');
}

export const ENTITY_TYPE_LABELS = {
  PERSONS: 'Personas',
  PROGRAMS: 'Carreras',
  SUBJECTS: 'Materias',
  CURRICULUM: 'Plan de estudios',
  PREREQUISITES: 'Correlativas',
  TERMS: 'Períodos lectivos',
  SECTIONS: 'Comisiones',
  PROGRAM_ENROLLMENTS: 'Inscripciones a carrera',
  SECTION_ENROLLMENTS: 'Cursadas',
  GRADE_ITEMS: 'Notas por examen y parcial',
  ATTENDANCES: 'Asistencia por clase',
  GRADUATIONS: 'Egresos',
  MIRROR_PAYERS: 'Alumnos que pagan por fuera',
};

export function entityTypeLabel(entityType) {
  return ENTITY_TYPE_LABELS[entityType] ?? entityType;
}

export const ROLLBACK_STATUSES = ['COMMITTED', 'PARTIAL', 'FAILED'];

export function saveBlobAs(blob, filename) {
  const url = URL.createObjectURL(blob);
  const link = document.createElement('a');
  link.href = url;
  link.download = filename;
  link.click();
  URL.revokeObjectURL(url);
}

export function downloadTextFile(name, text) {
  const url = URL.createObjectURL(new Blob(['﻿', text], { type: 'text/csv;charset=utf-8' }));
  const link = document.createElement('a');
  link.href = url;
  link.download = name;
  link.click();
  URL.revokeObjectURL(url);
}
