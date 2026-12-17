const ATTENDANCE_REASON = 'FREE_IN_ACTIVE_SECTION';

function joinNames(names) {
  if (names.length < 2) return names.join('');
  return `${names.slice(0, -1).join(', ')} y ${names[names.length - 1]}`;
}

export function describeNotRegularNotice(regularity, freeSubjectNames = []) {
  if (!regularity || regularity.institutionallyRegular) return null;
  const hasAttendanceReason = (regularity.reasons ?? []).includes(ATTENDANCE_REASON);
  const names = hasAttendanceReason ? freeSubjectNames : [];
  return {
    message: names.length > 0 ? `No sos alumno regular en ${joinNames(names)}.` : 'No sos alumno regular.',
    attendanceTo: hasAttendanceReason ? '/alumno/mis-carreras?tab=asistencia' : null,
  };
}
