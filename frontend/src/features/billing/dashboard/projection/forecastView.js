import { moneyValue } from '@/lib/utils';
import { formatShortMonth } from '../dashboardMetrics';

export const POSSIBLE_STAGE_LABELS = { UNPAID_REQUEST: 'Solicitudes sin pagar' };

const OTHER_STAGES_LABEL = 'Otras etapas';
const PERCENT_PATTERN = /^\d{1,3}([.,]\d{1,2})?$/;

function centsOf(money) {
  return Math.round(moneyValue(money) * 100);
}

function amountOfCents(cents) {
  return (cents / 100).toFixed(2);
}

function percentText(value) {
  return String(value).replace('.', ',');
}

export const LAYER_SERIES = [
  { key: 'paid', label: 'Cobrado', unit: 'money', color: 'var(--accent)' },
  { key: 'issued', label: 'Emitido por cobrar', unit: 'money', color: 'var(--accent-soft)' },
  { key: 'projected', label: 'Proyectado', unit: 'money', color: 'var(--accent)', pattern: 'hatch' },
];

export const POSSIBLE_SERIES = [{ key: 'total', label: 'Importe posible', unit: 'money' }];

export function layerTotal(layer, currency) {
  const cents = layer.reduce((sum, item) => sum + centsOf(item.amount), 0);
  return { amount: amountOfCents(cents), currency };
}

export function layerRowsOf(forecast) {
  return forecast.months.map((month, index) => ({
    label: month === forecast.partialMonth ? `${formatShortMonth(month)} (parcial)` : formatShortMonth(month),
    paid: forecast.layers.paid[index].amount,
    issued: forecast.layers.issued[index].amount,
    projected: forecast.layers.projected[index].amount,
  }));
}

export function possibleRowsOf(forecast) {
  const totalsByStage = new Map();
  forecast.possibles.forEach((possible) => {
    const label = POSSIBLE_STAGE_LABELS[possible.stage] ?? OTHER_STAGES_LABEL;
    const current = totalsByStage.get(label) ?? { people: 0, cents: 0 };
    totalsByStage.set(label, { people: current.people + possible.people, cents: current.cents + centsOf(possible.total) });
  });
  return [...totalsByStage.entries()].map(([label, totals]) => ({
    label,
    people: totals.people,
    total: { amount: amountOfCents(totals.cents), currency: forecast.currency },
  }));
}

export function hasAnyAmount(rows) {
  return rows.some((row) => LAYER_SERIES.some((series) => moneyValue(row[series.key]) > 0));
}

export function scenarioLabel(assumptions) {
  const increases = assumptions.scheduledIncreases === false ? ', sin aumentos programados' : '';
  if (assumptions.moraPercent === 0 && assumptions.dropPercent === 0) return `Techo, sin mora ni bajas${increases}`;
  return `Mora ${percentText(assumptions.moraPercent)} % y bajas ${percentText(assumptions.dropPercent)} % por mes${increases}`;
}

export function percentError(text) {
  if (text.trim() === '') return 'Ingresá un porcentaje.';
  const trimmed = text.trim();
  if (!PERCENT_PATTERN.test(trimmed) || percentOf(trimmed) > 100) return 'Tiene que ser un número entre 0 y 100.';
  return null;
}

export function percentOf(text) {
  return Number(text.replace(',', '.'));
}

export const OFFER_TYPE_LABELS = { PROGRAM: 'Carrera', COURSE: 'Curso' };

export function offerScopeOf(offer) {
  return offer.offerType === 'PROGRAM' ? { programId: offer.offerId } : { courseId: offer.offerId };
}
