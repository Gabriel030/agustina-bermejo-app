export function isFilterActive(value) {
  if (value == null) return false;
  if (Array.isArray(value)) return true;
  if (typeof value === 'string') return value.trim() !== '';
  if (typeof value === 'object') return isBound(value.from) || isBound(value.to);
  return true;
}

function isBound(bound) {
  return bound != null && String(bound).trim() !== '';
}

export function countActiveFilters(columnFilters) {
  return (columnFilters ?? []).filter((filter) => isFilterActive(filter.value)).length;
}

export function activeFilterBadge(value) {
  if (Array.isArray(value)) return value.length;
  return isFilterActive(value) ? 1 : 0;
}

export function rangeError(kind, range) {
  if (!isBound(range?.from) || !isBound(range?.to)) return null;
  const numeric = kind === 'amount' || kind === 'days';
  const from = numeric ? Number(range.from) : range.from;
  const to = numeric ? Number(range.to) : range.to;
  if (kind === 'amount' && (Number.isNaN(from) || Number.isNaN(to))) return 'Ingresá importes válidos.';
  if (kind === 'days' && (Number.isNaN(from) || Number.isNaN(to))) return 'Ingresá cantidades válidas.';
  if (from > to) {
    if (kind === 'amount') return 'El importe «Desde» no puede superar al «Hasta».';
    if (kind === 'days') return 'La cantidad «Desde» no puede superar a la «Hasta».';
    return 'La fecha «Desde» no puede ser posterior a la «Hasta».';
  }
  return null;
}

export function normalizeRange(range) {
  const from = isBound(range?.from) ? String(range.from) : '';
  const to = isBound(range?.to) ? String(range.to) : '';
  if (!from && !to) return undefined;
  return { from, to };
}

export function textFilter(row, columnId, filterValue) {
  if (typeof filterValue !== 'string' || filterValue.trim() === '') return true;
  return String(row.getValue(columnId) ?? '').toLowerCase().includes(filterValue.trim().toLowerCase());
}

textFilter.autoRemove = (value) => typeof value !== 'string' || value.trim() === '';

export function rangeFilter(row, columnId, filterValue) {
  const range = normalizeRange(filterValue);
  if (!range) return true;
  const value = row.getValue(columnId);
  if (value == null) return false;
  const numeric = typeof value === 'number';
  const current = numeric ? value : String(value);
  const from = range.from ? (numeric ? Number(range.from) : range.from) : null;
  const to = range.to ? (numeric ? Number(range.to) : range.to) : null;
  if (from != null && current < from) return false;
  if (to != null && current > to) return false;
  return true;
}

rangeFilter.autoRemove = (value) => !normalizeRange(value);

export function filterFnFor(type) {
  if (type === 'text') return textFilter;
  if (type === 'range') return rangeFilter;
  return undefined;
}
