import { formatPercent } from '@/lib/formatNumber';
import { formatMoney, moneyValue } from '@/lib/utils';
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

const HORIZON_MONTHS = 12;
const DEFAULT_INCREASE_OFFSET = 3;

export const PRESETS = [
  { id: 'base', label: 'Base', moraPercent: 0, dropPercentYear: 0, increasePercent: 8 },
  { id: 'pessimistic', label: 'Pesimista', moraPercent: 8, dropPercentYear: 6, increasePercent: 8 },
  { id: 'optimistic', label: 'Optimista', moraPercent: 0, dropPercentYear: 0, increasePercent: 12 },
];

export function horizonMonthsOf(now = new Date()) {
  return Array.from({ length: HORIZON_MONTHS }, (_, index) => {
    const date = new Date(now.getFullYear(), now.getMonth() + index, 1);
    return `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}`;
  });
}

export function presetAssumptions(presetId, now = new Date()) {
  const preset = PRESETS.find((candidate) => candidate.id === presetId);
  const { moraPercent, dropPercentYear, increasePercent } = preset;
  return { moraPercent, dropPercentYear, increasePercent, increaseFrom: horizonMonthsOf(now)[DEFAULT_INCREASE_OFFSET] };
}

export function presetOf(assumptions, now = new Date()) {
  return PRESETS.find((preset) => {
    const expected = presetAssumptions(preset.id, now);
    return Object.keys(expected).every((key) => expected[key] === assumptions[key]);
  });
}

export function scenarioLabel(assumptions, now = new Date()) {
  return presetOf(assumptions, now)?.label ?? 'a medida';
}

export function increaseSentence(assumptions) {
  if (!assumptions.increasePercent || !assumptions.increaseFrom) return '';
  return `Aumento programado: ${percentText(assumptions.increasePercent)} % desde ${formatShortMonth(assumptions.increaseFrom)}.`;
}

export function changeOf(changePercent) {
  if (changePercent === null || changePercent === undefined) return null;
  return { rising: changePercent >= 0, text: formatPercent(Math.abs(changePercent)) };
}

export function endingsOf(endings) {
  if (!endings || endings.people === 0) return { value: 'Nadie', unit: null, caption: null };
  const monthly = formatMoney(endings.monthlyAmount);
  return {
    value: String(endings.people),
    unit: endings.people === 1 ? 'egresa' : 'egresan',
    caption: endings.firstMonth ? `−${monthly} por mes desde ${formatShortMonth(endings.firstMonth)}` : null,
  };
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

export function offerScopeOf(offer) {
  return offer.offerType === 'PROGRAM' ? { programId: offer.offerId } : { courseId: offer.offerId };
}
