import { commonReportSearchParams, countActiveCommonReportFilters, readCommonReportFilters } from '@/features/reports/lib/reportFilters';

export const STUDENT_ROSTER_REPORT_PATH = 'student-roster';
export const STUDENT_ROSTER_PAGE_SIZE = 50;
export const DEFAULT_STUDENT_CONDITION = 'REGULAR';

export const STUDENT_CONDITION_OPTIONS = [
  { value: 'REGULAR', label: 'Alumnos regulares' },
  { value: 'NOT_REGULAR', label: 'Alumnos no regulares' },
  { value: 'ALL', label: 'Todos' },
];

export const STUDENT_CONDITION_PILLS = {
  REGULAR: { label: 'Alumno regular', tone: 'success' },
  NOT_REGULAR: { label: 'Alumno no regular', tone: 'warning' },
};

export function readStudentRosterFilters(searchParams) {
  return {
    ...readCommonReportFilters(searchParams),
    condition: searchParams.get('condition') ?? DEFAULT_STUDENT_CONDITION,
  };
}

export function studentRosterSearchParams(filters, search) {
  const params = commonReportSearchParams(filters, search);
  params.set('condition', filters.condition);
  return params;
}

export function countActiveStudentRosterFilters(filters, search) {
  const conditionChanged = filters.condition !== DEFAULT_STUDENT_CONDITION ? 1 : 0;
  return conditionChanged + countActiveCommonReportFilters(filters, search);
}
