import { formatDateTime } from '@/lib/billing';
import { formatAge } from '@/features/platform/lib/lastReportView';

export const HEALTH_STATES = {
  OK: { label: 'Todo bien', tone: 'success' },
  WARNING: { label: 'Atención', tone: 'warning' },
  CRITICAL: { label: 'Crítico', tone: 'danger' },
  STALE: { label: 'Reporte atrasado', tone: 'warning' },
  OFFLINE: { label: 'Sin conexión', tone: 'danger' },
  NEVER: { label: 'Nunca conectó', tone: 'neutral' },
};

export const HEALTH_STATE_ORDER = ['OK', 'WARNING', 'CRITICAL', 'STALE', 'OFFLINE', 'NEVER'];

export const HEALTH_FILTER_OPTIONS = HEALTH_STATE_ORDER.map((state) => HEALTH_STATES[state].label);

const ATTENTION_STATES = ['WARNING', 'CRITICAL', 'STALE'];

export const HEALTH_FILTERS = {
  ATTENTION: (institute) => ATTENTION_STATES.includes(stateOf(institute)),
  OFFLINE: (institute) => stateOf(institute) === 'OFFLINE',
};

export function stateOf(institute) {
  return institute.health?.state ?? 'NEVER';
}

export function healthStateOf(state) {
  return HEALTH_STATES[state] ?? HEALTH_STATES.NEVER;
}

export function healthOf(institute) {
  return healthStateOf(stateOf(institute));
}

export function countByFilter(institutes, filter) {
  return institutes.filter(HEALTH_FILTERS[filter]).length;
}

export function attentionCount(counts) {
  return ATTENTION_STATES.reduce((total, state) => total + (counts?.[state] ?? 0), 0);
}

export function reasonsSummary(health) {
  const reasons = health?.reasons ?? [];
  if (reasons.length === 0) return null;
  return { first: reasons[0], more: reasons.length - 1 };
}

export function lastReportAgeText(lastReportAt, now = Date.now()) {
  if (!lastReportAt) return 'Nunca';
  const seconds = Math.max(0, Math.floor((now - new Date(lastReportAt).getTime()) / 1000));
  return `hace ${formatAge(seconds)}`;
}

export function transitionText(event) {
  const target = healthStateOf(event.toState).label;
  if (!event.fromState) return `Primer estado: ${target}`;
  return `${healthStateOf(event.fromState).label} a ${target}`;
}

export function eventMomentText(event) {
  return formatDateTime(event.at);
}
