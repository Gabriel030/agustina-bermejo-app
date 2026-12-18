import { formatDecimal } from '@/lib/formatNumber';

export const ATTENDANCE_RISK_REQUEST_SIZE = 100;
export const ATTENDANCE_RISK_MAX_REQUESTS = 10;

export const ATTENDANCE_RISK_STATUS = {
  FREE: { label: 'Superaron el máximo', pillLabel: 'Superó el máximo', tone: 'danger', progressTone: 'danger' },
  NEAR_LIMIT: { label: 'Cerca del límite', pillLabel: 'Cerca del límite', tone: 'warning', progressTone: 'warning' },
};

export function readAttendanceRiskFilters(searchParams) {
  const status = searchParams.get('status');
  return { status: status in ATTENDANCE_RISK_STATUS ? status : null };
}

export function attendanceRiskScopeQuery({ programId, termId } = {}) {
  const params = new URLSearchParams();
  if (programId) params.set('programId', programId);
  if (termId) params.set('termId', termId);
  return params.toString();
}

export function attendanceRiskListQuery({ status, page }) {
  const params = new URLSearchParams();
  if (status) params.set('status', status);
  params.set('page', String(page));
  params.set('size', String(ATTENDANCE_RISK_REQUEST_SIZE));
  return params.toString();
}

export function roundedAbsencePercent(points) {
  return Math.round(points);
}

export function formatAbsencePercent(points) {
  return `${formatDecimal(roundedAbsencePercent(points))} %`;
}

export function formatDocumentNumber(documentNumber) {
  return documentNumber.replace(/\B(?=(\d{3})+(?!\d))/g, '.');
}

export function formatClassDate(isoDate) {
  if (!isoDate) return '—';
  const [year, month, day] = isoDate.split('-');
  return `${day}/${month}/${year}`;
}

export function exceededMaximumCount(count) {
  return `${count} ${count === 1 ? 'superó' : 'superaron'} el máximo`;
}

export function attendanceRiskStudentLabel(item) {
  return `${item.lastName}, ${item.firstName}`;
}

export function attendanceRiskSubjectLabel(item) {
  return `${item.subjectName} · ${item.sectionName}`;
}

export function attendanceRiskAbsenceSummary(item) {
  return `${item.countableAbsences} de ${item.classesHeld} clases · ${formatAbsencePercent(item.absencePercent)} · máx. ${formatAbsencePercent(item.maxAbsencePercent)}`;
}
