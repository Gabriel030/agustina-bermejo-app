import { filterValue, sortParam } from '@/features/crm/lib/gridState';
import { moneyValue } from '@/lib/utils';

export const BUDGET_LINE_LABEL = {
  SCHOLARSHIPS: 'Becas',
  CAMPAIGNS: 'Promociones de campañas',
  INDIVIDUAL_OFFERS: 'Ofertas individuales',
};

export const BUDGET_LINES = Object.keys(BUDGET_LINE_LABEL);

export const ENTRY_TYPE_LABEL = {
  RESERVATION: 'Reserva',
  CONSUMPTION: 'Consumo',
  RELEASE: 'Liberación',
};

export const ENTRY_TYPE_TONE = {
  RESERVATION: 'neutral',
  CONSUMPTION: 'accent',
  RELEASE: 'success',
};

export const BUDGET_GRID_COLUMNS = { line: 'select', limit: 'range' };

export const ENTRY_GRID_COLUMNS = { type: 'select', exception: 'select', reason: 'text', createdAt: 'range' };

export const BUDGET_CURRENCY = 'ARS';
export const BUDGET_PAGE_SIZE = 25;
export const ENTRY_PAGE_SIZE = 20;
export const FIRST_BUDGET_YEAR = 2020;
export const LAST_BUDGET_YEAR = 2100;

export function currentPeriod(now = new Date()) {
  return { year: now.getFullYear() };
}

export function periodLabel({ year }) {
  return String(year);
}

export function periodSubtitle({ year }) {
  return `Año ${year}`;
}

export function periodKey({ year }) {
  return String(year);
}

export function readPeriod(searchParams, fallback) {
  const year = Number(searchParams.get('year'));
  const validYear = Number.isInteger(year) && year >= FIRST_BUDGET_YEAR && year <= LAST_BUDGET_YEAR;
  return validYear ? { year } : fallback;
}

export function periodOptions(knownYears, current) {
  const years = [...new Set([...(knownYears ?? []), current.year, current.year + 1])].sort((a, b) => b - a);
  return years.map((year) => ({ year }));
}

export function parseAmount(raw) {
  const compact = String(raw ?? '').replace(/[\s$]/g, '');
  if (!compact) return null;
  const normalized = compact.includes(',') ? compact.replace(/\./g, '').replace(',', '.') : compact;
  if (!/^\d+(\.\d{1,2})?$/.test(normalized)) return null;
  const value = Number(normalized);
  return value > 0 ? value.toFixed(2) : null;
}

export function toLimitInput(money) {
  return money ? String(Number(money.amount)).replace('.', ',') : '';
}

export const USAGE_LEVEL_LABEL = {
  WARNING: 'Cerca del tope',
  CEILING_REACHED: 'Tope alcanzado',
};

export const USAGE_LEVEL_TONE = {
  WARNING: 'warning',
  CEILING_REACHED: 'danger',
};

export function budgetNeedsAttention(budget) {
  return Boolean(USAGE_LEVEL_TONE[budget.usageLevel]);
}

export function totalDiscountRateOf(items) {
  return items[0]?.totalDiscountRate ?? null;
}

export function budgetUsage(budget) {
  const limit = moneyValue(budget.limit);
  const consumed = moneyValue(budget.consumed);
  const reserved = moneyValue(budget.reserved);
  const exceeded = moneyValue(budget.exceeded);
  const span = Math.max(limit, consumed + reserved + exceeded);
  const share = (value) => (span > 0 ? (value / span) * 100 : 0);
  return {
    limit,
    consumed,
    reserved,
    exceeded,
    percent: limit > 0 ? Math.round(((consumed + reserved) / limit) * 100) : 0,
    consumedShare: share(consumed),
    reservedShare: share(reserved),
    exceededShare: share(exceeded),
  };
}

export function sumBudgets(items) {
  const sum = (key) => items.reduce((total, budget) => total + moneyValue(budget[key]), 0);
  const limit = sum('limit');
  const consumed = sum('consumed');
  return {
    limit,
    consumed,
    reserved: sum('reserved'),
    exceeded: sum('exceeded'),
    count: items.length,
    consumedPercent: limit > 0 ? Math.round((consumed / limit) * 100) : 0,
  };
}

export function moneyOf(value) {
  return { amount: value.toFixed(2), currency: BUDGET_CURRENCY };
}

function amountRange(range) {
  return { from: range?.from || undefined, to: range?.to || undefined };
}

export function buildBudgetParams(period, grid) {
  const limit = amountRange(filterValue(grid.columnFilters, 'limit'));
  return {
    lines: filterValue(grid.columnFilters, 'line'),
    years: [period.year],
    limitFrom: limit.from,
    limitTo: limit.to,
  };
}

export function buildBudgetListParams(period, grid, size) {
  return { ...buildBudgetParams(period, grid), sort: sortParam(grid.sorting), page: grid.page - 1, size };
}

function singleBoolean(values) {
  return values?.length === 1 ? values[0] === 'true' : undefined;
}

export function buildEntryParams(grid) {
  const created = filterValue(grid.columnFilters, 'createdAt');
  return {
    types: filterValue(grid.columnFilters, 'type'),
    exception: singleBoolean(filterValue(grid.columnFilters, 'exception')),
    reason: filterValue(grid.columnFilters, 'reason'),
    createdFrom: created?.from || undefined,
    createdTo: created?.to || undefined,
  };
}

export function buildEntryListParams(grid, size) {
  return { ...buildEntryParams(grid), sort: sortParam(grid.sorting), page: grid.page - 1, size };
}

export function toBudgetFacets(data) {
  if (!data) return undefined;
  return {
    line: data.line.map(({ value, count }) => ({ value, label: BUDGET_LINE_LABEL[value] ?? value, count })),
  };
}

export function toEntryFacets(data) {
  if (!data) return undefined;
  return {
    type: data.type.map(({ value, count }) => ({ value, label: ENTRY_TYPE_LABEL[value] ?? value, count })),
    exception: data.exception.map(({ value, count }) => ({
      value: String(value),
      label: value ? 'Por excepción' : 'Dentro del tope',
      count,
    })),
  };
}
