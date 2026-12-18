export const STATUS_MATRIX_REPORT_TYPE = 'STATUS_MATRIX';
export const STATUS_MATRIX_PAGE_SIZE = 25;
export const STATUS_MATRIX_SEARCH_DEBOUNCE_MS = 300;

export const CELL_STATUS = {
  APPROVED: { label: 'Aprobada', tone: 'success' },
  REQUIRES_FINAL: { label: 'Final pendiente', tone: 'warning' },
  RETAKE: { label: 'Recursa', tone: 'danger' },
  IN_PROGRESS: { label: 'Cursando', tone: 'accent' },
  APPROVAL_PENDING: { label: 'Aprobación pendiente', tone: 'neutral' },
  NOT_TAKEN: { label: 'Sin cursar', tone: 'neutral' },
};

export const CELL_FILTER_OPTIONS = [
  { value: '', label: 'Cualquier estado' },
  ...Object.entries(CELL_STATUS).map(([value, { label }]) => ({ value, label })),
];

export const STATUS_MATRIX_SORT_OPTIONS = [
  { value: 'NAME', label: 'Por apellido' },
  { value: 'PROGRESS', label: 'Por avance' },
];

export const PLAN_STATUS_LABELS = { ACTIVE: 'Vigente', DRAFT: 'Borrador', EXPIRED: 'Vencido' };

export const EXPORT_FORMAT_LABELS = {
  PDF: { option: 'PDF con membrete', description: 'Con logo, filtros, fecha de emisión y firmas', busy: 'Generando PDF…', noun: 'el PDF' },
  XLSX: { option: 'Planilla', description: 'Archivo .xlsx para seguir trabajando los datos', busy: 'Generando planilla…', noun: 'la planilla' },
};

const FLAG_FILTERS = ['remainingSubjects', 'pendingFinals', 'retakes'];

export function readStatusMatrixFilters(searchParams) {
  return {
    planId: searchParams.get('planId') ?? '',
    programId: searchParams.get('programId') ?? '',
    cohortId: searchParams.get('cohortId') ?? '',
    entryYear: searchParams.get('entryYear') ?? '',
    cell: searchParams.get('cell') ?? '',
    sort: searchParams.get('sort') ?? 'NAME',
    remainingSubjects: searchParams.get('remainingSubjects') === 'true',
    pendingFinals: searchParams.get('pendingFinals') === 'true',
    retakes: searchParams.get('retakes') === 'true',
  };
}

export function applyStatusMatrixFilterChanges(searchParams, changes) {
  const next = new URLSearchParams(searchParams);
  Object.entries(changes).forEach(([key, value]) => {
    if (value === '' || value === false || value == null) next.delete(key);
    else next.set(key, String(value));
  });
  return next;
}

export function statusMatrixSearchParams(filters, search) {
  const params = new URLSearchParams({ planId: filters.planId, sort: filters.sort });
  const trimmedSearch = search.trim();
  if (trimmedSearch) params.set('q', trimmedSearch);
  if (filters.cohortId) params.set('cohortId', filters.cohortId);
  if (filters.entryYear) params.set('entryYear', filters.entryYear);
  if (filters.cell) params.set('cell', filters.cell);
  FLAG_FILTERS.forEach((flag) => {
    if (filters[flag]) params.set(flag, 'true');
  });
  return params;
}

export function countActiveStatusMatrixFilters(filters, search) {
  const flags = FLAG_FILTERS.filter((flag) => filters[flag]).length;
  return flags + [filters.cohortId, filters.entryYear, filters.cell, search.trim()].filter(Boolean).length;
}

export function cohortsOfPlan(cohorts, planId) {
  if (!planId) return [];
  return (cohorts ?? []).filter((cohort) => String(cohort.planId) === planId);
}
