import { formatDecimal } from '@/lib/formatNumber';

export const ATTENDANCE_RISK_PAGE_SIZE = 10;

export const ATTENDANCE_RISK_SORT_BY_COLUMN = {
  student: 'STUDENT',
  subject: 'SUBJECT',
  program: 'PROGRAM',
  absences: 'ABSENCES',
  lastClass: 'LAST_CLASS',
  status: 'STATUS',
};

export function attendanceRiskColumnOfSort(sort) {
  return Object.keys(ATTENDANCE_RISK_SORT_BY_COLUMN).find((column) => ATTENDANCE_RISK_SORT_BY_COLUMN[column] === sort) ?? null;
}

export const ATTENDANCE_RISK_STATUS = {
  FREE: { label: 'Superaron el máximo', pillLabel: 'Superó el máximo', tone: 'danger', progressTone: 'danger' },
  NEAR_LIMIT: { label: 'Cerca del límite', pillLabel: 'Cerca del límite', tone: 'warning', progressTone: 'warning' },
};

export function readAttendanceRiskFilters(searchParams) {
  const status = searchParams.get('status');
  const sort = searchParams.get('sort');
  const page = Number(searchParams.get('page'));
  return {
    status: status in ATTENDANCE_RISK_STATUS ? status : null,
    q: searchParams.get('q') ?? '',
    programId: searchParams.get('programId') ?? '',
    sort: Object.values(ATTENDANCE_RISK_SORT_BY_COLUMN).includes(sort) ? sort : null,
    descending: searchParams.get('descending') === 'true',
    page: Number.isInteger(page) && page > 0 ? page : 1,
  };
}

export function writeAttendanceRiskFilters(filters) {
  const params = new URLSearchParams();
  if (filters.status) params.set('status', filters.status);
  if (filters.q) params.set('q', filters.q);
  if (filters.programId) params.set('programId', filters.programId);
  if (filters.sort) {
    params.set('sort', filters.sort);
    if (filters.descending) params.set('descending', 'true');
  }
  if (filters.page > 1) params.set('page', String(filters.page));
  return params;
}

export function attendanceRiskScopeQuery({ programId, termId } = {}) {
  const params = new URLSearchParams();
  if (programId) params.set('programId', programId);
  if (termId) params.set('termId', termId);
  return params.toString();
}

export function attendanceRiskListQuery({ status, q, programId, sort, descending, page }) {
  const params = new URLSearchParams();
  if (status) params.set('status', status);
  if (q) params.set('q', q);
  if (programId) params.set('programId', programId);
  if (sort) {
    params.set('sort', sort);
    if (descending) params.set('descending', 'true');
  }
  params.set('page', String(Math.max(0, page - 1)));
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
  return `${item.lastName}, ${item.firstName}`;
}

export function attendanceRiskSubjectLabel(item) {
  return `${item.subjectName} · ${item.sectionName}`;
}

export function attendanceRiskAbsenceSummary(item) {
  return `${item.countableAbsences} de ${item.classesHeld} clases · ${formatAbsencePercent(item.absencePercent)} · máx. ${formatAbsencePercent(item.maxAbsencePercent)}`;
}
