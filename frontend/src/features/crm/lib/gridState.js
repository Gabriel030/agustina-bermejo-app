import { isFilterActive, normalizeRange } from '@/components/table/filterState';

const SEARCH_KEY = 'q';
const PAGE_KEY = 'page';
const SORT_KEY = 'sort';

function filterKey(id) {
  return `f_${id}`;
}

function parseSelect(raw) {
  return raw ? raw.split(',').filter(Boolean) : [];
}

function readFilter(params, id, type, fallback) {
  if (type === 'range') return normalizeRange({ from: params.get(`${filterKey(id)}_from`), to: params.get(`${filterKey(id)}_to`) });
  const raw = params.get(filterKey(id));
  if (raw === null) return fallback;
  if (type === 'select') return parseSelect(raw);
  return raw.trim() === '' ? undefined : raw;
}

export function parseGridState(params, columns, defaults = {}) {
  const columnFilters = Object.entries(columns).flatMap(([id, type]) => {
    const value = readFilter(params, id, type, defaults[id]);
    return isFilterActive(value) && !(Array.isArray(value) && value.length === 0) ? [{ id, value }] : [];
  });
  const [sortId, sortDirection] = (params.get(SORT_KEY) ?? '').split(',');
  const page = Number(params.get(PAGE_KEY));
  return {
    search: params.get(SEARCH_KEY) ?? '',
    page: Number.isInteger(page) && page > 0 ? page : 1,
    sorting: sortId ? [{ id: sortId, desc: sortDirection === 'desc' }] : [],
    columnFilters,
  };
}

function clearManagedKeys(params, columns) {
  [SEARCH_KEY, PAGE_KEY, SORT_KEY].forEach((key) => params.delete(key));
  Object.keys(columns).forEach((id) => {
    [filterKey(id), `${filterKey(id)}_from`, `${filterKey(id)}_to`].forEach((key) => params.delete(key));
  });
}

function writeFilter(params, id, type, filter, hasDefault) {
  const active = filter && isFilterActive(filter.value) && !(Array.isArray(filter.value) && filter.value.length === 0);
  if (!active) {
    if (hasDefault && type !== 'range') params.set(filterKey(id), '');
    return;
  }
  if (type === 'range') {
    if (filter.value.from) params.set(`${filterKey(id)}_from`, filter.value.from);
    if (filter.value.to) params.set(`${filterKey(id)}_to`, filter.value.to);
    return;
  }
  params.set(filterKey(id), type === 'select' ? filter.value.join(',') : filter.value);
}

export function serializeGridState(current, state, columns, defaults = {}) {
  const next = new URLSearchParams(current);
  clearManagedKeys(next, columns);
  if (state.search?.trim()) next.set(SEARCH_KEY, state.search.trim());
  if (state.page > 1) next.set(PAGE_KEY, String(state.page));
  if (state.sorting[0]) next.set(SORT_KEY, `${state.sorting[0].id},${state.sorting[0].desc ? 'desc' : 'asc'}`);
  Object.entries(columns).forEach(([id, type]) => {
    writeFilter(next, id, type, state.columnFilters.find((filter) => filter.id === id), id in defaults);
  });
  return next;
}

export function filterValue(columnFilters, id) {
  return columnFilters.find((filter) => filter.id === id)?.value;
}

export function sortParam(sorting) {
  return sorting[0] ? `${sorting[0].id},${sorting[0].desc ? 'desc' : 'asc'}` : undefined;
}
