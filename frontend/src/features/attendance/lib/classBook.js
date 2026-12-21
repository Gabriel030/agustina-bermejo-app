import { matchesSearch } from '@/lib/catalog';

export const TOPIC_MAX_LENGTH = 1000;
export const OBSERVATIONS_MAX_LENGTH = 500;
export const CORRECTION_REASON_MIN_LENGTH = 10;
export const CORRECTION_REASON_MAX_LENGTH = 500;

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
  return isTeacher && !entry.canceled;
}

export function isTopicCorrection(entry) {
  return !entry.withoutTopic;
}

export function correctionReasonError(reason) {
  const length = reason.trim().length;
  if (length < CORRECTION_REASON_MIN_LENGTH) return `El motivo debe tener al menos ${CORRECTION_REASON_MIN_LENGTH} caracteres.`;
  if (length > CORRECTION_REASON_MAX_LENGTH) return `El motivo no puede superar los ${CORRECTION_REASON_MAX_LENGTH} caracteres.`;
  return null;
}

export function hasNotesChanges(entry, topic, observations) {
  const savedTopic = entry.topic ?? '';
  const savedObservations = entry.observations ?? '';
  return topic.trim() !== savedTopic || observations !== savedObservations;
}

export function formatRevisionMoment(editedAt) {
  const [date, time = ''] = String(editedAt).split('T');
  const [year, month, day] = date.split('-');
  return `${day}/${month}/${year} ${time.slice(0, 5)}`.trim();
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
