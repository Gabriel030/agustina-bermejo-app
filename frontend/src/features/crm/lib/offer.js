import { filterValue, sortParam } from '@/features/crm/lib/gridState';
import { NONE } from '@/features/crm/lib/prospectGrid';
import { formatearFecha } from '@/lib/comisiones';
import { moneyValue } from '@/lib/utils';
import { daysSince } from '@/features/crm/lib/prospectCrm';

export const OFFER_PAGE_SIZE = 10;
export const OFFER_CATEGORY = 'SCHOLARSHIP_INSTALLMENTS';
export const OFFER_CATEGORY_LABEL = 'Cuotas (beca)';
export const OFFER_DEEP_LINK = 'oferta';

export const OFFER_KIND_LABEL = {
  SCHOLARSHIP: 'Beca',
  INDIVIDUAL: 'Descuento individual',
};

export const OFFER_KIND_HINT = {
  SCHOLARSHIP: 'Sobre las cuotas, con aporte de presupuesto de becas',
  INDIVIDUAL: 'A medida para un solo interesado',
};

export const OFFER_KINDS = Object.keys(OFFER_KIND_LABEL);

export const OFFER_STATUS_LABEL = {
  REQUESTED: 'Pendiente',
  APPROVED: 'Aprobada',
  AWAITING_AUTHORIZATION: 'Esperando autorización',
  GRANTED: 'Otorgada',
  GRANT_FAILED: 'Otorgamiento fallido',
  REJECTED: 'Rechazada',
  EXPIRED: 'Vencida',
  CANCELLED: 'Cancelada',
};

export const OFFER_STATUS_TONE = {
  REQUESTED: 'warning',
  APPROVED: 'accent',
  AWAITING_AUTHORIZATION: 'warning',
  GRANTED: 'success',
  GRANT_FAILED: 'danger',
  REJECTED: 'neutral',
  EXPIRED: 'neutral',
  CANCELLED: 'neutral',
};

export const OFFER_SEGMENTS = [
  { key: 'all', label: 'Todas', statuses: null },
  { key: 'pending', label: 'Pendientes', statuses: ['REQUESTED'] },
  { key: 'approved', label: 'Aprobadas', statuses: ['APPROVED', 'AWAITING_AUTHORIZATION', 'GRANT_FAILED'] },
  { key: 'granted', label: 'Otorgadas', statuses: ['GRANTED'] },
  { key: 'closed', label: 'Cerradas', statuses: ['REJECTED', 'EXPIRED', 'CANCELLED'] },
];

export const DEFAULT_OFFER_SEGMENT = 'pending';
export const OFFER_SEGMENT_PARAM = 'estado';
export const OFFER_GRID_COLUMNS = { cost: 'range', status: 'select', requestedBy: 'select' };
export const DEFAULT_OFFER_SORTING = [{ id: 'requestedBy', desc: true }];

const SORT_KEY_BY_COLUMN = { cost: 'cost', status: 'status', requestedBy: 'requestedAt', expiresAt: 'expiresAt' };

const OPEN_STATUSES = ['REQUESTED', 'APPROVED', 'AWAITING_AUTHORIZATION'];
const EXPIRY_STATUSES = ['APPROVED', 'AWAITING_AUTHORIZATION', 'EXPIRED'];

export function isOpenOffer(offer) {
  return OPEN_STATUSES.includes(offer.status);
}

export function hasExpiry(offer) {
  return EXPIRY_STATUSES.includes(offer.status) && Boolean(offer.expiresAt);
}

export function offerStudentName(offer) {
  return offer.studentName || 'Interesado sin nombre';
}

export function segmentOf(key) {
  return OFFER_SEGMENTS.find((segment) => segment.key === key) ?? OFFER_SEGMENTS.find((segment) => segment.key === DEFAULT_OFFER_SEGMENT);
}

export function effectiveOfferSorting(sorting) {
  return sorting.length ? sorting : DEFAULT_OFFER_SORTING;
}

function apiSorting(sorting) {
  return effectiveOfferSorting(sorting).map((entry) => ({ ...entry, id: SORT_KEY_BY_COLUMN[entry.id] ?? entry.id }));
}

function amountRange(range) {
  return { from: range?.from || undefined, to: range?.to || undefined };
}

export function buildOfferParams(grid) {
  const cost = amountRange(filterValue(grid.columnFilters, 'cost'));
  const requesters = (filterValue(grid.columnFilters, 'requestedBy') ?? []).filter((value) => value !== NONE);
  return {
    q: grid.search.trim() || undefined,
    statuses: filterValue(grid.columnFilters, 'status'),
    requestedByPersonIds: requesters,
    costFrom: cost.from,
    costTo: cost.to,
  };
}

export function buildOfferListParams(grid, segment, size) {
  const params = buildOfferParams(grid);
  const statuses = params.statuses?.length ? params.statuses : segment.statuses;
  return { ...params, statuses, sort: sortParam(apiSorting(grid.sorting)), page: grid.page - 1, size };
}

export function buildOfferFacetParams(grid) {
  return { ...buildOfferParams(grid), statuses: undefined };
}

export function toOfferFacets(data) {
  if (!data) return undefined;
  return {
    status: data.status.map(({ value, count }) => ({ value, label: OFFER_STATUS_LABEL[value] ?? value, count })),
    requestedBy: data.requestedBy.map(({ personId, name, count }) => ({
      value: String(personId),
      label: name ?? `Persona ${personId}`,
      count,
    })),
  };
}

export function segmentCounts(data) {
  const byStatus = Object.fromEntries((data?.status ?? []).map(({ value, count }) => [value, count]));
  return Object.fromEntries(
    OFFER_SEGMENTS.map((segment) => {
      const count = segment.statuses ? segment.statuses.reduce((sum, status) => sum + (byStatus[status] ?? 0), 0) : (data?.total ?? 0);
      return [segment.key, count];
    }),
  );
}

export function offerTerms(offer) {
  const unit = offer.coveredInstallments === 1 ? 'cuota' : 'cuotas';
  const terms = offer.termsPercent == null ? null : `${Number(offer.termsPercent)} %`;
  return [terms, `${offer.coveredInstallments} ${unit}`].filter(Boolean).join(' · ');
}

export function costAfter(offer) {
  return moneyValue(offer.categoryBalance) - moneyValue(offer.estimatedCost);
}

export function offerTargetName(offer, programs, courses) {
  if (offer.programId) return programs.get(offer.programId) ?? 'Carrera';
  if (offer.courseId) return courses.get(offer.courseId) ?? 'Curso';
  return '—';
}

export function budgetChangeRows(offer, { exception }) {
  const cost = moneyValue(offer.estimatedCost);
  const balance = moneyValue(offer.categoryBalance);
  const newBalance = exception ? 0 : balance - cost;
  const gap = exception ? cost - balance : 0;
  const rows = [
    { key: 'balance', label: `Saldo de ${OFFER_CATEGORY_LABEL}`, today: balance, next: newBalance },
  ];
  if (exception) rows.push({ key: 'gap', label: 'Fuera del tope', today: 0, next: gap });
  return rows;
}

export function dayOf(dateTime) {
  return dateTime ? dateTime.slice(0, 10) : null;
}

export function untilLabel(dateTime, now = new Date()) {
  const days = -daysSince(dayOf(dateTime), now);
  if (days === 0) return 'hoy';
  if (days === 1) return 'mañana';
  if (days > 1) return `en ${days} días`;
  return days === -1 ? 'ayer' : `hace ${-days} días`;
}

export function offerTimeline(offer) {
  const steps = [{ key: 'requested', title: `Pidió ${offer.requestedByName ?? 'alguien del equipo'}`, date: dayOf(offer.requestedAt) }];
  if (offer.decidedAt && offer.status === 'REJECTED') {
    steps.push({ key: 'decided', title: `Rechazó ${offer.decidedByName ?? 'Dirección'}`, date: dayOf(offer.decidedAt) });
  } else if (offer.decidedAt) {
    steps.push({ key: 'decided', title: `Aprobó ${offer.decidedByName ?? 'Dirección'}`, date: dayOf(offer.decidedAt) });
  }
  if (offer.status === 'GRANTED') {
    steps.push({ key: 'granted', title: 'Se otorgó al inscribirse', note: 'Descuento aplicado por Facturación' });
  } else if (hasExpiry(offer)) {
    const expired = offer.status === 'EXPIRED';
    steps.push({
      key: 'expires',
      title: `${expired ? 'Venció' : 'Vence'} el ${formatearFecha(dayOf(offer.expiresAt))}`,
      note: expired ? 'Sin inscripción' : untilLabel(offer.expiresAt),
    });
  }
  return steps;
}
