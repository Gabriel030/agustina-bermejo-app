import { isNextYearAlertSeason } from '@/features/academic-structure/lib/holidays';

export const MANAGE_HOLIDAYS_PERMISSION = 'academicstructure.manage_holidays';

export function yearsToCheck(today = new Date()) {
  const year = today.getFullYear();
  return isNextYearAlertSeason(today) ? [year, year + 1] : [year];
}

export function firstMissingYear(years, results) {
  const index = years.findIndex((_, position) => results[position]?.isSuccess && results[position].data.length === 0);
  return index === -1 ? null : years[index];
}
