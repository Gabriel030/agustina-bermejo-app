import { formatDecimal } from '@/lib/formatNumber';

export const ATTENDANCE_RISK_PAGE_SIZE = 20;

export const ATTENDANCE_RISK_STATUS = {
  FREE: { label: 'Superaron el máximo', pillLabel: 'Superó el máximo', tone: 'danger', progressTone: 'danger' },
  NEAR_LIMIT: { label: 'Cerca del límite', pillLabel: 'Cerca del límite', tone: 'warning', progressTone: 'warning' },
};

export function readAttendanceRiskFilters(searchParams) {
  const status = searchParams.get('status');
  const page = Number(searchParams.get('page'));
  return {
    programId: searchParams.get('programId') ?? '',
    termId: searchParams.get('termId') ?? '',
    status: status in ATTENDANCE_RISK_STATUS ? status : null,
    page: Number.isInteger(page) && page > 0 ? page : 1,
  };
}

export function attendanceRiskScopeQuery({ programId, termId }) {
  const params = new URLSearchParams();
  if (programId) params.set('programId', programId);
  if (termId) params.set('termId', termId);
  return params.toString();
}

export function attendanceRiskListQuery({ status, page, ...scope }) {
  const params = new URLSearchParams(attendanceRiskScopeQuery(scope));
  if (status) params.set('status', status);
  params.set('page', String(page - 1));
  params.set('size', String(ATTENDANCE_RISK_PAGE_SIZE));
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
  return `${item.firstName} ${item.lastName}`;
}
