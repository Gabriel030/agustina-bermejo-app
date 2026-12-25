export const MANAGE_EXAM_BOARDS_PERMISSION = 'evaluation.manage_exam_boards';
export const MISSING_PRESIDENT_MESSAGE = 'Falta el presidente.';
export const DUPLICATE_MEMBER_MESSAGE = 'Ya integra el tribunal.';
export const EMPTY_MEMBER_MESSAGE = 'Elegí un docente.';

export const TRIBUNAL_CHANGE_LABEL = {
  PRESIDENT_ASSIGNED: 'Presidente asignado',
  PRESIDENT_REPLACED: 'Presidente reemplazado',
  MEMBER_ADDED: 'Vocal agregado',
  MEMBER_REPLACED: 'Vocal reemplazado',
  MEMBER_REMOVED: 'Vocal quitado',
};

export const MANUAL_CHECK_LABEL = {
  PREREQUISITES: 'Correlativas',
  REGISTRATION_WINDOW: 'Ventana de inscripción',
};

export function boardEditDraft(board) {
  const members = board.tribunalMembers ?? [];
  const president = members.find((member) => member.role === 'PRESIDENT');
  return {
    presidentId: president ? String(president.instructorId) : '',
    memberIds: members.filter((member) => member.role === 'MEMBER').map((member) => String(member.instructorId)),
    bookNumber: board.bookNumber ?? '',
    folioNumber: board.folioNumber ?? '',
  };
}

export function validateTribunalDraft(draft) {
  const memberErrors = draft.memberIds.map((id, index) => {
    if (!id) return EMPTY_MEMBER_MESSAGE;
    const repeated = id === draft.presidentId || draft.memberIds.indexOf(id) < index;
    return repeated ? DUPLICATE_MEMBER_MESSAGE : null;
  });
  return {
    president: draft.presidentId ? null : MISSING_PRESIDENT_MESSAGE,
    members: memberErrors,
    hasErrors: !draft.presidentId || memberErrors.some(Boolean),
  };
}

export function isTribunalChanged(saved, draft) {
  return saved.presidentId !== draft.presidentId || saved.memberIds.join(',') !== draft.memberIds.join(',');
}

export function isBookAndFolioChanged(saved, draft) {
  return saved.bookNumber.trim() !== draft.bookNumber.trim() || saved.folioNumber.trim() !== draft.folioNumber.trim();
}

export function tribunalPayload(draft) {
  return { presidentInstructorId: Number(draft.presidentId), memberInstructorIds: draft.memberIds.map(Number) };
}

export function bookAndFolioPayload(draft) {
  return { bookNumber: draft.bookNumber.trim() || null, folioNumber: draft.folioNumber.trim() || null };
}

export function manualRegistrationPayload({ enrollmentKind, enrollmentId, reason, skipPrerequisites, skipRegistrationWindow }) {
  const skippedChecks = [skipPrerequisites && 'PREREQUISITES', skipRegistrationWindow && 'REGISTRATION_WINDOW'].filter(Boolean);
  const enrollmentField = enrollmentKind === 'COURSE' ? 'courseSectionEnrollmentId' : 'programSectionEnrollmentId';
  return { [enrollmentField]: Number(enrollmentId), reason: reason.trim(), skippedChecks };
}
