import { formatDecimal } from '@/lib/formatNumber';

export const GRID_CONDITION = {
  IN_PROGRESS: { tone: 'accent', label: 'Cursando' },
  REGULAR: { tone: 'success', label: 'Cursada regular' },
  FREE: { tone: 'danger', label: 'Libre por inasistencias' },
  APPROVED: { tone: 'success', label: 'Aprobado' },
  FAILED: { tone: 'danger', label: 'Desaprobado' },
  APPROVAL_PENDING: { label: 'Promocionada · falta aprobar', tone: 'warning' },
};

export function pendingRequirementsText(pendingRequirements) {
  return pendingRequirements?.length ? `falta: ${pendingRequirements.join(', ')}` : '';
}

export function gradeColumnKey(type, sequenceNumber) {
  return `${type}-${sequenceNumber}`;
}

export function gradeColumnLabel({ type, sequenceNumber }) {
  if (type === 'EXAM') return `Parcial ${sequenceNumber}`;
  if (type === 'TP') return `TP ${sequenceNumber}`;
  return sequenceNumber > 1 ? `Final ${sequenceNumber}` : 'Final';
}

export function draftKey(enrollmentId, type, sequenceNumber) {
  return `${enrollmentId}:${gradeColumnKey(type, sequenceNumber)}`;
}

export function formatScore(score) {
  return score == null ? '' : formatDecimal(Number(score), { useGrouping: false });
}

export function parseScore(text) {
  const trimmed = String(text ?? '').trim();
  if (trimmed === '') return null;
  const value = Number(trimmed.replace(',', '.'));
  return Number.isNaN(value) ? Number.NaN : value;
}

export function isValidScore(value) {
  return value >= 1 && value <= 10 && Math.abs(value * 100 - Math.round(value * 100)) < 1e-9;
}

export function scoreTextState(text) {
  const value = parseScore(text);
  if (value === null) return 'empty';
  return isValidScore(value) ? 'valid' : 'invalid';
}

function savedDay(saved) {
  return saved?.date ? saved.date.slice(0, 10) : '';
}

function seedDraft(saved) {
  return { score: formatScore(saved?.score), comments: saved?.comments ?? '', date: savedDay(saved) };
}

function differsFromSaved(draft, saved) {
  const seed = seedDraft(saved);
  return draft.score !== seed.score || draft.comments !== seed.comments || draft.date !== seed.date;
}

export function patchDraft(drafts, key, saved, patch) {
  const next = { ...(drafts[key] ?? seedDraft(saved)), ...patch };
  const rest = { ...drafts };
  if (!differsFromSaved(next, saved)) {
    delete rest[key];
    return rest;
  }
  rest[key] = next;
  return rest;
}

export function settleDraft(drafts, key) {
  const draft = drafts[key];
  if (!draft || scoreTextState(draft.score) !== 'empty') return drafts;
  const rest = { ...drafts };
  delete rest[key];
  return rest;
}

export function correctionOf(draft, saved) {
  if (!draft || saved?.score == null) return null;
  const value = parseScore(draft.score);
  if (value === null || !isValidScore(value) || value === saved.score) return null;
  return { previous: saved.score, next: value };
}

export function nowLocalDateTime(now = new Date()) {
  const pad = (number) => String(number).padStart(2, '0');
  return `${now.getFullYear()}-${pad(now.getMonth() + 1)}-${pad(now.getDate())}T${pad(now.getHours())}:${pad(now.getMinutes())}:${pad(now.getSeconds())}`;
}

export function buildGradePayload({ column, draft, saved, now }) {
  const day = savedDay(saved);
  const date = draft.date && draft.date !== day ? `${draft.date}T12:00:00` : (saved?.date ?? nowLocalDateTime(now));
  return {
    type: column.type,
    sequenceNumber: column.sequenceNumber,
    score: parseScore(draft.score),
    date,
    comments: draft.comments.trim() === '' ? null : draft.comments.trim(),
  };
}

const gradeIndexByStudentGrades = new WeakMap();

function gradeCellKey(type, sequenceNumber) {
  return `${type}|${sequenceNumber}`;
}

function gradeIndexOf(grades) {
  let index = gradeIndexByStudentGrades.get(grades);
  if (!index) {
    index = new Map();
    for (const grade of grades) {
      const key = gradeCellKey(grade.type, grade.sequenceNumber);
      if (!index.has(key)) index.set(key, grade);
    }
    gradeIndexByStudentGrades.set(grades, index);
  }
  return index;
}

export function findSavedCell(student, column) {
  return gradeIndexOf(student.grades).get(gradeCellKey(column.type, column.sequenceNumber));
}

export function collectPendingJobs({ students, columns, drafts, statuses, now }) {
  const jobs = [];
  for (const student of students) {
    for (const column of columns) {
      if (isColumnLocked(column)) continue;
      const key = draftKey(student.enrollmentId, column.type, column.sequenceNumber);
      const draft = drafts[key];
      if (!draft || statuses[key] === 'saving' || scoreTextState(draft.score) !== 'valid') continue;
      const saved = findSavedCell(student, column);
      jobs.push({ key, enrollmentId: student.enrollmentId, payload: buildGradePayload({ column, draft, saved, now }) });
    }
  }
  return jobs;
}

export function hasInvalidDraft(drafts) {
  return Object.values(drafts).some((draft) => scoreTextState(draft.score) === 'invalid');
}

export function summarizeSave(saved, failed) {
  if (failed > 0) return `${saved} guardadas, ${failed} con error`;
  return saved === 1 ? '1 nota guardada' : `${saved} notas guardadas`;
}

export function schemeSummary(grid) {
  const parts = [];
  if (grid.minRegularGrade != null) parts.push(`Cursada regular desde ${formatScore(grid.minRegularGrade)}`);
  if (grid.minApprovalGrade != null) parts.push(`aprueba con ${formatScore(grid.minApprovalGrade)}`);
  if (grid.promotionMinGrade != null) parts.push(`promoción desde ${formatScore(grid.promotionMinGrade)}`);
  return parts.join(', ');
}

export const SECRETARIAT_AUTHORIZATION = 'SECRETARIAT_AUTHORIZATION';

export function isColumnPending(column) {
  return column.type !== 'FINAL' && column.submissionStatus === 'PENDING_AUTHORIZATION';
}

export function isColumnReturned(column) {
  return column.type !== 'FINAL' && column.published !== true && column.submissionStatus === 'RETURNED';
}

export function isColumnLocked(column) {
  return column.type !== 'FINAL' && (column.published === true || isColumnPending(column));
}

export function isColumnPublishable(column) {
  return column.type !== 'FINAL' && column.published !== true;
}

export function columnLoadSummary(students, column) {
  const loaded = students.filter((student) => findSavedCell(student, column)?.score != null).length;
  return { loaded, missing: students.length - loaded, total: students.length };
}

export function hasColumnDrafts(drafts, column) {
  const suffix = `:${gradeColumnKey(column.type, column.sequenceNumber)}`;
  return Object.keys(drafts).some((key) => key.endsWith(suffix));
}

export function pruneLockedDrafts(drafts, columns) {
  const locked = columns.filter(isColumnLocked).map((column) => `:${gradeColumnKey(column.type, column.sequenceNumber)}`);
  if (!locked.length) return drafts;
  return Object.fromEntries(Object.entries(drafts).filter(([key]) => !locked.some((suffix) => key.endsWith(suffix))));
}

export function summarizeSubmission({ gradeCount }) {
  return gradeCount === 1 ? '1 nota enviada a autorización' : `${gradeCount} notas enviadas a autorización`;
}

export function summarizePublication({ gradeCount, studentCount }) {
  const grades = gradeCount === 1 ? '1 nota publicada' : `${gradeCount} notas publicadas`;
  const students = studentCount === 1 ? '1 alumno' : `${studentCount} alumnos`;
  return `${grades} para ${students}`;
}
