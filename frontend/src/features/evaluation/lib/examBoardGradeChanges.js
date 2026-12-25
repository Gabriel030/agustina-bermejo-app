import { formatScore } from './gradeGrid';

export const AUTHORIZE_GRADE_PERMISSION = 'evaluation.authorize_grade_publication';
export const RECORD_FINAL_GRADES_PERMISSION = 'evaluation.record_exam_board_final_grades';

const FIELD_LABEL = { WRITTEN: 'Escrita', ORAL: 'Oral', FINAL: 'Final' };

export const GRADE_CHANGE_STATUS = {
  PENDING_AUTHORIZATION: { tone: 'warning', label: 'Pendiente de autorizar' },
  REJECTED: { tone: 'danger', label: 'Rechazada' },
};

export function describeGradeChange(change) {
  const label = FIELD_LABEL[change.field] ?? change.field;
  if (change.previousScore == null) return `${label} cargada: ${formatScore(change.newScore)}`;
  if (change.newScore == null) return `${label} quitada (era ${formatScore(change.previousScore)})`;
  return `${label} de ${formatScore(change.previousScore)} a ${formatScore(change.newScore)}`;
}

export function boardCorrections(changes) {
  return changes.filter((change) => change.previousScore != null || change.status !== 'APPLIED');
}

export function registrationChanges(changes, registrationId) {
  return changes.filter((change) => change.registrationId === registrationId);
}

export function pendingGradeChanges(changes) {
  return changes.filter((change) => change.status === 'PENDING_AUTHORIZATION');
}

export function correctionOutcomeMessage(change, studentName) {
  return change.status === 'PENDING_AUTHORIZATION'
    ? `La corrección de ${studentName} quedó pendiente de autorizar. La nota publicada no cambia hasta entonces.`
    : `Se corrigió la nota de ${studentName}. El cambio quedó en el historial.`;
}
