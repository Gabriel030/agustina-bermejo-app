import { CircleCheck, Clock, FileCheck, RotateCcw } from 'lucide-react';
import { formatearFecha, parsearFecha } from '@/lib/comisiones';

export const CLOSURE_LIST_STATUS = {
  TEACHER_CONFIRMED: { label: 'Confirmada por el docente', tone: 'accent', icon: FileCheck },
  REOPENED: { label: 'Reabierta', tone: 'warning', icon: RotateCcw },
  DRAFT_AVAILABLE: { label: 'Pendiente del docente', tone: 'neutral', icon: Clock },
  CLOSED: { label: 'Cerrada', tone: 'success', icon: CircleCheck },
};

export const CLOSURE_PENDING_NOTE = '— se completa cuando el docente entrega la planilla.';
export const CLOSURE_NO_DATE_TITLE = 'Sin fecha: el docente todavía no entregó la planilla';

export const CLOSURE_STATUS_FACT = {
  CONFIRMED: 'confirmada',
  REOPENED: 'reabierta',
  CLOSED: 'cerrada',
  NOT_DELIVERED: 'sin entregar',
};

export const CLOSURE_KPIS = [
  { status: null, countKey: 'all', label: 'Todas' },
  { status: 'TEACHER_CONFIRMED', countKey: 'teacherConfirmed', label: 'Para aprobar' },
  { status: 'DRAFT_AVAILABLE', countKey: 'draftAvailable', label: 'Pendientes' },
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

export function reportLabel(item) {
  return item.reportNumber ? { number: item.reportNumber, location: `Libro ${item.book} · Folio ${item.folio}` } : null;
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

const RELATIVE_DAYS_LIMIT = 30;
const DAY_MS = 86400000;

function startOfDay(date) {
  return new Date(date.getFullYear(), date.getMonth(), date.getDate());
}

export function relativeStatusDate(isoDate, now = new Date()) {
  const date = parsearFecha(isoDate);
  if (!date) return null;
  const days = Math.round((startOfDay(now) - startOfDay(date)) / DAY_MS);
  const fullDate = `${date.toLocaleString('es-AR', { day: 'numeric', month: 'long', year: 'numeric', hour: '2-digit', minute: '2-digit', hour12: false })} h`;
  if (days <= 0) return { text: 'hoy', fullDate };
  if (days === 1) return { text: 'ayer', fullDate };
  if (days <= RELATIVE_DAYS_LIMIT) return { text: `hace ${days} días`, fullDate };
  return { text: formatearFecha(isoDate), fullDate };
}

export function closureSheetLinkLabel(item) {
  return `Abrir ${item.status === 'CLOSED' ? 'acta' : 'planilla'} de ${item.subjectName}, ${item.sectionName}`;
}
