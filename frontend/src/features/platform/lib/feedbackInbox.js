import { roleLabel } from '@/lib/activeRole';

export const FEEDBACK_PAGE_SIZE = 20;

export const FEEDBACK_STATUSES = ['NEW', 'SEEN', 'RESOLVED'];

const STATUSES = {
  NEW: { label: 'Nuevo', tone: 'accent' },
  SEEN: { label: 'Visto', tone: 'neutral' },
  RESOLVED: { label: 'Resuelto', tone: 'success' },
};

const ENVIRONMENTS = { PROD: 'Producción', DEV: 'Desarrollo' };

export const EMPTY_FEEDBACK_FILTERS = {
  status: null,
  search: '',
  screenPattern: null,
  instituteId: null,
  environment: null,
  role: null,
  from: '',
  to: '',
};

export const feedbackStatusLabel = (status) => STATUSES[status]?.label ?? status;
export const feedbackStatusTone = (status) => STATUSES[status]?.tone ?? 'neutral';
export const feedbackEnvironmentLabel = (environment) => ENVIRONMENTS[environment] ?? environment;
export const feedbackRoleLabel = (role) => roleLabel(role);

export const feedbackTotalCount = (counts) => FEEDBACK_STATUSES.reduce((total, status) => total + (counts?.[status] ?? 0), 0);

export const hasFeedbackFilters = (filters) => JSON.stringify(filters) !== JSON.stringify(EMPTY_FEEDBACK_FILTERS);

export const feedbackFilterCount = (filters) =>
  [filters.screenPattern, filters.instituteId, filters.environment, filters.role, filters.from || filters.to].filter(Boolean).length;

export const isFeedbackRangeInvalid = (filters) => Boolean(filters.from && filters.to && filters.from > filters.to);

export const feedbackColumnFilters = (filters) =>
  [
    filters.screenPattern ? { id: 'screen', value: [filters.screenPattern] } : null,
    filters.instituteId ? { id: 'institute', value: [filters.instituteId] } : null,
    filters.environment ? { id: 'environment', value: [filters.environment] } : null,
    filters.role ? { id: 'role', value: [filters.role] } : null,
    filters.from || filters.to ? { id: 'submittedAt', value: { from: filters.from, to: filters.to } } : null,
  ].filter(Boolean);

export const applyFeedbackColumnFilters = (filters, columnFilters) => {
  const valueOf = (id) => columnFilters.find((filter) => filter.id === id)?.value;
  const firstOf = (id) => valueOf(id)?.[0] ?? null;
  const range = valueOf('submittedAt');
  return {
    ...filters,
    screenPattern: firstOf('screen'),
    instituteId: firstOf('institute'),
    environment: firstOf('environment'),
    role: firstOf('role'),
    from: range?.from ?? '',
    to: range?.to ?? '',
  };
};

const SORT_FIELDS = { submittedAt: 'submittedAt', status: 'status', title: 'title' };

export function feedbackSortParam(sorting) {
  const [first] = sorting;
  const field = first && SORT_FIELDS[first.id];
  return field ? `${field},${first.desc ? 'desc' : 'asc'}` : '';
}

export function feedbackFilterParams(filters) {
  const params = new URLSearchParams();
  if (filters.status) params.set('status', filters.status);
  if (filters.instituteId) params.set('instituteId', String(filters.instituteId));
  if (filters.environment) params.set('environment', filters.environment);
  if (filters.role) params.set('role', filters.role);
  if (filters.screenPattern) params.set('screenPattern', filters.screenPattern);
  if (filters.from) params.set('from', filters.from);
  if (filters.to) params.set('to', filters.to);
  const search = filters.search.trim();
  if (search) params.set('q', search);
  return params;
}

export function formatFeedbackMoment(value) {
  if (!value) return '';
  return new Intl.DateTimeFormat('es-AR', { dateStyle: 'short', timeStyle: 'short' }).format(new Date(value));
}

export function feedbackFacetOptions(facets) {
  return {
    screen: (facets?.screen ?? []).map(({ pattern, name }) => ({ value: pattern, label: name })),
    institute: (facets?.institute ?? []).map(({ id, name }) => ({ value: id, label: name })),
    environment: (facets?.environment ?? []).map((value) => ({ value, label: feedbackEnvironmentLabel(value) })),
    role: (facets?.role ?? []).map((value) => ({ value, label: feedbackRoleLabel(value) })),
  };
}
