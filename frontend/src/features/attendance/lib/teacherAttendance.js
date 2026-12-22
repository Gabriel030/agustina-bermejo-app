export const REASON_MAX_LENGTH = 500;

export const TEACHER_ATTENDANCE_STATUSES = [
  { value: 'PRESENT', label: 'Presente', tone: 'success' },
  { value: 'LATE', label: 'Tarde', tone: 'warning' },
  { value: 'ABSENT', label: 'Ausente', tone: 'danger' },
  { value: 'JUSTIFIED', label: 'Justificada', tone: 'accent' },
];

const STATUS_BY_VALUE = Object.fromEntries(TEACHER_ATTENDANCE_STATUSES.map((status) => [status.value, status]));

const RECORDER_ROLES = ['preceptor'];

export function teacherAttendanceStatus(value) {
  return STATUS_BY_VALUE[value] ?? { value, label: value, tone: 'neutral' };
}

export function canRecordTeacherAttendance(permissionCodes, roleBase) {
  const granted = permissionCodes?.has('attendance.record_teacher') ?? false;
  return granted && RECORDER_ROLES.includes(roleBase);
}

export function canReadTeacherAttendance(permissionCodes) {
  return permissionCodes?.has('attendance.read_teacher') ?? false;
}

export function formatArrivalTime(arrivalTime) {
  return arrivalTime ? arrivalTime.slice(0, 5) : '';
}

export function teachesOn(instructor, classDate) {
  const startDate = instructor.startAt?.slice(0, 10);
  const endDate = instructor.endAt?.slice(0, 10);
  const started = !startDate || startDate <= classDate;
  const notEnded = !endDate || endDate >= classDate;
  return started && notEnded;
}

export function teachersToRecord(instructors, records, classDate) {
  const recorded = records.map((record) => ({ instructorId: record.instructorId, instructorName: record.instructorName, record }));
  const recordedIds = new Set(records.map((record) => record.instructorId));
  const pending = instructors
    .filter((instructor) => teachesOn(instructor, classDate))
    .filter((instructor) => !recordedIds.has(instructor.instructorId))
    .map((instructor) => ({ instructorId: instructor.instructorId, instructorName: instructor.instructorNombre, record: null }));
  return [...recorded, ...pending];
}

export function isTeacherAttendanceReady({ status, arrivalTime, reason }) {
  if (status === 'LATE') return arrivalTime !== '';
  if (status === 'JUSTIFIED') return reason.trim() !== '';
  return status !== '';
}

export function teacherAttendanceRequest({ status, arrivalTime, reason }) {
  return {
    status,
    arrivalTime: status === 'LATE' ? arrivalTime : '',
    justificationReason: status === 'JUSTIFIED' ? reason.trim() : '',
  };
}

export function teacherAttendanceDraft(record) {
  return {
    status: record?.status ?? '',
    arrivalTime: formatArrivalTime(record?.arrivalTime),
    reason: record?.justificationReason ?? '',
  };
}

export function isTeacherAttendanceChanged(draft, record) {
  const original = teacherAttendanceDraft(record);
  return draft.status !== original.status || draft.arrivalTime !== original.arrivalTime || draft.reason !== original.reason;
}
