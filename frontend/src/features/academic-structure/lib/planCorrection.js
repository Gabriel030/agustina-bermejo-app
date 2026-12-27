export const CORRECTION_TYPE_LABELS = {
  REMOVE_PREREQUISITE: 'Quitó una correlativa',
  ADD_PREREQUISITE: 'Agregó una correlativa',
  REMOVE_COREQUISITE: 'Quitó un co-requisito',
  ADD_COREQUISITE: 'Agregó un co-requisito',
  UPDATE_SUBJECT: 'Modificó una materia',
  ADD_SUBJECT: 'Agregó una materia',
  DEACTIVATE_SUBJECT: 'Quitó una materia',
  UPDATE_ELECTIVE_RANGE: 'Cambió el rango de un grupo electivo',
};

export const REASON_MIN_LENGTH = 10;
export const REASON_MAX_LENGTH = 500;

export function correctionTypeLabel(type) {
  return CORRECTION_TYPE_LABELS[type] ?? type;
}

export function isReasonValid(reason) {
  const length = reason.trim().length;
  return length >= REASON_MIN_LENGTH && length <= REASON_MAX_LENGTH;
}

export function impactRows(preview) {
  return [
    { key: 'canNowEnroll', label: 'Pasan a poder anotarse', count: preview.canNowEnroll.count, tone: 'success' },
    { key: 'nowFailing', label: 'Pasan a incumplir', count: preview.nowFailing.count, tone: 'danger' },
    { key: 'graduationBroken', label: 'Pierden el egreso pendiente', count: preview.graduationBroken.count, tone: 'danger' },
    { key: 'unchanged', label: 'Sin cambios', count: preview.unchanged, tone: 'neutral' },
  ];
}

export function warnsAboutFailures(preview) {
  return preview.hardens && (preview.nowFailing.count > 0 || preview.graduationBroken.count > 0);
}

export function affectedStudentCount(preview) {
  const enrollmentIds = new Set(
    [...preview.canNowEnroll.all, ...preview.nowFailing.all, ...preview.graduationBroken.all].map((impact) => impact.programEnrollmentId),
  );
  return enrollmentIds.size;
}

export function affectedCohortCount(preview) {
  const cohortIds = new Set(
    [...preview.canNowEnroll.all, ...preview.nowFailing.all, ...preview.graduationBroken.all].map((impact) => impact.programCohortId),
  );
  return cohortIds.size;
}
