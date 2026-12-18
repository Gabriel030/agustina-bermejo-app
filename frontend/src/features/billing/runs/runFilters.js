import { formatDate } from '@/lib/billing';

export const RUN_FILTERS = [
  { value: 'all', label: 'Todas' },
  { value: 'completed', label: 'Completadas' },
  { value: 'withErrors', label: 'Con errores' },
  { value: 'running', label: 'En curso' },
];

const STATUSES_BY_FILTER = {
  completed: ['COMPLETED'],
  withErrors: ['COMPLETED_WITH_ERRORS', 'FAILED'],
  running: ['RUNNING'],
};

export function matchesRunFilter(run, filter) {
  return filter === 'all' || STATUSES_BY_FILTER[filter].includes(run.status);
}

export function countRunsByFilter(runs) {
  return Object.fromEntries(RUN_FILTERS.map(({ value }) => [value, runs.filter((run) => matchesRunFilter(run, value)).length]));
}

export function searchRunsByDate(runs, query) {
  const text = query.trim();
  if (text === '') return runs;
  return runs.filter((run) => formatDate(run.businessDate).includes(text));
}

export function findRunById(runs, nightlyRunId) {
  return runs.find((run) => String(run.id) === String(nightlyRunId));
}
