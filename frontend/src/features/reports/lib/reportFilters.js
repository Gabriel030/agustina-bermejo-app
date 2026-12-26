export const REPORT_SEARCH_DEBOUNCE_MS = 300;

export const PLAN_STATUS_LABELS = { ACTIVE: 'Vigente', DRAFT: 'Borrador', EXPIRED: 'Vencido' };

export function readCommonReportFilters(searchParams) {
  return {
    planId: searchParams.get('planId') ?? '',
    programId: searchParams.get('programId') ?? '',
    cohortId: searchParams.get('cohortId') ?? '',
    entryYear: searchParams.get('entryYear') ?? '',
  };
}

export function applyReportFilterChanges(searchParams, changes) {
  const next = new URLSearchParams(searchParams);
  Object.entries(changes).forEach(([key, value]) => {
    if (value === '' || value === false || value == null) next.delete(key);
    else next.set(key, String(value));
  });
  return next;
}

export function commonReportSearchParams(filters, search) {
  const params = new URLSearchParams({ planId: filters.planId });
  const trimmedSearch = search.trim();
  if (trimmedSearch) params.set('q', trimmedSearch);
  if (filters.cohortId) params.set('cohortId', filters.cohortId);
  if (filters.entryYear) params.set('entryYear', filters.entryYear);
  return params;
}

export function countActiveCommonReportFilters(filters, search) {
  return [filters.cohortId, filters.entryYear, search.trim()].filter(Boolean).length;
}

export function cohortsOfPlan(cohorts, planId) {
  if (!planId) return [];
  return (cohorts ?? []).filter((cohort) => String(cohort.planId) === planId);
}
