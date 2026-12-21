import { moneyValue } from '@/lib/utils';
import { formatShortMonth } from '../dashboardMetrics';

export const POSSIBLE_STAGE_LABELS = { UNPAID_REQUEST: 'Solicitudes sin pagar' };

export const LAYER_SERIES = [
  { key: 'paid', label: 'Cobrado', unit: 'money', color: 'var(--accent)' },
  { key: 'issued', label: 'Emitido por cobrar', unit: 'money', color: 'var(--accent-soft)' },
  { key: 'projected', label: 'Proyectado', unit: 'money', color: 'var(--accent)', pattern: 'hatch' },
];

export const POSSIBLE_SERIES = [{ key: 'total', label: 'Importe posible', unit: 'money' }];

export function layerTotal(layer, currency) {
  const amount = layer.reduce((sum, item) => sum + moneyValue(item.amount), 0);
  return { amount: amount.toFixed(2), currency };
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
    const current = totalsByStage.get(possible.stage) ?? { people: 0, amount: 0 };
    totalsByStage.set(possible.stage, { people: current.people + possible.people, amount: current.amount + moneyValue(possible.total) });
  });
  return [...totalsByStage.entries()].map(([stage, totals]) => ({
    label: POSSIBLE_STAGE_LABELS[stage] ?? stage,
    people: totals.people,
    total: { amount: totals.amount.toFixed(2), currency: forecast.currency },
  }));
}

export function hasAnyAmount(rows) {
  return rows.some((row) => LAYER_SERIES.some((series) => moneyValue(row[series.key]) > 0));
}

export function scenarioLabel(assumptions) {
  if (assumptions.moraPercent === 0 && assumptions.dropPercent === 0) return 'Techo, sin mora ni bajas';
  return `Mora ${assumptions.moraPercent} % y bajas ${assumptions.dropPercent} % por mes`;
}

export function percentError(text) {
  if (text.trim() === '') return 'Ingresá un porcentaje.';
  const value = Number(text.replace(',', '.'));
  if (!Number.isFinite(value) || value < 0 || value > 100) return 'Tiene que ser un número entre 0 y 100.';
  return null;
}

export function percentOf(text) {
  return Number(text.replace(',', '.'));
}
