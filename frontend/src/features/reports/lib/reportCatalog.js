import { reportScreenSlugOf } from '@/features/reports/lib/reportScreens';

export function isReportReady(entry) {
  return entry.available && reportScreenSlugOf(entry.type) !== null;
}

export function sortedReportsOf(category) {
  return [...category.reports].sort((left, right) => Number(isReportReady(right)) - Number(isReportReady(left)));
}
