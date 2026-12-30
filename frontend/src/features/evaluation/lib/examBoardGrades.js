import { CORRECTION_REASON_MAX, CORRECTION_REASON_MIN, correctionDifference } from './gradeCorrection';
import { formatScore, isValidScore, parseScore, scoreTextState } from './gradeGrid';

export const BOARD_RESULT = {
  PASSED: { tone: 'success', label: 'Aprobado' },
  FAILED: { tone: 'danger', label: 'Desaprobado' },
  ABSENT: { tone: 'neutral', label: 'Ausente' },
  PENDING: { tone: 'accent', label: 'Pendiente' },
  AWAITING_AUTHORIZATION: { tone: 'warning', label: 'Pendiente de autorizar' },
  NOT_REGULAR: { tone: 'warning', label: 'Sin cursada regular' },
  FREE_BY_ABSENCES: { tone: 'danger', label: 'Libre por inasistencias' },
};

export function isSavedAbsent(row) {
  return row.status === 'ABSENT';
}

export function isBlockedRow(row) {
  return row.finalExamEligibility.eligible === false && row.finalScore == null && !isSavedAbsent(row);
}

export const BLOCK_REASON_TEXT = {
  COURSEWORK_NOT_REGULAR: 'Requiere cursada regular: no la tiene vigente',
  FREE_BY_ABSENCES: 'Libre por inasistencias: superó el máximo de la comisión',
};

export const BLOCK_REASON_RESULT = {
  COURSEWORK_NOT_REGULAR: 'NOT_REGULAR',
  FREE_BY_ABSENCES: 'FREE_BY_ABSENCES',
};

export function isAwaitingAuthorization(row) {
  return row.pendingFinalChangeId != null;
}

export function isGradableRow(row) {
  return row.status !== 'WITHDRAWN' && row.finalScore == null && !isBlockedRow(row) && !isAwaitingAuthorization(row);
}

export function savedPartialText(score) {
  return score == null ? '' : formatScore(score);
}

export function patchBoardDraft(drafts, row, patch) {
  const baseline = { writtenText: savedPartialText(row.writtenScore), oralText: savedPartialText(row.oralScore) };
  const next = { text: '', absent: isSavedAbsent(row), ...baseline, ...drafts[row.id], ...patch };
  const rest = { ...drafts };
  const untouched = next.text === '' && next.writtenText === baseline.writtenText && next.oralText === baseline.oralText;
  if (untouched && next.absent === isSavedAbsent(row)) {
    delete rest[row.id];
    return rest;
  }
  rest[row.id] = next;
  return rest;
}

export function removeBoardDraft(drafts, registrationId) {
  const rest = { ...drafts };
  delete rest[registrationId];
  return rest;
}

export function isInvalidBoardDraft(draft) {
  if (!draft || draft.absent) return false;
  return [draft.text, draft.writtenText, draft.oralText].some((text) => scoreTextState(text) === 'invalid');
}

export function hasInvalidBoardDraft(drafts) {
  return Object.values(drafts).some(isInvalidBoardDraft);
}

function draftScore(draft) {
  if (!draft || draft.absent || scoreTextState(draft.text) !== 'valid') return null;
  return parseScore(draft.text);
}

function partialChange(text, saved) {
  if (scoreTextState(text) !== 'valid') return null;
  const value = parseScore(text);
  return value === (saved == null ? null : Number(saved)) ? null : value;
}

export function boardChanges(rows, drafts) {
  return rows.flatMap((row) => {
    const draft = drafts[row.id];
    if (!draft || !isGradableRow(row)) return [];
    if (draft.absent && !isSavedAbsent(row)) return [{ row, absent: true, score: null, writtenScore: null, oralScore: null }];
    if (draft.absent) return [];
    const score = draftScore(draft);
    const writtenScore = partialChange(draft.writtenText, row.writtenScore);
    const oralScore = partialChange(draft.oralText, row.oralScore);
    if (score === null && writtenScore === null && oralScore === null) return [];
    return [{ row, absent: false, score, writtenScore, oralScore }];
  });
}

export function buildFinalGradesPayload(rows, drafts) {
  return {
    items: boardChanges(rows, drafts).map(({ row, absent, score, writtenScore, oralScore }) => {
      if (absent) return { registrationId: row.id, absent: true };
      const item = { registrationId: row.id };
      if (writtenScore !== null) item.writtenScore = writtenScore;
      if (oralScore !== null) item.oralScore = oralScore;
      if (score !== null) item.score = score;
      return item;
    }),
  };
}

export function boardRowResult(row, draft) {
  if (isAwaitingAuthorization(row)) return 'AWAITING_AUTHORIZATION';
  if (draft?.absent) return 'ABSENT';
  const score = draftScore(draft);
  if (score !== null) return score >= row.minApprovalGrade ? 'PASSED' : 'FAILED';
  if (draft && isSavedAbsent(row)) return 'PENDING';
  if (row.result === 'PASSED' || row.result === 'FAILED' || row.result === 'ABSENT') return row.result;
  if (isSavedAbsent(row)) return 'ABSENT';
  return isBlockedRow(row) ? (BLOCK_REASON_RESULT[row.finalExamEligibility.reason] ?? 'NOT_REGULAR') : 'PENDING';
}

export function summarizeBoard(rows, drafts) {
  const counts = { total: rows.length, graded: 0, absent: 0, pending: 0, awaiting: 0 };
  rows.forEach((row) => {
    const result = boardRowResult(row, drafts[row.id]);
    if (result === 'PASSED' || result === 'FAILED') counts.graded += 1;
    else if (result === 'ABSENT') counts.absent += 1;
    else if (result === 'PENDING') counts.pending += 1;
    else if (result === 'AWAITING_AUTHORIZATION') counts.awaiting += 1;
  });
  return counts;
}

function savedLabel(row) {
  if (isSavedAbsent(row)) return 'Ausente';
  return row.finalScore == null ? 'Sin nota' : formatScore(row.finalScore);
}

function partialChangeRow(row, key, label, saved, value) {
  return {
    key: `${row.id}-${key}`,
    label: `${row.studentName} · ${label}`,
    today: saved == null ? 'Sin nota' : formatScore(saved),
    next: formatScore(value),
    difference: saved == null ? 'Se carga' : correctionDifference(saved, value),
  };
}

function finalChangeRow(row, absent, score, drafts) {
  return {
    key: row.id,
    label: row.studentName,
    today: savedLabel(row),
    next: absent ? 'Ausente' : formatScore(score),
    difference: `${BOARD_RESULT[boardRowResult(row, undefined)].label} → ${BOARD_RESULT[boardRowResult(row, drafts[row.id])].label}`,
  };
}

export function boardChangeRows(rows, drafts) {
  return boardChanges(rows, drafts).flatMap(({ row, absent, score, writtenScore, oralScore }) => [
    ...(writtenScore === null ? [] : [partialChangeRow(row, 'written', 'Nota escrita', row.writtenScore, writtenScore)]),
    ...(oralScore === null ? [] : [partialChangeRow(row, 'oral', 'Nota oral', row.oralScore, oralScore)]),
    ...(absent || score !== null ? [finalChangeRow(row, absent, score, drafts)] : []),
  ]);
}

export function summarizeBoardSave(changes) {
  const absent = changes.filter((change) => change.absent).length;
  const graded = changes.length - absent;
  const parts = [];
  if (graded) parts.push(`${graded} ${graded === 1 ? 'nota' : 'notas'}`);
  if (absent) parts.push(`${absent} ${absent === 1 ? 'ausente' : 'ausentes'}`);
  return `Se guardaron ${parts.join(' y ')}.`;
}

export function boardAccess({ role, mesa, now = new Date() }) {
  if (mesa.status !== 'SCHEDULED' || role !== 'docente') return 'read';
  return now < new Date(mesa.examDate) ? 'locked' : 'edit';
}

export function boardRoleCaps(role) {
  return { grades: role === 'docente', manages: role === 'preceptor' || role === 'administrativo' };
}

export function correctionAccess({ role, mesa, row }) {
  if (role !== 'docente' || row.status === 'WITHDRAWN' || row.finalScore == null || isAwaitingAuthorization(row)) return 'none';
  if (mesa.status === 'SCHEDULED') return boardAccess({ role, mesa }) === 'edit' ? 'enabled' : 'none';
  return mesa.status === 'CLOSED' ? 'enabled' : 'none';
}

export function buildClosedCorrectionPayload(form) {
  return { newScore: form.value, reason: form.reason };
}

export function boardCorrectionForm({ row, scoreText, absent, reasonText }) {
  const value = absent ? null : parseScore(scoreText);
  const reason = reasonText.trim();
  const scoreInvalid = !absent && value !== null && !isValidScore(value);
  const scoreMissing = !absent && value === null;
  const unchanged = !absent && value !== null && !scoreInvalid && value === row.finalScore;
  const reasonTooShort = reasonText.length > 0 && reason.length < CORRECTION_REASON_MIN;
  const reasonTooLong = reasonText.length > CORRECTION_REASON_MAX;
  const reasonOk = reason.length >= CORRECTION_REASON_MIN && !reasonTooLong;
  const ready = reasonOk && !scoreInvalid && !scoreMissing && !unchanged;
  return { value, reason, absent, scoreInvalid, scoreMissing, unchanged, reasonTooShort, reasonTooLong, ready };
}

export function buildCorrectionPayload(row, form) {
  const entry = form.absent ? { registrationId: row.id, absent: true } : { registrationId: row.id, score: form.value };
  return { items: [{ ...entry, reason: form.reason }] };
}

export function correctionChangeRows(row, form) {
  const before = BOARD_RESULT[boardRowResult(row, undefined)].label;
  const nextResult = form.absent ? 'ABSENT' : form.value >= row.minApprovalGrade ? 'PASSED' : 'FAILED';
  const after = BOARD_RESULT[nextResult].label;
  const delta = form.absent ? '' : correctionDifference(row.finalScore, form.value);
  return [
    { key: 'score', label: 'Nota del final', today: formatScore(row.finalScore), next: form.absent ? 'Ausente' : formatScore(form.value), difference: form.absent ? 'Se quita la nota' : delta },
    { key: 'result', label: 'Resultado', today: before, next: after, difference: before === after ? 'Sin cambio' : `${before} → ${after}`, unchanged: before === after },
  ];
}
