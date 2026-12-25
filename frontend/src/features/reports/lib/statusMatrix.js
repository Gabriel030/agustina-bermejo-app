import { commonReportSearchParams, countActiveCommonReportFilters, readCommonReportFilters } from '@/features/reports/lib/reportFilters';

export const STATUS_MATRIX_REPORT_TYPE = 'STATUS_MATRIX';
export const STATUS_MATRIX_REPORT_PATH = 'status-matrix';
export const STATUS_MATRIX_PAGE_SIZE = 25;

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

const FLAG_FILTERS = ['remainingSubjects', 'pendingFinals', 'retakes'];

export function readStatusMatrixFilters(searchParams) {
  return {
    ...readCommonReportFilters(searchParams),
    cell: searchParams.get('cell') ?? '',
    sort: searchParams.get('sort') ?? 'NAME',
    remainingSubjects: searchParams.get('remainingSubjects') === 'true',
    pendingFinals: searchParams.get('pendingFinals') === 'true',
    retakes: searchParams.get('retakes') === 'true',
  };
}

export function statusMatrixSearchParams(filters, search) {
  const params = commonReportSearchParams(filters, search);
  params.set('sort', filters.sort);
  if (filters.cell) params.set('cell', filters.cell);
  FLAG_FILTERS.forEach((flag) => {
    if (filters[flag]) params.set(flag, 'true');
  });
  return params;
}

export function countActiveStatusMatrixFilters(filters, search) {
  const flags = FLAG_FILTERS.filter((flag) => filters[flag]).length;
  return flags + (filters.cell ? 1 : 0) + countActiveCommonReportFilters(filters, search);
}
