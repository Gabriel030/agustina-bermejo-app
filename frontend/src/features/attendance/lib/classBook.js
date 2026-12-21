import { matchesSearch } from '@/lib/catalog';

export const TOPIC_MAX_LENGTH = 1000;
export const OBSERVATIONS_MAX_LENGTH = 500;

const WEEKDAYS = ['dom', 'lun', 'mar', 'mié', 'jue', 'vie', 'sáb'];

export function formatClassDate(classDate) {
  const [year, month, day] = classDate.split('-').map(Number);
  const weekday = WEEKDAYS[new Date(year, month - 1, day).getDay()];
  return `${weekday} ${String(day).padStart(2, '0')}/${String(month).padStart(2, '0')}`;
}

export function formatClassTime(entry) {
  return `${entry.startTime.slice(0, 5)}–${entry.endTime.slice(0, 5)}`;
}

export function canEditTopic(entry, isTeacher) {
  return isTeacher && !entry.canceled && entry.withoutTopic;
}

export function countByView(entries) {
  return {
    all: entries.length,
    withoutTopic: entries.filter((entry) => entry.withoutTopic && !entry.canceled).length,
    canceled: entries.filter((entry) => entry.canceled).length,
  };
}

export function filterByView(entries, view) {
  if (view === 'withoutTopic') return entries.filter((entry) => entry.withoutTopic && !entry.canceled);
  if (view === 'canceled') return entries.filter((entry) => entry.canceled);
  return entries;
}

export function filterByTopic(entries, query) {
  const text = query.trim();
  if (!text) return entries;
  return entries.filter((entry) => matchesSearch(entry.topic, text));
}
