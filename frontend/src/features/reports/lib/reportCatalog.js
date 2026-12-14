import { reportScreenSlugOf } from '@/features/reports/lib/reportScreens';

export function isReportReady(entry) {
  return entry.available && reportScreenSlugOf(entry.type) !== null;
}

export function reportStatusOf(entry) {
  return isReportReady(entry) ? { label: 'Disponible', tone: 'success' } : { label: 'Próximamente', tone: 'neutral' };
}

export function sortedReportsOf(category) {
  return [...category.reports].sort((left, right) => Number(isReportReady(right)) - Number(isReportReady(left)));
}

export function categorySummaryOf(category) {
  const ready = category.reports.filter(isReportReady).length;
  return `${ready} de ${category.reports.length} disponibles`;
}
