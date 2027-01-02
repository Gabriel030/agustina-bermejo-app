import { CircleCheck, Clock, FileCheck, RotateCcw } from 'lucide-react';

export const CLOSURE_LIST_STATUS = {
  TEACHER_CONFIRMED: { label: 'Lista para cerrar', tone: 'accent', icon: FileCheck },
  REOPENED: { label: 'Reabierta', tone: 'warning', icon: RotateCcw },
  DRAFT_AVAILABLE: { label: 'Pendiente del docente', tone: 'neutral', icon: Clock },
  CLOSED: { label: 'Cerrada', tone: 'success', icon: CircleCheck },
};

export const CLOSURE_STATUS_FILTER_OPTIONS = Object.entries(CLOSURE_LIST_STATUS).map(([value, { label }]) => ({ value, label }));

export const CLOSURE_KPIS = [
  { status: 'TEACHER_CONFIRMED', countKey: 'teacherConfirmed', label: 'Para cerrar' },
  { status: 'DRAFT_AVAILABLE', countKey: 'draftAvailable', label: 'Con pendientes' },
  { status: 'CLOSED', countKey: 'closed', label: 'Cerradas' },
  { status: 'REOPENED', countKey: 'reopened', label: 'Reabiertas' },
];

export const CLOSURE_LIST_PAGE_SIZE = 10;

export function closureSheetPath(role, item) {
  return `/cierre-de-comision/${item.sectionId}?type=${item.sectionKind}`;
}

export function closureBackTarget(role, from) {
  if (from?.includes('/inscriptos')) return { to: from, label: 'Volver a la comisión' };
  if (from) return { to: from, label: 'Volver a Cierres de comisión' };
  if (role === 'preceptor') return { to: '/oferta-academica', label: 'Volver a Oferta académica' };
  return { to: '/cierres-de-comision', label: 'Volver a Cierres de comisión' };
}

export function firstInstructorLabel(names) {
  if (names.length === 0) return '—';
  return names.length === 1 ? names[0] : `${names[0]} +${names.length - 1}`;
}

export const CLOSURE_SORT_BY_COLUMN = {
  section: 'COMMISSION',
  term: 'TERM',
  instructor: 'INSTRUCTOR',
  students: 'STUDENTS',
  status: 'STATUS',
};

export function closureColumnOfSort(sort) {
  return Object.keys(CLOSURE_SORT_BY_COLUMN).find((column) => CLOSURE_SORT_BY_COLUMN[column] === sort) ?? null;
}

export const CLOSURE_TEXT_FILTERS = { section: 'commission', instructor: 'instructor' };

export function closureStudentCount(value) {
  return /^\d{1,9}$/.test(value ?? '') ? value : '';
}

export function closureListQuery({ status, termId, q, commission, instructor, minStudents, maxStudents, sort, descending, page }) {
  const params = new URLSearchParams();
  if (status) params.set('status', status);
  if (termId) params.set('termId', termId);
  if (q) params.set('q', q);
  if (commission) params.set('commission', commission);
  if (instructor) params.set('instructor', instructor);
  if (minStudents) params.set('minStudents', minStudents);
  if (maxStudents) params.set('maxStudents', maxStudents);
  if (sort) {
    params.set('sort', sort);
    if (descending) params.set('descending', 'true');
  }
  params.set('page', String(Math.max(0, page - 1)));
  params.set('size', String(CLOSURE_LIST_PAGE_SIZE));
  return params.toString();
}

export function closureSheetLinkLabel(item) {
  return `Abrir ${item.status === 'CLOSED' ? 'acta' : 'planilla'} de ${item.subjectName}, ${item.sectionName}`;
}
