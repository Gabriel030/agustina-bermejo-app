import { parsearFecha } from '@/lib/comisiones';

export const EDITION_PHASES = {
  DRAFT: { label: 'En construcción', tone: 'neutral' },
  PENDING_APPROVAL: { label: 'Pendiente de autorización', tone: 'warning' },
  REJECTED: { label: 'Rechazada', tone: 'danger' },
  UPCOMING: { label: 'Próxima', tone: 'neutral' },
  REGISTRATION_OPEN: { label: 'Inscripción abierta', tone: 'success' },
  IN_PROGRESS: { label: 'En curso', tone: 'accent' },
  FINISHED: { label: 'Finalizada', tone: 'neutral' },
};

export const EDITION_SEGMENTS = [
  { id: 'vigentes', label: 'Vigentes', matches: (phase) => phase !== 'FINISHED' },
  { id: 'pendientes', label: 'Pendiente de autorización', matches: (phase) => phase === 'PENDING_APPROVAL' },
  { id: 'proximas', label: 'Próxima', matches: (phase) => phase === 'UPCOMING' },
  { id: 'inscripcion', label: 'Inscripción abierta', matches: (phase) => phase === 'REGISTRATION_OPEN' },
  { id: 'en-curso', label: 'En curso', matches: (phase) => phase === 'IN_PROGRESS' },
  { id: 'finalizadas', label: 'Finalizada', matches: (phase) => phase === 'FINISHED' },
  { id: 'todas', label: 'Todas', matches: () => true },
];

export function editionPhase(cycle, now = new Date()) {
  if (cycle.status === 'CLOSED') return 'FINISHED';
  if (cycle.status !== 'APPROVED') return cycle.status;
  const today = new Date(now.getFullYear(), now.getMonth(), now.getDate());
  if (cycle.endDate && parsearFecha(cycle.endDate) < today) return 'FINISHED';
  if (cycle.startDate && parsearFecha(cycle.startDate) <= today) return 'IN_PROGRESS';
  const opened = !cycle.registrationStart || new Date(cycle.registrationStart) <= now;
  const stillOpen = !cycle.registrationEnd || new Date(cycle.registrationEnd) >= now;
  return opened && stillOpen ? 'REGISTRATION_OPEN' : 'UPCOMING';
}

export function editionCode(cycle) {
  return cycle.sectionCodes?.length ? cycle.sectionCodes.join(', ') : cycle.termName;
}
