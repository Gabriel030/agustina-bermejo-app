import { formatearDiaMes, ROL_INSTRUCTOR_LABEL } from '@/lib/comisiones';

export const PENDING_KINDS = {
  LATE: { label: 'Fuera de plazo', tone: 'danger' },
  REJECTED: { label: 'Rechazada', tone: 'danger' },
  GRADES_UNPUBLISHED: { label: 'Notas sin publicar', tone: 'warning' },
  ATTENDANCE_PENDING: { label: 'Asistencia sin tomar', tone: 'warning' },
  AWAITING_DIRECTION: { label: 'Esperando a Dirección', tone: 'accent' },
  UP_TO_DATE: { label: 'Al día', tone: 'success' },
};

export const PENDING_FILTER_OPTIONS = [
  { value: 'ATTENTION', label: 'Requieren atención' },
  ...Object.entries(PENDING_KINDS).map(([value, { label }]) => ({
    value,
    label,
  })),
];

export const SORT_OPTIONS = [
  { value: '', label: 'Por prioridad' },
  { value: 'STUDENTS_DESC', label: 'Más alumnos primero' },
  { value: 'STUDENTS_ASC', label: 'Menos alumnos primero' },
];

export const CLOSURE_STATUS = {
  CLOSED: { label: 'Cerrada', tone: 'success' },
  PENDING_APPROVAL: { label: 'Falta aprobación', tone: 'warning' },
  OPEN: { label: 'Sin cerrar', tone: 'neutral' },
};

export const TABS = ['current', 'history'];

export function nextStudentsSort(sort) {
  if (sort === 'STUDENTS_DESC') return 'STUDENTS_ASC';
  if (sort === 'STUDENTS_ASC') return '';
  return 'STUDENTS_DESC';
}

export function sectionDetailPath(row, tab) {
  const params = new URLSearchParams();
  if (row.kind === 'COURSE') params.set('type', 'COURSE');
  if (tab) params.set('tab', tab);
  const query = params.toString();
  return `/docente/mis-comisiones/${row.sectionId}${query ? `?${query}` : ''}`;
}

export function pendingAction(row) {
  switch (row.pending.kind) {
    case 'LATE':
      return {
        label: 'Enviar evaluación',
        to: sectionDetailPath(row, row.kind === 'COURSE' ? null : 'evaluacion'),
      };
    case 'REJECTED':
      return {
        label: 'Corregir',
        to: sectionDetailPath(row, row.kind === 'COURSE' ? null : 'evaluacion'),
      };
    case 'GRADES_UNPUBLISHED':
      return { label: 'Publicar', to: sectionDetailPath(row, 'notas') };
    case 'ATTENDANCE_PENDING':
      return {
        label: 'Tomar',
        to: `/docente/tomar-asistencia?seccion=${row.kind}-${row.sectionId}`,
      };
    default:
      return null;
  }
}

function plural(count, one, many) {
  return `${count} ${count === 1 ? one : many}`;
}

export function pendingDetail({ kind, date, count, assessmentName }) {
  const day = formatearDiaMes(date);
  switch (kind) {
    case 'LATE':
      return day ? `Venció el ${day}` : '';
    case 'REJECTED':
      return day ? `Revisada el ${day}` : '';
    case 'GRADES_UNPUBLISHED':
      return [assessmentName, count != null ? plural(count, 'nota', 'notas') : null].filter(Boolean).join(' · ');
    case 'ATTENDANCE_PENDING':
      return day ? `Clase del ${day}` : '';
    case 'AWAITING_DIRECTION':
      return day ? `Enviada el ${day}` : '';
    default:
      return '';
  }
}

export function roleLabel(role) {
  return ROL_INSTRUCTOR_LABEL[role] ?? role;
}

const SHORT_DAYS = {
  MONDAY: 'Lun',
  TUESDAY: 'Mar',
  WEDNESDAY: 'Mié',
  THURSDAY: 'Jue',
  FRIDAY: 'Vie',
  SATURDAY: 'Sáb',
  SUNDAY: 'Dom',
};

function shortTime(time) {
  return String(time ?? '').slice(0, 5);
}

export function slotLabel(slot) {
  const place = slot.classroomName ? ` · ${slot.classroomName}` : '';
  return `${SHORT_DAYS[slot.dayOfWeek] ?? slot.dayOfWeek} ${shortTime(slot.startTime)} a ${shortTime(slot.endTime)}${place}`;
}

export function nextClassLabel(nextClass) {
  if (!nextClass) return null;
  const day = formatearDiaMes(nextClass.date);
  return nextClass.assessmentLabel ? `${nextClass.assessmentLabel} · ${day}` : `${day} ${shortTime(nextClass.startTime)}`;
}

export function repeatingLabel(count) {
  if (!count) return '';
  return count === 1 ? '1 recursa' : `${count} recursan`;
}

export function resultLabel(result) {
  if (!result) return 'Sin resultado';
  const parts = [plural(result.approved, 'aprobado', 'aprobados'), `${result.toFinal} a final`, plural(result.free, 'libre', 'libres')];
  return parts.join(' · ');
}

export function readTeacherFilters(searchParams) {
  const tab = searchParams.get('tab') === 'history' ? 'history' : 'current';
  const page = Number(searchParams.get('page'));
  const sort = searchParams.get('sort');
  const pending = searchParams.get('pending');
  return {
    tab,
    q: searchParams.get('q') ?? '',
    career: searchParams.get('career') ?? '',
    pending: pending && PENDING_FILTER_OPTIONS.some((option) => option.value === pending) ? pending : '',
    sort: SORT_OPTIONS.some((option) => option.value === sort) ? (sort ?? '') : '',
    page: Number.isInteger(page) && page > 0 ? page : 1,
  };
}

export function writeTeacherFilters(filters) {
  const params = new URLSearchParams();
  if (filters.tab === 'history') params.set('tab', 'history');
  if (filters.q) params.set('q', filters.q);
  if (filters.tab === 'current') {
    if (filters.career) params.set('career', filters.career);
    if (filters.pending) params.set('pending', filters.pending);
    if (filters.sort) params.set('sort', filters.sort);
  }
  if (filters.page > 1) params.set('page', String(filters.page));
  return params;
}
