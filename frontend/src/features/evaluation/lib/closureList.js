import { CircleCheck, Clock, FileCheck, RotateCcw } from 'lucide-react';

export const CLOSURE_LIST_STATUS = {
  TEACHER_CONFIRMED: { label: 'Lista para cerrar', tone: 'accent', icon: FileCheck },
  REOPENED: { label: 'Reabierta', tone: 'warning', icon: RotateCcw },
  DRAFT_AVAILABLE: { label: 'Pendiente del docente', tone: 'neutral', icon: Clock },
  CLOSED: { label: 'Cerrada', tone: 'success', icon: CircleCheck },
};

export const CLOSURE_KPIS = [
  { status: 'TEACHER_CONFIRMED', countKey: 'teacherConfirmed', label: 'Para cerrar' },
  { status: 'DRAFT_AVAILABLE', countKey: 'draftAvailable', label: 'Con pendientes' },
  { status: 'CLOSED', countKey: 'closed', label: 'Cerradas' },
  { status: 'REOPENED', countKey: 'reopened', label: 'Reabiertas' },
];

export const CLOSURE_LIST_PAGE_SIZE = 10;

export function closureSheetPath(role, item) {
  return `/${role}/cierre-de-comision/${item.sectionId}?type=${item.sectionKind}`;
}

export function closureBackTarget(role, from) {
  if (from?.includes('/inscriptos')) return { to: from, label: 'Volver a la comisión' };
  if (from) return { to: from, label: 'Volver a Cierres de comisión' };
  if (role === 'preceptor') return { to: '/preceptor/oferta-academica', label: 'Volver a Oferta académica' };
  return { to: `/${role}/cierres-de-comision`, label: 'Volver a Cierres de comisión' };
}

export function firstInstructorLabel(names) {
  if (names.length === 0) return '—';
  return names.length === 1 ? names[0] : `${names[0]} +${names.length - 1}`;
}

export function closureListQuery({ status, termId, q, page }) {
  const params = new URLSearchParams();
  if (status) params.set('status', status);
  if (termId) params.set('termId', termId);
  if (q) params.set('q', q);
  params.set('page', String(Math.max(0, page - 1)));
  params.set('size', String(CLOSURE_LIST_PAGE_SIZE));
  return params.toString();
}

export function closureSheetLinkLabel(item) {
  return `Abrir ${item.status === 'CLOSED' ? 'acta' : 'planilla'} de ${item.subjectName}, ${item.sectionName}`;
}
